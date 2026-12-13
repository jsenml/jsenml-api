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
import java.util.Arrays;
import java.util.Base64;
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
  private final @Nullable Integer baseVersion;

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

  /** Data Value, octets. */
  private final byte @Nullable [] dataValue;

  /** Sum. */
  private final @Nullable Double sum;

  /** Time, in seconds. */
  private final @Nullable Double time;

  /** Update Time, in seconds. */
  private final @Nullable Double updateTime;

  /** Extension fields. */
  private final SenmlExtensions extensions;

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
   * Returns the Base Name ({@code bn}).
   *
   * @return base name or {@code null} if absent
   */
  public @Nullable String getBaseName() {
    return baseName;
  }

  /**
   * Returns the Base Time ({@code bt}).
   *
   * @return base time or {@code null} if absent
   */
  public @Nullable Double getBaseTime() {
    return baseTime;
  }

  /**
   * Returns the Base Unit ({@code bu}).
   *
   * @return base unit or {@code null} if absent
   */
  public @Nullable String getBaseUnit() {
    return baseUnit;
  }

  /**
   * Returns the Base Value ({@code bv}).
   *
   * @return base value or {@code null} if absent
   */
  public @Nullable Double getBaseValue() {
    return baseValue;
  }

  /**
   * Returns the Base Sum ({@code bs}).
   *
   * @return base sum or {@code null} if absent
   */
  public @Nullable Double getBaseSum() {
    return baseSum;
  }

  /**
   * Returns the Base Version ({@code bver}).
   *
   * @return base version or {@code null} if absent
   */
  public @Nullable Integer getBaseVersion() {
    return baseVersion;
  }

  /**
   * Returns the Name ({@code n}).
   *
   * @return name or {@code null} if absent
   */
  public @Nullable String getName() {
    return name;
  }

  /**
   * Returns the Unit ({@code u}).
   *
   * @return unit or {@code null} if absent
   */
  public @Nullable String getUnit() {
    return unit;
  }

  /**
   * Returns the numeric Value ({@code v}).
   *
   * @return value or {@code null} if absent
   */
  public @Nullable Double getValue() {
    return value;
  }

  /**
   * Returns the String Value ({@code vs}).
   *
   * @return string value or {@code null} if absent
   */
  public @Nullable String getStringValue() {
    return stringValue;
  }

  /**
   * Returns the Boolean Value ({@code vb}).
   *
   * @return boolean value or {@code null} if absent
   */
  public @Nullable Boolean getBooleanValue() {
    return booleanValue;
  }

  /**
   * Returns the Data Value ({@code vd}): octets.
   *
   * @return copy of the data value or {@code null} if absent
   */
  public byte @Nullable [] getDataValue() {
    return dataValue != null ? dataValue.clone() : null;
  }

  /**
   * Returns the Sum ({@code s}).
   *
   * @return sum or {@code null} if absent
   */
  public @Nullable Double getSum() {
    return sum;
  }

  /**
   * Returns the Time ({@code t}).
   *
   * @return time or {@code null} if absent
   */
  public @Nullable Double getTime() {
    return time;
  }

  /**
   * Returns the Update Time ({@code ut}).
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
   * Compares this record with another object by value: every base field, regular field and
   * extension must be equal, octets by content.
   *
   * @param obj object to compare with
   * @return {@code true} if {@code obj} is a record with the same fields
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
    return Objects.equals(baseName, other.getBaseName())
        && Objects.equals(baseTime, other.getBaseTime())
        && Objects.equals(baseUnit, other.getBaseUnit())
        && Objects.equals(baseValue, other.getBaseValue())
        && Objects.equals(baseSum, other.getBaseSum())
        && Objects.equals(baseVersion, other.getBaseVersion())
        && Objects.equals(name, other.getName())
        && Objects.equals(unit, other.getUnit())
        && Objects.equals(value, other.getValue())
        && Objects.equals(stringValue, other.getStringValue())
        && Objects.equals(booleanValue, other.getBooleanValue())
        && Arrays.equals(dataValue, other.getDataValue())
        && Objects.equals(sum, other.getSum())
        && Objects.equals(time, other.getTime())
        && Objects.equals(updateTime, other.getUpdateTime())
        && extensions.equals(other.getExtensions());
  }

  /**
   * Returns a hash code consistent with {@link #equals(Object)}.
   *
   * @return hash code of all fields and extensions
   */
  @Override
  public int hashCode() {
    return Objects.hash(
        baseName,
        baseTime,
        baseUnit,
        baseValue,
        baseSum,
        baseVersion,
        name,
        unit,
        value,
        stringValue,
        booleanValue,
        Arrays.hashCode(dataValue),
        sum,
        time,
        updateTime,
        extensions);
  }

  /**
   * Returns the present fields with their SenML labels, e.g. {@code SenmlRecord[n=temp, u=Cel,
   * v=21.5]}, for logging only.
   *
   * @return text describing this record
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
      append(joiner, SenmlTextFormat.DATA_VALUE, SenmlTextFormat.formatBytes(dataValue));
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
    private @Nullable Integer baseVersion;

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

    /** Data Value, octets. */
    private byte @Nullable [] dataValue;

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
     * Sets the Base Name ({@code bn}).
     *
     * @param baseName base name or {@code null} to clear
     * @return this builder
     */
    public Builder baseName(@Nullable String baseName) {
      this.baseName = baseName;
      return this;
    }

    /**
     * Sets the Base Time ({@code bt}).
     *
     * @param baseTime finite base time or {@code null} to clear
     * @return this builder
     */
    public Builder baseTime(@Nullable Number baseTime) {
      this.baseTime = toFiniteDouble(SenmlTextFormat.BASE_TIME, baseTime);
      return this;
    }

    /**
     * Sets the Base Unit ({@code bu}).
     *
     * @param baseUnit base unit or {@code null} to clear
     * @return this builder
     */
    public Builder baseUnit(@Nullable String baseUnit) {
      this.baseUnit = baseUnit;
      return this;
    }

    /**
     * Sets the Base Value ({@code bv}).
     *
     * @param baseValue finite base value or {@code null} to clear
     * @return this builder
     */
    public Builder baseValue(@Nullable Number baseValue) {
      this.baseValue = toFiniteDouble(SenmlTextFormat.BASE_VALUE, baseValue);
      return this;
    }

    /**
     * Sets the Base Sum ({@code bs}).
     *
     * @param baseSum finite base sum or {@code null} to clear
     * @return this builder
     */
    public Builder baseSum(@Nullable Number baseSum) {
      this.baseSum = toFiniteDouble(SenmlTextFormat.BASE_SUM, baseSum);
      return this;
    }

    /**
     * Sets the Base Version ({@code bver}).
     *
     * @param baseVersion base version or {@code null} to clear
     * @return this builder
     */
    public Builder baseVersion(@Nullable Integer baseVersion) {
      this.baseVersion = baseVersion;
      return this;
    }

    /**
     * Sets the Name ({@code n}).
     *
     * @param name name or {@code null} to clear
     * @return this builder
     */
    public Builder name(@Nullable String name) {
      this.name = name;
      return this;
    }

    /**
     * Sets the Unit ({@code u}).
     *
     * @param unit unit or {@code null} to clear
     * @return this builder
     */
    public Builder unit(@Nullable String unit) {
      this.unit = unit;
      return this;
    }

    /**
     * Sets the numeric Value ({@code v}).
     *
     * @param value finite value or {@code null} to clear
     * @return this builder
     */
    public Builder value(@Nullable Number value) {
      this.value = toFiniteDouble(SenmlTextFormat.VALUE, value);
      return this;
    }

    /**
     * Sets the String Value ({@code vs}).
     *
     * @param stringValue string value or {@code null} to clear
     * @return this builder
     */
    public Builder stringValue(@Nullable String stringValue) {
      this.stringValue = stringValue;
      return this;
    }

    /**
     * Sets the Boolean Value ({@code vb}).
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
      if (dataValue == null) {
        this.dataValue = null;
        return this;
      }
      try {
        this.dataValue = Base64.getUrlDecoder().decode(dataValue);
      } catch (IllegalArgumentException e) {
        throw new IllegalArgumentException(
            "SenML field '"
                + SenmlTextFormat.DATA_VALUE
                + "' must be base64url, got '"
                + dataValue
                + "'",
            e);
      }
      return this;
    }

    /**
     * Sets the Data Value ({@code vd}). The array is copied.
     *
     * @param dataValue data value or {@code null} to clear
     * @return this builder
     */
    public Builder dataValue(byte @Nullable [] dataValue) {
      this.dataValue = dataValue != null ? dataValue.clone() : null;
      return this;
    }

    /**
     * Sets the Sum ({@code s}).
     *
     * @param sum finite sum or {@code null} to clear
     * @return this builder
     */
    public Builder sum(@Nullable Number sum) {
      this.sum = toFiniteDouble(SenmlTextFormat.SUM, sum);
      return this;
    }

    /**
     * Sets the Time ({@code t}).
     *
     * @param time finite time or {@code null} to clear
     * @return this builder
     */
    public Builder time(@Nullable Number time) {
      this.time = toFiniteDouble(SenmlTextFormat.TIME, time);
      return this;
    }

    /**
     * Sets the Update Time ({@code ut}).
     *
     * @param updateTime finite update time or {@code null} to clear
     * @return this builder
     */
    public Builder updateTime(@Nullable Number updateTime) {
      this.updateTime = toFiniteDouble(SenmlTextFormat.UPDATE_TIME, updateTime);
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
     * Sets an octets extension field, replacing any previous extension of given name. The array is
     * copied.
     *
     * @param name extension name, see {@link SenmlExtensions#isValidName(String)}
     * @param value value
     * @return this builder
     * @throws IllegalArgumentException if the name is not a valid extension name
     */
    public Builder extension(String name, byte[] value) {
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
     * Returns the fields set so far in the format of {@link SenmlRecord#toString()}, for logging
     * only.
     *
     * @return text describing this builder
     */
    @Override
    public String toString() {
      return new SenmlRecord(this).toString("SenmlRecord.Builder");
    }

    /**
     * Converts a number to {@code double}. A {@link Float} is converted through its decimal
     * representation, so that e.g. {@code 23.1f} becomes {@code 23.1} rather than {@code
     * 23.100000381469727}, as plain widening would give. Other types are converted with {@link
     * Number#doubleValue()}. Non-finite values are kept as-is.
     *
     * @param value value to convert
     * @return converted value
     */
    static double toDouble(Number value) {
      if (value instanceof Float) {
        return Double.parseDouble(value.toString());
      }
      return value.doubleValue();
    }

    private static @Nullable Double toFiniteDouble(String label, @Nullable Number number) {
      if (number == null) {
        return null;
      }
      double result = toDouble(number);
      if (!Double.isFinite(result)) {
        throw new IllegalArgumentException(
            "SenML field '" + label + "' must be finite, got " + number);
      }
      return result;
    }
  }
}
