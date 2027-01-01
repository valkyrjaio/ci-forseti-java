/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.checkout;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.valkyrja.forseti.checkout.Checkout;
import org.junit.jupiter.api.Test;

final class CheckoutTest {

    @Test
    void fromEnvironmentReadsTheProcessByDefault() {
        assertEquals(
                System.getenv("VALKYRJA_VECTORS_PATH"),
                Checkout.fromEnvironment().path().toString());
    }
}
