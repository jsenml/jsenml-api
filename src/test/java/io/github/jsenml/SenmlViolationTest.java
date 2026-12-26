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

import static io.github.jsenml.SenmlResolution.INVALID_NAME;
import static io.github.jsenml.SenmlResolution.INVALID_NAME_TEMPLATE;
import static io.github.jsenml.SenmlResolution.MISSING_VALUE;
import static io.github.jsenml.SenmlResolution.MISSING_VALUE_TEMPLATE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class SenmlViolationTest {

  @Test
  void givenIndexCodeAndMessage_whenCreating_thenExposesThem() {
    SenmlViolation violation = SenmlViolation.from(3, INVALID_NAME, INVALID_NAME_TEMPLATE);

    assertThat(violation.getRecordIndex()).isEqualTo(3);
    assertThat(violation.getCode()).isEqualTo("invalid_name");
    assertThat(violation.getMessage()).isEqualTo(INVALID_NAME_TEMPLATE);
  }

  @Test
  void givenEqualViolations_whenComparing_thenEqualAndSameHashCode() {
    assertThat(SenmlViolation.from(1, INVALID_NAME, INVALID_NAME_TEMPLATE))
        .isEqualTo(SenmlViolation.from(1, INVALID_NAME, INVALID_NAME_TEMPLATE))
        .hasSameHashCodeAs(SenmlViolation.from(1, INVALID_NAME, INVALID_NAME_TEMPLATE))
        .isNotEqualTo(SenmlViolation.from(2, INVALID_NAME, INVALID_NAME_TEMPLATE))
        .isNotEqualTo(SenmlViolation.from(1, INVALID_NAME, MISSING_VALUE_TEMPLATE))
        .isNotEqualTo(SenmlViolation.from(1, MISSING_VALUE, INVALID_NAME_TEMPLATE));
  }

  @Test
  void givenViolation_whenToString_thenUsesBrackets() {
    assertThat(SenmlViolation.from(1, INVALID_NAME, INVALID_NAME_TEMPLATE))
        .hasToString(
            "SenmlViolation[recordIndex=1, code=invalid_name, message=resolved name empty or contains invalid characters]");
  }

  @SuppressWarnings("NullAway")
  @Test
  void givenNullCode_whenCreating_thenThrows() {
    assertThatThrownBy(() -> SenmlViolation.from(0, null, INVALID_NAME_TEMPLATE))
        .isInstanceOf(NullPointerException.class);
  }

  @SuppressWarnings("NullAway")
  @Test
  void givenNullMessage_whenCreating_thenThrows() {
    assertThatThrownBy(() -> SenmlViolation.from(0, INVALID_NAME, null))
        .isInstanceOf(NullPointerException.class);
  }
}
