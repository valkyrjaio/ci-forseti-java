/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.throwable.exception.abstract_;

import io.valkyrja.forseti.throwable.contract.ForsetiThrowable;

public abstract class ForsetiInvalidArgumentException extends IllegalArgumentException
        implements ForsetiThrowable {

    protected ForsetiInvalidArgumentException(String message) {
        super(message);
    }

    protected ForsetiInvalidArgumentException(String message, Throwable cause) {
        super(message, cause);
    }
}
