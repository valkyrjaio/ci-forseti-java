/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.forseti.source;

import org.jspecify.annotations.Nullable;

/** The second sample throwable of the source tree. */
public final class SampleSecondExceptionFixture extends SampleParentExceptionFixture {

    private static final long serialVersionUID = 1L;

    public SampleSecondExceptionFixture(@Nullable String message, @Nullable Throwable cause) {
        super(message, cause);
    }
}
