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

    /** Get the id, which names the case in the report of a test framework. */
    @Override
    public String toString() {
        return id;
    }

    /** Create a copy with another input. */
    public VectorCase withInput(@Nullable Object input) {
        return new VectorCase(
                id, component, input, expect, throwsName, fails, message, compare, declared);
    }
}
