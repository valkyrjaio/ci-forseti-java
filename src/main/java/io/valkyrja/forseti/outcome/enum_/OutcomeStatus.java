/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.outcome.enum_;

public enum OutcomeStatus {
    PASS("pass"),
    FAILURE("failure"),
    GAP("gap"),
    DEFECT("defect"),
    SKIP("skip");

    private final String value;

    OutcomeStatus(String value) {
        this.value = value;
    }

    /** Get the name of the status in a vector of the harness. */
    public String getValue() {
        return value;
    }
}
