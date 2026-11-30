# Domain model and runtime ownership

All types below are proposed Java names. Production namespaces start at `org.uitest`. Only values needed to run the approved grammar enter the domain. A caller can execute the same TestDefinition twice without copying or resetting it.

| Model | Representation and invariants |
| --- | --- |
| Test definition | `TestDefinition(DslVersion version, TestSuite suite)`. One non-null suite. `DslVersion` has a single supported wire spelling, the string `0.1`. Framework artifact versions live in Maven. |
| Identity | `EntityIdentity(String id, String name)` shared by suite/scenario/step. Reject null or values for which Java 21 String.isBlank() is true. Retain exact strings, permit duplicate display names. Sibling uniqueness compares IDs with String.equals. IDs and names are public author-supplied labels. The CLI escapes them for terminal display. |
| Suite | `TestSuite(EntityIdentity identity, List<TestScenario> scenarios)`. File owns suite identity. Suite owns scenario IDs. Constructor copies a non-null list, rejects null members and requires exactly one entry for 001. Collection ownership survives a future change to cardinality. |
| Scenario | `TestScenario(EntityIdentity identity, List<TestStep> steps)`. Positive size, ordered, unique step IDs within this scenario. No global ID registry. |
| Step and ordered instruction | `TestStep(EntityIdentity identity, List<Instruction> instructions)`. Positive size. List order is authoritative. Derive the 1-based instruction position from its index during traversal. A separate mutable ordinal or instruction ID would duplicate information. |
| Instruction | A closed Java 21 `sealed interface Instruction` with record variants for the four operations. The permits list and authoring adapter change when admitting a new variant. The execution loop remains generic. |
| Navigation | `Navigate(HttpUrl url)`. A value type retains the original absolute HTTP/S string after validation. Never compare normalized URI objects in assertions. |
| Direct locator | `DirectLocator(String id)`. One non-null HTML ID for which Java 21 String.isBlank() is false. It binds to a live element relative to the current page only when an action executes. |
| Input | `Input(DirectLocator locator, LiteralText value)`. Retain the parsed YAML string exactly, including an empty string. Redact the literal's string representation. Replacing an existing field is one logical action comprising clear and a native `sendKeys` call with the unchanged string if nonempty. |
| Click | `Click(DirectLocator locator)`. Single live match required. |
| Generic assertion | `Assert(AssertionType type, ComparisonOperator operator, HttpUrl expected)`. Enum values `URL` and `EQ` only. Construct only the supported tuple. A future assertion with another expected value type can extend the operand model within the assertion package. |
| Execution context | An invocation-local cursor with safe source identity, suite/scenario/step identities and current instruction number/operation. Advance by making a new context for each instruction. Browser ownership is local to the enclosing scenario resource scope. No data for future variables or hooks. |
| Browser session | Core-owned `BrowserSessionFactory.open()` and `BrowserSession` ports. Factory returns a fully initialized session or throws one classified technical fault after unwinding partial ownership. Session exposes navigate, replaceText, click, currentUrl and close. All signatures use Java/core types. Readiness of a concrete element belongs to the browser adapter. |
| Terminal outcome | `Outcome` with PASSED, ASSERTION_FAILED, INVALID_INPUT and TECHNICAL_ERROR. Only the CLI assigns integer exit codes. The terminal result and its CLI projection together carry the public contract. |
| Result and diagnostic | `ExecutionResult(Outcome outcome, List<Diagnostic> diagnostics)` owns a snapshot of diagnostic data. A pass has no failure. A failure has a primary diagnostic plus any secondary cleanup/execution evidence. `Diagnostic` holds category, safe reason and `DiagnosticContext` (safe file, reliably available public IDs and names, location, operation and 1-based instruction position as applicable). A malformed definition can supply a safe structural location and source position without a label. URL mismatches carry separate safe displays for the expected and observed values, with the differing component identified if the projections coincide. No live session, definition, raw exception, Selenium element, raw literal or parser node in a result. |

Prefer records for immutable values and copy lists with `List.copyOf` before publishing. Do not rely on generated record `toString` for URL, text or composite objects carrying user data. Keep raw comparisons and command arguments in memory only as long as needed. Use ordinary classes with final constructor-injected dependencies for services, registries and lifecycle owners.

## Application contracts

- **RunTestFile** is the concrete inbound use case. Accept a selected filesystem path, delegate to the core-owned `DefinitionLoader` port, then run the complete validated definition through `ScenarioExecutor`. The CLI needs one entry point. A second inbound interface would duplicate its only implementation.
- **DefinitionLoader** returns one definition or a categorized input problem with safe source context. Its YAML implementation handles all I/O, marks and candidate mapping. ScenarioExecutor can be tested directly with validated values.
- **InstructionHandler<T extends Instruction>** declares a `Class<T>` key and handles that type against the current session/context. Constructor registration builds an immutable class-to-handler map. Verify duplicate keys and completeness against the sealed instruction variants at startup, before parsing files or acquiring Chrome. A lookup defect is technical. Centralize the checked `Class.cast` in registry dispatch. No raw input map reaches a handler.
- **Assertion execution** uses the same registered Assert handler. Inside it, a small immutable table keyed by (type, operator) binds a URL observation function (`BrowserSession.currentUrl`), exact `String.equals` comparison against the original expected string, and safe detail formatting. The bounded poll repeatedly evaluates just that read and comparison. At construction verify exactly one binding per admitted pair and full coverage of admitted pairs. Unsupported author-supplied pairs are input errors. Misconfigured built-in bindings are technical startup errors. The single pair needs no comparator hierarchy. In 004 a typed rule can pair an observation and comparator for a numeric or other operand, registering its compatible combinations. The outer loop sees the same Assert instruction.
- **Time** uses a small constructor-injected monotonic ticker and interruptible pause function. Core owns the deadlines and exposes one public bounded-polling utility in its application API so its assertion handler and the Selenium adapter can share it. The API accepts read-only probes and a deadline using JDK/core types. Selenium owns readiness checks and native command dispatch. Side effects stay outside the polling callback. No user-facing timeout configuration is introduced.

## State and error ownership

```mermaid
stateDiagram-v2
    [*] --> Validate
    Validate --> Invalid: file or definition rejected
    Validate --> Acquire: complete definition
    Acquire --> Execute: initialized session
    Acquire --> Technical: failed startup and rollback
    Execute --> Release: pass, mismatch, technical fault or interruption
    Release --> Passed: all passed and closed
    Release --> Failed: assertion failed and closed
    Release --> Technical: execution or release failed
    Invalid --> [*]
    Passed --> [*]
    Failed --> [*]
    Technical --> [*]
```

An assertion mismatch is an ordinary execution verdict. Input problems and adapter faults can each use one boundary exception with a closed reason category and an optional internal cause. Accumulate safe diagnostics in the use case only across execution and release. See [CLI outcomes and precedence](contracts/cli.md) for which diagnostic is primary.
