/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.vector.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.vector.data.VectorCase;
import io.valkyrja.forseti.vector.data.VectorFile;
import io.valkyrja.forseti.vector.enum_.Comparison;
import io.valkyrja.forseti.vector.factory.VectorFileFactory;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

final class VectorFileFactoryTest {

    @Test
    void aFileOfEveryPort() throws JsonProcessingException {
        VectorFile file =
                VectorFileFactory.fromMap(
                        "a.b.c",
                        read(
                                """
                                {"operation": "a.b.c", "returns": "any", "cases": [
                                    {"id": "1", "expect": null},
                                    {"id": "b", "fails": true}
                                ]}
                                """),
                        true);

        assertNull(file.adapter());
        assertEquals(
                new VectorCase("1", "a", null, null, null, false, null, Comparison.EXACT, true),
                file.cases().get(0));
        assertTrue(file.cases().get(1).fails());
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            quoteCharacter = '~',
            textBlock =
                    """
                    {"cases": [{"id": "a", "expect": 1}]} | it names the operation ``
                    {"operation": "a.b", "compare": null, "cases": [{"id": "a", "expect": 1}]} | `compare` must be `subset`
                    {"operation": "a.b", "adapter": null, "cases": [{"id": "a", "expect": 1}]} | `adapter` must be a string
                    {"operation": "a.b", "cases": "a"} | it holds no cases
                    {"operation": "a.b", "cases": {"a": {"id": "a", "expect": 1}}} | it holds no cases
                    {"operation": "a.b", "adapter": 1} | `adapter` must be a string
                    {"operation": "a.b", "cases": [{"id": "a", "throw": "b"}]} | the case `a` holds the unknown key `throw`
                    {"case": 1} | it holds the unknown key `case`
                    {"operation": "b", "compare": 1} | it names the operation `b`
                    {"operation": "a.b", "compare": 1, "adapter": 1} | `compare` must be `subset`
                    {"operation": "a.b", "cases": [{"id": "a", "expect": 1}, {"id": "a", "throw": "b"}]} | the id `a` appears twice
                    {"operation": "a.b", "cases": [{"id": "a", "expect": 1}, {"id": "", "expect": 1}]} | case 1 has no id
                    {"operation": "a.b", "cases": [{"id": 1, "expect": 1}]} | case 0 has no id
                    {"operation": "a.b", "cases": [{"id": "a"}, {}]} | the case `a` must hold one of `expect`, `throws` and `fails`
                    """)
    void anInvalidMap(String map, String reason) throws JsonProcessingException {
        Map<String, Object> decoded = read(map);

        assertEquals(
                "The vector file of the operation `a.b` is not valid: " + reason,
                assertThrows(
                                VectorDefectException.class,
                                () -> VectorFileFactory.fromMap("a.b", decoded, true))
                        .getMessage());
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> read(String json) throws JsonProcessingException {
        return new ObjectMapper().readValue(json, Map.class);
    }
}
