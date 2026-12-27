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
import static io.github.jsenml.SenmlResolution.MULTIPLE_VALUE_FIELDS;
import static io.github.jsenml.SenmlResolution.MULTIPLE_VALUE_FIELDS_TEMPLATE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SenmlResolutionTest {

  private static final Clock EPOCH = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);

  private static SenmlResolveOptions.Builder strict() {
    return SenmlResolveOptions.builder()
        .clock(EPOCH)
        .namesRuleStrict(true)
        .singleValueRuleStrict(true)
        .missingValueRuleStrict(true);
  }

  private static final SenmlRecord VALID = SenmlRecord.builder().name("a").value(1.0).build();

  @Test
  void givenValidResolvedRecord_whenValidatingResolved_thenReturnsNoViolations() {
    assertThat(violationsAt(0, SenmlRecord.builder().name("dev:temp").value(1.0).build()))
        .isEmpty();
    assertThat(violationsAt(0, SenmlRecord.builder().name("dev:energy").sum(1.0).build()))
        .isEmpty();
    assertThat(violationsAt(0, SenmlRecord.builder().name("dev:power").value(1.0).sum(1.0).build()))
        .isEmpty();
  }

  @Test
  void givenMissingOrInvalidName_whenValidatingResolved_thenReportsInvalidName() {
    assertThat(violationsAt(3, SenmlRecord.builder().value(1.0).build()))
        .containsExactly(SenmlViolation.from(3, INVALID_NAME, INVALID_NAME_TEMPLATE));
    assertThat(violationsAt(3, SenmlRecord.builder().name("").value(1.0).build()))
        .containsExactly(SenmlViolation.from(3, INVALID_NAME, INVALID_NAME_TEMPLATE));
    assertThat(violationsAt(3, SenmlRecord.builder().name("-temp").value(1.0).build()))
        .containsExactly(SenmlViolation.from(3, INVALID_NAME, INVALID_NAME_TEMPLATE));
  }

  @Test
  void givenMultipleValueFields_whenValidatingResolved_thenReportsMultipleValueFields() {
    SenmlRecord record =
        SenmlRecord.builder().name("a").value(1.0).stringValue("x").dataValue("AQID").build();

    assertThat(violationsAt(0, record))
        .containsExactly(
            SenmlViolation.from(0, MULTIPLE_VALUE_FIELDS, MULTIPLE_VALUE_FIELDS_TEMPLATE));
  }

  @Test
  void givenNeitherValueNorSum_whenValidatingResolved_thenReportsMissingValueAndSum() {
    assertThat(violationsAt(0, SenmlRecord.builder().name("a").build()))
        .containsExactly(SenmlViolation.from(0, MISSING_VALUE, MISSING_VALUE_TEMPLATE));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"a", "Z", "0", "a9", "9a", "dev:temp", "urn:dev:ow:1.2/x-y_z", "a-", "a_"})
  void givenValidName_whenValidatingResolved_thenReturnsNoViolations(String name) {
    assertThat(violationsAt(0, SenmlRecord.builder().name(name).value(1.0).build())).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "", "-a", "_a", ":a", ".a", "/a", "a b", "a#", "a\u00e9", "\u0663", "a\n", "a\u0663"
      })
  void givenInvalidName_whenValidatingResolved_thenReportsViolation(String name) {
    assertThat(violationsAt(0, SenmlRecord.builder().name(name).value(1.0).build()))
        .containsExactly(SenmlViolation.from(0, INVALID_NAME, INVALID_NAME_TEMPLATE));
  }

  @Test
  void givenSeveralProblems_whenValidatingResolved_thenReportsAllInCheckOrder() {
    SenmlRecord record = SenmlRecord.builder().booleanValue(true).stringValue("x").build();

    assertThat(violationsAt(1, record))
        .containsExactly(
            SenmlViolation.from(1, INVALID_NAME, INVALID_NAME_TEMPLATE),
            SenmlViolation.from(1, MULTIPLE_VALUE_FIELDS, MULTIPLE_VALUE_FIELDS_TEMPLATE));
  }

  @Test
  void givenEmptyBaseName_whenResolving_thenKeepsNameOfRecordWithoutConcatenating() {
    SenmlResolution resolution = new SenmlResolution(strict().build());
    String name = new String("temp");
    SenmlRecord record = SenmlRecord.builder().name(name).value(1.0).time(1.5e9).build();

    assertThat(resolution.resolve(record).getName()).isSameAs(name);
  }

  @Test
  void givenBaseName_whenResolving_thenPrependsItToNameOfRecordAndKeepsItWithoutName() {
    SenmlResolution resolution = new SenmlResolution(strict().build());
    SenmlRecord base =
        SenmlRecord.builder().baseName("dev:").name("temp").value(1.0).time(1.5e9).build();
    SenmlRecord unnamed = SenmlRecord.builder().value(2.0).time(1.5e9).build();

    assertThat(resolution.resolve(base).getName()).isEqualTo("dev:temp");
    assertThat(resolution.resolve(unnamed).getName()).isEqualTo("dev:");
  }

  @Test
  void givenNoBaseNameAndNoName_whenResolving_thenNameIsEmptyAndReportedAsViolation() {
    SenmlResolution resolution = new SenmlResolution(strict().build());

    assertThat(resolution.resolve(SenmlRecord.builder().value(1.0).time(1.5e9).build()).getName())
        .isEmpty();
    assertThatThrownBy(resolution::throwIfViolated)
        .isInstanceOfSatisfying(
            SenmlViolationException.class,
            e ->
                assertThat(e.getViolations())
                    .containsExactly(SenmlViolation.from(0, INVALID_NAME, INVALID_NAME_TEMPLATE)));
  }

  @Test
  void givenNoNow_whenResolvingRelativeTimes_thenUsesCurrentInstantOnceForAllRecords() {
    SenmlResolution resolution = new SenmlResolution(strict().clock(Clock.systemUTC()).build());
    SenmlRecord record = SenmlRecord.builder().name("a").value(1.0).time(-10.0).build();
    double before = Instant.now().getEpochSecond() - 10.0;

    Double first = resolution.resolve(record).getTime();
    Double second = resolution.resolve(record).getTime();

    double after = Instant.now().getEpochSecond() + 1 - 10.0;
    assertThat(first).isBetween(before, after).isEqualTo(second);
  }

  @Test
  void givenNoNow_whenResolvingAbsoluteTimes_thenKeepsThem() {
    SenmlResolution resolution = new SenmlResolution(strict().clock(Clock.systemUTC()).build());
    SenmlRecord record = SenmlRecord.builder().name("a").value(1.0).time(1_700_000_000.0).build();

    assertThat(resolution.resolve(record).getTime()).isEqualTo(1_700_000_000.0);
  }

  /** Validates given record preceded by {@code index} valid ones, returning its violations. */
  @ParameterizedTest
  @ValueSource(strings = {"-a", "/a", "a b", "a\u00e9"})
  void givenNamesRuleNotStrict_whenValidatingResolved_thenAcceptsAnyNonEmptyName(String name) {
    SenmlResolution resolution = new SenmlResolution(strict().namesRuleStrict(false).build());

    resolution.validate(SenmlRecord.builder().name(name).value(1.0).build());

    assertThatCode(resolution::throwIfViolated).doesNotThrowAnyException();
  }

  @Test
  void givenNamesRuleNotStrict_whenValidatingResolvedWithoutName_thenReportsInvalidName() {
    SenmlResolution resolution = new SenmlResolution(strict().namesRuleStrict(false).build());

    resolution.validate(SenmlRecord.builder().value(1.0).build());
    resolution.validate(SenmlRecord.builder().name("").value(1.0).build());

    assertThatThrownBy(resolution::throwIfViolated)
        .isInstanceOfSatisfying(
            SenmlViolationException.class,
            e ->
                assertThat(e.getViolations())
                    .containsExactly(
                        SenmlViolation.from(0, INVALID_NAME, INVALID_NAME_TEMPLATE),
                        SenmlViolation.from(1, INVALID_NAME, INVALID_NAME_TEMPLATE)));
  }

  @Test
  void givenSingleValueRuleNotStrict_whenValidatingResolved_thenAcceptsSeveralValueFields() {
    SenmlResolution resolution = new SenmlResolution(strict().singleValueRuleStrict(false).build());

    resolution.validate(
        SenmlRecord.builder().name("a").value(1.0).stringValue("x").dataValue("AQID").build());

    assertThatCode(resolution::throwIfViolated).doesNotThrowAnyException();
  }

  @Test
  void givenMissingValueRuleNotStrict_whenValidatingResolvedWithoutValue_thenAcceptsIt() {
    SenmlResolution resolution =
        new SenmlResolution(strict().missingValueRuleStrict(false).build());

    resolution.validate(SenmlRecord.builder().name("a").build());

    assertThatCode(resolution::throwIfViolated).doesNotThrowAnyException();
  }

  @Test
  void givenSingleValueRuleNotStrict_whenValidatingResolvedWithoutValue_thenReportsMissingValue() {
    SenmlResolution resolution = new SenmlResolution(strict().singleValueRuleStrict(false).build());

    resolution.validate(SenmlRecord.builder().name("a").build());

    assertThatThrownBy(resolution::throwIfViolated)
        .isInstanceOfSatisfying(
            SenmlViolationException.class,
            e ->
                assertThat(e.getViolations())
                    .containsExactly(
                        SenmlViolation.from(0, MISSING_VALUE, MISSING_VALUE_TEMPLATE)));
  }

  private static List<SenmlViolation> violationsAt(int index, SenmlRecord record) {
    SenmlResolution resolution = new SenmlResolution(strict().build());
    for (int i = 0; i < index; i++) {
      resolution.validate(VALID);
    }
    resolution.validate(record);
    try {
      resolution.throwIfViolated();
      return List.of();
    } catch (SenmlViolationException e) {
      return e.getViolations();
    }
  }
}
