/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.forseti.support.ValueComparison;
import io.valkyrja.forseti.vector.data.AnyOrderList;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

final class ValueComparisonTest {

    private static final Map<String, Object> NULL_ENTRY = Collections.singletonMap("a", null);

    private static final AnyOrderList NO_ELEMENTS = new AnyOrderList(List.of());

    static Stream<Arguments> provideEqualValues() {
        return Stream.of(
                Arguments.of(null, null),
                Arguments.of("a", "a"),
                Arguments.of(true, true),
                Arguments.of(1, 1.0),
                Arguments.of(1.0, 1L),
                Arguments.of(0, -0.0),
                Arguments.of(0x1p63, BigInteger.TWO.pow(63)),
                Arguments.of(List.of(1), List.of(1.0)),
                Arguments.of(Arrays.asList(1, null), Arrays.asList(1, null)),
                Arguments.of(List.of(), List.of()),
                Arguments.of(List.of(), Map.of()),
                Arguments.of(Map.of(), List.of()),
                Arguments.of(Map.of("a", List.of()), Map.of("a", Map.of())),
                Arguments.of(NULL_ENTRY, NULL_ENTRY),
                Arguments.of(Map.of("1", "a"), Map.of(1, "a")),
                Arguments.of(
                        Map.of("a", 1, "b", Map.of("c", 2)), Map.of("b", Map.of("c", 2), "a", 1)),
                Arguments.of(List.of(1, 2, 1), new AnyOrderList(List.of(2, 1, 1))),
                Arguments.of(List.of(), NO_ELEMENTS),
                Arguments.of(Map.of(), NO_ELEMENTS),
                Arguments.of(
                        List.of(List.of(1, 2), List.of(3)),
                        new AnyOrderList(List.of(List.of(3), new AnyOrderList(List.of(2, 1))))));
    }

    static Stream<Arguments> provideOtherValues() {
        return Stream.of(
                Arguments.of(null, false),
                Arguments.of(null, List.of()),
                Arguments.of(List.of(), null),
                Arguments.of(List.of(), List.of(1)),
                Arguments.of(List.of(), ""),
                Arguments.of(Map.of(), Set.of()),
                Arguments.of("a", "b"),
                Arguments.of(true, false),
                Arguments.of(1, "1"),
                Arguments.of("1", 1),
                Arguments.of(1, true),
                Arguments.of(1, 1.5),
                Arguments.of(0.08, 0.09),
                Arguments.of(1, Double.NaN),
                Arguments.of(Double.POSITIVE_INFINITY, 1),
                Arguments.of(9007199254740993L, 9007199254740992.0),
                Arguments.of(List.of(1, 2), List.of(2, 1)),
                Arguments.of(List.of(1), List.of(1, 2)),
                Arguments.of(List.of(1), Map.of("0", 1)),
                Arguments.of(Map.of("0", 1), List.of(1)),
                Arguments.of(Map.of("a", 1), Map.of("a", 1, "b", 2)),
                Arguments.of(Map.of("a", 1), Map.of("a", 2)),
                Arguments.of(NULL_ENTRY, Collections.singletonMap("b", null)),
                Arguments.of(List.of("a"), Set.of("a")),
                Arguments.of(null, NO_ELEMENTS),
                Arguments.of(List.of(), new AnyOrderList(List.of(1))),
                Arguments.of(Map.of("a", 1), new AnyOrderList(List.of(1))),
                Arguments.of(List.of(1, 1, 2), new AnyOrderList(List.of(1, 2, 2))),
                Arguments.of(List.of(1), new AnyOrderList(List.of(1, 1))));
    }

    static Stream<Arguments> provideSubsets() {
        Object object = new Object();

        return Stream.of(
                Arguments.of(
                        Map.of("a", Map.of("b", 1)),
                        Map.of("a", Map.of("b", 2, "c", 3), "d", 4),
                        Map.of("a", Map.of("b", 2))),
                Arguments.of(Map.of("a", 1, "b", 1), NULL_ENTRY, NULL_ENTRY),
                Arguments.of(Map.of("1", 1), Map.of(1, 1, 2, 2), Map.of("1", 1)),
                Arguments.of(
                        Map.of("a", List.of(1)),
                        Map.of("a", List.of(1, 2)),
                        Map.of("a", List.of(1, 2))),
                Arguments.of(
                        List.of(Map.of("a", 1)),
                        List.of(Map.of("a", 1, "b", 2)),
                        List.of(Map.of("a", 1, "b", 2))),
                Arguments.of(
                        Map.of("a", Map.of()),
                        Map.of("a", Map.of("b", 1)),
                        Map.of("a", Map.of("b", 1))),
                Arguments.of(Map.of("1", 2), List.of(1, 2), List.of(1, 2)),
                Arguments.of(Map.of("a", 1), object, object));
    }

    @ParameterizedTest
    @MethodSource("provideEqualValues")
    void equalValues(Object expected, Object actual) {
        assertTrue(ValueComparison.isEqual(expected, actual));
    }

    @ParameterizedTest
    @MethodSource("provideOtherValues")
    void otherValues(Object expected, Object actual) {
        assertFalse(ValueComparison.isEqual(expected, actual));
    }

    @ParameterizedTest
    @MethodSource("provideSubsets")
    void aSubsetKeepsTheListedKeysOnly(Object expected, Object actual, Object subset) {
        assertEquals(subset, ValueComparison.getSubset(expected, actual));
    }
}
