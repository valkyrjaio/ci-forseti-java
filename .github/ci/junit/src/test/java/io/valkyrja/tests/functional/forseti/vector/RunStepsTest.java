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

import io.valkyrja.forseti.outcome.data.Outcome;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.vector.CodeTrees;
import io.valkyrja.forseti.vector.VectorInput;
import io.valkyrja.forseti.vector.VectorRunner;
import io.valkyrja.forseti.vector.data.VectorStep;
import io.valkyrja.tests.fixtures.forseti.HarnessVectorFixture;
import io.valkyrja.tests.fixtures.forseti.SampleFixture;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

final class RunStepsTest {

    private final VectorRunner runner =
            SampleFixture.getRunner(
                    new CodeTrees(SampleFixture.SOURCE, List.of("io.valkyrja.tests.functional")));

    private final Map<String, Long> totals = new HashMap<>();

    private final Map<String, LabeledObject> objects = new HashMap<>();

    private static final class LabeledObject {

        private final String label;

        private LabeledObject(String label) {
            this.label = label;
        }
    }

    static Stream<Arguments> provideCases() {
        return HarnessVectorFixture.provide("run-steps");
    }

    @ParameterizedTest
    @MethodSource("provideCases")
    void vector(Map<String, Object> input, Map<String, Object> expect) {
        Outcome outcome =
                runner.check(
                        SampleFixture.getCase(input),
                        value ->
                                runner.runSteps(
                                        VectorInput.map(value).get("steps"),
                                        this::call,
                                        RunStepsTest::project));

        assertEquals(expect.get("status"), outcome.status().getValue(), outcome.message());

        for (Object text : (List<?>) expect.get("messageContains")) {
            assertTrue(outcome.message().contains((String) text), outcome.message());
        }
    }

    private @Nullable Object call(VectorStep step) throws Exception {
        return call(step, step.on());
    }

    private @Nullable Object call(VectorStep step, String on) throws Exception {
        switch (step.call()) {
            case "add" -> totals.merge(on, VectorInput.integer(step.getArgument(0)), Long::sum);
            case "total" -> {
                return totals.getOrDefault(on, 0L);
            }
            case "object" -> {
                return objects.computeIfAbsent(getText(step), LabeledObject::new);
            }
            case "newObject" -> {
                return new LabeledObject(getText(step));
            }
            case "throw" -> throw SampleFixture.getThrowable(getText(step), null, null);
            case "nativeError" -> throw new IllegalStateException("The test failed");
            case "rejected" -> {
                return null;
            }
            case "unsupported" -> throw VectorRunner.unsupported("no greeter");
            case "nested" ->
                    runner.runNestedSteps(
                            step.getArgument(0),
                            nested -> call(nested, nested.on() == null ? on : nested.on()));
            default ->
                    throw new VectorDefectException("The test maps no call `" + step.call() + "`");
        }

        return null;
    }

    private static @Nullable Object project(VectorStep step, @Nullable Object result) {
        if (step.call().equals("rejected")) {
            throw SampleFixture.getThrowable(getText(step), null, null);
        }

        return result instanceof LabeledObject object ? object.label : result;
    }

    private static String getText(VectorStep step) {
        return VectorInput.string(step.getArgument(0));
    }
}
