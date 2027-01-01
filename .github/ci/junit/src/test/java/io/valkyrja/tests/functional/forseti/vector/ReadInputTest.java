/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.functional.forseti.vector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.vector.VectorInput;
import io.valkyrja.tests.fixtures.forseti.HarnessVectorFixture;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

final class ReadInputTest {

    static Stream<Arguments> provideCases() {
        return HarnessVectorFixture.provide("read-input");
    }

    @ParameterizedTest
    @MethodSource("provideCases")
    void vector(Map<String, Object> input, Map<String, Object> expect) {
        if (expect.get("status").equals("pass")) {
            Object result = read((String) input.get("read"), input);
            Object expected = expect.get("result");

            // Jackson gives the smallest type that holds a whole number, and the read gives a long.
            assertEquals(
                    result instanceof Long ? (Object) ((Number) expected).longValue() : expected,
                    result);

            return;
        }

        assertEquals("defect", expect.get("status"));

        String message =
                assertThrows(
                                VectorDefectException.class,
                                () -> read((String) input.get("read"), input))
                        .getMessage();

        for (Object text : (List<?>) expect.get("messageContains")) {
            assertTrue(message.contains((String) text), message);
        }
    }

    @SuppressWarnings("unchecked")
    private static @Nullable Object read(String name, Map<String, Object> input) {
        Object value = input.get("value");

        return switch (name) {
            case "map" -> VectorInput.map(value);
            case "list" -> VectorInput.list(value);
            case "string" -> VectorInput.string(value);
            case "integer" -> VectorInput.integer(value);
            case "number" -> VectorInput.number(value);
            case "boolean" -> VectorInput.bool(value);
            case "name" -> VectorInput.name(value, (Map<String, String>) input.get("names"));
            case "optional" ->
                    VectorInput.optional(value, item -> read((String) input.get("of"), input));
            default -> throw new IllegalArgumentException("Unknown read `" + name + "`");
        };
    }
}
