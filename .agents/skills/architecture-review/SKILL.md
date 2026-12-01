---
name: architecture-review
description: Review module boundaries and dependency directions. Use for a read-only review of architectural changes or ArchUnit evidence.
---

# Architecture Review

## Inputs and authority

Use the requested diff, commit range, paths or tasks and any available evidence. Follow [AGENTS.md](../../../AGENTS.md), the [constitution](../../../.specify/memory/constitution.md), and [context management](../../../docs/engineering/context-management.md). Load [Java conventions](../../../docs/engineering/java-conventions.md), the active plan's module graph and [reactor POM](../../../pom.xml) only where relevant.

## Workflow

1. Confirm the scope and baseline. Start with Git status and a scoped diff, then inspect relevant surrounding code or reports.
2. Trace changed imports, signatures, Maven edges and bootstrap wiring. Check JDK-only core, domain/application separation, port ownership, sibling adapter isolation and framework types crossing boundaries.
3. Look for package or module cycles and misplaced state or responsibilities. Verify extension points required by the approved plan, such as adding a handler without changing central sequencing. Require evidence before recommending additional abstractions.
4. Inspect relevant ArchUnit rules and reports for nonempty production imports, rule controls and coverage of the affected boundary. Distinguish rules inspected, controlled violations exercised and actual production imports verified.

## Constraints

Keep the review read-only. Preserve source, configuration, approved artifacts and task markers. Report gaps in evidence without expanding the review into later tasks.

## Output and completion

Report a verdict and evidence limits. List material findings by severity using **ID | CRITICAL, HIGH, MEDIUM or LOW | file:line | issue | evidence and authority | recommended correction**. Cite the applicable approved rule or contract for violations. If there are no findings, say so. Finish when each relevant changed area has been assessed or identified as unverified.
