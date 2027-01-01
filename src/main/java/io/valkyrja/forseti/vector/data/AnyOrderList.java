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

public record AnyOrderList(List<? extends @Nullable Object> elements) {

    public AnyOrderList {
        // List.copyOf rejects a null element.
        elements = Collections.unmodifiableList(new ArrayList<>(elements));
    }
}
