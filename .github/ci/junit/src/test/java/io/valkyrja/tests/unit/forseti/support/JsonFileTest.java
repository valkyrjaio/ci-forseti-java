/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.forseti.support.JsonFile;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

final class JsonFileTest {

    @TempDir Path directory;

    @Test
    void aMap() throws IOException {
        assertEquals(
                Map.of("a", Map.of("b", List.of(1, 2.0))),
                JsonFile.readMap(write("\n {\"a\": {\"b\": [1, 2.0]}}")));
    }

    @Test
    void anEmptyMap() throws IOException {
        assertEquals(Map.of(), JsonFile.readMap(write("{}")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"[1]", "[]", "\"{\"", "null"})
    void aValueThatIsNoMap(String content) throws IOException {
        Path path = write(content);

        assertEquals("Cannot read `" + path + "`: it holds no map", getMessage(path));
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            textBlock =
                    """
                    {     | Unexpected end-of-input
                    {} {} | Trailing token
                    """)
    void aContentThatIsNoJson(String content, String reason) throws IOException {
        Path path = write(content);

        assertTrue(
                getMessage(path).startsWith("Cannot read `" + path + "`: " + reason),
                getMessage(path));
    }

    @Test
    void aMissingFile() {
        Path path = directory.resolve("absent.json");

        assertEquals("Cannot read `" + path + "`: it is not a readable file", getMessage(path));
    }

    private Path write(String content) throws IOException {
        return Files.writeString(directory.resolve("file.json"), content);
    }

    private static String getMessage(Path path) {
        return assertThrows(VectorDefectException.class, () -> JsonFile.readMap(path)).getMessage();
    }
}
