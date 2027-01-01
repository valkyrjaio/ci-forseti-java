/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.vector;

import io.valkyrja.forseti.support.ValueText;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

public final class VectorInput {

    private VectorInput() {}

    /** Read a map. */
    public static Map<String, @Nullable Object> map(@Nullable Object value) {
        Map<String, @Nullable Object> result = new LinkedHashMap<>();

        if (value instanceof Map<?, ?> map) {
            map.forEach((key, item) -> result.put(String.valueOf(key), item));

            return result;
        }

        // A language with one empty value for both cannot tell them apart, so each port accepts it.
        if (value instanceof List<?> list && list.isEmpty()) {
            return result;
        }

        throw getDefect("a map", value);
    }

    /** Read a list. */
    public static List<@Nullable Object> list(@Nullable Object value) {
        if (value instanceof List<?> list) {
            return new ArrayList<>(list);
        }

        if (value instanceof Map<?, ?> map && map.isEmpty()) {
            return new ArrayList<>();
        }

        throw getDefect("a list", value);
    }

    /** Read a string. */
    public static String string(@Nullable Object value) {
        if (value instanceof String string) {
            return string;
        }

        throw getDefect("a string", value);
    }

    /** Read a whole number. */
    @SuppressWarnings("java:S2111")
    public static long integer(@Nullable Object value) {
        if (value instanceof Number number) {
            try {
                // BigDecimal.valueOf reads the text of a double, which is a rounded value.
                BigDecimal decimal =
                        number instanceof Double || number instanceof Float
                                ? new BigDecimal(number.doubleValue())
                                : new BigDecimal(number.toString());

                return decimal.longValueExact();
            } catch (ArithmeticException | NumberFormatException exception) {
                throw getDefect("an integer", value);
            }
        }

        throw getDefect("an integer", value);
    }

    /** Read a number. */
    public static Number number(@Nullable Object value) {
        if (value instanceof Number number) {
            return number;
        }

        throw getDefect("a number", value);
    }

    /** Read a boolean. */
    public static boolean bool(@Nullable Object value) {
        if (value instanceof Boolean bool) {
            return bool;
        }

        throw getDefect("a boolean", value);
    }

    /**
     * Read a name, and get the value that the test maps to it.
     *
     * @param names The value of each canonical name
     */
    public static <T extends @Nullable Object> T name(
            @Nullable Object value, Map<String, T> names) {
        String name = string(value);

        if (!names.containsKey(name)) {
            throw new VectorDefectException("The test maps nothing to the name `" + name + "`");
        }

        return names.get(name);
    }

    /**
     * Read a value that can be null.
     *
     * @param read Reads a value that is not null
     */
    public static <T extends @Nullable Object> @Nullable T optional(
            @Nullable Object value, Function<Object, T> read) {
        return value == null ? null : read.apply(value);
    }

    /**
     * Get the throwable for a value of another type.
     *
     * @param type The type that the test reads
     */
    private static VectorDefectException getDefect(String type, @Nullable Object value) {
        return new VectorDefectException(
                "The test reads " + type + ", and the vector holds " + ValueText.fromValue(value));
    }
}
