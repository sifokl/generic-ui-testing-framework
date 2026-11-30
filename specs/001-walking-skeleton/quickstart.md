# Quickstart — Validate the Walking Skeleton

Use this guide from the repository root once feature 001 is implemented. The Maven wrapper, runner JAR, fixture entry point, example, bundled schema and English/French tester guides below are planned implementation outputs. The [authoring contract](contracts/authoring.md) and [CLI contract](contracts/cli.md) define the behavior these commands exercise.

## 1. Prepare and verify the build

Install a patched JDK 21, a supported Chrome binary and its matching ChromeDriver. Make the pair available as described in the [browser provisioning plan](plan.md#browser-lifecycle-and-interaction). CI uses a pinned pair, the required OS libraries and an intact browser sandbox. On restricted networks, provision the pair before running Maven and use the approved dependency mirror and vulnerability data successfully refreshed within the previous 24 hours. A Windows or Linux terminal is sufficient. The browser does not need a graphical desktop.

Run the Maven wrapper for your platform.

```sh
java -version
./mvnw --version
./mvnw --batch-mode clean verify
```

```powershell
java -version
.\mvnw.cmd --version
.\mvnw.cmd --batch-mode clean verify
```

Expect a successful build, a runner at `uitest-cli/target/uitest-runner-exec.jar`, and Surefire, Failsafe, JaCoCo and dependency scan evidence. The verification command runs the automated fixture on a dynamically assigned port. It needs no separate demo process. Check all four production-module line thresholds and the aggregate threshold in the coverage evidence. Each must reach 90%. Acceptance uses the full clean verify run without skips. The [verification plan](verification.md) defines the required test-first evidence, applicable test categories, ArchUnit imports and packaged headless acceptance.

## 2. Start the demo fixture

In a second terminal at the repository root, start the test fixture on port 8080. It serves the example locally and prints its URL when ready. If port 8080 is occupied, use a free port and change both literal URL origins in a working copy of the YAML. Stop the fixture with Ctrl+C after the walkthrough.

```text
java --add-modules jdk.httpserver -cp uitest-integration-tests/target/test-classes org.uitest.fixture.LoginFixtureMain 8080
```

## 3. Run the example and check the outcomes

Run the supplied example first.

```text
java -jar uitest-cli/target/uitest-runner-exec.jar run examples/login.yaml
```

Expect `PASSED` and exit 0. The fixture accepts one submission and the runner reaches `/me`. The scenario opens the login page, fills the identity and password fields, submits, and observes the URL. It uses synthetic fixture inputs.

Keep suite, scenario and step IDs and names free of secrets and sensitive information. The CLI displays these public labels in applicable diagnostics with terminal controls escaped. Use ordinary YAML quoting and escaping for input strings. The runner clears the field first. Empty input stops at clear. For nonempty input Selenium receives the parsed string unchanged and may interpret certain characters as keyboard commands. Feature 001 rejects explicit YAML tags, including standard tags such as `!!str`. See the [authoring contract](contracts/authoring.md).

For each remaining case, make a fresh copy of the example, edit only the indicated field and pass that copy as the sole argument to `run`. Check the status immediately after each run with `echo $?` in a POSIX shell or `$LASTEXITCODE` in PowerShell. Each invocation writes one outcome label to stdout. Failures add safe diagnostics to stderr. See the [CLI contract](contracts/cli.md) for all four labels and codes, usage errors and cleanup precedence.

| Edit to the copy | Expected evidence |
| --- | --- |
| Set the final assertion's `expected` to `"http://localhost:8080/wrong"` (use the actual demo port). | Exit 1 after the assertion window. The diagnostic shows the suite, scenario and step IDs and names, the instruction position and safe expected and observed URL displays. |
| Change the final assertion operator from `EQ` to `NE`. | Exit 2 with the selected-file label and affected field. The automated test verifies zero factory calls. The demo fixture should see no new submission. |
| Add `!!str` before the quoted value of the first `input` instruction. | Exit 2 with the reason that explicit YAML tags are unsupported and the source position. The automated test verifies zero factory calls. |
| Change the first input locator ID from `email` to `missing-email`. | Exit 3 with a missing-target diagnostic at the first input after the readiness window. The fixture sees no submission. |

Run the passing example again without restarting the fixture. The new browser should start signed out and submit once. The automated run also verifies that the preceding runs left no owned browser resources. The [acceptance matrix](verification.md#acceptance-matrix) covers delayed destination/readiness, duplicate IDs, navigation timeout, partial startup, uncertain click outcomes and confirmed pre-click refusals.

If the fixture does not start, check the selected port and JDK. If the runner reports browser startup failure, verify that Chrome and ChromeDriver are installed, compatible and executable by the current account. A Chrome download or fixture on a public site is unnecessary. Consult the [exit-code contract](contracts/cli.md) for diagnostic categories.
