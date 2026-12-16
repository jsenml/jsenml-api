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

import java.math.BigDecimal;
import java.math.BigInteger;
import org.jspecify.annotations.Nullable;

/** Conversions of numbers set on records and extensions. */
final class Numbers {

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

  /**
   * Converts a number to {@code long} when it is integral and fits. Integer types are kept as they
   * are. Other numbers are converted exactly, so {@code 10.0} and {@code new BigDecimal("10.00")}
   * become {@code 10}, while a fraction or a value beyond the range of {@code long} is rejected.
   *
   * @param label SenML label of the field, for the error message
   * @param number number to convert, or {@code null}
   * @return the number as {@code long}, or {@code null} if the number is {@code null}
   * @throws IllegalArgumentException if the number is not finite, has a fractional part or does not
   *     fit in a {@code long}
   */
  static @Nullable Long toLong(String label, @Nullable Number number) {
    if (number == null) {
      return null;
    }
    if (number instanceof Long
        || number instanceof Integer
        || number instanceof Short
        || number instanceof Byte) {
      return number.longValue();
    }
    try {
      BigDecimal exact =
          number instanceof BigInteger
              ? new BigDecimal((BigInteger) number)
              : number instanceof BigDecimal
                  ? (BigDecimal) number
                  : BigDecimal.valueOf(finiteDouble(label, number));
      return exact.longValueExact();
    } catch (ArithmeticException e) {
      throw new IllegalArgumentException(
          "SenML field '" + label + "' must be an integer that fits in a long, got " + number, e);
    }
  }

  /**
   * Converts a number to a finite {@code double}, like {@link #finiteDouble(String, Number)}, but
   * lets {@code null} through, as fields of a record are optional.
   *
   * @param label SenML label of the field, for the error message
   * @param number number to convert, or {@code null}
   * @return the number as {@code double}, or {@code null} if the number is {@code null}
   * @throws IllegalArgumentException if the number is {@code NaN} or infinite
   */
  static @Nullable Double toFiniteDouble(String label, @Nullable Number number) {
    if (number == null) {
      return null;
    }
    return finiteDouble(label, number);
  }

  /**
   * Converts a number to {@code double} with {@link #toDouble(Number)} and requires the result to
   * be finite, as SenML numbers cannot be {@code NaN} or infinite.
   *
   * @param label SenML label of the field, for the error message
   * @param number number to convert
   * @return the number as {@code double}
   * @throws IllegalArgumentException if the number is {@code NaN} or infinite
   */
  static double finiteDouble(String label, Number number) {
    double result = toDouble(number);
    if (!Double.isFinite(result)) {
      throw new IllegalArgumentException(
          "SenML field '" + label + "' must be finite, got " + number);
    }
    return result;
  }

  private Numbers() {}
}
