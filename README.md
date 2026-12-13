# JSenML API

[![CI](https://github.com/jsenml/jsenml-api/actions/workflows/ci.yml/badge.svg)](https://github.com/jsenml/jsenml-api/actions/workflows/ci.yml)

The SenML ([RFC 8428](https://www.rfc-editor.org/rfc/rfc8428)) model: immutable `SenmlPack` and `SenmlRecord` with
validation and resolution logic.

Full documentation - modules, model, extensions, resolution and RFC conformance - lives in [`docs/`](docs) and is
published to the [wiki](https://github.com/jsenml/jsenml-api/wiki).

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
