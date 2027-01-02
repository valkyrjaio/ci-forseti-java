/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.vector;

import io.valkyrja.forseti.outcome.data.Outcome;
import io.valkyrja.forseti.outcome.enum_.OutcomeStatus;
import io.valkyrja.forseti.support.ValueComparison;
import io.valkyrja.forseti.support.ValueText;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.throwable.exception.VectorFailureException;
import io.valkyrja.forseti.vector.contract.VectorConsumerContract;
import io.valkyrja.forseti.vector.contract.VectorStepConsumerContract;
import io.valkyrja.forseti.vector.contract.VectorStepProjectionContract;
import io.valkyrja.forseti.vector.data.AnyOrderList;
import io.valkyrja.forseti.vector.data.VectorCase;
import io.valkyrja.forseti.vector.data.VectorStep;
import io.valkyrja.forseti.vector.enum_.Comparison;
import io.valkyrja.forseti.vector.factory.VectorStepFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

public final class VectorRunner {

    private static final String ABORTED_TEST = "org.opentest4j.TestAbortedException";

    private final CodeTrees trees;

    private final Function<Throwable, List<String>> names;

    /** Create a runner that names a throwable by its class. */
    public VectorRunner(CodeTrees trees) {
        this(trees, throwable -> List.of(getClassName(throwable)));
    }

    /**
     * @param trees Tells an error of the test from one of the port
     * @param names Gives the shared names of a throwable, the outermost first
     */
    public VectorRunner(CodeTrees trees, Function<Throwable, List<String>> names) {
        this.trees = trees;
        this.names = names;
    }

    /**
     * Mark a list whose order does not count.
     *
     * @return The marked list, or the value itself when it is no list
     */
    public static @Nullable Object anyOrder(@Nullable Object value) {
        return value instanceof List<?> list ? new AnyOrderList(list) : value;
    }

    /** Create the throwable that reports that the port has no code for the operation. */
    public static VectorFailureException unsupported(String reason) {
        return new VectorFailureException("This port does not implement the operation: " + reason);
    }

    /**
     * Check one case against the code of the port.
     *
     * @param consumer Calls the code with the input, and gives the projected result
     */
    public Outcome check(VectorCase vectorCase, VectorConsumerContract consumer) {
        Outcome outcome = getOutcome(vectorCase, consumer);

        if (vectorCase.declared() || outcome.status() != OutcomeStatus.FAILURE) {
            return outcome;
        }

        return new Outcome(
                OutcomeStatus.GAP,
                "Gap: parity.json does not declare the component `"
                        + vectorCase.component()
                        + "`. "
                        + outcome.message());
    }

    /**
     * Run the steps of an input in order, and get the result of each step.
     *
     * @param steps The `steps` of the input
     * @param consumer Runs one step, and gives its result as neutral data
     */
    public List<@Nullable Object> runSteps(
            @Nullable Object steps, VectorStepConsumerContract<?> consumer) throws Throwable {
        return runSteps(steps, consumer, (step, result) -> result);
    }

    /**
     * Run the steps of an input in order, and get the result of each step.
     *
     * @param steps The `steps` of the input
     * @param consumer Runs one step, and gives its raw result
     * @param projection Turns a raw result into neutral data
     */
    public List<@Nullable Object> runSteps(
            @Nullable Object steps,
            VectorStepConsumerContract<?> consumer,
            VectorStepProjectionContract projection)
            throws Throwable {
        List<VectorStep> list = VectorStepFactory.fromInput(steps, "parent");
        List<@Nullable Object> raw = new ArrayList<>();
        List<@Nullable Object> results = new ArrayList<>();

        for (VectorStep step : list) {
            try {
                Object result = runStep(step, raw, consumer);

                results.add(projectStep(step, result, projection));
                raw.add(result);
            } catch (Throwable throwable) {
                results.add(getCaughtName(throwable, step, results.size(), list.size()));
                raw.add(null);
            }
        }

        return results;
    }

