/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.vector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.valkyrja.forseti.outcome.data.Outcome;
import io.valkyrja.forseti.outcome.enum_.OutcomeStatus;
import io.valkyrja.forseti.vector.CodeTrees;
import io.valkyrja.forseti.vector.VectorRunner;
import io.valkyrja.forseti.vector.contract.VectorConsumerContract;
import io.valkyrja.forseti.vector.data.AnyOrderList;
import io.valkyrja.forseti.vector.data.VectorCase;
import io.valkyrja.forseti.vector.enum_.Comparison;
import io.valkyrja.tests.fixtures.forseti.SampleFixture;
import io.valkyrja.tests.fixtures.forseti.source.SampleErrorFixture;
import io.valkyrja.tests.fixtures.forseti.source.SampleFirstExceptionFixture;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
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

    private static VectorCase getCase(String throwsName, boolean fails) {
        return new VectorCase(
                "a", "sample", null, "a", throwsName, fails, null, Comparison.EXACT, true);
    }

    private static SampleFirstExceptionFixture wrap(Throwable cause) {
        return new SampleFirstExceptionFixture("wrapped", cause);
    }
}
