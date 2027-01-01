/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.vector.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.valkyrja.forseti.vector.data.VectorStep;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

final class VectorStepTest {

    @Test
    void theArgumentsAreACopy() {
        List<Object> args = new ArrayList<>(Arrays.asList(null, "a"));
        VectorStep step = new VectorStep("call", args, null, false);

        args.clear();

        assertEquals(Arrays.asList(null, "a"), step.args());
    }

    @Test
    void anAbsentArgumentIsNull() {
        VectorStep step = new VectorStep("call", List.of("a"), null, false);

        assertEquals("a", step.getArgument(0));
        assertNull(step.getArgument(1));
    }
}
