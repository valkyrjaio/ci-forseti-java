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
import io.valkyrja.forseti.support.CodePointOrder;
import io.valkyrja.forseti.support.DirectoryNames;
import io.valkyrja.forseti.support.JavaSource;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.throwable.exception.VectorFailureException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;

public final class VectorParity {

    /** The method of the loader and the method of the reporter that take an operation. */
    private static final Set<String> CONSUMER_METHODS = Set.of("getCases", "provideVectors");

    private final Checkout checkout;

    private final Manifest manifest;

    private final Map<String, String> environment;

    private final VectorLoader loader;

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
        this.loader = new VectorLoader(checkout, manifest);
    }

    /** Check that the checkout is at the revision that the manifest pins, with no local change. */
    public Outcome pinnedRevision() {
        return getOutcome(
                () -> comparePinnedRevision(manifest.getPinnedRevision(), checkout.getRevision()));
    }

    /** Check that Forseti has vectors for each component that the manifest declares. */
    public Outcome knownComponents() {
        return getOutcome(
                () ->
                        getOutcomeOfMissing(
                                "No vectors exist for the components: ",
                                manifest.getDeclaredComponents(),
                                loader.getKnownComponents()));
    }

    /** Check that a vector file names each adapter that the manifest declares. */
    public Outcome knownAdapters() {
        return getOutcome(
                () ->
                        getOutcomeOfMissing(
                                "No vectors exist for the adapters: ",
                                loader.getUnknownAdapters(),
                                List.of()));
    }

    /**
     * Check that the tests consume each operation of a component.
     *
     * @param consumed The operations that the tests consume
     */
    public Outcome consumers(String component, Collection<String> consumed) {
        return getOutcome(
                () -> {
                    Outcome outcome =
                            getOutcomeOfMissing(
                                    "No test consumes: ",
                                    loader.getOperations(component),
                                    consumed);

                    return manifest.getDeclaredComponents().contains(component)
                            ? outcome
                            : new Outcome(
                                    OutcomeStatus.GAP,
                                    ("Gap: parity.json does not declare the component `"
                                                    + component
                                                    + "`. "
                                                    + outcome.message())
                                            .stripTrailing());
                });
    }

    /**
     * Get the operations that the Java files of a test tree pass to the loader or the reporter, in
     * order.
     */
    public List<String> getConsumedOperations(Path directory) {
        return getConsumedOperations(directory, CONSUMER_METHODS);
    }

    /**
     * Get the operations that the Java files of a test tree pass to the named methods, in order.
     *
     * @param methods The name of each method that takes an operation as its first argument
     */
    public List<String> getConsumedOperations(Path directory, Set<String> methods) {
        return getSourceFiles(directory).stream()
                .flatMap(file -> JavaSource.readArguments(file, methods).stream())
                .distinct()
                .sorted(CodePointOrder::compare)
                .toList();
    }

    /** Get the path of each Java file under a directory. */
    private static List<Path> getSourceFiles(Path directory) {
        List<Path> files = new ArrayList<>();

        for (String name : DirectoryNames.read(directory)) {
            Path path = directory.resolve(name);

            if (Files.isDirectory(path)) {
                files.addAll(getSourceFiles(path));
            } else if (name.endsWith(".java")) {
                files.add(path);
            }
        }

        return files;
    }

    /** Run a check, and turn a throwable of the harness into its outcome. */
    private static Outcome getOutcome(Supplier<Outcome> check) {
        try {
            return check.get();
        } catch (VectorDefectException exception) {
            return new Outcome(OutcomeStatus.DEFECT, String.valueOf(exception.getMessage()));
        } catch (VectorFailureException exception) {
            return new Outcome(OutcomeStatus.FAILURE, String.valueOf(exception.getMessage()));
        }
    }

    /** Get a failure that lists the missing names in order, or a pass when no name is missing. */
    private static Outcome getOutcomeOfMissing(
            String message, Collection<String> names, Collection<String> found) {
        List<String> missing =
                names.stream()
                        .filter(name -> !found.contains(name))
                        .sorted(CodePointOrder::compare)
                        .toList();

        return missing.isEmpty()
                ? new Outcome(OutcomeStatus.PASS, "")
                : new Outcome(OutcomeStatus.FAILURE, message + String.join(", ", missing));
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
