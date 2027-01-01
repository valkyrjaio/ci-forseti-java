/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.vector.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.valkyrja.forseti.vector.data.AnyOrderList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

final class AnyOrderListTest {

    @Test
    void theElementsAreACopyInTheirOrder() {
        List<Object> elements = new ArrayList<>(Arrays.asList(2, null, 1));
        AnyOrderList list = new AnyOrderList(elements);

        elements.clear();

        assertEquals(Arrays.asList(2, null, 1), list.elements());
    }
}
