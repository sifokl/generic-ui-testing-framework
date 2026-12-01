package org.uitest.core.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.uitest.core.domain.Instruction.*;

class DefinitionTest {
    private static final EntityIdentity ID = new EntityIdentity("id", "display");
    private static final String ORIGINAL = "HTTPS://user@example.com:443/a%2fb/?q=secret#fragment";
    private static final HttpUrl URL = new HttpUrl(ORIGINAL);
    private static final DirectLocator FIELD = new DirectLocator(" control:# ");
    private static final TestStep STEP = new TestStep(ID, List.of(new Click(FIELD)));

    @Test
    void theFourOperationsRetainTheirTypedOperandsAndExactSpelling() {
        var navigation = new Navigate(URL);
        var text = new LiteralText(" \\n${name}\uE007 ");
        var input = new Input(FIELD, text);
        var click = new Click(FIELD);
        var assertion = new Assert(AssertionType.URL, ComparisonOperator.EQ, URL);
        var step = new TestStep(ID, List.of(navigation, input, click, assertion));
        var suite = new TestSuite(ID, List.of(new TestScenario(ID, List.of(step))));
        var definition = new TestDefinition(DslVersion.parse("0.1"), suite);

        assertEquals("0.1", definition.version().spelling());
        assertSame(step, definition.suite().scenarios().getFirst().steps().getFirst());
        assertEquals(List.of(navigation, input, click, assertion), step.instructions());
        assertEquals(ORIGINAL, navigation.url().value());
        assertEquals(URL, assertion.expected());
        assertEquals(AssertionType.URL, assertion.type());
        assertEquals(ComparisonOperator.EQ, assertion.operator());
        assertEquals(" control:# ", input.locator().id());
        assertEquals(FIELD, click.locator());
        assertEquals(" \\n${name}\uE007 ", input.value().value());
        assertEquals("", new LiteralText("").value());
        assertEquals(Set.of(Navigate.class, Input.class, Click.class, Assert.class),
                Set.of(Instruction.class.getPermittedSubclasses()));
    }

    @Test
    void versionAndAssertionOperandsHaveOnlyTheAdmittedValues() {
        assertEquals(1, DslVersion.values().length);
        assertEquals(List.of(AssertionType.URL), List.of(AssertionType.values()));
        assertEquals(List.of(ComparisonOperator.EQ), List.of(ComparisonOperator.values()));
        assertThrows(IllegalArgumentException.class, () -> DslVersion.parse("0.10"));
        assertThrows(IllegalArgumentException.class, () -> DslVersion.parse(" 0.1"));
        assertThrows(IllegalArgumentException.class, () -> AssertionType.valueOf("url"));
        assertThrows(IllegalArgumentException.class, () -> ComparisonOperator.valueOf("NE"));
    }

    @ParameterizedTest
    @EmptySource
    @ValueSource(strings = {" ", "\t\n", "\u2003"})
    void identitiesAndLocatorsRejectJavaBlankStrings(String blank) {
        assertThrows(IllegalArgumentException.class, () -> new EntityIdentity(blank, "name"));
        assertThrows(IllegalArgumentException.class, () -> new EntityIdentity("id", blank));
        assertThrows(IllegalArgumentException.class, () -> new DirectLocator(blank));
    }

