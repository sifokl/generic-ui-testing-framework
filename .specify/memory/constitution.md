<!--
Sync Impact Report
Version change: unversioned scaffold → 1.0.0 (initial adoption, ratified 2026-11-28).
Principles added: I. Ports and adapters; II. Declarative test contracts;
III. Deterministic execution; IV. Security and privacy; V. Test-first quality gates;
VI. CLI and reporting; VII. Open-source contracts and documentation.
Changes from the reviewed proposal: II clarifies syntax balance and grammar ownership,
IV assigns screenshot protection design to the feature specification and plan, and
V requires aggregate and per-module coverage gates and documented exclusions.
Principles renamed or removed: none.
Sections added: V1 Scope, Development Workflow, and Governance.
Sections removed: none.
Synchronization: the spec template supports independently testable stories and acceptance
scenarios. The plan template has a Constitution Check. The tasks template makes test
tasks conditional on the feature specification. Each specification must request the tests
required by Principle V. No template edits are needed.
Outstanding constitutional decisions: none.
Remove this review comment before committing the ratified constitution.
-->

# Generic UI Testing Framework Constitution

## Core Principles

### I. Ports and adapters

The framework MUST run on Java 21 LTS as a non-web, modular Spring Boot application in
a Maven multi-module build. The distribution MUST be an executable JAR. Spring Boot MUST
assemble components using constructor-based dependency injection. The domain core MUST
express application-independent test behavior and define the ports it needs. Spring Boot,
Selenium, Picocli and YAML parsing libraries MUST remain outside the domain core.
Picocli MUST provide the CLI adapter. Selenium WebDriver MUST be the only V1 browser
automation engine and MUST support Chrome, Firefox and Edge, including headless execution.

Designs MUST apply SOLID, KISS, DRY and YAGNI to the behavior in the approved increment.
Contributors SHOULD prefer composition over inheritance and immutable domain definitions,
using Java records when appropriate. An abstraction or optimization MUST address an
identified need. Lombok MAY reduce boilerplate provided generated behavior preserves
domain invariants and dependency boundaries. Adding an internal action or assertion handler
MUST be possible without editing the central execution algorithm.

### II. Declarative test contracts

Functional testers and QA engineers MUST be able to author, maintain and run scenarios
without writing Java or Selenium code. YAML MUST be the only V1 DSL format. The syntax
MUST balance conciseness and explicitness so common scenarios are brief and each accepted
definition has a single interpretation. Feature specifications MUST define the detailed
YAML grammar and instruction contracts.

- Definitions MUST support suites, scenarios, steps and ordered instructions. Execution
  results MUST be represented independently of test definitions.
- JSON Schema MUST validate structure. Semantic validation MUST reject invalid references
  and incompatible parameter combinations. Validation MUST reject unknown instructions,
  invalid parameters and ambiguous definitions.
- The DSL MUST support generic assertions with typed comparison operators. It MUST support
  direct locators and an optional Object Repository. An instruction requiring one element
  MUST reject a locator that matches multiple elements.
- The DSL MUST support parameterized reusable steps and hooks. The framework MUST support
  external configuration, multiple environments and runtime variables.
- The DSL version MUST be independent of the framework release version. Changes to a public
  contract MUST keep implementation, schemas, documentation and examples consistent.

### III. Deterministic execution

The runner MUST validate all selected definitions before opening any browser session. V1
execution MUST be sequential and deterministic for the same inputs and observed browser
conditions. Each scenario MUST receive its own browser session by default. Runtime variables
MUST be isolated per scenario. Mutable global execution state and static WebDriver instances
are forbidden. The runner MUST release browser resources on every exit path, including
aborts and technical errors.

The runner MUST support automatic smart waits, explicit waits, configurable timeouts and
configurable polling intervals. Assertions MUST support IMMEDIATE, EVENTUALLY and
CONSISTENTLY modes. Functional performance measurements MUST measure elapsed time using a
monotonic clock.

The failure policies MUST include ABORT_RUN, ABORT_SUITE, ABORT_SCENARIO and CONTINUE.
ABORT_SCENARIO MUST be the default. Continuing execution, including after a soft assertion,
MUST preserve the recorded failure in the final outcome. The runner MUST distinguish
assertion failures from technical execution errors and MUST surface fatal technical errors.

### IV. Security and privacy

Security and privacy controls MUST apply from the first increment. V1 MUST retrieve secrets
through environment variables. Logs and reports MUST never disclose sensitive values in
clear text, including through diagnostics. Failure screenshots MUST protect sensitive data.
If protection cannot be ensured, the framework MUST omit the unsafe image.
The relevant feature specification and implementation plan MUST define the protection
mechanism.

