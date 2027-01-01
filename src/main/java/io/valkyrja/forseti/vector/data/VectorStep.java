/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.vector.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record VectorStep(
        String call, List<@Nullable Object> args, @Nullable String on, boolean catches) {

    /**
     * @param on The name of the object that the step runs on
     * @param catches Whether the result of the step is the name of the throwable
     */
    public VectorStep {
        // List.copyOf rejects a null argument.
        args = Collections.unmodifiableList(new ArrayList<>(args));
    }

    /** Get an argument, or null when the step has no such argument. */
    public @Nullable Object getArgument(int index) {
        return index < args.size() ? args.get(index) : null;
    }
}
