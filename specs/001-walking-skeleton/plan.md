# Implementation Plan — 001 Walking Skeleton

**Branch** `001-walking-skeleton` · **Initial design** 2026-11-29 · **Post-design review** 2026-11-30 · **Feature directory** `specs/001-walking-skeleton` · **Status** Final architecture decisions recorded and constitution check passed

## Summary

A tester launches one JAR with one YAML file. A complete, safe validation pass produces a typed definition before the runner acquires headless Chrome. A sequential engine runs the four supported operations and returns a separate result. Releasing the session and closing the application context precede rendering the terminal outcome and exiting. The [approved specification](spec.md) defines the contract. The [roadmap](../../ROADMAP.md) assigns further capabilities to later slices.

## Technical Context

| Concern | Decision |
| --- | --- |
| Language, build and distribution | Java 21 LTS, Maven 3.10.2 multi-module, Spring Boot 4.2.0 non-web executable JAR, constructor injection. |
| Interfaces and data | Picocli 4.7.7, experimental YAML DSL 0.1, SnakeYAML Engine 3.0.1, networknt 3.0.9, JSON Schema Draft 2020-12. |
| Browser | Local headless Chrome via Selenium ChromeDriver 4.51.0. One isolated profile/service/session per scenario. |
| Storage and scale | One filesystem input, transient in-memory definitions/results and a temporary browser profile. One suite, one scenario, ordered nonempty steps/instructions. No application data store or network listener in the runner. |
| Timing | Action readiness 10 s, URL assertion 5 s, page load 30 s, polling 100 ms, implicit wait zero. Monotonic elapsed time. Startup, transport and release bounds are defined below. |
| Quality | JUnit 5, AssertJ, Mockito for selected failure injection, ArchUnit, JaCoCo and dependency vulnerability checks. Linux without a desktop for CI. Support local documented JDK/Chrome environments including Windows. |
| License and audience | Apache-2.0 project and distribution. English identifiers and DSL. English/French tester guides and executable example. |

## Constitution Check

Constitution 1.0.0, the [active feature](../../.specify/feature.json), [vision](../../PRODUCT_VISION.md), [roadmap](../../ROADMAP.md), specification and [review checklist](checklists/requirements.md) informed the pre-design check. The post-design check applies [constitution 2.0.0](../../.specify/memory/constitution.md).

| Principle | Before research/design | After Phase 1 design |
| --- | --- | --- |
| I. Ports and adapters | Pass. Java 21, Maven, non-web Boot, CLI and Selenium fit the requested slice. | Pass. Directed Maven graph, plain core, explicit wiring, checked handler registries and ArchUnit evidence below. |
| II. Declarative contracts | Pass. Spec fixes DSL 0.1, cardinality, operations and URL/EQ. | Pass. Closed schema plus typed semantic validation, immutable ordered collections, result outside definitions. |
| III. Deterministic execution | Pass. One scenario and stop-first are consistent with incremental V1 delivery. | Pass. Validation precedes acquisition, one owner per session, monotonic polling, no replay of uncertain effects and explicit release precedence. |
| IV. Security and privacy | Pass. Data-only parsing, path validation, safe output and scanning apply immediately. | Pass. D01 applies the public metadata exception to suite, scenario and step IDs and names. Authors keep these labels free of sensitive values and the CLI escapes terminal controls. Bounded ingress, explicit tag rejection, fixed local schema, sensitive execution data protection and fail-closed dependency scanning remain required. |
| V. Test-first quality gates | Pass. QR-001–007 request all applicable tests. | Pass at design level. Fifteen acceptance cases, packaged browser runs, architecture checks and five enforced coverage thresholds are specified. |
| VI. CLI and reporting | Pass. One run command and four exits are the 001 public surface. | Pass. Real process tests for status/streams and context shutdown. Full V1 CLI/reporting stays with 008–009. |
| VII. Open-source contracts | Pass. Apache-2.0, bilingual guidance, independent version and ADRs apply now. | Pass. Planned license, tested example, two guides, provisional architecture decisions and separation of release/DSL versions. |
| Workflow and scope | Pass. Feature selected and requirements approved. | Pass. The Phase 1 artifacts include a validation quickstart, authoring and CLI contracts, and traceability for all 15 acceptance scenarios, FR-001–009, QR-001–007 and SC-001–006. Actual build and acceptance gates require implementation evidence. |

Principle IV permits display of the six author-supplied metadata fields under its scoped exception. The [authoring contract](contracts/authoring.md) states the author's responsibility, and the [CLI contract](contracts/cli.md) applies terminal escaping and structural fallback. The clear-text disclosure prohibition continues to protect sensitive execution data. The broader V1 lists are release commitments over multiple increments.

