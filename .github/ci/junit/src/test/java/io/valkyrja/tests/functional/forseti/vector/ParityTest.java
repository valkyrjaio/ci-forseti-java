/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.functional.forseti.vector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.forseti.checkout.Checkout;
import io.valkyrja.forseti.manifest.Manifest;
import io.valkyrja.forseti.outcome.data.Outcome;
import io.valkyrja.forseti.vector.VectorParity;
import io.valkyrja.tests.fixtures.forseti.HarnessVectorFixture;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

final class ParityTest {

    static Stream<Arguments> provideCases() {
        return HarnessVectorFixture.provide("parity");
    }

    @ParameterizedTest
    @MethodSource("provideCases")
    @SuppressWarnings("unchecked")
    void vector(Map<String, Object> input, Map<String, Object> expect) {
        VectorParity parity =
                new VectorParity(
                        new Checkout(
                                HarnessVectorFixture.getPath("checkouts/" + input.get("checkout"))),
                        new Manifest(
                                HarnessVectorFixture.getPath(
                                        "manifests/" + input.get("manifest") + ".json")));
        String check = (String) input.get("check");
        Outcome outcome =
                switch (check) {
                    case "known-components" -> parity.knownComponents();
                    case "known-adapters" -> parity.knownAdapters();
                    case "consumers" ->
                            parity.consumers(
                                    (String) input.get("component"),
                                    (List<String>) input.get("consumed"));
                    default -> throw new IllegalArgumentException("Unknown check `" + check + "`");
                };

        assertEquals(expect.get("status"), outcome.status().getValue(), outcome.message());

        for (Object text : (List<?>) expect.get("messageContains")) {
            assertTrue(outcome.message().contains((String) text), outcome.message());
        }
    }
}
