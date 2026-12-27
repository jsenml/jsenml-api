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

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class SenmlResolveOptionsTest {

  private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

  @Test
  void givenDefaults_whenReading_thenUsesSystemClockAndAcceptsAnything() {
    SenmlResolveOptions options = SenmlResolveOptions.defaults();

    assertThat(options.getClock()).isEqualTo(Clock.systemUTC());
    assertThat(options.isStrictNames()).isFalse();
    assertThat(options.isStrictSingleValue()).isFalse();
    assertThat(options.isStrictMissingValue()).isFalse();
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
  void givenStrictNames_whenBuilding_thenKeepsIt() {
    assertThat(SenmlResolveOptions.builder().strictNames(true).build().isStrictNames()).isTrue();
    assertThat(
            SenmlResolveOptions.builder()
                .strictNames(true)
                .strictNames(false)
                .build()
                .isStrictNames())
        .isFalse();
  }

  @Test
  void givenStrictSingleValue_whenBuilding_thenKeepsIt() {
    assertThat(SenmlResolveOptions.builder().strictSingleValue(true).build().isStrictSingleValue())
        .isTrue();
    assertThat(
            SenmlResolveOptions.builder()
                .strictSingleValue(true)
                .strictSingleValue(false)
                .build()
                .isStrictSingleValue())
        .isFalse();
  }

  @Test
  void givenStrictMissingValue_whenBuilding_thenKeepsIt() {
    assertThat(
            SenmlResolveOptions.builder().strictMissingValue(true).build().isStrictMissingValue())
        .isTrue();
    assertThat(
            SenmlResolveOptions.builder()
                .strictMissingValue(true)
                .strictMissingValue(false)
                .build()
                .isStrictMissingValue())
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
  void givenClock_whenResolving_thenReadsItOncePerResolving() {
    AtomicInteger reads = new AtomicInteger();
    Clock clock =
        new Clock() {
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
        };
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder().name("a").value(1).time(-60).build(),
            SenmlRecord.builder().name("b").value(2).time(-30).build());

    SenmlPack resolved = pack.resolve(SenmlResolveOptions.builder().clock(clock).build());

    assertThat(resolved.getFirst().getTime()).isEqualTo(NOW.getEpochSecond() - 60.0);
    assertThat(resolved.getLast().getTime()).isEqualTo(NOW.getEpochSecond() - 30.0);
    assertThat(reads).hasValue(1);
  }

  @Test
  void givenSameSettings_whenComparing_thenAreEqual() {
    SenmlResolveOptions options = SenmlResolveOptions.builder().now(NOW).strictNames(true).build();
    SenmlResolveOptions same = SenmlResolveOptions.builder().strictNames(true).now(NOW).build();

    assertThat(same).isEqualTo(options).hasSameHashCodeAs(options);
    assertThat(SenmlResolveOptions.builder().now(NOW).build()).isNotEqualTo(options);
    assertThat(SenmlResolveOptions.builder().strictNames(true).build()).isNotEqualTo(options);
    assertThat(
            SenmlResolveOptions.builder()
                .now(NOW)
                .strictNames(true)
                .strictSingleValue(true)
                .build())
        .isNotEqualTo(options);
    assertThat(
            SenmlResolveOptions.builder()
                .now(NOW)
                .strictNames(true)
                .strictMissingValue(true)
                .build())
        .isNotEqualTo(options);
    assertThat(SenmlResolveOptions.builder().now(Instant.EPOCH).strictNames(true).build())
        .isNotEqualTo(options);
  }

  @Test
  void givenOptions_whenToString_thenShowsInstantAndStrictFlags() {
    SenmlResolveOptions options = SenmlResolveOptions.builder().now(NOW).build();

    assertThat(options)
        .hasToString(
            "SenmlResolveOptions[clock=FixedClock[2026-01-01T00:00:00Z,Z], strictNames=false,"
                + " strictSingleValue=false, strictMissingValue=false]");
    assertThat(options).isNotEqualTo("options");
  }

  @SuppressWarnings("NullAway")
  private static Instant nullInstant() {
    return null;
  }

  @SuppressWarnings("NullAway")
  private static Clock nullClock() {
    return null;
  }
}
