# Process, outcome and diagnostic contract

`java -jar <runner.jar> run <file.yaml>` runs exactly one selected file without a prompt or desktop. The file is the sole positional argument to `run`. Missing/extra arguments, an unknown command or an invalid path yield exit 2 and a short safe usage hint. Disable Picocli argument-file expansion, option/subcommand abbreviation and unmatched-argument passthrough. Do not echo argv on usage errors. [Picocli manual](https://picocli.info/)

| Outcome | Code | Owner and example |
| --- | ---: | --- |
| PASSED | 0 | Use case completed the scenario and released resources. |
| ASSERTION_FAILED | 1 | Assert handler could read the current URL, but exact equality never held within the 5-second observation window. Include both safe URL displays. |
| INVALID_INPUT | 2 | CLI owns usage errors. Loader owns file selection/open/read, YAML syntax/limits/duplicates, schema shape and semantic validation. Registry assembly and bundled schema defects belong to the runner. |
| TECHNICAL_ERROR | 3 | Adapter identifies failed browser work, engine adds execution location, CLI handles bootstrap/context failures and unexpected faults. Stop executing instructions. |

One compact terminal outcome line on stdout per invocation. On unsuccessful runs write the safe diagnostic or diagnostics to stderr, each with named fields for category, source, location, available suite/scenario/step IDs **and names**, operation/1-based instruction and reason. Stable exit status is the CI interface. No banner, progress ticker, colored escape sequences or interactive prompts. Ordinary success leaves stderr empty. Example output for a public fixture identity:

```text
ASSERTION_FAILED
```

```text
category=URL_MISMATCH file=login.yaml suite="authentication / Authentication tests" scenario="login-success / Successful login" step="verify-login / Verify successful authentication" instruction=1 operation=assert reason="URL differed at deadline" expected="http://localhost:8080/<path-1>" observed="http://localhost:8080/<path-2>"
```

## Failure translation

| Condition | Classified at | Safe category / handling |
| --- | --- | --- |
| Invalid argument or file | CLI or file loader | USAGE or FILE_INPUT, identify the missing positional argument or safe file and remedy. |
| Invalid YAML / structure / meaning | YAML adapter | YAML_SYNTAX, DUPLICATE_KEY, RESOURCE_LIMIT, SCHEMA or SEMANTIC with safe field and mark. An explicit tag is YAML_SYNTAX with the reason that explicit YAML tags are unsupported. |
| Readable unequal URL until deadline | Assertion handler | URL_MISMATCH, retain last eligible observed value for safe display. |
| More than one live match | Selenium readiness probe | AMBIGUOUS_TARGET on first observation of multiplicity, before any interaction. |
| No ready match before deadline | Selenium readiness probe | TARGET_MISSING for absent matches, TARGET_NOT_READY for a single hidden, disabled, read-only, covered or otherwise unsuitable target. Include last safe condition. |
| Explicit refusal before a click occurs | Selenium adapter | A native response that confirms no click occurred can return to readiness polling within the original action deadline. If the deadline expires without a ready target, use the readiness error above. |
| Page load exceeds 30 s | Selenium navigation / command that triggered a load | NAVIGATION_TIMEOUT. For a click-triggered navigation, record that dispatch happened and prohibit replay. |
| No usable session at startup | Selenium factory | BROWSER_STARTUP. Roll back service, partial browser and temporary profile. |
| Session disappears | Selenium adapter | SESSION_LOST. Loss after dispatch also marks the effect uncertain. Never treat observation loss as URL mismatch. |
| Unknown result after a dispatched action | Selenium adapter | ACTION_OUTCOME_UNCERTAIN, include the phase (clear, type or click) and any known session/transport reason. No retry of either the command or the logical action. |
| Failed release or interrupted wait | Resource owner | CLEANUP_FAILED or INTERRUPTED. Restore the thread interrupt flag after protected release and return technical status. |
| Internal defect or bootstrap/transport failure | Nearest owning layer, with CLI last resort | INTERNAL_ERROR or DRIVER_COMMAND_FAILED. Use a short static explanation. Keep the internal cause available for controlled in-process inspection. |

**Precedence for review.** A cleanup failure after a pass changes the outcome to technical. After an assertion failure it also produces exit 3, with the cleanup error primary and the original assertion, location and safe URL evidence retained. After an earlier technical failure keep that first technical failure primary and append the cleanup diagnostic. Apply the same rule during partial-startup rollback and application-context shutdown. This makes fatal resource errors visible to CI. The approved specification gives both single-failure codes and leaves this combined case open.

## Output protection

- Build terminal messages from controlled templates and explicit permitted fields. Display reliably available suite, scenario and step IDs and names as public author-supplied labels. Escape quotes, backslashes, controls, line breaks and ANSI sequence introducers for safe formatting. Authors are responsible for keeping secrets and sensitive information out of these labels. Display a bounded file name without absolute parent directories. When malformed input prevents reliable extraction, use known grammar paths, numeric positions and source marks where available. Withhold untrusted arbitrary property names.
- Never emit an input value, DOM contents, field value, server error body or raw locator. For URLs compare the complete strings internally. Render only verified public components, e.g. scheme and literal loopback authority/port. For other hosts and arbitrary paths use invocation-local opaque component labels. Drop userinfo, query and fragment values, and flag which component differed if redaction makes both displays identical. An unreadable or unparseable observed URL gets an opaque display. Even a short alphanumeric path or hostname can contain a secret. No reusable unsalted secret hashes.
- Retain causes only internally. Never print exception messages, stack traces, object dumps, parser snippets, validator messages, Selenium command payloads, driver service output, resolved absolute paths, environment variables or port objects. Do not attach a raw throwable to a log event. SLF4J and Logback handle controlled infrastructure events on stderr. Use packaged logging settings, suppress framework startup/failure logging, Selenium JUL/wire/Manager output and child service streams before they can reach either terminal stream. Normal user output goes through a single renderer. No screenshots, persisted results or diagnostic mode.
- Exercise malformed input, unexpected arguments, Spring startup, transport, cleanup and URL mismatch paths with sensitive sentinels in URL authority/path/query/fragment, input values, raw DOM data, raw exceptions and nested causes. Capture both streams and subprocess output at the public boundary. Verify public IDs and names remain recognizable with controls escaped, and malformed input yields safe structural locations when labels are unavailable.

## Process boundary

Start `SpringApplication` with `WebApplicationType.NONE`, explicit configuration/bean methods, banner and startup info off, and no component scan or broad auto-configuration. Use explicit bootstrap sources and an isolated Spring environment. Disable default ConfigData discovery and external logging configuration before bootstrap consumes either. Keep the selected DSL file outside Spring configuration and pass no user argv to Spring. Test with an incidental application file in the working directory and hostile Boot/logging settings to verify that neither changes the runner or appears in diagnostics. Provide no external DSL configuration surface. Inject RunTestFile into RunCommand by constructor. Build the root Picocli command with that instance and custom parameter/execution handlers. Parse/dispatched results return to the launcher without printing library defaults or terminating early. Hold the result until the scenario and application context have both closed, render once, flush, then call System.exit once in main. Test the launcher without process termination and test real exit status from the executable artifact. Context construction creates factories and validates registries, never starts Chrome.
