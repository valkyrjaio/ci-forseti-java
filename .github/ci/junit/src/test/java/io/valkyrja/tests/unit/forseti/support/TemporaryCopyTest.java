/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.forseti.support.TemporaryCopy;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.tests.fixtures.forseti.TemporaryCopyProcessFixture;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class TemporaryCopyTest {

    @TempDir Path directory;

    private Path source;

    @BeforeEach
    void writeTheSource() throws IOException {
        source = Files.writeString(directory.resolve("source.json"), "Hello");
    }

    @Test
    void eachCopyHasADirectoryOfItsOwn() throws IOException {
        Path first = TemporaryCopy.create(source, directory);
        Path second = TemporaryCopy.create(source, directory);

        assertEquals("Hello", Files.readString(first));
        assertEquals("source.json", first.getFileName().toString());
        assertEquals(directory, first.getParent().getParent());
        assertNotEquals(first.getParent(), second.getParent());
    }

    @Test
    void removeAllTakesEverythingInTheDirectory() throws IOException {
        Path outside = Files.createDirectory(directory.resolve("outside"));
        Path kept = Files.writeString(outside.resolve("kept.json"), "1");
        Path copy = TemporaryCopy.create(source, directory);
        List<Path> copies = List.of(copy.getParent());
        Path nested = Files.createDirectory(copy.resolveSibling("nested"));

        Files.writeString(nested.resolve("file"), "1");
        Files.createSymbolicLink(copy.resolveSibling("link"), outside);
        Files.setPosixFilePermissions(nested, PosixFilePermissions.fromString("---------"));
        Files.setPosixFilePermissions(copies.get(0), PosixFilePermissions.fromString("---------"));

        TemporaryCopy.removeAll(copies);

        assertFalse(Files.exists(copies.get(0)));
        assertTrue(Files.exists(kept));
    }

    @Test
    void removeAllAcceptsADirectoryThatATestRemoved() {
        Path copied = TemporaryCopy.create(source, directory).getParent();

        TemporaryCopy.removeAll(List.of(copied));
        TemporaryCopy.removeAll(List.of(copied));

        assertFalse(Files.exists(copied));
    }

    @Test
    void theProcessRemovesItsCopiesWhenItEnds() throws IOException, InterruptedException {
        Process process =
                new ProcessBuilder(
                                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                                "-cp",
                                System.getProperty("java.class.path"),
                                TemporaryCopyProcessFixture.class.getName(),
                                source.toString(),
                                directory.toString())
                        .redirectError(ProcessBuilder.Redirect.DISCARD)
                        .start();
        List<String> copies =
                new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8)
                        .lines()
                        .toList();

        assertEquals(0, process.waitFor());
        assertEquals(2, copies.size());

        for (String copy : copies) {
            assertTrue(copy.contains("valkyrja-vector-"), copy);
            assertFalse(Files.exists(Path.of(copy).getParent()));
        }
    }

    @Test
    void aParentThatDoesNotExist() {
        Path absent = directory.resolve("absent");
        VectorDefectException exception =
                assertThrows(
                        VectorDefectException.class, () -> TemporaryCopy.create(source, absent));

        assertEquals(
                "Cannot copy `" + source + "` to a directory in `" + absent + "`",
                exception.getMessage());
    }

    @Test
    void aSourceThatIsADirectory() {
        assertThrows(VectorDefectException.class, () -> TemporaryCopy.create(directory, directory));
    }
}
