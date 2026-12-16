# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog][keepachangelog], and this project adheres to [Semantic Versioning][semver].

## [Unreleased]

### Added

- Add SenML ([RFC 8428](https://www.rfc-editor.org/rfc/rfc8428)) model - `SenmlPack`, `SenmlRecord` and `SenmlExtensions` with their builders.
- Add resolution of packs (`SenmlPack.resolve`) with validation of records (`SenmlViolationException`), configured with
  `SenmlResolveOptions`.
- Support Java 8 - main sources are compiled with `--release 8`, the module descriptor is added as a multi-release JAR
  entry for Java 9+.

[keepachangelog]: https://keepachangelog.com/en/1.1.0/

[semver]: https://semver.org/spec/v2.0.0.html
