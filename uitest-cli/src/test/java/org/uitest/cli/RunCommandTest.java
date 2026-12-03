package org.uitest.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.uitest.core.application.ExecutionResult;
import org.uitest.core.application.Outcome;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

class RunCommandTest {
    @Test
    void dispatchesOnlyOneLiteralPathAndRejectsBadUsage() {
        var paths = new ArrayList<Path>();
        var command =
                new RunCommand(
                        path -> {
                            paths.add(path);
                            return new ExecutionResult(Outcome.PASSED, List.of());
                        });
        assertEquals(Outcome.PASSED, command.invoke("run", "@literal").outcome());
        assertEquals(List.of(Path.of("@literal")), paths);
        for (String[] args :
                List.of(
                        new String[0],
                        new String[] {"r", "x"},
                        new String[] {"run"},
                        new String[] {"run", "a", "b"}))
            assertEquals(Outcome.INVALID_INPUT, command.invoke(args).outcome());
        assertEquals(1, paths.size());
    }
}
