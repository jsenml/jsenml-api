# 4. Base extensions are applied by configured modes, mandatory ones are declared

- Status: accepted
- Date: 2026-12-27

## Context

[RFC 8428, Section 4.4][rfc-4-4] lets a pack carry fields the recipient does not know. A field ending with `_` has to be
understood or the pack rejected, and a field starting with `b` is a base field, which applies to the records following it.
The library cannot know how a custom base field applies, and rejecting mandatory fields in the formats would leave the
model without them and the rule in several places.

## Decision

- Formats decode every extension into the record. `resolve` rejects a mandatory extension that is not declared with
  `SenmlResolveOptions.Builder.mandatoryExtension`, reporting `unknown_mandatory_extension` with the other violations.
- The options set how a base extension is applied, per label, with `SenmlResolveOptions.BaseExtensionMode`: `DEFAULT` fills in a
  missing value like `bu`, `COMBINE` joins strings and adds numbers like `bn` and `bv` do. They cover the usual
  cases without code. `DEFAULT` is also the mode of a base extension that has none set, unless the options set
  another one for all of them with `defaultBaseExtensionMode`, so an unknown one is taken as it is.
- The mode `PROVIDER` leaves the rest to `SenmlExtensionHandler`s. A `SenmlExtensionHandlerProvider`, found with
  `ServiceLoader`, creates a handler per base label and resolving. The handler gets the extension of the record and the
  base extension, each possibly `null`, and returns the resolved extension, as the built-in modes do. A provider is asked
  only for labels set to `PROVIDER`, so its presence on the class path cannot change how a pack resolves.
- Resolved records have no base extensions, so `isResolved` stays a check of the record alone. A base extension set to
  `PROVIDER` with no provider supporting it, or one whose label without the `b` cannot be a regular label, is dropped,
  as the RFC lets a recipient ignore fields it does not know. A mandatory one that is understood is reported as
  `unsupported_mandatory_extension`, as nothing applies it. A value of a type its mode cannot use is reported as
  `invalid_base_extension_type`.
- A provider does not make a mandatory extension understood. What the application understands is stated in its options,
  so adding a library to the class path cannot change whether a pack is accepted. A declared label is a regular one
  (`foo_`) and also covers its base extension (`bfoo_`), so a handler's output (`foo_`) needs no second declaration.

## Consequences

- The options stay serializable, as they hold labels and modes, not providers.
- A pack without base extensions set to `PROVIDER` never looks providers up.
- Data of a dropped base extension is lost in resolved form; an application that needs it can read it from the received
  pack.
- An unknown base extension changes resolved records, as the extension it makes is added to the records without one.
  An application that does not want that has to take it out of the pack before resolving.

[rfc-4-4]: https://www.rfc-editor.org/rfc/rfc8428#section-4.4
