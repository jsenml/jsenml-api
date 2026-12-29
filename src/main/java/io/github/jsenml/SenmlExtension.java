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

import static java.util.Collections.unmodifiableSet;

import java.io.Serializable;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Immutable extension field of a {@link SenmlRecord}: a label and a value, as defined in <a
 * href="https://www.rfc-editor.org/rfc/rfc8428#section-4.4">RFC 8428, Section 4.4</a>.
 *
 * <p>The value is a string, a number, a boolean or a {@link DataValue}. A label starting with
 * {@code b} is a base extension, see {@link #isBase()}, and a label ending with {@code _} is
 * mandatory to understand, see {@link #isMandatory()}. A label of a field defined by RFC 8428
 * ({@code bn}, {@code v}, ...) is not an extension.
 */
public final class SenmlExtension implements Serializable {

  private static final long serialVersionUID = 1L;

  private static final Set<String> RESERVED_LABELS =
      unmodifiableSet(
          new HashSet<>(
              Arrays.asList(
                  SenmlTextFormat.BASE_NAME,
                  SenmlTextFormat.BASE_TIME,
                  SenmlTextFormat.BASE_UNIT,
                  SenmlTextFormat.BASE_VALUE,
                  SenmlTextFormat.BASE_SUM,
                  SenmlTextFormat.BASE_VERSION,
                  SenmlTextFormat.NAME,
                  SenmlTextFormat.UNIT,
                  SenmlTextFormat.VALUE,
                  SenmlTextFormat.STRING_VALUE,
                  SenmlTextFormat.BOOLEAN_VALUE,
                  SenmlTextFormat.DATA_VALUE,
                  SenmlTextFormat.SUM,
                  SenmlTextFormat.TIME,
                  SenmlTextFormat.UPDATE_TIME)));

  private final String label;

  /** A {@link String}, a {@link Double}, a {@link Boolean} or a {@link DataValue}. */
  private final Object value;

  private SenmlExtension(String label, Object value) {
    this.label = label;
    this.value = value;
  }

  /**
   * Creates an extension with a string value.
   *
   * @param label label of the extension
   * @param value string value
   * @return new extension
   * @throws NullPointerException if any argument is {@code null}
   * @throws IllegalArgumentException if the label is not valid or is a label defined by RFC 8428
   */
  public static SenmlExtension of(String label, String value) {
    return new SenmlExtension(requireLabel(label), requireValue(value));
  }

  /**
   * Creates an extension with a numeric value. The number is converted like numeric fields of a
   * record, see {@link SenmlRecord.Builder}.
   *
   * @param label label of the extension
   * @param value finite value
   * @return new extension
   * @throws NullPointerException if any argument is {@code null}
   * @throws IllegalArgumentException if the label is not valid or is a label defined by RFC 8428,
   *     or the value is not finite
   */
  public static SenmlExtension of(String label, Number value) {
    requireLabel(label);
    return new SenmlExtension(label, Numbers.finiteDouble(label, requireValue(value)));
  }

  /**
   * Creates an extension with a boolean value.
   *
   * @param label label of the extension
   * @param value boolean value
   * @return new extension
   * @throws NullPointerException if the label is {@code null}
   * @throws IllegalArgumentException if the label is not valid or is a label defined by RFC 8428
   */
  public static SenmlExtension of(String label, boolean value) {
    return new SenmlExtension(requireLabel(label), value);
  }

  /**
   * Creates an extension with a data value.
   *
   * @param label label of the extension
   * @param value data value
   * @return new extension
   * @throws NullPointerException if any argument is {@code null}
   * @throws IllegalArgumentException if the label is not valid or is a label defined by RFC 8428
   */
  public static SenmlExtension of(String label, DataValue value) {
    return new SenmlExtension(requireLabel(label), requireValue(value));
  }

  /**
   * Returns a copy of this extension with another label, which has to be valid for an extension.
   */
  SenmlExtension withLabel(String newLabel) {
    return new SenmlExtension(requireLabel(newLabel), value);
  }

  /**
   * Returns the label of this extension.
   *
   * @return non-empty label
   */
  public String getLabel() {
    return label;
  }

  /**
   * Returns whether this is a base extension: its label starts with {@code b}, as the labels of
   * base fields do.
   *
   * @return {@code true} if the label starts with {@code b}
   */
  public boolean isBase() {
    return label.charAt(0) == 'b';
  }

  /**
   * Returns whether this extension is mandatory to understand: its label ends with {@code _}, see
   * {@link SenmlTextFormat#isMandatoryToUnderstand(String)}.
   *
   * @return {@code true} if the label ends with {@code _}
   */
  public boolean isMandatory() {
    return SenmlTextFormat.isMandatoryToUnderstand(label);
  }

  /**
   * Returns the value of this extension.
   *
   * @return a {@link String}, a {@link Double}, a {@link Boolean} or a {@link DataValue}
   */
  public Object getValue() {
    return value;
  }

  /**
   * Returns the value if it is a string.
   *
   * @return string value or {@code null} if the value is of another type
   */
  public @Nullable String getStringValue() {
    return value instanceof String ? (String) value : null;
  }

  /**
   * Returns the value if it is a number.
   *
   * @return numeric value or {@code null} if the value is of another type
   */
  public @Nullable Double getNumberValue() {
    return value instanceof Double ? (Double) value : null;
  }

  /**
   * Returns the value if it is a boolean.
   *
   * @return boolean value or {@code null} if the value is of another type
   */
  public @Nullable Boolean getBooleanValue() {
    return value instanceof Boolean ? (Boolean) value : null;
  }

  /**
   * Returns the value if it is a data value.
   *
   * @return data value or {@code null} if the value is of another type
   */
  public @Nullable DataValue getDataValue() {
    return value instanceof DataValue ? (DataValue) value : null;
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
    return label.equals(other.label) && value.equals(other.value);
  }

  /**
   * Returns a hash code value for the object.
   *
   * @return a hash code value for this object
   */
  @Override
  public int hashCode() {
    return 31 * label.hashCode() + value.hashCode();
  }

  /**
   * Returns a string representation of the object.
   *
   * @return a string representation of the object
   */
  @Override
  public String toString() {
    return "SenmlExtension[" + label + "=" + value + "]";
  }

  /**
   * Returns whether given label is allowed by the CDDL of RFC 8428, Section 11: a base label is
   * {@code b} followed by one or more of {@code [-_:.A-Za-z0-9]}, any other label starts with a
   * letter other than {@code b} or a digit and continues with the same characters.
   */
  static boolean isValidLabel(String label) {
    if (label.isEmpty()) {
      return false;
    }
    char first = label.charAt(0);
    if (first == 'b' ? label.length() < 2 : SenmlTextFormat.isNonAlphanumeric(first)) {
      return false;
    }
    for (int i = 1; i < label.length(); i++) {
      char c = label.charAt(i);
      if (SenmlTextFormat.isNonAlphanumeric(c) && c != '-' && c != '_' && c != ':' && c != '.') {
        return false;
      }
    }
    return true;
  }

  /** Returns whether the label is valid and is not a base label, so it can be a regular one. */
  static boolean isValidRegularLabel(String label) {
    return isValidLabel(label) && label.charAt(0) != 'b';
  }

  /** Returns whether the label is defined by RFC 8428, so it is not an extension. */
  static boolean isReservedLabel(String label) {
    return RESERVED_LABELS.contains(label);
  }

  private static String requireLabel(String label) {
    Objects.requireNonNull(label, "'label' must not be null");
    if (!isValidLabel(label)) {
      throw new IllegalArgumentException(
          "SenML extension label '"
              + label
              + "' is not valid: it consists of letters, digits and - _ : . only, starts with a"
              + " letter or a digit, and a label starting with 'b' has more characters");
    }
    if (isReservedLabel(label)) {
      throw new IllegalArgumentException(
          "SenML label '" + label + "' is defined by RFC 8428, so it is not an extension");
    }
    return label;
  }

  private static <T> T requireValue(T value) {
    return Objects.requireNonNull(value, "'value' must not be null");
  }
}