## Project Structure

**Feature documents** comprise this plan, [research](research.md), [data model](data-model.md), [authoring contract](contracts/authoring.md), [process contract](contracts/cli.md), [verification and traceability](verification.md) and [quickstart](quickstart.md). The following repository layout is proposed for implementation.

```text
pom.xml                       parent/aggregator, packaging pom
.mvn/wrapper/  mvnw  mvnw.cmd
uitest-core/                  src/main/java/org/uitest/core/{domain,application}
uitest-yaml/                  src/main/java/org/uitest/yaml/{parse,validation}
                              src/main/resources/schema/0.1/test-definition.schema.json
uitest-selenium/              src/main/java/org/uitest/selenium
uitest-cli/                   src/main/java/org/uitest/{cli,bootstrap}
                              src/main/resources/   trusted bootstrap/logging defaults
uitest-integration-tests/     src/test/java/org/uitest/{fixture,acceptance,architecture}
                              src/test/resources/   controlled invalid/variant inputs
examples/login.yaml           five instructions, public fixture values
README.md  docs/fr/README.md  docs/architecture/  docs/adr/  LICENSE
```

Use regular Maven classpath modules. Maven JAR boundaries and ArchUnit express the required modularity without a second JPMS module graph. Put local unit tests under the owning module's matching test namespace. Use English package names by responsibility and nouns for domain values. Reserve `Factory`, `Handler` and `Command` for the responsibilities they describe.

| Module and artifact | Public contracts and internals | Allowed dependencies and boundaries | Tests / production coverage |
| --- | --- | --- | --- |
| uitest-core, thin JAR | Immutable domain, RunTestFile, DefinitionLoader, BrowserSessionFactory/Session, typed handlers and results. Application owns sequencing, deadlines, classification and resource scope. | JDK only in production. Domain has no application, I/O, Spring, YAML, JSON, CLI, Selenium, logging or fixture dependency. Application may depend on domain. | Plain unit and behavioral contract tests with scripted sessions/time. ≥90% lines. |
| uitest-yaml, thin JAR | Public loader construction and core DefinitionLoader implementation. File selection, event reader/marks, schema, candidate mapping, semantic diagnostics internal. | Core plus Engine, Jackson tree and networknt. No Selenium, Spring, Picocli, CLI or sibling adapter. | File-through-model, schema, semantic and security corpus, including limits. ≥90%. |
| uitest-selenium, thin JAR | Public factory construction, implements browser ports. Owns Chrome provisioning, service, interaction/readiness and exception translation. | Core and Selenium Chrome client. No schema, YAML, Spring, Picocli or CLI. Hide driver/element types in implementation. | Adapter protocol and lifecycle tests, real browser evidence downstream. ≥90%. |
| uitest-cli, thin JAR plus executable `exec` classifier | Launcher, run command, renderer and root bean configuration. Commands depend on the core use case. Only bootstrap instantiates the adapters. | Core, both adapters, Picocli, Spring Boot/context, SLF4J and Logback. No server starter, persistence, fixture or test dependency at runtime. | Exit/stream, usage, assembly and shutdown tests plus packaged process. ≥90%. |
| uitest-integration-tests, test-only Maven JAR project | No production API or main source. Test classes provide a repository-local fixture main, acceptance harness, reactor ArchUnit and final coverage analysis. Disable install/deploy for this project. | Test-scope edges to the four thin artifacts. Resolve/copy the classified executable for ProcessBuilder. JDK HttpServer is fixture-only. Nothing in production depends on this project. | Failsafe, architecture, artifact inspection and cross-module contracts. Zero production lines by construction. Reclassify and include in coverage if main sources ever appear. |

### Maven dependency graph

A solid arrow means a production compile dependency. Dotted arrows are test dependencies in the final reactor project. The parent manages versions and builds modules. Its inheritance links do not imply runtime dependencies.

```mermaid
flowchart LR
    cli[uitest-cli] --> core[uitest-core]
    cli --> yaml[uitest-yaml]
    cli --> sel[uitest-selenium]
    yaml --> core
    sel --> core
    it[uitest-integration-tests] -.-> cli
    it -.-> yaml
    it -.-> sel
    it -.-> core
```

The parent owns coordinates, framework SemVer, Apache-2.0 metadata, compiler release/encoding/debug line info, module order, managed internal versions, BOM import order and shared test versions. Pin lifecycle and quality plugins centrally in pluginManagement. Activate actual executions in the appropriate modules, including Surefire, Failsafe, dependency scanning and JaCoCo. Check the effective POM, dependency tree and archive contents in CI. Keep the main CLI artifact thin for reactor consumers. Bind Boot repackage only in CLI at package, explicit launcher and classifier `exec`. Distribute that classified JAR (stable build filename `uitest-runner-exec.jar`), which contains CLI classes and production dependencies in Boot's nested layout.

