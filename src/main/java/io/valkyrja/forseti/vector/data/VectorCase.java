/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.vector.data;

import io.valkyrja.forseti.vector.enum_.Comparison;
import org.jspecify.annotations.Nullable;

/**
 * @param expect The expected result, when {@code throwsName} is null and {@code fails} is false
 * @param throwsName The shared name of the expected throwable
 * @param message The message of the throwable that {@code throwsName} names
 * @param declared Whether the manifest declares the component
 */
public record VectorCase(
        String id,
        String component,
        @Nullable Object input,
        @Nullable Object expect,
        @Nullable String throwsName,
        boolean fails,
        @Nullable String message,
        Comparison compare,
        boolean declared) {

    /** Create a copy with another input. */
    public VectorCase withInput(@Nullable Object input) {
        return new VectorCase(
                id, component, input, expect, throwsName, fails, message, compare, declared);
    }
}
