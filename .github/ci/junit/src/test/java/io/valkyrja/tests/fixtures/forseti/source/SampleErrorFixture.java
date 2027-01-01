/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.forseti.source;

/** Raises errors of the JDK inside the source tree. */
public final class SampleErrorFixture {

    private SampleErrorFixture() {}

    /** Get an error that a program can catch. */
    public static IllegalStateException getException() {
        return new IllegalStateException("The source failed");
    }

    /** Get an error that a program does not catch, with a message. */
    public static AssertionError getAssertionError() {
        return new AssertionError("The source failed");
    }

    /** Get an error that a program does not catch, with no message. */
    public static StackOverflowError getStackOverflow() {
        return new StackOverflowError();
    }
}
