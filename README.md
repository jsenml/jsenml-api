# JSenML API

[![CI](https://github.com/jsenml/jsenml-api/actions/workflows/ci.yml/badge.svg)](https://github.com/jsenml/jsenml-api/actions/workflows/ci.yml)
[![Codecov](https://codecov.io/gh/jsenml/jsenml-api/graph/badge.svg)](https://codecov.io/gh/jsenml/jsenml-api)

The SenML ([RFC 8428](https://www.rfc-editor.org/rfc/rfc8428)) model: immutable `SenmlPack` and `SenmlRecord` with
validation and resolution logic.

Full documentation - modules, model, extensions, resolution and RFC conformance - lives in [`docs/`](docs) and is
published to the [wiki](https://github.com/jsenml/jsenml-api/wiki).

## Installation

Java 8+. The only dependency is JSpecify.

Gradle:

```kotlin
dependencies {
    implementation("io.github.jsenml:jsenml-api:1.0.0")
}
```

Maven:

```xml
<dependency>
  <groupId>io.github.jsenml</groupId>
  <artifactId>jsenml-api</artifactId>
  <version>1.0.0</version>
</dependency>
```

On Java 9+ the library is the JPMS module `io.github.jsenml`.

## Build a pack

```java
SenmlPack pack =
    SenmlPack.of(
        SenmlRecord.builder()
            .baseName("urn:dev:ow:10e2073a01080063:")
            .name("voltage")
            .unit("V")
            .value(120.1)
            .build());
```

## Resolve received packs

`resolve` applies base fields, converts relative times to absolute ones and validates every record:

```java
try {
    for (SenmlRecord record : pack.resolve()) {
        store.save(record.getName(), record.getTime(), record.getValue());
    }
} catch (SenmlViolationException e) {
    log.warn("Rejected pack: {}", e.getViolations());
}
```

## Building

```shell
./gradlew  # spotlessApply build
```

Licensed under the [Apache License 2.0](LICENSE).
