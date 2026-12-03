package org.uitest.core.application;

import java.nio.file.Path;

public final class RunTestFile {
    private final DefinitionLoader loader;
    private final ScenarioExecutor executor;

    public RunTestFile(DefinitionLoader loader, ScenarioExecutor executor) {
        this.loader = loader;
        this.executor = executor;
    }

    public ExecutionResult run(Path path) {
        try {
            return executor.execute(loader.load(path));
        } catch (DefinitionLoader.Failure failure) {
            return failure.result();
        }
    }
}
