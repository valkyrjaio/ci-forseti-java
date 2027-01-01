/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.forseti.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.valkyrja.forseti.support.JavaSource;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class JavaSourceTest {

    @Test
    void aRuntimeWithNoCompilerIsADefect() {
        Path file = Path.of("ATest.java");

        assertEquals(
                "Cannot read `ATest.java`: the Java runtime has no compiler, so use a JDK",
                assertThrows(
                                VectorDefectException.class,
                                () -> JavaSource.readArguments(file, Set.of("getCases"), null))
                        .getMessage());
    }
}
