/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.forseti;

import org.jspecify.annotations.Nullable;

/** A throwable that a test double declares. */
public final class DoubleExceptionFixture extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DoubleExceptionFixture(@Nullable String message, @Nullable Throwable cause) {
        super(message, cause);
    }
}
