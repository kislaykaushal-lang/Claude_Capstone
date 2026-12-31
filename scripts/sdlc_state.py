"""Event-sourced SDLC state. audit-log.json is the only source of truth;
state.json and report.md are regenerated from it and never edited by hand."""
import argparse
import contextlib
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import time
from datetime import datetime, timezone
from pathlib import Path

sys.dont_write_bytecode = True
import sdlc_report
from sdlc_errors import MAX_TRANSIENT_ATTEMPTS, classify, redact

STAGES = [
    ("requirements", "requirements-agent", "requirements.md"),
    ("architecture", "architecture-agent", "architecture.md"),
    ("design-review", "design-review-agent", "design-review.md"),
    ("impl-plan", "implementation-agent", "impl-plan.md"),
    ("implementation", "implementation-agent", None),
    ("code-review", "code-review-agent", "code-review-report.md"),
    ("verification", "verification-agent", "verification-report.md"),
    ("pr", "pr-agent", "pr-description.md"),
]
NAMES = [s[0] for s in STAGES]
ARTIFACTS = {name: artifact for name, _, artifact in STAGES}
DECISIONS = ("approved", "rejected", "changes_requested")
FAILURES = ("agent_failed", "command_failed")
MAX_TASK_ROUNDS = 4  # one implementation and three fix rounds
ACTIONS = {
    "transient": f"retry, at most {MAX_TRANSIENT_ATTEMPTS} attempts, then ask a human",
    "permission": "do not retry; grant the access named in the error",
    "other": "do not retry; fix the cause",
}


def root():
    return Path(os.environ.get("SDLC_ROOT") or Path(__file__).resolve().parent.parent)


def current_branch():
    out = subprocess.run(["git", "branch", "--show-current"], cwd=root(), capture_output=True, text=True)
    return out.stdout.strip() or "detached"


def item_dir(branch):
    return root() / "docs" / "work-items" / re.sub(r"[^A-Za-z0-9._-]+", "-", branch.removeprefix("feature/"))


def work_dir(branch):
    return item_dir(branch) / "audit"


def artifact_path(stage, branch):
    return item_dir(branch) / ARTIFACTS[stage] if ARTIFACTS[stage] else None


def artifact_hash(stage, branch):
    path = artifact_path(stage, branch)
    if not path or not path.is_file():
        return None
    return hashlib.sha256(path.read_bytes().replace(b"\r\n", b"\n")).hexdigest()


@contextlib.contextmanager
def locked(directory):
    directory.mkdir(parents=True, exist_ok=True)
    lock = directory / ".lock"
    deadline = time.time() + 10
    while True:
        try:
            os.close(os.open(lock, os.O_CREAT | os.O_EXCL))
            break
        except (FileExistsError, PermissionError):
            with contextlib.suppress(FileNotFoundError):
                if time.time() - lock.stat().st_mtime > 30:
                    lock.unlink()
                    continue
            if time.time() > deadline:
                raise TimeoutError(f"audit log is locked: {lock}")
            time.sleep(0.05)
    try:
        yield
    finally:
        lock.unlink(missing_ok=True)


def _read(path):
    events = json.loads(path.read_text(encoding="utf-8"))["events"]
    if [e["seq"] for e in events] != list(range(1, len(events) + 1)):
        raise ValueError("event sequence is broken")
    return events


def load(directory):
    """Return (events, restored_from_backup)."""
    log, backup = directory / "audit-log.json", directory / "audit-log.json.bak"
    if not log.exists() and not backup.exists():
        return [], False
    try:
        return _read(log), False
    except (OSError, ValueError, KeyError, TypeError):
        # Never fall back to an empty log: a missing or bad backup must raise.
        events = _read(backup)
        if log.exists():
            shutil.copyfile(log, directory / "audit-log.json.corrupt")
        return events, True


def _write(path, text):
    tmp = path.with_name(path.name + ".tmp")
    tmp.write_text(text, encoding="utf-8")
    os.replace(tmp, path)


def make_event(events, kind, **data):
    event = {"seq": len(events) + 1, "ts": datetime.now(timezone.utc).isoformat(timespec="seconds"), "type": kind}
    for key, value in data.items():
        if value is not None:
            event[key] = redact(value) if isinstance(value, str) else value
    events.append(event)
    return event


