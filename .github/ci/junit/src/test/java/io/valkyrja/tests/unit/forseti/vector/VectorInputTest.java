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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.forseti.support.ValueText;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.vector.VectorInput;
import java.math.BigInteger;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

final class VectorInputTest {

    static Stream<Arguments> provideWholeNumbers() {
        return Stream.of(
                Arguments.of(-3.0, -3L),
                Arguments.of(7, 7L),
                Arguments.of(9007199254740993L, 9007199254740993L),
                Arguments.of(-0x1p63, Long.MIN_VALUE),
                Arguments.of(1234567936f, 1234567936L),
                Arguments.of(BigInteger.valueOf(Long.MAX_VALUE), Long.MAX_VALUE));
    }

    static Stream<Number> provideNumbersThatNoIntegerHolds() {
        return Stream.of(
                1e300,
                -1e300,
                Double.POSITIVE_INFINITY,
                0x1p63,
                BigInteger.valueOf(Long.MAX_VALUE).add(BigInteger.ONE));
    }

    @ParameterizedTest
    @MethodSource("provideWholeNumbers")
    void aWholeNumberKeepsItsValue(Number value, long expected) {
        assertEquals(expected, VectorInput.integer(value));
    }

    @ParameterizedTest
    @MethodSource("provideNumbersThatNoIntegerHolds")
    void aNumberThatNoIntegerHoldsIsADefect(Number value) {
        assertEquals(
                "The test reads an integer, and the vector holds " + ValueText.fromValue(value),
                assertThrows(VectorDefectException.class, () -> VectorInput.integer(value))
                        .getMessage());
    }

    @Test
    void nullIsNoList() {
        assertEquals(
                "The test reads a list, and the vector holds null",
                assertThrows(VectorDefectException.class, () -> VectorInput.list(null))
                        .getMessage());
    }

    @Test
    void aListKeepsItsNulls() {
        List<Object> list = Collections.singletonList(null);

        assertEquals(list, VectorInput.list(list));
    }

    @Test
    void aMapKeepsItsNulls() {
        Map<String, Object> map = Collections.singletonMap("a", null);

        assertEquals(map, VectorInput.map(map));
    }

    @Test
    void trueReadsAsTrue() {
        assertTrue(VectorInput.bool(true));
    }

    @Test
    void aNameCanMapToNull() {
        assertNull(VectorInput.name("NONE", Collections.singletonMap("NONE", null)));
    }

    @Test
    void theReadOfAnOptionalValueDoesNotRunForNull() {
        assertNull(
                VectorInput.optional(
                        null,
                        value -> {
                            throw new IllegalStateException("The read ran for null");
                        }));
    }
}
