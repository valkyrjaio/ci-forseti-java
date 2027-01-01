/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.valkyrja.forseti.support.DecimalValue;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.concurrent.atomic.DoubleAdder;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

final class DecimalValueTest {

    static Stream<Arguments> provideNumbers() {
        return Stream.of(
                Arguments.of(7, "7"),
                Arguments.of(Long.MAX_VALUE, "9223372036854775807"),
                Arguments.of(BigInteger.TWO.pow(64), "18446744073709551616"),
                Arguments.of(new BigDecimal("0.1"), "0.1"),
                Arguments.of(0.5f, "0.5"),
                Arguments.of(0x1p63, "9223372036854775808"));
    }

    @ParameterizedTest
    @MethodSource("provideNumbers")
    void aNumberGivesItsExactValue(Number number, String expected) {
        assertEquals(new BigDecimal(expected), DecimalValue.fromNumber(number));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void aNumberWithNoDecimalGivesNull(double number) {
        assertNull(DecimalValue.fromNumber(number));
        assertNull(DecimalValue.fromNumber((float) number));
    }

    @Test
    void anotherNumberTypeWithNoDecimalGivesNull() {
        DoubleAdder number = new DoubleAdder();

        number.add(Double.NaN);

        assertNull(DecimalValue.fromNumber(number));
    }
}
