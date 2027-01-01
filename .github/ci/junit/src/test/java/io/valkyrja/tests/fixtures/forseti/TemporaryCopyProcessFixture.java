/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.forseti;

import io.valkyrja.forseti.support.TemporaryCopy;
import java.nio.file.Path;

/** A program that makes two copies, prints the path of each one, and ends. */
public final class TemporaryCopyProcessFixture {

    private TemporaryCopyProcessFixture() {}

    /** Run the program with the path of a source file and of a parent directory. */
    public static void main(String[] arguments) {
        for (int copy = 0; copy < 2; copy++) {
            System.out.println(TemporaryCopy.create(Path.of(arguments[0]), Path.of(arguments[1])));
        }
    }
}
