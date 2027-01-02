/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.functional.forseti.vector;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;

import io.valkyrja.forseti.checkout.Checkout;
import io.valkyrja.forseti.manifest.Manifest;
import io.valkyrja.forseti.outcome.data.Outcome;
import io.valkyrja.forseti.outcome.enum_.OutcomeStatus;
import io.valkyrja.forseti.vector.CodeTrees;
import io.valkyrja.forseti.vector.VectorInput;
import io.valkyrja.forseti.vector.VectorLoader;
import io.valkyrja.forseti.vector.VectorReporter;
import io.valkyrja.forseti.vector.data.VectorCase;
import io.valkyrja.tests.fixtures.forseti.HarnessVectorFixture;
import io.valkyrja.tests.fixtures.forseti.SampleFixture;
import java.util.List;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.opentest4j.TestAbortedException;

final class ReportVectorsTest {

    private static final VectorReporter REPORTER = getReporter(Assumptions::abort);

    static List<VectorCase> provideGreetings() {
        return REPORTER.provideVectors("sample.greeter.greet");
    }

    @ParameterizedTest
    @MethodSource("provideGreetings")
    void vector(VectorCase vectorCase) {
        REPORTER.assertVector(vectorCase, input -> greet(VectorInput.string(input)));
    }

    @Test
    void aWrongResultFailsTheTest() {
        VectorCase vectorCase = provideGreetings().get(0);

        assertEquals(
                "Expected: \"Hello, Ada\". Actual: null",
                assertThrowsExactly(
                                AssertionError.class,
                                () -> REPORTER.assertVector(vectorCase, input -> null))
                        .getMessage());
    }

    @ParameterizedTest
    @EnumSource(names = {"FAILURE", "DEFECT"})
    void aFailureAndADefectFailTheTest(OutcomeStatus status) {
        Outcome outcome = new Outcome(status, "The reason");

        assertEquals(
                "The reason",
                assertThrowsExactly(AssertionError.class, () -> REPORTER.assertOutcome(outcome))
                        .getMessage());
    }

    @ParameterizedTest
    @EnumSource(names = {"GAP", "SKIP"})
    void aGapAndASkipSkipTheTest(OutcomeStatus status) {
        Outcome outcome = new Outcome(status, "The reason");

        assertEquals(
                "The reason",
                assertThrowsExactly(
                                TestAbortedException.class, () -> REPORTER.assertOutcome(outcome))
                        .getMessage());
    }

    @Test
    void aSkipThatReturnsFailsTheTest() {
        VectorReporter reporter = getReporter(reason -> {});
        Outcome outcome = new Outcome(OutcomeStatus.GAP, "The reason");

        assertEquals(
                "The skip call did not throw: The reason",
                assertThrowsExactly(AssertionError.class, () -> reporter.assertOutcome(outcome))
                        .getMessage());
    }

    @Test
    void aPassReportsNothing() {
        Outcome outcome = new Outcome(OutcomeStatus.PASS, "");

        assertDoesNotThrow(() -> REPORTER.assertOutcome(outcome));
    }

    private static VectorReporter getReporter(Consumer<String> skip) {
        return new VectorReporter(
                new VectorLoader(
                        new Checkout(HarnessVectorFixture.getPath("checkouts/valid")),
                        new Manifest(HarnessVectorFixture.getPath("manifests/declared.json"))),
                SampleFixture.getRunner(
                        new CodeTrees(
                                SampleFixture.SOURCE, List.of("io.valkyrja.tests.functional"))),
                skip);
    }

    private static @Nullable String greet(String name) {
        return switch (name) {
            case "" -> null;
            case " " ->
                    throw SampleFixture.getThrowable(
                            "SampleFirstException", "The name is unknown.", null);
            case "nobody", "refused" ->
                    throw SampleFixture.getThrowable("SampleFirstException", null, null);
            default -> "Hello, " + name;
        };
    }
}
