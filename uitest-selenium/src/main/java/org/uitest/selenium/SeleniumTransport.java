package org.uitest.selenium;

import org.openqa.selenium.Capabilities;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.remote.http.ClientConfig;
import org.openqa.selenium.remote.http.Contents;
import org.openqa.selenium.remote.http.HttpMethod;
import org.openqa.selenium.remote.http.HttpRequest;
import org.openqa.selenium.remote.http.HttpResponse;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URI;
import java.net.URL;
import java.time.Duration;

final class SeleniumTransport {
    static ClientConfig config() {
        return ClientConfig.defaultConfig()
                .connectionTimeout(Duration.ofSeconds(5))
                .readTimeout(Duration.ofSeconds(45))
                .version("HTTP_1_1");
    }

    static RemoteWebDriver connect(URL endpoint, Capabilities options) {
        var config = config();
        URI base = URI.create(endpoint.toExternalForm());
        return new RemoteWebDriver(
                endpoint,
                options,
                config.withFilter(
                        next ->
                                request -> {
                                    if (request.getMethod() == HttpMethod.GET)
                                        return next.execute(request);
                                    return sendOnce(base, config, request);
                                }));
    }

    private static HttpResponse sendOnce(URI base, ClientConfig config, HttpRequest request) {
        try {
            var connection =
                    (HttpURLConnection)
                            base.resolve(request.getUri()).toURL().openConnection(Proxy.NO_PROXY);
            try {
                connection.setConnectTimeout(
                        Math.toIntExact(config.connectionTimeout().toMillis()));
                connection.setReadTimeout(Math.toIntExact(config.readTimeout().toMillis()));
                connection.setInstanceFollowRedirects(false);
                connection.setRequestMethod(request.getMethod().name());
                request.forEachHeader(
                        (name, value) -> {
                            if (!"Content-Length".equalsIgnoreCase(name)) {
                                connection.addRequestProperty(name, value);
                            }
                        });
                connection.setRequestProperty("Connection", "close");
                byte[] body = Contents.bytes(request.getContent());
                connection.setDoOutput(true);
                // Streaming disables retransmission on response loss even when JVM retry flags are
                // set.
                connection.setFixedLengthStreamingMode(body.length);
                try (var out = connection.getOutputStream()) {
                    out.write(body);
                }
                int status = connection.getResponseCode();
                if (status < 100) throw new IOException("Missing WebDriver response");
                var response = new HttpResponse().setStatus(status);
                connection
                        .getHeaderFields()
                        .forEach(
                                (name, values) -> {
                                    if (name != null)
                                        values.forEach(value -> response.addHeader(name, value));
                                });
                try (InputStream input =
                        status >= 400 ? connection.getErrorStream() : connection.getInputStream()) {
                    if (input != null) response.setContent(Contents.bytes(input.readAllBytes()));
                }
                return response;
            } finally {
                connection.disconnect();
            }
        } catch (IOException failure) {
            throw new WebDriverException("WebDriver HTTP exchange failed", failure);
        }
    }
}
