package org.uitest.cli;

import org.uitest.core.application.Diagnostic;
import org.uitest.core.application.DiagnosticContext;
import org.uitest.core.application.ExecutionResult;
import org.uitest.core.application.Outcome;
import org.uitest.core.application.RunTestFile;

import picocli.CommandLine;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;

@CommandLine.Command(name = "run")
public final class RunCommand implements Runnable {
    @CommandLine.Parameters(index = "0", arity = "1")
    private String selected;

    private final Function<Path, ExecutionResult> runner;
    private ExecutionResult result;

    public RunCommand(RunTestFile useCase) {
        this(useCase::run);
    }

    RunCommand(Function<Path, ExecutionResult> runner) {
        this.runner = runner;
    }

    public void run() {
        result = runner.apply(Path.of(selected));
    }

    public ExecutionResult invoke(String... args) {
        var root = new CommandLine(CommandLine.Model.CommandSpec.create().name("uitest"));
        var run = new CommandLine(this);
        root.addSubcommand("run", run);
        root.setExpandAtFiles(false);
        run.setExpandAtFiles(false);
        try {
            var parsed = root.parseArgs(args);
            if (!parsed.hasSubcommand()) return usage();
            run();
            return result;
        } catch (CommandLine.ParameterException | InvalidPathException invalid) {
            return usage();
        }
    }

    private static ExecutionResult usage() {
        var where = new DiagnosticContext(false, null, null, null, null, null, null, null);
        return new ExecutionResult(
                Outcome.INVALID_INPUT,
                List.of(new Diagnostic(Diagnostic.Reason.INVALID_ARGUMENTS, where)));
    }
}
