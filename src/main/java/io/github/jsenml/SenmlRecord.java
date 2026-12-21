/*
 * Copyright 2026-present the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.jsenml;

import java.io.Serializable;
import java.util.Objects;
import java.util.StringJoiner;
import org.jspecify.annotations.Nullable;

/**
 * Immutable SenML Record, as defined in <a href="https://www.rfc-editor.org/rfc/rfc8428#section-4">
 * RFC 8428, Section 4</a>.
 *
 * <p>A record holds base fields (applying to this and all following records within a {@link
 * SenmlPack}) and regular fields (applying to this record only). Every field is optional. Numeric
 * fields must be finite.
 *
 * <p>Most base fields have a regular counterpart: Base Name and Name, Base Time and Time, Base Unit
 * and Unit, Base Value and Value, Base Sum and Sum. The base field is a default carried along the
 * pack and the regular field is the part of this record alone; {@link SenmlPack#resolve()} combines
 * them, concatenating names, adding times, values and sums, and letting a unit override the base
 * unit. The remaining fields are the alternative value fields (String, Boolean and Data Value),
 * Update Time and Base Version.
 *
 * <p>Records are not validated against cross-field SenML rules (e.g. a single value field per
 * record) on construction, so that any wire-level pack can be represented as-is. Use {@link
 * SenmlPack#resolve()} to obtain validated, resolved records.
 *
 * <p>Use {@link #builder()} to create instances and {@link #toBuilder()} to derive modified copies.
 */
public final class SenmlRecord implements Serializable {

  private static final long serialVersionUID = 1L;

  /** Base Name, see RFC 8428, Section 4.1. */
  private final @Nullable String baseName;

  /** Base Time, in seconds. */
  private final @Nullable Double baseTime;

  /** Base Unit. */
  private final @Nullable String baseUnit;

  /** Base Value. */
  private final @Nullable Double baseValue;

  /** Base Sum. */
  private final @Nullable Double baseSum;

  /** Base Version. */
  private final @Nullable Long baseVersion;

  /** Name. */
  private final @Nullable String name;

  /** Unit. */
  private final @Nullable String unit;

  /** Value. */
  private final @Nullable Double value;

  /** String Value. */
  private final @Nullable String stringValue;

  /** Boolean Value. */
  private final @Nullable Boolean booleanValue;

  /** Data Value. */
  private final @Nullable DataValue dataValue;

  /** Sum. */
  private final @Nullable Double sum;

  /** Time, in seconds. */
  private final @Nullable Double time;

  /** Update Time, in seconds. */
  private final @Nullable Double updateTime;

  /** Extension fields. */
  private final SenmlExtensions extensions;

  /**
   * Cached {@link #hashCode()}, 0 until first computed. The race between threads is benign, like
   * {@code String.hash}, as the result is deterministic. Not serialized, so recomputed after
   * deserialization.
   */
  private transient int hash;

  /** Whether {@link #hashCode()} was computed and is 0, as {@link #hash} cannot tell. */
  private transient boolean hashIsZero;

  private SenmlRecord(SenmlRecord.Builder builder) {
    this.baseName = builder.baseName;
    this.baseTime = builder.baseTime;
    this.baseUnit = builder.baseUnit;
    this.baseValue = builder.baseValue;
    this.baseSum = builder.baseSum;
    this.baseVersion = builder.baseVersion;
    this.name = builder.name;
    this.unit = builder.unit;
    this.value = builder.value;
    this.stringValue = builder.stringValue;
    this.booleanValue = builder.booleanValue;
    this.dataValue = builder.dataValue;
    this.sum = builder.sum;
    this.time = builder.time;
    this.updateTime = builder.updateTime;
    this.extensions = builder.extensions.build();
  }

  /**
   * Creates a new, empty builder.
   *
   * @return new builder
   */
  public static SenmlRecord.Builder builder() {
    return new SenmlRecord.Builder();
  }

  /**
   * Creates a builder initialized with all fields of this record.
   *
   * @return new builder
   */
  public SenmlRecord.Builder toBuilder() {
    return new SenmlRecord.Builder(this);
  }

  /**
   * Returns the Base Name ({@code bn}): a string that is prepended to the {@linkplain #getName()
   * Name} of this record and of every following record of the pack, until another Base Name
   * replaces it. After resolving, the name of a record is its Base Name followed by its Name.
   *
   * @return base name or {@code null} if absent
   */
  public @Nullable String getBaseName() {
    return baseName;
  }

