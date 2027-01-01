/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.support;

import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import java.nio.file.Path;
import java.util.List;

public final class DirectoryNames {

    private DirectoryNames() {}

    /** Get the name of each entry of a directory. */
    public static List<String> read(Path directory) {
        String[] names = directory.toFile().list();

        if (names == null) {
            throw new VectorDefectException(
                    "Cannot read `" + directory + "`: it is not a readable directory");
        }

        return List.of(names);
    }
}
