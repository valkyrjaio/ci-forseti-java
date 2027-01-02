/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.vector.factory;

import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.vector.VectorInput;
import io.valkyrja.forseti.vector.data.VectorStep;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.jspecify.annotations.Nullable;

public final class VectorStepFactory {

    private static final List<String> KEYS = List.of("call", "args", "on", "catches");

    private VectorStepFactory() {}

    /**
     * Create the steps of an input.
     *
     * @param on The object of a step that names none
     */
    public static List<VectorStep> fromInput(@Nullable Object steps, @Nullable String on) {
        List<@Nullable Object> list = VectorInput.list(steps);

        return IntStream.range(0, list.size())
                .mapToObj(index -> fromStep(list.get(index), index, on))
                .toList();
    }

    private static VectorStep fromStep(@Nullable Object value, int index, @Nullable String on) {
        Map<String, @Nullable Object> step = VectorInput.map(value);

        for (String key : step.keySet()) {
            if (!KEYS.contains(key)) {
                throw new VectorDefectException(
                        "Step " + index + " holds the unknown key `" + key + "`");
            }
        }

        String call = VectorInput.optional(step.get("call"), VectorInput::string);
        List<@Nullable Object> args = VectorInput.optional(step.get("args"), VectorInput::list);
        String object = VectorInput.optional(step.get("on"), VectorInput::string);
        Boolean catches = VectorInput.optional(step.get("catches"), VectorInput::bool);

        if (call == null) {
            throw new VectorDefectException("Step " + index + " has no `call`");
        }

        return new VectorStep(
                call,
                args == null ? List.of() : args,
                object == null ? on : object,
                Boolean.TRUE.equals(catches));
    }
}