YAML parsing MUST accept only safe data constructs and MUST prevent arbitrary Java
deserialization. File paths MUST be validated, and includes MUST be restricted to authorized
locations after path resolution. YAML MUST NOT trigger arbitrary shell commands or, in V1,
arbitrary JavaScript. HTML reports MUST escape dynamic content for its output context.
Dependencies MUST be checked for known security vulnerabilities.

### V. Test-first quality gates

Each increment MUST define and test its behavioral contracts before implementing them.
Tests MUST use JUnit 5, with AssertJ and Mockito where appropriate. Tests MUST follow
Arrange, Act, Assert and SHOULD use descriptive BDD-style method names so failures
identify the affected behavior.

Mandatory gates MUST apply from the Walking Skeleton onward. JaCoCo MUST enforce at least
90% line coverage across the entire production codebase and at least 90% line coverage
individually for each Maven module containing production code. Every coverage exclusion
MUST be explicitly documented and justified. Generated code MAY be excluded when
appropriate, subject to the same requirement. Contributors MUST NOT weaken quality gates
to make a build pass.

ArchUnit tests MUST enforce the architectural boundaries in Principle I. Each increment
MUST include the applicable unit, integration, contract, schema, security and end-to-end
tests. Selenium tests MUST use a deterministic local web application as their fixture.
Automated tests MUST NOT depend on unstable public websites. A feature MUST pass all
mandatory gates before it can be considered complete.

### VI. CLI and reporting

The CLI MUST support unattended use in enterprise CI/CD pipelines. Across its increments,
V1 MUST deliver `init`, `run`, `validate`, `list`, `plan`, `describe`, `doctor`, `version`
and `help`. Users MUST be able to run multiple YAML test files and select scenarios by
identifier and tag. Process exit codes MUST be stable and documented. Diagnostics MUST be
structured and actionable, identifying the cause and affected input when known.

The framework MUST generate HTML, JSON and JUnit XML reports and capture failure screenshots
subject to Principle IV. Reports MUST distinguish passed, failed, skipped, aborted and
technically unsuccessful executions. CI consumers MUST be able to distinguish an assertion
failure from a technical error in the reported results.

### VII. Open-source contracts and documentation

The project MUST use the Apache License 2.0. Source code, identifiers and DSL syntax MUST
be in English. User documentation MUST be available in English and French and MUST cover
public contracts, configuration options and extension mechanisms. Significant architecture
decisions MUST be documented in architecture decision records (ADRs).

Framework releases MUST follow Semantic Versioning. The project MUST document versioning
and compatibility rules for its public contracts, including the independently versioned DSL.
Changes MUST preserve backward compatibility as required by those rules. Breaking changes
MUST be explicitly identified and documented. Contributors SHOULD use Conventional Commits
to make change history easier to review.

## V1 Scope

V1 MUST remain application-agnostic and CLI-first. External plugin loading, parallel
execution, Selenium Grid, HashiCorp Vault, data-driven testing, conditions and loops,
visual regression, graphical user interfaces and AI-generated scenarios are deferred
beyond V1. Changing this boundary MUST follow the amendment procedure.

## Development Workflow

Development MUST follow Spec-Driven Development using Spec Kit. The first increment MUST
be a Walking Skeleton that executes a minimal functional path end to end. Subsequent
increments MUST deliver vertical slices with independently verifiable behavior. The full
V1 command and capability lists define the release scope across these increments.

Before writing production code for an increment, contributors MUST generate and review its
specification, implementation plan and tasks. The specification MUST explicitly request
the tests required by Principle V so Spec Kit includes them in task generation. The plan's
Constitution Check MUST assess compliance before and after design. Task review MUST verify
that applicable gates have corresponding work. Completion review MUST verify the behavior
and gate results against the approved specification.

## Governance

This constitution governs project specifications, plans, tasks and implementation.
Contributors MUST raise conflicts during review and resolve them before proceeding with
conflicting work. An amendment proposal MUST identify the affected rule, explain the
reason and describe the impact on existing work and public contracts. Adoption and
subsequent amendments MUST receive explicit maintainer approval.

Constitution versions MUST use MAJOR for incompatible governance changes or principle
removals or redefinitions, MINOR for new principles or materially expanded guidance, and
PATCH for clarifications that preserve meaning. On approval, maintainers MUST record the
version and dates, review affected specifications and guidance for consistency, and
identify any migration work. The original ratification date MUST be retained on amendment.

**Version**: 1.0.0 | **Ratified**: 2026-11-28 | **Last Amended**: 2026-11-28
