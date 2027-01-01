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
        boolean declared = manifest.getDeclaredComponents().contains(component);
        VectorFile file =
                VectorFileFactory.fromMap(
                        operation, JsonFile.readMap(getVectorPath(operation)), declared);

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
