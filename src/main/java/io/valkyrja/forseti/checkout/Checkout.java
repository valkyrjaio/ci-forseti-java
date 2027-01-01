/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.checkout;

import io.valkyrja.forseti.support.CodePointOrder;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.throwable.exception.VectorFailureException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

public record Checkout(Path path, Map<String, String> environment) {

    public static final String PATH_VARIABLE = "VALKYRJA_VECTORS_PATH";

    /** The two letters and the space before the path of a change, and the NUL after it. */
    private static final Pattern CHANGE = Pattern.compile(".{3}([^\\x00]+)\\x00", Pattern.DOTALL);

    public Checkout {
        environment = Map.copyOf(environment);
    }

    public Checkout(Path path) {
        this(path, System.getenv());
    }

    /** Create a checkout from the path that the environment of the process holds. */
    public static Checkout fromEnvironment() {
        return fromEnvironment(System.getenv());
    }

    /** Create a checkout from the path that an environment holds. */
    public static Checkout fromEnvironment(Map<String, String> environment) {
        String path = environment.getOrDefault(PATH_VARIABLE, "");

        if (path.isEmpty() || !Files.isDirectory(Path.of(path, "component"))) {
            throw new VectorDefectException(
                    "Set "
                            + PATH_VARIABLE
                            + " to the absolute path of a checkout of Forseti at the pinned"
                            + " revision");
        }

        return new Checkout(Path.of(path), environment);
    }

    /** Get the revision, or null when the path is not a git checkout of its own. */
    public @Nullable String getRevision() {
        String failure = "Git cannot read the revision of the Forseti checkout";

        try {
            GitResult topLevel = runGit("rev-parse", "--show-toplevel");

            // Git also answers inside a directory of another repository, and then names that one.
            if (topLevel.code() != 0
                    || !Files.isSameFile(Path.of(topLevel.output().stripTrailing()), path)) {
                return null;
            }

            GitResult revision = runGit("rev-parse", "--verify", "HEAD");

            if (revision.code() != 0) {
                throw new VectorFailureException(failure);
            }

            return revision.output().stripTrailing();
        } catch (IOException exception) {
            throw new VectorFailureException(failure, exception);
        }
    }

    /** Get the path of each local change, in order. */
    public List<String> getChanges() {
        String failure = "Git cannot read the changes of the Forseti checkout";

        try {
            GitResult status =
                    runGit(
                            "--no-optional-locks",
                            "status",
                            "--porcelain",
                            "-z",
                            "--no-renames",
                            "--untracked-files=all");

            if (status.code() != 0) {
                throw new VectorFailureException(failure);
            }

            return CHANGE.matcher(status.output())
                    .results()
                    .map(change -> change.group(1))
                    .sorted(CodePointOrder::compare)
                    .toList();
        } catch (IOException exception) {
            throw new VectorFailureException(failure, exception);
        }
    }

    @Override
    public String toString() {
        // The environment can hold secrets, and a failed assertion prints this text.
        return "Checkout[path=" + path + "]";
    }

    private GitResult runGit(String... arguments) throws IOException {
        List<String> command = new ArrayList<>(List.of("git", "-C", path.toString()));
        command.addAll(List.of(arguments));

        ProcessBuilder builder =
                new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD);
        builder.environment().clear();
        builder.environment().putAll(environment);
        // A git hook exports GIT_DIR, and git then reads the repository of the hook.
        builder.environment().keySet().removeIf(name -> name.startsWith("GIT_"));

        Process process = builder.start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        return new GitResult(process.onExit().join().exitValue(), output);
    }

    private record GitResult(int code, String output) {}
}