### Runtime execution flow

```mermaid
sequenceDiagram
    participant CLI as Picocli / Boot launcher
    participant U as RunTestFile
    participant L as YAML loader
    participant E as ScenarioExecutor
    participant B as Selenium browser factory/session
    CLI->>U: run(selected path)
    U->>L: load entire definition
    alt invalid input
        L-->>U: located input problem
    else validated
        L-->>U: immutable TestDefinition
        U->>E: execute in order
        E->>B: open isolated session
        loop until end or first failure
            E->>B: registered handler calls session port
            B-->>E: observation or classified fault
        end
        E->>B: close acquired resources
        E-->>U: independent execution result
    end
    U-->>CLI: result
    CLI->>CLI: close context, render, flush, exit
```

The runtime callback from core into a loader or a browser passes through a core-owned port. It creates no compile-time edge to an adapter. See the [data model and registration rules](data-model.md) for inbound/outbound contracts and the assertion observation/comparison split.

## Browser lifecycle and interaction

**Acquisition.** Resolution is lazy inside the factory. Prefer a trusted, installed driver via an explicit driver-service executable and installed Chrome in its supported location. CI installs a matched, pinned pair and required OS libraries/fonts, a non-root account, intact sandbox and adequate shared memory. A local development fallback can use Selenium Manager's discovery/cache and authorized downloads. In restricted networks use the preinstalled binaries or a preseeded verified cache with offline mode and telemetry disabled. Do not fetch unpinned drivers during CI. An absent/incompatible binary gives BROWSER_STARTUP and a provisioning hint. The factory has one 60-second monotonic startup budget from entry through driver resolution, service and session creation, and initial timeout configuration. Clamp each startup operation to the remaining budget. If startup cannot finish within the budget, report BROWSER_STARTUP and begin bounded rollback.

