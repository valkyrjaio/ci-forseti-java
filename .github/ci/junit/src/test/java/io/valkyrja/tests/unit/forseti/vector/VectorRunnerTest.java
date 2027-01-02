/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.vector;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.valkyrja.forseti.outcome.data.Outcome;
import io.valkyrja.forseti.outcome.enum_.OutcomeStatus;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.vector.CodeTrees;
import io.valkyrja.forseti.vector.VectorRunner;
import io.valkyrja.forseti.vector.contract.VectorConsumerContract;
import io.valkyrja.forseti.vector.contract.VectorStepConsumerContract;
import io.valkyrja.forseti.vector.data.AnyOrderList;
import io.valkyrja.forseti.vector.data.VectorCase;
import io.valkyrja.forseti.vector.enum_.Comparison;
import io.valkyrja.tests.fixtures.forseti.SampleFixture;
import io.valkyrja.tests.fixtures.forseti.source.SampleErrorFixture;
import io.valkyrja.tests.fixtures.forseti.source.SampleFirstExceptionFixture;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.opentest4j.TestAbortedException;

final class VectorRunnerTest {

    private static final String NAME = "SampleFirstExceptionFixture";

    private static final CodeTrees TREES =
            new CodeTrees(SampleFixture.SOURCE, List.of("io.valkyrja.tests.unit"));

    static Stream<Arguments> provideNames() {
        return Stream.of(
                Arguments.of(List.of("Outer", "Inner"), "Inner", OutcomeStatus.PASS, ""),
                Arguments.of(
                        List.of("Outer", "Inner"),
                        null,
                        OutcomeStatus.FAILURE,
                        "The operation threw `Outer`: a"),
                Arguments.of(
                        List.of(),
                        NAME,
                        OutcomeStatus.FAILURE,
                        "Expected `" + NAME + "`, and the operation threw `" + NAME + "`: a"));
    }

    static Stream<Arguments> provideDefects() {
        return Stream.of(
                Arguments.of(new IllegalStateException("a"), "a"),
                Arguments.of(new SQLException("a"), "a"),
                Arguments.of(new TestAbortedException("a"), "a"),
                Arguments.of(new SQLException(), "java.sql.SQLException"),
                Arguments.of(wrap(wrap(new IllegalStateException("a"))), "a"));
    }

    static Stream<Arguments> provideFatalErrors() {
        VectorConsumerContract assertion =
                input -> {
                    throw SampleErrorFixture.getAssertionError();
                };
        VectorConsumerContract overflow =
                input -> {
                    throw SampleErrorFixture.getStackOverflow();
                };

        return Stream.of(
                Arguments.of(assertion, getCase("AssertionError", false), "The source failed"),
                Arguments.of(assertion, getCase(null, true), "The source failed"),
                Arguments.of(assertion, getCase(null, false), "The source failed"),
                Arguments.of(overflow, getCase(null, true), "java.lang.StackOverflowError"));
    }

    @ParameterizedTest
    @MethodSource("provideNames")
    void theNamesSettingNamesAThrowable(
            List<String> names, String throwsName, OutcomeStatus status, String message) {
        VectorRunner runner = new VectorRunner(TREES, throwable -> names);

        assertEquals(
                new Outcome(status, message),
                runner.check(
                        getCase(throwsName, false),
                        input -> {
                            throw new SampleFirstExceptionFixture("a", null);
                        }));
    }

    @Test
    void theNameIsTheClassNameByDefault() {
        assertEquals(
                new Outcome(OutcomeStatus.PASS, ""),
                new VectorRunner(TREES)
                        .check(
                                getCase(NAME, false),
                                input -> {
                                    throw new SampleFirstExceptionFixture(null, null);
                                }));
    }

    @ParameterizedTest
    @MethodSource("provideDefects")
    void anErrorOfTheTestIsADefect(Exception exception, String reason) {
        assertEquals(
                new Outcome(
                        OutcomeStatus.DEFECT,
                        "The test itself failed, not the operation: " + reason),
                new VectorRunner(TREES)
                        .check(
                                getCase(null, true),
                                input -> {
                                    throw exception;
                                }));
    }

    @Test
    void anAssertionErrorOfTheTestIsADefect() {
        assertEquals(
                OutcomeStatus.DEFECT,
                new VectorRunner(TREES)
                        .check(
                                getCase(null, true),
                                input -> {
                                    throw new AssertionError("a");
                                })
                        .status());
    }

    @ParameterizedTest
    @MethodSource("provideFatalErrors")
    void aFatalErrorOfTheSourceSatisfiesNoCase(
            VectorConsumerContract consumer, VectorCase vectorCase, String reason) {
        assertEquals(
                new Outcome(OutcomeStatus.FAILURE, "The operation raised a fatal error: " + reason),
                new VectorRunner(TREES).check(vectorCase, consumer));
    }

    @Test
    void aFatalErrorThatTheSourceWrapsIsAResult() {
        assertEquals(
                new Outcome(OutcomeStatus.PASS, ""),
                new VectorRunner(TREES)
                        .check(
                                getCase(null, true),
                                input -> {
                                    throw wrap(SampleErrorFixture.getAssertionError());
                                }));
    }

    @Test
    void theConsumerCanThrowTheCauseOfAnError() {
        assertEquals(
                new Outcome(OutcomeStatus.PASS, ""),
                new VectorRunner(TREES)
                        .check(
                                getCase(NAME, false),
                                input -> {
                                    throw new ExecutionException(wrap(null)).getCause();
                                }));
    }

