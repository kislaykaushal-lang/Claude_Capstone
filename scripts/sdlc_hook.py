"""Claude Code hook: record agent calls and user messages in the audit log, and
block a specialist agent whose stage gate is not satisfied (exit code 2)."""
import json
import sys

sys.dont_write_bytecode = True

import sdlc_report
import sdlc_state as sdlc
from sdlc_errors import classify, redact

# implementation-agent also writes the plan, so its gate is the planning gate.
AGENT_STAGES = {}
for _stage, _agent, _ in sdlc.STAGES:
    AGENT_STAGES.setdefault(_agent, _stage)


def pending_dispatch(events, agent):
    """The gate-checked CLI dispatch that no agent call has used yet."""
    pending = None
    for e in events:
        if e["type"] == "agent_started" and e["agent"] == agent:
            pending = None if e.get("source") == "hook" else e
    return pending


def handle(data):
    event = data.get("hook_event_name")
    branch = sdlc.current_branch()
    tool_input = data.get("tool_input") or {}

    if event == "UserPromptSubmit":
        prompt = data.get("prompt", "")[:4000]
        kind = sdlc_report.message_kind({"comment": prompt})
        sdlc.append(branch, kind, by="user" if kind == "user_comment" else "claude-code", comment=prompt)
    elif event == "PreToolUse":
        agent = tool_input.get("subagent_type") or "general-purpose"
        stage = AGENT_STAGES.get(agent)
        description = tool_input.get("description")
        if stage and branch.startswith("feature/"):
            events, _ = sdlc.load(sdlc.work_dir(branch))
            # implementation-agent plans first; once the plan is approved it writes code.
            if agent == "implementation-agent" and sdlc.stage_status(events, branch)["impl-plan"] == "passed":
                stage = "implementation"
            reason = sdlc.gate(events, stage, branch)
            if not reason and stage == "implementation" and not pending_dispatch(events, agent):
                reason = "dispatch an approved task first (dispatch --stage implementation --task <id>)"
            if reason:
                sdlc.append(branch, "agent_blocked", agent=agent, stage=stage, comment=reason)
                print(f"SDLC gate: {agent} may not run yet. {reason}.", file=sys.stderr)
                return 2
        sdlc.append(branch, "agent_started", agent=agent, stage=stage, description=description, source="hook",
                    message=tool_input.get("prompt", "")[:2000])
    elif event == "SubagentStop":
        agent = data.get("agent_type")
        if not agent:  # Internal helpers stop without a type; they are not agent calls.
            return 0
        events, _ = sdlc.load(sdlc.work_dir(branch))
        stage = next((e.get("stage") for e in reversed(events)
                      if e["type"] == "agent_started" and e["agent"] == agent), AGENT_STAGES.get(agent))
        sdlc.append(branch, "agent_completed", agent=agent, stage=stage,
                    comment=(data.get("last_assistant_message") or "")[:2000])
    elif event == "PostToolUseFailure":
        message = str(data.get("error", "unknown error"))[:2000]
        kind = {"class": classify(message)}
        tool = data.get("tool_name")
        if tool in ("Agent", "Task"):
            agent = tool_input.get("subagent_type") or "general-purpose"
            sdlc.append(branch, "agent_failed", agent=agent, stage=AGENT_STAGES.get(agent), message=message, **kind)
        else:  # Recorded for the audit trail; an ordinary tool error does not block a stage.
            sdlc.append(branch, "tool_error", tool=tool, by_agent=data.get("agent_type"), message=message,
                        description=str(tool_input.get("command") or tool_input.get("file_path") or "")[:500], **kind)
    return 0


def record_hook_error(error):
    """Last resort when the audit log itself cannot be written."""
    try:
        directory = sdlc.work_dir(sdlc.current_branch())
        directory.mkdir(parents=True, exist_ok=True)
        with open(directory / "hook-errors.log", "a", encoding="utf-8") as log:
            log.write(redact(f"{type(error).__name__}: {error}") + "\n")
    except OSError:
        pass


def main():
    data = {}
    try:
        data = json.load(sys.stdin)
        return handle(data)
    except Exception as error:
        record_hook_error(error)
        print(f"sdlc hook could not record this event: {redact(str(error))}", file=sys.stderr)
        agent = (data.get("tool_input") or {}).get("subagent_type")
        # The gate fails closed: an unreadable log must not let a specialist agent run.
        return 2 if data.get("hook_event_name") == "PreToolUse" and agent in AGENT_STAGES else 1


if __name__ == "__main__":
    sys.exit(main())
