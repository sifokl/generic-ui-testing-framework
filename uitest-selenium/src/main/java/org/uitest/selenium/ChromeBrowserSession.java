package org.uitest.selenium;

import static org.uitest.core.application.Diagnostic.Reason.CLEAR_UNCERTAIN;
import static org.uitest.core.application.Diagnostic.Reason.CLICK_UNCERTAIN;
import static org.uitest.core.application.Diagnostic.Reason.COMMAND_FAILED;
import static org.uitest.core.application.Diagnostic.Reason.LOAD_TIMED_OUT;
import static org.uitest.core.application.Diagnostic.Reason.MULTIPLE_MATCHES;
import static org.uitest.core.application.Diagnostic.Reason.NO_MATCH;
import static org.uitest.core.application.Diagnostic.Reason.SESSION_UNAVAILABLE;
import static org.uitest.core.application.Diagnostic.Reason.TYPE_INCOMPLETE;
import static org.uitest.core.application.Diagnostic.Reason.UNSUITABLE_TARGET;
import static org.uitest.core.application.Diagnostic.Reason.WAIT_INTERRUPTED;

import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.NoSuchSessionException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.uitest.core.application.BoundedPolling;
import org.uitest.core.application.BrowserSession;
import org.uitest.core.application.Diagnostic;
import org.uitest.core.application.DiagnosticContext;
import org.uitest.core.application.ExecutionResult;
import org.uitest.core.application.Outcome;
import org.uitest.core.domain.DirectLocator;
import org.uitest.core.domain.HttpUrl;
import org.uitest.core.domain.LiteralText;

import java.util.List;
import java.util.Set;

final class ChromeBrowserSession implements BrowserSession {
    interface Release {
        void close() throws Failure;
    }

    private final WebDriver driver;
    private final BoundedPolling clock;
    private final Release release;

    ChromeBrowserSession(WebDriver driver, BoundedPolling clock, Release release) {
        this.driver = driver;
        this.clock = clock;
        this.release = release;
    }

    static Failure fault(Diagnostic.Reason reason, Throwable cause) {
        var diagnostic =
                new Diagnostic(
                        reason,
                        new DiagnosticContext(true, null, null, null, null, null, null, null));
        return new Failure(
                new ExecutionResult(Outcome.TECHNICAL_ERROR, List.of(diagnostic)), cause);
    }

    public void navigate(HttpUrl url) throws Failure {
        try {
            driver.get(url.value());
        } catch (TimeoutException timeout) {
            throw fault(LOAD_TIMED_OUT, timeout);
        } catch (WebDriverException failure) {
            throw readFailure(failure);
        }
    }

    public String currentUrl() throws Failure {
        try {
            return driver.getCurrentUrl();
        } catch (WebDriverException failure) {
            throw readFailure(failure);
        }
    }

    private static Failure readFailure(WebDriverException failure) {
        return fault(
                failure instanceof NoSuchSessionException ? SESSION_UNAVAILABLE : COMMAND_FAILED,
                failure);
    }

    // XPath string literals safely address IDs containing quotes and CSS metacharacters.
    private static By locator(DirectLocator target) {
        String[] parts = target.id().split("'", -1);
        String literal =
                parts.length == 1
                        ? "'" + parts[0] + "'"
                        : "concat('" + String.join("',\"'\",'", parts) + "')";
        return By.xpath("//*[@id=" + literal + "]");
    }

    private record Observation(WebElement element, boolean found) {}

    private Observation observe(By locator, boolean editing) throws Failure {
        try {
            var elements = driver.findElements(locator);
            if (elements.size() > 1) throw fault(MULTIPLE_MATCHES, null);
            if (elements.isEmpty()) return new Observation(null, false);
            var element = elements.getFirst();
            if (!element.isDisplayed() || !element.isEnabled()) return new Observation(null, true);
            if (editing) {
                String tag = element.getTagName();
                boolean text =
                        "textarea".equals(tag)
                                || "input".equals(tag)
                                        && Set.of(
                                                        "text",
                                                        "password",
                                                        "email",
                                                        "url",
                                                        "tel",
                                                        "search",
                                                        "number")
                                                .contains(element.getDomProperty("type"));
                if (!text || element.getDomAttribute("readonly") != null)
                    return new Observation(null, true);
            }
            return new Observation(element, true);
        } catch (StaleElementReferenceException stale) {
            return new Observation(null, true);
        } catch (WebDriverException failure) {
            throw readFailure(failure);
        }
    }

    private WebElement ready(By by, boolean editing, BoundedPolling.Deadline deadline)
            throws Failure {
        try {
            var last =
                    deadline.poll(
                            () -> {
                                var observation = observe(by, editing);
                                return observation.element() != null && deadline.canDispatch()
                                        ? observe(by, editing)
                                        : observation;
                            },
                            v -> v.element() != null);
            if (last != null && last.element() != null && deadline.canDispatch())
                return last.element();
            throw fault(last == null || last.found() ? UNSUITABLE_TARGET : NO_MATCH, null);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw fault(WAIT_INTERRUPTED, interrupted);
        }
    }

    public void replaceText(DirectLocator locator, LiteralText value) throws Failure {
        var element = ready(locator(locator), true, clock.start(BoundedPolling.READINESS));
        try {
            element.clear();
        } catch (WebDriverException failure) {
            throw fault(CLEAR_UNCERTAIN, failure);
        }
        if (!value.value().isEmpty()) {
            try {
                element.sendKeys(value.value());
            } catch (WebDriverException failure) {
                throw fault(TYPE_INCOMPLETE, failure);
            }
        }
    }

    public void click(DirectLocator locator) throws Failure {
        var deadline = clock.start(BoundedPolling.READINESS);
        By by = locator(locator);
        while (deadline.canDispatch()) {
            var element = ready(by, false, deadline);
            try {
                element.click();
                return;
            } catch (ElementClickInterceptedException refused) {
                try {
                    deadline.pauseBeforeRetry();
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw fault(WAIT_INTERRUPTED, interrupted);
                }
            } catch (TimeoutException timeout) {
                throw fault(LOAD_TIMED_OUT, timeout);
            } catch (WebDriverException failure) {
                throw fault(CLICK_UNCERTAIN, failure);
            }
        }
        throw fault(UNSUITABLE_TARGET, null);
    }

    public void close() throws Failure {
        release.close();
    }
}
