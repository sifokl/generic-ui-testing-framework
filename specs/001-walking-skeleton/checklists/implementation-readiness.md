# Implementation Readiness Checklist for 001 Walking Skeleton

**Purpose**  
Review requirements and design contracts before implementation against [constitution v2.0.0](../../../.specify/memory/constitution.md).

**Created**  
2026-11-30

**Feature**  
[Walking Skeleton specification](../spec.md) and [implementation plan](../plan.md)

**Review ownership**  
Mark an item `[x]` once a reviewer determines that the documented requirement satisfies the criterion.

## Traceability and acceptance criteria

- [ ] CHK001 Does the verification matrix link each acceptance scenario to every governing FR, applicable QR and measurable SC, including FR-008 for cases 2.2, 2.4 and 3.2 where an unsuccessful process status is expected? [Traceability, spec FR-008 and SC-003, verification §Acceptance matrix]
- [ ] CHK002 Do SC-002 and the validation contract define the same acceptance threshold by requiring zero browser factory requests for invalid input, including a defect in the final instruction, a missing file and a rejected YAML construct? [Measurability, spec FR-003, QR-003 and SC-002, authoring §From bytes to an executable definition, verification §Cross-cutting requirement evidence]
- [ ] CHK003 Do the acceptance criteria define the time origin, eligible observation at the deadline and treatment of in-flight command overruns clearly enough to interpret SC-004 for each timeout class? [Measurability, spec FR-006 and SC-004, plan §Browser lifecycle and interaction, verification §Acceptance matrix]

## Hexagonal architecture and ownership

- [ ] CHK004 Do the module graph and architecture gate define the same allowed dependencies, including JDK-only core, core-owned ports, wiring confined to CLI bootstrap and a test-only fixture outside the distribution? [Consistency, constitution §I and §V, spec QR-001 and QR-007, plan §Project Structure, verification §Cross-cutting requirement evidence]
- [ ] CHK005 Is there a consistent allocation of deadline and readiness responsibilities that gives the Selenium adapter legal access to any shared polling utility? The data model describes a package-level core utility and names a caller in a different module. [Conflict, plan §Project Structure and §Browser lifecycle and interaction, data model §Application contracts]
- [ ] CHK006 Do the handler extension requirements identify the permitted registration and operand changes, the invariant sequencing loop, and the startup classification for a missing or duplicate built-in registration? [Clarity, constitution §I, spec QR-001, data model §Application contracts, research §Architecture decisions for ADRs, CLI §Failure translation]

## YAML authoring and validation

- [ ] CHK007 Do the grammar, domain invariants and schema requirements agree on one string version, one suite, one scenario, ordered nonempty lists, one allowlisted operation per instruction and closed operand objects? [Consistency, spec FR-002 and FR-003, authoring §From bytes to an executable definition, data model §Domain model and runtime ownership]
- [ ] CHK008 Does D04 define explicit tag rejection across scalars, keys and collections with a safe source position, while preserving implicit YAML 1.2 typing within the admitted subset? [Coverage, spec FR-003 and QR-004, plan D04, authoring §From bytes to an executable definition and §Safe authoring diagnostics]
- [ ] CHK009 Does the contract specify one Unicode whitespace predicate for identities and locators, shared by semantic validation and core construction, alongside exact sibling ID comparison and decoded mapping-key duplicate detection? [Gap, spec FR-002 and FR-003, authoring §From bytes to an executable definition, data model §Domain model and runtime ownership]
- [ ] CHK010 Does the contract distinguish accepted local paths and symlinks from unauthorized resolved targets, and assign user file errors and bundled-schema defects to their respective outcomes? [Coverage, spec FR-003 and QR-004, constitution §IV, authoring §From bytes to an executable definition, CLI §Failure translation]
- [ ] CHK011 Are the proposed YAML byte, code-point, nesting, node and scalar limits identified as agreed thresholds or pending decisions, with counting units and inclusive boundaries clear enough to publish in both guides? [Gap, authoring §From bytes to an executable definition, spec QR-004 and QR-007, verification §Cross-cutting requirement evidence]

## Public diagnostics and sensitive data

- [ ] CHK012 Does D01 limit public metadata to the six suite, scenario and step ID/name fields, assign author responsibility, require terminal escaping and define structural fallback when labels are unavailable? [Consistency, constitution §IV, spec FR-007, plan D01, authoring §Safe authoring diagnostics, CLI §Output protection, quickstart §3]
- [ ] CHK013 Does the output contract define safe filename rendering and verified public URL components precisely enough to determine what may appear in a diagnostic, including when URL projections coincide? [Clarity, spec FR-006 and FR-007, data model §Domain model and runtime ownership, CLI §Output protection]
- [ ] CHK014 Does the documented protection boundary cover both streams and child service output on malformed input, bootstrap, transport and cleanup paths, with explicit exclusions for raw literals, DOM, locators, payloads and exception data? [Coverage, constitution §IV, spec QR-004, CLI §Output protection and §Process boundary, verification §Cross-cutting requirement evidence]

