/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.support;

import java.math.BigDecimal;
import org.jspecify.annotations.Nullable;

public final class DecimalValue {

    private DecimalValue() {}

    /** Get the exact value of a number, or null for an infinite number and for no number. */
    @SuppressWarnings("java:S2111")
    public static @Nullable BigDecimal fromNumber(Number number) {
        // BigDecimal.valueOf reads the text of a double, which is a rounded value.
        if (number instanceof Double || number instanceof Float) {
            double value = number.doubleValue();

            return Double.isFinite(value) ? new BigDecimal(value) : null;
        }

        return new BigDecimal(number.toString());
    }
}
