---
name: phase-validation
description: Validate a completed Spec Kit phase or task range using scoped review and verification evidence. Use before declaring a phase ready.
---

# Phase Validation

## Inputs and authority

Accept a feature identifier, phase identifier or explicit task range. Resolve the exact range and Git baseline from the request and active feature artifacts. Use [AGENTS.md](../../../AGENTS.md), the [constitution](../../../.specify/memory/constitution.md), [context management](../../../docs/engineering/context-management.md) and [testing conventions](../../../docs/engineering/testing-conventions.md). Read the approved tasks, applicable contracts, acceptance criteria and verification plan for the selected checkpoint.

## Workflow

1. Compare task descriptions and markers with the implementation, staged and unstaged diffs, relevant commits and new files. Match each in-scope requirement to its implementation and evidence. Identify any changes beyond scope.
2. Apply the relevant criteria from [Java](../java-code-review/SKILL.md), [architecture](../architecture-review/SKILL.md), [security](../security-review/SKILL.md) and [test quality](../test-quality-review/SKILL.md) in one review. Load only relevant sections. Use the same evidence across checks and avoid separate reviews or subagents.
3. Check evidence against the reviewed changes, required cohort, inputs and freshness rules. Reuse valid reports. Run targeted verification if evidence is missing, stale or insufficient and the scope allows it. If the checkpoint mandates a broader run, require that evidence for acceptance.
4. Distinguish completed requirements, later assigned work, actual gate results, controlled gate tests and unverified claims. A controlled test can prove its oracle or rejection case. Actual gate credit requires the evidence specified at this checkpoint.

## Constraints

Preserve code, configuration, task markers and reviewer-owned checklists. Keep verification within the authorized scope and preserve existing evidence. Do not commit or push.

## Output and completion

- **PASS** when phase requirements and required evidence are complete.
- **PASS WITH RESERVATIONS** when required evidence is complete and nonblocking concerns remain.
- **FAIL** when a required item is incomplete, a gate fails or mandatory evidence is missing.

Report the feature and task range, verdict, evidence by affected task, deferred work, blockers and next-phase readiness. Use **ID | CRITICAL, HIGH, MEDIUM or LOW | file:line | affected tasks | issue | evidence and authority | recommended correction** for actual findings. Finish when every in-scope requirement has an evidence status and all remaining gaps are explicit.
