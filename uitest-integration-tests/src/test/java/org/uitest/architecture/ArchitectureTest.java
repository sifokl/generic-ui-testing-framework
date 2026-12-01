package org.uitest.architecture;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import java.lang.module.ModuleFinder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

class ArchitectureTest {
    static final List<String> MODULES = List.of("core", "yaml", "selenium", "cli");
    @TempDir Path directory;

    @Test
    void emptyImportsCannotProveAModuleBoundary() {
        var imports = new ClassFileImporter().importPath(directory);
        assertThrows(AssertionError.class, () -> check("core", imports));
    }

    @Test
    void anApplicationMayUseDomainValuesAndTheJdk() throws Exception {
        JavaClasses classes = compile("core.domain.Value|",
                "core.application.Use|org.uitest.core.domain.Value value; java.time.Duration timeout;");
        assertDoesNotThrow(() -> check("core", classes));
    }

    @Test
    void domainCannotDependOnApplicationOrFileIo() throws Exception {
        JavaClasses classes = compile("core.application.Port|",
                "core.domain.Value|org.uitest.core.application.Port port; java.nio.file.Path file;");
        var failure = assertThrows(AssertionError.class, () -> check("core", classes));
        assertTrue(failure.getMessage().contains("Port"));
        assertTrue(failure.getMessage().contains("Path"));
    }

    @Test
    void aCycleAcrossDomainPackagesFails() throws Exception {
        JavaClasses classes = compile("core.domain.a.A|org.uitest.core.domain.b.B b;",
                "core.domain.b.B|org.uitest.core.domain.a.A a;");
        assertThrows(AssertionError.class, () -> check("core", classes));
    }

    @Test
    void evenAWrappedStaticDriverFails() throws Exception {
        JavaClasses classes = compile("selenium.Owner|static ThreadLocal<org.openqa.selenium.WebDriver> driver;");
        assertThrows(AssertionError.class, () -> check("selenium", classes));
    }

    @Test
    void coreRejectsThirdPartyLibrariesAndDomainNetworkIo() throws Exception {
        JavaClasses classes = compile("core.domain.Dependencies|org.slf4j.Logger log; java.net.Socket socket;");
        var failure = assertThrows(AssertionError.class, () -> check("core", classes));
        assertTrue(failure.getMessage().contains("Logger"));
        assertTrue(failure.getMessage().contains("Socket"));
    }

    @Test
    void staticBrowserSessionFieldsAreAlsoForbidden() throws Exception {
        JavaClasses classes = compile("core.application.BrowserSession|",
                "selenium.Session|static org.uitest.core.application.BrowserSession shared;");
        var failure = assertThrows(AssertionError.class, () -> check("selenium", classes.that(inPackage("selenium"))));
        assertTrue(failure.getMessage().contains("shared"));
    }

    @Test
    void onlyBootstrapMayWireConcreteAdapters() throws Exception {
        JavaClasses classes = compile("yaml.Loader|", "selenium.Factory|",
                "bootstrap.Wiring|org.uitest.yaml.Loader loader; org.uitest.selenium.Factory factory;",
                "cli.Command|org.uitest.yaml.Loader loader;");
        assertDoesNotThrow(() -> check("cli", classes.that(inPackage("bootstrap"))));
        assertThrows(AssertionError.class, () -> check("cli", classes.that(inPackage("cli"))));
    }

    @Test
    void anAdapterCannotDependOnItsSibling() throws Exception {
        JavaClasses classes = compile("selenium.Factory|", "yaml.Loader|org.uitest.selenium.Factory factory;");
        assertThrows(AssertionError.class, () -> check("yaml", classes.that(inPackage("yaml"))));
    }

    private static DescribedPredicate<JavaClass> inPackage(String name) {
        return JavaClass.Predicates.resideInAPackage("org.uitest." + name + "..");
    }

