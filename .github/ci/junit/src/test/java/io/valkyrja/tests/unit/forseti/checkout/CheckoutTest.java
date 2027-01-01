/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.checkout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.forseti.checkout.Checkout;
import io.valkyrja.forseti.throwable.exception.VectorFailureException;
import io.valkyrja.tests.fixtures.forseti.GitRepositoryFixture;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class CheckoutTest {

    @TempDir Path directory;

    @Test
    void fromEnvironmentReadsTheProcessByDefault() {
        Checkout checkout = Checkout.fromEnvironment();

        assertEquals(System.getenv("VALKYRJA_VECTORS_PATH"), checkout.path().toString());
        assertTrue(checkout.environment().equals(System.getenv()));
        assertTrue(checkout.equals(new Checkout(checkout.path())));
    }

    @Test
    void theTextHoldsNoValueOfTheEnvironment() {
        assertEquals(
                "Checkout[path=vectors]",
                new Checkout(Path.of("vectors"), Map.of("TOKEN", "secret")).toString());
    }

    @Test
    void gitGetsNoVariableOfAHook() throws IOException {
        GitRepositoryFixture repository = new GitRepositoryFixture(directory).copyTo(".");
        Map<String, String> variables = new HashMap<>(repository.getEnvironment());

        repository.initialize();
        repository.commit();
        // Git reads each file as a new one when its index does not exist.
        variables.put("GIT_INDEX_FILE", directory.resolve("absent").toString());

        assertEquals(List.of(), new Checkout(repository.root(), variables).getChanges());
    }

    @Test
    void fromEnvironmentGivesTheEnvironmentToGit() throws IOException {
        GitRepositoryFixture repository = new GitRepositoryFixture(directory).copyTo(".");
        Map<String, String> variables = new HashMap<>(repository.getEnvironment());

        repository.initialize();
        variables.put("VALKYRJA_VECTORS_PATH", repository.root().toString());

        assertEquals(repository.commit(), Checkout.fromEnvironment(variables).getRevision());

        // Git reads its configuration from the home directory, and a broken one stops it.
        Files.writeString(directory.resolve(".gitconfig"), "[");

        assertNull(Checkout.fromEnvironment(variables).getRevision());
    }

    @Test
    void theChangesAreInOrderAndHoldTheWholePath() throws IOException {
        GitRepositoryFixture repository = new GitRepositoryFixture(directory).copyTo(".");
        Path vectors = repository.root().resolve("component/sample/vectors");

        repository.initialize();
        repository.commit();
        Files.delete(vectors.resolve("greeter.greet.json"));
        Files.move(
                vectors.resolve("greeter.read.json"),
                repository.root().resolve("component/z b.json"));
        repository.stage();
        Files.writeString(repository.root().resolve("A.md"), "");

        assertEquals(
                List.of(
                        "A.md",
                        "component/sample/vectors/greeter.greet.json",
                        "component/sample/vectors/greeter.read.json",
                        "component/z b.json"),
                new Checkout(repository.root(), repository.getEnvironment()).getChanges());
    }

    @Test
    void aGitThatDoesNotStartIsAFailure() {
        // The system starts no program with an environment of this size.
        Checkout checkout = new Checkout(directory, Map.of("SIZE", "a".repeat(8_000_000)));

        assertEquals(
                "Git cannot read the revision of the Forseti checkout",
                assertThrows(VectorFailureException.class, checkout::getRevision).getMessage());
        assertEquals(
                "Git cannot read the changes of the Forseti checkout",
                assertThrows(VectorFailureException.class, checkout::getChanges).getMessage());
    }
}
