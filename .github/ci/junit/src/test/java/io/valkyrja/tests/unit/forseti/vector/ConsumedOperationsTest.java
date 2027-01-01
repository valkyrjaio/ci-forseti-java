/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.vector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.valkyrja.forseti.checkout.Checkout;
import io.valkyrja.forseti.manifest.Manifest;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.vector.VectorParity;
import io.valkyrja.tests.fixtures.forseti.HarnessVectorFixture;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

final class ConsumedOperationsTest {

    private final VectorParity parity =
            new VectorParity(
                    new Checkout(HarnessVectorFixture.getPath("checkouts/valid")),
                    new Manifest(HarnessVectorFixture.getPath("manifests/declared.json")));

    @TempDir Path directory;

    static Stream<Arguments> provideStatements() {
        List<String> none = List.of();
        List<String> send = List.of("mail.send");

        return Stream.of(
                Arguments.of("loader.getCases(\"mail.send\");", send),
                Arguments.of("provideVectors(\"mail.send\");", send),
                Arguments.of("this.<String>provideVectors(\"mail.send\");", send),
                Arguments.of("loader.getCases(\n// The operation\n\"mail.send\"\n);", send),
                Arguments.of("loader.getCases(\"\"\"\n        mail.send\"\"\");", send),
                Arguments.of("provideVectors(\"mail.send\", 1);", send),
                Arguments.of("getCases(\"mail.send\").forEach(item -> run(item));", send),
                Arguments.of(
                        "a(getCases(\"mail.send\"), () -> getCases(\"mail.log\"));",
                        List.of("mail.log", "mail.send")),
                Arguments.of("getCases(\"mail.send\"); getCases(\"mail.send\");", send),
                Arguments.of("// loader.getCases(\"mail.send\");", none),
                Arguments.of("String a = \"getCases(\\\"mail.send\\\")\";", none),
                Arguments.of("loader.getFixture(\"mail.send\");", none),
                // The Java parser joins two literal strings into one.
                Arguments.of("loader.getCases(\"mail.\" + \"send\");", send),
                Arguments.of("loader.getCases(\"mail.\" + name);", none),
                Arguments.of("loader.getCases(OPERATION);", none),
                Arguments.of("loader.getCases(1);", none),
                Arguments.of("loader.getCases();", none),
                Arguments.of("loader.getCases(", none),
                Arguments.of("loader.@A getCases(\"mail.send\");", none));
    }

    @ParameterizedTest
    @MethodSource("provideStatements")
    void aStatementGivesEachLiteralOperation(String statement, List<String> expected)
            throws IOException {
        write("ATest.java", statement);

        assertEquals(expected, parity.getConsumedOperations(directory));
    }

    @Test
    void eachJavaFileOfTheTreeIsReadInOrderOfTheOperations() throws IOException {
        Files.createDirectories(directory.resolve("unit/mail"));
        write("ATest.java", "getCases(\"mail.send-all\");");
        write("unit/mail/BTest.java", "getCases(\"mail.send\");");
        write("unit/notes.md", "getCases(\"mail.log\");");

        assertEquals(
                List.of("mail.send", "mail.send-all"), parity.getConsumedOperations(directory));
    }

    @Test
    void aRepositoryNamesItsOwnMethods() throws IOException {
        write("ATest.java", "provide(\"mail.send\"); getCases(\"mail.log\");");

        assertEquals(
                List.of("mail.send"), parity.getConsumedOperations(directory, Set.of("provide")));
    }

    @Test
    void aMissingTreeIsADefect() {
        Path absent = directory.resolve("absent");

        assertEquals(
                "Cannot read `" + absent + "`: it is not a readable directory", getMessage(absent));
    }

    @Test
    void aFileThatCannotBeReadIsADefect() throws IOException {
        Path link =
                Files.createSymbolicLink(
                        directory.resolve("ATest.java"), directory.resolve("absent"));

        assertEquals(
                "Cannot read `" + link + "`: it is not a readable file", getMessage(directory));
    }

    private String getMessage(Path tree) {
        return assertThrows(VectorDefectException.class, () -> parity.getConsumedOperations(tree))
                .getMessage();
    }

    private void write(String file, String statement) throws IOException {
        Files.writeString(
                directory.resolve(file), "class ATest { void test() { " + statement + " } }");
    }
}
