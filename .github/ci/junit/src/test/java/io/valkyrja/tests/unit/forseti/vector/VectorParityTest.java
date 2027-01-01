/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.vector;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.valkyrja.forseti.checkout.Checkout;
import io.valkyrja.forseti.manifest.Manifest;
import io.valkyrja.forseti.outcome.data.Outcome;
import io.valkyrja.forseti.outcome.enum_.OutcomeStatus;
import io.valkyrja.forseti.vector.VectorParity;
import io.valkyrja.tests.fixtures.forseti.GitRepositoryFixture;
import io.valkyrja.tests.fixtures.forseti.HarnessVectorFixture;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class VectorParityTest {

    @TempDir Path directory;

    @Test
    void aBrokenManifestIsADefectForAPlainCopyToo() {
        VectorParity parity =
                new VectorParity(
                        new Checkout(directory),
                        new Manifest(HarnessVectorFixture.getPath("manifests/no-pin.json")),
                        Map.of());

        assertEquals(
                new Outcome(
                        OutcomeStatus.DEFECT,
                        "parity.json is not valid: `vectors` must be a full commit SHA"),
                parity.pinnedRevision());
    }

    @Test
    void theMessageOfAnotherRevisionNamesEachOne() throws IOException {
        GitRepositoryFixture repository = new GitRepositoryFixture(directory).copyTo(".");

        repository.initialize();

        assertEquals(
                new Outcome(
                        OutcomeStatus.FAILURE,
                        "The Forseti checkout is at "
                                + repository.commit()
                                + ", and parity.json pins "
                                + "a".repeat(40)),
                getParity(repository, "a".repeat(40)).pinnedRevision());
    }

    @Test
    void theMessageOfLocalChangesNamesEachOne() throws IOException {
        GitRepositoryFixture repository = new GitRepositoryFixture(directory).copyTo(".");

        repository.initialize();

        String revision = repository.commit();

        Files.writeString(repository.root().resolve("B.md"), "");
        Files.writeString(repository.root().resolve("A.md"), "");

        assertEquals(
                new Outcome(
                        OutcomeStatus.FAILURE,
                        "The Forseti checkout has local changes: A.md, B.md"),
                getParity(repository, revision).pinnedRevision());
    }

    private VectorParity getParity(GitRepositoryFixture repository, String pin) throws IOException {
        Path manifest =
                Files.writeString(
                        directory.resolve("parity.json"),
                        "{\"vectors\": \"" + pin + "\", \"components\": []}");

        return new VectorParity(
                new Checkout(repository.root(), repository.getEnvironment()),
                new Manifest(manifest),
                Map.of());
    }

    @Test
    void anUndeclaredComponentWithEveryConsumerIsAGapWithNoList() {
        assertEquals(
                new Outcome(
                        OutcomeStatus.GAP,
                        "Gap: parity.json does not declare the component `sample`."),
                getUndeclaredParity()
                        .consumers(
                                "sample",
                                List.of(
                                        "sample.disk.write",
                                        "sample.greeter.describe",
                                        "sample.greeter.greet",
                                        "sample.greeter.read")));
    }

    @Test
    void anUndeclaredComponentWithNoVectorsIsADefect() {
        Path vectors = HarnessVectorFixture.getPath("checkouts/valid/component/absent/vectors");

        assertEquals(
                new Outcome(
                        OutcomeStatus.DEFECT,
                        "Cannot read `" + vectors + "`: it is not a readable directory"),
                getUndeclaredParity().consumers("absent", List.of()));
    }

    @Test
    void anAdapterOfAComponentWithNoVectorsIsUnknown() throws IOException {
        Path manifest =
                Files.writeString(
                        directory.resolve("parity.json"),
                        "{\"vectors\": \""
                                + "a".repeat(40)
                                + "\", \"components\": [], \"adapters\": {\"sample\": [\"disk\"],"
                                + " \"absent\": [\"b\", \"a\"]}}");

        assertEquals(
                new Outcome(
                        OutcomeStatus.FAILURE,
                        "No vectors exist for the adapters: absent.a, absent.b"),
                new VectorParity(
                                new Checkout(HarnessVectorFixture.getPath("checkouts/valid")),
                                new Manifest(manifest))
                        .knownAdapters());
    }

    private static VectorParity getUndeclaredParity() {
        return new VectorParity(
                new Checkout(HarnessVectorFixture.getPath("checkouts/valid")),
                new Manifest(HarnessVectorFixture.getPath("manifests/undeclared.json")));
    }

    @Test
    void theProcessSaysByDefaultWhetherTheCheckRunsInContinuousIntegration() {
        Checkout checkout = new Checkout(directory);
        Manifest manifest = new Manifest(HarnessVectorFixture.getPath("manifests/declared.json"));

        assertEquals(
                new VectorParity(checkout, manifest, System.getenv()).pinnedRevision(),
                new VectorParity(checkout, manifest).pinnedRevision());
    }

    @Test
    void noVariableMeansNoContinuousIntegration() {
        Manifest manifest = new Manifest(HarnessVectorFixture.getPath("manifests/declared.json"));

        assertEquals(
                OutcomeStatus.SKIP,
                new VectorParity(new Checkout(directory), manifest, Map.of())
                        .pinnedRevision()
                        .status());
    }
}
