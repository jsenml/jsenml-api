<h1 align="center">JSenML API</h1>

<p align="center">
  <a href="https://github.com/jsenml/jsenml-api/actions/workflows/ci.yml"><img src="https://github.com/jsenml/jsenml-api/actions/workflows/ci.yml/badge.svg" alt="Build Status"></a>
  <a href="https://central.sonatype.com/artifact/io.github.jsenml/jsenml-api"><img src="https://img.shields.io/maven-central/v/io.github.jsenml/jsenml-api" alt="Sonatype"></a>
  <a href="https://github.com/jsenml/jsenml-api/blob/main/LICENSE"><img src="https://img.shields.io/badge/license-Apache%202.0-green" alt="License"></a>
</p>

The SenML ([RFC 8428](https://www.rfc-editor.org/rfc/rfc8428)) model: immutable `SenmlPack` and `SenmlRecord` with
validation and resolution logic.

Full documentation - modules, model, extensions, resolution and RFC conformance - lives in [`docs/`](docs) and is
published to the [wiki](https://github.com/jsenml/jsenml-api/wiki).

## Installation

Gradle:

```kotlin
dependencies {
    implementation("io.github.jsenml:jsenml-api:0.1.0")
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

Works on Java 8+. Introduces transitive JSpecify dependency. On Java 9+ the library is the `io.github.jsenml` JPMS 
module name.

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
