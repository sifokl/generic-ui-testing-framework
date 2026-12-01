# Testing conventions

## Test behavior first

1. Start from the approved task and acceptance behavior. Write a JUnit 5 test using Arrange–Act–Assert and a name that describes the behavior or its condition and outcome.
2. Add the minimum signatures and prerequisites needed to execute it. Record the test and its failing assertion against the missing behavior. Compilation errors, missing artifacts and tests that never ran are setup failures.
3. Implement the behavior, rerun the same case for green, then rerun the affected cohort after any refactoring. Check actual test counts and failures, errors and skips in the reports before marking work complete.

Cover relevant success, rejection and boundary cases. Assert observable outcomes and effects, including prohibited side effects when the contract requires their absence. Use parameterized tests for inputs that share a rule. Prefer plain fixtures, scripted ports and injected time. Use AssertJ and Mockito where appropriate and available within approved dependencies. Mock collaborators when interaction or otherwise hard-to-create faults matter.

Isolate mutable state, temporary paths, ports and browser sessions. Release resources even when assertions fail. Use deterministic local fixtures for browser tests, controlled time for deadline tests and synchronization on observable events. Avoid sleeps as synchronization and dependencies on unstable public websites.

## Maven responsibilities and mandatory evidence

- Surefire runs `*Test` cohorts for fast feedback, including unit tests and reactor architecture rules. Failsafe runs `*IT` cohorts through `integration-test` and checks their results at `verify`. Follow the approved staged plan for when real packaged artifacts and gate bindings are required.
- ArchUnit checks the approved module and package boundaries, cycles and static browser state. Import compiled main classes and confirm required packages are present at the relevant checkpoint. Controlled violations prove that rules reject invalid examples. Packaged distribution checks inspect actual artifacts when required.
- JaCoCo must enforce at least 90% line coverage independently for each production module and for the line-weighted aggregate. Document and justify every exclusion. Use the approved evidence inventory, including packaged child JVM data where required.
- The vulnerability gate follows the approved scanner policy, including test dependencies, trusted fresh feeds, scan and report integrity, known exploitation at any score, unsuppressed CVSS of 7.0 or above, disposition of lower or unscored findings, and scoped approved exceptions.
- Run the applicable unit, integration, contract, schema, security and end-to-end cohorts required by the task. Feature acceptance requires all mandatory gates and the approved clean verification run. A targeted or controlled cohort covers only the behavior it exercised.

Use the [constitution](../../.specify/memory/constitution.md) and the active feature's verification plan for requirements. For feature 001, see the [verification lifecycle](../../specs/001-walking-skeleton/verification.md#maven-verification-lifecycle) and [browser provisioning](../architecture/browser-image.md).
