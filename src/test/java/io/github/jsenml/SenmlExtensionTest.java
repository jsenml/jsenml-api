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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SenmlExtensionTest {

  @ParameterizedTest
  @ValueSource(
      strings = {"n", "v", "bn", "bver", "vd", "ut", "", "-foo", "_foo", "a b", "a/b", "żółć"})
  void givenInvalidName_whenCreating_thenThrows(String name) {
    assertThat(SenmlExtension.isValidName(name)).isFalse();
    assertThatThrownBy(() -> SenmlExtension.from(name, "x"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Name '" + name + "' is not a valid SenML extension name");
    assertThatThrownBy(() -> SenmlExtension.from(name, 1))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> SenmlExtension.from(name, true))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> SenmlExtension.from(name, DataValue.empty()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @ParameterizedTest
  @ValueSource(strings = {"foo", "foo_", "bfoo", "a-b_c:d.e", "0", "X1"})
  void givenValidName_whenCreating_thenAccepts(String name) {
    assertThat(SenmlExtension.isValidName(name)).isTrue();
    assertThat(SenmlExtension.from(name, "x").getName()).isEqualTo(name);
  }

  @Test
  @SuppressWarnings("NullAway")
  void givenNullArguments_whenCreating_thenThrows() {
    assertThatThrownBy(() -> SenmlExtension.from(null, "x"))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> SenmlExtension.from("foo", (String) null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> SenmlExtension.from("foo", (Number) null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> SenmlExtension.from("foo", (DataValue) null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void givenNonFiniteNumber_whenCreating_thenThrows() {
    assertThatThrownBy(() -> SenmlExtension.from("foo", Double.NaN))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Extension 'foo' must be finite, got NaN");
  }

  @Test
  void givenSameNameAndValue_whenComparing_thenEqual() {
    SenmlExtension first = SenmlExtension.from("foo", 1);
    SenmlExtension second = SenmlExtension.from("foo", 1.0);

    assertThat(first).isEqualTo(second).hasSameHashCodeAs(second);
    assertThat(first).isNotEqualTo(SenmlExtension.from("foo", "1"));
    assertThat(first).isNotEqualTo(SenmlExtension.from("bar", 1));
    assertThat(first).isNotEqualTo(null);
    assertThat(first).isNotEqualTo("foo");
  }

  @Test
  void givenExtension_whenReadingAsOtherType_thenThrows() {
    assertThatThrownBy(() -> SenmlExtension.from("foo", "bar").getNumberValue())
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("Extension 'foo' is String, not Double");
  }

  @Test
  void givenExtension_whenConvertingToString_thenShowsNameAndValue() {
    assertThat(SenmlExtension.from("foo", "bar"))
        .hasToString("SenmlExtension[name=foo, value=bar]");
  }

  @Test
  void givenExtensionOfEachType_whenReadingItsType_thenReturnsValue() {
    DataValue data = DataValue.wrap(new byte[] {1, 2, 3});

    assertThat(SenmlExtension.from("foo", "bar").getStringValue()).isEqualTo("bar");
    assertThat(SenmlExtension.from("foo", 0.1).getNumberValue()).isEqualTo(0.1);
    assertThat(SenmlExtension.from("foo", true).getBooleanValue()).isTrue();
    assertThat(SenmlExtension.from("foo", data).getDataValue()).isSameAs(data);
  }

  @Test
  void givenExtension_whenReadingNameAndValue_thenReturnsThem() {
    SenmlExtension extension = SenmlExtension.from("foo", "bar");

    assertThat(extension.getName()).isEqualTo("foo");
    assertThat(extension.getValue()).isEqualTo("bar");
  }

  @Test
  void givenExtensionOfOtherType_whenReadingAsEachType_thenThrows() {
    assertThatThrownBy(() -> SenmlExtension.from("foo", 1).getStringValue())
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("Extension 'foo' is Double, not String");
    assertThatThrownBy(() -> SenmlExtension.from("foo", "bar").getBooleanValue())
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("Extension 'foo' is String, not Boolean");
    assertThatThrownBy(() -> SenmlExtension.from("foo", "bar").getDataValue())
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("Extension 'foo' is String, not DataValue");
  }
}
