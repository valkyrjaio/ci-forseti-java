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
import static org.junit.jupiter.api.Assertions.fail;

import io.valkyrja.forseti.outcome.data.Outcome;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.vector.CodeTrees;
import io.valkyrja.forseti.vector.VectorRunner;
import io.valkyrja.tests.fixtures.forseti.DoubleExceptionFixture;
import io.valkyrja.tests.fixtures.forseti.HarnessVectorFixture;
import io.valkyrja.tests.fixtures.forseti.SampleFixture;
import io.valkyrja.tests.fixtures.forseti.source.SampleErrorFixture;
import io.valkyrja.tests.fixtures.forseti.source.SampleParentExceptionFixture;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

final class RunCaseTest {

    private static final String TESTS = "io.valkyrja.tests.functional";

    private record ResultObject(@Nullable Object value) {}

    static Stream<Arguments> provideCases() {
        return HarnessVectorFixture.provide("run-case").filter(RunCaseTest::isForExceptions);
    }

    @ParameterizedTest
    @MethodSource("provideCases")
    void vector(Map<String, Object> input, Map<String, Object> expect) {
        Map<?, ?> script = (Map<?, ?>) input.get("consumer");
        Outcome outcome =
                SampleFixture.getRunner(getTrees((String) input.getOrDefault("trees", "two")))
                        .check(SampleFixture.getCase(input), value -> consume(script, value));

        assertEquals(expect.get("status"), outcome.status().getValue(), outcome.message());

        for (Object text : (List<?>) expect.get("messageContains")) {
            assertTrue(outcome.message().contains((String) text), outcome.message());
        }
    }

    private static boolean isForExceptions(Arguments arguments) {
        Map<?, ?> input = (Map<?, ?>) ((Named<?>) arguments.get()[0]).getPayload();

        return !"returned-errors".equals(input.get("requires"));
    }

    private static CodeTrees getTrees(String trees) {
        return switch (trees) {
            case "two" -> new CodeTrees(SampleFixture.SOURCE, List.of(TESTS));
            case "one" -> new CodeTrees(TESTS, List.of(TESTS));
            case "none" ->
                    new CodeTrees(
                            "com.fasterxml.jackson.core",
                            List.of("com.fasterxml.jackson.databind"));
            default -> throw new IllegalArgumentException("Unknown trees `" + trees + "`");
        };
    }

    private static @Nullable Object consume(Map<?, ?> script, @Nullable Object input) {
        Map<Object, Object> keys = new HashMap<>(script);
        String message = (String) keys.remove("message");
        Map.Entry<?, ?> entry = keys.entrySet().iterator().next();
        String key = (String) entry.getKey();
        Object value = entry.getValue();
        String text = String.valueOf(value);

        return switch (key) {
            case "returns" -> value;
            case "returnsInput" -> input;
            case "returnsDecimal" -> ((Number) value).doubleValue();
            case "returnsIntegerKeys" -> getIntegerKeys((Map<?, ?>) value);
            case "returnsAnyOrder" -> VectorRunner.anyOrder(value);
            case "returnsAnyOrderIn" -> Map.of("list", VectorRunner.anyOrder(value));
            case "returnsObject" -> new ResultObject(value);
            case "throws" -> throw SampleFixture.getThrowable(text, message, null);
            case "throwsDouble" -> throw new DoubleExceptionFixture(null, null);
            case "nativeErrorIn" -> throw getNativeError(text);
            case "assertionFails" -> fail("The assertion failed");
            case "defect" -> throw new VectorDefectException(text);
            case "unsupported" -> throw VectorRunner.unsupported(text);
            case "wrapsDefect" -> throw wrap(new VectorDefectException(text));
            case "wrapsNativeErrorIn" -> throw wrap(getNativeError(text));
            case "wrapsUnsupported" -> throw wrap(VectorRunner.unsupported(text));
            default -> throw new IllegalArgumentException("Unknown consumer `" + key + "`");
        };
    }

    private static Map<Integer, Object> getIntegerKeys(Map<?, ?> map) {
        Map<Integer, Object> result = new HashMap<>();

        map.forEach((key, value) -> result.put(Integer.valueOf((String) key), value));

        return result;
    }

    private static SampleParentExceptionFixture wrap(Throwable cause) {
        return SampleFixture.getThrowable("SampleFirstException", null, cause);
    }

    private static IllegalStateException getNativeError(String tree) {
        return switch (tree) {
            case "test" -> new IllegalStateException("The test failed");
            case "source" -> SampleErrorFixture.getException();
            default -> throw new IllegalArgumentException("Unknown tree `" + tree + "`");
        };
    }
}
