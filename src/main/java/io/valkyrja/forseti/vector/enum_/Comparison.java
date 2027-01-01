/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.vector.enum_;

public enum Comparison {
    EXACT("exact"),
    SUBSET("subset");

    private final String value;

    Comparison(String value) {
        this.value = value;
    }

    /** Get the name of the comparison in a vector file. */
    public String getValue() {
        return value;
    }
}
