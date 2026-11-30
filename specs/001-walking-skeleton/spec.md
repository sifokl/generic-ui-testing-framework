# Feature Specification: 001 — Walking Skeleton

**Feature Branch**: `001-walking-skeleton`

**Feature directory**: `specs/001-walking-skeleton`

**Created**: 2026-11-29

**Status**: Clarified — approved requirements

**Input**: Deliver a production foundation on which a functional tester can describe a local login in YAML, run it through an executable JAR and determine the result.

## Clarifications

### Session 2026-11-29

- Q: How are assertions authored and validated? → A: Use `assert` with `type`, `operator` and `expected`. 001 accepts only `URL` and `EQ` and compares the observed URL by exact string equality.
- Q: How are definitions versioned, structured and identified? → A: Require the experimental string version `"0.1"`, one suite with exactly one entry in its `scenarios` sequence, and nonblank, parent-scoped unique IDs and nonblank names for suites, scenarios and steps. Identify instructions by position.
- Q: How long do browser operations wait and how do failures surface? → A: Allow 10 seconds for action readiness, 5 seconds for URL assertions and 30 seconds for page load. Poll every 100 milliseconds with zero implicit wait. Reject ambiguous matches immediately and do not retry side-effectful actions after an uncertain outcome.
- Q: How does Chrome run in 001? → A: Default to headless Chrome for unattended CLI and CI execution, including browser tests without a graphical desktop session.
- Q: Which invocation, exit codes and branch apply? → A: Keep `java -jar <runner.jar> run <file.yaml>` and exit codes 0 for pass, 1 for assertion failure, 2 for invalid input and 3 for technical execution error. The feature branch is `001-walking-skeleton`.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Run a login test from a file (Priority: P1)

A functional tester writes down how to sign in and which page should open. They run that file from the command line and use the result to decide whether the application behaved as expected.

**Why this priority**: One real browser journey with a meaningful pass or fail is the smallest useful product.

**Independent test**: Use the packaged runner and the local fixture in an environment without a graphical desktop session. Run the supplied example, edit only its expected URL, and run it again.

**Acceptance scenarios**

1. **Given** the local login page, non-sensitive fixture credentials and a valid five-instruction file, **when** the tester runs the executable JAR with that file, **then** it navigates, fills the identity field, fills the password field, clicks submit and checks the URL in that order. The fixture observes the submission, the expected URL is reached, the default headless run reports a pass and exits with code 0.
2. **Given** the same scenario with a different valid expected URL, **when** the browser remains at the actual destination until the wait expires, **then** the CLI reports an assertion failure, displays the public suite, scenario and step IDs and names with terminal control characters escaped, identifies the instruction position, shows the expected and observed URLs where safe, and exits with code 1. No subsequent instruction executes.
3. **Given** a fixture that briefly delays the destination page, **when** the expected URL becomes observable within 5 seconds, **then** the same assertion passes without any tester-authored sleep.

### User Story 2 - Correct a definition before a browser starts (Priority: P1)

A tester can correct a mistake in the file from the diagnostic alone, including when that mistake is in the last step.

**Why this priority**: A partially executed invalid scenario can interact with the application before the tester knows the file is unusable.

**Independent test**: Request a run with each invalid file below. Observe the diagnostic, unsuccessful exit and browser session start count.

**Acceptance scenarios**

1. **Given** malformed YAML, a missing instruction list or a field with the wrong type, **when** execution is requested, **then** the runner rejects the file, identifies the structural or parsing problem and its location where known, and creates zero browser sessions. Where identity metadata cannot be reliably extracted, the diagnostic uses safe structural references and source positions where available.
2. **Given** an unknown operation, a blank locator, conflicting operations in one instruction or a duplicate mapping key, **when** execution is requested, **then** the runner identifies the invalid definition and reason, executes zero instructions and returns an unsuccessful exit code. This applies even if every earlier instruction is valid.
3. **Given** a missing, numeric or unsupported version, or a `scenarios` sequence with zero or multiple entries, **when** execution is requested, **then** the runner reports invalid input, exits with code 2 and creates zero browser sessions.
4. **Given** a missing or blank suite, scenario or step ID or name, duplicate step IDs in the same scenario, or an unsupported assertion type or operator, **when** execution is requested, **then** the diagnostic identifies the offending field and enclosing context where available, the process exits with code 2 and no browser session starts.
5. **Given** an otherwise valid definition whose scalar or collection has an explicit YAML tag, standard or custom, **when** execution is requested, **then** the runner reports invalid input at the tag's source position, exits with code 2 and makes zero browser session requests.