    @Test
    void acceptedLabelsKeepWhitespaceCaseAndNonbreakingSpace() {
        var identity = new EntityIdentity("\u00a0", " Name ");
        assertEquals("\u00a0", identity.id());
        assertEquals(" Name ", identity.name());
        assertEquals("\u00a0", new DirectLocator("\u00a0").id());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/login", "//example.org/x", "http:opaque", "file:///tmp/x", "https:///path",
            "http://bad_host/x", "https://a:abc/x", "http://example.org/%zz", " http://example.org"})
    void urlsRequireAbsoluteHierarchicalHttpOrHttpsWithServerAuthority(String invalid) {
        var failure = assertThrows(IllegalArgumentException.class, () -> new HttpUrl(invalid));
        assertFalse(failure.toString().contains(invalid));
        assertNull(failure.getCause());
    }

    @Test
    void equalityDistinguishesOriginalUrlSpelling() {
        assertNotEquals(new HttpUrl("https://a/%2f"), new HttpUrl("https://a/%2F"));
        assertNotEquals(new HttpUrl("http://a"), new HttpUrl("http://a/"));
    }

    @Test
    void everyOwningListIsAnImmutableOrderedSnapshot() {
        var actions = new ArrayList<Instruction>(List.of(new Click(FIELD), new Navigate(URL)));
        var step = new TestStep(ID, actions);
        var steps = new ArrayList<>(List.of(step));
        var scenario = new TestScenario(ID, steps);
        var scenarios = new ArrayList<>(List.of(scenario));
        var suite = new TestSuite(ID, scenarios);
        actions.clear();
        steps.clear();
        scenarios.clear();

        assertEquals(List.of(new Click(FIELD), new Navigate(URL)), step.instructions());
        assertEquals(List.of(step), scenario.steps());
        assertEquals(List.of(scenario), suite.scenarios());
        assertThrows(UnsupportedOperationException.class, step.instructions()::clear);
        assertThrows(UnsupportedOperationException.class, scenario.steps()::clear);
        assertThrows(UnsupportedOperationException.class, suite.scenarios()::clear);
    }

    @Test
    void eachLevelEnforcesItsOwnCardinalityAndSiblingIdentity() {
        var scenario = new TestScenario(ID, List.of(STEP));
        assertThrows(IllegalArgumentException.class, () -> new TestSuite(ID, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new TestSuite(ID, List.of(scenario, scenario)));
        assertThrows(IllegalArgumentException.class, () -> new TestScenario(ID, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new TestStep(ID, List.of()));
        var duplicate = new TestStep(new EntityIdentity("id", "different"), STEP.instructions());
        assertThrows(IllegalArgumentException.class, () -> new TestScenario(ID, List.of(STEP, duplicate)));

        var other = new TestStep(new EntityIdentity("ID", ID.name()), STEP.instructions());
        assertEquals(List.of(STEP, other), new TestScenario(ID, List.of(STEP, other)).steps());
        assertDoesNotThrow(() -> new TestScenario(new EntityIdentity("second", ID.name()), List.of(STEP)));
    }

    @Test
    void nullValuesAndNullListMembersAreRejectedAtConstruction() {
        var scenario = new TestScenario(ID, List.of(STEP));
        var suite = new TestSuite(ID, List.of(scenario));
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new TestDefinition(null, suite)),
                () -> assertThrows(NullPointerException.class, () -> new TestDefinition(DslVersion.V0_1, null)),
                () -> assertThrows(NullPointerException.class, () -> new EntityIdentity(null, "name")),
                () -> assertThrows(NullPointerException.class, () -> new EntityIdentity("id", null)),
                () -> assertThrows(NullPointerException.class, () -> new DirectLocator(null)),
                () -> assertThrows(NullPointerException.class, () -> new LiteralText(null)),
                () -> assertThrows(NullPointerException.class, () -> new HttpUrl(null)),
                () -> assertThrows(NullPointerException.class, () -> new TestSuite(null, List.of(scenario))),
                () -> assertThrows(NullPointerException.class, () -> new TestScenario(null, List.of(STEP))),
                () -> assertThrows(NullPointerException.class, () -> new TestStep(null, STEP.instructions())),
                () -> assertThrows(NullPointerException.class, () -> new TestSuite(ID, null)),
                () -> assertThrows(NullPointerException.class, () -> new TestScenario(ID, null)),
                () -> assertThrows(NullPointerException.class, () -> new TestStep(ID, null)),
                () -> assertThrows(NullPointerException.class, () -> new TestSuite(ID, Arrays.asList(scenario, null))),
                () -> assertThrows(NullPointerException.class, () -> new TestScenario(ID, Arrays.asList(STEP, null))),
                () -> assertThrows(NullPointerException.class, () -> new TestStep(ID, Arrays.asList(new Click(FIELD), null))),
                () -> assertThrows(NullPointerException.class, () -> new Navigate(null)),
                () -> assertThrows(NullPointerException.class, () -> new Click(null)),
                () -> assertThrows(NullPointerException.class, () -> new Input(null, new LiteralText(""))),
                () -> assertThrows(NullPointerException.class, () -> new Input(FIELD, null)),
                () -> assertThrows(NullPointerException.class, () -> new Assert(null, ComparisonOperator.EQ, URL)),
                () -> assertThrows(NullPointerException.class, () -> new Assert(AssertionType.URL, null, URL)),
                () -> assertThrows(NullPointerException.class, () -> new Assert(AssertionType.URL, ComparisonOperator.EQ, null)));
    }

    @Test
    void stringRepresentationsDoNotExposeExecutionData() {
        var literal = new LiteralText("secret");
        var locator = new DirectLocator("secret");
        var identity = new EntityIdentity("secret", "secret");
        var input = new Input(locator, literal);
        var step = new TestStep(identity, List.of(input, new Navigate(URL)));
        var scenario = new TestScenario(identity, List.of(step));
        var suite = new TestSuite(identity, List.of(scenario));
        for (Object value : List.of(literal, locator, URL, identity, input, new Click(locator), new Navigate(URL),
                new Assert(AssertionType.URL, ComparisonOperator.EQ, URL), step, scenario, suite,
                new TestDefinition(DslVersion.V0_1, suite))) {
            assertFalse(value.toString().contains("secret"), value.getClass()::getSimpleName);
        }
    }
}
