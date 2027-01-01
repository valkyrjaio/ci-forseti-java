/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.vector.data;

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * @param adapter The adapter that the file needs, or null for a file of every port
 * @param cases The cases, each fixture reference in an input left as it is
 */
public record VectorFile(@Nullable String adapter, List<VectorCase> cases) {

    public VectorFile {
        cases = List.copyOf(cases);
    }
}
