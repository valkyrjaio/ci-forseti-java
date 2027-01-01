/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.functional.forseti.vector;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.forseti.checkout.Checkout;
import io.valkyrja.forseti.manifest.Manifest;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.vector.VectorLoader;
import io.valkyrja.forseti.vector.data.VectorCase;
import io.valkyrja.tests.fixtures.forseti.HarnessVectorFixture;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

final class LoadCasesTest {

    private final Set<Path> copies = new HashSet<>();

    static Stream<Arguments> provideCases() {
        return HarnessVectorFixture.provide("load-cases");
    }

    @ParameterizedTest
    @MethodSource("provideCases")
    void vector(Map<String, String> input, Map<String, Object> expect) throws IOException {
        Path checkout = HarnessVectorFixture.getPath("checkouts/" + input.get("checkout"));
        VectorLoader loader =
                new VectorLoader(
                        new Checkout(checkout),
                        new Manifest(
                                HarnessVectorFixture.getPath(
                                        "manifests/" + input.get("manifest") + ".json")));
        List<VectorCase> cases;

        try {
            cases = loader.getCases(input.get("operation"));
        } catch (VectorDefectException exception) {
            assertEquals("defect", expect.get("status"), exception.getMessage());

            for (Object text : (List<?>) expect.get("messageContains")) {
                assertTrue(exception.getMessage().contains((String) text), exception.getMessage());
            }

            return;
        }

        assertEquals("pass", expect.get("status"));

        List<Object> actual = new ArrayList<>();

        for (VectorCase item : cases) {
            actual.add(
                    project(item, checkout.resolve("component/" + item.component() + "/fixtures")));
        }

        assertEquals(expect.get("cases"), actual);
    }

    private Map<String, Object> project(VectorCase item, Path fixtures) throws IOException {
        Map<String, Object> result = new LinkedHashMap<>();

        result.put("id", item.id());
        result.put("component", item.component());
        result.put("input", projectCopies(item.input(), fixtures));

        if (item.fails()) {
            result.put("fails", true);
        } else if (item.throwsName() != null) {
            result.put("throws", item.throwsName());
        } else {
            result.put("expect", item.expect());
        }

        if (item.message() != null) {
            result.put("message", item.message());
        }

        result.put("compare", item.compare().getValue());
        result.put("declared", item.declared());

        return result;
    }

    /**
     * Write each copy in a value as the map that a vector holds for it, after a check of the copy.
     */
    private Object projectCopies(Object value, Path fixtures) throws IOException {
        if (value instanceof List<?> list) {
            List<Object> result = new ArrayList<>();

            for (Object item : list) {
                result.add(projectCopies(item, fixtures));
            }

            return result;
        }

        if (value instanceof Map<?, ?> map) {
            Map<Object, Object> result = new LinkedHashMap<>();

            for (Map.Entry<?, ?> entry : map.entrySet()) {
                result.put(entry.getKey(), projectCopies(entry.getValue(), fixtures));
            }

            return result;
        }

        if (!(value instanceof String text) || !text.contains("valkyrja-vector-")) {
            return value;
        }

        Path copy = Path.of(text);
        Path source = fixtures.resolve("letters").resolve(copy.getFileName());

        assertArrayEquals(Files.readAllBytes(source), Files.readAllBytes(copy));
        assertNotEquals(source, copy);
        assertTrue(copies.add(copy.getParent()), "Two references share the directory of a copy");

        return Map.of("copyOf", fixtures.relativize(source).toString());
    }
}
