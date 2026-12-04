---
description: "Implementation tasks for feature 001 Walking Skeleton"
---

# Tasks — 001 Walking Skeleton

**Input**

[Specification](spec.md), [plan](plan.md), [data model](data-model.md), [research](research.md), [authoring contract](contracts/authoring.md), [CLI contract](contracts/cli.md), [verification strategy](verification.md), [quickstart](quickstart.md) and [approved readiness review](checklists/implementation-readiness.md). Governed by [constitution v2.0.0](../../.specify/memory/constitution.md), the [product vision](../../PRODUCT_VISION.md) and the [roadmap](../../ROADMAP.md).

**Prerequisites**

The approved specification, technical plan, contracts and completed requirements-quality review above define the implementation baseline.

**Tests**

Mandatory under Principle V and QR-001–QR-007. Write each behavior’s tests first. Keep early test sources compilable with minimal contract signatures where needed. Use controlled inputs for gate tests. Once the prerequisites exist, record a failing assertion for the intended behavior, implement the behavior, and record the passing result. A missing artifact, unavailable fixture or compilation failure is a setup problem and supplies no behavioral red evidence. Use JUnit 5, Arrange–Act–Assert, and AssertJ or Mockito where appropriate.

## Format

Use `- [ ] Tnnn [P] [USn] description`. Story labels appear only in story phases. `[P]` marks tasks with independent inputs and distinct files within the listed parallel groups. Paths are relative to the repository root. Task references identify additional dependencies within each phase.

## Phase 1 — Setup and compatibility

**Purpose**

Establish the Java 21 reactor and prove the approved dependency strategy before adding product behavior.

- [X] T001 Create the wrapper and reactor in `mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties`, `pom.xml`, `uitest-core/pom.xml`, `uitest-yaml/pom.xml`, `uitest-selenium/pom.xml`, `uitest-cli/pom.xml` and `uitest-integration-tests/pom.xml`. Pin Maven 3.10.2 and its distribution checksum, enforce Java release 21, include debug line info and reproducible settings, manage the research pins, import JUnit 5.14.5 before Boot 4.2.0, and declare the approved compile/test edges with the final module test-only and excluded from install/deploy. Activate Surefire and final-module Failsafe with their approved discovery patterns. Require evidence in the expected suites once their test classes are introduced.
- [X] T002 [P] Add `uitest-yaml/src/test/java/org/uitest/yaml/ValidatorCompatibilityTest.java` to parse a small data-only YAML stream into a Jackson 3.1.8 tree and exercise accepted/rejected Draft 2020-12 validation with the pinned networknt release. Exercise local-only schema resolution in the probe. Keep product schema behavior in T013.
- [X] T003 [P] Add `uitest-cli/src/test/java/org/uitest/bootstrap/SpringCompatibilityTest.java` and `uitest-integration-tests/src/test/java/org/uitest/acceptance/ReactorCompatibilityIT.java` to prove Jupiter 5 constructs and closes an explicit non-web Boot context and both Maven test providers discover and run real tests. Use ordinary Jupiter and direct context construction.
- [X] T004 [P] Provision and record the pinned headless CI image, JDK, matching Chrome/ChromeDriver version and digests, OS prerequisites, intact sandbox and restricted-network provisioning in `docs/architecture/browser-image.md`. Add `uitest-selenium/src/test/java/org/uitest/selenium/ChromeProvisioningTest.java` for a headless, desktop-free local startup and release probe with the trusted pair, with actionable errors for missing prerequisites.
- [X] T005 Compile the Java 21 reactor with `mvnw` or `mvnw.cmd`, inspect effective POMs and dependency trees from `pom.xml`, and run T002–T004 using the appropriate Surefire and Failsafe lifecycle. Record resolved build/plugin pins, one Jupiter 5/Platform 1 family with no incompatible test extension, validator compatibility, discovery reports and Chrome sandbox evidence in the reactor `target` outputs and `docs/architecture/browser-image.md`. Resolve mismatches against [research](research.md) before feature code. When trusted, current feed data are available, run the pinned OWASP Dependency-Check once on the resolved dependencies and record its findings. Otherwise record the unavailable prerequisite. T040–T042 and T046 own mandatory enforcement.

**Checkpoint**

The reactor resolves the intended stack, both test providers report actual executed tests, and headless Chrome starts and closes on the target environment.

## Phase 2 — Foundational contracts and gate tests

**Purpose**

Establish core data and port contracts and write the rejecting cases for mandatory gates before wiring the gates.

