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

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;

/**
 * Text format of SenML fields: labels, as defined in <a
 * href="https://www.rfc-editor.org/rfc/rfc8428#section-4.1">RFC 8428, Section 4.1</a>, and number
 * formatting.
 */
public final class SenmlTextFormat {

  /** Label ({@value}) of the Base Name field, see {@link SenmlRecord#getBaseName()}. */
  public static final String BASE_NAME = "bn";

  /** Label ({@value}) of the Base Time field, see {@link SenmlRecord#getBaseTime()}. */
  public static final String BASE_TIME = "bt";

  /** Label ({@value}) of the Base Unit field, see {@link SenmlRecord#getBaseUnit()}. */
  public static final String BASE_UNIT = "bu";

  /** Label ({@value}) of the Base Value field, see {@link SenmlRecord#getBaseValue()}. */
  public static final String BASE_VALUE = "bv";

  /** Label ({@value}) of the Base Sum field, see {@link SenmlRecord#getBaseSum()}. */
  public static final String BASE_SUM = "bs";

  /** Label ({@value}) of the Base Version field, see {@link SenmlRecord#getBaseVersion()}. */
  public static final String BASE_VERSION = "bver";

  /** Label ({@value}) of the Name field, see {@link SenmlRecord#getName()}. */
  public static final String NAME = "n";

  /** Label ({@value}) of the Unit field, see {@link SenmlRecord#getUnit()}. */
  public static final String UNIT = "u";

  /** Label ({@value}) of the Value field, see {@link SenmlRecord#getValue()}. */
  public static final String VALUE = "v";

  /** Label ({@value}) of the String Value field, see {@link SenmlRecord#getStringValue()}. */
  public static final String STRING_VALUE = "vs";

  /** Label ({@value}) of the Boolean Value field, see {@link SenmlRecord#getBooleanValue()}. */
  public static final String BOOLEAN_VALUE = "vb";

  /** Label ({@value}) of the Data Value field, see {@link SenmlRecord#getDataValue()}. */
  public static final String DATA_VALUE = "vd";

  /** Label ({@value}) of the Sum field, see {@link SenmlRecord#getSum()}. */
  public static final String SUM = "s";

  /** Label ({@value}) of the Time field, see {@link SenmlRecord#getTime()}. */
  public static final String TIME = "t";

  /** Label ({@value}) of the Update Time field, see {@link SenmlRecord#getUpdateTime()}. */
  public static final String UPDATE_TIME = "ut";

  /** Longest number literal written in plain notation, see {@link #formatNumber(double)}. */
  private static final int MAX_PLAIN_LENGTH = 18;

  /**
   * Returns whether given label is mandatory to understand. Per RFC 8428, Section 4.4, labels
   * ending with {@code _} must be understood by the recipient, otherwise the whole pack must be
   * rejected.
   *
   * @param label label to check
   * @return {@code true} if the label ends with {@code _}
   */
  public static boolean isMandatoryToUnderstand(String label) {
    return label.endsWith("_");
  }

  /**
   * Formats a finite {@code double} as a number literal without trailing zeros, in plain notation
   * if it takes at most 18 characters (sign aside), otherwise in exponent notation with a lower
   * case {@code e}, as recommended by <a
   * href="https://www.rfc-editor.org/rfc/rfc8428#section-5">RFC 8428, Section 5</a> (mantissa less
   * than 19 characters). E.g. {@code 1.27602E9} becomes {@code 1276020000}, {@code 21.0} becomes
   * {@code 21}, {@code 1.0E300} becomes {@code 1e300} and {@code 1.5E-20} becomes {@code 1.5e-20}.
   *
   * @param number finite number
   * @return number literal
   * @throws IllegalArgumentException if number is not finite
   */
  public static String formatNumber(double number) {
    if (!Double.isFinite(number)) {
      throw new IllegalArgumentException("SenML number must be finite, got " + number);
    }
    if (number == 0) {
      return "0";
    }
    BigDecimal decimal = BigDecimal.valueOf(number).stripTrailingZeros();
    String plain = decimal.toPlainString();
    int sign = decimal.signum() < 0 ? 1 : 0;
    if (plain.length() - sign <= MAX_PLAIN_LENGTH) {
      return plain;
    }
    String digits = decimal.unscaledValue().abs().toString();
    StringBuilder literal = new StringBuilder(digits.length() + 8);
    if (sign == 1) {
      literal.append('-');
    }
    literal.append(digits.charAt(0));
    if (digits.length() > 1) {
      literal.append('.').append(digits, 1, digits.length());
    }
    return literal.append('e').append(digits.length() - 1 - decimal.scale()).toString();
  }

  /**
   * Formats octets as unpadded base64url, the representation of the Data Value and of octet
   * extensions in text representations (RFC 8428, Sections 5 and 7).
   *
   * @param bytes octets to format
   * @return base64url text without padding
   */
  public static String formatBytes(byte[] bytes) {
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  /** Labels registered by RFC 8428, which extensions must not use. */
  private static final Set<String> REGISTERED_LABELS =
      unmodifiableSet(
          new HashSet<>(
              Arrays.asList(
                  BASE_NAME,
                  BASE_TIME,
                  BASE_UNIT,
                  BASE_VALUE,
                  BASE_SUM,
                  BASE_VERSION,
                  NAME,
                  UNIT,
                  VALUE,
                  STRING_VALUE,
                  BOOLEAN_VALUE,
                  DATA_VALUE,
                  SUM,
                  TIME,
                  UPDATE_TIME)));

  /**
   * Returns whether given label follows the SenML label syntax, {@code
   * [A-Za-z0-9][-_:.A-Za-z0-9]*}, see the CDDL of RFC 8428, Section 11.
   */
  static boolean isValidLabel(String label) {
    if (label.isEmpty() || isNonAlphanumeric(label.charAt(0))) {
      return false;
    }
    for (int i = 1; i < label.length(); i++) {
      char c = label.charAt(i);
      if (isNonAlphanumeric(c) && c != '-' && c != '_' && c != ':' && c != '.') {
        return false;
      }
    }
    return true;
  }

  static boolean isNonAlphanumeric(char c) {
    return (c < 'a' || c > 'z') && (c < 'A' || c > 'Z') && (c < '0' || c > '9');
  }

  /** Returns whether given label is not one of the labels registered by RFC 8428. */
  static boolean isExtensionLabel(String label) {
    return !REGISTERED_LABELS.contains(label);
  }

  private SenmlTextFormat() {}
}
