/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.functional.forseti.vector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.forseti.checkout.Checkout;
import io.valkyrja.forseti.manifest.Manifest;
import io.valkyrja.forseti.outcome.data.Outcome;
import io.valkyrja.forseti.vector.VectorParity;
import io.valkyrja.tests.fixtures.forseti.GitRepositoryFixture;
import io.valkyrja.tests.fixtures.forseti.HarnessVectorFixture;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

final class PinnedRevisionTest {

    private static final String VECTORS = "component/sample/vectors/";

    @TempDir Path directory;

    private String pin = "a".repeat(40);

    static Stream<Arguments> provideCases() {
        return HarnessVectorFixture.provide("pinned-revision");
    }

    @ParameterizedTest
    @MethodSource("provideCases")
    void vector(Map<String, Object> input, Map<String, Object> expect) throws IOException {
        Checkout checkout = build((String) input.get("state"));
        Path manifest =
                Files.writeString(
                        directory.resolve("parity.json"),
                        "{\"vectors\": \"" + pin + "\", \"components\": []}");
        String variable = (boolean) input.get("continuousIntegration") ? "true" : "";
        Outcome outcome =
                new VectorParity(checkout, new Manifest(manifest), Map.of("CI", variable))
                        .pinnedRevision();

        assertEquals(expect.get("status"), outcome.status().getValue(), outcome.message());

        for (Object text : (List<?>) expect.get("messageContains")) {
            assertTrue(outcome.message().contains((String) text), outcome.message());
        }
    }

    /** Build the repository of a state, and keep the revision to pin. */
    private Checkout build(String state) throws IOException {
        GitRepositoryFixture repository = new GitRepositoryFixture(directory);
        Path root = repository.root();
        Map<String, String> environment = new HashMap<>(repository.getEnvironment());

        repository.copyTo(state.equals("inside-another-repository") ? "copy" : ".");

        if (state.equals("plain-copy")) {
            return new Checkout(root, environment);
        }

        repository.initialize();

        if (state.equals("no-commit")) {
            return new Checkout(root, environment);
        }

        pin = repository.commit();

        switch (state) {
            case "at-the-pin" -> {}
            case "at-another-revision" -> repository.commit();
            case "changed-vector" ->
                    Files.writeString(root.resolve(VECTORS + "greeter.greet.json"), "{}");
            case "new-vector" ->
                    Files.writeString(root.resolve(VECTORS + "greeter.leave.json"), "{}");
            case "new-directory" -> {
                Path vectors = root.resolve("component/added/vectors");

                Files.createDirectories(vectors);
                Files.writeString(vectors.resolve("greeter.greet.json"), "{}");
            }
            case "changed-elsewhere" -> Files.writeString(root.resolve("NOTES.md"), "Notes");
            case "broken-index" -> Files.writeString(root.resolve(".git/index"), "broken");
            case "inside-another-repository" -> {
                return new Checkout(root.resolve("copy"), environment);
            }
            case "git-variable-names-another-repository" ->
                    environment.put("GIT_DIR", createOtherRepository());
            case "through-a-symbolic-link" -> {
                return new Checkout(
                        Files.createSymbolicLink(directory.resolve("link"), root), environment);
            }
            default -> throw new IllegalArgumentException("Unknown state `" + state + "`");
        }

        return new Checkout(root, environment);
    }

    /** Create a repository at another revision, and get the path of its git directory. */
    private String createOtherRepository() throws IOException {
        GitRepositoryFixture other =
                new GitRepositoryFixture(directory.resolve("other")).copyTo(".");

        other.initialize();
        other.commit();

        return other.root().resolve(".git").toString();
    }
}
