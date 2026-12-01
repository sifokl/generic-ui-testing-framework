# Context management

## Load information as needed

- Start with [AGENTS.md](../../AGENTS.md), branch and Git status, the authorized task range, and nearby instructions. Open the active Spec Kit documents required by the task. Load specialized guidance only when relevant.
- Search file names, headings, task IDs and symbols first with `rg` or an equivalent. Read the relevant sections, affected code, callers and neighboring tests. Expand the read when a contract, dependency or ambiguity needs more context. Reuse notes about unchanged sources within the session.
- Review changes through scoped Git diffs, staged diffs and status. Inspect untracked files that belong to the work. Look at summaries first and expand only the relevant hunks.
- Keep command output bounded. For logs, inspect the first relevant error, its causes and surrounding lines, then check the build summary and suite reports. Keep full logs available in build outputs when they are needed as evidence. Avoid repeating large outputs in conversation.
- Handle related work in one session by default. Use subagents only when authorized and when independent work materially benefits from delegation. Give each a bounded scope and request concise evidence.

## Keep the verification loop small

- Use the repository Maven Wrapper and select the affected module, required upstream modules and relevant Surefire or Failsafe cases for feedback. Confirm discovery in the reports. For Failsafe, include the required packaging and verification lifecycle stages.
- Reuse evidence when it covers the same changes, inputs, configuration and required cohort, with current prerequisites where freshness matters. Repeat a run when changes invalidate it or the approved checkpoint requires new evidence.
- Reuse verified dependency caches, trusted mirrors and already provisioned pinned browser artifacts. Use offline builds when prerequisites are cached and the run permits it. Diagnose the specific missing artifact or stale input before downloading or rebuilding.
- Avoid builds for documentation-only changes when no build validation applies. Follow the active verification plan for clean runs, freshness, coverage and acceptance gates. Time or context savings never reduce mandatory verification or security requirements.

## Resume from evidence

- At a checkpoint, retain the task IDs, relevant changes, command or report locations, results and unresolved blockers in the existing task or session record as appropriate. Mark completed work only where the workflow authorizes it and its evidence is available.
- On resume, inspect the branch, working tree, staged changes, approved task markers and recent evidence. Check for changes since verification and reconcile any in-progress edits with the current objective. Preserve completed work and user edits. Resume the next authorized unresolved step.
- Report the outcome, tasks and files changed, checks actually run or reused, and outstanding blockers. Include test counts or links to evidence when they matter. Keep reports compact enough to serve as a resumption checkpoint.