def append(branch, kind, **data):
    directory = work_dir(branch)
    with locked(directory):
        events, restored = load(directory)
        log = directory / "audit-log.json"
        if restored:
            make_event(events, "state_restored", comment="audit-log.json was corrupt; restored from backup")
        elif log.exists():
            shutil.copyfile(log, directory / "audit-log.json.bak")
        event = make_event(events, kind, **data)
        _write(log, json.dumps({"version": 1, "branch": branch, "events": events}, indent=2))
        write_views(directory, branch, events)
    return event


def open_failures(events):
    resolved = {e["failure_seq"] for e in events if e["type"] == "failure_resolved"}
    result = []
    for e in events:
        if e["type"] not in FAILURES or e["seq"] in resolved:
            continue
        retried_ok = e["class"] == "transient" and any(
            x["type"] in ("agent_completed", "command_succeeded") and x["agent"] == e["agent"] and x["seq"] > e["seq"] for x in events
        )
        if not retried_ok:
            result.append(e)
    return result


def running_agents(events):
    running, dispatched = [], []
    for e in events:
        if e["type"] == "agent_started":
            # The hook sees the same call a CLI dispatch announced; count it once.
            if e.get("source") == "hook" and e["agent"] in dispatched:
                dispatched.remove(e["agent"])
                continue
            if e.get("source") != "hook":
                dispatched.append(e["agent"])
            running.append(e["agent"])
        elif e["type"] in ("agent_completed", "agent_failed") and e["agent"] in running:
            running.remove(e["agent"])
    return running


def stage_status(events, branch):
    """Map each stage to passed | stale | rework | pending."""
    result, upstream_change = {}, 0
    for name in NAMES:
        decisions = [e for e in events if e["type"] == "decision" and e["stage"] == name and not e.get("task")]
        work = [e["seq"] for e in events if e["type"] == "agent_completed" and e.get("stage") == name]
        last = decisions[-1] if decisions else None
        if not last:
            status = "pending"
        elif last["decision"] != "approved":
            status = "pending" if work and work[-1] > last["seq"] else "rework"
        elif upstream_change > last["seq"] or last.get("artifact_sha256") != artifact_hash(name, branch):
            status = "stale"
        else:
            status = "passed"
        result[name] = status
        upstream_change = max([upstream_change] + work + [d["seq"] for d in decisions])
    return result


def compute(events, branch):
    stages = stage_status(events, branch)
    current = next((n for n in NAMES if stages[n] != "passed"), None)
    failures, running = open_failures(events), running_agents(events)
    agent = dict((s[0], s[1]) for s in STAGES).get(current)

    if events and events[-1]["type"] == "run_stopped":
        status, reason, step = "stopped", events[-1].get("comment"), "resume the run"
    elif failures:
        failure = failures[0]
        attempts = sum(1 for f in failures if f["agent"] == failure["agent"] and f["class"] == "transient")
        if failure["class"] == "transient" and attempts < MAX_TRANSIENT_ATTEMPTS:
            status, step = "retry", f"retry {failure['agent']} (attempt {attempts + 1} of {MAX_TRANSIENT_ATTEMPTS})"
        else:
            status = "blocked"
            step = ("grant the access named in the error, then" if failure["class"] == "permission" else "fix the cause, then") + \
                f" record: resolve --failure {failure['seq']}"
        reason = f"{failure['class']} failure from {failure['agent']}: {failure['message']}"
    elif running:
        status, reason, step = "running", "waiting for " + ", ".join(running), "wait for the agent to finish"
    elif current is None:
        status, reason, step = "complete", None, "nothing"
    elif stages[current] == "rework":
        status, reason, step = "rework", f"{current} was not approved", f"rework {current} with {agent}"
    elif stages[current] == "stale":
        status, reason, step = "stale_approval", f"{current} changed after it was approved", f"review and approve {current} again"
    elif current == "implementation" and any(e.get("task") for e in events):
        status, reason = "awaiting_approval", "no agent is running; tasks are built one at a time"
        step = "approve the next task, or accept the implementation once every planned task is done"
    elif any(e["type"] == "agent_completed" and e.get("stage") == current for e in events):
        status, reason, step = "awaiting_approval", f"{current} has no approval", f"human decision on {current}"
    else:
        status, reason, step = "ready", None, f"dispatch {agent} for {current}"

    return {
        "current_stage": current, "status": status, "blocking_reason": reason, "next_step": step,
        "stages": stages, "running_agents": running,
        "open_failures": [f["seq"] for f in failures], "events": len(events),
    }


