# RFC Conformance

Where JSenML differs from [RFC 8428][rfc8428]. Each item names the section of the RFC it concerns.

## Deliberate decisions

- **Base Version is not checked** (Section 4.4). `resolve` accepts a version it does not know, a change of version
  within a pack, and zero or negative versions, so that applications can build their own models on SenML. Checking it is
  up to the application. See [ADR 1][adr-1].
- **Mandatory extensions are checked by `resolve`** (Section 4.4). Formats decode a field ending with `_` like any other;
  `resolve` rejects the pack unless the field is declared with `SenmlResolveOptions.Builder.mandatoryExtension`, which also
  covers the base field made of the same label.
- **Unknown base extensions are applied as they are** (Sections 4.4 and 4.6). A base extension fills in the extension
  of the records that have none, unless the options set another `SenmlResolveOptions.BaseExtensionMode` for it or for all of them. It does not stay on
  resolved records. See [ADR 4][adr-4].
- **`resolve` keeps the record order** (Section 4.6). Resolved form needs chronological order, but `resolve` does not
  sort and `isResolved` does not check it. Use `pack.resolve().sortedByTime()`. See [ADR 2][adr-2].

## Interpretations

The RFC can be read differently here, or leaves the behavior open.

- **Base Value is not added next to another value field** (Section 4.5.4). The RFC counts a missing Value as zero, so
  `resolve` gives a record with a Base Value in effect and no value field of its own that Base Value as `v`, also when
  the record only has a sum. A record with `vs`, `vb` or `vd` gets no `v`, as the RFC would give it two value fields.
  See [ADR 3][adr-3]. Base Sum follows the RFC literally.
- **Additions are done in decimal** (Section 4.1). `resolve` adds base fields in decimal and rounds once, so `0.1 + 0.2`
  is `0.3`. Another implementation adding `double` values may differ in the last digits.
- **Validation is left to `resolve`** (Sections 4.2 and 4.5.1). Builders accept any combination of fields, so any
  received pack can be represented, e.g. one with an invalid name or two value fields.

## Stricter than the RFC

- **Non-finite numbers are rejected** (Section 5). The model only holds finite numbers, so builders reject `NaN` and
  infinities.
- **Base Version is a `long`** (Section 4.3). The CDDL says `uint`, so versions above 2^63-1 cannot be represented;
  [RFC 9100][rfc9100] stays within 2^53-1.

## More lenient than the RFC

- **Empty packs** (Section 11). The informative CDDL requires at least one record, but empty packs can be built and
  resolved.
- **Padded Data Value** (Section 5). Padding must be omitted, but `SenmlRecord.Builder.dataValue(String)` accepts it.

## Not implemented

Optional parts of the RFC, and related specifications.

- SenSML streams and their media types (Section 4.8).
- Fragment identifiers such as `#rec=3` (Section 9).
- Units are not validated against the IANA registry nor converted (Sections 4.5.2 and 12.1), including the scaled units
  consumers should implement.
- Names are not checked to be URIs or URNs, which is recommended but not required (Section 4.5.1).
- Features of [RFC 9100][rfc9100], secondary units of [RFC 8798][rfc8798] and FETCH/PATCH of [RFC 8790][rfc8790].

## Number format

`SenmlTextFormat.formatNumber` follows the recommendation of Section 5 with one exception: the 18 character limit of
plain notation does not count the sign, so a negative number may have a mantissa of 19 characters.

[rfc8428]: https://www.rfc-editor.org/rfc/rfc8428
[rfc8790]: https://www.rfc-editor.org/rfc/rfc8790
[rfc8798]: https://www.rfc-editor.org/rfc/rfc8798
[rfc9100]: https://www.rfc-editor.org/rfc/rfc9100
[adr-1]: https://github.com/jsenml/jsenml-api/blob/main/docs/adr/0001-accept-any-base-version.md
[adr-2]: https://github.com/jsenml/jsenml-api/blob/main/docs/adr/0002-keep-record-order-in-resolve.md
[adr-3]: https://github.com/jsenml/jsenml-api/blob/main/docs/adr/0003-base-value-without-value-field.md
[adr-4]: https://github.com/jsenml/jsenml-api/blob/main/docs/adr/0004-resolve-base-extensions-with-handlers.md
