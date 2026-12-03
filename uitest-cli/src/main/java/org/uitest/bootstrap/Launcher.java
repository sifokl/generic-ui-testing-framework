package org.uitest.bootstrap;

import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.StandardEnvironment;
import org.uitest.cli.DiagnosticRenderer;
import org.uitest.cli.RunCommand;
import org.uitest.core.application.BoundedPolling;
import org.uitest.core.application.Diagnostic;
import org.uitest.core.application.DiagnosticContext;
import org.uitest.core.application.ExecutionResult;
import org.uitest.core.application.Outcome;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

public final class Launcher {
    private static final DiagnosticContext BOOT =
            new DiagnosticContext(false, null, null, null, null, null, null, null);

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    public static int run(String[] args, PrintStream out, PrintStream err) {
        System.setProperty(
                "logback.configurationFile",
                Launcher.class.getResource("/logback.xml").toExternalForm());
        java.util.logging.Logger.getLogger("").setLevel(java.util.logging.Level.OFF);
        var environment = new StandardEnvironment();
        environment
                .getPropertySources()
                .remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        environment
                .getPropertySources()
                .remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
        ConfigurableApplicationContext context = null;
        ExecutionResult result;
        try {
            var app = new SpringApplication(RunnerConfiguration.class);
            app.setWebApplicationType(WebApplicationType.NONE);
            app.setEnvironment(environment);
            app.setAddCommandLineProperties(false);
            app.setBannerMode(Banner.Mode.OFF);
            app.setLogStartupInfo(false);
            app.setRegisterShutdownHook(false);
            app.setInitializers(List.of());
            app.setListeners(List.of());
            context = app.run();
            result = context.getBean(RunCommand.class).invoke(args);
        } catch (RuntimeException failure) {
            result =
                    new ExecutionResult(
                            Outcome.TECHNICAL_ERROR,
                            List.of(new Diagnostic(Diagnostic.Reason.INTERNAL_FAULT, BOOT)));
        }
        if (context != null)
            result =
                    close(
                            result,
                            context::close,
                            context.getBean(BoundedPolling.ReleaseBudget.class));
        return DiagnosticRenderer.render(result, out, err);
    }

    static ExecutionResult close(ExecutionResult result, Runnable release) {
        return close(result, release, new BoundedPolling.ReleaseBudget());
    }

    private static ExecutionResult close(
            ExecutionResult result, Runnable release, BoundedPolling.ReleaseBudget budget) {
        long deadline = budget.deadline();
        boolean interrupted = Thread.interrupted();
        var task = new FutureTask<Void>(release, null);
        Thread.startVirtualThread(task);
        try {
            task.get(Math.max(0, deadline - System.nanoTime()), TimeUnit.NANOSECONDS);
            return result;
        } catch (Exception failure) {
            interrupted |= failure instanceof InterruptedException;
            task.cancel(true);
            var diagnostics = new ArrayList<>(result.diagnostics());
            if (result.outcome() == Outcome.TECHNICAL_ERROR)
                diagnostics.add(new Diagnostic(Diagnostic.Reason.RELEASE_FAILED, BOOT));
            else
                diagnostics.addFirst(
                        new Diagnostic(
                                Diagnostic.Reason.RELEASE_FAILED, BOOT, null, result.outcome()));
            return new ExecutionResult(Outcome.TECHNICAL_ERROR, diagnostics);
        } finally {
            if (interrupted) Thread.currentThread().interrupt();
        }
    }
}
