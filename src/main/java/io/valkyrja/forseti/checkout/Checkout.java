/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.checkout;

import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * @param path The path of a Forseti checkout
 */
public record Checkout(Path path) {

    public static final String PATH_VARIABLE = "VALKYRJA_VECTORS_PATH";

    /** Create a checkout from the path that the environment of the process holds. */
    public static Checkout fromEnvironment() {
        return fromEnvironment(System.getenv());
    }

    /** Create a checkout from the path that an environment holds. */
    public static Checkout fromEnvironment(Map<String, String> environment) {
        String path = environment.getOrDefault(PATH_VARIABLE, "");

        if (path.isEmpty() || !Files.isDirectory(Path.of(path, "component"))) {
            throw new VectorDefectException(
                    "Set "
                            + PATH_VARIABLE
                            + " to the absolute path of a checkout of Forseti at the pinned"
                            + " revision");
        }

        return new Checkout(Path.of(path));
    }
}
