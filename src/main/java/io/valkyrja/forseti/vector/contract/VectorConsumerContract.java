/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.vector.contract;

import org.jspecify.annotations.Nullable;

@FunctionalInterface
public interface VectorConsumerContract {

    /** Call the code under test with the input of a case, and get the projected result. */
    @Nullable Object consume(@Nullable Object input) throws Exception;
}
