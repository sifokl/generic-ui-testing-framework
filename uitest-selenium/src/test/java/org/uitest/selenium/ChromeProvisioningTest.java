package org.uitest.selenium;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeDriverService;
import org.openqa.selenium.chrome.ChromeOptions;

import static org.junit.jupiter.api.Assertions.*;

class ChromeProvisioningTest {
    private static Path executable(String variable) {
        String value = System.getenv(variable);
        assertTrue(value != null && !value.isBlank(), "Set " + variable + " per docs/architecture/browser-image.md");
        Path path = Path.of(value);
        assertTrue(Files.isRegularFile(path) && Files.isExecutable(path), "Install the pinned executable for " + variable);
        return path;
    }

    @Test
    void matchedHeadlessChromeStartsAndReleasesItsSession() throws Exception {
        Path browser = executable("UITEST_CHROME_BINARY");
        Path driver = executable("UITEST_CHROMEDRIVER");
        var service = new ChromeDriverService.Builder().usingDriverExecutable(driver.toFile())
                .usingAnyFreePort().withTimeout(Duration.ofSeconds(60)).build();
        var options = new ChromeOptions().setBinary(browser.toFile()).addArguments("--headless");
        ProcessHandle browserProcess;
        try {
            var session = new ChromeDriver(service, options);
            try {
                assertNotNull(session.getSessionId());
                assertEquals("158.0.8127.88", session.getCapabilities().getBrowserVersion());
                browserProcess = ProcessHandle.of(((Number) session.getCapabilities()
                        .getCapability("goog:processID")).longValue()).orElseThrow();
                session.get("chrome://version/");
                String command = session.findElement(By.id("command_line")).getText();
                assertTrue(command.contains("--headless"));
                assertFalse(command.contains("--no-sandbox"));
                assertTrue(session.findElement(By.id("version")).getText().contains("158.0.8127.88"));
                var chrome = (java.util.Map<?, ?>) session.getCapabilities().getCapability("chrome");
                assertTrue(chrome.get("chromedriverVersion").toString().startsWith("158.0.8127.88 "));
            } finally {
                session.quit();
            }
        } finally {
            service.stop();
        }
        browserProcess.onExit().get(15, TimeUnit.SECONDS);
        assertFalse(service.isRunning());
    }
}
