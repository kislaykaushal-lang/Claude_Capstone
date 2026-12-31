"""Build a run's report.md (plain language) and details.md (every event) from the audit events."""
import re
from datetime import datetime

ERRORS = ("agent_failed", "command_failed", "tool_error", "agent_blocked", "command_refused",
          "state_restored", "internal_error")


def message_kind(event):
    """Claude Code sends agent reports and notices through the same hook as typed messages."""
    text = event.get("comment", "").lstrip()
    if text.startswith(("<agent-message", "Another Claude session")):
        return "agent_message"
    if text.startswith(("<task-notification", "[SYSTEM NOTIFICATION", "<system-reminder", "<local-command")):
        return "system_notice"
    return "user_comment"


def kind_of(event):
    return message_kind(event) if event["type"] == "user_comment" else event["type"]


def cell(value, limit=160):
    text = " ".join(str(value if value is not None else "").split()).replace("|", "\\|")
    return text if len(text) <= limit else text[: limit - 3] + "..."


def table(headers, rows, empty="None recorded."):
    if not rows:
        return [empty]
    return ["| " + " | ".join(headers) + " |", "|" + "---|" * len(headers),
            *["| " + " | ".join(str(c) for c in row) + " |" for row in rows]]


def clock(event):
    return event["ts"].replace("T", " ")[:19] if event else ""


def duration(start, end):
    if not start or not end:
        return ""
    seconds = int((datetime.fromisoformat(end["ts"]) - datetime.fromisoformat(start["ts"])).total_seconds())
    return f"{seconds // 60}m {seconds % 60:02d}s"


def agent_runs(events):
    """One entry per agent call, pairing each start with its end."""
    runs, waiting = [], {}
    for e in events:
        kind, agent = e["type"], e.get("agent")
        if kind == "agent_started":
            queue = waiting.setdefault(agent, [])
            announced = next((r for r in queue if r["dispatch_only"]), None)
            if e.get("source") == "hook" and announced:
                announced["dispatch_only"] = False
                announced["what"] = e.get("description") or announced["what"]
                continue
            run = {"agent": agent, "stage": e.get("stage"), "task": e.get("task"), "what": e.get("description"),
                   "start": e, "end": None, "outcome": "running", "dispatch_only": e.get("source") != "hook"}
            queue.append(run)
            runs.append(run)
        elif kind in ("agent_completed", "agent_failed") and agent != "unknown":
            queue = waiting.get(agent)
            run = queue.pop(0) if queue else None
            if not run:
                run = {"agent": agent, "stage": e.get("stage"), "task": None, "what": None, "start": None}
                runs.append(run)
            run.update(end=e, outcome=kind.removeprefix("agent_"), result=e.get("message") or e.get("comment"))
        elif kind == "agent_blocked":
            runs.append({"agent": agent, "stage": e.get("stage"), "task": None, "what": None, "start": e,
                         "end": e, "outcome": "blocked", "result": e.get("comment")})
    return runs


def handling(error, events, open_seqs, actions):
    if error["seq"] in open_seqs:
        return f"**OPEN**: {actions[error['class']]}"
    fix = next((e for e in events if e["type"] == "failure_resolved" and e["failure_seq"] == error["seq"]), None)
    if fix:
        return f"Resolved by {fix['by']}: {fix['comment']}"
    if error["type"] in ("agent_failed", "command_failed"):
        return "Cleared: a later retry succeeded"
    return {"tool_error": "Recorded; did not block",
            "agent_blocked": "Gate stopped the agent",
            "command_refused": "Gate refused the command",
            "state_restored": "Log restored from backup",
            "internal_error": "Recorded; the command failed"}[error["type"]]


def backing_message(decision, events):
    """The latest typed message before a decision that contains, or is quoted in, its comment."""
    comment = " ".join(decision.get("comment", "").split()).lower()
    for e in reversed(events[: decision["seq"] - 1]):
        if kind_of(e) != "user_comment":
            continue
        words = " ".join(e.get("comment", "").split()).lower()
        if words and (words in comment or comment in words):
            return f"yes (event {e['seq']})"
    return "**not found**"


def running_at(error, runs):
    names = sorted({r["agent"] for r in runs if r["start"] and r["start"]["seq"] < error["seq"]
                    and (r["end"] is None or r["end"]["seq"] > error["seq"])})
    return ", ".join(names)


