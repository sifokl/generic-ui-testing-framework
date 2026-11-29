# V1 product roadmap

The proposed sequence takes a tester from one executable login scenario to a documented
open-source release. Each increment extends a working path and has an observable acceptance
check. The [product vision](PRODUCT_VISION.md) describes the experience across V1. The
[constitution](.specify/memory/constitution.md) governs every increment.

## How to use this roadmap

Before production work on each slice, generate and review its Spec Kit specification,
implementation plan and tasks. Use the acceptance criteria below to frame that discussion.
The feature specification owns the behavioral contract, the plan owns design decisions,
and the tasks identify implementation work. The roadmap sets neither dates nor estimates.

The following conditions apply to **001 and every subsequent increment**:

- Define and test behavioral contracts first. Each specification explicitly requests the
  applicable unit, integration, contract, schema, security and end-to-end tests. Use the
  deterministic local web fixture for browser acceptance checks.
- Enforce the constitutional testing gates, including ArchUnit dependency checks and
  JaCoCo line coverage of at least 90% both across all production code and in each Maven
  module containing production code. Document and justify every exclusion. A failing
  mandatory gate blocks completion.
- Validate selected definitions before starting browsers. Keep execution sequential,
  scenario state isolated and cleanup effective on every exit path. Surface technical
  errors separately from assertion failures.
- Apply security controls as each input or output appears. Begin with safe YAML and file
  handling, sensitive-value protection and dependency vulnerability checks in 001.
  Preserve those controls as configuration, includes and report formats are introduced.
- Keep public behavior, schemas, examples and English and French user guidance consistent
  as contracts emerge. Record significant architecture decisions in ADRs.

## 001 — Walking Skeleton

**Objective and user value.** Let a functional tester run one YAML login scenario against a
local application using an executable JAR and see whether the expected URL was reached.

**Scope.** Establish Java 21 LTS, a Maven multi-module foundation, modular non-web Spring
Boot assembly, pragmatic hexagonal boundaries and a minimal Picocli entry point. Parse a
small YAML subset with JSON Schema and semantic checks for the supported path. Use Chrome
WebDriver in an isolated session, headless by default, for navigation, input, click and
a basic URL assertion.

**Dependencies.** The ratified constitution and reviewed 001 feature artifacts. This is
the first product increment.

**Deliverables.** Executable JAR, deterministic local login fixture, a runnable YAML
example, a minimal execution result and documented process exit behavior. Include the
quality and security gates above.

**Acceptance.** Run the JAR against the fixture without a graphical desktop and observe a
pass. Change the expected
URL and observe an assertion failure and unsuccessful process exit. An invalid instruction
is rejected before Chrome opens. A technical error is distinguishable from a failed
assertion. Browser resources are released after success, failure and technical error.

**Boundary.** One file, Chrome and the login path suffice. The full DSL, other browsers,
configuration-backed credentials and report formats have later slices. Use non-sensitive
fixture input for this demonstration.

## 002 — DSL Contract and Validation

**Objective and user value.** Let authors discover invalid definitions before spending
time on a browser run and identify what to correct.

**Scope.** Formalize the YAML suite, scenario, step and ordered-instruction hierarchy.
Define independent DSL versioning, JSON Schema constraints, semantic validation and
structured validation diagnostics for supported instructions.

**Dependencies.** 001 supplies the parser-to-runner path and a working example.

**Deliverables.** Versioned DSL contract and schema, valid and invalid examples, and
diagnostics exercised through the CLI.

**Acceptance.** Validate a supported definition and execute its instructions in order.
Try an unknown instruction, an invalid parameter and an ambiguous definition. Each is
rejected with a diagnostic identifying the affected input before browser startup.

**Boundary.** Cover the supported vocabulary. Subsequent slices extend the contract when
they introduce new instructions, references or configuration.

## 003 — Browser and Interaction Library

**Objective and user value.** Let testers express common browser workflows in the same
YAML across Chrome, Firefox and Edge.

**Scope.** Add Firefox and Edge, extend headless execution to both, and expand navigation,
element, form, keyboard and mouse interactions, plus window, frame and alert handling.

**Dependencies.** 001 supplies browser lifecycle management and the fixture. 002 supplies
instruction contracts and validation.

**Deliverables.** Browser selection and interaction contracts, their Selenium handlers,
and runnable local fixture scenarios for the supported interactions.

**Acceptance.** Run a form scenario headlessly on each browser. On the local fixture,
exercise keyboard and mouse actions, a window switch, a frame interaction and an alert.
Verify the resulting fixture state. An action that requires one element rejects a locator
matching two elements.

**Boundary.** Use local, sequential Selenium WebDriver sessions. Selenium Grid and other
browser automation engines are outside this slice.

## 004 — Assertion and Wait Engine

**Objective and user value.** Give testers a way to express what must already be true,
what may become true and what must stay true over an interval.

**Scope.** Generic assertions over DOM and browser observations, typed comparison
operators, smart waits, explicit waits, configurable timeouts and polling intervals,
IMMEDIATE, EVENTUALLY and CONSISTENTLY modes, and monotonic functional timing.

**Dependencies.** 002 supplies validation contracts. 003 supplies observable interactions.

**Deliverables.** Assertion, wait and measurement contracts, handlers, and examples using
controlled state changes in the local fixture.

**Acceptance.** Check an initial state immediately. Observe a delayed element within a
configured wait and an assertion failure when it stays absent. Demonstrate that a sampled
violation fails a consistency check. Compare a measured duration to a bound and reject an
operator incompatible with the observed type.

**Boundary.** Measure functional browser journeys. The example login duration in the
vision is a scenario expectation, not a framework performance target.

