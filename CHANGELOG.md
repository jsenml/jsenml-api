# Changelog

All notable changes to this project will be documented in this file. The format is based on [Keep a Changelog][keepachangelog], and this project adheres to [Semantic Versioning][semver].

## [Unreleased]

### Added

- Add SenML ([RFC 8428](https://www.rfc-editor.org/rfc/rfc8428)) model - `SenmlPack` and `SenmlRecord` with their builders.
- Add resolution of packs (`SenmlPack.resolve`) with validation of records (`SenmlViolationException`) identified by 
  string codes (`SenmlViolation.getCode`, `SenmlResolution`), configured with `SenmlResolveOptions`.
- Add extension fields (`SenmlExtension`, `SenmlExtensions`, `SenmlRecord.getExtensions`). `resolve` reports mandatory
  extensions that are not declared with `SenmlResolveOptions.Builder.mandatoryExtension`, and applies base extensions
  as set with `SenmlResolveOptions.Builder.baseExtension` and `SenmlResolveOptions.BaseExtensionMode`: a default, which is also the mode of those without one unless `defaultBaseExtensionMode` says otherwise, combining with the value of the record, or
  `SenmlExtensionHandler`s created by `SenmlExtensionHandlerProvider`s (package `io.github.jsenml.spi`) found by
  `ServiceLoader`.
- Support Java 8 - main sources are compiled with `--release 8`, the module descriptor is added as a multi-release JAR
  entry for Java 9+.

### Changed

### Deprecated

### Removed

### Fixed

### Security

[Unreleased]: https://github.com/jsenml/jsenml-api/commits/main
[semver]: https://semver.org/spec/v2.0.0.html
[keepachangelog]: https://keepachangelog.com/en/1.1.0/
