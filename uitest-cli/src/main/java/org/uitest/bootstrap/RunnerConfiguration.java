package org.uitest.bootstrap;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.uitest.cli.RunCommand;
import org.uitest.core.application.BoundedPolling;
import org.uitest.core.application.BrowserSessionFactory;
import org.uitest.core.application.DefinitionLoader;
import org.uitest.core.application.RunTestFile;
import org.uitest.core.application.ScenarioExecutor;
import org.uitest.selenium.ChromeBrowserSessionFactory;
import org.uitest.yaml.YamlDefinitionLoader;

import java.nio.file.Path;

@Configuration(proxyBeanMethods = false)
class RunnerConfiguration {
    @Bean
    DefinitionLoader definitionLoader() {
        return new YamlDefinitionLoader();
    }

    @Bean
    BoundedPolling.ReleaseBudget releaseBudget() {
        return new BoundedPolling.ReleaseBudget();
    }

    @Bean
    BrowserSessionFactory browserFactory(BoundedPolling.ReleaseBudget budget) {
        return new ChromeBrowserSessionFactory(
                binary("UITEST_CHROME_BINARY"),
                binary("UITEST_CHROMEDRIVER"),
                Path.of(System.getProperty("java.io.tmpdir")),
                budget);
    }

    private static Path binary(String name) {
        String value = System.getenv(name);
        return value == null ? null : Path.of(value);
    }

    @Bean
    RunTestFile runTestFile(DefinitionLoader loader, BrowserSessionFactory factory) {
        return new RunTestFile(loader, new ScenarioExecutor(factory, new BoundedPolling()));
    }

    @Bean
    RunCommand runCommand(RunTestFile useCase) {
        return new RunCommand(useCase);
    }
}
