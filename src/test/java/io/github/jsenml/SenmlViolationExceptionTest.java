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

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SenmlViolationExceptionTest {

  @Test
  void givenViolations_whenCreating_thenExposesThemInOrder() {
    SenmlViolationException e =
        new SenmlViolationException(
            List.of(
                SenmlViolation.from(2, MISSING_VALUE, MISSING_VALUE_TEMPLATE),
                SenmlViolation.from(0, INVALID_NAME, INVALID_NAME_TEMPLATE)));

    assertThat(e.getViolations())
        .containsExactly(
            SenmlViolation.from(2, MISSING_VALUE, MISSING_VALUE_TEMPLATE),
            SenmlViolation.from(0, INVALID_NAME, INVALID_NAME_TEMPLATE));
  }

  @Test
  void givenViolations_whenCreating_thenDerivesMessageFromViolationMessages() {
    SenmlViolationException e =
        new SenmlViolationException(
            List.of(
                SenmlViolation.from(0, INVALID_NAME, INVALID_NAME_TEMPLATE),
                SenmlViolation.from(2, MISSING_VALUE, MISSING_VALUE_TEMPLATE)));

    assertThat(e)
        .hasMessage(
            "2 SenML violation(s): record #0 resolved name empty or contains invalid characters;"
                + " record #2 no value field (v, vs, vb, vd) and no sum (s)");
  }

  @Test
  void givenMutableList_whenCreating_thenViolationsAreCopiedAndUnmodifiable() {
    List<SenmlViolation> violations =
        new ArrayList<>(List.of(SenmlViolation.from(0, INVALID_NAME, INVALID_NAME_TEMPLATE)));

    SenmlViolationException e = new SenmlViolationException(violations);
    violations.add(SenmlViolation.from(1, INVALID_NAME, INVALID_NAME_TEMPLATE));

    assertThat(e.getViolations())
        .containsExactly(SenmlViolation.from(0, INVALID_NAME, INVALID_NAME_TEMPLATE));
    assertThatThrownBy(() ->
            e.getViolations().add(SenmlViolation.from(1, INVALID_NAME, INVALID_NAME_TEMPLATE)))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void givenViolationsAndCause_whenCreating_thenExposesBoth() {
    IllegalStateException cause = new IllegalStateException("boom");

    SenmlViolationException e =
        new SenmlViolationException(
            List.of(SenmlViolation.from(0, INVALID_NAME, INVALID_NAME_TEMPLATE)), cause);

    assertThat(e.getCause()).isSameAs(cause);
    assertThat(e.getViolations())
        .containsExactly(SenmlViolation.from(0, INVALID_NAME, INVALID_NAME_TEMPLATE));
    assertThat(e)
        .hasMessage(
            "1 SenML violation(s): record #0 resolved name empty or contains invalid"
                + " characters");
  }

  @Test
  void givenViolationsAndNullCause_whenCreating_thenHasNoCause() {
    SenmlViolationException e =
        new SenmlViolationException(
            List.of(SenmlViolation.from(0, INVALID_NAME, INVALID_NAME_TEMPLATE)), null);

    assertThat(e.getCause()).isNull();
  }

  @Test
  void givenNoViolations_whenCreating_thenThrows() {
    assertThatThrownBy(() -> new SenmlViolationException(List.of()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void givenNoViolationsAndCause_whenCreating_thenThrows() {
    assertThatThrownBy(() -> new SenmlViolationException(List.of(), new RuntimeException()))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