  /**
   * Returns the Base Time ({@code bt}): a number of seconds since {@code 1970-01-01T00:00Z} (Unix
   * time) that is added to the {@linkplain #getTime() Time} of this record and of every following
   * record of the pack, until another Base Time replaces it. It lets a pack state a timestamp once
   * and give each record only a small offset. The sum is interpreted like Time.
   *
   * @return base time or {@code null} if absent
   */
  public @Nullable Double getBaseTime() {
    return baseTime;
  }

  /**
   * Returns the Base Unit ({@code bu}): the unit that applies to this record and every following
   * record that has no {@linkplain #getUnit() Unit} of its own, until another Base Unit replaces
   * it. Units are symbols from the IANA SenML Units registry, such as {@code Cel} (degrees Celsius)
   * or {@code %RH} (relative humidity).
   *
   * @return base unit or {@code null} if absent
   */
  public @Nullable String getBaseUnit() {
    return baseUnit;
  }

  /**
   * Returns the Base Value ({@code bv}): a number that is added to the {@linkplain #getValue()
   * Value} of this record and of every following record of the pack, until another Base Value
   * replaces it. A record with no value field of its own ({@code v}, {@code vs}, {@code vb}, {@code
   * vd}) gets the Base Value as its Value when resolved.
   *
   * @return base value or {@code null} if absent
   */
  public @Nullable Double getBaseValue() {
    return baseValue;
  }

  /**
   * Returns the Base Sum ({@code bs}): a number that is added to the {@linkplain #getSum() Sum} of
   * this record and of every following record of the pack, until another Base Sum replaces it.
   *
   * @return base sum or {@code null} if absent
   */
  public @Nullable Double getBaseSum() {
    return baseSum;
  }

  /**
   * Returns the Base Version ({@code bver}): the version of the SenML format that the records are
   * written in. When absent, version 10, the one defined by RFC 8428, is assumed. The library
   * accepts any version, so that applications can build their own SenML-based formats; {@link
   * SenmlPack#resolve()} keeps a version other than 10 on every resolved record.
   *
   * @return base version or {@code null} if absent
   */
  public @Nullable Long getBaseVersion() {
    return baseVersion;
  }

  /**
   * Returns the Name ({@code n}): the name of the sensor or parameter that this record is a
   * measurement of, such as {@code voltage}. It is appended to the {@linkplain #getBaseName() Base
   * Name}, and the result identifies the measurement: records with the same resolved name form one
   * series. After resolving, the name must not be empty and may contain only letters, digits and
   * the characters {@code -:./_}, starting with a letter or a digit; {@link SenmlPack#resolve()}
   * checks that.
   *
   * @return name or {@code null} if absent
   */
  public @Nullable String getName() {
    return name;
  }

  /**
   * Returns the Unit ({@code u}): the unit of the Value and Sum of this record only, such as {@code
   * Cel} (degrees Celsius). When absent, the {@linkplain #getBaseUnit() Base Unit} applies.
   *
   * @return unit or {@code null} if absent
   */
  public @Nullable String getUnit() {
    return unit;
  }

  /**
   * Returns the numeric Value ({@code v}): the measured or set value, as a number. It is one of
   * four alternative value fields, with {@linkplain #getStringValue() String Value}, {@linkplain
   * #getBooleanValue() Boolean Value} and {@linkplain #getDataValue() Data Value}; a record should
   * have at most one of them, which {@link SenmlPack#resolve()} checks. After resolving, the
   * {@linkplain #getBaseValue() Base Value} is added.
   *
   * @return value or {@code null} if absent
   */
  public @Nullable Double getValue() {
    return value;
  }

  /**
   * Returns the String Value ({@code vs}): the measured or set value, as text. It is an alternative
   * to the numeric {@linkplain #getValue() Value}, Boolean Value and Data Value; a record should
   * have at most one value field.
   *
   * @return string value or {@code null} if absent
   */
  public @Nullable String getStringValue() {
    return stringValue;
  }

  /**
   * Returns the Boolean Value ({@code vb}): the measured or set value, as a flag, e.g. whether a
   * switch is on. It is an alternative to the numeric {@linkplain #getValue() Value}, String Value
   * and Data Value; a record should have at most one value field.
   *
   * @return boolean value or {@code null} if absent
   */
  public @Nullable Boolean getBooleanValue() {
    return booleanValue;
  }