### User Story 3 - Diagnose an interrupted run and rerun cleanly (Priority: P2)

A tester can tell whether an expectation failed or the runner could not perform an action. After either outcome they can rerun the test in a fresh session.

**Why this priority**: A technical error must be visible to both the tester and unattended jobs. Leftover sessions or inherited login state make reruns unreliable.

**Independent test**: Run controlled variants of the local fixture and observe the terminal outcome, attempted interactions and browser resources owned by each run.

**Acceptance scenarios**

1. **Given** a valid locator matching two submit buttons, **when** click is attempted, **then** neither button is clicked. The runner displays the suite, scenario and step IDs and names and the instruction position, reports the multiple matches immediately as a technical execution error and exits with code 3.
2. **Given** a valid file whose target field never becomes available, **when** the 10-second action readiness timeout expires, **then** the runner identifies the field instruction and reason, ends the scenario with a technical error and returns an unsuccessful exit code.
3. **Given** a valid file and an unavailable browser or a lost session, **when** startup or an instruction fails, **then** the runner surfaces a technical error, identifies the affected operation where known and releases any resources it acquired.
4. **Given** a valid navigation to a fixture page that exceeds the 30-second page load timeout, **when** navigation times out, **then** the runner reports a technical execution error, exits with code 3 and releases the session.
5. **Given** a submit click whose outcome becomes uncertain after dispatch, **when** execution cannot confirm completion, **then** the runner reports a technical error and never dispatches the click a second time.
6. **Given** separate passing, assertion-failing and technically unsuccessful runs, **when** each terminates, **then** no session or browser resource created by that run remains active. A subsequent run starts without prior login state.
7. **Given** an explicit WebDriver refusal that confirms the click did not occur, **when** time remains in the original 10-second readiness window, **then** the runner may return to readiness polling and attempt the click once a single target is ready. If that window expires first, it reports a technical error without a further click request.

### Edge Cases

