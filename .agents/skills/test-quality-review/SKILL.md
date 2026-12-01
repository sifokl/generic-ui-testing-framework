---
name: test-quality-review
description: Review tests and existing verification evidence. Use for a read-only assessment of test quality and acceptance coverage.
---

# Test Quality Review

## Inputs and authority

Use the requested diff, commit range, paths or tasks and any available evidence. Follow [AGENTS.md](../../../AGENTS.md), the [constitution](../../../.specify/memory/constitution.md), and [context management](../../../docs/engineering/context-management.md). Load [testing conventions](../../../docs/engineering/testing-conventions.md), the active acceptance criteria, traceability and verification plan only where relevant.

## Workflow

1. Confirm the scope and baseline. Start with Git status and a scoped diff, then inspect relevant surrounding code or reports.
2. Map changed tests to requirements and acceptance cases. Inspect behavior-oriented names, Arrange–Act–Assert, meaningful assertions and positive, negative and boundary cases. Look for false positives, vacuous assertions and missing side-effect checks.
3. Check deterministic timing, fixture isolation, cleanup, mock scope and parameterized cases. Check test discovery and Surefire/Failsafe responsibilities against the applicable Maven configuration.
4. Use available logs or reports to assess behavioral red and green evidence. Test files alone cannot establish TDD history. Report test design quality, actual execution and measured code coverage as separate claims.

## Constraints

Keep the review read-only. Preserve source, configuration, approved artifacts and task markers. Report gaps in evidence without expanding the review into later tasks.

## Output and completion

Report a verdict and evidence limits. List material findings by severity using **ID | CRITICAL, HIGH, MEDIUM or LOW | file:line | issue | evidence and authority | recommended correction**. Cite the applicable approved rule or contract for violations. If there are no findings, say so. Finish when each relevant changed area has been assessed or identified as unverified.
