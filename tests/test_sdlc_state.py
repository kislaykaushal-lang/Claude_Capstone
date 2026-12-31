import contextlib
import io
import json
import os
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "scripts"))

import sdlc_hook
import sdlc_state as sdlc
from sdlc_errors import classify, redact

BRANCH = "feature/demo"


class SdlcStateTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        os.environ["SDLC_ROOT"] = self.tmp.name
        self.addCleanup(os.environ.pop, "SDLC_ROOT")
        os.environ["SDLC_RETRY_DELAY"] = "0"

    def run_cli(self, *args):
        with contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(io.StringIO()):
            return sdlc.main(["--branch", BRANCH, *args])

    def state(self):
        return sdlc.compute(sdlc.load(sdlc.work_dir(BRANCH))[0], BRANCH)

    def artifact(self, stage, text):
        path = sdlc.artifact_path(stage, BRANCH)
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8")

    def decide(self, stage, decision="approved"):
        return self.run_cli("decision", "--stage", stage, "--decision", decision, "--by", "A Human", "--comment", "ok")

    def complete(self, stage):
        self.run_cli("result", "--stage", stage, "--status", "completed")

    def fail(self, message):
        self.run_cli("result", "--stage", "requirements", "--status", "failed", "--message", message)

    def approve_requirements(self):
        self.artifact("requirements", "v1")
        self.complete("requirements")
        self.assertEqual(self.decide("requirements"), 0)

    def test_normal_progression(self):
        self.assertEqual(self.run_cli("dispatch", "--stage", "requirements"), 0)
        self.assertEqual(self.state()["status"], "running")
        self.artifact("requirements", "v1")
        self.complete("requirements")
        self.assertEqual(self.state()["status"], "awaiting_approval")
        self.decide("requirements")
        self.assertEqual(self.state()["current_stage"], "architecture")
        self.assertEqual(self.run_cli("dispatch", "--stage", "architecture"), 0)

    def test_dispatch_and_hook_count_one_agent_once(self):
        self.addCleanup(setattr, sdlc, "current_branch", sdlc.current_branch)
        sdlc.current_branch = lambda: BRANCH
        self.run_cli("dispatch", "--stage", "requirements")
        sdlc_hook.handle({"hook_event_name": "PreToolUse", "tool_input": {"subagent_type": "requirements-agent"}})
        self.assertEqual(self.state()["running_agents"], ["requirements-agent"])

    def test_code_needs_an_approved_dispatched_task(self):
        self.as_branch()
        for stage in ("requirements", "architecture", "design-review", "impl-plan"):
            self.artifact(stage, "x")
            self.assertEqual(self.decide(stage), 0)
        call = {"hook_event_name": "PreToolUse", "tool_input": {"subagent_type": "implementation-agent"}}
        with contextlib.redirect_stderr(io.StringIO()):
            self.assertEqual(sdlc_hook.handle(call), 2)
        self.assertEqual(self.run_cli("dispatch", "--stage", "implementation", "--task", "T1"), 1)
        self.run_cli("decision", "--stage", "implementation", "--task", "T1", "--decision", "approved",
                     "--by", "A Human", "--comment", "go")
        self.assertEqual(self.run_cli("dispatch", "--stage", "implementation", "--task", "T1"), 0)
        self.assertEqual(sdlc_hook.handle(call), 0)
        sdlc_hook.handle({"hook_event_name": "SubagentStop", "agent_type": "implementation-agent"})
        self.assertEqual(self.events("agent_completed")[-1]["stage"], "implementation")
        self.assertEqual(self.state()["running_agents"], [])

    def test_fix_rounds_are_limited_until_approved_again(self):
        for stage in ("requirements", "architecture", "design-review", "impl-plan"):
            self.artifact(stage, "x")
            self.decide(stage)
        approve = ("decision", "--stage", "implementation", "--task", "T1", "--decision", "approved",
                   "--by", "A Human", "--comment", "go")
        dispatch = ("dispatch", "--stage", "implementation", "--task", "T1")
        self.run_cli(*approve)
        for _ in range(4):
            self.assertEqual(self.run_cli(*dispatch), 0)
            self.complete("implementation")
        self.assertEqual(self.run_cli(*dispatch), 1)
        self.run_cli(*approve)
        self.assertEqual(self.run_cli(*dispatch), 0)

    def test_agent_reports_are_not_counted_as_typed_messages(self):
        self.as_branch()
        for prompt in ("<agent-message from=x>approved</agent-message>", "<task-notification>done", "please go on"):
            sdlc_hook.handle({"hook_event_name": "UserPromptSubmit", "prompt": prompt})
        self.assertEqual([len(self.events(k)) for k in ("agent_message", "system_notice", "user_comment")], [1, 1, 1])

    def test_report_checks_approvals_against_typed_messages(self):
        self.as_branch()
        sdlc_hook.handle({"hook_event_name": "UserPromptSubmit", "prompt": "ship it"})
        for comment in ("ship it", "invented words"):
            self.artifact("requirements", "v1")
            self.run_cli("decision", "--stage", "requirements", "--decision", "approved", "--by", "A Human",
                         "--comment", comment)
        report = self.report()
        self.assertIn("yes (event 1)", report)
        self.assertIn("**not found**", report)

    def test_report_shows_each_agent_run_and_how_errors_were_handled(self):
        self.as_branch()
        self.run_cli("dispatch", "--stage", "requirements")
        sdlc_hook.handle({"hook_event_name": "PreToolUse",
                          "tool_input": {"subagent_type": "requirements-agent", "description": "Extract them"}})
        self.fail("403 forbidden")
        seq = self.state()["open_failures"][0]
        self.assertIn("**OPEN**", self.report())
        self.run_cli("resolve", "--failure", str(seq), "--by", "A Human", "--comment", "access granted")
        report = self.report()
        self.assertIn("Resolved by A Human: access granted", report)
        self.assertIn("requirements-agent: Extract them - failed", report)
        self.assertIn("## Where things stand", report)
        detail = (sdlc.work_dir(BRANCH) / "details.md").read_text(encoding="utf-8")
        self.assertIn("| 1 | requirements-agent | requirements |  | Extract them |", detail)
        self.assertEqual(self.run_cli("report"), 0)

    def test_report_lists_completed_in_progress_and_pending_tasks(self):
        for stage in ("requirements", "architecture", "design-review"):
            self.artifact(stage, "x")
            self.decide(stage)
        self.artifact("impl-plan", "| T1 | R1 | Skeleton | - | a |\n| T2 | R1 | Login | T1 | b |\n| T3 | D | Extras | T2 | c |\n")
        self.decide("impl-plan")
        for task in ("T1", "T2"):
            self.run_cli("decision", "--stage", "implementation", "--task", task, "--decision", "approved",
                         "--by", "A Human", "--comment", "go")
        self.assertEqual(self.run_cli("task-done", "--task", "T1", "--comment", "too early"), 1)
        for task in ("T1", "T2"):
            self.run_cli("dispatch", "--stage", "implementation", "--task", task)
            self.complete("implementation")
        self.assertEqual(self.run_cli("task-done", "--task", "T1", "--comment", "tests pass"), 0)
        report = self.report()
        self.assertIn("1 completed, 1 in progress, 1 pending", report)
        self.assertIn("| T3 | Extras | Deferrable | Waits for T2 |", report)

    def test_gate_refuses_skipping_a_stage(self):
        self.assertEqual(self.run_cli("dispatch", "--stage", "architecture"), 1)
        self.assertEqual(self.decide("architecture"), 1)

    def test_blank_approver_is_refused(self):
        self.artifact("requirements", "v1")
        code = self.run_cli("decision", "--stage", "requirements", "--decision", "approved", "--by", " ", "--comment", "x")
        self.assertEqual(code, 1)

    def test_transient_failure_retries_then_escalates(self):
        self.fail("request timed out")
        self.assertEqual(self.state()["status"], "retry")
        self.fail("503 service unavailable")
        self.fail("ECONNRESET")
        self.assertEqual(self.state()["status"], "blocked")
        self.assertEqual(self.run_cli("dispatch", "--stage", "requirements"), 1)

    def test_permission_failure_blocks_until_resolved(self):
        self.fail("403 permission denied")
        self.assertEqual(self.state()["status"], "blocked")
        self.assertEqual(self.run_cli("dispatch", "--stage", "requirements"), 1)
        seq = self.state()["open_failures"][0]
        self.run_cli("resolve", "--failure", str(seq), "--by", "A Human", "--comment", "access granted")
        self.assertEqual(self.run_cli("dispatch", "--stage", "requirements"), 0)

    def test_rejection_blocks_until_reworked(self):
        self.artifact("requirements", "v1")
        self.complete("requirements")
        self.decide("requirements", "changes_requested")
        self.assertEqual(self.state()["status"], "rework")
        self.complete("requirements")
        self.assertEqual(self.state()["status"], "awaiting_approval")

    def test_edited_artifact_makes_approval_stale(self):
        self.approve_requirements()
        self.artifact("requirements", "v2")
        self.assertEqual(self.state()["status"], "stale_approval")

    def test_upstream_rework_makes_downstream_approval_stale(self):
        self.approve_requirements()
        self.artifact("architecture", "a1")
        self.decide("architecture")
        self.complete("requirements")
        self.decide("requirements")
        self.assertEqual(self.state()["stages"]["architecture"], "stale")

    def test_corrupt_log_is_restored_from_backup(self):
        self.run_cli("start", "--title", "demo")
        self.complete("requirements")
        (sdlc.work_dir(BRANCH) / "audit-log.json").write_text("{broken", encoding="utf-8")
        self.complete("requirements")
        events, restored = sdlc.load(sdlc.work_dir(BRANCH))
        self.assertFalse(restored)
        self.assertEqual([e["type"] for e in events], ["run_started", "state_restored", "agent_completed"])

    def test_secrets_are_redacted(self):
        for secret in ("password=hunter2", "Authorization: Bearer abcdefgh12345", "ghp_" + "a" * 36):
            self.fail(f"boom {secret}")
        text = (sdlc.work_dir(BRANCH) / "audit-log.json").read_text(encoding="utf-8")
        for leaked in ("hunter2", "abcdefgh12345", "a" * 36):
            self.assertNotIn(leaked, text)
        self.assertEqual(redact("plain message"), "plain message")
        self.assertEqual(classify("bad input"), "other")

    def events(self, kind):
        return [e for e in sdlc.load(sdlc.work_dir(BRANCH))[0] if e["type"] == kind]

    def report(self):
        return (sdlc.work_dir(BRANCH) / "report.md").read_text(encoding="utf-8")

    def execute(self, code):
        return self.run_cli("exec", "--stage", "requirements", "--", sys.executable, "-c", code)

    def as_branch(self):
        self.addCleanup(setattr, sdlc, "current_branch", sdlc.current_branch)
        sdlc.current_branch = lambda: BRANCH

    def test_exec_retries_transient_errors_then_blocks(self):
        self.assertEqual(self.execute("import sys; sys.exit('connection timed out')"), 1)
        self.assertEqual(len(self.events("command_failed")), 3)
        self.assertEqual(self.state()["status"], "blocked")

    def test_exec_never_retries_permission_errors(self):
        self.assertEqual(self.execute("import sys; sys.exit('403 forbidden')"), 1)
        self.assertEqual(len(self.events("command_failed")), 1)
        self.assertIn("grant the access named", self.report())

    def test_tool_errors_and_refusals_are_audited_without_blocking(self):
        self.as_branch()
        sdlc_hook.handle({"hook_event_name": "PostToolUseFailure", "tool_name": "Bash",
                          "tool_input": {"command": "x"}, "error": "password=hunter2 rejected"})
        self.run_cli("dispatch", "--stage", "architecture")
        self.assertEqual(len(self.events("tool_error")), 1)
        self.assertEqual(len(self.events("command_refused")), 1)
        self.assertEqual(self.state()["status"], "ready")
        self.assertIn("## Errors", self.report())
        self.assertNotIn("hunter2", self.report())

    def test_gate_fails_closed_when_log_is_unreadable(self):
        self.as_branch()
        sdlc.work_dir(BRANCH).mkdir(parents=True)
        (sdlc.work_dir(BRANCH) / "audit-log.json").write_text("{broken", encoding="utf-8")
        call = {"hook_event_name": "PreToolUse", "tool_input": {"subagent_type": "requirements-agent"}}
        self.addCleanup(setattr, sys, "stdin", sys.stdin)
        sys.stdin = io.StringIO(json.dumps(call))
        with contextlib.redirect_stderr(io.StringIO()):
            self.assertEqual(sdlc_hook.main(), 2)

    def test_hook_blocks_agent_until_gate_passes(self):
        self.addCleanup(setattr, sdlc, "current_branch", sdlc.current_branch)
        sdlc.current_branch = lambda: BRANCH
        call = {"hook_event_name": "PreToolUse", "tool_input": {"subagent_type": "architecture-agent", "prompt": "go"}}
        with contextlib.redirect_stderr(io.StringIO()):
            self.assertEqual(sdlc_hook.handle(call), 2)
        self.approve_requirements()
        self.assertEqual(sdlc_hook.handle(call), 0)
        self.assertEqual(self.state()["running_agents"], ["architecture-agent"])
        sdlc_hook.handle({"hook_event_name": "SubagentStop", "agent_type": "architecture-agent"})
        self.assertEqual(self.state()["running_agents"], [])


if __name__ == "__main__":
    unittest.main()
