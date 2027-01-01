/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.vector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.forseti.checkout.Checkout;
import io.valkyrja.forseti.manifest.Manifest;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.vector.VectorLoader;
import io.valkyrja.tests.fixtures.forseti.HarnessVectorFixture;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class VectorLoaderTest {

    private final Path valid = HarnessVectorFixture.getPath("checkouts/valid");

    @TempDir Path directory;

    @Test
    void aCaseIsDeclaredOnlyWhenItsOwnComponentIs() throws IOException {
        VectorLoader loader =
                getLoader(
                        "\"components\": [\"other\"], \"adapters\": {\"sample\": [\"disk\"]}",
                        valid);

        assertFalse(loader.getCases("sample.disk.write").get(0).declared());
    }

    @Test
    void anAdapterOfAnotherComponentIsNotDeclared() throws IOException {
        VectorLoader loader =
                getLoader(
                        "\"components\": [\"sample\"], \"adapters\": {\"other\": [\"disk\"]}",
                        valid);

        assertDefect(
                loader,
                "sample.disk.write",
                "The operation `sample.disk.write` needs the adapter `disk`, and parity.json does"
                        + " not declare it for `sample`");
    }

    @Test
    void theAdapterIsCheckedBeforeTheFixtures() throws IOException {
        writeVector(
                "\"adapter\": \"smtp\", \"cases\": [{\"id\": \"a\", \"input\": {\"fixture\": \"absent\"},"
                        + " \"expect\": 1}]");

        assertDefect(
                getLoader("\"components\": []", directory),
                "mail.send",
                "The operation `mail.send` needs the adapter `smtp`, and parity.json does not"
                        + " declare it for `mail`");
    }

    @Test
    void theManifestIsCheckedBeforeTheOperation() throws IOException {
        assertDefect(
                getLoader("\"components\": null", valid),
                "sample.greeter.leave",
                "parity.json is not valid: `components` must be a list of names");
    }

    @Test
    void aComponentWithNoOperationHasNoVectors() throws IOException {
        Files.createDirectories(directory.resolve("component/mail/vectors"));
        Files.writeString(directory.resolve("component/mail/vectors/mail.json"), "{}");

        assertDefect(
                getLoader("\"components\": []", directory),
                "mail",
                "No vectors exist for the operation `mail`");
    }

    @Test
    void aFixtureReferenceWithNoPath() throws IOException {
        writeVector(
                "\"cases\": [{\"id\": \"a\", \"input\": {\"fixture\": [\"a.json\"]}, \"expect\": 1}]");

        assertDefect(
                getLoader("\"components\": []", directory),
                "mail.send",
                "The fixture `[\"a.json\"]` of the component `mail` is not a file");
    }

    @Test
    void getOperationsGivesTheOperationsOfThePortInOrder() throws IOException {
        writeFile("component/mail/vectors/send-all.json", getVector("mail.send-all", ""));
        writeFile("component/mail/vectors/send.json", getVector("mail.send", ""));
        writeFile("component/mail/vectors/smtp.json", getVector("mail.smtp", "smtp"));
        writeFile("component/mail/vectors/log.json", getVector("mail.log", "log"));
        writeFile("component/mail/vectors/README.md", "");

        VectorLoader loader =
                getLoader(
                        "\"components\": [\"mail\"], \"adapters\": {\"mail\": [\"smtp\"]}",
                        directory);

        assertEquals(
                List.of("mail.send", "mail.send-all", "mail.smtp"), loader.getOperations("mail"));
    }

    @Test
    void getKnownComponentsGivesOnlyTheEntriesOfTheComponentDirectory() throws IOException {
        writeFile("vectors/a.json", "{}");
        writeFile("component/view/vectors/a.json", "{}");
        writeFile("component/mail/vectors/a.json", "{}");
        writeFile("component/bare/README.md", "");

        assertEquals(
                List.of("mail", "view"),
                getLoader("\"components\": []", directory).getKnownComponents());
    }

    @Test
    void getFixtureGivesTheSourceOfAFileOrADirectory() throws IOException {
        VectorLoader loader = getLoader("\"components\": []", valid);
        Path letters = valid.resolve("component/sample/fixtures/letters");

        assertEquals(letters, loader.getFixture("sample", "letters"));
        assertEquals(
                letters.resolve("greeting.json"),
                loader.getFixture("sample", "letters/greeting.json"));
        assertTrue(Files.exists(loader.getFixture("sample", "letters/greeting.json")));
    }

    @Test
    void getFixtureRejectsAMissingFixture() throws IOException {
        VectorLoader loader = getLoader("\"components\": []", valid);

        assertEquals(
                "The fixture `absent` of the component `sample` does not exist",
                assertThrows(
                                VectorDefectException.class,
                                () -> loader.getFixture("sample", "absent"))
                        .getMessage());
    }

    private static void assertDefect(VectorLoader loader, String operation, String message) {
        assertEquals(
                message,
                assertThrows(VectorDefectException.class, () -> loader.getCases(operation))
                        .getMessage());
    }

    private void writeVector(String content) throws IOException {
        Files.createDirectories(directory.resolve("component/mail/vectors"));
        Files.writeString(
                directory.resolve("component/mail/vectors/send.json"),
                "{\"operation\": \"mail.send\", " + content + "}");
    }

    private void writeFile(String path, String content) throws IOException {
        Path file = directory.resolve(path);

        Files.createDirectories(file.resolveSibling("."));
        Files.writeString(file, content);
    }

    private static String getVector(String operation, String adapter) {
        return "{\"operation\": \""
                + operation
                + "\","
                + (adapter.isEmpty() ? "" : "\"adapter\": \"" + adapter + "\",")
                + "\"cases\": [{\"id\": \"a\", \"expect\": 1}]}";
    }

    /** Create a loader whose manifest holds a pin and the given keys. */
    private VectorLoader getLoader(String manifest, Path checkout) throws IOException {
        Path path =
                Files.writeString(
                        directory.resolve("parity.json"),
                        "{\"vectors\": \"0123456789abcdef0123456789abcdef01234567\", "
                                + manifest
                                + "}");

        return new VectorLoader(new Checkout(checkout), new Manifest(path));
    }
}
