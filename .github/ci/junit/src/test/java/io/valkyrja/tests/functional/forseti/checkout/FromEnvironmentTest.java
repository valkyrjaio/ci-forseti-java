/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.functional.forseti.checkout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.forseti.checkout.Checkout;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.tests.fixtures.forseti.HarnessVectorFixture;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

final class FromEnvironmentTest {

    static Stream<Arguments> provideCases() {
        return HarnessVectorFixture.provide("from-environment");
    }

    @ParameterizedTest
    @MethodSource("provideCases")
    void vector(Map<String, String> input, Map<String, Object> expect) {
        String path = input.get("path");

        if (path != null && !path.isEmpty()) {
            path = HarnessVectorFixture.getPath(path).toString();
        }

        Checkout checkout;

        try {
            checkout =
                    Checkout.fromEnvironment(
                            path == null ? Map.of() : Map.of("VALKYRJA_VECTORS_PATH", path));
        } catch (VectorDefectException exception) {
            assertEquals("defect", expect.get("status"), exception.getMessage());

            for (Object text : (List<?>) expect.get("messageContains")) {
                assertTrue(exception.getMessage().contains((String) text), exception.getMessage());
            }

            return;
        }

        assertEquals("pass", expect.get("status"));
        assertEquals(path, checkout.path().toString());
    }
}
