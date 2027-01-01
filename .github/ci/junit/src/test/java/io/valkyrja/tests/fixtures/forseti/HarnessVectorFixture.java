/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.forseti;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.params.provider.Arguments;

/** Reads the vectors of the harness itself, with no class of the harness. */
public final class HarnessVectorFixture {

    private HarnessVectorFixture() {}

    /** Get the path of a file or directory in {@code test-vector-harness/}. */
    public static Path getPath(String path) {
        String checkout = System.getenv("VALKYRJA_VECTORS_PATH");

        if (checkout == null || checkout.isEmpty()) {
            throw new IllegalStateException(
                    "Set VALKYRJA_VECTORS_PATH to a checkout of Forseti at the revision that"
                            + " parity.json pins");
        }

        return Path.of(checkout, "test-vector-harness", path);
    }

    /** Get the input and the expected result of each case of one vector file, named by its id. */
    public static Stream<Arguments> provide(String name) {
        try {
            Map<?, ?> file =
                    new ObjectMapper()
                            .readValue(getPath("vectors/" + name + ".json").toFile(), Map.class);

            return ((List<?>) file.get("cases"))
                    .stream()
                            .map(Map.class::cast)
                            .map(
                                    row ->
                                            Arguments.of(
                                                    Named.of(
                                                            (String) row.get("id"),
                                                            row.get("input")),
                                                    row.get("expect")));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