def gate(events, stage, branch, task=None):
    """Return the reason this stage may not be dispatched, or None."""
    stages = stage_status(events, branch)
    for earlier in NAMES[: NAMES.index(stage)]:
        # Implementation is approved per task, so review may start once one task is done.
        if stage == "code-review" and earlier == "implementation":
            if not any(e["type"] == "agent_completed" and e.get("stage") == "implementation" for e in events):
                return "no implementation task has completed"
            continue
        if stages[earlier] != "passed":
            return f"{earlier} is {stages[earlier]}; it needs a current human approval"
    if stage == "implementation" and task is not None:
        approvals = [e for e in events if e["type"] == "decision" and e["stage"] == stage and e.get("task") == task]
        if not approvals or approvals[-1]["decision"] != "approved":
            return f"task {task} is not approved"
        since = approvals[-1]["seq"]
        rounds = sum(1 for e in events if e["type"] == "agent_started" and e.get("task") == task and e["seq"] > since)
        if rounds >= MAX_TASK_ROUNDS:
            return f"task {task} used {MAX_TASK_ROUNDS} rounds; a human must approve it again"
    failures = open_failures(events)
    transient = [f["agent"] for f in failures if f["class"] == "transient"]
    blocking = [f for f in failures
                if f["class"] != "transient" or transient.count(f["agent"]) >= MAX_TRANSIENT_ATTEMPTS]
    if blocking:
        return f"unresolved {blocking[0]['class']} failure (event {blocking[0]['seq']})"
    return None


def write_views(directory, branch, events):
    """Regenerate state.json, report.md and details.md from the events."""
    state = compute(events, branch)
    errors_file = directory / "hook-errors.log"
    hook_errors = errors_file.read_text(encoding="utf-8").splitlines()[-20:] if errors_file.is_file() else []
    open_seqs = {f["seq"] for f in open_failures(events)}
    _write(directory / "state.json", json.dumps({"branch": branch, **state}, indent=2))
    plan_file = artifact_path("impl-plan", branch)
    plan = sdlc_report.plan_tasks(plan_file.read_text(encoding="utf-8")) if plan_file.is_file() else []
    _write(directory / "report.md", sdlc_report.build(branch, events, state, open_seqs, ACTIONS, hook_errors, plan))
    _write(directory / "details.md", sdlc_report.details(branch, events, state, open_seqs, ACTIONS, hook_errors))


def run_command(branch, stage, command, timeout):
    """Run a safe-to-repeat command, retrying transient failures only."""
    name = "exec:" + " ".join(command[:2])
    delay = float(os.environ.get("SDLC_RETRY_DELAY", "2"))
    for attempt in range(1, MAX_TRANSIENT_ATTEMPTS + 1):
        try:
            out = subprocess.run(command, cwd=root(), capture_output=True, text=True, errors="replace",
                                 timeout=timeout)
            error = None if out.returncode == 0 else \
                f"exit {out.returncode}: {(out.stderr or out.stdout).strip()[-1500:]}"
        except subprocess.TimeoutExpired:
            error = f"command timed out after {timeout}s"
        except OSError as failure:
            error = f"could not run: {failure}"
        if error is None:
            append(branch, "command_succeeded", agent=name, stage=stage)
            return 0
        kind = classify(error)
        append(branch, "command_failed", agent=name, stage=stage, message=error, **{"class": kind})
        print(f"attempt {attempt} failed ({kind}): {redact(error)}. {ACTIONS[kind]}.", file=sys.stderr)
        if kind != "transient" or attempt == MAX_TRANSIENT_ATTEMPTS:
            return 1
        time.sleep(delay * attempt)


