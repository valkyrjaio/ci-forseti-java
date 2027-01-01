/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.forseti.source;

import org.jspecify.annotations.Nullable;

/** The parent of the two sample throwables. */
public abstract class SampleParentExceptionFixture extends RuntimeException {

    private static final long serialVersionUID = 1L;

    protected SampleParentExceptionFixture(@Nullable String message, @Nullable Throwable cause) {
        super(message, cause);
    }
}
