---
name: java-code-review
description: Review Java changes for concrete code and contract defects. Use for a read-only Java review of a diff, module or task range.
---

# Java Code Review

## Inputs and authority

Use the requested diff, commit range, paths or tasks and any available evidence. Follow [AGENTS.md](../../../AGENTS.md), the [constitution](../../../.specify/memory/constitution.md), and [context management](../../../docs/engineering/context-management.md). Load [Java conventions](../../../docs/engineering/java-conventions.md), the active data model and contracts only where relevant.

## Workflow

1. Confirm the scope and baseline. Start with Git status and a scoped diff, then inspect relevant surrounding code or reports.
2. Trace changed entry points, callers and representative tests. Check whether names, package placement and Java 21 idioms make behavior and ownership clear.
3. Check invariants, defensive copies, exact-value semantics, and separation of immutable definitions from runtime state. Follow exceptions through classification, interruption and cleanup.
4. Assess complexity, duplication and coupling using Clean Code, SOLID, KISS, DRY and YAGNI. Report abstractions or patterns when they create an observable correctness or maintenance problem. Label subjective style preferences separately and omit speculative refactors.

## Constraints

Keep the review read-only. Preserve source, configuration, approved artifacts and task markers. Report gaps in evidence without expanding the review into later tasks.

## Output and completion

Report a verdict and evidence limits. List material findings by severity using **ID | CRITICAL, HIGH, MEDIUM or LOW | file:line | issue | evidence and authority | recommended correction**. Cite the applicable approved rule or contract for violations. If there are no findings, say so. Finish when each relevant changed area has been assessed or identified as unverified.