## 005 — Configuration, Variables and Secrets

**Objective and user value.** Run a definition in different environments without editing
its steps or placing credentials in YAML.

**Scope.** External multi-environment configuration, configuration resolution, environment
variables, scenario-scoped runtime variables and an environment-backed secret provider.
Extend existing sensitive-value protection to these inputs.

**Dependencies.** 001 provides isolated sessions. 002 defines validated inputs. 003 and
004 provide actions and assertions that can consume resolved values.

**Deliverables.** Documented resolution rules, environment and variable examples, and a
fixture scenario that consumes a secret supplied by the process environment.

**Acceptance.** Run one definition under two configurations and observe their distinct
expected values. Exercise a secret on success and failure and verify it is absent from
clear-text diagnostics. A value set in one scenario is unavailable in another.

**Boundary.** V1 secrets come from environment variables. Vault integration and data-driven
scenario generation are deferred.

## 006 — Reusable Test Components

**Objective and user value.** Maintain a shared interaction or locator once while keeping
short scenarios readable with direct locators.

**Scope.** Optional Object Repository, direct and referenced locators, parameterized
reusable steps, lifecycle hooks, and reference and inclusion validation.

**Dependencies.** 002 defines validation, 003 provides locator consumers, and 005 provides
configuration and scenario-local values.

**Deliverables.** Reuse and hook contracts, included definitions, and examples exercising
both direct references to page elements and repository entries.

**Acceptance.** Two scenarios invoke the same step with different parameters. Verify hook
order against its documented lifecycle. A missing reference or include outside authorized
locations is rejected before browser startup.

**Boundary.** Reuse stays declarative. Includes and hooks cannot execute arbitrary shell
commands or JavaScript. External plugin loading is deferred.

## 007 — Execution Management

**Objective and user value.** Let a QA engineer select a subset of a suite, predict its
execution order and control how far a failure propagates.

**Scope.** Multi-file discovery and execution, planning, tag and identifier filtering,
ABORT_RUN, ABORT_SUITE, ABORT_SCENARIO (default) and CONTINUE, soft assertions and result
aggregation. Extend isolation and cleanup checks to multi-suite runs and abort paths.

**Dependencies.** 002 supplies identifiers and hierarchy, 004 supplies assertion outcomes,
and 005 supplies scenario-local variables.

**Deliverables.** Selection and failure-policy contracts, an observable execution plan
and aggregated results for multi-file runs.

**Acceptance.** Plan and run a selection spanning two files and compare order and membership.
An invalid selected file prevents all session starts. Using fixture suites with a known
failure, verify which scenarios execute under each policy. Soft failures persist in the
aggregate outcome, and browser resources are released on all abort paths.

**Boundary.** Scheduling remains sequential. Report rendering follows in 008.

## 008 — Reporting and Diagnostics

**Objective and user value.** Give testers and CI consumers evidence that explains what
ran, where an expectation failed and when a technical error prevented execution.

**Scope.** HTML, JSON and JUnit XML reports, secure failure screenshots, execution
artifacts and structured, actionable execution diagnostics.

**Dependencies.** 004 distinguishes assertion outcomes, 005 supplies sensitive inputs,
and 007 supplies aggregate results and termination reasons.

**Deliverables.** Report contracts and sample artifacts for controlled fixture runs. The
feature specification and plan define screenshot protection and safe omission.

**Acceptance.** Compare each report with known passed, failed, skipped, aborted and
technically unsuccessful outcomes. Verify actionable diagnostics, escaped dynamic HTML
and absence of clear-text sensitive values. Capture a safe failure image and exercise a
case where protection cannot be ensured and the image is omitted.

**Boundary.** Artifacts describe execution separately from test definitions. Screenshot
capture does not introduce visual regression testing.

## 009 — CLI and CI/CD Hardening

**Objective and user value.** Give teams a stable command surface for local use and
unattended pipelines.

**Scope.** Complete and stabilize `init`, `run`, `validate`, `list`, `plan`, `describe`,
`doctor`, `version` and `help`. Finalize documented process exit codes, executable JAR
packaging, unattended execution and CI/CD integration examples.

**Dependencies.** 001 supplies the JAR. 002–008 supply the behavior exposed by the CLI.

**Deliverables.** Documented command and exit-code contracts, a verified packaged JAR and
a CI/CD example that selects tests, runs them and consumes reports.

**Acceptance.** Exercise all nine commands through the JAR. Run the CI/CD example without
interactive input and verify that success, assertion failure, invalid input and technical
error produce the documented exit behavior and applicable diagnostics.

**Boundary.** This slice stabilizes earlier CLI behavior under the project's compatibility
rules. A graphical interface is outside V1.

## 010 — Open Source V1 Release

**Objective and user value.** Let a new team adopt the released framework from public
guidance and reproduce a documented scenario with the distributed artifact.

**Scope.** Complete English and French user documentation, quick-start guides, executable
examples, public contracts and architecture documentation. Review security, Apache
License 2.0 licensing, constitutional compliance and V1 release readiness.

**Dependencies.** 001–009 provide the implemented V1 behavior and evidence for review.

**Deliverables.** Apache-2.0-licensed V1 distribution, bilingual guides, verified
examples, public contract and extension documentation, ADRs for significant decisions,
and release readiness findings.

**Acceptance.** Follow each language's quick start with the packaged JAR. Verify examples
against the released schemas and CLI, and check documented framework and DSL versions
against their contracts. Confirm mandatory gates pass and review security evidence for
dependency checks, input handling, secret protection and reporting before release.

**Boundary.** This increment verifies and packages the approved V1. Capabilities deferred
in the product vision require separate consideration after V1.
