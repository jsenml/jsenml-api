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
import static org.assertj.core.api.Assertions.entry;

import io.github.jsenml.SenmlResolveOptions.BaseExtensionMode;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SenmlResolveOptionsTest {

  private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

  @Test
  void givenDefaults_whenReading_thenUsesSystemClockAndAcceptsAnything() {
    SenmlResolveOptions options = SenmlResolveOptions.defaults();

    assertThat(options.getClock()).isEqualTo(Clock.systemUTC());
    assertThat(options.isNamesRuleStrict()).isFalse();
    assertThat(options.isSingleValueRuleStrict()).isFalse();
    assertThat(options.isMissingValueRuleStrict()).isFalse();
    assertThat(SenmlResolveOptions.builder().build()).isEqualTo(options);
  }

  @Test
  void givenNow_whenBuilding_thenUsesFixedClockOfIt() {
    SenmlResolveOptions options = SenmlResolveOptions.builder().now(NOW).build();

    assertThat(options.getClock()).isEqualTo(Clock.fixed(NOW, ZoneOffset.UTC));
    assertThat(options.getClock().instant()).isEqualTo(NOW);
  }

  @Test
  void givenClock_whenBuilding_thenKeepsIt() {
    Clock clock = Clock.fixed(NOW, ZoneId.of("Europe/Warsaw"));

    assertThat(SenmlResolveOptions.builder().clock(clock).build().getClock()).isSameAs(clock);
  }

  @Test
  void givenNowAndClock_whenBuilding_thenTheLastOneWins() {
    Clock clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);

    assertThat(SenmlResolveOptions.builder().now(NOW).clock(clock).build().getClock())
        .isSameAs(clock);
    assertThat(SenmlResolveOptions.builder().clock(clock).now(NOW).build().getClock().instant())
        .isEqualTo(NOW);
  }

  @Test
  void givenNamesRuleStrict_whenBuilding_thenKeepsIt() {
    assertThat(SenmlResolveOptions.builder().namesRuleStrict(true).build().isNamesRuleStrict())
        .isTrue();
    assertThat(
            SenmlResolveOptions.builder()
                .namesRuleStrict(true)
                .namesRuleStrict(false)
                .build()
                .isNamesRuleStrict())
        .isFalse();
  }

  @Test
  void givenSingleValueRuleStrict_whenBuilding_thenKeepsIt() {
    assertThat(
            SenmlResolveOptions.builder()
                .singleValueRuleStrict(true)
                .build()
                .isSingleValueRuleStrict())
        .isTrue();
    assertThat(
            SenmlResolveOptions.builder()
                .singleValueRuleStrict(true)
                .singleValueRuleStrict(false)
                .build()
                .isSingleValueRuleStrict())
        .isFalse();
  }

  @Test
  void givenMissingValueRuleStrict_whenBuilding_thenKeepsIt() {
    assertThat(
            SenmlResolveOptions.builder()
                .missingValueRuleStrict(true)
                .build()
                .isMissingValueRuleStrict())
        .isTrue();
    assertThat(
            SenmlResolveOptions.builder()
                .missingValueRuleStrict(true)
                .missingValueRuleStrict(false)
                .build()
                .isMissingValueRuleStrict())
        .isFalse();
  }

  @Test
  void givenNull_whenSettingNow_thenThrows() {
    SenmlResolveOptions.Builder builder = SenmlResolveOptions.builder();

    assertThatThrownBy(() -> builder.now(nullInstant())).isInstanceOf(NullPointerException.class);
  }

  @Test
  void givenNull_whenSettingClock_thenThrows() {
    SenmlResolveOptions.Builder builder = SenmlResolveOptions.builder();

    assertThatThrownBy(() -> builder.clock(nullClock())).isInstanceOf(NullPointerException.class);
  }

  @Test
  void givenClock_whenResolving_thenReadsItExactlyOncePerResolving() {
    CountingClock clock = new CountingClock();
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder().name("a").value(1).time(-60).build(),
            SenmlRecord.builder().name("b").value(2).time(-30).build());

    SenmlPack resolved = pack.resolve(SenmlResolveOptions.builder().clock(clock).build());

    assertThat(resolved.getFirst().getTime()).isEqualTo(NOW.getEpochSecond() - 60.0);
    assertThat(resolved.getLast().getTime()).isEqualTo(NOW.getEpochSecond() - 30.0);
    assertThat(clock.reads).hasValue(1);
  }

  @Test
  void givenPackWithoutRelativeTimes_whenResolving_thenStillReadsClockExactlyOnce() {
    CountingClock clock = new CountingClock();
    SenmlPack absolute = SenmlPack.of(SenmlRecord.builder().name("a").value(1).time(1.7e9).build());
    SenmlResolveOptions options = SenmlResolveOptions.builder().clock(clock).build();

    absolute.resolve(options);
    assertThat(clock.reads).hasValue(1);

    SenmlPack.of().resolve(options);
    assertThat(clock.reads).hasValue(2);
  }

  @Test
  void givenSameSettings_whenComparing_thenAreEqual() {
    SenmlResolveOptions options =
        SenmlResolveOptions.builder().now(NOW).namesRuleStrict(true).build();
    SenmlResolveOptions same = SenmlResolveOptions.builder().namesRuleStrict(true).now(NOW).build();

    assertThat(same).isEqualTo(options).hasSameHashCodeAs(options);
    assertThat(SenmlResolveOptions.builder().now(NOW).build()).isNotEqualTo(options);
    assertThat(SenmlResolveOptions.builder().namesRuleStrict(true).build()).isNotEqualTo(options);
    assertThat(
            SenmlResolveOptions.builder()
                .now(NOW)
                .namesRuleStrict(true)
                .singleValueRuleStrict(true)
                .build())
        .isNotEqualTo(options);
    assertThat(
            SenmlResolveOptions.builder()
                .now(NOW)
                .namesRuleStrict(true)
                .missingValueRuleStrict(true)
                .build())
        .isNotEqualTo(options);
    assertThat(SenmlResolveOptions.builder().now(Instant.EPOCH).namesRuleStrict(true).build())
        .isNotEqualTo(options);
  }

  @Test
  void givenOptions_whenToString_thenShowsInstantAndStrictFlags() {
    SenmlResolveOptions options = SenmlResolveOptions.builder().now(NOW).build();

    assertThat(options)
        .hasToString(
            "SenmlResolveOptions[clock=FixedClock[2026-01-01T00:00:00Z,Z], namesRuleStrict=false,"
                + " singleValueRuleStrict=false, missingValueRuleStrict=false,"
                + " mandatoryExtensions=[], baseExtensions={},"
                + " defaultBaseExtensionMode=DEFAULT]");
    assertThat(options).isNotEqualTo("options");
  }

  private static final class CountingClock extends Clock {

    private final AtomicInteger reads = new AtomicInteger();

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      reads.incrementAndGet();
      return NOW;
    }
  }

  @SuppressWarnings("NullAway")
  private static Instant nullInstant() {
    return null;
  }

  @SuppressWarnings("NullAway")
  private static Clock nullClock() {
    return null;
  }

  @Test
  void givenMandatoryExtensions_whenBuilding_thenKeepsThemInOrder() {
    SenmlResolveOptions options =
        SenmlResolveOptions.builder().mandatoryExtension("z_").mandatoryExtension("a_").build();

    assertThat(options.getMandatoryExtensions()).containsExactly("z_", "a_");
    assertThat(SenmlResolveOptions.defaults().getMandatoryExtensions()).isEmpty();
  }

  @Test
  void givenMandatoryExtensions_whenBuilding_thenOptionsAreImmutable() {
    SenmlResolveOptions.Builder builder = SenmlResolveOptions.builder().mandatoryExtension("a_");
    SenmlResolveOptions options = builder.build();

    builder.mandatoryExtension("z_");

    assertThat(options.getMandatoryExtensions()).containsExactly("a_");
    assertThatThrownBy(() -> options.getMandatoryExtensions().add("c_"))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void givenLabelNotEndingWithUnderscore_whenAddingMandatoryExtension_thenThrows() {
    SenmlResolveOptions.Builder builder = SenmlResolveOptions.builder();

    assertThatThrownBy(() -> builder.mandatoryExtension("a"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("'a'");
  }

  @Test
  @SuppressWarnings("NullAway")
  void givenNullLabel_whenAddingMandatoryExtension_thenThrows() {
    SenmlResolveOptions.Builder builder = SenmlResolveOptions.builder();

    assertThatThrownBy(() -> builder.mandatoryExtension(null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void givenDifferentMandatoryExtensions_whenComparing_thenOptionsDiffer() {
    SenmlResolveOptions a = SenmlResolveOptions.builder().mandatoryExtension("a_").build();
    SenmlResolveOptions sameA = SenmlResolveOptions.builder().mandatoryExtension("a_").build();

    assertThat(a).isEqualTo(sameA).hasSameHashCodeAs(sameA);
    assertThat(a).isNotEqualTo(SenmlResolveOptions.builder().mandatoryExtension("z_").build());
    assertThat(a).isNotEqualTo(SenmlResolveOptions.defaults());
    assertThat(a.toString()).contains("mandatoryExtensions=[a_]");
  }

  @Test
  void givenLabelStartingWithB_whenAddingMandatoryExtension_thenThrows() {
    SenmlResolveOptions.Builder builder = SenmlResolveOptions.builder();

    assertThatThrownBy(() -> builder.mandatoryExtension("bfoo_"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("must not start with 'b'")
        .hasMessageContaining("'bfoo_'");
  }

  @Test
  void givenInvalidLabel_whenAddingMandatoryExtension_thenThrows() {
    SenmlResolveOptions.Builder builder = SenmlResolveOptions.builder();

    assertThatThrownBy(() -> builder.mandatoryExtension("_"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("not valid");
    assertThatThrownBy(() -> builder.mandatoryExtension("x y_"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("not valid");
  }

  @Test
  void givenMandatoryExtension_whenAskingIfUnderstood_thenCoversItsBaseExtension() {
    SenmlResolveOptions options = SenmlResolveOptions.builder().mandatoryExtension("foo_").build();

    assertThat(options.isUnderstood("foo_")).isTrue();
    assertThat(options.isUnderstood("bfoo_")).isTrue();
    assertThat(options.isUnderstood("qux_")).isFalse();
    assertThat(options.isUnderstood("bqux_")).isFalse();
    assertThat(options.isUnderstood("bbfoo_")).isFalse();
  }

  @Test
  void givenBaseLabelOfUnderstoodRegularLabel_whenAskingIfUnderstood_thenTheReverseDoesNotHold() {
    SenmlResolveOptions options = SenmlResolveOptions.builder().mandatoryExtension("foo_").build();
    SenmlResolveOptions other = SenmlResolveOptions.builder().mandatoryExtension("qux_").build();

    assertThat(other.isUnderstood("foo_")).isFalse();
    assertThat(other.isUnderstood("bfoo_")).isFalse();
    assertThat(options.getMandatoryExtensions()).containsExactly("foo_");
  }

  @Test
  void givenBaseExtensions_whenBuilding_thenKeepsThemInOrder() {
    SenmlResolveOptions options =
        SenmlResolveOptions.builder()
            .baseExtension("bz", BaseExtensionMode.COMBINE)
            .baseExtension("ba", BaseExtensionMode.DEFAULT)
            .build();

    assertThat(options.getBaseExtensions())
        .containsExactly(
            entry("bz", BaseExtensionMode.COMBINE), entry("ba", BaseExtensionMode.DEFAULT));
    assertThat(SenmlResolveOptions.defaults().getBaseExtensions()).isEmpty();
  }

  @Test
  void givenDefaultBaseExtensionMode_whenBuilding_thenKeepsLastOne() {
    SenmlResolveOptions options =
        SenmlResolveOptions.builder()
            .defaultBaseExtensionMode(BaseExtensionMode.COMBINE)
            .defaultBaseExtensionMode(BaseExtensionMode.PROVIDER)
            .build();

    assertThat(options.getDefaultBaseExtensionMode()).isEqualTo(BaseExtensionMode.PROVIDER);
    assertThat(SenmlResolveOptions.defaults().getDefaultBaseExtensionMode())
        .isEqualTo(BaseExtensionMode.DEFAULT);
  }

  @Test
  void givenDifferentDefaultBaseExtensionModes_whenComparing_thenOptionsDiffer() {
    SenmlResolveOptions combine =
        SenmlResolveOptions.builder().defaultBaseExtensionMode(BaseExtensionMode.COMBINE).build();
    SenmlResolveOptions sameCombine =
        SenmlResolveOptions.builder().defaultBaseExtensionMode(BaseExtensionMode.COMBINE).build();

    assertThat(combine).isEqualTo(sameCombine).hasSameHashCodeAs(sameCombine);
    assertThat(combine).isNotEqualTo(SenmlResolveOptions.defaults());
    assertThat(combine.toString()).contains("defaultBaseExtensionMode=COMBINE");
  }

  @Test
  void givenBaseExtensionSetTwice_whenBuilding_thenLastModeWins() {
    SenmlResolveOptions options =
        SenmlResolveOptions.builder()
            .baseExtension("bz", BaseExtensionMode.COMBINE)
            .baseExtension("bz", BaseExtensionMode.PROVIDER)
            .build();

    assertThat(options.getBaseExtensions())
        .containsExactly(entry("bz", BaseExtensionMode.PROVIDER));
  }

  @Test
  void givenBaseExtensions_whenBuilding_thenOptionsAreImmutable() {
    SenmlResolveOptions.Builder builder =
        SenmlResolveOptions.builder().baseExtension("ba", BaseExtensionMode.COMBINE);
    SenmlResolveOptions options = builder.build();

    builder.baseExtension("bz", BaseExtensionMode.COMBINE);

    assertThat(options.getBaseExtensions()).containsOnlyKeys("ba");
    assertThatThrownBy(() -> options.getBaseExtensions().put("bc", BaseExtensionMode.COMBINE))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"foo", "Bfoo", "b", "b ", "b/x", "_x", "b_x", "bbar", "bn", "bver", "bvs", "bt"})
  void givenLabelNotAllowedForBaseExtension_whenAdding_thenThrows(String label) {
    SenmlResolveOptions.Builder builder = SenmlResolveOptions.builder();

    assertThatThrownBy(() -> builder.baseExtension(label, BaseExtensionMode.COMBINE))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("'" + label + "'");
  }

  @Test
  @SuppressWarnings("NullAway")
  void givenNullArguments_whenAddingBaseExtension_thenThrows() {
    SenmlResolveOptions.Builder builder = SenmlResolveOptions.builder();

    assertThatThrownBy(() -> builder.baseExtension(null, BaseExtensionMode.COMBINE))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> builder.baseExtension("bfoo", null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> builder.defaultBaseExtensionMode(null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void givenDifferentBaseExtensions_whenComparing_thenOptionsDiffer() {
    SenmlResolveOptions a =
        SenmlResolveOptions.builder().baseExtension("bfoo", BaseExtensionMode.COMBINE).build();
    SenmlResolveOptions sameA =
        SenmlResolveOptions.builder().baseExtension("bfoo", BaseExtensionMode.COMBINE).build();

    assertThat(a).isEqualTo(sameA).hasSameHashCodeAs(sameA);
    assertThat(a)
        .isNotEqualTo(
            SenmlResolveOptions.builder().baseExtension("bfoo", BaseExtensionMode.DEFAULT).build());
    assertThat(a).isNotEqualTo(SenmlResolveOptions.defaults());
    assertThat(a.toString()).contains("baseExtensions={bfoo=COMBINE}");
  }
}
