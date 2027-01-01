/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.support;

import java.util.Arrays;

public final class CodePointOrder {

    private CodePointOrder() {}

    /** Compare two strings by their code points. */
    public static int compare(String first, String second) {
        // The natural order of a string compares UTF-16 units, and a surrogate sorts before U+E000.
        return Arrays.compare(first.codePoints().toArray(), second.codePoints().toArray());
    }
}