def details(branch, events, state, open_seqs, actions, hook_errors=()):
    runs = agent_runs(events)
    errors = [e for e in events if e["type"] in ERRORS]
    decisions = [e for e in events if e["type"] == "decision"]
    typed = [e for e in events if kind_of(e) == "user_comment"]
    outcomes = {name: sum(1 for r in runs if r["outcome"] == name)
                for name in ("completed", "running", "failed", "blocked")}
    title = next((e.get("description") for e in events if e["type"] == "run_started"), branch)

    lines = [
        f"# Full detail: {cell(title)}", "",
        "Generated from audit-log.json. Do not edit. The readable version is report.md.", "",
        "## Summary", "",
        *table(["Item", "Value"], [
            ["Branch", branch],
            ["Period (UTC)", f"{clock(events[0])} to {clock(events[-1])}" if events else ""],
            ["Current stage", state["current_stage"]],
            ["Status", state["status"]],
            ["Blocking", cell(state["blocking_reason"] or "nothing")],
            ["Next step", cell(state["next_step"])],
            ["Agent runs", f"{len(runs)}: " + ", ".join(f"{v} {k}" for k, v in outcomes.items())],
            ["Errors", f"{len(errors)}: {len(open_seqs)} open"],
            ["Decisions", len(decisions)],
            ["Messages typed by a person", len(typed)],
        ]), "",
        "## Stages", "", *table(["Stage", "Status"], [[n, s] for n, s in state["stages"].items()]), "",
        "## Agent runs", "",
        *table(["#", "Agent", "Stage", "Task", "Job", "Started (UTC)", "Took", "Outcome", "Result"], [
            [i, r["agent"], r["stage"] or "-", r["task"] or "", cell(r["what"], 80), clock(r["start"]) or "not recorded",
             duration(r["start"], r["end"]) if r["outcome"] != "blocked" else "", r["outcome"],
             cell(r.get("result"), 120)]
            for i, r in enumerate(runs, 1)]), "",
        "## Errors", "",
        *table(["Event", "Time (UTC)", "Type", "Source", "During", "Class", "Message", "Handled"], [
            [e["seq"], clock(e), e["type"], cell(e.get("agent") or e.get("tool")), e.get("by_agent") or running_at(e, runs),
             e.get("class", ""), cell(e.get("message") or e.get("comment")),
             cell(handling(e, events, open_seqs, actions), 200)]
            for e in errors]), "",
    ]
    if hook_errors:
        lines += ["The hook also failed to record these:", "", *[f"- {cell(h)}" for h in hook_errors], ""]
    lines += [
        "## Decisions", "",
        "\"Typed message\" checks that a message typed by a person backs the recorded words.", "",
        *table(["Event", "Time (UTC)", "Stage", "Task", "Decision", "By", "Words", "Typed message"], [
            [e["seq"], clock(e), e["stage"], e.get("task", ""), e["decision"], cell(e["by"]), cell(e["comment"]),
             backing_message(e, events)] for e in decisions]), "",
        "## Timeline", "",
        *table(["Event", "Time (UTC)", "Type", "Agent / stage", "Detail"], [
            [e["seq"], clock(e), kind_of(e), cell(e.get("agent") or e.get("stage") or e.get("tool")),
             cell(e.get("comment") or e.get("message") or e.get("description"), 120)] for e in events]),
    ]
    return "\n".join(lines) + "\n"


STAGE_NAMES = {"requirements": "Requirements", "architecture": "Architecture", "design-review": "Design review",
               "impl-plan": "Implementation plan", "implementation": "Implementation", "code-review": "Code review",
               "verification": "Verification", "pr": "Pull request"}
STAGE_WORDS = {"passed": "Done", "stale": "Needs approval again", "rework": "Needs rework", "pending": "Not done"}
PROBLEMS = {"agent_failed": "An agent failed", "command_failed": "A command failed (run by the workflow)",
            "tool_error": "A command or tool failed", "agent_blocked": "An agent was not allowed to start",
            "command_refused": "A step was refused", "state_restored": "The log was damaged and restored",
            "internal_error": "The workflow tool itself failed"}
DECIDED = {"approved": "approved", "rejected": "rejected", "changes_requested": "asked for changes to"}


def local(event):
    return datetime.fromisoformat(event["ts"]).astimezone()


