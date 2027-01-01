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
public interface VectorStepConsumerContract<E extends Throwable> {

    /** Run one step against the code under test, and get its raw result. */
    @Nullable Object consume(VectorStep step) throws E;
}
