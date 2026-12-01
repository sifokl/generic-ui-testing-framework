# Java conventions

## Project constraints

- Target Java 21 and preserve the approved dependency graph. Core production code uses the JDK. Keep Spring, Selenium, Picocli, YAML and JSON tooling in the modules that own them.
- Keep domain rules in `org.uitest.core.domain` and application orchestration and ports in `org.uitest.core.application`. Adapters translate external representations at their boundaries. Assemble concrete dependencies through constructors in CLI bootstrap.
- Enforce domain invariants at construction or through a validating factory. Preserve exact values when the contract requires exact spelling, order or identity. Keep definitions and results immutable and snapshot collections before publishing them. Keep mutable execution state and resource ownership scoped to the invocation or scenario.
- Translate failures at the owning boundary using the approved outcome categories. Preserve safe primary and cleanup evidence in the required order. Keep internal causes available for controlled inspection. Honor the contract for interruption and resource release.
- Build diagnostics and logs from controlled messages and allowed fields. Keep secrets, raw input, DOM data, command payloads, and internal exception messages or stacks out of public output. Escape permitted public labels at the terminal boundary and use safe structural references where labels are unavailable. Follow the active contract for URL projections and other sensitive values.
- Keep Lombok outside core. Consider it elsewhere only within approved build and dependency changes, and only if generated constructors, equality and string output preserve invariants and output safety.

## Recommended practices

- Use descriptive English names. Name values and types for their domain role, methods for behavior, and use conventional Java casing. Use package names that reflect ownership and responsibility. Keep helper visibility as narrow as its callers allow.
- Prefer readable, cohesive code with explicit types at boundaries. Use explicit imports in new code, including static imports where they make assertions clearer. Follow surrounding formatting and avoid unrelated import churn.
- Prefer records for immutable values and sealed interfaces for approved closed sets. Copy mutable components defensively and protect sensitive fields from generated string representations. Prefer ordinary classes for services and resource owners.
- Apply Clean Code through intention-revealing names and small, focused methods. Apply SOLID through cohesive responsibilities and dependencies on the ports that callers need. Prefer composition and constructor injection for collaborators with meaningful boundaries.
- Apply KISS and YAGNI by choosing the smallest design that meets the approved contract. Apply DRY to shared rules and invariants once the duplication is understood. Use a pattern when it solves a present problem. A typed handler registry, for example, can extend action dispatch without editing the central execution algorithm.
- Catch specific exceptions where code can recover, translate failures, or release resources. Prefer structured resource ownership such as try-with-resources when it preserves approved failure precedence.

See the [constitution](../../.specify/memory/constitution.md), [Walking Skeleton design](../../specs/001-walking-skeleton/plan.md), and [CLI diagnostic contract](../../specs/001-walking-skeleton/contracts/cli.md).
