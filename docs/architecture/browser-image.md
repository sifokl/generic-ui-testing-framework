# Phase 1 browser provisioning

Use Chrome for Testing **158.0.8127.88** and ChromeDriver **158.0.8127.88** for the Phase 1 probe. The Linux image runs as `ubuntu`, with default container security settings, 1 GiB of shared memory and no display. The [Dockerfile](Dockerfile.phase1) installs the required Ubuntu libraries and fonts and verifies both browser archives before installation.

| Archive | SHA-256 |
| --- | --- |
| chrome-linux64.zip | 59e3b43f8b3aaa292238fbdcfb36a93127debd53e212510dcdc2cc8812b4b57e |
| chromedriver-linux64.zip | afabc2d0f866af4d9e209389f930ce34b5f2d365fb1b6c83874845cc123b0e2e |
| chrome-win64.zip | fda73ca9ffc7f02c5c85165cb472152540a76a7cecd8ec11314ea781e4454109 |
| chromedriver-win64.zip | a30e558b518cb1cfb5983edf14de0b6ab613f26f2a2fe1bdf3f6dee123e1b0e4 |

Get the archives from the [official Chrome for Testing index](https://googlechromelabs.github.io/chrome-for-testing/) or a trusted mirror and compare the archive digests above. On Windows, set `UITEST_CHROME_BINARY` and `UITEST_CHROMEDRIVER` to the absolute paths of the extracted executables. Run `.\mvnw.cmd -pl uitest-selenium -am test`. The image sets the equivalent Linux paths. In a writable checkout inside that image run `sh mvnw -pl uitest-selenium -am test`. In restricted CI, preload the verified image, wrapper distribution and Maven dependencies. The probe uses both explicit executable paths.

## Verified environment

| Platform | JDK | Browser evidence |
| --- | --- | --- |
| Windows 11 amd64 | Oracle 21.0.11+9 | Surefire ran one browser test with the pinned win64 pair. |
| Linux amd64 | Temurin 21.0.13.1+2 | Surefire ran the same test using the pinned linux64 pair in image `sha256:ff097f417ca44fe994a8e49060b1c16fdcec6f4cea2a66f76b74fb8c14655e13`. |

The Linux image used `eclipse-temurin:21-jdk-noble@sha256:39ca48f8429d4af13940f276dfd354a9e9a47e967d31b144b53aca37a3c12db5`. For restricted use, retain the tested image by its content ID or publish and pin its registry digest. A fresh build resolves Ubuntu packages from the configured repositories.

Both browser runs established a session, read the browser and driver versions, inspected the actual headless command line for the absence of `--no-sandbox`, quit, waited for the browser PID to exit and checked that the driver service stopped. If either executable is missing, provision the archived pair and check both environment variables.

## Phase 1 reactor evidence

The checksum-pinned Maven 3.10.2 wrapper compiled the five modules with release 21. The effective POMs and dependency trees show Spring Boot 4.2.0, Spring Framework 7.1.0, Jupiter 5.14.5 and Platform 1.14.5. The adapters resolve SnakeYAML Engine 3.0.1, Jackson 3.1.8, networknt 3.0.9, Selenium 4.51.0 and Picocli 4.7.7. The CLI resolves SLF4J 2.0.20 and Logback 1.6.6. Core has only test-scoped external dependencies.

Executed plugins were Compiler 3.14.1, Resources 3.3.1, JAR 3.4.2, Surefire and Failsafe 3.5.6, Dependency 3.11.0 and Help 3.6.0. The Windows reactor recorded four Surefire tests and one Failsafe test with zero failures, errors or skips. The current two-test YAML suite also passed an offline rerun after its external file reference case changed. The Linux browser cohort added one passing execution of the Windows browser test.

Local evidence is in `target/effective-pom.xml`, `target/phase1/{model,verify,image-build,linux-probe,yaml-verified}.log` and the module Surefire/Failsafe XML reports. The initial Dependency-Check scan was deferred because the workspace and available Maven caches supplied no trusted feed inventory with a successful refresh within 24 hours.
