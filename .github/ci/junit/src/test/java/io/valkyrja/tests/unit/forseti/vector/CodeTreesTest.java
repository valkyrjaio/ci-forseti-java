/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.vector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.vector.CodeTrees;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

final class CodeTreesTest {

    private static final String SOURCE = "io.valkyrja";

    private static final String TESTS = "io.valkyrja.tests";

    private static final String SECOND_TESTS = "org.junit.jupiter.api";

    static Stream<Arguments> provideFrames() {
        return Stream.of(
                Arguments.of(
                        List.of("java.util.List", "io.valkyrja.a.A", "io.valkyrja.tests.A"), false),
                Arguments.of(
                        List.of("java.util.List", "io.valkyrja.tests.A", "io.valkyrja.a.A"), true),
                Arguments.of(List.of("org.junit.jupiter.api.A", "io.valkyrja.a.A"), true),
                Arguments.of(List.of("io.valkyrja.testsuite.A"), false),
                Arguments.of(List.of("io.valkyrja.forseti.vector.A", "io.valkyrja.tests.A"), true),
                Arguments.of(List.of("io.valkyrja.forseti.vector.A"), null),
                Arguments.of(List.of("io.valkyrjaother.A"), null),
                Arguments.of(List.of(), null));
    }

    @ParameterizedTest
    @MethodSource("provideFrames")
    void theFirstFrameInATreeDecides(List<String> names, Boolean raised) {
        RuntimeException error = new RuntimeException();

        error.setStackTrace(
                names.stream()
                        .map(name -> new StackTraceElement(name, "call", "A.java", 1))
                        .toArray(StackTraceElement[]::new));

        assertEquals(
                Optional.ofNullable(raised),
                new CodeTrees(SOURCE, List.of(TESTS, SECOND_TESTS)).isRaisedByTests(error));
    }

    @ParameterizedTest
    @ValueSource(strings = {"io.valkyrja.absent", "io.valkyrja.tests.", "io/valkyrja/tests"})
    void aPackageThatDoesNotExistIsADefect(String name) {
        List<String> tests = List.of(TESTS, name);

        assertEquals(
                "Cannot find the package `" + name + "`",
                assertThrows(VectorDefectException.class, () -> new CodeTrees(SOURCE, tests))
                        .getMessage());
    }

    @Test
    void theSourceMustExistToo() {
        List<String> tests = List.of(TESTS);

        assertThrows(VectorDefectException.class, () -> new CodeTrees("absent", tests));
    }
}
