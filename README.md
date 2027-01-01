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
[vocabulary url]: https://github.com/valkyrjaio/.github/blob/26.x/VOCABULARY.md
[contributing url]: https://github.com/valkyrjaio/.github/blob/26.x/CONTRIBUTING.md
[security vulnerabilities url]: https://github.com/valkyrjaio/.github/blob/26.x/SECURITY.md
[Versioning and Release Process url]: https://github.com/valkyrjaio/valkyrja-java/blob/26.x/src/main/java/io/valkyrja/VERSIONING_AND_RELEASE_PROCESS.md
[semantic versioning url]: https://semver.org/
[MIT license url]: https://opensource.org/licenses/MIT