Allocate a unique private temp profile and driver service on a free local port. Track ownership immediately after each successful acquisition. Use normal page-load strategy, headless Chrome, default TLS protections, no reused cookies/profile, no security-disabling flags. Configure implicit wait 0 and page load 30 s before exposing the session. Scope every operation to this service and profile. Set a 5-second connection timeout and a 45-second per-command response deadline after connection. The response deadline accommodates the 30-second page-load timeout. Apply smaller remaining startup or release bounds where applicable. Disable automatic retry of side-effecting commands throughout the transport. Exercise the production Selenium HTTP client configuration against a deterministic loopback WebDriver endpoint. Count received click requests and applied clicks when the endpoint applies a click and drops the response. [ChromeDriver client API](https://www.selenium.dev/selenium/docs/api/java/org/openqa/selenium/chrome/ChromeDriver.html)

**Release.** The factory owns resources until it returns a fully configured session. On failure unwind in reverse order even if a subsequent close fails. The engine then owns one session in a finally/resource scope. Start a single 15-second monotonic release budget at the first rollback or release step, or at context close when no browser was acquired. This budget includes application-context shutdown and any concurrent shutdown hook. Give WebDriver.quit at most 5 seconds and the process-stop fallback the remaining release time. Stop the service, terminate remaining *owned* child processes if necessary and remove the owned profile after confirming the processes stopped. Reserve time within the same budget for profile removal and context close. Make close idempotent and continue later cleanup steps on error. Capture owned handles/descendants while live, verify termination with bounded waits, and never kill processes by image name. For a managed interruption/termination use the same coordinated once-only close path with a bounded shutdown hook. Double close must be harmless. On budget expiry without confirmed release, report CLEANUP_FAILED when the runner can render a result. An external forced kill or machine loss can prevent the hook, cleanup and any runner-defined exit status. CI runs the runner in an isolated process group/container with an outer watchdog and residual-process checks. Keep release and context-close failure precedence as defined in the [CLI contract](contracts/cli.md#failure-translation).

**Navigation.** Dispatch one native get to the original URL. A command/page-load timeout is technical. Preserve the current step and instruction. No replay after loss of the response.

**Lookup and readiness.** For input and click use a plural exact HTML-ID locator, safely escaping special selector characters if using CSS. Verify the chosen Selenium locator returns *all* duplicate IDs with real Chrome. Take the count before filtering for readiness, including hidden duplicates. More than one is an immediate technical failure, zero means poll again. For one element inspect attachment, displayed state and enabled state. Discard a stale element during read-only probing, repeat the entire lookup and recheck uniqueness immediately before dispatch. A changing DOM allows a race across WebDriver commands. Use the chosen element handle, never silently substitute a new match after dispatch.

- **Input** requires a visible enabled keyboard-editable text field (including password) or text area, with no read-only state. Reject file upload targets. Use native clear once, then call Selenium's native `sendKeys` once with the unchanged parsed string if nonempty. The empty string clears the field. WebDriver may interpret certain characters as special keyboard commands. Feature 001 uses native behavior without custom escaping, character transformation, special-key filtering, additional validation or alternative typing mechanisms. Treat a changed target or error after clear as a technical incomplete/uncertain action. Never restart replacement.
- **Click** requires a displayed enabled element eligible for a native pointer click. The remote end scrolls into view and tests the in-view center for obstruction. Visibility/enabled alone cannot prove that an overlay has cleared. An explicit native refusal that confirms no click occurred, such as a protocol-level intercepted click, can return to readiness polling under the original 10 s deadline. Recheck count and readiness before another click request. On an unknown transport result, navigation timeout, lost session or any indication the click may have happened, stop without replay. Use only native clicks on a single match. Test the explicit refusal separately from a lost response after the click occurred. [WebDriver click algorithm](https://www.w3.org/TR/webdriver2/#element-click)

**Deadlines.** Start each readiness or assertion budget immediately before its first probe. For navigation, the page-load budget begins at dispatch. Probe immediately, compare elapsed `nanoTime() - start` against the fixed budget, then pause interruptibly for at most min(100 ms, remaining). Measure elapsed again after each remote probe and before starting the side effect. Admit an observation completed by the deadline. Start any side effect strictly before the readiness deadline and never grant a fresh budget per poll, stale element or confirmed pre-click refusal. Keep the last eligible readable observation. Equal URL at an eligible sample passes. A readable URL remaining unequal expires as an assertion failure. A lost session, transport fault or inability to obtain even one readable sample is technical. If a command straddles the deadline, a late equality cannot retroactively pass. The readiness timeout governs *starting* a ready action. Page loading, in-flight native commands, OS scheduling, shutdown and diagnostic emission can extend wall time. Keep calls finite, decline further polls once expired, and use a larger harness watchdog. Tests use fake time for precise boundaries and generous independent process bounds for real Chrome.

## Verification, open-source foundation and scope

[Verification and traceability](verification.md) defines the test-first order, fixture behavior, ownership evidence and mandatory Maven gates. [Quickstart](quickstart.md) gives the intended validation run from a clean checkout. During implementation add the complete Apache License 2.0 text, license metadata and applicable third-party notices to the distribution. Publish English/French prerequisites, invocation, syntax, limits, exit codes, troubleshooting and the supported internal extension mechanism. Keep one runnable example and one packaged schema. Run that example using both guides, including a change to expected URL. Record the module graph, data boundary, handler dispatch, browser timing/lifecycle, JUnit BOM and coverage decisions in `docs/adr/` with alternatives, status and evidence. Research entries serve as proposed decision records for review. [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0)

002 can version the authoring adapter. 003 can extend the typed actions and browser adapter. 004 can add typed assertion bindings and timing behavior. Later features can extend the same use case, isolated context, loader or result when their specifications call for it. No user configuration SPI, plugin loader, multi-run selection, report writer, server or additional browser is required in 001.

## Risks and review decisions

- **D01.** Display public author-supplied suite, scenario and step IDs and names with terminal escaping under Principle IV. Use safe structural references and source positions where malformed input precludes reliable extraction. Preserve protection for sensitive execution data.
- **D02.** Clear a ready text field and use native `sendKeys` with the parsed string. Explicit keyboard interactions and any justified custom escaping may be considered in 003 or later.
- **D03.** Prove no replay at the HTTP boundary with the production client and a loopback endpoint. Separately verify that a confirmed pre-click refusal can return to readiness within the original deadline.
- **D04.** Reject explicit standard and custom YAML tags during event validation. Preserve implicit typing within the supported YAML subset.

The plan retains fail-closed cleanup precedence (including exit 3 after a mismatch), safe URL projections, YAML resource ceilings and the scan findings policy. Material conflicts discovered in implementation must return to the maintainer.

The primary technical risks are a blocked WebDriver call or orphan on a broken host, DOM mutation between lookup and native interaction, and version drift in the browser or vulnerability feed. The design pairs protocol-level failure injection with packaged evidence and records platform-specific provisioning in CI. Exact browser image, project-level binary compatibility and scan results remain unverified until the reactor exists.

## Complexity Tracking

No constitutional waiver requested.