    /**
     * Run a list of steps inside a call, such as the steps of a factory.
     *
     * @param steps The list of steps
     * @param consumer Runs one step. A step that names no object has no `on`
     */
    public <E extends Throwable> void runNestedSteps(
            @Nullable Object steps, VectorStepConsumerContract<E> consumer) throws E {
        List<@Nullable Object> raw = new ArrayList<>();

        for (VectorStep step : VectorStepFactory.fromInput(steps, null)) {
            try {
                raw.add(runStep(step, raw, consumer));
            } catch (Throwable throwable) {
                if (!step.catches() || isFinal(throwable)) {
                    throw throwable;
                }

                raw.add(null);
            }
        }
    }

    /**
     * Run one step, and get its raw result.
     *
     * @param raw The raw result of each earlier step
     */
    private static <E extends Throwable> @Nullable Object runStep(
            VectorStep step, List<@Nullable Object> raw, VectorStepConsumerContract<E> consumer)
            throws E {
        Object result =
                isSameStep(step)
                        ? isSame(getEarlierResult(step, 0, raw), getEarlierResult(step, 1, raw))
                        : consumer.consume(step);

        return step.catches() ? null : result;
    }

    /** Get the name of the throwable of a step with `catches`, or end the run with it. */
    private String getCaughtName(Throwable throwable, VectorStep step, int index, int count)
            throws Throwable {
        if (step.catches() && !isFinal(throwable)) {
            return getName(throwable);
        }

        if (isFinal(throwable) || index == count - 1) {
            throw throwable;
        }

        throw new VectorFailureException(
                "Step "
                        + index
                        + " `"
                        + step.call()
                        + "` threw before the last step: "
                        + describe(throwable),
                throwable);
    }

    private static @Nullable Object projectStep(
            VectorStep step, @Nullable Object result, VectorStepProjectionContract projection)
            throws Throwable {
        return step.catches() || isSameStep(step) ? result : projection.project(step, result);
    }

    private static boolean isSameStep(VectorStep step) {
        return step.call().equals("same");
    }

    /** Get the raw result of the earlier step that an argument of `same` names. */
    private static @Nullable Object getEarlierResult(
            VectorStep step, int argument, List<@Nullable Object> raw) {
        long index = VectorInput.integer(step.getArgument(argument));

        if (index < 0 || index >= raw.size()) {
            throw new VectorDefectException(
                    "The step `same` names the step " + index + ", which did not run yet");
        }

        return raw.get((int) index);
    }

    /** Check whether two raw results are the same object, or the same plain value. */
    private static boolean isSame(@Nullable Object first, @Nullable Object second) {
        // Java can hold one number or text in two objects, and one number in two types.
        return first instanceof Number || first instanceof String || first instanceof Boolean
                ? ValueComparison.isEqual(first, second)
                : first == second;
    }

    private Outcome getOutcome(VectorCase vectorCase, VectorConsumerContract consumer) {
        Object result;

        try {
            result = consumer.consume(vectorCase.input());
        } catch (Throwable throwable) {
            return getOutcomeOfThrowable(vectorCase, throwable);
        }

        return getOutcomeOfResult(vectorCase, result);
    }

    private static Outcome getOutcomeOfResult(VectorCase vectorCase, @Nullable Object result) {
        if (vectorCase.throwsName() != null) {
            return getFailure(
                    "Expected `"
                            + vectorCase.throwsName()
                            + "`, and the operation returned "
                            + ValueText.fromValue(result));
        }

        if (vectorCase.fails()) {
            return getFailure(
                    "Expected the operation to fail, and it returned "
                            + ValueText.fromValue(result));
        }

        Object expected = vectorCase.expect();
        Object actual =
                vectorCase.compare() == Comparison.SUBSET
                        ? ValueComparison.getSubset(expected, result)
                        : result;

        return ValueComparison.isEqual(expected, actual)
                ? getPass()
                : getFailure(
                        "Expected: "
                                + ValueText.fromValue(expected)
                                + ". Actual: "
                                + ValueText.fromValue(actual));
    }

