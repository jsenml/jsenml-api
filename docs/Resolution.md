# Resolution

Received packs are usually compact: base fields shared by several records, relative times, a base value added to
values. `SenmlPack.resolve` returns the equivalent pack in resolved form ([RFC 8428, Section 4.6][rfc-4-6]), where
every record stands on its own, and validates every record on the way.

## Rules

In resolved form, base fields (except Base Version) are applied to and removed from each record:

- base name is prepended to the name;
- base unit fills a missing unit;
- base value is added to the numeric value, and a record without any value field gets the base value as its value, as
  the RFC counts a missing value as zero (Section 4.5.4); a record with a string, boolean or data value gets no numeric
  value, as it would have two value fields;
- base sum and sum are added together, a missing one counting as zero, so a record with base sum in effect but no sum
  of its own resolves to the base sum (RFC 8428, Section 4.5.4);
- base time is added to the time;
- relative times (below 2^28, about 8.5 years) are converted to absolute times relative to "now"
  ([RFC 8428, Section 4.5.3][rfc-4-5-3]); a record without time and base time is a measurement taken "now".

Additions are done in decimal and rounded to `double` once, so `0.1 + 0.2` resolves to `0.3`.

Base Version is not a value to apply: a non-default version (other than 10) is kept on every resolved record, the
default one is dropped. Like other base fields, a Base Version applies from its record on, until the next one.

`resolve` deliberately accepts any version, so that applications can build their own SenML-based models on it (e.g.
feature bits of [RFC 9100][rfc-9100]). RFC 8428, Section 4.4 requires a recipient not to use a pack of a version it
does not understand, and all records of a pack to have the same version - checking that is up to the application,
e.g. with `getBaseVersion()` of resolved records.

```java
SenmlPack pack =
    SenmlPack.of(
        SenmlRecord.builder()
            .baseName("urn:dev:ow:10e2073a01080063:")
            .baseTime(1.320067464e9)
            .baseUnit("%RH")
            .value(20)
            .build(),
        SenmlRecord.builder().unit("lon").value(24.30621).build(),
        SenmlRecord.builder().name("temp").unit("Cel").time(60).value(23.1).build());

SenmlPack resolved = pack.resolve();

// urn:dev:ow:10e2073a01080063:     %RH  t=1.320067464E9  v=20.0   (name is the base name alone)
// urn:dev:ow:10e2073a01080063:     lon  t=1.320067464E9  v=24.30621
// urn:dev:ow:10e2073a01080063:temp Cel  t=1.320067524E9  v=23.1
```

## Time and options

Relative times need "now", and names and value fields can be validated strictly. These are settings of
`SenmlResolveOptions`, which `resolve(options)` takes; `resolve()` uses the defaults - "now" is the moment of resolving,
any non-empty name and any number of value fields, including none, are accepted:

```java
SenmlPack resolved =
    pack.resolve(
        SenmlResolveOptions.builder()
            .now(receivedAt)                  // or .clock(clock); default: the moment of resolving
            .namesRuleStrict(true)            // default: any non-empty name is accepted
            .singleValueRuleStrict(true)      // default: any number of value fields is accepted
            .missingValueRuleStrict(true)     // default: a record may have neither a value nor a sum
            .mandatoryExtension("x_")         // default: no mandatory extension is understood
            .baseExtension("bscale", BaseExtensionMode.COMBINE) // default: the mode below
            .defaultBaseExtensionMode(BaseExtensionMode.DEFAULT) // default: base extension fills in a missing one
            .build());
```

`now(Instant)` and `clock(Clock)` set the same thing, the last one called wins; a clock is read exactly once per resolving, also when the pack has no relative times.
A clock has to be serializable for the options to be. `resolve(Instant now)` is a shortcut for the common case of setting only "now", e.g. `pack.resolve(receivedAt)`.
New settings are added to the options, not as more overloads of `resolve`.

With `namesRuleStrict(true)`, every resolved name must match `[A-Za-z0-9][A-Za-z0-9-:./_]*` ([RFC 8428, Section 4.5.1][rfc-4-5-1]),
otherwise `resolve` reports `invalid_name`; in particular, a name starting with `/` is rejected. An empty name is
reported as `invalid_name` regardless of this setting.

## Validation

Every resolved record must have:

