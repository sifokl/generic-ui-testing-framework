package org.uitest.acceptance;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

class ChromeCommandTraceTest {
    private static final String CLICK_RESPONSE =
            "[100.000][INFO]: [session] RESPONSE ClickElement\n";
    @TempDir Path temp;

    @ParameterizedTest
    @ValueSource(
            strings = {"/submit,/me", "/login,/submit,/me", "/login,/login,/submit,/submit,/me"})
    void acceptsPendingSubmitFollowedByDestination(String sequence) throws IOException {
        var commands = trace(sequence);
        assertTrue(commands.observedPendingRedirect());
        assertDoesNotThrow(() -> commands.verifyAssertion(false, true));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"", "/me", "/login,/me", "/me,/submit,/me", "/submit", "/login,/submit"})
    void rejectsMissingOrPrematurelyTerminatedPollingAndImmediateRedirect(String sequence)
            throws IOException {
        var commands = trace(sequence);
        assertThrows(AssertionError.class, () -> commands.verifyAssertion(false, true));
    }

    @Test
    void ignoresPreClickSubmitForBothFixtureAndAssertion() throws IOException {
        var commands = new ChromeCommandTrace(temp);
        Files.writeString(
                temp.resolve("driver.log"), urlResponse("99.900", "/submit") + CLICK_RESPONSE);
        assertFalse(commands.observedPendingRedirect());
        assertThrows(AssertionError.class, () -> commands.verifyAssertion(false, true));
    }

    @Test
    void mismatchRequiresPollingNearTheFullDeadline() throws IOException {
        var commands = new ChromeCommandTrace(temp);
        String earlyReads =
                CLICK_RESPONSE + urlResponse("100.010", "/me") + urlResponse("101.010", "/me");
        Path log = temp.resolve("driver.log");
        Files.writeString(log, earlyReads);
        assertThrows(AssertionError.class, () -> commands.verifyAssertion(true, false));
        Files.writeString(log, earlyReads + urlResponse("104.910", "/me"));
        assertDoesNotThrow(() -> commands.verifyAssertion(true, false));
    }

    private ChromeCommandTrace trace(String sequence) throws IOException {
        var commands = new ChromeCommandTrace(temp);
        var log = new StringBuilder(CLICK_RESPONSE);
        if (!sequence.isEmpty()) {
            String[] paths = sequence.split(",");
            for (int i = 0; i < paths.length; i++) {
                log.append(urlResponse((101 + i) + ".000", paths[i]));
            }
        }
        Files.writeString(temp.resolve("driver.log"), log);
        return commands;
    }

    private static String urlResponse(String time, String path) {
        return "["
                + time
                + "][INFO]: [session] RESPONSE GetUrl \"http://localhost:8080"
                + path
                + "\"\n";
    }
}
