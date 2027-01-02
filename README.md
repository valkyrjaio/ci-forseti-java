<p align="center"><a href="https://valkyrja.io" target="_blank">
    <img src="https://raw.githubusercontent.com/valkyrjaio/art/refs/heads/26.x/long-banner/orange/java.png" width="100%">
</a></p>

# Valkyrja Forseti (Java)

The Java harness for the test vectors of
[`valkyrjaio/forseti`][forseti url]. A vector states one behavior of Valkyrja as
data, and every language port runs the same vectors.

<p>
    <a href="https://central.sonatype.com/artifact/io.valkyrja/ci-forseti"><img src="https://img.shields.io/maven-central/v/io.valkyrja/ci-forseti?label=Maven%20Central" alt="Latest Stable Version"></a>
    <a href="https://github.com/valkyrjaio/ci-forseti-java"><img src="https://img.shields.io/badge/Java-21--25-orange" alt="Java Version"></a>
    <a href="https://github.com/valkyrjaio/ci-forseti-java/blob/master/LICENSE.md"><img src="https://img.shields.io/badge/license-MIT-blue" alt="License"></a>
    <a href="https://github.com/valkyrjaio/ci-forseti-java/actions/workflows/ci.yml?query=branch%3Amaster"><img src="https://github.com/valkyrjaio/ci-forseti-java/actions/workflows/ci.yml/badge.svg?branch=master" alt="CI Status"></a>
    <a href="https://coveralls.io/github/valkyrjaio/ci-forseti-java?branch=master"><img src="https://coveralls.io/repos/github/valkyrjaio/ci-forseti-java/badge.svg?branch=master" alt="Coverage Status" /></a>
    <a href="https://sonarcloud.io/summary/new_code?id=valkyrjaio_ci-forseti-java"><img src="https://sonarcloud.io/api/project_badges/measure?project=valkyrjaio_ci-forseti-java&metric=sqale_rating" alt="Maintainability Rating" /></a>
</p>

Installation
------------

```kotlin
dependencies {
    testImplementation("io.valkyrja:ci-forseti:<version>")
}
```

Replace `<version>` with a version from the [releases page][releases url].

Usage
-----

A repository that runs the vectors has a `parity.json` at its root. The file
pins a revision of Forseti, and it declares the components that must pass:

```json
{
  "vectors": "0123456789abcdef0123456789abcdef01234567",
  "components": ["container"]
}
```

`VALKYRJA_VECTORS_PATH` names a checkout of Forseti at that revision. The
package reads the checkout, and it never downloads one.

`VectorLoader` gives the cases of one operation. A map whose only key is
`fixture` becomes the path of a copy, so a test can change the file:

```java
import io.valkyrja.forseti.checkout.Checkout;
import io.valkyrja.forseti.manifest.Manifest;
import io.valkyrja.forseti.vector.VectorLoader;
import io.valkyrja.forseti.vector.data.VectorCase;
import java.nio.file.Path;

VectorLoader loader =
        new VectorLoader(Checkout.fromEnvironment(), new Manifest(Path.of("parity.json")));

for (VectorCase item : loader.getCases("container.manager.child-container.get-service")) {
    // item.input(), and one of item.expect(), item.throwsName() and item.fails()
}
```

`VectorInput` reads each value of an input as the type that the test needs. A
value of another type is a defect of the test, so a vector that changes its
shape never passes by accident:

```java
import io.valkyrja.forseti.vector.VectorInput;
import java.util.Map;
import org.jspecify.annotations.Nullable;

Map<String, @Nullable Object> input = VectorInput.map(item.input());

String path = VectorInput.string(input.get("path"));
Long length = VectorInput.optional(input.get("length"), VectorInput::integer);
Mode mode = VectorInput.name(input.get("mode"), Map.of("READ", Mode.READ, "WRITE", Mode.WRITE));
```

`bool()` reads a boolean, because `boolean` is a reserved word in Java.

`VectorRunner` runs one case. It gives the input to your lambda, compares the
result with the case, and gives an `Outcome`. It never throws for a case that
does not pass:

```java
import io.valkyrja.forseti.outcome.data.Outcome;
import io.valkyrja.forseti.vector.CodeTrees;
import io.valkyrja.forseti.vector.VectorInput;
import io.valkyrja.forseti.vector.VectorRunner;
import java.util.List;

VectorRunner runner = new VectorRunner(new CodeTrees("com.example", List.of("com.example.tests")));
Outcome outcome = runner.check(item, input -> Greeter.greet(VectorInput.string(input)));
```

`CodeTrees` names the package of your source and the packages of your tests. A
package includes each package below it, and a class in both counts as a test. An
error that the JDK declares, such as a `NullPointerException`, is a defect of
the test when a class of the tests raised it, and a result of your code when a
class of the source did.

Warning: your code can wrap an error before the test sees it. A `Future` gives
an `ExecutionException`, which the JDK declares and the test raises. Throw the
cause of it, or the case reports a defect of the test.

- `VectorRunner.anyOrder(list)` marks a list whose order does not count.
- `throw VectorRunner.unsupported(reason)` reports that your code lacks the
  operation.
- The second argument of the constructor gives the shared names of a throwable,
  where they are not the class name.
- A `java.lang.Error` that your code throws, such as a `StackOverflowError`,
  never satisfies a case that expects a failure, unless your code wraps it.

`runSteps()` runs the steps of an input and gives the result of each one. Your
lambda maps each call to your code, and a call that it does not know is a defect
of the test:

```java
import io.valkyrja.forseti.throwable.exception.VectorDefectException;

Counter counter = new Counter();
Outcome outcome =
        runner.check(
                item,
                input ->
                        runner.runSteps(
                                VectorInput.map(input).get("steps"),
                                step ->
                                        switch (step.call()) {
                                            case "add" -> {
                                                counter.add(VectorInput.integer(step.getArgument(0)));
                                                yield null;
                                            }
                                            case "total" -> counter.getTotal();
                                            default -> throw new VectorDefectException("The test maps no call `" + step.call() + "`");
                                        }));
```

The runner handles the call `same` itself, so your lambda never gets it. A step
that names no object has `parent` as its `on()`, and a nested step has null.

A third argument turns the raw result of a step into neutral data.
`runNestedSteps()` runs the steps that an argument of a call holds. A factory can
call it, because it throws only what your lambda throws.

`VectorReporter` connects the package to JUnit. `provideVectors()` gives the
cases of a parameterized test, and `assertVector()` runs one case:

```java
import io.valkyrja.forseti.checkout.Checkout;
import io.valkyrja.forseti.manifest.Manifest;
import io.valkyrja.forseti.vector.CodeTrees;
import io.valkyrja.forseti.vector.VectorInput;
import io.valkyrja.forseti.vector.VectorLoader;
import io.valkyrja.forseti.vector.VectorReporter;
import io.valkyrja.forseti.vector.VectorRunner;
import io.valkyrja.forseti.vector.data.VectorCase;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

final class GreeterTest {

    private static final VectorReporter REPORTER =
            new VectorReporter(
                    new VectorLoader(Checkout.fromEnvironment(), new Manifest(Path.of("parity.json"))),
                    new VectorRunner(new CodeTrees("com.example", List.of("com.example.tests"))),
                    Assumptions::abort);

    static List<VectorCase> provideGreetings() {
        return REPORTER.provideVectors("sample.greeter.greet");
    }

    @ParameterizedTest
    @MethodSource("provideGreetings")
    void greet(VectorCase item) {
        REPORTER.assertVector(item, input -> Greeter.greet(VectorInput.string(input)));
    }
}
```

A gap and a skip call the third argument, which skips the test. A failure and a
defect fail it. `assertOutcome()` reports an outcome of `VectorParity` in the
same way. The package does not require JUnit, so another test framework works
too when it has a call that skips a test and throws.

`VectorParity` checks the repository itself. Each check gives an `Outcome`, and
it never throws for a check that does not pass:

- `pinnedRevision()`: the checkout is at the pinned revision, with no local
  change.
- `knownComponents()` and `knownAdapters()`: Forseti has vectors for each
  component and each adapter that `parity.json` declares.
- `consumers()`: the tests use each operation of a component. It takes the list
  of the operations that the tests use, and `getConsumedOperations()` reads that
  list from the source of the tests.

```java
import io.valkyrja.forseti.checkout.Checkout;
import io.valkyrja.forseti.manifest.Manifest;
import io.valkyrja.forseti.outcome.data.Outcome;
import io.valkyrja.forseti.vector.VectorParity;
import java.nio.file.Path;

VectorParity parity =
        new VectorParity(Checkout.fromEnvironment(), new Manifest(Path.of("parity.json")));
Outcome outcome = parity.pinnedRevision();

// outcome.status() is an OutcomeStatus, and outcome.message() gives the reason

Outcome consumers =
        parity.consumers("container", parity.getConsumedOperations(Path.of("src/test/java")));
```

Write the operation as a literal string, as the first argument. An operation in
a constant or a variable does not count. The method reads the source with the
Java compiler, so a Java runtime that is not a JDK gives a
`VectorDefectException`. Where your tests load the cases through a method of
your own, name that method. The names replace the default ones, which are
`getCases` and `provideVectors`, so name each of those that your tests call too:

```java
VectorCases.provide("container.manager.child-container.get-service");

parity.getConsumedOperations(Path.of("src/test/java"), Set.of("provide"));
```

A `VectorDefectException` reports a manifest, a checkout or a vector file that
is not valid, and a test file or a test directory that cannot be read.
[`TEST_VECTOR_HARNESS.md`][harness url] holds the full rules.

Versioning and Release Process
------------------------------

This package follows [semantic versioning][semantic versioning url] with a
major release every year, and support for each major version for 2 years
from the date of release.

For more information see our
[Versioning and Release Process documentation][Versioning and Release Process url].

Contributing
------------

This package is an open-source, community-driven project.

See [`CONTRIBUTING.md`][contributing url] for the submission process and
[`VOCABULARY.md`][vocabulary url] for the terminology used across Valkyrja.

Security Issues
---------------

If you discover a security vulnerability, please follow our
[disclosure procedure][security vulnerabilities url].

License
-------

This package is open-source software licensed under the
[MIT license][MIT license url]. See [`LICENSE.md`](./LICENSE.md).

[releases url]: https://github.com/valkyrjaio/ci-forseti-java/releases
[forseti url]: https://github.com/valkyrjaio/forseti
[harness url]: https://github.com/valkyrjaio/architecture/blob/master/convention/TEST_VECTOR_HARNESS.md
[vocabulary url]: https://github.com/valkyrjaio/.github/blob/26.x/VOCABULARY.md
[contributing url]: https://github.com/valkyrjaio/.github/blob/26.x/CONTRIBUTING.md
[security vulnerabilities url]: https://github.com/valkyrjaio/.github/blob/26.x/SECURITY.md
[Versioning and Release Process url]: https://github.com/valkyrjaio/valkyrja-java/blob/26.x/src/main/java/io/valkyrja/VERSIONING_AND_RELEASE_PROCESS.md
[semantic versioning url]: https://semver.org/
[MIT license url]: https://opensource.org/licenses/MIT
