/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.forseti;

import io.valkyrja.forseti.vector.CodeTrees;
import io.valkyrja.forseti.vector.VectorRunner;
import io.valkyrja.forseti.vector.data.VectorCase;
import io.valkyrja.forseti.vector.enum_.Comparison;
import io.valkyrja.tests.fixtures.forseti.source.SampleFirstExceptionFixture;
import io.valkyrja.tests.fixtures.forseti.source.SampleParentExceptionFixture;
import io.valkyrja.tests.fixtures.forseti.source.SampleSecondExceptionFixture;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** Builds the case, the runner and the throwables that a vector of the harness describes. */
public final class SampleFixture {

    public static final String SOURCE = "io.valkyrja.tests.fixtures.forseti.source";

    private SampleFixture() {}

    /** Get the case of a vector of the harness. */
    public static VectorCase getCase(Map<String, Object> input) {
        Map<?, ?> row = (Map<?, ?>) input.get("case");
        String compare = (String) input.getOrDefault("compare", "exact");

        return new VectorCase(
                "sample-case",
                "sample",
                row.get("input"),
                row.get("expect"),
                (String) row.get("throws"),
                row.containsKey("fails"),
                (String) row.get("message"),
                Comparison.valueOf(compare.toUpperCase(Locale.ROOT)),
                (boolean) input.get("declared"));
    }

    /** Get a runner that knows a fixture by its name without the suffix. */
    public static VectorRunner getRunner(CodeTrees trees) {
        return new VectorRunner(
                trees,
                throwable ->
                        List.of(throwable.getClass().getSimpleName().replaceAll("Fixture$", "")));
    }

    /** Get the sample throwable with a shared name. */
    public static SampleParentExceptionFixture getThrowable(
            String name, @Nullable String message, @Nullable Throwable cause) {
        return switch (name) {
            case "SampleFirstException" -> new SampleFirstExceptionFixture(message, cause);
            case "SampleSecondException" -> new SampleSecondExceptionFixture(message, cause);
            default -> throw new IllegalArgumentException("Unknown throwable `" + name + "`");
        };
    }
}