  /**
   * Returns the Data Value ({@code vd}): the measured or set value, as arbitrary octets, which the
   * text format writes in base64url. It is an alternative to the numeric {@linkplain #getValue()
   * Value}, String Value and Boolean Value; a record should have at most one value field.
   *
   * @return data value or {@code null} if absent
   */
  public @Nullable DataValue getDataValue() {
    return dataValue;
  }

  /**
   * Returns the Sum ({@code s}): the integrated sum of the values over time, such as the total
   * energy consumed so far, in the unit of the record. A record may have a Sum along with a
   * {@linkplain #getValue() Value} or instead of it. After resolving, the {@linkplain #getBaseSum()
   * Base Sum} is added.
   *
   * @return sum or {@code null} if absent
   */
  public @Nullable Double getSum() {
    return sum;
  }

  /**
   * Returns the Time ({@code t}): when the value was measured, as a number of seconds since {@code
   * 1970-01-01T00:00Z} (Unix time), with fractions. After resolving, the {@linkplain #getBaseTime()
   * Base Time} is added. A resulting time below 2<sup>28</sup> seconds (about 8.5 years) is
   * relative to the moment of resolving, so {@code 0} means now and {@code -60} means a minute ago;
   * a record without a time is taken as now.
   *
   * @return time or {@code null} if absent
   */
  public @Nullable Double getTime() {
    return time;
  }

  /**
   * Returns the Update Time ({@code ut}): the period in seconds after which a new measurement of
   * this record's name is expected. A recipient may consider the value out of date once Time plus
   * Update Time has passed.
   *
   * @return update time or {@code null} if absent
   */
  public @Nullable Double getUpdateTime() {
    return updateTime;
  }

  /**
   * Returns whether this record carries any base field.
   *
   * @return {@code true} if any of {@code bn}, {@code bt}, {@code bu}, {@code bv}, {@code bs} or
   *     {@code bver} is present
   */
  public boolean hasBaseFields() {
    return baseName != null
        || baseTime != null
        || baseUnit != null
        || baseValue != null
        || baseSum != null
        || baseVersion != null;
  }

  /**
   * Returns extension fields of this record, i.e. fields not defined by RFC 8428.
   *
   * @return extensions, empty if there are none
   */
  public SenmlExtensions getExtensions() {
    return extensions;
  }

  /**
   * Indicates whether some other object is "equal to" this one.
   *
   * @param obj the reference object with which to compare
   * @return {@code true} if this object is the same as the {@code obj} argument; {@code false}
   *     otherwise
   */
  @Override
  public boolean equals(@Nullable Object obj) {
    if (this == obj) {
      return true;
    }
    if (!(obj instanceof SenmlRecord)) {
      return false;
    }
    SenmlRecord other = (SenmlRecord) obj;
    return Objects.equals(baseName, other.baseName)
        && Objects.equals(baseTime, other.baseTime)
        && Objects.equals(baseUnit, other.baseUnit)
        && Objects.equals(baseValue, other.baseValue)
        && Objects.equals(baseSum, other.baseSum)
        && Objects.equals(baseVersion, other.baseVersion)
        && Objects.equals(name, other.name)
        && Objects.equals(unit, other.unit)
        && Objects.equals(value, other.value)
        && Objects.equals(stringValue, other.stringValue)
        && Objects.equals(booleanValue, other.booleanValue)
        && Objects.equals(dataValue, other.dataValue)
        && Objects.equals(sum, other.sum)
        && Objects.equals(time, other.time)
        && Objects.equals(updateTime, other.updateTime)
        && extensions.equals(other.extensions);
  }

  /**
   * Returns a hash code value for the object.
   *
   * @return a hash code value for this object
   */
  @Override
  public int hashCode() {
    int h = hash;
    if (h == 0 && !hashIsZero) {
      h = computeHashCode();
      if (h == 0) {
        hashIsZero = true;
      } else {
        hash = h;
      }
    }
    return h;
  }

  /**
   * Returns a string representation of the object.
   *
   * @return a string representation of the object
   */
  @Override
  public String toString() {
    return toString("SenmlRecord");
  }

