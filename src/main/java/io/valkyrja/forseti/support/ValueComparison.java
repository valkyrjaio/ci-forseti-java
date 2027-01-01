/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.support;

import io.valkyrja.forseti.vector.data.AnyOrderList;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

public final class ValueComparison {

    private ValueComparison() {}

    /** Check that a result has the value that a case expects. */
    public static boolean isEqual(@Nullable Object expected, @Nullable Object actual) {
        // An empty map and an empty list are equal.
        if (isEmpty(expected)) {
            return isEmpty(actual);
        }

        if (expected instanceof List<?> list) {
            if (actual instanceof AnyOrderList marked) {
                return isEqualInAnyOrder(list, marked.elements());
            }

            return actual instanceof List<?> other && isEqualList(list, other);
        }

        if (expected instanceof Map<?, ?> map) {
            return actual instanceof Map<?, ?> other
                    && isEqualMap(getTextKeys(map), getTextKeys(other));
        }

        if (expected instanceof Number number) {
            return actual instanceof Number other && isEqualNumber(number, other);
        }

        return Objects.equals(expected, actual);
    }

    /** Drop each key of a result that the expected map does not list, in each map inside a map. */
    public static @Nullable Object getSubset(@Nullable Object expected, @Nullable Object actual) {
        // A list and an empty map compare in full.
        if (!(expected instanceof Map<?, ?> map)
                || map.isEmpty()
                || !(actual instanceof Map<?, ?> other)) {
            return actual;
        }

        Map<String, @Nullable Object> listed = getTextKeys(map);
        Map<String, @Nullable Object> subset = getTextKeys(other);

        subset.keySet().retainAll(listed.keySet());
        subset.replaceAll((key, value) -> getSubset(listed.get(key), value));

        return subset;
    }

    private static boolean isEmpty(@Nullable Object value) {
        return (value instanceof List<?> list && list.isEmpty())
                || (value instanceof Map<?, ?> map && map.isEmpty())
                || (value instanceof AnyOrderList marked && marked.elements().isEmpty());
    }

    private static boolean isEqualList(List<?> expected, List<?> actual) {
        if (expected.size() != actual.size()) {
            return false;
        }

        Iterator<?> others = actual.iterator();

        return expected.stream().allMatch(element -> isEqual(element, others.next()));
    }

    /**
     * Check that a list holds each expected element as often as the expected list does.
     *
     * <p>Each expected element takes the first equal one, so a projection marks each list inside a
     * marked list, or none.
     */
    private static boolean isEqualInAnyOrder(List<?> expected, List<?> actual) {
        List<@Nullable Object> others = new ArrayList<>(actual);

        for (Object element : expected) {
            Iterator<@Nullable Object> candidates = others.iterator();
            boolean found = false;

            while (!found && candidates.hasNext()) {
                found = isEqual(element, candidates.next());
            }

            if (!found) {
                return false;
            }

            candidates.remove();
        }

        return others.isEmpty();
    }

    private static boolean isEqualMap(
            Map<String, @Nullable Object> expected, Map<String, @Nullable Object> actual) {
        return expected.keySet().equals(actual.keySet())
                && expected.entrySet().stream()
                        .allMatch(entry -> isEqual(entry.getValue(), actual.get(entry.getKey())));
    }

    private static boolean isEqualNumber(Number expected, Number actual) {
        BigDecimal value = DecimalValue.fromNumber(expected);
        BigDecimal other = DecimalValue.fromNumber(actual);

        return value != null && other != null && value.compareTo(other) == 0;
    }

    /** Copy a map with each key as its text. */
    private static Map<String, @Nullable Object> getTextKeys(Map<?, ?> map) {
        Map<String, @Nullable Object> result = new LinkedHashMap<>();

        map.forEach((key, value) -> result.put(String.valueOf(key), value));

        return result;
    }
}