- An unreadable or missing selected file produces an actionable input diagnostic and an unsuccessful exit before any browser starts.
- A well-formed locator can be checked for a nonblank value before launch. Its live match count can only be evaluated on the page. An ambiguous match stops the action immediately.
- Two steps in the same scenario may share a name if their IDs differ. A later step repeating an earlier step ID makes the file invalid.
- A reachable page with the wrong URL at the deadline fails the assertion. Inability to read the URL because the session is lost is a technical error.
- Diagnostics for malformed files, password-field input and URLs containing sensitive values must give safe context without echoing sensitive execution data. Authors must keep secrets and sensitive information out of public suite, scenario and step IDs and names.
- YAML quoting and escaping determine the parsed input string. Selenium interprets certain characters as native keyboard commands, so those characters may produce key actions rather than literal text.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001** — The tester MUST be able to launch an executable JAR unattended with one selected YAML file. The increment MUST supply a runnable login definition, deterministic local fixture, and English and French instructions covering the invocation, fixture setup, syntax and exit codes.
- **FR-002** — The file MUST declare the experimental DSL version `"0.1"` as a top-level string, independent of the framework release version. One suite MUST contain a `scenarios` sequence with exactly one scenario, enforced by JSON Schema. The scenario MUST contain ordered steps with ordered instructions. Suites, scenarios and steps MUST have nonblank string `id` and `name` fields. IDs MUST be unique within their parent scope. Each instruction MUST name one operation and supply its required operands.
- **FR-003** — Before requesting a browser session, the runner MUST safely parse the entire selected file, apply JSON Schema structural validation and check the meaning of supported instructions. It MUST reject malformed input, explicit YAML tags (standard and custom), unknown instructions, missing, extra or invalid parameters, duplicate keys and ambiguous definitions. Ordinary implicit YAML scalar and collection typing remains supported. Missing or unsupported versions, invalid entity identities or cardinalities, and unsupported assertion types or operators MUST be rejected before browser startup. Errors MUST identify the file, reason and affected location where known.
- **FR-004** — For a valid scenario the runner MUST start an isolated Chrome session in headless mode by default, runnable unattended without a graphical desktop, execute steps and instructions sequentially in declaration order, and stop the scenario at the first failed instruction. Running it again against identical fixture conditions MUST produce the same outcome.
- **FR-005** — The runner MUST navigate to the supplied URL, replace the contents of a directly located form field using native Selenium input, and click a directly located element. It MUST pass the parsed YAML string unchanged to native `sendKeys` for nonempty input and clear the field for empty input. Native interpretation of special-key characters applies without an additional validation rule. Input and click MUST act only on a single matching element. Multiple matches MUST immediately yield a technical ambiguity error without acting on any match.
- **FR-006** — The generic `assert` instruction MUST accept only `type: URL` with `operator: EQ` in 001 and MUST compare the browser's observed URL to `expected` by exact string equality. Additional types and operators MUST be able to use the same operand structure in future increments. The runner MUST use the documented timeouts and polling defaults below. Unavailable interaction targets and navigation timeouts MUST yield technical execution errors. A readable URL that never equals the expectation within the assertion timeout MUST yield an assertion failure.
- **FR-007** — Each invocation MUST emit a minimal result separate from the input file. It MUST distinguish passed, assertion failed, invalid input and technical error. Diagnostics MUST identify the cause, display the affected suite, scenario and step IDs and names as public author-supplied labels with terminal control characters escaped, and identify the ordered instruction position whenever that context is reliably available. For malformed input use safe structural references and source positions when labels cannot be reliably extracted. A URL mismatch MUST include safe expected and observed values.
- **FR-008** — The process MUST return a stable, documented exit code for each supported outcome. A passing run is the only successful exit. A cleanup failure MUST produce exit 3 and preserve any safe evidence of the original outcome as defined in the [CLI contract](contracts/cli.md#failure-translation). The feature's behavioral contract tests MUST cover the published mapping.
- **FR-009** — All browser resources that the runner acquires MUST be released after success, assertion failure, technical failure and partial startup. The runner MUST surface fatal technical errors and MUST NOT share mutable global execution state or a static browser driver between runs.

### Authoring and CLI contract for 001

| Part | Approved contract |
| --- | --- |
| File shape | A top-level string `version` equal to `"0.1"` and one `suite` mapping. The suite's `scenarios` sequence contains exactly one scenario. Each scenario contains a nonempty `steps` sequence and each step contains a nonempty `instructions` sequence. |
| Identity | Suite, scenario and step mappings each require a nonblank string `id` and `name`. These public labels appear in diagnostics. Authors must keep them free of secrets and sensitive information. IDs are unique within the containing file, suite and scenario, respectively. Instructions are identified by their ordered position within the step. |
| Instructions | Each instruction is a mapping with one operation and a mapping of operands. `navigate` takes `url`. `input` takes `locator` and `value`. `click` takes `locator`. `assert` takes `type`, `operator` and `expected`. Only the listed keys are accepted. |
| Values | `url` and `expected` are literal absolute HTTP or HTTPS URL strings. A direct locator contains one nonblank string field `id` for the HTML element ID. Input values use ordinary YAML string parsing and native WebDriver keyboard semantics. Explicit YAML tags are invalid. |
| Invocation and outcomes | `java -jar <runner.jar> run <file.yaml>`. Exit codes are 0 for passed, 1 for assertion failure, 2 for invalid input and 3 for technical execution error. |

The following defaults apply to this increment.

| Parameter | Value |
| --- | --- |
| Action timeout | 10 seconds |
| Assertion timeout | 5 seconds |
| Page load timeout | 30 seconds |
| Polling interval | 100 milliseconds |
| Selenium implicit wait | 0 seconds |

Actions wait for the single target to become ready. The URL assertion observes the browser
URL until it matches or the deadline expires. Readiness and assertion waits MUST use
bounded polling without arbitrary fixed sleeps or nonzero implicit waits. The runner MUST
NOT automatically repeat a side-effectful action after an uncertain execution outcome.
An explicit WebDriver refusal that confirms no click occurred may resume readiness polling
within the original action deadline.

The example demonstrates the approved syntax. Applications supply their own URLs, ports,
non-sensitive fixture values and element IDs.

```yaml
version: "0.1"

suite:
  id: authentication
  name: Authentication tests

  scenarios:
    - id: login-success
      name: Successful login

      steps:
        - id: open-login
          name: Open login page

          instructions:
            - navigate:
                url: "http://localhost:8080/login"

        - id: authenticate
          name: Enter credentials and submit

          instructions:
            - input:
                locator:
                  id: email
                value: "tester@example.com"

            - input:
                locator:
                  id: password
                value: "fixture-password"

            - click:
                locator:
                  id: btn_signin

        - id: verify-login
          name: Verify successful authentication

          instructions:
            - assert:
                type: URL
                operator: EQ
                expected: "http://localhost:8080/me"
```

### Constitutional constraints and required automated tests

These gates apply from this increment onward. Each test category below is explicitly required for task generation.

- **QR-001 — Production foundation.** Apply Principle I of the [constitution](../../.specify/memory/constitution.md). Use Java 21 LTS, a Maven multi-module build, modular non-web Spring Boot assembly, constructor injection, Picocli and Selenium WebDriver. Mandatory ArchUnit tests MUST enforce the domain core's independence from Spring Boot, Selenium, Picocli and YAML parsing libraries. The design MUST allow new internal handlers without editing the central execution algorithm.
- **QR-002 — Test first.** Define and test behavioral contracts before implementing them. Require JUnit 5 unit tests for validation decisions, instruction order, exact URL equality, wait defaults and outcome classification. Require integration tests of file selection through validation, execution and cleanup, including partial startup. Use AssertJ and Mockito where appropriate and follow Arrange, Act, Assert.
- **QR-003 — Contract and validation tests.** Require behavioral contract tests for each supported instruction, the CLI result and exit mapping. Require JSON Schema tests for the approved example, required string version, scenario cardinality, required identity fields, and generic assertion shape. Require semantic validation tests for unsupported versions, whitespace-only identities, duplicate IDs within scope, unsupported assertion types or operators, invalid operands and ambiguous definitions. Verify every invalid-file case creates zero sessions.
- **QR-004 — Security.** Require security tests for safe data-only YAML parsing, rejection of explicit standard and custom tags, arbitrary Java deserialization, executable instructions and unsupported file references, validated input paths and protection of sensitive execution data in all output. Verify safe rendering of public labels and safe structural diagnostics when labels cannot be reliably extracted. YAML MUST NOT enable arbitrary shell commands or JavaScript. Dependencies MUST be checked for known vulnerabilities.
- **QR-005 — Browser evidence.** Require end-to-end tests through the packaged JAR with default headless Chrome and a deterministic local web application in an environment without a graphical desktop. Cover pass, exact URL mismatch, delayed readiness, missing and ambiguous targets, navigation timeout, isolation and cleanup. Integration and contract tests MUST verify timeout classification, 100 ms polling, zero implicit wait, unchanged handoff of parsed input to native Selenium, and no repeat of a side-effectful action after uncertain dispatch. Exercise the production Selenium HTTP client against a deterministic loopback WebDriver endpoint and count click requests and applied clicks. Separately verify readiness polling after a confirmed pre-click refusal within the original deadline. Automated tests MUST NOT depend on unstable public websites.
- **QR-006 — Coverage and completion.** JaCoCo MUST enforce at least 90% line coverage across production code in aggregate and at least 90% independently for every Maven module containing production code. Explicitly document and justify every exclusion, including appropriate generated-code exclusions. All mandatory quality gates MUST pass without weakening them.
- **QR-007 — Contract consistency.** The runnable example, schema, English and French user instructions and CLI behavior MUST agree. The fixture supplies non-sensitive test values. The framework MUST keep fixture-specific login knowledge outside its generic execution behavior.

### Key Entities

- **Test definition** — The selected author-owned file. Its independent DSL version selects the authoring contract. The suite owns the scenario sequence, constrained to one entry in 001. Suites, scenarios and steps have IDs and names. Steps group ordered instructions, including generic assertions with a type, operator and expected value.
- **Direct locator** — The instruction's description of a page element. Its validity in the definition and the number of live matches are distinct checks.
- **Browser session** — The isolated browser context acquired for one scenario and released when the run ends.
- **Execution result** — The terminal outcome, diagnostic context and corresponding process exit code. Producing it leaves the test definition intact.
- **Local fixture** — A deterministic login page and destination, with controlled variants for observing order, bounded waits and failures.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001** — Using the supplied instructions, a tester can write and run the five-instruction login journey, change its expected destination and rerun it with zero changes to framework or application code. The first run passes and the second reports the failed check.
- **SC-002** — Every invalid selected input, including a missing file, a rejected YAML construct and an error in the final instruction, makes zero browser factory requests and identifies the reason the tester must correct. It exits with code 2 unless cleanup precedence applies.
- **SC-003** — Across the four outcome cases, the observed process status agrees with the documented mapping in every case. When execution reaches a failed instruction, the diagnostic displays the public suite, scenario and step IDs and names with terminal control characters escaped, together with the instruction position.
- **SC-004** — The ambiguous-button fixture records zero clicks. Measure the 5-second assertion and 10-second readiness windows from the first probe and the 30-second page-load timeout from navigation dispatch. Observations completed by the applicable polling deadline are eligible. An in-flight command can extend elapsed run time, but a late observation cannot pass or authorize a new action. Classify each timeout according to FR-006. The loopback WebDriver endpoint records exactly one click request and one applied click when the response is lost after applying the click. After a confirmed pre-click refusal, any subsequent click request begins within the original readiness window.
- **SC-005** — After each of the three executed outcomes, zero runner-owned browser sessions remain and the next scenario begins signed out.

- **SC-006** — The packaged example runs unattended without a graphical desktop and reaches the expected destination in the deterministic fixture.

## Assumptions

- The tester has a compatible Java runtime and local Chrome environment. The fixture is supplied with the increment and reachable locally for successful runs. The tester needs no Java or Selenium development skills.
- The fixture URLs, port, credentials and HTML IDs are illustrative. The documented run uses non-sensitive fixture inputs and needs no external configuration.
- This first product increment depends on the ratified constitution, [product vision](../../PRODUCT_VISION.md) and [roadmap](../../ROADMAP.md). No preceding product increment is required.

### Scope boundaries

Feature 002 owns the formal versioned DSL contract, compatibility policy and migration rules. Later increments own the full action and assertion catalogs and additional operators, Firefox and Edge, complete browser configuration, external timeout configuration, configurable polling, explicit DSL wait instructions, smart waits and assertion modes, functional performance measurements, multi-environment and external configuration, runtime variables and secret providers, Object Repository, reusable parameterized steps, hooks, multi-file and multi-scenario execution, tag and identifier filtering, complete failure-policy management, soft assertions, HTML/JSON/JUnit XML reports, failure screenshots and the complete CLI catalog.

All constitutional post-V1 deferrals apply, including parallel execution, Selenium Grid, HashiCorp Vault, data-driven testing, conditions and loops, external plugin loading, visual regression, graphical interfaces and AI-generated scenarios.
