/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.manifest;

import io.valkyrja.forseti.support.JsonFile;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

public final class Manifest {

    private static final Set<String> KEYS =
            Set.of("vectors", "components", "adapters", "unbuiltProviders");

    private static final Pattern REVISION = Pattern.compile("[0-9a-f]{40}");

    private final Path path;

    private @Nullable Data data = null;

    /**
     * @param path The path of parity.json
     */
    public Manifest(Path path) {
        this.path = path;
    }

    /** Get the Forseti revision that the manifest pins. */
    public String getPinnedRevision() {
        return getData().vectors();
    }

    /** Get the components that the manifest declares. */
    public List<String> getDeclaredComponents() {
        return getData().components();
    }

    /** Get the adapters that the manifest declares for a component. */
    public List<String> getDeclaredAdapters(String component) {
        return getData().adapters().getOrDefault(component, List.of());
    }

    /** Get the components for which the manifest declares adapters. */
    public Set<String> getComponentsWithAdapters() {
        return getData().adapters().keySet();
    }

    /** Get the providers that the manifest lists as not built. */
    public List<String> getUnbuiltProviders() {
        return getData().unbuiltProviders();
    }

    private Data getData() {
        Data read = data;

        if (read == null) {
            read = read();
            data = read;
        }

        return read;
    }

    private Data read() {
        Map<String, @Nullable Object> map = JsonFile.readMap(path);

        for (String key : map.keySet()) {
            if (!KEYS.contains(key)) {
                throw getInvalidException("it holds the unknown key `" + key + "`");
            }
        }

        return new Data(
                getRevision(map.get("vectors")),
                getNames(map.get("components"), "`components` must be a list of names"),
                getAdapters(map.getOrDefault("adapters", Map.of())),
                getNames(
                        map.getOrDefault("unbuiltProviders", List.of()),
                        "`unbuiltProviders` must be a list of names"));
    }

    private static String getRevision(@Nullable Object value) {
        if (!(value instanceof String revision) || !REVISION.matcher(revision).matches()) {
            throw getInvalidException("`vectors` must be a full commit SHA");
        }

        return revision;
    }

    private static Map<String, List<String>> getAdapters(@Nullable Object value) {
        String reason = "`adapters` must map each component to a list of names";

        Map<String, List<String>> adapters = new LinkedHashMap<>();

        if (value instanceof Map<?, ?> map) {
            map.forEach(
                    (component, names) ->
                            adapters.put(String.valueOf(component), getNames(names, reason)));
        } else if (!List.of().equals(value)) {
            // Some languages have one type for an empty list and an empty map.
            throw getInvalidException(reason);
        }

        return Collections.unmodifiableMap(adapters);
    }

    private static List<String> getNames(@Nullable Object value, String reason) {
        // Some languages have one type for an empty list and an empty map.
        if (Map.of().equals(value)) {
            return List.of();
        }

        if (!(value instanceof List<?> list) || !list.stream().allMatch(String.class::isInstance)) {
            throw getInvalidException(reason);
        }

        return list.stream().map(String.class::cast).toList();
    }

    private static VectorDefectException getInvalidException(String reason) {
        return new VectorDefectException("parity.json is not valid: " + reason);
    }

    private record Data(
            String vectors,
            List<String> components,
            Map<String, List<String>> adapters,
            List<String> unbuiltProviders) {}
}
