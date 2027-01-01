/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.vector.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.valkyrja.forseti.vector.data.VectorCase;
import io.valkyrja.forseti.vector.enum_.Comparison;
import org.junit.jupiter.api.Test;

final class VectorCaseTest {

    @Test
    void withInputGivesACopy() {
        VectorCase first = create(1);

        assertEquals(create(2), first.withInput(2));
        assertEquals(create(1), first);
    }

    @Test
    void theTextIsTheId() {
        assertEquals("a", create(1).toString());
    }

    private static VectorCase create(Object input) {
        return new VectorCase(
                "a",
                "sample",
                input,
                3,
                "SampleFirstException",
                true,
                "The name is unknown.",
                Comparison.SUBSET,
                true);
    }
}
