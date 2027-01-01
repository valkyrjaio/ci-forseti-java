/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

public final class JsonFile {

    private static final ObjectMapper MAPPER =
            new ObjectMapper().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    private JsonFile() {}

    /** Read a file that holds one JSON map. */
    public static Map<String, @Nullable Object> readMap(Path path) {
        if (!(read(path) instanceof Map<?, ?> map)) {
            throw new VectorDefectException("Cannot read `" + path + "`: it holds no map");
        }

        Map<String, @Nullable Object> result = new LinkedHashMap<>();

        map.forEach((key, value) -> result.put(String.valueOf(key), value));

        return result;
    }

    private static @Nullable Object read(Path path) {
        try {
            return MAPPER.readValue(Files.readString(path), Object.class);
        } catch (JsonProcessingException exception) {
            throw new VectorDefectException(
                    "Cannot read `" + path + "`: " + exception.getOriginalMessage(), exception);
        } catch (IOException exception) {
            throw new VectorDefectException(
                    "Cannot read `" + path + "`: it is not a readable file", exception);
        }
    }
}
