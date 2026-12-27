# 4. Base extensions are resolved by handlers, mandatory ones are declared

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
- Base extensions are resolved by `SenmlExtensionHandler`s. A `SenmlExtensionHandlerProvider`, found with `ServiceLoader`,
  creates a handler per resolving, which carries the base extensions along the records and returns regular extensions
  for the resolved record.
- Resolved records have no base extensions, so `isResolved` stays a check of the record alone. A base extension that no
  provider supports is dropped, as the RFC lets a recipient ignore fields it does not know. A mandatory base extension
  that is understood but has no provider is reported as `unsupported_mandatory_extension`, as nothing applies it.
- A provider does not make a mandatory extension understood. What the application understands is stated in its options,
  so adding a library to the class path cannot change whether a pack is accepted. A declared label is a regular one
  (`foo_`) and also covers its base extension (`bfoo_`), so a handler's output (`foo_`) needs no second declaration.

## Consequences

- The options stay serializable, as providers are not kept in them.
- A pack without base extensions never looks providers up.
- Data of a dropped base extension is lost in resolved form; an application that needs it can read it from the received
  pack or supply a handler.

[rfc-4-4]: https://www.rfc-editor.org/rfc/rfc8428#section-4.4
