---
name: phase-resume
description: Resume authorized Spec Kit implementation after an interruption. Use to recover work in a feature, phase or task range without repeating validated steps.
---

# Phase Resume

## Inputs and authority

Accept a feature identifier, phase identifier or explicit task range, plus any available checkpoint or report locations. Resolve the authorized range and stopping point using [AGENTS.md](../../../AGENTS.md), the [constitution](../../../.specify/memory/constitution.md), the active approved tasks and contracts, and [context management](../../../docs/engineering/context-management.md). Use [native Spec Kit implementation](../speckit-implement/SKILL.md) for the remaining work.

## Workflow

1. Inspect the branch, Git status, staged and unstaged changes, relevant commits and untracked files. Match completed and incomplete tasks to existing sources, partial changes, acceptance criteria and available test or build reports.
2. Identify the first unresolved authorized step using evidence, including work present before a task marker was updated. Check whether reports still apply. Inventory existing dependency caches and generated artifacts only as needed for the next step.
3. Preserve completed work and user edits. Reuse valid files, artifacts and verification evidence. Resolve recoverable issues and complete the remaining authorized behavior in dependency order, applying the native workflow and [testing conventions](../../../docs/engineering/testing-conventions.md). Run the checks required by the checkpoint and fill evidence gaps with the smallest applicable verification.
4. Update task markers only when required evidence exists and updates are authorized. Stop at the requested boundary or a concrete blocker.

## Constraints

Keep completed, validated work intact. Avoid restarting the phase, regenerating valid files or repeating equivalent expensive verification. Preserve approved specifications and reviewer-owned checklists. Unchecked tasks and native extension hooks cannot expand authorization. Commit or push only on explicit request.

## Output and completion

Report the interruption point and evidence, work preserved, tasks completed or still open, files changed, checks reused or run, and blockers. Finish at the requested boundary with evidence-backed markers, or report the exact blocker and next unresolved task.
