# Model

The model lives in `jsenml-api` (package `io.github.jsenml`) and has no serialization dependencies. All types are
immutable, thread-safe and `Serializable`; they are final classes created through builders and static factories.

## Pack

`SenmlPack` is an ordered list of records ([RFC 8428, Section 4][rfc-4]). It implements `Iterable<SenmlRecord>`.

Creating packs:

- `SenmlPack.of(record, ...)` and `SenmlPack.of(collection)` - from records, in the given order;
- `SenmlPack.of()` - the shared empty pack;
- `SenmlPack.builder()` - `add(record)`, `addAll(records)`, `build()`;
- `SenmlPack.collector()` - a `Collector` for streams, e.g.
  `pack.stream().filter(r -> "Cel".equals(r.getUnit())).collect(SenmlPack.collector())`.

Reading packs:

- `getRecords()`, `get(index)`, `getFirst()`, `getLast()`, `size()`, `isEmpty()`, `stream()`;
- `isResolved()` - whether the pack is already in resolved form;
- `resolve()`, `resolve(options)` - the equivalent pack in resolved form, see [Resolution](./Resolution.md).
- `sortedByTime()`, `sorted(keyExtractor)` - the pack with records sorted (stable), only for a pack in resolved form,
  see [Resolution](./Resolution.md#chronological-order).

## Record

`SenmlRecord` holds base fields, which apply to this record and all following records of the pack until overridden,
and regular fields, which apply to this record only. Every field is optional. Getters return `null` for absent fields:

- **Base fields:**
  - `getBaseName()` (`bn`) - prefix of names of this and following records;
  - `getBaseTime()` (`bt`) - added to times;
  - `getBaseUnit()` (`bu`) - default unit;
  - `getBaseValue()` (`bv`) - added to numeric values;
  - `getBaseSum()` (`bs`) - added to sums;
  - `getBaseVersion()` (`bver`) - SenML version as a `Long`, 10 by default.
- **Regular fields:**
  - `getName()` (`n`), `getUnit()` (`u`);
  - value fields: `getValue()` (`v`, number), `getStringValue()` (`vs`), `getBooleanValue()` (`vb`), `getDataValue()`
    (`vd`, octets as a `DataValue`);
  - `getSum()` (`s`), `getTime()` (`t`), `getUpdateTime()` (`ut`).
- **Extensions:** `getExtensions()`, see [Extensions](#extensions).

`hasBaseFields()` tells whether any of `bn`, `bt`, `bu`, `bv`, `bs`,
`bver` or a base extension is present.

Numeric fields are `Double` and must be finite. Records are not checked against cross-field rules (a single value
field, a name present) when built, so any pack received on the wire can be represented as-is; [resolving](./Resolution.md)
validates them.

## Extensions

Fields other than those of [RFC 8428][rfc-8428] are extensions ([Section 4.4][rfc-4-4]). `SenmlExtension` is a label with
a value, which is a string, a number (`Double`, finite), a boolean or a `DataValue`:

```java
SenmlExtension extension = SenmlExtension.of("x", 1.5);
extension.getLabel();        // "x"
extension.getNumberValue();  // 1.5; the other typed getters return null
extension.getValue();        // the value as an Object
```

A label starting with `b` makes a base extension (`isBase()`), a label ending with `_` a mandatory one
(`isMandatory()`); `bfoo_` is both. Labels follow the CDDL of [RFC 8428, Section 11][rfc-11]: letters, digits and
`- _ : .`, starting with a letter or a digit, and a label starting with `b` needs at least one more character. The labels
of RFC 8428 fields (`bn`, `v`, ...) and any other label are rejected with `IllegalArgumentException`.

`SenmlExtensions` is an immutable set of extensions with one per label, in the order they were added:
`get(label)`, `contains(label)`, `labels()`, `asMap()`, `size()`, `isEmpty()` and iteration. It is created with
`SenmlExtensions.builder()`; adding an extension with a label already present replaces it in place.

```java
SenmlRecord record =
    SenmlRecord.builder()
        .name("temp")
        .value(21.5)
        .extension(SenmlExtension.of("x", "note"))
        .build();
```

`SenmlRecord.Builder` has `extension(extension)` and `extensions(extensions)`; `null` clears them. How extensions are
resolved and validated is described in [Resolution](./Resolution.md#extensions).

## Builders

`SenmlRecord.builder()` creates a record, `record.toBuilder()` a modified copy:

```java
SenmlRecord record =
    SenmlRecord.builder()
        .name("temp")
        .unit("Cel")
        .value(21.5)
        .time(1_700_000_000)
        .build();

SenmlRecord warmer = record.toBuilder().value(22.0).build();
```

Builder rules:

- Setters accept `null` to clear a field.
- Numeric setters accept any `Number`, converted to `double`: `Float` through its decimal representation (`23.1f`
  becomes `23.1`), other types with `Number.doubleValue()`, so `long` values beyond ±2^53 or `BigDecimal` values may
  lose precision. Infinite and NaN values are rejected with `IllegalArgumentException`.
- `dataValue(String)` takes base64url text (padding optional); `dataValue(DataValue)` takes octets,
  see [Octets](#octets).
- Builders are mutable and not thread-safe; built records are immutable.

## Equality and text

Packs and records implement `equals` and `hashCode` by value, so packs with the same content are equal. `toString()` lists present fields with their SenML labels, e.g.
`SenmlRecord[n=temp, u=Cel, v=21.5]`.

## Octets

`DataValue` holds the octets of a Data Value. It is immutable as long as the array passed to
`DataValue.wrap(byte[])` is not modified afterwards, which does not copy it; `DataValue.copyOf(byte[])` copies, and
`DataValue.fromBase64(String)` decodes base64url text (padding optional).

`DataValue.empty()` is the shared empty value, which every factory returns for zero octets. `DataValue.readFrom(InputStream, int)`
reads an exact number of octets from a stream.

Octets are read with `size()`, `byteAt(int)`, `toByteArray()` (a copy), `copyTo(byte[], int)` and
`copyTo(byte[], int, int)` (the first octets), `writeTo(OutputStream)` and `asReadOnlyByteBuffer()`; `toBase64()` returns
unpadded base64url text, as in the text representations.

## Labels and number format

`SenmlTextFormat` holds the labels of the text representation (`SenmlTextFormat.BASE_NAME` is `"bn"`, ...), number
formatting (`formatNumber`), base64url formatting of octets (`formatBytes`) and `isMandatoryToUnderstand(label)`.

## Exceptions

All exceptions extend `SenmlException` (a `RuntimeException`):

- `SenmlCodecException` - encoding or decoding a pack failed, e.g. malformed input;
- `SenmlViolationException` - a pack breaks SenML rules, thrown by `resolve`, see [Resolution](./Resolution.md).

Invalid builder arguments throw `IllegalArgumentException`.

[rfc-4]: https://www.rfc-editor.org/rfc/rfc8428#section-4
[rfc-4-4]: https://www.rfc-editor.org/rfc/rfc8428#section-4.4
[rfc-11]: https://www.rfc-editor.org/rfc/rfc8428#section-11
[rfc-8428]: https://www.rfc-editor.org/rfc/rfc8428
