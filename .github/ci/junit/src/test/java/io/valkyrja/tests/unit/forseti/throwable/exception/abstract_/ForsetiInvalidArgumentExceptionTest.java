/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.throwable.exception.abstract_;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.valkyrja.forseti.throwable.contract.ForsetiThrowable;
import io.valkyrja.forseti.throwable.exception.abstract_.ForsetiInvalidArgumentException;
import org.junit.jupiter.api.Test;

final class ForsetiInvalidArgumentExceptionTest {

    @Test
    void messageConstructor() {
        var exception = new ForsetiInvalidArgumentException("message") {};

        assertEquals("message", exception.getMessage());
        assertInstanceOf(IllegalArgumentException.class, exception);
        assertInstanceOf(ForsetiThrowable.class, exception);
    }

    @Test
    void messageAndCauseConstructor() {
        var cause = new IllegalStateException("cause");
        var exception = new ForsetiInvalidArgumentException("message", cause) {};

        assertEquals("message", exception.getMessage());
        assertSame(cause, exception.getCause());
    }
}