    @Test
    void onlyAListHasNoOrder() {
        assertEquals(new AnyOrderList(List.of(1, 2)), VectorRunner.anyOrder(List.of(1, 2)));
        assertEquals(Map.of("a", 1), VectorRunner.anyOrder(Map.of("a", 1)));
        assertNull(VectorRunner.anyOrder(null));
    }

    static Stream<Arguments> provideSameResults() {
        Object object = new Object();

        return Stream.of(
                Arguments.of(object, object, true),
                Arguments.of(object, new Object(), false),
                Arguments.of(new ArrayList<>(), new ArrayList<>(), false),
                Arguments.of(null, null, true),
                Arguments.of(null, 1, false),
                Arguments.of(1000L, Long.valueOf("1000"), true),
                Arguments.of(1, 1L, true),
                Arguments.of(1, "1", false),
                Arguments.of(1, 2, false),
                Arguments.of("text", String.join("", "te", "xt"), true),
                Arguments.of(true, false, false));
    }

    @ParameterizedTest
    @MethodSource("provideSameResults")
    void sameComparesAnObjectByIdentityAndAPlainValueByValue(
            Object first, Object second, boolean same) throws Throwable {
        List<Object> steps =
                List.of(
                        Map.of("call", "first"),
                        Map.of("call", "second"),
                        Map.of("call", "same", "args", List.of(0, 1)));

        assertEquals(
                same,
                new VectorRunner(TREES)
                        .runSteps(steps, step -> step.call().equals("first") ? first : second)
                        .get(2));
    }

    @Test
    void aCaughtSameStepKeepsNull() throws Throwable {
        List<Object> steps =
                List.of(
                        Map.of("call", "a"),
                        Map.of("call", "same", "args", List.of(0, 0), "catches", true));

        assertEquals(Arrays.asList(1, null), new VectorRunner(TREES).runSteps(steps, step -> 1));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 1})
    void aSameStepNamesAnEarlierStep(int index) {
        VectorRunner runner = new VectorRunner(TREES);
        List<Object> steps =
                List.of(Map.of("call", "a"), Map.of("call", "same", "args", List.of(0, index)));

        assertEquals(
                "The step `same` names the step " + index + ", which did not run yet",
                assertThrows(VectorDefectException.class, () -> runner.runSteps(steps, step -> 1))
                        .getMessage());
    }

    @Test
    void aSameStepNamesTwoSteps() {
        VectorRunner runner = new VectorRunner(TREES);
        List<Object> steps =
                List.of(Map.of("call", "a"), Map.of("call", "same", "args", List.of(0)));

        assertEquals(
                "The test reads an integer, and the vector holds null",
                assertThrows(VectorDefectException.class, () -> runner.runSteps(steps, step -> 1))
                        .getMessage());
    }

    @Test
    void aStepNeverCatchesAFatalErrorOfTheSource() {
        VectorRunner runner = new VectorRunner(TREES);
        List<Object> steps = List.of(Map.of("call", "a", "catches", true));
        VectorStepConsumerContract<RuntimeException> consumer =
                step -> {
                    throw SampleErrorFixture.getAssertionError();
                };

        assertThrows(AssertionError.class, () -> runner.runSteps(steps, consumer));
        assertThrows(AssertionError.class, () -> runner.runNestedSteps(steps, consumer));
    }

    @Test
    void aCaughtThrowableKeepsNullForSame() throws Throwable {
        VectorRunner runner = new VectorRunner(TREES);
        List<Object> steps =
                List.of(
                        Map.of("call", "throw", "catches", true),
                        Map.of("call", "a"),
                        Map.of("call", "same", "args", List.of(0, 1)),
                        Map.of("call", "same", "args", List.of(1, 1)));
        VectorStepConsumerContract<RuntimeException> consumer =
                step -> {
                    if (step.call().equals("throw")) {
                        throw new SampleFirstExceptionFixture(null, null);
                    }

                    return 1;
                };

        assertEquals(List.of(NAME, 1, false, true), runner.runSteps(steps, consumer));
        assertDoesNotThrow(() -> runner.runNestedSteps(steps, consumer));
    }

    @Test
    void aFactoryWithNoCheckedExceptionCanRunNestedSteps() {
        VectorRunner runner = new VectorRunner(TREES);
        List<Object> steps = List.of(Map.of("call", "a"), Map.of("call", "b"));
        List<String> calls = new ArrayList<>();
        Supplier<List<String>> factory =
                () -> {
                    runner.runNestedSteps(steps, step -> calls.add(step.call()));

                    return calls;
                };

        assertEquals(List.of("a", "b"), factory.get());
    }

    @Test
    void aNestedStepDoesNotCatchADefect() {
        VectorRunner runner = new VectorRunner(TREES);
        List<Object> steps = List.of(Map.of("call", "a", "catches", true));

        assertThrows(
                VectorDefectException.class,
                () ->
                        runner.runNestedSteps(
                                steps,
                                step -> {
                                    throw new VectorDefectException("a");
                                }));
    }

    private static VectorCase getCase(String throwsName, boolean fails) {
        return new VectorCase(
                "a", "sample", null, "a", throwsName, fails, null, Comparison.EXACT, true);
    }

    private static SampleFirstExceptionFixture wrap(Throwable cause) {
        return new SampleFirstExceptionFixture("wrapped", cause);
    }
}
