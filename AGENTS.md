# Project engineering instructions

This repository gives functional testers and QA engineers a YAML DSL and an unattended
CLI for browser tests. The stack is Java 21 LTS, the Maven Wrapper, non-web Spring Boot
assembly, Picocli, Selenium WebDriver, YAML and JSON Schema.

## Authority and scope

- The [constitution](.specify/memory/constitution.md) governs all increments. The [product vision](PRODUCT_VISION.md) and [roadmap](ROADMAP.md) describe V1 and its sequencing.
- For feature work, use the active [Spec Kit feature directory](specs/) and its approved specification, plan, tasks, contracts, checklists and verification strategy. Consult the [Walking Skeleton artifacts](specs/001-walking-skeleton/) when working on feature 001. The specification and contracts own behavior, the plan owns design, and the tasks define implementation scope and dependencies. The [reactor POM](pom.xml) defines the build configuration in effect.
- These engineering conventions supplement the approved documents. Raise conflicts and resolve them before proceeding with the affected work. Use the existing Spec Kit workflow for changes to approved artifacts.
- Confirm the branch, working tree, authorized feature, phase and task range. Respect prerequisites and the requested stopping point. Roadmap entries and unchecked tasks do not authorize additional work. Mark tasks complete only when their required evidence exists and preserve reviewer-owned checklists.
- Proceed independently with routine, reversible decisions within scope. Preserve existing work, recover from routine failures, and seek clarification when unresolved scope, contract or ownership decisions block progress.

## Hexagonal boundaries

- `uitest-core` owns the domain, use cases and ports, with JDK-only production dependencies. Domain stays independent of application orchestration and I/O. Keep definitions immutable and runtime state scenario-local.
- `uitest-yaml` and `uitest-selenium` implement core ports with their approved dependencies. The adapters depend on core and remain independent of each other and the CLI.
- `uitest-cli` owns command handling, safe rendering and exit mapping. Commands call core use cases. Concrete adapter wiring belongs in CLI bootstrap.
- `uitest-integration-tests` owns cross-module checks, fixtures and acceptance tests in test scope.

## Quality and security

- Define behavioral contracts and write tests before implementing behavior. Capture a meaningful failing assertion and a passing run. Apply the mandatory architecture, coverage, vulnerability and applicable acceptance gates at the checkpoints defined by the approved plan.
- Validate definitions before browser acquisition. Treat YAML as bounded data, validate file access, and enforce the approved schema and semantic rules. Keep sequencing deterministic, preserve outcome distinctions, and release owned resources on every exit path.
- Keep secrets, raw payloads and internal causes out of public output. Apply the feature's safe diagnostic contract, including terminal escaping for public suite, scenario and step labels.

## Working context

- Load the relevant guidance on demand. Use [Java conventions](docs/engineering/java-conventions.md) for Java design and changes, [testing conventions](docs/engineering/testing-conventions.md) for tests and gate evidence, and [context management](docs/engineering/context-management.md) for efficient execution and resumption.
- Search for the relevant sections and symbols before reading large files. Reuse valid evidence and keep output focused. Mandatory verification takes precedence over context and build savings.
- After an interruption, inspect the branch, diff, task markers and evidence. Preserve completed work and resume from the first unresolved authorized step.
