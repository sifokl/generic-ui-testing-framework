package org.uitest.core.application;

import org.uitest.core.domain.DirectLocator;
import org.uitest.core.domain.HttpUrl;
import org.uitest.core.domain.LiteralText;

public interface BrowserSession extends AutoCloseable {
    void navigate(HttpUrl url) throws Failure;
    void replaceText(DirectLocator locator, LiteralText value) throws Failure;
    void click(DirectLocator locator) throws Failure;
    String currentUrl() throws Failure;

    @Override
    void close() throws Failure;

    final class Failure extends Exception {
        private final ExecutionResult result;

        public Failure(ExecutionResult result, Throwable cause) {
            super("Browser operation failed", cause);
            if (result.outcome() != Outcome.TECHNICAL_ERROR) {
                throw new IllegalArgumentException("Expected a technical failure");
            }
            this.result = result;
        }

        public ExecutionResult result() {
            return result;
        }
    }
}
