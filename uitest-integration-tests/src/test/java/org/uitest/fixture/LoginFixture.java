package org.uitest.fixture;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

public final class LoginFixture implements AutoCloseable {
    private final HttpServer server;
    private final ExecutorService workers = Executors.newCachedThreadPool();
    private final AtomicInteger submissions = new AtomicInteger();
    private final AtomicBoolean destination = new AtomicBoolean();
    private final AtomicInteger forbidden = new AtomicInteger();

    public LoginFixture(int port) throws IOException {
        this(port, null);
    }

    public LoginFixture(int port, BooleanSupplier redirectReady) throws IOException {
        server =
                HttpServer.create(
                        new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 0);
        server.setExecutor(workers);
        server.createContext(
                "/forbidden",
                ex -> {
                    forbidden.incrementAndGet();
                    html(ex, 200, "Unexpected");
                });
        server.createContext(
                "/login",
                ex ->
                        html(
                                ex,
                                200,
                                """
                                <form method="post" action="/submit">
                                <input id="email" name="email"><input type="password" id="password" name="password">
                                <button id="btn_signin">Submit</button></form>
                                """));
        server.createContext(
                "/submit",
                ex -> {
                    submissions.incrementAndGet();
                    String body =
                            new String(
                                    ex.getRequestBody().readNBytes(1024), StandardCharsets.UTF_8);
                    if (!ex.getRequestMethod().equals("POST")
                            || !body.equals(
                                    "email=tester%40example.com&password=fixture-password")) {
                        html(ex, 403, "Invalid");
                        return;
                    }
                    ex.getResponseHeaders().add("Set-Cookie", "login=fixture; Path=/; HttpOnly");
                    if (redirectReady != null)
                        html(
                                ex,
                                200,
                                """
                                <script>
                                async function redirectWhenReady() {
                                  const response = await fetch('/redirect-ready', {cache: 'no-store'});
                                  if (response.status === 200) location.replace('/me');
                                  else setTimeout(redirectWhenReady, 25);
                                }
                                window.addEventListener('load', redirectWhenReady);
                                </script>
                                """);
                    else
                        try (ex) {
                            ex.getResponseHeaders().add("Location", "/me");
                            ex.sendResponseHeaders(303, -1);
                        }
                });
        server.createContext(
                "/redirect-ready",
                ex -> {
                    try (ex) {
                        ex.sendResponseHeaders(
                                redirectReady != null && redirectReady.getAsBoolean() ? 200 : 204,
                                -1);
                    }
                });
        server.createContext(
                "/me",
                ex -> {
                    boolean authorized =
                            ex.getRequestHeaders()
                                    .getOrDefault("Cookie", List.of())
                                    .contains("login=fixture");
                    if (authorized) destination.set(true);
                    html(ex, authorized ? 200 : 403, authorized ? "Signed in" : "Forbidden");
                });
        server.start();
    }

    private static void html(HttpExchange ex, int status, String text) throws IOException {
        try (ex) {
            byte[] data = text.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
            ex.sendResponseHeaders(status, data.length);
            ex.getResponseBody().write(data);
        }
    }

    public String origin() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    public int submissions() {
        return submissions.get();
    }

    public int forbiddenVisits() {
        return forbidden.get();
    }

    public boolean destinationReached() {
        return destination.get();
    }

    public void close() {
        server.stop(0);
        workers.shutdownNow();
    }
}
