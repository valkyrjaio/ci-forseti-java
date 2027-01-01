/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.vector.factory;

import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.vector.data.VectorCase;
import io.valkyrja.forseti.vector.data.VectorFile;
import io.valkyrja.forseti.vector.enum_.Comparison;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

public final class VectorFileFactory {

    private static final Set<String> FILE_KEYS =
            Set.of("operation", "returns", "compare", "adapter", "cases");

    private static final Set<String> CASE_KEYS =
            Set.of("id", "input", "expect", "throws", "message", "fails");

    private static final List<String> OUTCOME_KEYS = List.of("expect", "throws", "fails");

    private VectorFileFactory() {}

    /**
     * Create a vector file from its decoded map.
     *
     * @param declared Whether the manifest declares the component of the operation
     */
    public static VectorFile fromMap(
            String operation, Map<String, @Nullable Object> map, boolean declared) {
        for (String key : map.keySet()) {
            if (!FILE_KEYS.contains(key)) {
                throw getInvalidException(operation, "it holds the unknown key `" + key + "`");
            }
        }

        if (!operation.equals(map.get("operation"))) {
            String named = map.get("operation") instanceof String name ? name : "";

            throw getInvalidException(operation, "it names the operation `" + named + "`");
        }

        Comparison compare = getCompare(operation, map);
        String adapter = getAdapter(operation, map);

        return new VectorFile(adapter, getCases(operation, map.get("cases"), compare, declared));
    }

    private static Comparison getCompare(String operation, Map<String, @Nullable Object> map) {
        if (!map.containsKey("compare")) {
            return Comparison.EXACT;
        }

        if (!Comparison.SUBSET.getValue().equals(map.get("compare"))) {
            throw getInvalidException(operation, "`compare` must be `subset`");
        }

        return Comparison.SUBSET;
    }

    private static @Nullable String getAdapter(
            String operation, Map<String, @Nullable Object> map) {
        if (!map.containsKey("adapter")) {
            return null;
        }

        if (!(map.get("adapter") instanceof String adapter)) {
            throw getInvalidException(operation, "`adapter` must be a string");
        }

        return adapter;
    }

    private static List<VectorCase> getCases(
            String operation, @Nullable Object cases, Comparison compare, boolean declared) {
        if (!(cases instanceof List<?> list) || list.isEmpty()) {
            throw getInvalidException(operation, "it holds no cases");
        }

        List<VectorCase> created = new ArrayList<>();
        Set<String> ids = new HashSet<>();

        for (int index = 0; index < list.size(); index++) {
            if (!(list.get(index) instanceof Map<?, ?> map)
                    || !(map.get("id") instanceof String id)
                    || id.isEmpty()) {
                throw getInvalidException(operation, "case " + index + " has no id");
            }

            if (!ids.add(id)) {
                throw getInvalidException(operation, "the id `" + id + "` appears twice");
            }

            validateCase(operation, id, map);
            created.add(createCase(operation, id, map, compare, declared));
        }

        return created;
    }

    private static VectorCase createCase(
            String operation, String id, Map<?, ?> map, Comparison compare, boolean declared) {
        return new VectorCase(
                id,
                operation.split("\\.", 2)[0],
                map.get("input"),
                map.get("expect"),
                (String) map.get("throws"),
                map.containsKey("fails"),
                (String) map.get("message"),
                compare,
                declared);
    }

    private static void validateCase(String operation, String id, Map<?, ?> map) {
        for (Object key : map.keySet()) {
            if (!CASE_KEYS.contains(key)) {
                throw getInvalidException(
                        operation, "the case `" + id + "` holds the unknown key `" + key + "`");
            }
        }

        if (OUTCOME_KEYS.stream().filter(map::containsKey).count() != 1) {
            throw getInvalidException(
                    operation,
                    "the case `" + id + "` must hold one of `expect`, `throws` and `fails`");
        }

        if (map.containsKey("throws") && !(map.get("throws") instanceof String)) {
            throw getInvalidException(
                    operation, "`throws` of the case `" + id + "` must be a string");
        }

        if (map.containsKey("message")
                && !(map.get("message") instanceof String && map.containsKey("throws"))) {
            throw getInvalidException(
                    operation,
                    "`message` of the case `" + id + "` must be a string beside `throws`");
        }

        if (map.containsKey("fails") && !Boolean.TRUE.equals(map.get("fails"))) {
            throw getInvalidException(operation, "`fails` of the case `" + id + "` must be `true`");
        }
    }

    private static VectorDefectException getInvalidException(String operation, String reason) {
        return new VectorDefectException(
                "The vector file of the operation `" + operation + "` is not valid: " + reason);
    }
}
