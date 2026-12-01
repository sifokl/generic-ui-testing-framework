---
name: security-review
description: Review changes for security and privacy regressions. Use for read-only inspection of code, controls and existing vulnerability evidence.
---

# Security Review

## Inputs and authority

Use the requested diff, commit range, paths or tasks and any available evidence. Follow [AGENTS.md](../../../AGENTS.md), the [constitution](../../../.specify/memory/constitution.md), and [context management](../../../docs/engineering/context-management.md). Load the active security requirements, authoring and diagnostic contracts, verification policy and [Java conventions](../../../docs/engineering/java-conventions.md) only where relevant.

## Workflow

1. Confirm the scope and baseline. Start with Git status and a scoped diff, then inspect relevant surrounding code or reports.
2. Trace untrusted data into YAML parsing, schema resolution, filesystem access and browser operations. Check validation before acquisition, authorized resolved paths, input/work limits, isolation, resource release and exhaustion controls.
3. Follow sensitive values through stdout, stderr, logging, diagnostic fields and exception paths. Check terminal escaping and the approved public metadata exception.
4. Review changed dependency declarations and available scanner evidence against approved scope, feed provenance/freshness, scan status and exception policy. Identify evidence as static inspection, controlled test or actual scan. Describe only what valid scans covered. Never claim dependencies are vulnerability-free.

## Constraints

Keep the review read-only. Preserve source, configuration, approved artifacts and task markers. Report gaps in evidence without expanding the review into later tasks. Use existing evidence by default. Download scan databases or run costly scans only when the requested scope requires and authorizes them. Keep sensitive values out of the report.

## Output and completion

Report a verdict and evidence limits. List material findings by severity using **ID | CRITICAL, HIGH, MEDIUM or LOW | file:line | issue | evidence and authority | recommended correction**. Cite the applicable approved rule or contract for violations. If there are no findings, say so. Finish when each relevant changed area has been assessed or identified as unverified.
