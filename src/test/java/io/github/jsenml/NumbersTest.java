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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.math.BigInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NumbersTest {

  @Test
  void givenFloat_whenConvertingToDouble_thenUsesItsDecimalRepresentation() {
    assertThat(Numbers.toDouble(23.1f)).isEqualTo(23.1);
    assertThat(Numbers.toDouble(0.1f)).isEqualTo(0.1);
  }

  @Test
  void givenOtherNumbers_whenConvertingToDouble_thenWidensThem() {
    assertThat(Numbers.toDouble(5)).isEqualTo(5.0);
    assertThat(Numbers.toDouble(5L)).isEqualTo(5.0);
    assertThat(Numbers.toDouble((short) 5)).isEqualTo(5.0);
    assertThat(Numbers.toDouble(0.1)).isEqualTo(0.1);
    assertThat(Numbers.toDouble(new BigDecimal("0.1"))).isEqualTo(0.1);
    assertThat(Numbers.toDouble(BigInteger.TEN)).isEqualTo(10.0);
  }

  @Test
  void givenNonFiniteNumbers_whenConvertingToDouble_thenKeepsThem() {
    assertThat(Numbers.toDouble(Float.NaN)).isNaN();
    assertThat(Numbers.toDouble(Float.POSITIVE_INFINITY)).isInfinite();
    assertThat(Numbers.toDouble(Double.NEGATIVE_INFINITY)).isEqualTo(Double.NEGATIVE_INFINITY);
  }

  @Test
  void givenNull_whenConvertingToFiniteDouble_thenReturnsNull() {
    assertThat(Numbers.toFiniteDouble("v", null)).isNull();
  }

  @Test
  void givenFiniteNumber_whenConvertingToFiniteDouble_thenReturnsIt() {
    assertThat(Numbers.toFiniteDouble("v", 23.1f)).isEqualTo(23.1);
    assertThat(Numbers.toFiniteDouble("v", 7)).isEqualTo(7.0);
  }

  @ParameterizedTest
  @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
  void givenNonFiniteNumber_whenConvertingToFiniteDouble_thenThrowsNamingTheField(double number) {
    assertThatThrownBy(() -> Numbers.toFiniteDouble("bv", number))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("'bv'")
        .hasMessageContaining("finite");
  }

  @Test
  void givenNonFiniteFloat_whenConvertingToFiniteDouble_thenThrows() {
    assertThatThrownBy(() -> Numbers.toFiniteDouble("v", Float.NaN))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void givenNull_whenConvertingToLong_thenReturnsNull() {
    assertThat(Numbers.toLong("bver", null)).isNull();
  }

  @Test
  void givenIntegralTypes_whenConvertingToLong_thenKeepsTheirValue() {
    assertThat(Numbers.toLong("bver", (byte) 1)).isEqualTo(1L);
    assertThat(Numbers.toLong("bver", (short) 2)).isEqualTo(2L);
    assertThat(Numbers.toLong("bver", 3)).isEqualTo(3L);
    assertThat(Numbers.toLong("bver", Long.MAX_VALUE)).isEqualTo(Long.MAX_VALUE);
    assertThat(Numbers.toLong("bver", Long.MIN_VALUE)).isEqualTo(Long.MIN_VALUE);
  }

  @Test
  void givenIntegralDecimals_whenConvertingToLong_thenKeepsTheirValue() {
    assertThat(Numbers.toLong("bver", 10.0)).isEqualTo(10L);
    assertThat(Numbers.toLong("bver", 10.0f)).isEqualTo(10L);
    assertThat(Numbers.toLong("bver", 9_007_199_254_740_991.0)).isEqualTo(9_007_199_254_740_991L);
    assertThat(Numbers.toLong("bver", new BigDecimal("10.00"))).isEqualTo(10L);
    assertThat(Numbers.toLong("bver", BigInteger.valueOf(Long.MAX_VALUE)))
        .isEqualTo(Long.MAX_VALUE);
  }

  @Test
  void givenFraction_whenConvertingToLong_thenThrowsNamingTheField() {
    assertThatThrownBy(() -> Numbers.toLong("bver", 1.5))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("'bver'")
        .hasMessageContaining("1.5");
    assertThatThrownBy(() -> Numbers.toLong("bver", new BigDecimal("1.5")))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void givenNumberBeyondLong_whenConvertingToLong_thenThrows() {
    BigInteger beyond = BigInteger.valueOf(Long.MAX_VALUE).add(BigInteger.ONE);

    assertThatThrownBy(() -> Numbers.toLong("bver", beyond))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("fits in a long");
    assertThatThrownBy(() -> Numbers.toLong("bver", new BigDecimal(beyond)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> Numbers.toLong("bver", 1e19))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @ParameterizedTest
  @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY})
  void givenNonFiniteNumber_whenConvertingToLong_thenThrows(double number) {
    assertThatThrownBy(() -> Numbers.toLong("bver", number))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("'bver'");
  }
}
