/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.vector;

import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import java.util.List;
import java.util.Optional;

public final class CodeTrees {

    private static final List<String> HARNESS = List.of("io.valkyrja.forseti.");

    private final List<String> source;

    private final List<String> tests;

    /**
     * @param source The package that holds the code under test
     * @param tests The packages that hold the tests
     */
    public CodeTrees(String source, List<String> tests) {
        this.source = getPrefixes(List.of(source));
        this.tests = getPrefixes(tests);
    }

    /** Check whether the tests raised a throwable, or get nothing when no frame is in a tree. */
    public Optional<Boolean> isRaisedByTests(Throwable throwable) {
        for (StackTraceElement frame : throwable.getStackTrace()) {
            String name = frame.getClassName();

            if (isIn(name, HARNESS)) {
                continue;
            }

            if (isIn(name, tests)) {
                return Optional.of(true);
            }

            if (isIn(name, source)) {
                return Optional.of(false);
            }
        }

        return Optional.empty();
    }

    private static List<String> getPrefixes(List<String> packages) {
        return packages.stream().map(CodeTrees::getPrefix).toList();
    }

    private static String getPrefix(String name) {
        // A wrong package could turn a defect of the test into a result of the port.
        if (name.endsWith(".")
                || name.contains("/")
                || CodeTrees.class.getResource("/" + name.replace('.', '/')) == null) {
            throw new VectorDefectException("Cannot find the package `" + name + "`");
        }

        return name + ".";
    }

    private static boolean isIn(String name, List<String> prefixes) {
        return prefixes.stream().anyMatch(name::startsWith);
    }
}
