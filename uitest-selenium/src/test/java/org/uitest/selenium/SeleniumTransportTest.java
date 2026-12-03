package org.uitest.selenium;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openqa.selenium.chrome.ChromeOptions;
import org.uitest.core.application.BoundedPolling;
import org.uitest.core.application.BrowserSession;
import org.uitest.core.application.Diagnostic;
import org.uitest.core.domain.DirectLocator;

import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class SeleniumTransportTest {
    @TempDir Path temp;

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void lostClickResponseAfterEffectIsNeverReplayed(boolean retryAllMethods) throws Exception {
        Path java = Path.of(System.getProperty("java.home"), "bin", "java");
        Path output = temp.resolve("transport.log");
        var child =
                new ProcessBuilder(
                                java.toString(),
                                "-Dstdout.encoding=UTF-8",
                                "-Dstderr.encoding=UTF-8",
                                "-Djdk.httpclient.enableAllMethodRetry=" + retryAllMethods,
                                "-Dsun.net.http.retryPost=true",
                                "-cp",
                                System.getProperty("java.class.path"),
                                getClass().getName(),
                                Boolean.toString(retryAllMethods))
                        .redirectErrorStream(true)
                        .redirectOutput(output.toFile())
                        .start();
        try {
            assertTrue(child.waitFor(60, TimeUnit.SECONDS), "WebDriver transport child timed out");
            String evidence = Files.readString(output);
            assertEquals(0, child.exitValue(), evidence);
            assertTrue(
                    evidence.contains("requests=1 effects=1 category=ACTION_OUTCOME_UNCERTAIN"),
                    evidence);
            System.out.print(evidence);
        } finally {
            if (child.isAlive()) child.destroyForcibly();
        }
    }

    public static void main(String[] args) throws Exception {
        assertEquals(args[0], System.getProperty("jdk.httpclient.enableAllMethodRetry"));
        var requests = new AtomicInteger();
        var effects = new AtomicInteger();
        var endpoint = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        endpoint.createContext(
                "/",
                exchange -> {
                    try (exchange) {
                        exchange.getRequestBody().readAllBytes();
                        String path = exchange.getRequestURI().getPath();
                        if (path.endsWith("/click")) {
                            requests.incrementAndGet();
                            effects.incrementAndGet();
                            return;
                        }
                        String value =
                                path.equals("/session")
                                        ? "{\"sessionId\":\"s\",\"capabilities\":{\"browserName\":\"chrome\"}}"
                                        : path.endsWith("/elements")
                                                ? "[{\"element-6066-11e4-a52e-4f735466cecf\":\"e\"}]"
                                                : path.endsWith("/s") ? "null" : "true";
                        byte[] bytes =
                                ("{\"value\":" + value + "}").getBytes(StandardCharsets.UTF_8);
                        exchange.getResponseHeaders().set("Content-Type", "application/json");
                        exchange.sendResponseHeaders(200, bytes.length);
                        exchange.getResponseBody().write(bytes);
                    }
                });
        endpoint.start();
        try {
            var url = URI.create("http://127.0.0.1:" + endpoint.getAddress().getPort()).toURL();
            var driver = SeleniumTransport.connect(url, new ChromeOptions());
            try (var session =
                    new ChromeBrowserSession(driver, new BoundedPolling(), driver::quit)) {
                var failure =
                        assertThrows(
                                BrowserSession.Failure.class,
                                () -> session.click(new DirectLocator("button")));
                var category = failure.result().diagnostics().getFirst().category();
                System.out.printf(
                        "retryAll=%s requests=%d effects=%d category=%s%n",
                        args[0], requests.get(), effects.get(), category);
                assertEquals(1, requests.get());
                assertEquals(1, effects.get());
                assertEquals(Diagnostic.Category.ACTION_OUTCOME_UNCERTAIN, category);
            }
        } finally {
            endpoint.stop(0);
        }
    }
}
