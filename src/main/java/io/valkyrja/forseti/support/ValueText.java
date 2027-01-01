/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.valkyrja.forseti.vector.data.AnyOrderList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

public final class ValueText {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ValueText() {}

    /** Write a value as the text that a message shows. */
    public static String fromValue(@Nullable Object value) {
        if (value instanceof AnyOrderList list) {
            return fromList(list.elements());
        }

        if (value instanceof List<?> list) {
            return fromList(list);
        }

        if (value instanceof Map<?, ?> map) {
            return fromMap(map);
        }

        if (value == null
                || value instanceof String
                || value instanceof Boolean
                || (value instanceof Number number && DecimalValue.fromNumber(number) != null)) {
            return MAPPER.valueToTree(value).toString();
        }

        return "<" + value.getClass().getTypeName() + ">";
    }

    private static String fromList(List<?> list) {
        return list.stream().map(ValueText::fromValue).collect(Collectors.joining(",", "[", "]"));
    }

    /** Write a map with its keys in the order of their code points. */
    private static String fromMap(Map<?, ?> map) {
        Map<String, String> entries = new TreeMap<>(CodePointOrder::compare);

        map.forEach((key, value) -> entries.put(String.valueOf(key), fromValue(value)));

        return entries.entrySet().stream()
                .map(entry -> fromValue(entry.getKey()) + ":" + entry.getValue())
                .collect(Collectors.joining(",", "{", "}"));
    }
}
