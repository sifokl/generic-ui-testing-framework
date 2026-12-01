package org.uitest.architecture;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarInputStream;
import java.util.jar.JarOutputStream;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DistributionIT {
    private static final String SCHEMA = "schema/0.1/test-definition.schema.json";
    private static final Pattern PROHIBITED_LIBRARY = Pattern.compile(
            "(junit|jupiter|hamcrest|opentest4j|assertj|mockito|archunit|jacoco|org\\.jacoco|dependency-check|"
            + "tomcat|jetty|undertow|jakarta.servlet|jakarta.persistence|hibernate|spring-web|spring-orm|"
            + "spring-data|spring-jdbc|spring-boot-starter-web|uitest-integration-tests).*\\.jar");

    @Test
    void executableMustContainSchemaInsidePackagedApplication() throws Exception {
        byte[] empty = jar(Map.of());
        byte[] valid = jar(Map.of("BOOT-INF/lib/uitest-yaml-1.jar", jar(Map.of(SCHEMA, new byte[]{1}))));
        assertThrows(AssertionError.class, () -> inspectExecutable(empty));
        assertDoesNotThrow(() -> inspectExecutable(valid));
    }

    @Test
    void nestedFixtureAndProhibitedLibrariesAreRejectedEvenWithSchema() throws Exception {
        for (String entry : List.of("BOOT-INF/lib/junit-jupiter-5.jar", "BOOT-INF/lib/tomcat-embed-core-1.jar",
                "BOOT-INF/lib/hibernate-core-1.jar", "BOOT-INF/classes/org/uitest/fixture/Login.class")) {
            byte[] archive = jar(Map.of("BOOT-INF/lib/uitest-yaml-1.jar", jar(Map.of(SCHEMA, new byte[]{1})),
                    entry, jar(Map.of())));
            assertThrows(AssertionError.class, () -> inspectExecutable(archive), entry);
        }
        byte[] contaminated = jar(Map.of("BOOT-INF/lib/uitest-yaml-1.jar",
                jar(Map.of(SCHEMA, new byte[]{1}, "org/uitest/yaml/ExampleTest.class", new byte[]{1}))));
        assertThrows(AssertionError.class, () -> inspectExecutable(contaminated));
    }

    @Test
    void packagedSliceHasFourThinArtifactsAndExecutableSchema() throws Exception {
        Path runner = Path.of("../uitest-cli/target/uitest-runner-exec.jar");
        try (var executable = new JarFile(runner.toFile())) {
            var manifest = executable.getManifest().getMainAttributes();
            assertNotNull(manifest.getValue("Main-Class"));
            assertNotNull(manifest.getValue("Start-Class"));
            for (String module : ArchitectureTest.MODULES) {
                ArchitectureTest.checkProduction(module);
                Path target = Path.of("../uitest-" + module, "target");
                try (var files = Files.list(target)) {
                    var jars = files.filter(p -> p.toString().endsWith(".jar") && !p.toString().endsWith("-exec.jar")).toList();
                    assertEquals(1, jars.size(), "Expected one thin artifact in " + target);
                    Path thin = jars.getFirst();
                    byte[] bytes = Files.readAllBytes(thin);
                    Set<String> classes = inspectThin(module, bytes);
                    assertEquals(mainClassFiles(target.resolve("classes")), classes, module);
                    if (module.equals("cli")) {
                        String prefix = "BOOT-INF/classes/";
                        var packaged = executable.stream().map(JarEntry::getName)
                                .filter(n -> n.startsWith(prefix) && n.endsWith(".class"))
                                .map(n -> n.substring(prefix.length())).collect(Collectors.toSet());
                        assertEquals(classes, packaged);
                    } else {
                        var nested = executable.getJarEntry("BOOT-INF/lib/" + thin.getFileName());
                        assertNotNull(nested, "Missing " + thin.getFileName());
                        try (var input = executable.getInputStream(nested)) {
                            assertArrayEquals(bytes, input.readAllBytes(), module);
                        }
                    }
                }
            }
        }
        try (var stream = Files.newInputStream(runner)) {
            inspectExecutable(stream);
        }
    }

    private static Set<String> mainClassFiles(Path root) throws Exception {
        try (var paths = Files.walk(root)) {
            return paths.filter(p -> p.toString().endsWith(".class"))
                    .map(p -> root.relativize(p).toString().replace('\\', '/')).collect(Collectors.toSet());
        }
    }

    @Test
    void aThinLibraryMustContainItsOwnProductionClassesOnly() throws Exception {
        byte[] owned = {1};
        assertDoesNotThrow(() -> inspectThin("core", jar(Map.of("org/uitest/core/domain/Value.class", owned))));
        for (String invalid : List.of("org/uitest/yaml/Loader.class", "BOOT-INF/lib/library.jar",
                "org/uitest/core/ValueTest.class", "org/uitest/fixture/Login.class")) {
            byte[] archive = jar(Map.of("org/uitest/core/domain/Value.class", owned, invalid, owned));
            assertThrows(AssertionError.class, () -> inspectThin("core", archive), invalid);
        }
        assertThrows(AssertionError.class, () -> inspectThin("core", jar(Map.of())));
    }

    private static byte[] jar(Map<String, byte[]> entries) throws Exception {
        var buffer = new ByteArrayOutputStream();
        try (var jar = new JarOutputStream(buffer)) {
            for (var entry : entries.entrySet()) {
                jar.putNextEntry(new JarEntry(entry.getKey()));
                jar.write(entry.getValue());
                jar.closeEntry();
            }
        }
        return buffer.toByteArray();
    }

    private static void inspectExecutable(byte[] archive) throws Exception {
        inspectExecutable(new ByteArrayInputStream(archive));
    }

    private static void inspectExecutable(InputStream archive) throws Exception {
        boolean foundSchema = false;
        try (var jar = new JarInputStream(archive)) {
            for (JarEntry entry; (entry = jar.getNextJarEntry()) != null;) {
                String name = entry.getName();
                rejectProhibited(name);
                if (name.startsWith("BOOT-INF/lib/") && name.endsWith(".jar")) {
                    try (var library = new JarInputStream(new ByteArrayInputStream(jar.readAllBytes()))) {
                        for (JarEntry nested; (nested = library.getNextJarEntry()) != null;) {
                            rejectProhibited(nested.getName());
                            if (name.startsWith("BOOT-INF/lib/uitest-yaml-") && nested.getName().equals(SCHEMA)) {
                                foundSchema = library.read() != -1;
                            }
                        }
                    }
                }
            }
        }
        assertTrue(foundSchema, "Missing or empty " + SCHEMA + " in packaged YAML adapter");
    }

    private static Set<String> inspectThin(String module, byte[] archive) throws Exception {
        var owned = new HashSet<String>();
        try (var jar = new JarInputStream(new ByteArrayInputStream(archive))) {
            for (JarEntry entry; (entry = jar.getNextJarEntry()) != null;) {
                String name = entry.getName();
                rejectProhibited(name);
                assertFalse(name.startsWith("BOOT-INF/") || name.endsWith(".jar"), name);
                if (name.endsWith(".class")) {
                    assertTrue(name.startsWith("org/uitest/" + module + "/")
                            || module.equals("cli") && name.startsWith("org/uitest/bootstrap/"), name);
                    owned.add(name);
                }
            }
        }
        assertFalse(owned.isEmpty(), "Empty thin artifact for " + module);
        return owned;
    }

    private static void rejectProhibited(String name) {
        String leaf = name.substring(name.lastIndexOf('/') + 1);
        assertFalse(PROHIBITED_LIBRARY.matcher(leaf).matches(), name);
        assertFalse(name.matches("(.*/)?org/uitest/(fixture|acceptance|architecture)/.*")
                || name.matches("(.*/)?org/uitest/.*(Test|IT)(\\$.*)?\\.class"), name);
    }
}