## Native input, timing and browser lifecycle

- [ ] CHK015 Do the authoring, plan and quickstart descriptions of D02 agree on native clear, unchanged parsed text for nonempty input, clear-only empty input and native special-key interpretation? [Consistency, spec FR-005 and QR-005, plan D02 and §Browser lifecycle and interaction, authoring §Authoring contract and validation boundary, quickstart §3]
- [ ] CHK016 Are target multiplicity and target readiness defined separately for both input and click, including hidden duplicate IDs, stale read-only observations, ineligible input fields and the classification of an interrupted replacement after clear? [Coverage, spec FR-005 and FR-006, plan §Browser lifecycle and interaction, CLI §Failure translation]
- [ ] CHK017 Does D03 clearly distinguish confirmed no-effect click refusal within the original deadline from uncertain dispatch, with a no-replay requirement covering both the logical action and the HTTP transport and a measurable criterion for each case? [Coverage, spec QR-005 and SC-004, plan D03, research §Architecture decisions for ADRs, verification cases 3.5 and 3.7]
- [ ] CHK018 Are the 10/5/30-second budgets, 100 ms polling and zero implicit wait assigned to specific operations, with distinct outcomes for missing readiness, page-load timeout, readable URL mismatch and unreadable URL? [Clarity, spec FR-006 and §Authoring and CLI contract for 001, plan §Browser lifecycle and interaction, CLI §Failure translation]
- [ ] CHK019 Do lifecycle requirements identify the owner of the profile, service and session through partial startup, execution and managed interruption, and define observable release and isolation criteria beyond a signed-out rerun? [Completeness, spec FR-004, FR-009 and SC-005, plan §Browser lifecycle and interaction, data model §State and error ownership, verification §Deterministic fixture and fault injection]
- [ ] CHK020 Are the bounds and completion conditions for startup, transport and shutdown settled, including the status of the proposed client timeouts and the boundary for forced process termination? [Gap, spec FR-009 and QR-005, plan §Browser lifecycle and interaction, verification §Deterministic fixture and fault injection]

## CLI outcomes and precedence

- [ ] CHK021 Do the invocation, four outcome labels and exit codes, usage errors and stdout/stderr requirements form one consistent unattended process contract across the specification, CLI contract and quickstart? [Consistency, spec FR-001, FR-007 and FR-008, CLI §Process, outcome and diagnostic contract, quickstart §3]
- [ ] CHK022 Do the plan, CLI contract and acceptance references assign the same normative status and outcome to combined execution and cleanup failures, including exit 3 after a mismatch and retention of safe evidence for the original failure? [Ambiguity, spec FR-008 and FR-009, plan §Risks and review decisions, CLI §Failure translation, verification case 3.6]

## Mandatory gates and increment scope

- [ ] CHK023 Do the verification strategy and quickstart specify the same mandatory completion evidence for test-first work, all applicable test categories, non-vacuous ArchUnit checks, packaged headless acceptance and a clean verify run without skips? [Traceability, constitution §V, spec QR-001–QR-007, verification §Evidence before implementation and §Maven verification lifecycle, quickstart §1]
- [ ] CHK024 Is the coverage gate unambiguous about four independent production-module floors and one aggregate floor at 90% line coverage, including child JVM evidence, empty or missing data and documented exclusions? [Measurability, constitution §V, spec QR-006, plan §Project Structure, verification §Maven verification lifecycle, quickstart §1]
- [ ] CHK025 Does the mandatory vulnerability gate specify an agreed feed freshness threshold, failure conditions and time-limited exception criteria that make acceptance decidable in restricted CI? [Gap, constitution §IV, spec QR-004, verification §Maven verification lifecycle, quickstart §1]
- [ ] CHK026 Do the scope documents distinguish the single-file, single-scenario, headless Chrome 001 contract from later V1 capability slices and post-V1 deferrals, including formal DSL versioning, browser options, waits, secret providers and reporting? [Consistency, constitution §V1 Scope and §Development Workflow, spec §Scope boundaries, plan §Verification, open-source foundation and scope]
- [ ] CHK027 Do the research and quickstart identify the planned deliverables and evidence still needed for readiness, including the executable JAR, deterministic fixture, shared example and schema, bilingual guidance and supported local/CI prerequisites? [Completeness, spec FR-001, QR-007 and SC-006, research §Verification outstanding, plan §Verification, open-source foundation and scope, quickstart §1–3]

## Notes

- Leave items unchecked while review, clarification or correction is pending.
- `$speckit-implement` reads checklist state as a gate and must preserve reviewer markers.
- [The specification quality checklist](requirements.md) follows its own review lifecycle.
