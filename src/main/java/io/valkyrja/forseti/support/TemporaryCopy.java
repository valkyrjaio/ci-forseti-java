/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.support;

import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

public final class TemporaryCopy {

    private static final Set<Path> DIRECTORIES = ConcurrentHashMap.newKeySet();

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> removeAll(DIRECTORIES)));
    }

    private TemporaryCopy() {}

    /**
     * Copy a file to a new directory of its own, and remove the copy when the process ends.
     *
     * @param parent The directory that gets the new directory
     */
    public static Path create(Path source, Path parent) {
        try {
            Path directory = Files.createTempDirectory(parent, "valkyrja-vector-");

            DIRECTORIES.add(directory);

            // A read fails for a directory, where Files.copy makes an empty one.
            return Files.write(
                    directory.resolve(source.toFile().getName()), Files.readAllBytes(source));
        } catch (IOException exception) {
            throw new VectorDefectException(
                    "Cannot copy `" + source + "` to a directory in `" + parent + "`", exception);
        }
    }

    /** Remove each directory, and everything in it. */
    public static void removeAll(Collection<Path> directories) {
        directories.forEach(directory -> remove(directory.toFile()));
    }

    private static boolean remove(File file) {
        if (Files.isDirectory(file.toPath(), LinkOption.NOFOLLOW_LINKS)) {
            grantAccess(file);
            Stream.ofNullable(file.listFiles()).flatMap(Stream::of).forEach(TemporaryCopy::remove);
        }

        return file.delete();
    }

    /** Give back the permissions that a test can take away. */
    private static boolean grantAccess(File directory) {
        // Each call runs, where `&&` stops at the first one that fails.
        return Stream.of(
                        directory.setReadable(true),
                        directory.setWritable(true),
                        directory.setExecutable(true))
                .allMatch(Boolean::booleanValue);
    }
}
