/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.vector.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.vector.data.VectorStep;
import io.valkyrja.forseti.vector.factory.VectorStepFactory;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

final class VectorStepFactoryTest {

    static Stream<Arguments> provideDefects() {
        return Stream.of(
                Arguments.of(
                        List.of(Map.of("call", "a"), Map.of("on", "b")), "Step 1 has no `call`"),
                Arguments.of(
                        List.of(Map.of("call", "a", "arg", 1)),
                        "Step 0 holds the unknown key `arg`"),
                Arguments.of(null, "The test reads a list, and the vector holds null"),
                Arguments.of(List.of(1), "The test reads a map, and the vector holds 1"),
                Arguments.of(
                        List.of(Map.of("call", 1)),
                        "The test reads a string, and the vector holds 1"),
                Arguments.of(
                        List.of(Map.of("call", "a", "args", 1)),
                        "The test reads a list, and the vector holds 1"),
                Arguments.of(
                        List.of(Map.of("call", "a", "on", 1)),
                        "The test reads a string, and the vector holds 1"),
                Arguments.of(
                        List.of(Map.of("call", "a", "catches", 1)),
                        "The test reads a boolean, and the vector holds 1"));
    }

    @Test
    void aStepKeepsEachKey() {
        assertEquals(
                List.of(new VectorStep("a", List.of(1), "child", true)),
                VectorStepFactory.fromInput(
                        List.of(
                                Map.of(
                                        "call",
                                        "a",
                                        "args",
                                        List.of(1),
                                        "on",
                                        "child",
                                        "catches",
                                        true)),
                        "parent"));
    }

    @Test
    void aStepTakesTheDefaults() {
        List<Object> steps = List.of(Map.of("call", "a", "catches", false));

        assertEquals(
                List.of(new VectorStep("a", List.of(), "parent", false)),
                VectorStepFactory.fromInput(steps, "parent"));
        assertEquals(
                List.of(new VectorStep("a", List.of(), null, false)),
                VectorStepFactory.fromInput(steps, null));
    }

    @ParameterizedTest
    @MethodSource("provideDefects")
    void aWrongStepIsADefect(Object steps, String message) {
        assertEquals(
                message,
                assertThrows(
                                VectorDefectException.class,
                                () -> VectorStepFactory.fromInput(steps, "parent"))
                        .getMessage());
    }
}
