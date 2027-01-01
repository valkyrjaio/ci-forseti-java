/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.throwable.exception;

import io.valkyrja.forseti.throwable.exception.abstract_.ForsetiRuntimeException;

public final class VectorFailureException extends ForsetiRuntimeException {

    public VectorFailureException(String message) {
        super(message);
    }

    public VectorFailureException(String message, Throwable cause) {
        super(message, cause);
    }
}
