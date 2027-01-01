/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.jspecify.annotations.Nullable;

public final class ValueText {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ValueText() {}

    /** Write a value of a JSON file as the text that a message shows. */
    public static String fromValue(@Nullable Object value) {
        return MAPPER.valueToTree(sortKeys(value)).toString();
    }

    /** Put the keys of each map in the order of their code points. */
    private static @Nullable Object sortKeys(@Nullable Object value) {
        if (value instanceof List<?> list) {
            List<@Nullable Object> sorted = new ArrayList<>();

            for (Object item : list) {
                sorted.add(sortKeys(item));
            }

            return sorted;
        }

        if (!(value instanceof Map<?, ?> map)) {
            return value;
        }

        // The natural order of a string compares UTF-16 units, and a surrogate sorts before U+E000.
        Map<String, @Nullable Object> sorted =
                new TreeMap<>(
                        (first, second) ->
                                Arrays.compare(
                                        first.codePoints().toArray(),
                                        second.codePoints().toArray()));

        map.forEach((key, item) -> sorted.put(String.valueOf(key), sortKeys(item)));

        return sorted;
    }
}