    private Outcome getOutcomeOfThrowable(VectorCase vectorCase, Throwable throwable) {
        Optional<Throwable> defect = getDefect(throwable);

        if (defect.isPresent()) {
            return new Outcome(
                    OutcomeStatus.DEFECT,
                    "The test itself failed, not the operation: " + getReason(defect.get()));
        }

        Optional<Throwable> failure = getFailureOfThrowable(throwable);

        if (failure.isPresent()) {
            return getFailure(getReason(failure.get()));
        }

        // A program does not catch an error, so it is no result that a case can expect.
        if (throwable instanceof Error) {
            return getFailure("The operation raised a fatal error: " + getReason(throwable));
        }

        if (vectorCase.fails()) {
            return getPass();
        }

        return vectorCase.throwsName() == null
                ? getFailure("The operation threw " + describe(throwable))
                : compareThrowable(vectorCase.throwsName(), vectorCase.message(), throwable);
    }

    private Outcome compareThrowable(String name, @Nullable String message, Throwable throwable) {
        if (!names.apply(throwable).contains(name)) {
            return getFailure(
                    "Expected `" + name + "`, and the operation threw " + describe(throwable));
        }

        if (message != null && !message.equals(throwable.getMessage())) {
            return getFailure(
                    "Expected the message "
                            + ValueText.fromValue(message)
                            + ", and the operation threw the message "
                            + ValueText.fromValue(throwable.getMessage()));
        }

        return getPass();
    }

    /** Get the throwable in a chain that is a defect of the test. */
    private Optional<Throwable> getDefect(Throwable throwable) {
        return getCause(throwable, cause -> isDefect(cause, cause == throwable));
    }

    /** Get the failure that a throwable carries, which satisfies no case. */
    private static Optional<Throwable> getFailureOfThrowable(Throwable throwable) {
        return getCause(throwable, VectorFailureException.class::isInstance);
    }

    /**
     * Check whether a throwable is no result of the operation, so it leaves the steps unchanged.
     */
    private boolean isFinal(Throwable throwable) {
        return throwable instanceof Error
                || getDefect(throwable).isPresent()
                || getFailureOfThrowable(throwable).isPresent();
    }

    /**
     * Check whether a throwable is a defect of the test.
     *
     * @param unknown The answer for a throwable of the JDK with an unknown origin
     */
    private boolean isDefect(Throwable throwable, boolean unknown) {
        if (throwable instanceof VectorDefectException) {
            return true;
        }

        if (isNative(throwable)) {
            return trees.isRaisedByTests(throwable).orElse(unknown);
        }

        // Each test framework extends the assertion error of the JDK, but not for an assumption.
        return throwable instanceof AssertionError
                || throwable.getClass().getName().equals(ABORTED_TEST);
    }

    /** Check whether the JDK declares the class of a throwable. */
    private static boolean isNative(Throwable throwable) {
        ClassLoader loader = throwable.getClass().getClassLoader();

        return loader == null || loader.equals(ClassLoader.getPlatformClassLoader());
    }

    /** Get the first throwable in a chain that a check accepts. */
    private static Optional<Throwable> getCause(Throwable throwable, Predicate<Throwable> accepts) {
        return Stream.iterate(throwable, cause -> cause != null, Throwable::getCause)
                .filter(accepts)
                .findFirst();
    }

    /** Write the name and the message of a throwable. */
    private String describe(Throwable throwable) {
        return "`" + getName(throwable) + "`: " + getReason(throwable);
    }

    /** Get the outermost shared name of a throwable, or its class name where it has none. */
    private String getName(Throwable throwable) {
        return names.apply(throwable).stream().findFirst().orElse(getClassName(throwable));
    }

    /** Get the message of a throwable, or its class when it has none. */
    private static String getReason(Throwable throwable) {
        String message = throwable.getMessage();

        return message == null ? throwable.getClass().getTypeName() : message;
    }

    private static String getClassName(Throwable throwable) {
        return throwable.getClass().getSimpleName();
    }

    private static Outcome getPass() {
        return new Outcome(OutcomeStatus.PASS, "");
    }

    private static Outcome getFailure(String message) {
        return new Outcome(OutcomeStatus.FAILURE, message);
    }
}
