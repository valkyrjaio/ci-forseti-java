/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.vector;

import io.valkyrja.forseti.checkout.Checkout;
import io.valkyrja.forseti.manifest.Manifest;
import io.valkyrja.forseti.support.CodePointOrder;
import io.valkyrja.forseti.support.DirectoryNames;
import io.valkyrja.forseti.support.JsonFile;
import io.valkyrja.forseti.support.TemporaryCopy;
import io.valkyrja.forseti.support.ValueText;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.vector.data.VectorCase;
import io.valkyrja.forseti.vector.data.VectorFile;
import io.valkyrja.forseti.vector.factory.VectorFileFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

public final class VectorLoader {

    private final Checkout checkout;

    private final Manifest manifest;

    public VectorLoader(Checkout checkout, Manifest manifest) {
        this.checkout = checkout;
        this.manifest = manifest;
    }

    /** Get the cases of one operation, in the order of the file. */
    public List<VectorCase> getCases(String operation) {
        String component = operation.split("\\.", 2)[0];
        VectorFile file = getFile(operation);

        validateAdapter(operation, component, file.adapter());

        return file.cases().stream()
                .map(item -> item.withInput(copyFixtures(component, item.input())))
                .toList();
    }

    /**
     * Get the path of a fixture file or directory of a component, for a test that only reads it.
     */
    public Path getFixture(String component, String fixture) {
        Path path = Path.of(checkout.path() + "/component/" + component + "/fixtures/" + fixture);

        if (!Files.exists(path)) {
            throw new VectorDefectException(
                    "The fixture `"
                            + fixture
                            + "` of the component `"
                            + component
                            + "` does not exist");
        }

        return path;
    }

    /** Get each component that has a {@code vectors/} directory, in order. */
    public List<String> getKnownComponents() {
        Path directory = checkout.path().resolve("component");

        return DirectoryNames.read(directory).stream()
                .filter(name -> Files.isDirectory(directory.resolve(name).resolve("vectors")))
                .sorted(CodePointOrder::compare)
                .toList();
    }

    /**
     * Get each declared adapter that no vector file of its component names, as {@code
     * component.name}, in order.
     */
    public List<String> getUnknownAdapters() {
        List<String> known = getKnownComponents();
        List<String> unknown = new ArrayList<>();

        for (String component : manifest.getComponentsWithAdapters()) {
            List<String> operations =
                    known.contains(component) ? getAllOperations(component) : List.of();
            Set<@Nullable String> adapters = new HashSet<>();

            operations.forEach(operation -> adapters.add(getFile(operation).adapter()));

            for (String adapter : manifest.getDeclaredAdapters(component)) {
                if (!adapters.contains(adapter)) {
                    unknown.add(component + "." + adapter);
                }
            }
        }

        unknown.sort(CodePointOrder::compare);

        return unknown;
    }

    /** Get the operations of one component that the port consumes, in order. */
    public List<String> getOperations(String component) {
        Set<@Nullable String> consumed = new HashSet<>(manifest.getDeclaredAdapters(component));

        // A file that names no adapter is for every port.
        consumed.add(null);

        return getAllOperations(component).stream()
                .filter(operation -> consumed.contains(getFile(operation).adapter()))
                .toList();
    }

    /** Get the operation of each vector file of a component, in order. */
    private List<String> getAllOperations(String component) {
        String extension = ".json";

        // The order is that of the operations, because the extension changes the order of the
        // files `all.json` and `all-by.json`.
        return DirectoryNames.read(
                        checkout.path().resolve("component").resolve(component).resolve("vectors"))
                .stream()
                .filter(name -> name.endsWith(extension))
                .map(
                        name ->
                                component
                                        + "."
                                        + name.substring(0, name.length() - extension.length()))
                .sorted(CodePointOrder::compare)
                .toList();
    }

    private VectorFile getFile(String operation) {
        // The manifest is checked before the operation.
        boolean declared = manifest.getDeclaredComponents().contains(operation.split("\\.", 2)[0]);

        return VectorFileFactory.fromMap(
                operation, JsonFile.readMap(getVectorPath(operation)), declared);
    }

    private Path getVectorPath(String operation) {
        String[] parts = operation.split("\\.", 2);
        Path path =
                Path.of(
                        checkout.path()
                                + "/component/"
                                + parts[0]
                                + "/vectors/"
                                + parts[parts.length - 1]
                                + ".json");

        if (parts.length == 1 || !Files.isRegularFile(path)) {
            throw new VectorDefectException(
                    "No vectors exist for the operation `" + operation + "`");
        }

        return path;
    }

    private void validateAdapter(String operation, String component, @Nullable String adapter) {
        if (adapter != null && !manifest.getDeclaredAdapters(component).contains(adapter)) {
            throw new VectorDefectException(
                    "The operation `"
                            + operation
                            + "` needs the adapter `"
                            + adapter
                            + "`, and parity.json does not declare it for `"
                            + component
                            + "`");
        }
    }

    /** Replace each fixture reference in a value with the path of a copy of its own. */
    private @Nullable Object copyFixtures(String component, @Nullable Object value) {
        if (value instanceof List<?> list) {
            List<@Nullable Object> copied = new ArrayList<>();

            for (Object item : list) {
                copied.add(copyFixtures(component, item));
            }

            return copied;
        }

        if (!(value instanceof Map<?, ?> map)) {
            return value;
        }

        if (map.keySet().equals(Set.of("fixture"))) {
            return copyFixture(component, map.get("fixture"));
        }

        Map<String, @Nullable Object> copied = new LinkedHashMap<>();

        map.forEach((key, item) -> copied.put(String.valueOf(key), copyFixtures(component, item)));

        return copied;
    }

    private String copyFixture(String component, @Nullable Object reference) {
        if (!(reference instanceof String fixture)
                || !Files.isRegularFile(getFixture(component, fixture))) {
            throw new VectorDefectException(
                    "The fixture `"
                            + (reference instanceof String name
                                    ? name
                                    : ValueText.fromValue(reference))
                            + "` of the component `"
                            + component
                            + "` is not a file");
        }

        Path directory = Path.of(System.getProperty("java.io.tmpdir"));

        return TemporaryCopy.create(getFixture(component, fixture), directory).toString();
    }
}
