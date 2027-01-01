/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.manifest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.valkyrja.forseti.manifest.Manifest;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.tests.fixtures.forseti.HarnessVectorFixture;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

final class ManifestTest {

    private static final String REVISION = "0123456789abcdef0123456789abcdef01234567";

    private static final String PIN = "\"vectors\": \"" + REVISION + "\"";

    @TempDir Path directory;

    static Stream<Arguments> provideInvalidContents() {
        String components = "`components` must be a list of names";
        String adapters = "`adapters` must map each component to a list of names";

        return Stream.of(
                Arguments.of(
                        "{\"vectors\": \"" + REVISION + "\\n\", \"components\": []}",
                        "`vectors` must be a full commit SHA"),
                Arguments.of("{" + PIN + ", \"components\": [1]}", components),
                Arguments.of("{" + PIN + ", \"components\": {\"a\": \"b\"}}", components),
                Arguments.of("{" + PIN + ", \"components\": [], \"adapters\": null}", adapters),
                Arguments.of(
                        "{" + PIN + ", \"components\": [], \"adapters\": [[\"disk\"]]}", adapters),
                Arguments.of(
                        "{" + PIN + ", \"components\": [], \"unbuiltProviders\": null}",
                        "`unbuiltProviders` must be a list of names"),
                Arguments.of("{\"pin\": \"a\"}", "it holds the unknown key `pin`"),
                Arguments.of(
                        "{\"vectors\": \"a\", \"components\": 1}",
                        "`vectors` must be a full commit SHA"),
                Arguments.of("{" + PIN + ", \"components\": 1, \"adapters\": 1}", components),
                Arguments.of(
                        "{"
                                + PIN
                                + ", \"components\": [], \"adapters\": 1, \"unbuiltProviders\": 1}",
                        adapters));
    }

    @Test
    void everyKey() {
        Manifest manifest = new Manifest(HarnessVectorFixture.getPath("manifests/every-key.json"));

        assertEquals(REVISION, manifest.getPinnedRevision());
        assertEquals(List.of("sample"), manifest.getDeclaredComponents());
        assertEquals(List.of("disk"), manifest.getDeclaredAdapters("sample"));
        assertEquals(List.of(), manifest.getDeclaredAdapters("other"));
        assertEquals(List.of("view"), manifest.getUnbuiltProviders());
    }

    @Test
    void theOptionalKeys() {
        Manifest manifest =
                new Manifest(HarnessVectorFixture.getPath("manifests/undeclared-adapter.json"));

        assertEquals(List.of(), manifest.getDeclaredAdapters("sample"));
        assertEquals(List.of(), manifest.getUnbuiltProviders());
    }

    @Test
    void anEmptyMapAndAnEmptyListAreEqual() throws IOException {
        Manifest manifest =
                write(
                        "{"
                                + PIN
                                + ", \"components\": {}, \"adapters\": [], \"unbuiltProviders\": {}}");

        assertEquals(List.of(), manifest.getDeclaredComponents());
        assertEquals(List.of(), manifest.getDeclaredAdapters("sample"));
        assertEquals(List.of(), manifest.getUnbuiltProviders());
    }

    @Test
    void theManifestOfThisPackageIsValid() {
        // Gradle runs the tests in the directory of the JUnit build.
        assertFalse(new Manifest(Path.of("../../../parity.json")).getPinnedRevision().isEmpty());
    }

    @Test
    void theFileIsReadOnce() throws IOException {
        Manifest manifest = write("{" + PIN + ", \"components\": [\"sample\"]}");

        assertEquals(List.of("sample"), manifest.getDeclaredComponents());

        Files.delete(directory.resolve("parity.json"));

        assertEquals(List.of("sample"), manifest.getDeclaredComponents());
    }

    @ParameterizedTest
    @MethodSource("provideInvalidContents")
    void anInvalidContent(String content, String reason) throws IOException {
        Manifest manifest = write(content);

        assertEquals(
                "parity.json is not valid: " + reason,
                assertThrows(VectorDefectException.class, manifest::getPinnedRevision)
                        .getMessage());
    }

    private Manifest write(String content) throws IOException {
        return new Manifest(Files.writeString(directory.resolve("parity.json"), content));
    }
}