- a name that is not empty (see `namesRuleStrict` below for a stricter check);
- with `singleValueRuleStrict(true)`, at most one value field (`v`, `vs`, `vb`, `vd`);
- with `missingValueRuleStrict(true)`, a value field, unless it has a sum ([RFC 8428, Section 4.2][rfc-4-2]);
- finite resolved numbers (adding base fields must not overflow);
- only mandatory extensions the application understands, see [Extensions](#extensions).

A record made only of base fields (e.g. `{"bn":"urn:dev:ow:10e2073a01080063:","bt":1.320067464e+09}`) has neither a
value nor a sum (and no Base Value to become one), so with `missingValueRuleStrict(true)` `resolve` rejects it with
`no value field (v, vs, vb, vd) and no sum (s)`, even though the base fields would apply to the records after it. [RFC 8428, Section 4.2][rfc-4-2] requires a value or a sum in every record, and Section 4.6 resolves
each record on its own without dropping any, so the RFC has no notion of a record that only carries base fields. Some
devices send such a record first; without `missingValueRuleStrict(true)` `resolve` keeps it as a record without a value, and
with it the base fields have to be moved into the first record that has a value.

Validation does not stop at the first problem. `SenmlViolationException.getViolations()` lists all violations of all
records in pack order, each with `getRecordIndex()`, a stable `getCode()` and a human-readable `getMessage()`:

```java
try {
    SenmlPack resolved = pack.resolve();
} catch (SenmlViolationException e) {
    for (SenmlViolation violation : e.getViolations()) {
        log.warn("record {}: {}", violation.getRecordIndex(), violation.getMessage());
    }
}
```

Codes are string constants of `SenmlResolution`, not an enum, in lower case with underscores (`<violation_name>`). New ones
can be added without breaking callers; treat a code you do not know as an unspecific violation:

| Constant                      | Code                          | Rule broken                                                          |
|-------------------------------|-------------------------------|----------------------------------------------------------------------|
| `INVALID_NAME`                | `invalid_name`                | resolved name is empty, or invalid with `namesRuleStrict(true)`      |
| `MULTIPLE_VALUE_FIELDS`       | `multiple_value_fields`       | more than one value field (only with `singleValueRuleStrict(true)`)  |
| `MISSING_VALUE`               | `missing_value`               | neither a value nor a sum (only with `missingValueRuleStrict(true)`) |
| `UNKNOWN_MANDATORY_EXTENSION` | `unknown_mandatory_extension` | mandatory extension not declared in the options                      |
| `UNSUPPORTED_MANDATORY_EXTENSION` | `unsupported_mandatory_extension` | understood mandatory base extension that no provider applies |
| `INVALID_BASE_EXTENSION_TYPE` | `invalid_base_extension_type` | value of a base extension or of its extension does not fit the mode |
| `EXTENSION_NOT_FINITE`        | `extension_not_finite`        | extension is not finite after adding its base extension              |
| `VALUE_NOT_FINITE`            | `value_not_finite`            | resolved value is not finite                                         |
| `SUM_NOT_FINITE`              | `sum_not_finite`              | resolved sum is not finite                                           |
| `TIME_NOT_FINITE`             | `time_not_finite`             | resolved time is not finite                                          |

```java
boolean missingValue = e.getViolations().stream()
        .anyMatch(v -> v.getCode().equals(SenmlResolution.MISSING_VALUE));
```

The message text may change and the exception message is derived from it, so neither is meant to be parsed.

## Extensions

A label ending with `_` is mandatory to understand, and a pack with one the recipient does not understand has to be
rejected ([RFC 8428, Section 4.4][rfc-4-4]). Formats decode such fields like any other, and `resolve` does the rejecting:
a record with a mandatory extension that is not declared with `mandatoryExtension(label)` is reported as
`unknown_mandatory_extension`, one violation per label. A declared label also covers its base extension, as base labels
are the regular ones with a `b`: `mandatoryExtension("foo_")` understands `foo_` and `bfoo_`. The label has to be a
regular one, so `mandatoryExtension("bfoo_")` is rejected. The check covers base and regular extensions and also a pack
that is already in resolved form. Other extensions are not validated.

Base extensions (a label starting with `b`) apply to the records following them, until a later record sets them again,
but the library cannot know how, so it applies only those whose label is set in the options with
`baseExtension(baseLabel, mode)`. The mode acts on the extension with the label without the `b`, so `bscale` acts on
`scale`:

| Mode       | Resolved extension                                                                       | Values        |
|------------|------------------------------------------------------------------------------------------|---------------|
| `DEFAULT`  | base value, if the record has no extension of its own, like `bu`; the default mode of a base extension that has none set | any           |
| `COMBINE`  | base value combined with the one of the record, like `bn` and `bv`; alone if none       | see below     |
| `PROVIDER` | what a `SenmlExtensionHandler` of a provider returns, see below                          | any           |

```json
[{"bscale": 10, "n": "a", "v": 1}, {"n": "b", "v": 2, "scale": 5}, {"n": "c", "v": 3}]
```

`COMBINE` joins two strings, the base one first, and adds two numbers in decimal. With
`baseExtension("bscale", COMBINE)` the records resolve to `scale` 10, 15 and 10. Other types, and a base value and a
record value of different types, are reported as `invalid_base_extension_type`, and a sum that overflows as
`extension_not_finite`. Resolved records
have no base extensions. A base extension without a mode of its own is applied with the default mode, which is
`DEFAULT` unless `defaultBaseExtensionMode` sets another, so an unknown one is taken as it is. With `PROVIDER` as the
default, every base extension is left to the providers. Only a label that cannot be a regular one is dropped, e.g. `bbar`, as `bar` would be a base label itself. A mandatory
base extension has to be understood too: `bloc_` needs `mandatoryExtension("loc_")`, which also covers `loc_`.

The mode `PROVIDER` leaves the resolving to a `SenmlExtensionHandler`, which a `SenmlExtensionHandlerProvider` (package
`io.github.jsenml.spi`) creates for every resolving. Providers are found with `ServiceLoader` (the context class loader,
falling back to the class loader of the library), declared with
`provides io.github.jsenml.spi.SenmlExtensionHandlerProvider with ...` or in
`META-INF/services/io.github.jsenml.spi.SenmlExtensionHandlerProvider`:

```java
public final class ScaleHandlerProvider implements SenmlExtensionHandlerProvider {

    @Override
    public boolean supports(String label) {
        return label.equals("bscale");
    }

    @Override
    public SenmlExtensionHandler create(String label) {
        return new SenmlExtensionHandler() {
            private Double factor;

            @Override
            public SenmlExtension resolve(SenmlExtension extension, SenmlExtension baseExtension) {
                if (baseExtension != null) {
                    factor = baseExtension.getNumberValue();
                }
                if (factor == null || extension == null || extension.getNumberValue() == null) {
                    return null;
                }
                return SenmlExtension.of("scale", factor * extension.getNumberValue());
            }
        };
    }
}
```

It is used with `baseExtension("bscale", BaseExtensionMode.PROVIDER)`, where `BaseExtensionMode` is `SenmlResolveOptions.BaseExtensionMode`. Without that, a provider is not asked.

The provider holds no state, as it may be used by several threads. `create(label)` is called once per base label for every
resolving, for the first provider that supports it, and the handler it returns holds the state of that resolving. The
handler gets the extension of each record with the label without the `b` and the base extension of that record, either
of them `null` if the record has none, from the first record with the base extension. It returns the extension of the
resolved record, which has to have the label without the `b` or `resolve` throws `IllegalStateException`, or `null` to
leave the record as it is. Exceptions of a handler are not caught.

Providers are looked up only when a record has a base extension set to `PROVIDER`. One that no provider supports is
dropped from resolved records, unless it is mandatory and understood, which is reported as
`unsupported_mandatory_extension`.

## Chronological order

Resolved form also needs records in chronological order ([RFC 8428, Section 4.6][rfc-4-6]). `resolve` keeps the order
of the received pack, so sort the resolved pack when the order matters:

```java
SenmlPack chronological = pack.resolve().sortedByTime();
```

`sortedByTime()` is a shortcut of `sorted(SenmlRecord::getTime)`; `sorted` takes any key, records with a `null` key
come first. Both are stable: records with equal keys keep their order. Sorting is only allowed on a pack in resolved
form and throws `IllegalStateException` otherwise, as base fields apply to the records following them and reordering
would change their meaning. In resolved form every record has an absolute time, as a missing one resolves to "now".

## Resolved form

`isResolved()` tells whether a pack is already in resolved form: no record has base fields, every
record has an absolute time, and a non-default Base Version is present in every record. Resolving such a pack returns it
as is. Resolved form does not imply validity - only `resolve` validates records - nor chronological order, see
[Chronological order](#chronological-order).

[rfc-4-2]: https://www.rfc-editor.org/rfc/rfc8428#section-4.2
[rfc-4-4]: https://www.rfc-editor.org/rfc/rfc8428#section-4.4
[rfc-4-5-1]: https://www.rfc-editor.org/rfc/rfc8428#section-4.5.1
[rfc-4-5-3]: https://www.rfc-editor.org/rfc/rfc8428#section-4.5.3
[rfc-4-6]: https://www.rfc-editor.org/rfc/rfc8428#section-4.6
[rfc-9100]: https://www.rfc-editor.org/rfc/rfc9100
