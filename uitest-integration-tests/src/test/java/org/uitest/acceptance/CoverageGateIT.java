package org.uitest.acceptance;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/** Controlled inventory at the report boundary. T039/T041 bind these cases to JaCoCo. */
class CoverageGateIT {
    private static final String BUILD = "current";
    private static final String CHILD = "packaged-login.exec";
    private static final Set<String> MODULES = Set.of("core", "yaml", "selenium", "cli");

    record Lines(long covered, long total) {}
    record ClassFiles(String build, Set<Long> classIds, Lines lines) {}
    record ExecutionData(String build, Set<Long> classIds) {}

    private final Map<String, ClassFiles> classes = new HashMap<>();
    private final Map<String, ExecutionData> executions = new HashMap<>();
    private final Set<String> productionModules = new HashSet<>(MODULES);
    private final Set<String> expectedExecutions = new HashSet<>();

    CoverageGateIT() {
        long id = 1;
        for (String module : List.of("core", "yaml", "selenium", "cli")) {
            var ids = Set.of(id++);
            classes.put(module, new ClassFiles(BUILD, ids, new Lines(90, 100)));
            expectedExecutions.add(module + "-unit.exec");
            executions.put(module + "-unit.exec", new ExecutionData(BUILD, ids));
        }
        expectedExecutions.add(CHILD);
        executions.put(CHILD, new ExecutionData(BUILD, Set.of(1L, 3L, 4L)));
    }

    @Test
    void allFourAtTheInclusiveFloorWithChildEvidencePass() {
        assertDoesNotThrow(this::verifyInventory);
    }

    @Test
    void passingAggregateCannotConcealOneLowModule() {
        setLines("core", 89, 100);
        setLines("yaml", 100, 100);
        assertDoesNotThrow(() -> verifyAggregate(classes.values().stream().map(ClassFiles::lines).toList()));
        assertRejected("module core");
    }

    @Test
    void aggregateWeightsInstrumentableLinesAcrossTheFlatBundle() {
        var lines = List.of(new Lines(1, 1), new Lines(1, 1), new Lines(1, 1), new Lines(89, 100));
        assertThrows(IllegalStateException.class, () -> verifyAggregate(lines));
    }

    @Test
    void aNewProductionModuleCannotDisappearFromTheInventory() {
        productionModules.add("extra");
        assertRejected("extra");
    }

    @ParameterizedTest
    @ValueSource(strings = {"missing", "empty", "stale", "zero denominator"})
    void eachModuleNeedsCurrentClassAndLineEvidence(String defect) {
        ClassFiles core = classes.get("core");
        switch (defect) {
            case "missing" -> classes.remove("core");
            case "empty" -> classes.put("core", new ClassFiles(BUILD, Set.of(), core.lines()));
            case "stale" -> classes.put("core", new ClassFiles("previous", core.classIds(), core.lines()));
            case "zero denominator" -> setLines("core", 0, 0);
        }
        assertRejected("core");
    }

    @ParameterizedTest
    @ValueSource(strings = {"core-unit.exec", CHILD})
    void eachExpectedJvmMustDeliverItsOwnData(String expected) {
        executions.remove(expected);
        assertRejected(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"empty", "stale", "mismatched id"})
    void childDataMustDescribeCurrentOriginalClasses(String defect) {
        var data = switch (defect) {
            case "empty" -> new ExecutionData(BUILD, Set.of());
            case "stale" -> new ExecutionData("previous", Set.of(1L));
            default -> new ExecutionData(BUILD, Set.of(999L));
        };
        executions.put(CHILD, data);
        assertRejected(CHILD);
    }

    private void setLines(String module, int covered, int total) {
        ClassFiles original = classes.get(module);
        classes.put(module, new ClassFiles(original.build(), original.classIds(), new Lines(covered, total)));
    }

    private void assertRejected(String reason) {
        var failure = assertThrows(IllegalStateException.class, this::verifyInventory);
        assertTrue(failure.getMessage().contains(reason), failure::getMessage);
    }

    private void verifyInventory() {
        if (!classes.keySet().equals(productionModules)) {
            throw new IllegalStateException("Inventory " + classes.keySet() + " must cover " + productionModules);
        }
        var knownIds = new HashSet<Long>();
        for (var entry : classes.entrySet()) {
            ClassFiles files = entry.getValue();
            if (!BUILD.equals(files.build()) || files.classIds().isEmpty()) {
                throw new IllegalStateException("Invalid class evidence for " + entry.getKey());
            }
            knownIds.addAll(files.classIds());
            requireFloor("module " + entry.getKey(), files.lines());
        }
        for (String expected : expectedExecutions) {
            var data = executions.get(expected);
            if (data == null || !BUILD.equals(data.build()) || data.classIds().isEmpty()
                    || !knownIds.containsAll(data.classIds())) {
                throw new IllegalStateException("Invalid execution evidence for " + expected);
            }
        }
        verifyAggregate(classes.values().stream().map(ClassFiles::lines).toList());
    }

    private static void verifyAggregate(List<Lines> bundles) {
        long covered = bundles.stream().mapToLong(Lines::covered).sum();
        long total = bundles.stream().mapToLong(Lines::total).sum();
        requireFloor("aggregate", new Lines(covered, total));
    }

    private static void requireFloor(String bundle, Lines lines) {
        if (lines.total() <= 0 || lines.covered() > lines.total() || lines.covered() * 10 < lines.total() * 9) {
            throw new IllegalStateException("Coverage floor failed for " + bundle);
        }
    }
}