- [X] T006 [P] Write `uitest-integration-tests/src/test/java/org/uitest/architecture/ArchitectureTest.java` with guards against empty imports and rules for all four production modules, their allowed edges, package cycles, JDK-only core, domain/application separation, bootstrap-only concrete adapter wiring and static driver/session state. Include `uitest-integration-tests/src/test/java/org/uitest/architecture/DistributionIT.java` for the thin/classified artifacts, prohibited dependencies and fixture/test classes, and the bundled schema in the real archive. Add rule controls and require real production imports once the first slice is packaged.
- [X] T007 [P] Write `uitest-integration-tests/src/test/java/org/uitest/acceptance/CoverageGateIT.java` with controlled evidence for a passing inventory, a module below 90% despite a passing aggregate, a weighted aggregate below 90%, and missing, empty, stale or mismatched class/exec evidence. Include a production module omitted from inventory and the packaged child JVM's expected exec data.
- [X] T008 [P] Write `uitest-integration-tests/src/test/java/org/uitest/acceptance/VulnerabilityPolicyTest.java` and `uitest-integration-tests/src/test/java/org/uitest/acceptance/VulnerabilityGateIT.java` for missing or stale feed records, scan errors and missing reports, known exploitation at any score, unsuppressed CVSS ≥7.0, lower/unscored findings without disposition and invalid exceptions. Include a passing restricted-CI mirror case.
- [X] T009 [P] Write JDK-only domain and result contract tests in `uitest-core/src/test/java/org/uitest/core/domain/DefinitionTest.java` and `uitest-core/src/test/java/org/uitest/core/application/ExecutionResultTest.java`. Cover typed construction, exact spelling, immutable ordered collections, parent uniqueness, blank/null rejection, admitted operands, closed outcomes and safe snapshots.
- [X] T010 Implement immutable definitions and operation values in `uitest-core/src/main/java/org/uitest/core/domain/TestDefinition.java`, `uitest-core/src/main/java/org/uitest/core/domain/DslVersion.java`, `uitest-core/src/main/java/org/uitest/core/domain/EntityIdentity.java`, `uitest-core/src/main/java/org/uitest/core/domain/TestSuite.java`, `uitest-core/src/main/java/org/uitest/core/domain/TestScenario.java`, `uitest-core/src/main/java/org/uitest/core/domain/TestStep.java`, `uitest-core/src/main/java/org/uitest/core/domain/Instruction.java`, `uitest-core/src/main/java/org/uitest/core/domain/DirectLocator.java`, `uitest-core/src/main/java/org/uitest/core/domain/HttpUrl.java` and `uitest-core/src/main/java/org/uitest/core/domain/LiteralText.java`. Apply the [canonical fields](data-model.md#domain-model-and-runtime-ownership) `TestDefinition.version`, `TestDefinition.suite`, `DslVersion`, `EntityIdentity.id`, `EntityIdentity.name`, `TestSuite.identity`, `TestSuite.scenarios`, `TestScenario.identity`, `TestScenario.steps`, `TestStep.identity`, `TestStep.instructions`, `Navigate.url`, `DirectLocator.id`, `Input.locator`, `Input.value`, `Click.locator`, `Assert.type`, `Assert.operator`, `Assert.expected`, `HttpUrl` and `LiteralText`. Keep the four sealed instruction variants and assertion enum operands with the instruction model. Depends on T009.
- [X] T011 Implement core-owned ports and safe results in `uitest-core/src/main/java/org/uitest/core/application/DefinitionLoader.java`, `uitest-core/src/main/java/org/uitest/core/application/BrowserSessionFactory.java`, `uitest-core/src/main/java/org/uitest/core/application/BrowserSession.java`, `uitest-core/src/main/java/org/uitest/core/application/Outcome.java`, `uitest-core/src/main/java/org/uitest/core/application/ExecutionResult.java`, `uitest-core/src/main/java/org/uitest/core/application/Diagnostic.java` and `uitest-core/src/main/java/org/uitest/core/application/DiagnosticContext.java`. Apply the [canonical result and port contracts](data-model.md#domain-model-and-runtime-ownership) for `Outcome`, `ExecutionResult.outcome`, `ExecutionResult.diagnostics`, `Diagnostic.category`, `Diagnostic.reason`, `Diagnostic.context`, `DiagnosticContext` and `BrowserSessionFactory.open()`. Keep adapter exceptions, driver state and raw payloads outside results and keep numeric exits in CLI. Depends on T009–T010.

**Checkpoint**

Core construction and result tests pass. Gate test cases are defined and tied to T025 and T039–T042 for execution against real artifacts and gate bindings.

## Phase 3 — User Story 1 (P1) · Run a login test from a file

**Goal**

Integrate the first packaged vertical slice across CLI, bounded YAML, core and real headless Chrome.

**Independent test**

Run the packaged example against the local fixture, change only the expected URL, and rerun. Observe the five instructions in order and one submission per run, with exit 0 then exit 1, and safe mismatch diagnostics. A delayed destination within the assertion window also passes.

### Tests for User Story 1

- [X] T012 [P] [US1] Define core contracts in `uitest-core/src/test/java/org/uitest/core/application/RunTestFileTest.java` and `uitest-core/src/test/java/org/uitest/core/application/BoundedPollingTest.java` for whole-definition validation before acquisition, declaration order and stop-first, checked registries, exact URL comparison, 5-second assertion and 10-second readiness budgets, 100 ms polling and deadline boundaries with a monotonic clock. Cover interruption, read faults and cleanup precedence with scripted sessions.
- [X] T013 [P] [US1] Add `uitest-yaml/src/test/java/org/uitest/yaml/YamlDefinitionLoaderTest.java` for the canonical file, exact scalar preservation, closed schema and semantic rules, single-document atomic validation, explicit tag denial, duplicate keys, data-only constructs, resource-limit boundaries and safe path/schema resolution. Include an invalid last operation and prove the port receives no partial definition.
- [X] T014 [P] [US1] Write `uitest-selenium/src/test/java/org/uitest/selenium/ChromeBrowserSessionTest.java` and `uitest-selenium/src/test/java/org/uitest/selenium/ChromeBrowserSessionFactoryTest.java` for lazy isolated acquisition, profile/service ownership, finite startup/transport/release, partial rollback, zero implicit wait, 30-second load timeout, exact single-target readiness, native clear plus unchanged sendKeys including a special-key character, clear-only empty input, native click and no retry after clear or uncertain dispatch. For an HTML file-upload input, require zero mutation and the existing unsuitable-target technical classification if the readiness window expires.
- [X] T015 [P] [US1] Write `uitest-cli/src/test/java/org/uitest/cli/RunCommandTest.java`, `uitest-cli/src/test/java/org/uitest/cli/DiagnosticRendererTest.java` and `uitest-cli/src/test/java/org/uitest/bootstrap/LauncherTest.java` for the single-file Picocli contract, all four exit/stream outcomes, D01 escaping/fallback, fixed source label and safe URL projections, sentinel suppression on stderr/stdout, isolated non-web bootstrap without browser acquisition, and exit 3 with safe original evidence after cleanup or context-close failure. Include a readable non-HTTP(S) observation and require the fixed `<non-http-url>` display with no raw value on either stream.
- [X] T016 [P] [US1] Write `uitest-integration-tests/src/test/java/org/uitest/acceptance/LoginPackagedIT.java` for cases 1.1–1.3 and the final-example validation in `examples/login.yaml`. Specify a real child JVM and classified JAR, a deterministic test-owned fixture, exact exits, both streams, one ordered submission, delayed redirect, deadline evidence, no graphical desktop, and a distinct JaCoCo exec file from each child.
- [X] T017 [P] [US1] Define the D03 no-replay contract in `uitest-selenium/src/test/java/org/uitest/selenium/SeleniumTransportTest.java`. Point the actual production client configuration at a loopback WebDriver test endpoint that applies a click and drops the response. Require one received request, one effect and the technical result. Keep this red path distinct from a native pre-click refusal.

### Implementation for User Story 1

- [X] T018 [P] [US1] Implement the core use case and typed dispatch in `uitest-core/src/main/java/org/uitest/core/application/RunTestFile.java`, `uitest-core/src/main/java/org/uitest/core/application/ScenarioExecutor.java`, `uitest-core/src/main/java/org/uitest/core/application/ExecutionContext.java`, `uitest-core/src/main/java/org/uitest/core/application/InstructionHandler.java`, `uitest-core/src/main/java/org/uitest/core/application/InstructionHandlers.java`, `uitest-core/src/main/java/org/uitest/core/application/AssertHandler.java` and `uitest-core/src/main/java/org/uitest/core/application/BoundedPolling.java`. Apply [data-model.md](data-model.md#domain-model-and-runtime-ownership) to `ExecutionContext` and its position, source and identity ownership. Apply the [application contracts](data-model.md#application-contracts) for four registered handlers, a checked URL/EQ binding, public read-only polling, safe mismatch projections (including `<non-http-url>` for a readable non-HTTP(S) observation that remains unequal at the deadline) and release precedence. Depends on T011–T012 and T015 for the diagnostic contract.
- [X] T019 [P] [US1] Implement bounded safe path selection, YAML event parsing, source marks and the closed classpath schema in `uitest-yaml/src/main/java/org/uitest/yaml/YamlEventReader.java`, `uitest-yaml/src/main/java/org/uitest/yaml/SchemaValidator.java` and `uitest-yaml/src/main/resources/schema/0.1/test-definition.schema.json`. Apply the [authoring contract](contracts/authoring.md) for all inclusive limits, duplicate decoded keys, D04 rejection on every node kind, implicit typing, and fixed local-only resolution. Depends on T011 and T013.
- [X] T020 [US1] Map structurally valid trees through typed candidates and semantic checks into immutable definitions in `uitest-yaml/src/main/java/org/uitest/yaml/YamlDefinitionLoader.java` and `uitest-yaml/src/main/java/org/uitest/yaml/SemanticValidator.java`. Use the approved URI and Java 21 blank predicates, exact ID comparison and all-or-nothing publication. Translate invalid input to safe categories and missing/broken bundled schema to technical error. Depends on T010–T011 and T019.
- [X] T021 [US1] Implement lazy headless provisioning and ownership in `uitest-selenium/src/main/java/org/uitest/selenium/ChromeBrowserSessionFactory.java` and `uitest-selenium/src/main/java/org/uitest/selenium/SeleniumTransport.java`. Enforce the approved 60-second startup, 5-second connect, 45-second per-command response, 15-second release and at-most-5-second quit bounds, with tighter remaining lifecycle budgets. Configure a fresh profile/service/session, zero implicit wait, 30-second page-load timeout and disabled side-effecting transport replay. Apply bounded rollback and owner-only teardown from the first browser slice. Depends on T004–T005, T011, T014 and T017.
- [X] T022 [US1] Implement ordered native navigation, read-only exact URL observation, readiness and actions in `uitest-selenium/src/main/java/org/uitest/selenium/ChromeBrowserSession.java`. Use the core deadline API, count all matching IDs before readiness checks, recheck before dispatch, clear once and pass nonempty parsed strings unchanged to native sendKeys, click natively and prohibit replay after uncertain effects. For input, reject HTML file-upload targets during readiness checks before clear, sendKeys or any other side effect. Apply the existing unsuitable-target timeout classification. Depends on T014, T018 and T021.
- [X] T023 [US1] Implement one-file Picocli invocation, named safe diagnostic fields and the 0/1/2/3 outcome projection in `uitest-cli/src/main/java/org/uitest/cli/RunCommand.java` and `uitest-cli/src/main/java/org/uitest/cli/DiagnosticRenderer.java`. In `uitest-cli/src/main/java/org/uitest/bootstrap/Launcher.java`, `uitest-cli/src/main/java/org/uitest/bootstrap/RunnerConfiguration.java` and `uitest-cli/src/main/resources/logback.xml`, assemble by constructor, isolate Spring and logging configuration before bootstrap, suppress library/child output, close the context under the release budget, then render once, flush and exit. Depends on T015, T018, T020 and T022.
- [X] T024 [US1] Provide the canonical `examples/login.yaml` and the test-only loopback login, delayed redirect, submission count and cookie fixture in `uitest-integration-tests/src/test/java/org/uitest/fixture/LoginFixtureMain.java` and `uitest-integration-tests/src/test/java/org/uitest/fixture/LoginFixture.java`. Use a dynamic port in tests and the quickstart port argument for the demo. Keep fixture values synthetic. Depends on T016.
- [X] T025 [US1] Bind Boot repackage in `uitest-cli/pom.xml` and resolve the `exec` artifact and pinned JaCoCo runtime agent from `uitest-integration-tests/pom.xml`. Implement `uitest-integration-tests/src/test/java/org/uitest/acceptance/PackagedRunner.java` with literal arguments, concurrent stream drain, independent watchdog and distinct child JVM JaCoCo agent destinations. Bring up the T024 fixture and this harness with a launchable JAR before evaluating the first packaged behavioral assertion. Exercise T016 against the runnable slice before completing its packaged behavior, then rerun the passing cohort. Run `uitest-integration-tests/src/test/java/org/uitest/acceptance/LoginPackagedIT.java`, `uitest-integration-tests/src/test/java/org/uitest/architecture/DistributionIT.java` and `uitest-integration-tests/src/test/java/org/uitest/architecture/ArchitectureTest.java` against actual reactor classes. Prove the packaged schema loads on a valid run and the archive excludes fixture/test code. Completion depends on T006–T007 and T020–T024.

**Checkpoint**

The classified JAR runs the real login flow, mismatch and delayed URL cases from a local fixture. Record the story-scoped verification result and preserve it as a regression suite for the next increments.

## Phase 4 — User Story 2 (P1) · Correct a definition before a browser starts

**Goal**

Provide actionable rejection with zero requests to the browser factory for the full invalid-input corpus.

**Independent test**

Run cases 2.1–2.5 through the real loader with a counting factory and check packaged exit 2 with safe locations, including a bad last instruction, missing file and explicit tag.

### Tests for User Story 2

- [X] T026 [P] [US2] Build the negative parser/schema/security corpus in `uitest-yaml/src/test/java/org/uitest/yaml/InvalidDefinitionTest.java` and `uitest-yaml/src/test/resources/invalid-definitions/explicit-tags.yaml`. Cover tagged keys/scalars/sequences/mappings, arbitrary deserialization, alias/merge, mixed/duplicate keys, unsupported references or shell/JavaScript operations, multi-document streams, every ingress limit and exact boundary, inaccessible/unauthorized paths, missing operands, invalid version/cardinality/identity/URL/assertion and validator budget at the largest admitted shape.
- [X] T027 [P] [US2] Write `uitest-integration-tests/src/test/java/org/uitest/acceptance/InvalidInputIT.java` for each case 2.1–2.5 through real selection and validation, with zero factory attempts and zero instructions. Exercise the missing-file, malformed/unknown-label, invalid-last-instruction, version/identity and explicit-tag paths via the packaged process. Expect exit 2, safe reason, positions and reliably available public labels, with no raw keys, tag spellings, filenames, snippets or sensitive sentinels in either stream.

### Implementation for User Story 2

- [X] T028 [US2] Complete deterministic diagnostics for every ingress failure in `uitest-yaml/src/main/java/org/uitest/yaml/YamlEventReader.java`, `uitest-yaml/src/main/java/org/uitest/yaml/SchemaValidator.java` and `uitest-yaml/src/main/java/org/uitest/yaml/YamlDefinitionLoader.java`. Select the first actionable issue, distinguish user I/O and schema defects, apply safe path authorization after resolution, and retain known grammar paths and nearest source marks while dropping parser and validator payloads. Validate the size and evaluation budgets against T026. Depends on T026–T027.
- [X] T029 [US2] Complete semantic source mapping and enclosing label recovery in `uitest-yaml/src/main/java/org/uitest/yaml/SemanticValidator.java` and `uitest-yaml/src/main/java/org/uitest/yaml/YamlDefinitionLoader.java`. Preserve exact parsed values and report missing/invalid identity or unsupported assertion context only from reliably extracted fields. Route safe source positions and structural fallback through `uitest-cli/src/main/java/org/uitest/cli/DiagnosticRenderer.java`. Depends on T028.
- [X] T030 [US2] Run `uitest-yaml/src/test/java/org/uitest/yaml/InvalidDefinitionTest.java` and `uitest-integration-tests/src/test/java/org/uitest/acceptance/InvalidInputIT.java` against the real loader/counting factory and classified JAR. Record cases 2.1–2.5, zero factory requests and safe stream/exit evidence and rerun the passing login as a regression. Depends on T028–T029.

**Checkpoint**

Rejection identifies what the tester must correct, and every invalid file remains outside browser acquisition.

## Phase 5 — User Story 3 (P2) · Diagnose an interrupted run and rerun cleanly

**Goal**

Keep technical failures distinct from assertion mismatches and demonstrate bounded cleanup, fresh sessions and deterministic no-replay behavior.

**Independent test**

Run cases 3.1–3.7 against the controlled fixture and adapter seams. Check technical exits and safe context, record click requests/effects, and inspect cookie isolation and residual owned resources on rerun.

### Tests for User Story 3

- [ ] T031 [P] [US3] Extend `uitest-selenium/src/test/java/org/uitest/selenium/ChromeBrowserSessionFactoryTest.java` for controlled 60-second startup expiry, partial service/session acquisition, startup configuration faults, stalled quit with process-stop fallback, one 15-second shared release budget, interruption, repeat close and no unowned process termination. Measure with controlled clocks and resource handles.
- [ ] T032 [P] [US3] Extend `uitest-selenium/src/test/java/org/uitest/selenium/ChromeBrowserSessionTest.java` and `uitest-selenium/src/test/java/org/uitest/selenium/SeleniumTransportTest.java` for hidden duplicate IDs, stale read-only probes, missing/unsuitable targets, lost session or response, incomplete input after clear, navigation timeout, transport bounds and no replay. Test confirmed pre-click refusal separately from lost response, including refreshed uniqueness checks and original-deadline expiry with zero additional dispatch.
- [ ] T033 [P] [US3] Write `uitest-integration-tests/src/test/java/org/uitest/acceptance/FailurePackagedIT.java` and extend `uitest-cli/src/test/java/org/uitest/bootstrap/LauncherTest.java` for cases 3.1–3.7 across real browser/process cases and controlled fault injection. Cover both-stream sentinels, cleanup precedence after pass, mismatch, invalid input and a technical error, exit 3 for technical paths, cookie isolation, and residual browser, service and profile checks before watchdog teardown.

### Implementation for User Story 3

- [ ] T034 [US3] Exercise the T021 rollback and teardown paths in `uitest-selenium/src/main/java/org/uitest/selenium/ChromeBrowserSessionFactory.java` and `uitest-selenium/src/main/java/org/uitest/selenium/ChromeBrowserSession.java`. Use T031’s staged acquisition failures and stalled quit to verify reverse rollback and owner-only fallback within the release budget. Correct deviations uncovered by those cases, including failure to report unconfirmed release. Depends on T031–T033.
- [ ] T035 [US3] Complete timeout and refusal translation in `uitest-selenium/src/main/java/org/uitest/selenium/ChromeBrowserSession.java` and `uitest-selenium/src/main/java/org/uitest/selenium/SeleniumTransport.java`. Distinguish readiness, navigation, session and transport faults. Poll after a confirmed pre-click refusal only within the original deadline. Preserve the incomplete-input and uncertain-action outcomes without replay. Depends on T032–T034.
- [ ] T036 [US3] Coordinate once-only normal and managed-interruption teardown across `uitest-core/src/main/java/org/uitest/core/application/ScenarioExecutor.java`, `uitest-cli/src/main/java/org/uitest/bootstrap/Launcher.java` and `uitest-cli/src/main/java/org/uitest/cli/DiagnosticRenderer.java`, using the JDK/core contracts in `uitest-core/src/main/java/org/uitest/core/application/BrowserSession.java` and `uitest-core/src/main/java/org/uitest/core/application/BrowserSessionFactory.java`. Share the release deadline through browser rollback/release and context close, restore interruption status after protected cleanup, emit exit 3 with prior safe evidence on cleanup failure, and retain the first technical reason as primary when applicable. Depends on T031, T033–T035.
- [ ] T037 [US3] Extend `uitest-integration-tests/src/test/java/org/uitest/fixture/LoginFixture.java` and `uitest-integration-tests/src/test/java/org/uitest/acceptance/PackagedRunner.java` for delayed readiness, duplicate/missing targets, slow page load, cookie isolation, owned-process/profile observation and an outer watchdog that preserves evidence before cleanup. Keep the real browser and protocol tests loopback-only. Depends on T033.
- [ ] T038 [US3] Run Failsafe for `uitest-integration-tests/src/test/java/org/uitest/acceptance/FailurePackagedIT.java` and Surefire for `uitest-selenium/src/test/java/org/uitest/selenium/SeleniumTransportTest.java` using production transport settings. Retain the distinct JaCoCo exec data from each packaged child as established in T025. T039–T046 collect and enforce complete coverage. Record all case 3.1–3.7 results, original-deadline handling, one lost-response request and applied click, exit/stream evidence, zero residual owned resources and a clean signed-out rerun. Depends on T034–T037.

**Checkpoint**

The three stories can each be verified from their own cohort, with no dependence on public websites or prior browser state.

## Phase 6 — Polish and cross-cutting gates

**Purpose**

Enforce completion mechanically and make the packaged increment reproducible for maintainers and testers.

- [ ] T039 Activate same-version JaCoCo agents in `pom.xml` and `uitest-integration-tests/pom.xml` for Surefire and Failsafe. Connect their data to the existing per-child agent collection from `uitest-integration-tests/src/test/java/org/uitest/acceptance/PackagedRunner.java`. Require unique current-build data and identical original class directories. In `uitest-integration-tests/coverage-check.xml`, bind AntRun after Failsafe to check four independent 90% line ratios and one flat, line-weighted 90% aggregate. Fail on missing evidence or classes, class-ID mismatch, empty denominators and omitted production modules. Publish XML/HTML and all five results and document/justify any exclusions. Depends on T007, T025 and T038.
- [ ] T040 Bind OWASP Dependency-Check in all dependency-bearing modules through `pom.xml`, `uitest-core/pom.xml`, `uitest-yaml/pom.xml`, `uitest-selenium/pom.xml`, `uitest-cli/pom.xml` and `uitest-integration-tests/pom.xml`, including test scope. In `uitest-integration-tests/src/test/java/org/uitest/acceptance/VulnerabilityPolicy.java` and `uitest-integration-tests/pom.xml`, enforce [the scanner policy](verification.md#maven-verification-lifecycle) against machine-readable reports and trusted refresh records. Fail on scan failure, missing required feed records or last successful refreshes older than 24 hours, confirmed known exploitation, unsuppressed CVSS ≥7.0 and untriaged findings. Require scoped approved exceptions with expiry, review packaged dependencies and tool/plugin inventory, and document restricted CI refresh/cache provenance in `docs/architecture/vulnerability-gate.md`. Depends on T008, T038 and T039 for shared POM changes.
- [ ] T041 Run `uitest-integration-tests/src/test/java/org/uitest/acceptance/CoverageGateIT.java` against `uitest-integration-tests/coverage-check.xml`. Demonstrate rejection below either threshold type, including a low module paired with a passing aggregate, and rejection on missing, stale or mismatched evidence or an empty production line denominator. Confirm the valid evidence path counts instrumentable lines once, including actual child JAR exec data. Depends on T039.
- [ ] T042 Run `uitest-integration-tests/src/test/java/org/uitest/acceptance/VulnerabilityPolicyTest.java` and `uitest-integration-tests/src/test/java/org/uitest/acceptance/VulnerabilityGateIT.java` through the build gate. Show that missing/stale feeds, scan failure, policy findings and invalid suppressions fail, and that real current reports from trusted inputs pass policy or expose a blocking finding. Depends on T040.
- [ ] T043 [P] Publish the English tester guide in `README.md`. Use the shared `examples/login.yaml` and describe prerequisites, fixture setup, DSL 0.1 syntax and limits, invocation, outcomes, public labels and safe diagnostics, native input semantics and internal extension guidance. Depends on T030 and T038.
- [ ] T044 [P] Publish equivalent French guidance in `docs/fr/README.md` using the same example, schema, runtime prerequisites and CLI contract. Depends on T030 and T038.
- [ ] T045 [P] Under Constitution Principle VII, add Apache-2.0 text and applicable notices in `LICENSE` and `uitest-cli/src/main/resources/META-INF/NOTICE`, with distribution inclusion and metadata in `uitest-cli/pom.xml`. Record the approved module graph, data boundary, handler registration, browser timing/lifecycle, JUnit BOM and coverage decisions with evidence in `docs/adr/001-walking-skeleton.md`. Depends on T038–T042.
- [ ] T046 Run clean `verify` using `mvnw` or `mvnw.cmd` with pinned desktop-free Chrome, matching driver and trusted fresh vulnerability inputs. Follow `specs/001-walking-skeleton/quickstart.md` and both guides using `uitest-cli/target/uitest-runner-exec.jar` and `examples/login.yaml`. Check all 15 acceptance cases, requirement evidence, archive contents, no skipped mandatory work, the five JaCoCo results, scanner reports and teardown observations. Record the versions, browser/image, feed timestamps, evidence and any completion blockers in `uitest-integration-tests/target` reports. Depends on T041–T045.

## Dependencies and execution order

| Milestone | Required order | Evidence |
| --- | --- | --- |
| Setup | T001 → T002–T004 → T005 | Effective dependency/plugin versions, non-web Boot with Jupiter 5, schema compatibility, Surefire/Failsafe discovery and Chrome provisioning |
| Foundation | T005 → T006–T009; T009 → T010 → T011 | Architecture/gate contracts and compiling core unit tests |
| US1 MVP | Foundation → T012–T017; T010 + T011 + T019 → T020; T021 + T018 → T022; T020 + T022 → T023; T023 + T024 → T025 | Classified JAR with working real login, changed expectation and delayed URL |
| US2 | T025 → T026 + T027 → T028 → T029 → T030 | Complete rejection corpus, safe CLI exit 2, zero factory calls |
| US3 | T030 → T031–T033 → T034; T034 → T035 → T036; T033 → T037; T035 + T036 + T037 → T038 | Browser failure, original deadlines, transport request/effect counts and clean rerun |
| Completion | T038 → T039 → T040; T039 → T041; T040 → T042; T041 + T042 → T045; T041–T045 → T046 | Enforced architecture, coverage and security gates, bilingual quickstart and clean verify |

US2 and US3 extend the integrated slice. The phases have distinct verification cohorts and share the same production entry point. Within a phase, use task-specific dependencies when they are stricter than the milestone summary. At intermediate milestones run the named test cohorts with targeted Maven goals and report which evidence was collected. The full unfiltered clean verify is T046.

### Parallel examples

- Setup after T001 — prepare validator, Boot/discovery and browser probes in T002–T004 concurrently. Run the shared reactor proof in T005.
- Foundation after T005 — author T006–T009 concurrently in separate files.
- US1 — author T012–T017 concurrently from the approved contracts. Once their listed prerequisites are complete, implement core T018 and YAML ingress T019 concurrently.
- US2 after T025 — author the YAML corpus T026 and real-loader/process cohort T027 concurrently.
- US3 after T030 — author T031–T033 concurrently. T034 and T035 share session code and run in order.
- Polish after T038 — write the English and French guides T043–T044 concurrently. T045 can join any guide work still open once its gate prerequisites are met.
- Parallel workers author in separate files. Use isolated build outputs where parallel Maven runs would otherwise write the same reactor targets.

## Traceability

Acceptance numbering and expected evidence follow the [verification matrix](verification.md#acceptance-matrix). Each group below maps the requirement to both an accountable implementation path and verification work.

| Acceptance cases | Test and verification tasks |
| --- | --- |
| 1.1, 1.2, 1.3 | T012–T016, T024–T025, T046 |
| 2.1, 2.2, 2.3, 2.4, 2.5 | T013, T026–T027, T030, T046 |
| 3.1, 3.2, 3.3, 3.4 | T014, T031–T033, T038, T046 |
| 3.5 | T017, T032–T033, T038, T046 |
| 3.6 | T031, T033, T036–T038, T046 |
| 3.7 | T032–T033, T035, T038, T046 |

| Requirement | Implement and verify |
| --- | --- |
| FR-001 | T015–T016, T023–T025, T043–T044, T046 |
| FR-002 | T009–T010, T013, T019–T020, T026, T030 |
| FR-003 | T012–T013, T018–T020, T026–T030 |
| FR-004 | T012, T014, T016, T018, T021–T025, T033, T038 |
| FR-005 | T014, T017, T022, T025, T032, T035, T038 |
| FR-006 | T012, T014, T018, T021–T022, T025, T032–T035, T038 |
| FR-007 | T015, T023, T027–T030, T033, T036, T038 |
| FR-008 | T015–T016, T023, T025, T027, T030, T033, T036, T038, T046 |
| FR-009 | T012, T014, T018, T021, T031, T033–T034, T036–T038 |
| QR-001 | T001–T006, T010–T011, T018, T023, T025, T046 |
| QR-002 | T009, T012–T017, T026–T027, T031–T033, T046 |
| QR-003 | T009, T012–T016, T019–T020, T025–T030, T046 |
| QR-004 | T005, T008, T013–T015, T019–T020, T022, T023, T026–T030, T033, T040, T042, T046 |
| QR-005 | T004, T012, T014, T016–T017, T021–T022, T024–T025, T031–T038, T046 |
| QR-006 | T007, T025, T039, T041, T046 |
| QR-007 | T016, T019, T023–T025, T043–T044, T046 |
| SC-001 | T016, T024–T025, T043–T044, T046 |
| SC-002 | T013, T019–T020, T026–T030, T046 |
| SC-003 | T015–T016, T023, T025, T027, T030, T033, T036, T038, T046 |
| SC-004 | T012, T014, T016–T018, T022, T025, T031–T035, T038, T046 |
| SC-005 | T014, T021, T031, T033–T034, T036–T038, T046 |
| SC-006 | T004, T016, T021, T024–T025, T046 |

## Implementation strategy

1. Prove dependency and test-provider compatibility early. Check the effective build, validator resource handling and real Chrome prerequisites before relying on them.
2. Build and verify US1 as the internal MVP. Use the approved 0.1 parser and validator, actual Chrome and classified JAR from the first integrated milestone.
3. Extend the same path for US2 and US3. Run each story's independent tests and retain the prior story cohorts as regressions.
4. Finish only after the clean verify in T046 passes without skipped mandatory tests or gates. Keep test-first evidence, non-vacuous ArchUnit imports, packaged-process and HTTP transport evidence, all five line checks and dependency scan results. A failed gate, missing evidence or unresolved behavioral mismatch blocks completion.

D01–D04 and the readiness decisions govern every milestone. Scope remains one YAML file, one scenario, headless Chrome and the four approved operations behind the single `run` command. Later roadmap increments retain their documented capabilities.
