/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.throwable.exception.abstract_;

import io.valkyrja.forseti.throwable.contract.ForsetiThrowable;

public abstract class ForsetiRuntimeException extends RuntimeException implements ForsetiThrowable {

    protected ForsetiRuntimeException(String message) {
        super(message);
    }

    protected ForsetiRuntimeException(String message, Throwable cause) {
        super(message, cause);
    }
}
