/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.vector;

import io.valkyrja.forseti.outcome.data.Outcome;
import io.valkyrja.forseti.vector.contract.VectorConsumerContract;
import io.valkyrja.forseti.vector.data.VectorCase;
import java.util.List;
import java.util.function.Consumer;

public final class VectorReporter {

    private final VectorLoader loader;

    private final VectorRunner runner;

    private final Consumer<String> skip;

    /**
     * @param loader Reads the cases
     * @param runner Checks the cases
     * @param skip Skips the current test of the test framework, with a reason. It must throw
     */
    public VectorReporter(VectorLoader loader, VectorRunner runner, Consumer<String> skip) {
        this.loader = loader;
        this.runner = runner;
        this.skip = skip;
    }

    /** Get the cases of one operation as the arguments of a parameterized test. */
    public List<VectorCase> provideVectors(String operation) {
        return loader.getCases(operation);
    }

    /**
     * Check one case against the code of the port.
     *
     * @param consumer Calls the code with the input, and gives the projected result
     */
    public void assertVector(VectorCase vectorCase, VectorConsumerContract consumer) {
        assertOutcome(runner.check(vectorCase, consumer));
    }

    /** Report an outcome to the test framework. */
    public void assertOutcome(Outcome outcome) {
        switch (outcome.status()) {
            case PASS -> {}
            case GAP, SKIP -> {
                skip.accept(outcome.message());

                // A test that goes on here would pass, and nothing would report the gap.
                throw new AssertionError("The skip call did not throw: " + outcome.message());
            }
            default -> throw new AssertionError(outcome.message());
        }
    }
}
