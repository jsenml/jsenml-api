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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SenmlExtensionTest {

  @Test
  void givenStringValue_whenCreating_thenExposesOnlyStringValue() {
    SenmlExtension extension = SenmlExtension.of("x", "text");

    assertThat(extension.getLabel()).isEqualTo("x");
    assertThat(extension.getValue()).isEqualTo("text");
    assertThat(extension.getStringValue()).isEqualTo("text");
    assertThat(extension.getNumberValue()).isNull();
    assertThat(extension.getBooleanValue()).isNull();
    assertThat(extension.getDataValue()).isNull();
  }

  @Test
  void givenNumericValue_whenCreating_thenExposesOnlyDouble() {
    SenmlExtension extension = SenmlExtension.of("x", 23.1f);

    assertThat(extension.getNumberValue()).isEqualTo(23.1);
    assertThat(extension.getStringValue()).isNull();
    assertThat(extension.getBooleanValue()).isNull();
    assertThat(extension.getDataValue()).isNull();
  }

  @Test
  void givenBooleanValue_whenCreating_thenExposesOnlyBoolean() {
    SenmlExtension extension = SenmlExtension.of("x", false);

    assertThat(extension.getBooleanValue()).isFalse();
    assertThat(extension.getStringValue()).isNull();
    assertThat(extension.getNumberValue()).isNull();
    assertThat(extension.getDataValue()).isNull();
  }

  @Test
  void givenDataValue_whenCreating_thenExposesOnlyDataValue() {
    DataValue data = DataValue.wrap(new byte[] {1, 2, 3});

    SenmlExtension extension = SenmlExtension.of("x", data);

    assertThat(extension.getDataValue()).isEqualTo(data);
    assertThat(extension.getStringValue()).isNull();
    assertThat(extension.getNumberValue()).isNull();
    assertThat(extension.getBooleanValue()).isNull();
  }

  @ParameterizedTest
  @ValueSource(strings = {"bfoo", "b-", "bfoo_", "b_"})
  void givenLabelStartingWithB_whenCreating_thenIsBase(String label) {
    assertThat(SenmlExtension.of(label, 1).isBase()).isTrue();
  }

  @ParameterizedTest
  @ValueSource(strings = {"foo", "foo_", "ab"})
  void givenLabelNotStartingWithB_whenCreating_thenIsNotBase(String label) {
    assertThat(SenmlExtension.of(label, 1).isBase()).isFalse();
  }

  @ParameterizedTest
  @ValueSource(strings = {"foo_", "bfoo_", "b_"})
  void givenLabelEndingWithUnderscore_whenCreating_thenIsMandatory(String label) {
    assertThat(SenmlExtension.of(label, 1).isMandatory()).isTrue();
  }

  @ParameterizedTest
  @ValueSource(strings = {"foo", "foo_x", "bfoo"})
  void givenLabelNotEndingWithUnderscore_whenCreating_thenIsNotMandatory(String label) {
    assertThat(SenmlExtension.of(label, 1).isMandatory()).isFalse();
  }

  @Test
  void givenBaseAndMandatoryLabel_whenCreating_thenIsBoth() {
    SenmlExtension extension = SenmlExtension.of("bfoo_", 1);

    assertThat(extension.isBase()).isTrue();
    assertThat(extension.isMandatory()).isTrue();
  }

  @Test
  void givenEmptyLabel_whenCreating_thenThrows() {
    assertThatThrownBy(() -> SenmlExtension.of("", 1))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("not valid");
  }

  @ParameterizedTest
  @ValueSource(strings = {"a", "A1", "x-y_z:w.v", "Bfoo", "9", "bx", "b-", "b_", "b.1", "foo_"})
  void givenLabelAllowedByRfc_whenCreating_thenAccepts(String label) {
    assertThat(SenmlExtension.of(label, 1).getLabel()).isEqualTo(label);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"b", "_x", "-x", ".x", ":x", "x y", "x/y", "x#", "żółć", "xż", "b ", "b/"})
  void givenLabelNotAllowedByRfc_whenCreating_thenThrows(String label) {
    assertThatThrownBy(() -> SenmlExtension.of(label, 1))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("'" + label + "' is not valid");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "bn", "bt", "bu", "bv", "bs", "bver", "n", "u", "v", "vs", "vb", "vd", "s", "t", "ut"
      })
  void givenLabelDefinedByRfc_whenCreating_thenThrows(String label) {
    assertThatThrownBy(() -> SenmlExtension.of(label, 1))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("'" + label + "'");
  }

  @Test
  @SuppressWarnings("NullAway")
  void givenNullArguments_whenCreating_thenThrows() {
    assertThatThrownBy(() -> SenmlExtension.of(null, 1)).isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> SenmlExtension.of("x", (String) null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> SenmlExtension.of("x", (Number) null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> SenmlExtension.of("x", (DataValue) null))
        .isInstanceOf(NullPointerException.class);
  }

  @ParameterizedTest
  @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
  void givenNonFiniteNumber_whenCreating_thenThrows(double value) {
    assertThatThrownBy(() -> SenmlExtension.of("x", value))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("finite");
  }

  @Test
  void givenBigDecimal_whenCreating_thenConvertsToDouble() {
    assertThat(SenmlExtension.of("x", new BigDecimal("1.5")).getNumberValue()).isEqualTo(1.5);
  }

  @Test
  void givenSameLabelAndValue_whenComparing_thenEqual() {
    assertThat(SenmlExtension.of("x", 1))
        .isEqualTo(SenmlExtension.of("x", 1.0))
        .hasSameHashCodeAs(SenmlExtension.of("x", 1.0));
  }

  @Test
  void givenDifferentLabelOrValueOrType_whenComparing_thenNotEqual() {
    assertThat(SenmlExtension.of("x", 1)).isNotEqualTo(SenmlExtension.of("y", 1));
    assertThat(SenmlExtension.of("x", 1)).isNotEqualTo(SenmlExtension.of("x", 2));
    assertThat(SenmlExtension.of("x", 1)).isNotEqualTo(SenmlExtension.of("x", "1"));
    assertThat(SenmlExtension.of("x", 1)).isNotEqualTo("x");
  }

  @Test
  void givenExtension_whenToString_thenShowsLabelAndValue() {
    assertThat(SenmlExtension.of("x", "a")).hasToString("SenmlExtension[x=a]");
    assertThat(SenmlExtension.of("x", 1)).hasToString("SenmlExtension[x=1.0]");
  }
}
