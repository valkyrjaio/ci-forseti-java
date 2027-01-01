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

public record VectorFile(@Nullable String adapter, List<VectorCase> cases) {

    public VectorFile {
        cases = List.copyOf(cases);
    }
}