def main(argv=None):
    parser = argparse.ArgumentParser(prog="sdlc_state")
    parser.add_argument("--branch", help="defaults to the current git branch")
    sub = parser.add_subparsers(dest="command", required=True)

    def command(name, *options):
        p = sub.add_parser(name)
        for flag, kwargs in options:
            p.add_argument(flag, **kwargs)

    req, opt = {"required": True}, {}
    stage = ("--stage", {"required": True, "choices": NAMES})
    command("start", ("--title", req))
    command("dispatch", stage, ("--task", opt), ("--description", opt))
    command("result", stage, ("--status", {"required": True, "choices": ["completed", "failed"]}),
            ("--message", opt), ("--agent", opt))
    command("decision", stage, ("--decision", {"required": True, "choices": DECISIONS}),
            ("--by", req), ("--comment", req), ("--task", opt))
    command("resolve", ("--failure", {"required": True, "type": int}), ("--by", req), ("--comment", req))
    command("stop", ("--comment", req))
    command("resume", ("--comment", req))
    command("status")
    command("report")
    command("task-done", ("--task", req), ("--comment", req))
    command("exec", stage, ("--timeout", {"type": int, "default": 600}), ("cmd", {"nargs": argparse.REMAINDER}))
    args = parser.parse_args(argv)

    branch = args.branch or current_branch()
    events, _ = load(work_dir(branch))
    agents = dict((s[0], s[1]) for s in STAGES)

    def refuse(reason):
        append(branch, "command_refused", agent=f"cli:{args.command}", comment=reason)
        print(f"refused: {reason}", file=sys.stderr)
        return 1

    for name in ("by", "comment"):
        if hasattr(args, name) and not getattr(args, name).strip():
            return refuse(f"--{name} must not be blank")

    code = 0
    if args.command == "report":
        with locked(work_dir(branch)):
            write_views(work_dir(branch), branch, load(work_dir(branch))[0])
    elif args.command == "task-done":
        if not any(e["type"] == "agent_started" and e.get("task") == args.task for e in events):
            return refuse(f"task {args.task} was never dispatched")
        if any(r["task"] == args.task and r["outcome"] == "running" for r in sdlc_report.agent_runs(events)):
            return refuse(f"an agent is still working on task {args.task}")
        append(branch, "task_completed", task=args.task, comment=args.comment)
    elif args.command == "exec":
        cmd = args.cmd[1:] if args.cmd[:1] == ["--"] else args.cmd
        if not cmd:
            return refuse("exec needs a command after --")
        code = run_command(branch, args.stage, cmd, args.timeout)
    elif args.command == "start":
        append(branch, "run_started", description=args.title)
    elif args.command == "dispatch":
        if args.stage == "implementation" and not args.task:
            return refuse("implementation is dispatched one approved task at a time (--task)")
        reason = gate(events, args.stage, branch, args.task)
        if reason:
            return refuse(reason)
        append(branch, "agent_started", agent=agents[args.stage], stage=args.stage, task=args.task,
               description=args.description)
    elif args.command == "result":
        if args.status == "failed" and not args.message:
            return refuse("a failure needs --message with the exact error")
        data = {"agent": args.agent or agents[args.stage], "stage": args.stage, "message": args.message}
        if args.status == "failed":
            data["class"] = classify(args.message)
        append(branch, f"agent_{args.status}", **data)
    elif args.command == "decision":
        if args.decision == "approved" and not args.task:
            reason = gate(events, args.stage, branch)
            if reason:
                return refuse(reason)
            if ARTIFACTS[args.stage] and not artifact_hash(args.stage, branch):
                return refuse(f"{artifact_path(args.stage, branch)} does not exist")
        append(branch, "decision", stage=args.stage, task=args.task, decision=args.decision, by=args.by,
               comment=args.comment, artifact_sha256=None if args.task else artifact_hash(args.stage, branch))
    elif args.command == "resolve":
        if args.failure not in [f["seq"] for f in open_failures(events)]:
            return refuse(f"event {args.failure} is not an open failure")
        append(branch, "failure_resolved", failure_seq=args.failure, by=args.by, comment=args.comment)
    elif args.command in ("stop", "resume"):
        append(branch, "run_stopped" if args.command == "stop" else "run_resumed", comment=args.comment)

    events, _ = load(work_dir(branch))
    print(json.dumps({"branch": branch, **compute(events, branch)}, indent=2))
    return code


if __name__ == "__main__":
    try:
        sys.exit(main())
    except Exception as error:
        with contextlib.suppress(Exception):
            append(current_branch(), "internal_error", agent="cli", message=f"{type(error).__name__}: {error}",
                   **{"class": classify(str(error))})
        print(f"sdlc_state failed: {redact(str(error))}", file=sys.stderr)
        sys.exit(1)
