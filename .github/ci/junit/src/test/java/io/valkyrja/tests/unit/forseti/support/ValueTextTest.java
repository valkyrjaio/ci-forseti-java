/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.support;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.valkyrja.forseti.support.ValueText;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

final class ValueTextTest {

    static Stream<Arguments> provideValues() {
        Map<String, Object> inner = new LinkedHashMap<>();
        inner.put("d", 1);
        inner.put("c", null);

        Map<String, Object> outer = new LinkedHashMap<>();
        outer.put("b", List.of(inner));
        outer.put("B", 3);
        outer.put("10", 4);
        outer.put("9", 5);

        Map<String, Object> planes = new LinkedHashMap<>();
        planes.put("\uD83D\uDE00", 1);
        planes.put("\uFF5E", 2);

        return Stream.of(
                Arguments.of(null, "null"),
                Arguments.of(1, "1"),
                Arguments.of("\u00e9/\u2028", "\"\u00e9/\u2028\""),
                Arguments.of("\"\\\n", "\"\\\"\\\\\\n\""),
                Arguments.of(Arrays.asList(2, null, 1), "[2,null,1]"),
                Arguments.of(outer, "{\"10\":4,\"9\":5,\"B\":3,\"b\":[{\"c\":null,\"d\":1}]}"),
                Arguments.of(planes, "{\"\uFF5E\":2,\"\uD83D\uDE00\":1}"));
    }

    @ParameterizedTest
    @MethodSource("provideValues")
    void theTextOfAValue(Object value, String text) {
        assertEquals(text, ValueText.fromValue(value));
    }
}