    private JavaClasses compile(String... definitions) throws Exception {
        var arguments = new ArrayList<>(List.of("-d", directory.toString()));
        for (String definition : definitions) {
            String[] parts = definition.split("\\|", 2);
            String name = parts[0].substring(parts[0].lastIndexOf('.') + 1);
            String pkg = "org.uitest." + parts[0].substring(0, parts[0].lastIndexOf('.'));
            Path source = directory.resolve(name + ".java");
            Files.writeString(source, "package " + pkg + "; public class " + name + " { " + parts[1] + " }");
            arguments.add(source.toString());
        }
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, arguments.toArray(String[]::new)));
        return new ClassFileImporter().importPath(directory);
    }

    private static final Set<String> JDK_PACKAGES = ModuleFinder.ofSystem().findAll().stream()
            .flatMap(module -> module.descriptor().exports().stream())
            .filter(export -> !export.isQualified()).map(export -> export.source()).collect(Collectors.toSet());

    @Test
    void productionSourceSetsHonorTheirBoundariesAsTheyAreIntroduced() throws Exception {
        for (String module : MODULES) {
            Path sources = Path.of("../uitest-" + module, "src/main/java");
            if (module.equals("core") || Files.isDirectory(sources)) {
                checkProduction(module);
            }
        }
    }

    // The packaged-slice test calls this unconditionally for every module at T025.
    static void checkProduction(String module) {
        var classes = new ClassFileImporter().importPath(Path.of("../uitest-" + module, "target/classes"));
        List<String> packages = switch (module) {
            case "core" -> List.of("core.domain", "core.application");
            case "cli" -> List.of("cli", "bootstrap");
            default -> List.of(module);
        };
        for (String expected : packages) {
            assertFalse(classes.that(inPackage(expected)).isEmpty(), "Missing main classes for " + expected);
        }
        check(module, classes);
    }

    static void check(String module, JavaClasses classes) {
        assertFalse(classes.isEmpty(), "Empty main-class import for " + module);
        var violations = new ArrayList<String>();
        for (JavaClass owner : classes) {
            String pkg = owner.getPackageName();
            assertTrue(within(pkg, "org.uitest." + module)
                    || module.equals("cli") && within(pkg, "org.uitest.bootstrap"), owner.getName());
            for (var link : owner.getDirectDependenciesFromSelf()) {
                var target = link.getTargetClass().getBaseComponentType();
                if (!target.isPrimitive() && !allowed(module, pkg, target)) {
                    violations.add(link.getDescription());
                }
            }
            for (var field : owner.getFields()) {
                if (field.getModifiers().contains(JavaModifier.STATIC)
                        && field.getType().getAllInvolvedRawTypes().stream().map(JavaClass::getBaseComponentType)
                        .anyMatch(t -> t.isAssignableTo("org.openqa.selenium.WebDriver")
                                || t.isAssignableTo("org.uitest.core.application.BrowserSession"))) {
                    violations.add(field.getFullName());
                }
            }
        }
        assertTrue(violations.isEmpty(), () -> String.join("\n", violations));
        slices().matching("(**)").should().beFreeOfCycles().check(classes);
    }

    private static boolean allowed(String module, String owner, JavaClass dependency) {
        String target = dependency.getPackageName();
        if (within(target, "com.sun.net.httpserver")) {
            return false;
        }
        if (within(owner, "org.uitest.core.domain")
                && within(target, "org.uitest.core.application", "java.io", "java.nio.file", "java.nio.channels", "java.net")
                && !Set.of("java.net.URI", "java.net.URISyntaxException").contains(dependency.getName())) {
            return false;
        }
        if (JDK_PACKAGES.contains(target) || within(target, "org.uitest.core")) {
            return true;
        }
        return switch (module) {
            case "core" -> false;
            case "yaml" -> within(target, "org.uitest.yaml", "org.snakeyaml.engine", "tools.jackson", "com.networknt.schema");
            case "selenium" -> within(target, "org.uitest.selenium", "org.openqa.selenium");
            case "cli" -> within(target, "org.uitest.cli", "picocli", "org.slf4j", "ch.qos.logback")
                    || within(owner, "org.uitest.bootstrap") && within(target, "org.uitest.bootstrap",
                            "org.uitest.yaml", "org.uitest.selenium", "org.springframework");
            default -> throw new IllegalArgumentException(module);
        };
    }

    private static boolean within(String pkg, String... roots) {
        for (String root : roots) {
            if (pkg.equals(root) || pkg.startsWith(root + ".")) {
                return true;
            }
        }
        return false;
    }
}