  String toString(String typeName) {
    StringJoiner joiner = new StringJoiner(", ", typeName + "[", "]");
    append(joiner, SenmlTextFormat.BASE_NAME, baseName);
    append(joiner, SenmlTextFormat.BASE_TIME, baseTime);
    append(joiner, SenmlTextFormat.BASE_UNIT, baseUnit);
    append(joiner, SenmlTextFormat.BASE_VALUE, baseValue);
    append(joiner, SenmlTextFormat.BASE_SUM, baseSum);
    append(joiner, SenmlTextFormat.BASE_VERSION, baseVersion);
    append(joiner, SenmlTextFormat.NAME, name);
    append(joiner, SenmlTextFormat.UNIT, unit);
    append(joiner, SenmlTextFormat.TIME, time);
    append(joiner, SenmlTextFormat.UPDATE_TIME, updateTime);
    append(joiner, SenmlTextFormat.VALUE, value);
    append(joiner, SenmlTextFormat.STRING_VALUE, stringValue);
    append(joiner, SenmlTextFormat.BOOLEAN_VALUE, booleanValue);
    if (dataValue != null) {
      append(joiner, SenmlTextFormat.DATA_VALUE, dataValue.toBase64());
    }
    append(joiner, SenmlTextFormat.SUM, sum);
    for (String extension : extensions.names()) {
      Object extensionValue = extensions.get(extension);
      if (extensionValue != null) {
        append(joiner, extension, SenmlExtensions.format(extensionValue));
      }
    }
    return joiner.toString();
  }

  private int computeHashCode() {
    int result = 1;
    result = 31 * result + Objects.hashCode(baseName);
    result = 31 * result + Objects.hashCode(baseTime);
    result = 31 * result + Objects.hashCode(baseUnit);
    result = 31 * result + Objects.hashCode(baseValue);
    result = 31 * result + Objects.hashCode(baseSum);
    result = 31 * result + Objects.hashCode(baseVersion);
    result = 31 * result + Objects.hashCode(name);
    result = 31 * result + Objects.hashCode(unit);
    result = 31 * result + Objects.hashCode(value);
    result = 31 * result + Objects.hashCode(stringValue);
    result = 31 * result + Objects.hashCode(booleanValue);
    result = 31 * result + Objects.hashCode(dataValue);
    result = 31 * result + Objects.hashCode(sum);
    result = 31 * result + Objects.hashCode(time);
    result = 31 * result + Objects.hashCode(updateTime);
    result = 31 * result + extensions.hashCode();
    return result;
  }

  private void append(StringJoiner joiner, String label, @Nullable Object value) {
    if (value != null) {
      joiner.add(label + "=" + value);
    }
  }

  /**
   * Mutable builder of {@link SenmlRecord} instances. Not thread-safe.
   *
   * <p>Numeric fields and extensions accept any {@link Number}, converted to {@code double}: {@link
   * Float} through its decimal representation (e.g. {@code 23.1f} becomes {@code 23.1}), other
   * types with {@link Number#doubleValue()}, so e.g. {@code long} values beyond
   * &plusmn;2<sup>53</sup> or {@link java.math.BigDecimal} values may lose precision.
   */
  public static final class Builder implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Base Name. */
    private @Nullable String baseName;

    /** Base Time, in seconds. */
    private @Nullable Double baseTime;

    /** Base Unit. */
    private @Nullable String baseUnit;

    /** Base Value. */
    private @Nullable Double baseValue;

    /** Base Sum. */
    private @Nullable Double baseSum;

    /** Base Version. */
    private @Nullable Long baseVersion;

    /** Name. */
    private @Nullable String name;

    /** Unit. */
    private @Nullable String unit;

    /** Value. */
    private @Nullable Double value;

    /** String Value. */
    private @Nullable String stringValue;

    /** Boolean Value. */
    private @Nullable Boolean booleanValue;

    /** Data Value. */
    private @Nullable DataValue dataValue;

    /** Sum. */
    private @Nullable Double sum;

    /** Time, in seconds. */
    private @Nullable Double time;

    /** Update Time, in seconds. */
    private @Nullable Double updateTime;

    /** Builder of extension fields. */
    private SenmlExtensions.Builder extensions = SenmlExtensions.builder();

    private Builder() {}

