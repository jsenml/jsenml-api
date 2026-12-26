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
import org.jspecify.annotations.Nullable;

/**
 * Immutable name and value of a single extension field of a {@link SenmlRecord}, see {@link
 * SenmlExtensions}.
 *
 * <p>The value is a {@code String}, a finite {@code Double}, a {@code Boolean} or a {@link
 * DataValue}.
 */
public final class SenmlExtension implements Serializable {

  private static final long serialVersionUID = 1L;

  /** Name of the extension. */
  private final String name;

  /** Value of the extension, never {@code null}. */
  private final Object value;

  private SenmlExtension(String name, Object value) {
    this.name = name;
    this.value = value;
  }

  /**
   * Creates a string extension.
   *
   * @param name extension name, see {@link #isValidName(String)}
   * @param value value
   * @return new extension
   * @throws NullPointerException if the name or the value is {@code null}
   * @throws IllegalArgumentException if the name is not a valid extension name
   */
  public static SenmlExtension from(String name, String value) {
    requireValidName(name);
    Objects.requireNonNull(value, "'value' must not be null");
    return create(name, value);
  }

  /**
   * Creates a numeric extension, converting the value to {@code double} as described in {@link
   * SenmlRecord.Builder}.
   *
   * @param name extension name, see {@link #isValidName(String)}
   * @param value finite value
   * @return new extension
   * @throws NullPointerException if the name or the value is {@code null}
   * @throws IllegalArgumentException if the name is not a valid extension name or the value is not
   *     finite
   */
  public static SenmlExtension from(String name, Number value) {
    requireValidName(name);
    Objects.requireNonNull(value, "'value' must not be null");
    double number = Numbers.toDouble(value);
    if (!Double.isFinite(number)) {
      throw new IllegalArgumentException("Extension '" + name + "' must be finite, got " + value);
    }
    return create(name, number);
  }

  /**
   * Creates a boolean extension.
   *
   * @param name extension name, see {@link #isValidName(String)}
   * @param value value
   * @return new extension
   * @throws NullPointerException if the name is {@code null}
   * @throws IllegalArgumentException if the name is not a valid extension name
   */
  public static SenmlExtension from(String name, boolean value) {
    requireValidName(name);
    return create(name, value);
  }

  /**
   * Creates an octets extension.
   *
   * @param name extension name, see {@link #isValidName(String)}
   * @param value value
   * @return new extension
   * @throws NullPointerException if the name or the value is {@code null}
   * @throws IllegalArgumentException if the name is not a valid extension name
   */
  public static SenmlExtension from(String name, DataValue value) {
    requireValidName(name);
    Objects.requireNonNull(value, "'value' must not be null");
    return create(name, value);
  }

  /**
   * Returns whether given name can be used for an extension field: it must follow the SenML label
   * syntax ({@code [A-Za-z0-9][-_:.A-Za-z0-9]*}) and must not be a label registered by RFC 8428.
   *
   * @param name name to check
   * @return {@code true} if the name is a valid extension name
   */
  public static boolean isValidName(String name) {
    return SenmlTextFormat.isValidLabel(name) && SenmlTextFormat.isExtensionLabel(name);
  }

  /**
   * Returns the name of this extension.
   *
   * @return extension name
   */
  public String getName() {
    return name;
  }

  /**
   * Returns the value of this extension, as {@code String}, {@code Double}, {@code Boolean} or
   * {@link DataValue}.
   *
   * @return extension value
   */
  public Object getValue() {
    return value;
  }

  /**
   * Returns the value of this string extension.
   *
   * @return value
   * @throws IllegalStateException if the value is not a string
   */
  public String getStringValue() {
    return getValueAs(String.class);
  }

  /**
   * Returns the value of this numeric extension.
   *
   * @return value
   * @throws IllegalStateException if the value is not a number
   */
  public Double getNumberValue() {
    return getValueAs(Double.class);
  }

  /**
   * Returns the value of this boolean extension.
   *
   * @return value
   * @throws IllegalStateException if the value is not a boolean
   */
  public Boolean getBooleanValue() {
    return getValueAs(Boolean.class);
  }

  /**
   * Returns the value of this octets extension.
   *
   * @return value
   * @throws IllegalStateException if the value is not octets
   */
  public DataValue getDataValue() {
    return getValueAs(DataValue.class);
  }

  private <T> T getValueAs(Class<T> type) {
    if (!type.isInstance(value)) {
      throw new IllegalStateException(
          "Extension '"
              + name
              + "' is "
              + value.getClass().getSimpleName()
              + ", not "
              + type.getSimpleName());
    }
    return type.cast(value);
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
    if (!(obj instanceof SenmlExtension)) {
      return false;
    }
    SenmlExtension other = (SenmlExtension) obj;
    return name.equals(other.name) && value.equals(other.value);
  }

  /**
   * Returns a hash code value for the object.
   *
   * @return a hash code value for this object
   */
  @Override
  public int hashCode() {
    return Objects.hash(name, value);
  }

  /**
   * Returns a string representation of the object.
   *
   * @return a string representation of the object
   */
  @Override
  public String toString() {
    return "SenmlExtension[name=" + name + ", value=" + value + "]";
  }

  private static SenmlExtension create(String name, Object value) {
    return new SenmlExtension(name, value);
  }

  private static void requireValidName(String name) {
    Objects.requireNonNull(name, "'name' must not be null");
    if (!isValidName(name)) {
      throw new IllegalArgumentException("Name '" + name + "' is not a valid SenML extension name");
    }
  }
}
