# Product vision

## Mission and vision

Give functional testers and QA engineers who know an application's behavior the means to
automate its browser tests themselves. A tester should be able to read a scenario, change
an expectation, and run it using YAML and a command line, without learning Java or Selenium.

The vision is a generic, open-source framework in which a team's account of expected behavior
also serves as an executable test. The same definition can travel from a tester's machine to
an enterprise CI/CD pipeline. The ratified [project constitution](.specify/memory/constitution.md)
governs the V1 commitments below.

## Users, problems and value

| User | Problem to solve | Value to the user |
| --- | --- | --- |
| Functional tester | A small change to a form or expected result can require a developer to edit browser automation code. | Write ordered interactions and assertions in YAML, run them locally, and locate an invalid instruction before a browser opens. |
| QA engineer maintaining a suite | Duplicated login steps, selectors and environment values make one application change ripple across many scenarios. | Start with direct locators, then share steps and locator references where repetition warrants it. Select the environment at run time. |
| Engineer integrating tests into CI/CD | A failing process alone cannot explain whether the application violated an expectation or the browser session broke. | Run an executable JAR unattended, select relevant scenarios, and consume stable exit codes and reports that distinguish these outcomes. |

The framework is application-agnostic and configuration-driven. Teams supply their own
workflows, locators and expectations. Contributors can extend the internal action and
assertion libraries without changing the execution algorithm. This keeps technical
complexity behind the DSL as the interaction library grows.

## The tester's experience

A tester describes the path a person would take and the observations that count as success.
They can validate the selected files, run a single tagged scenario while diagnosing a
failure, then run the same definition in a wider suite. Diagnostics identify the affected
input when known. On failure, a tester can inspect the reported expectation or technical
error and, when safe to capture, a screenshot.

### An illustrative login and reports journey

This non-normative sketch illustrates the intended reading experience. The keys, operators,
references and timing notation are illustrative. Feature specifications will define the
approved grammar and instruction contracts. The email comes from ordinary configuration.
The password reference names an environment variable and contains no credential.

```yaml
suites:
  - id: account
    scenarios:
      - id: login-and-read-reports
        steps:
          - name: Sign in
            instructions:
              - navigate: { url: "/login" }
              - input: { locator: { css: "#email" }, value: { config: tester.email } }
              - input: { locator: { css: "#password" }, value: { secretEnv: TEST_PASSWORD } }
              - click: { id: submit, locator: { css: "#login" } }
              - waitFor: { id: arrived, url: { config: urls.dashboard } }
              - assert: { actual: { text: { css: "#account-status" } }, stringEquals: "Signed in" }
              - assert:
                  actual: { elapsedMs: { fromStartOf: submit, toEndOf: arrived } }
                  numberLessThanOrEqual: 1000
          - name: Read reports
            instructions:
              - assert: { actual: { count: { css: "#reports" } }, integerEquals: 0 }
              - click: { locator: { css: "#load-reports" } }
              - waitFor: { visible: { css: "#reports" } }
              - assert: { actual: { count: { css: "#reports tbody tr" } }, integerEquals: 5 }
              - assert:
                  actual: { text: { css: "#reports tbody tr:first-child a" } }
                  stringEquals: "Monthly summary"
```

Here the selected environment supplies the base URL for the login path and the expected
dashboard URL. The 1000 ms bound measures elapsed time from starting the submit click to
observing that URL. The separate signed-in assertion checks what the tester sees after
arrival. Both the duration and the expected link text belong to this example.

## Approved V1 scope

| Capability | V1 commitment |
| --- | --- |
| Authoring and validation | Parse YAML suites, scenarios, steps and ordered instructions. Balance conciseness with explicitness. Apply JSON Schema and semantic validation to selected definitions before browser startup. Reject unknown instructions, invalid parameters and ambiguous definitions. Version the DSL independently. |
| Browser automation | Use Selenium WebDriver for Chrome, Firefox and Edge, including headless runs. Support navigation, element, form, keyboard and mouse interactions, windows, frames and alerts. |
| Observation and timing | Provide generic assertions with typed comparison operators, smart and explicit waits, configurable timeouts and polling, and IMMEDIATE, EVENTUALLY and CONSISTENTLY assertion modes. Measure functional durations with monotonic time. |
| Configuration and reuse | Support multiple environments, external variables, scenario-scoped runtime variables and environment-backed secrets. Support direct locators, an optional Object Repository, parameterized reusable steps and lifecycle hooks. Reject ambiguous matches for single-element instructions. |
| Execution | Run sequentially and deterministically with isolated browser sessions by default and cleanup on all exit paths. Execute multiple files and select scenarios by tags or identifiers. Support ABORT_RUN, ABORT_SUITE, ABORT_SCENARIO (default) and CONTINUE. Soft assertions retain failures in the outcome. |
| CLI and evidence | Distribute an executable JAR with a Picocli CLI and stable, documented CI/CD exit codes. Generate HTML, JSON and JUnit XML reports, distinguish assertion failures from technical errors, and capture failure screenshots only when sensitive data can be protected. |

## Success criteria

- A functional tester can author, validate, run and revise a YAML scenario against the local
  fixture using the documented CLI, without changing Java code.
- A QA engineer can run the same scenario against two configured environments and maintain
  a shared step or locator in one place. Neither run exposes the secret value in its output.
- A team can reproduce a passing case, an assertion failure and a technical error against
  the deterministic local fixture. The reports distinguish the outcomes, and the runner
  releases browser resources in each case.
- A CI job can select scenarios, execute the JAR unattended and use documented exit codes
  and machine-readable reports. A new tester can follow the user guide in English or French.

## Scope boundary and longer-term evolution

Parallel execution, Selenium Grid, HashiCorp Vault, data-driven testing, conditions and
loops, external plugin loading, visual regression testing, graphical user interfaces and
AI-generated test scenarios are explicitly outside V1.

Beyond V1, user experience maintaining real suites should guide which limitations merit
further investment. The deferred capabilities are candidates for future discussion, with
no delivery commitment or priority implied. Evolution must preserve documented compatibility
rules, independent DSL versioning and Semantic Versioning for framework releases. Changes
to constitutional scope require explicit maintainer approval. The [V1 roadmap](ROADMAP.md)
describes how the approved capabilities build on the first executable scenario.