def when(event):
    return local(event).strftime("%d %b %H:%M")


def plain(text, limit):
    """One readable line: no markdown marks, exit codes or hand-off boilerplate."""
    text = re.sub(r"\x1b?\[[0-9;]*[HJm]|[\x00-\x08\x0b-\x1f]", "", str(text or ""))
    text = " ".join(text.split()).replace("**", "").replace("`", "")
    text = re.sub(r"^Exit code \d+ ", "", text)
    text = re.sub(r"^I (have )?(delivered|sent)\b.*?(through SubagentHandback|to the caller|launched me)[.:]? *", "", text)
    text = re.sub(r"^I (have )?delivered [^.:]*[.:] *", "", text)
    return cell(text, limit)


def label(decision):
    return f"task {decision['task']}" if decision.get("task") else f"the {STAGE_NAMES[decision['stage']].lower()}"


def story(events, runs, open_seqs, actions):
    """(seq, line) for everything a reader would want to follow."""
    lines = []
    for e in events:
        kind = kind_of(e)
        if kind == "run_started":
            lines.append((e, f"Run started: {plain(e.get('description'), 120)}"))
        elif kind == "user_comment":
            lines.append((e, f"**You said:** {plain(e.get('comment'), 120)}"))
        elif kind == "decision":
            lines.append((e, f"**{e['by']} {DECIDED[e['decision']]} {label(e)}**"))
        elif kind == "task_completed":
            lines.append((e, f"**Task {e['task']} completed:** {plain(e.get('comment'), 100)}"))
        elif kind in ("run_stopped", "run_resumed"):
            lines.append((e, f"Run {kind.removeprefix('run_')}: {plain(e.get('comment'), 100)}"))
        elif kind == "failure_resolved":
            lines.append((e, f"**{e['by']} cleared problem {e['failure_seq']}:** {plain(e.get('comment'), 100)}"))
        elif kind in ERRORS and kind != "agent_blocked":
            lines.append((e, f"Problem {e['seq']}: {PROBLEMS[kind].lower()} - "
                             f"{handling(e, events, open_seqs, actions)}"))
    for r in runs:
        first = r["start"] or r["end"]
        if not first:
            continue
        job = plain(r["what"], 80) or (f"the {STAGE_NAMES[r['stage']].lower()}" if r["stage"] else "a job")
        task = f" ({r['task']})" if r["task"] else ""
        took = duration(r["start"], r["end"]) if r["outcome"] in ("completed", "failed") else ""
        outcome = "still working" if r["outcome"] == "running" else r["outcome"]
        lines.append((first, f"{r['agent']}{task}: {job} - {outcome}{', ' + took if took else ''}"))
    return sorted(lines, key=lambda item: item[0]["seq"])


def plan_tasks(plan_text):
    """Read the task table of impl-plan.md: ID, release, purpose, dependencies."""
    rows = re.findall(r"^\| (T\d+) \| (R1|D) \| ([^|]*?) \| ([^|]*?) \|", plan_text, re.M)
    return [{"id": i, "release": "First release" if r == "R1" else "Deferrable", "what": what,
             "needs": re.findall(r"T\d+", needs)} for i, r, what, needs in rows]


def task_status(events, runs, plan):
    """Each task is completed, in progress or pending, judged from the events alone."""
    known = {t["id"]: t for t in plan}
    for r in runs:
        if r["task"] and r["task"] not in known:
            known[r["task"]] = {"id": r["task"], "release": "", "what": r["what"], "needs": []}
    result = []
    for task in sorted(known.values(), key=lambda t: int(t["id"][1:])):
        done = next((e for e in reversed(events) if e["type"] == "task_completed" and e["task"] == task["id"]), None)
        worked = [r["start"]["seq"] for r in runs if r["task"] == task["id"] and r["start"]]
        if done and (not worked or done["seq"] > max(worked)):
            status = "completed"
        else:
            done, status = None, "in progress" if worked else "pending"
        result.append({**task, "status": status, "done": done, "times": len(worked)})
    return result


