package org.uitest.core.domain;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Objects;

public record HttpUrl(String value) {
    public HttpUrl {
        Objects.requireNonNull(value, "value");
        try {
            URI uri = new URI(value).parseServerAuthority();
            if (uri.getHost() == null || !("http".equalsIgnoreCase(uri.getScheme())
                    || "https".equalsIgnoreCase(uri.getScheme()))) {
                throw new IllegalArgumentException("Expected an absolute HTTP or HTTPS URL");
            }
        } catch (URISyntaxException invalid) {
            // URISyntaxException retains its input, including credentials.
            throw new IllegalArgumentException("Invalid HTTP or HTTPS URL");
        }
    }

    @Override
    public String toString() {
        return "HttpUrl";
    }
}
