/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.vector;

import io.valkyrja.forseti.checkout.Checkout;
import io.valkyrja.forseti.manifest.Manifest;
import io.valkyrja.forseti.outcome.data.Outcome;
import io.valkyrja.forseti.outcome.enum_.OutcomeStatus;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.throwable.exception.VectorFailureException;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

public final class VectorParity {

    private final Checkout checkout;

    private final Manifest manifest;

    private final Map<String, String> environment;

    public VectorParity(Checkout checkout, Manifest manifest) {
        this(checkout, manifest, System.getenv());
    }

    /**
     * @param environment The environment that says whether the checks run in CI
     */
    public VectorParity(Checkout checkout, Manifest manifest, Map<String, String> environment) {
        this.checkout = checkout;
        this.manifest = manifest;
        this.environment = Map.copyOf(environment);
    }

    /** Check that the checkout is at the revision that the manifest pins, with no local change. */
    public Outcome pinnedRevision() {
        try {
            return comparePinnedRevision(manifest.getPinnedRevision(), checkout.getRevision());
        } catch (VectorDefectException exception) {
            return new Outcome(OutcomeStatus.DEFECT, String.valueOf(exception.getMessage()));
        } catch (VectorFailureException exception) {
            return new Outcome(OutcomeStatus.FAILURE, String.valueOf(exception.getMessage()));
        }
    }

    private Outcome comparePinnedRevision(String pinned, @Nullable String revision) {
        if (revision == null) {
            return new Outcome(
                    environment.getOrDefault("CI", "").isEmpty()
                            ? OutcomeStatus.SKIP
                            : OutcomeStatus.FAILURE,
                    "The Forseti checkout is not a git checkout of its own, so its revision is"
                            + " unknown");
        }

        if (!revision.equals(pinned)) {
            return new Outcome(
                    OutcomeStatus.FAILURE,
                    "The Forseti checkout is at " + revision + ", and parity.json pins " + pinned);
        }

        List<String> changes = checkout.getChanges();

        return changes.isEmpty()
                ? new Outcome(OutcomeStatus.PASS, "")
                : new Outcome(
                        OutcomeStatus.FAILURE,
                        "The Forseti checkout has local changes: " + String.join(", ", changes));
    }
}