def task_sections(tasks):
    if not tasks:
        return ["## Tasks", "", "The implementation plan has no tasks yet.", ""]
    completed = {t["id"] for t in tasks if t["status"] == "completed"}

    def of(status):
        return [t for t in tasks if t["status"] == status]

    def waiting(task):
        missing = [n for n in task["needs"] if n not in completed]
        return "Ready to start" if not missing else "Waits for " + ", ".join(missing)

    return [
        "## Completed tasks", "",
        *table(["Task", "What it is", "Release", "Completed", "Evidence"],
               [[t["id"], cell(t["what"], 80), t["release"], when(t["done"]), plain(t["done"].get("comment"), 90)]
                for t in of("completed")], "No task is completed yet."), "",
        "## Tasks in progress", "",
        *table(["Task", "What it is", "Release", "Times worked on"],
               [[t["id"], cell(t["what"], 80), t["release"], t["times"]] for t in of("in progress")], "None."), "",
        "## Pending tasks", "",
        *table(["Task", "What it is", "Release", "Can it start?"],
               [[t["id"], cell(t["what"], 80), t["release"], waiting(t)] for t in of("pending")], "None."), "",
    ]


def task_counts(tasks):
    return ", ".join(f"{sum(1 for t in tasks if t['status'] == s)} {s}" for s in ("completed", "in progress", "pending"))


def build(branch, events, state, open_seqs, actions, hook_errors=(), plan=()):
    runs = agent_runs(events)
    errors = [e for e in events if e["type"] in ERRORS]
    decisions = [e for e in events if e["type"] == "decision"]
    title = next((e.get("description") for e in events if e["type"] == "run_started"), branch)
    names = list(STAGE_NAMES)
    current = state["current_stage"]
    tasks = task_status(events, runs, list(plan))
    position = f"{names.index(current) + 1} of {len(names)}: {STAGE_NAMES[current]}" if current else "All stages done"

    attention = [f"Problem {e['seq']} is open. {actions[e['class']].capitalize()}." for e in errors if e["seq"] in open_seqs]
    if state["status"] in ("awaiting_approval", "stale_approval", "rework"):
        attention.append(f"{STAGE_NAMES[current]}: {state['next_step']}.")

    lines = [
        f"# {cell(title)}", "",
        f"Run report, generated from the audit log. Times are local. Full detail: [details.md](details.md).", "",
        "## Where things stand", "",
        f"- **Step:** {position}",
        f"- **Right now:** {cell(state['blocking_reason'] or 'nothing is blocking')}",
        f"- **Next:** {cell(state['next_step'])}",
        f"- **Tasks:** {task_counts(tasks) if tasks else 'not planned yet'}",
        f"- **So far:** {len(runs)} agent runs, {len(decisions)} decisions, {len(errors)} problems ({len(open_seqs)} open)",
        "", "**Needs your attention**", "", *([f"- {a}" for a in attention] or ["Nothing right now."]), "",
        "## Progress", "",
    ]
    rows = []
    for number, name in enumerate(names, 1):
        approval = next((d for d in reversed(decisions) if d["stage"] == name and not d.get("task")), None)
        status = "In progress" if name == current and state["stages"][name] == "pending" else STAGE_WORDS[state["stages"][name]]
        rows.append([number, STAGE_NAMES[name], status,
                     when(approval) if approval and state["stages"][name] == "passed" else ""])
    lines += [*table(["Step", "Stage", "Status", "Approved"], rows), "", *task_sections(tasks)]
    lines += [
              "## Problems and how they were handled", "",
              *table(["No.", "When", "What happened", "Detail", "How it was handled"],
                     [[e["seq"], when(e), PROBLEMS[e["type"]], plain(e.get("message") or e.get("comment"), 90),
                       cell(handling(e, events, open_seqs, actions), 200)] for e in errors], "No problems so far."), ""]
    if hook_errors:
        lines += ["Some events could not be recorded:", "", *[f"- {cell(h)}" for h in hook_errors], ""]
    lines += ["## Approvals", "",
              "\"Your message\" shows whether something you typed backs the approval.", "",
              *table(["When", "What", "Decision", "By", "Words", "Your message"],
                     [[when(d), label(d), d["decision"].replace("_", " "), cell(d["by"]), plain(d["comment"], 90),
                       backing_message(d, events)] for d in decisions]), "",
              "## What happened, in order", ""]
    day = None
    for event, text in story(events, runs, open_seqs, actions):
        date = local(event).strftime("%d %B %Y")
        if date != day:
            lines += ([""] if day else []) + [f"### {date}", ""]
            day = date
        lines.append(f"- {local(event):%H:%M}  {text}")
    return "\n".join(lines) + "\n"
