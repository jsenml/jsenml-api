# `jsenml-api` - Agent Instructions

SenML (RFC 8428) model for Java: the `jsenml-api` module.

## Design Rules

- Main sources are Java 8 (`--release 8`) and `module-info.java` is in `src/main9/java`, compiled with Java 9 into a
  multi-release JAR. Never use Java 9+ API or syntax in main sources (`List.of`, `var`, records, switch expressions,
  pattern matching for `instanceof`, `@Serial`, ...). Tests are Java 17.
- `jsenml-api` must stay free of serialization dependencies (only `org.jspecify`).
- Never put format-specific API into `jsenml-api`.
- No Java records in public API.

## Documentation

- `README.md` stays short: overview, installation and a few minimal use cases.
- Full documentation is in `docs/`, published to the GitHub wiki (`.github/workflows/wiki.yml`). Update the affected
  pages in the same change as the behavior they describe; link pages as `./Page.md` and files outside `docs/` with
  absolute GitHub URLs.

## Build

```shell
./gradlew  # default: spotlessApply build (preferred)
```

Let `spotlessApply` handle all formatting - never format manually.

## Coding Rules

- Always use braces for `if`/`for`/`while`, even for single statements.
- No self-explaining comments - only add comments for non-obvious context.
- No wildcard imports.
- Follow existing code patterns and naming conventions.
- Let `spotlessApply` handle all formatting - never format manually.

## Test Conventions

- Method naming: `givenThis_whenThat_thenWhat`.
- No `// given`, `// when`, `// then` section comments.
- Cover both positive and negative cases.
- Always validate changes with a full `./gradlew` run before considering a task complete.
- Run tests once, save output to `build/test-run.log` inside the repo (`> build/test-run.log 2>&1`), then read from that
  file to extract errors. Never run the same test command multiple times, without changes in sources. Store test output
  in multiple files if you want to compare before/after changes (ex. `build/test-run-{i}.log`).