    private Builder(SenmlRecord record) {
      this.baseName = record.getBaseName();
      this.baseTime = record.getBaseTime();
      this.baseUnit = record.getBaseUnit();
      this.baseValue = record.getBaseValue();
      this.baseSum = record.getBaseSum();
      this.baseVersion = record.getBaseVersion();
      this.name = record.getName();
      this.unit = record.getUnit();
      this.value = record.getValue();
      this.stringValue = record.getStringValue();
      this.booleanValue = record.getBooleanValue();
      this.dataValue = record.getDataValue();
      this.sum = record.getSum();
      this.time = record.getTime();
      this.updateTime = record.getUpdateTime();
      this.extensions = record.getExtensions().toBuilder();
    }

    /**
     * Sets the Base Name ({@code bn}). See {@link SenmlRecord#getBaseName()} for the meaning.
     *
     * @param baseName base name or {@code null} to clear
     * @return this builder
     */
    public Builder baseName(@Nullable String baseName) {
      this.baseName = baseName;
      return this;
    }

    /**
     * Sets the Base Time ({@code bt}). See {@link SenmlRecord#getBaseTime()} for the meaning.
     *
     * @param baseTime finite base time or {@code null} to clear
     * @return this builder
     */
    public Builder baseTime(@Nullable Number baseTime) {
      this.baseTime = Numbers.toFiniteDouble(SenmlTextFormat.BASE_TIME, baseTime);
      return this;
    }

    /**
     * Sets the Base Unit ({@code bu}). See {@link SenmlRecord#getBaseUnit()} for the meaning.
     *
     * @param baseUnit base unit or {@code null} to clear
     * @return this builder
     */
    public Builder baseUnit(@Nullable String baseUnit) {
      this.baseUnit = baseUnit;
      return this;
    }

    /**
     * Sets the Base Value ({@code bv}). See {@link SenmlRecord#getBaseValue()} for the meaning.
     *
     * @param baseValue finite base value or {@code null} to clear
     * @return this builder
     */
    public Builder baseValue(@Nullable Number baseValue) {
      this.baseValue = Numbers.toFiniteDouble(SenmlTextFormat.BASE_VALUE, baseValue);
      return this;
    }

    /**
     * Sets the Base Sum ({@code bs}). See {@link SenmlRecord#getBaseSum()} for the meaning.
     *
     * @param baseSum finite base sum or {@code null} to clear
     * @return this builder
     */
    public Builder baseSum(@Nullable Number baseSum) {
      this.baseSum = Numbers.toFiniteDouble(SenmlTextFormat.BASE_SUM, baseSum);
      return this;
    }

    /**
     * Sets the Base Version ({@code bver}). See {@link SenmlRecord#getBaseVersion()} for the
     * meaning. Any integer that fits in a {@code long} is accepted, as versions of RFC 9100 reach
     * 2<sup>53</sup>-1.
     *
     * @param baseVersion integral base version or {@code null} to clear
     * @return this builder
     * @throws IllegalArgumentException if the number is not integral or does not fit in a {@code
     *     long}
     */
    public Builder baseVersion(@Nullable Number baseVersion) {
      this.baseVersion = Numbers.toLong(SenmlTextFormat.BASE_VERSION, baseVersion);
      return this;
    }

    /**
     * Sets the Name ({@code n}). See {@link SenmlRecord#getName()} for the meaning.
     *
     * @param name name or {@code null} to clear
     * @return this builder
     */
    public Builder name(@Nullable String name) {
      this.name = name;
      return this;
    }

    /**
     * Sets the Unit ({@code u}). See {@link SenmlRecord#getUnit()} for the meaning.
     *
     * @param unit unit or {@code null} to clear
     * @return this builder
     */
    public Builder unit(@Nullable String unit) {
      this.unit = unit;
      return this;
    }

    /**
     * Sets the numeric Value ({@code v}). See {@link SenmlRecord#getValue()} for the meaning.
     *
     * @param value finite value or {@code null} to clear
     * @return this builder
     */
    public Builder value(@Nullable Number value) {
      this.value = Numbers.toFiniteDouble(SenmlTextFormat.VALUE, value);
      return this;
    }

    /**
     * Sets the String Value ({@code vs}). See {@link SenmlRecord#getStringValue()} for the meaning.
     *
     * @param stringValue string value or {@code null} to clear
     * @return this builder
     */
    public Builder stringValue(@Nullable String stringValue) {
      this.stringValue = stringValue;
      return this;
    }

    /**
     * Sets the Boolean Value ({@code vb}). See {@link SenmlRecord#getBooleanValue()} for the
     * meaning.
     *
     * @param booleanValue boolean value or {@code null} to clear
     * @return this builder
     */
    public Builder booleanValue(@Nullable Boolean booleanValue) {
      this.booleanValue = booleanValue;
      return this;
    }

