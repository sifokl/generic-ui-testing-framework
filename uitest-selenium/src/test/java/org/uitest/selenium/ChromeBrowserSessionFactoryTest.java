package org.uitest.selenium;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.uitest.core.application.BrowserSession;
import org.uitest.core.application.Diagnostic;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

class ChromeBrowserSessionFactoryTest {
    @TempDir Path temp;

    @Test
    void missingBinariesFailLazilyWithoutLeakingProfile() throws Exception {
        var factory =
                new ChromeBrowserSessionFactory(
                        temp.resolve("missing"), temp.resolve("driver"), temp);
        var failure = assertThrows(BrowserSession.Failure.class, factory::open);
        assertEquals(
                Diagnostic.Category.BROWSER_STARTUP,
                failure.result().diagnostics().getFirst().category());
        try (var entries = Files.list(temp)) {
            assertEquals(0, entries.count());
        }
    }

    @Test
    void transportHasFiniteConnectAndResponseTimeouts() {
        assertEquals(Duration.ofSeconds(5), SeleniumTransport.config().connectionTimeout());
        assertEquals(Duration.ofSeconds(45), SeleniumTransport.config().readTimeout());
    }

    @Test
    void initializesIsolatedSessionsAndRemovesOwnedProfiles() throws Exception {
        var profiles = new java.util.HashSet<Path>();
        var factory =
                new ChromeBrowserSessionFactory(
                        Path.of(System.getenv("UITEST_CHROME_BINARY")),
                        Path.of(System.getenv("UITEST_CHROMEDRIVER")),
                        temp,
                        driver -> {
                            ChromeBrowserSessionFactory.configure(driver);
                            assertEquals(
                                    Duration.ZERO,
                                    driver.manage().timeouts().getImplicitWaitTimeout());
                            assertEquals(
                                    Duration.ofSeconds(30),
                                    driver.manage().timeouts().getPageLoadTimeout());
                        });
        for (int i = 0; i < 2; i++) {
            var session = factory.open();
            try (session;
                    var entries = Files.list(temp)) {
                var profile = entries.toList().getFirst();
                assertTrue(profiles.add(profile));
                assertFalse(session.currentUrl().isBlank());
            }
            session.close();
            try (var entries = Files.list(temp)) {
                assertEquals(0, entries.count());
            }
        }
    }

    @Test
    void failedInitializationReleasesAlreadyAcquiredBrowserAndProfile() throws Exception {
        var browser = new java.util.concurrent.atomic.AtomicReference<ProcessHandle>();
        var factory =
                new ChromeBrowserSessionFactory(
                        Path.of(System.getenv("UITEST_CHROME_BINARY")),
                        Path.of(System.getenv("UITEST_CHROMEDRIVER")),
                        temp,
                        driver -> {
                            long pid =
                                    ((Number)
                                                    driver.getCapabilities()
                                                            .getCapability("goog:processID"))
                                            .longValue();
                            browser.set(ProcessHandle.of(pid).orElseThrow());
                            throw new IllegalStateException("simulated initialization failure");
                        });
        assertThrows(
                BrowserSession.Failure.class,
                () -> {
                    try (var session = factory.open()) {}
                });
        assertFalse(browser.get().isAlive());
        try (var entries = Files.list(temp)) {
            assertEquals(0, entries.count());
        }
    }

    @Test
    void hiddenDuplicateCountsBeforeEitherElementCanBeClicked() throws Exception {
        var factory =
                new ChromeBrowserSessionFactory(
                        Path.of(System.getenv("UITEST_CHROME_BINARY")),
                        Path.of(System.getenv("UITEST_CHROMEDRIVER")),
                        temp,
                        driver -> {
                            ChromeBrowserSessionFactory.configure(driver);
                            driver.get(
                                    "data:text/html,<button id='same'>visible</button><button"
                                        + " id='same' hidden>hidden</button>");
                        });
        try (var session = factory.open()) {
            var failure =
                    assertThrows(
                            BrowserSession.Failure.class,
                            () -> session.click(new org.uitest.core.domain.DirectLocator("same")));
            assertEquals(
                    Diagnostic.Category.AMBIGUOUS_TARGET,
                    failure.result().diagnostics().getFirst().category());
        }
    }
}
