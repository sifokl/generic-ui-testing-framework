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
category=URL_MISMATCH file=selected-file suite="authentication / Authentication tests" scenario="login-success / Successful login" step="verify-login / Verify successful authentication" instruction=1 operation=assert reason="URL differed at deadline" expected="http://localhost:8080/<path-1>" observed="http://localhost:8080/<path-2>"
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
| Session disappears | Selenium adapter | SESSION_LOST. Loss after dispatch also marks the effect uncertain. Treat absence of any usable URL observation as technical. Use DRIVER_COMMAND_FAILED if there is no more specific cause. |
| Unknown result after a dispatched action or incomplete replacement after clear | Selenium adapter | ACTION_OUTCOME_UNCERTAIN, include the phase (clear, type or click) and any known session/transport reason. If clear succeeded and typing cannot complete, report the incomplete replacement as a technical error even when the typing command was refused. No retry of either the command or the logical action. |
| Failed release or interrupted wait | Resource owner | CLEANUP_FAILED or INTERRUPTED. Restore the thread interrupt flag after protected release and return technical status. |
| Internal defect or bootstrap/transport failure | Nearest owning layer, with CLI last resort | INTERNAL_ERROR or DRIVER_COMMAND_FAILED. Use a short static explanation. Keep the internal cause available for controlled in-process inspection. |

**Cleanup precedence.** A browser release, partial-startup rollback or application-context shutdown failure yields exit 3. After a pass or assertion failure, the cleanup error is primary and the original outcome and any safe diagnostics are retained. Apply the same rule if context shutdown fails after invalid input. After an earlier technical failure keep that failure primary and append the cleanup diagnostic. For an overridden outcome include its original label in a safe stderr field, even when it has no failure diagnostic.

## Output protection

- Build terminal messages from controlled templates and explicit permitted fields. Display reliably available suite, scenario and step IDs and names as public author-supplied labels. Escape quotes, backslashes, controls, line breaks and ANSI sequence introducers for safe formatting. Authors are responsible for keeping secrets and sensitive information out of these labels. Use the fixed source label `file=selected-file` for the sole selected input. Omit the file field when no file was selected. Do not print the filename or any path segment. Pair the source label with an available grammar path or line and column. When malformed input prevents reliable extraction, use known grammar paths, numeric positions and source marks where available. Withhold untrusted arbitrary property names.
- Never emit an input value, DOM contents, field value, server error body or raw locator. Compare complete URL strings internally. For a parseable HTTP(S) URL, render the fixed scheme and use literal authority only for the exact hosts `localhost`, `127.0.0.1` and `[::1]`, optionally followed by a decimal port in 1–65535. Never render userinfo. Render other authorities and nonempty paths as opaque component labels such as `<authority-1>` and `/<path-1>`. Assign labels per component in expected-then-observed order and reuse a label for equal raw components. Omit query and fragment values. If the two safe displays coincide, name the differing URI components without their values, or report a difference in literal spelling if no component accounts for it. For a readable URL with a non-HTTP(S) scheme, such as `about:blank`, render only `<non-http-url>`. Compare the full observed string internally as usual. If it stays unequal through the assertion deadline, classify it as `URL_MISMATCH`. If an observed string is unparseable, use `<unparseable-url>`.
- Retain causes only internally. Never print exception messages, stack traces, object dumps, parser snippets, validator messages, Selenium command payloads, driver service output, resolved absolute paths, environment variables or port objects. Do not attach a raw throwable to a log event. SLF4J and Logback handle controlled infrastructure events on stderr. Use packaged logging settings, suppress framework startup/failure logging, Selenium JUL/wire/Manager output and child service streams before they can reach either terminal stream. Normal user output goes through a single renderer. No screenshots, persisted results or diagnostic mode.
- Exercise malformed input, unexpected arguments, Spring startup, transport, cleanup and URL mismatch paths with sensitive sentinels in filenames, path segments, URL authority/path/query/fragment, input values, raw DOM data, raw exceptions and nested causes. Capture both streams and subprocess output at the public boundary. Verify public IDs and names remain recognizable with controls escaped, and malformed input yields safe structural locations when labels are unavailable.

## Process boundary

Start `SpringApplication` with `WebApplicationType.NONE`, explicit configuration/bean methods, banner and startup info off, and no component scan or broad auto-configuration. Use explicit bootstrap sources and an isolated Spring environment. Disable default ConfigData discovery and external logging configuration before bootstrap consumes either. Keep the selected DSL file outside Spring configuration and pass no user argv to Spring. Test with an incidental application file in the working directory and hostile Boot/logging settings to verify that neither changes the runner or appears in diagnostics. Provide no external DSL configuration surface. Inject RunTestFile into RunCommand by constructor. Build the root Picocli command with that instance and custom parameter/execution handlers. Parse/dispatched results return to the launcher without printing library defaults or terminating early. Hold the result until the scenario and application context have both closed, render once, flush, then call System.exit once in main. Test the launcher without process termination and test real exit status from the executable artifact. Context construction creates factories and validates registries, never starts Chrome.
