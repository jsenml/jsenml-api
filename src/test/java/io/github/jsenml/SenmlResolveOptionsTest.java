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

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SenmlResolveOptionsTest {

  private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

  @Test
  void givenDefaults_whenReading_thenHasNoInstantAndAcceptsNothing() {
    SenmlResolveOptions options = SenmlResolveOptions.defaults();

    assertThat(options.getNow()).isNull();
    assertThat(options.getAcceptedExtensions()).isEmpty();
    assertThat(SenmlResolveOptions.builder().build()).isEqualTo(options);
  }

  @Test
  void givenNow_whenBuilding_thenKeepsIt() {
    SenmlResolveOptions options = SenmlResolveOptions.builder().now(NOW).build();

    assertThat(options.getNow()).isEqualTo(NOW);
  }

  @Test
  void givenExtensions_whenAccepting_thenKeepsThemInOrderWithoutDuplicates() {
    SenmlResolveOptions options =
        SenmlResolveOptions.builder()
            .acceptExtension("b_")
            .acceptExtensions(List.of("a_", "b_"))
            .build();

    assertThat(options.getAcceptedExtensions()).containsExactly("b_", "a_");
    assertThatThrownBy(() -> options.getAcceptedExtensions().add("c_"))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @ParameterizedTest
  @ValueSource(strings = {"foo", "-foo_", "n", "a b_", ""})
  void givenInvalidExtension_whenAccepting_thenThrows(String name) {
    assertThatThrownBy(() -> SenmlResolveOptions.builder().acceptExtension(name))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("'" + name + "'");
    assertThatThrownBy(() -> SenmlResolveOptions.builder().acceptExtensions(List.of("ok_", name)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void givenNull_whenSettingNow_thenThrows() {
    SenmlResolveOptions.Builder builder = SenmlResolveOptions.builder();

    assertThatThrownBy(() -> builder.now(nullInstant())).isInstanceOf(NullPointerException.class);
  }

  @Test
  void givenSameSettings_whenComparing_thenAreEqual() {
    SenmlResolveOptions options =
        SenmlResolveOptions.builder().now(NOW).acceptExtension("a_").build();
    SenmlResolveOptions same = SenmlResolveOptions.builder().acceptExtension("a_").now(NOW).build();

    assertThat(same).isEqualTo(options).hasSameHashCodeAs(options);
    assertThat(SenmlResolveOptions.builder().now(NOW).build()).isNotEqualTo(options);
    assertThat(SenmlResolveOptions.builder().acceptExtension("a_").build()).isNotEqualTo(options);
    assertThat(SenmlResolveOptions.builder().now(Instant.EPOCH).acceptExtension("a_").build())
        .isNotEqualTo(options);
  }

  @Test
  void givenBuilder_whenBuildingTwice_thenOptionsDoNotShareState() {
    SenmlResolveOptions.Builder builder = SenmlResolveOptions.builder().acceptExtension("a_");
    SenmlResolveOptions first = builder.build();

    SenmlResolveOptions second = builder.acceptExtension("b_").build();

    assertThat(first.getAcceptedExtensions()).containsExactly("a_");
    assertThat(second.getAcceptedExtensions()).containsExactly("a_", "b_");
  }

  @Test
  void givenOptions_whenToString_thenShowsInstantAndExtensions() {
    SenmlResolveOptions options =
        SenmlResolveOptions.builder().now(NOW).acceptExtension("a_").build();

    assertThat(options)
        .hasToString("SenmlResolveOptions[now=2026-01-01T00:00:00Z, acceptedExtensions=[a_]]");
    assertThat(options).isNotEqualTo("options");
  }

  @Test
  void givenOptions_whenResolving_thenUsesTheirInstantAndAcceptedExtensions() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder().name("a").value(1).time(-60).extension("foo_", "x").build());

    SenmlPack resolved =
        pack.resolve(SenmlResolveOptions.builder().now(NOW).acceptExtension("foo_").build());

    assertThat(resolved.getFirst().getTime()).isEqualTo(NOW.getEpochSecond() - 60.0);
    assertThatThrownBy(() -> pack.resolve(SenmlResolveOptions.builder().now(NOW).build()))
        .isInstanceOf(SenmlViolationException.class);
  }

  @SuppressWarnings("NullAway")
  private static Instant nullInstant() {
    return null;
  }
}
