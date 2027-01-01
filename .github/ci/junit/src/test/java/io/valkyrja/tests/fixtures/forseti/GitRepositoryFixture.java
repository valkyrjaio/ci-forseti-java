/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.forseti;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * A git repository with a copy of a valid checkout that a test changes.
 *
 * @param home The directory that holds the repository, and the home directory of git
 */
public record GitRepositoryFixture(Path home) {

    /** Copy a valid checkout to a directory, relative to the root of the repository. */
    public GitRepositoryFixture copyTo(String directory) throws IOException {
        Path source = HarnessVectorFixture.getPath("checkouts/valid");
        Path target = root().resolve(directory).normalize();

        Files.createDirectories(target);

        try (Stream<Path> paths = Files.walk(source)) {
            for (Path path : paths.skip(1).toList()) {
                Files.copy(path, target.resolve(source.relativize(path).toString()));
            }
        }

        return this;
    }

    /** Get the root of the repository. */
    public Path root() {
        return home.resolve("repository");
    }

    /** Get an environment with which git reads no configuration of the user. */
    public Map<String, String> getEnvironment() {
        return Map.of("PATH", System.getenv("PATH"), "HOME", home.toString());
    }

    /** Make the root a repository. */
    public void initialize() {
        git("init", "--quiet");
    }

    /** Stage every file. */
    public void stage() {
        git("add", "--all");
    }

    /** Commit every file, and get the revision. */
    public String commit() {
        stage();
        git(
                "-c",
                "user.name=Forseti",
                "-c",
                "user.email=forseti@example.com",
                "commit",
                "--quiet",
                "--allow-empty",
                "-m",
                "Add the vectors of " + home.getFileName());

        return git("rev-parse", "HEAD").strip();
    }

    private String git(String... arguments) {
        List<String> command = new ArrayList<>(List.of("git", "-C", root().toString()));
        command.addAll(List.of(arguments));

        ProcessBuilder builder = new ProcessBuilder(command).redirectErrorStream(true);
        builder.environment().clear();
        builder.environment().putAll(getEnvironment());
        builder.environment().put("GIT_CONFIG_NOSYSTEM", "1");

        try {
            Process process = builder.start();
            String output =
                    new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

            if (process.onExit().join().exitValue() != 0) {
                throw new IllegalStateException("`" + command + "` failed: " + output);
            }

            return output;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