    /**
     * Sets the Data Value ({@code vd}) from base64url text. Padding is optional.
     *
     * @param dataValue base64url-encoded data value or {@code null} to clear
     * @return this builder
     * @throws IllegalArgumentException if the text is not valid base64url
     */
    public Builder dataValue(@Nullable String dataValue) {
      this.dataValue = dataValue != null ? DataValue.fromBase64(dataValue) : null;
      return this;
    }

    /**
     * Sets the Data Value ({@code vd}). See {@link SenmlRecord#getDataValue()} for the meaning.
     *
     * @param dataValue data value or {@code null} to clear
     * @return this builder
     */
    public Builder dataValue(@Nullable DataValue dataValue) {
      this.dataValue = dataValue;
      return this;
    }

    /**
     * Sets the Sum ({@code s}). See {@link SenmlRecord#getSum()} for the meaning.
     *
     * @param sum finite sum or {@code null} to clear
     * @return this builder
     */
    public Builder sum(@Nullable Number sum) {
      this.sum = Numbers.toFiniteDouble(SenmlTextFormat.SUM, sum);
      return this;
    }

    /**
     * Sets the Time ({@code t}). See {@link SenmlRecord#getTime()} for the meaning.
     *
     * @param time finite time or {@code null} to clear
     * @return this builder
     */
    public Builder time(@Nullable Number time) {
      this.time = Numbers.toFiniteDouble(SenmlTextFormat.TIME, time);
      return this;
    }

    /**
     * Sets the Update Time ({@code ut}). See {@link SenmlRecord#getUpdateTime()} for the meaning.
     *
     * @param updateTime finite update time or {@code null} to clear
     * @return this builder
     */
    public Builder updateTime(@Nullable Number updateTime) {
      this.updateTime = Numbers.toFiniteDouble(SenmlTextFormat.UPDATE_TIME, updateTime);
      return this;
    }

    /**
     * Sets a string extension field, replacing any previous extension of given name.
     *
     * @param name extension name, see {@link SenmlExtensions#isValidName(String)}
     * @param value value
     * @return this builder
     * @throws IllegalArgumentException if the name is not a valid extension name
     */
    public Builder extension(String name, String value) {
      extensions.put(name, value);
      return this;
    }

    /**
     * Sets a numeric extension field, replacing any previous extension of given name.
     *
     * @param name extension name, see {@link SenmlExtensions#isValidName(String)}
     * @param value finite value
     * @return this builder
     * @throws IllegalArgumentException if the name is not a valid extension name or the value is
     *     not finite
     */
    public Builder extension(String name, Number value) {
      extensions.put(name, value);
      return this;
    }

    /**
     * Sets a boolean extension field, replacing any previous extension of given name.
     *
     * @param name extension name, see {@link SenmlExtensions#isValidName(String)}
     * @param value value
     * @return this builder
     * @throws IllegalArgumentException if the name is not a valid extension name
     */
    public Builder extension(String name, boolean value) {
      extensions.put(name, value);
      return this;
    }

    /**
     * Sets an octets extension field, replacing any previous extension of given name.
     *
     * @param name extension name, see {@link SenmlExtensions#isValidName(String)}
     * @param value value
     * @return this builder
     * @throws IllegalArgumentException if the name is not a valid extension name
     */
    public Builder extension(String name, DataValue value) {
      extensions.put(name, value);
      return this;
    }

    /**
     * Removes extension field of given name, if present.
     *
     * @param name extension name
     * @return this builder
     */
    public Builder removeExtension(String name) {
      extensions.remove(name);
      return this;
    }

    /**
     * Replaces all extension fields with given ones.
     *
     * @param extensions new extensions
     * @return this builder
     */
    public Builder extensions(SenmlExtensions extensions) {
      this.extensions = extensions.toBuilder();
      return this;
    }

    /**
     * Creates an immutable {@link SenmlRecord} from the current state of this builder.
     *
     * @return new record
     */
    public SenmlRecord build() {
      return new SenmlRecord(this);
    }

    /**
     * Returns a string representation of the object.
     *
     * @return a string representation of the object
     */
    @Override
    public String toString() {
      return new SenmlRecord(this).toString("SenmlRecord.Builder");
    }
  }
}
