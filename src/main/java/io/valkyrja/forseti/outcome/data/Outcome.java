/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.outcome.data;

import io.valkyrja.forseti.outcome.enum_.OutcomeStatus;

public record Outcome(OutcomeStatus status, String message) {}
