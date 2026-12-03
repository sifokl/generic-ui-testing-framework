package org.uitest.selenium;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.uitest.core.application.BoundedPolling;
import org.uitest.core.application.BrowserSession;
import org.uitest.core.application.Diagnostic;
import org.uitest.core.domain.DirectLocator;
import org.uitest.core.domain.LiteralText;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

class ChromeBrowserSessionTest {
    final List<String> mutations = new ArrayList<>();
    final AtomicLong nanos = new AtomicLong();
    String type = "text";
    boolean failTyping, refuseOnce;
    int count = 1;
    final DirectLocator field = new DirectLocator("odd'id");

    ChromeBrowserSession session() {
        var element =
                (WebElement)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class[] {WebElement.class},
                                (p, m, a) ->
                                        switch (m.getName()) {
                                            case "isEnabled", "isDisplayed" -> true;
                                            case "getTagName" -> "input";
                                            case "getDomProperty", "getDomAttribute" ->
                                                    a[0].equals("type") ? type : null;
                                            case "clear" -> {
                                                mutations.add("clear");
                                                yield null;
                                            }
                                            case "sendKeys" -> {
                                                mutations.add(
                                                        ((CharSequence[]) a[0])[0].toString());
                                                if (failTyping) throw new WebDriverException();
                                                yield null;
                                            }
                                            case "click" -> {
                                                mutations.add("request");
                                                if (refuseOnce) {
                                                    refuseOnce = false;
                                                    throw new ElementClickInterceptedException(
                                                            "refused");
                                                }
                                                mutations.add("effect");
                                                yield null;
                                            }
                                            default -> throw new AssertionError(m);
                                        });
        WebDriver driver =
                (WebDriver)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class[] {WebDriver.class},
                                (p, m, a) -> Collections.nCopies(count, element));
        return new ChromeBrowserSession(
                driver, new BoundedPolling(nanos::get, nanos::addAndGet), () -> {});
    }

    @Test
    void replacesOnceUsingOriginalKeysOrClearOnly() throws Exception {
        var session = session();
        session.replaceText(field, new LiteralText("\uE007x"));
        session.replaceText(field, new LiteralText(""));
        assertEquals(List.of("clear", "\uE007x", "clear"), mutations);
    }

    @Test
    void fileUploadIsNeverMutated() {
        type = "file";
        var failure =
                assertThrows(
                        BrowserSession.Failure.class,
                        () -> session().replaceText(field, new LiteralText("x")));
        assertEquals(
                Diagnostic.Category.TARGET_NOT_READY,
                failure.result().diagnostics().getFirst().category());
        assertTrue(mutations.isEmpty());
    }

    @Test
    void ambiguityIsImmediateAndTypingFailureDoesNotRestartClear() {
        count = 2;
        assertThrows(BrowserSession.Failure.class, () -> session().click(field));
        assertEquals(0, nanos.get());
        count = 1;
        failTyping = true;
        assertThrows(
                BrowserSession.Failure.class,
                () -> session().replaceText(field, new LiteralText("x")));
        assertEquals(List.of("clear", "x"), mutations);
    }

    @Test
    void confirmedPreClickRefusalAllowsOneSuccessfulClick() throws Exception {
        refuseOnce = true;
        session().click(field);
        assertEquals(List.of("request", "request", "effect"), mutations);
    }
}
