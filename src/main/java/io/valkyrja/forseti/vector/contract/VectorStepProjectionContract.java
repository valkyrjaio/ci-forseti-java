/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.vector.contract;

import io.valkyrja.forseti.vector.data.VectorStep;
import org.jspecify.annotations.Nullable;

@FunctionalInterface
public interface VectorStepProjectionContract {

    /** Turn the raw result of a step into neutral data. */
    @Nullable Object project(VectorStep step, @Nullable Object result) throws Throwable;
}
