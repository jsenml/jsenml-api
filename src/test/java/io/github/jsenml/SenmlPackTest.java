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
import static io.github.jsenml.SenmlResolution.SUM_NOT_FINITE;
import static io.github.jsenml.SenmlResolution.SUM_NOT_FINITE_TEMPLATE;
import static io.github.jsenml.SenmlResolution.TIME_NOT_FINITE;
import static io.github.jsenml.SenmlResolution.TIME_NOT_FINITE_TEMPLATE;
import static io.github.jsenml.SenmlResolution.VALUE_NOT_FINITE;
import static io.github.jsenml.SenmlResolution.VALUE_NOT_FINITE_TEMPLATE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Spliterator;
import java.util.function.Function;
import java.util.stream.Collector;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class SenmlPackTest {

  private static final SenmlRecord A = SenmlRecord.builder().name("a").value(1.0).build();
  private static final SenmlRecord B = SenmlRecord.builder().name("b").value(2.0).build();

  private static final SenmlRecord[] R =
      IntStream.range(0, 11)
          .mapToObj(i -> SenmlRecord.builder().name("r" + i).value(i).build())
          .toArray(SenmlRecord[]::new);

  private static final Instant NOW = Instant.ofEpochSecond(1_700_000_000, 500_000_000);

  @Test
  void givenRecords_whenCreatingPack_thenKeepsOrder() {
    SenmlPack pack = SenmlPack.of(A, B);

    assertThat(pack.getRecords()).containsExactly(A, B);
    assertThat(pack).containsExactly(A, B);
    assertThat(pack.size()).isEqualTo(2);
    assertThat(pack.isEmpty()).isFalse();
  }

  @Test
  void givenPack_whenGettingByIndex_thenReturnsRecordAtPosition() {
    SenmlPack pack = SenmlPack.of(A, B);

    assertThat(pack.get(0)).isSameAs(A);
    assertThat(pack.get(1)).isSameAs(B);
  }

  @Test
  void givenIndexOutOfRange_whenGettingByIndex_thenThrows() {
    SenmlPack pack = SenmlPack.of(A);

    assertThatThrownBy(() -> pack.get(1)).isInstanceOf(IndexOutOfBoundsException.class);
    assertThatThrownBy(() -> pack.get(-1)).isInstanceOf(IndexOutOfBoundsException.class);
  }

  @Test
  void givenPack_whenGettingFirstAndLast_thenReturnsRecordsAtBothEnds() {
    SenmlPack pack = SenmlPack.of(A, B, A);

    assertThat(pack.getFirst()).isSameAs(A);
    assertThat(pack.getLast()).isSameAs(A);
    assertThat(SenmlPack.of(A, B).getLast()).isSameAs(B);
  }

  @Test
  void givenSingleRecordPack_whenGettingFirstAndLast_thenReturnsThatRecord() {
    SenmlPack pack = SenmlPack.of(B);

    assertThat(pack.getFirst()).isSameAs(B);
    assertThat(pack.getLast()).isSameAs(B);
  }

  @Test
  void givenEmptyPack_whenGettingFirstOrLast_thenThrows() {
    assertThatThrownBy(() -> SenmlPack.of().getFirst()).isInstanceOf(NoSuchElementException.class);
    assertThatThrownBy(() -> SenmlPack.of().getLast()).isInstanceOf(NoSuchElementException.class);
  }

  @Test
  void givenPack_whenStreaming_thenStreamsRecordsInOrder() {
    SenmlPack pack = SenmlPack.of(A, B, A);

    assertThat(pack.stream()).containsExactly(A, B, A);
    assertThat(pack.stream().map(SenmlRecord::getName)).containsExactly("a", "b", "a");
    assertThat(SenmlPack.of().stream()).isEmpty();
  }

  @Test
  void givenPack_whenIteratingWithForEach_thenVisitsRecordsInOrder() {
    List<SenmlRecord> visited = new ArrayList<>();

    SenmlPack.of(A, B).forEach(visited::add);

    assertThat(visited).containsExactly(A, B);
  }

  @Test
  void givenPack_whenGettingSpliterator_thenReportsSizedOrderedImmutableNonNull() {
    Spliterator<SenmlRecord> spliterator = SenmlPack.of(A, B).spliterator();

    assertThat(spliterator.estimateSize()).isEqualTo(2);
    assertThat(spliterator.getExactSizeIfKnown()).isEqualTo(2);
    assertThat(
            spliterator.hasCharacteristics(
                Spliterator.ORDERED
                    | Spliterator.SIZED
                    | Spliterator.SUBSIZED
                    | Spliterator.IMMUTABLE
                    | Spliterator.NONNULL))
        .isTrue();
  }

  @Test
  void givenMutableList_whenCreatingPack_thenPackIsNotAffectedByLaterChanges() {
    List<SenmlRecord> records = new ArrayList<>(List.of(A));

    SenmlPack pack = SenmlPack.of(records);
    records.add(B);

    assertThat(pack.getRecords()).containsExactly(A);
  }

  @Test
  void givenPack_whenModifyingRecords_thenThrows() {
    SenmlPack pack = SenmlPack.of(A);

    assertThatThrownBy(() -> pack.getRecords().add(B))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void givenPackFromVarargsOrCollection_whenModifyingRecords_thenThrows() {
    for (SenmlPack pack : List.of(SenmlPack.of(A, B), SenmlPack.of(List.of(A, B)))) {
      assertThatThrownBy(() -> pack.getRecords().add(A))
          .isInstanceOf(UnsupportedOperationException.class);
      assertThatThrownBy(() -> pack.getRecords().set(0, B))
          .isInstanceOf(UnsupportedOperationException.class);
      assertThatThrownBy(
              () -> {
                Iterator<SenmlRecord> iterator = pack.iterator();
                iterator.next();
                iterator.remove();
              })
          .isInstanceOf(UnsupportedOperationException.class);
    }
  }

  @Test
  void givenNoRecords_whenCreatingPack_thenReturnsEmptyPack() {
    assertThat(SenmlPack.of(new SenmlRecord[0])).isSameAs(SenmlPack.of());
    assertThat(SenmlPack.of(List.of())).isSameAs(SenmlPack.of());
    assertThat(SenmlPack.builder().build()).isSameAs(SenmlPack.of());
    assertThat(SenmlPack.of().isEmpty()).isTrue();
  }

  @Test
  void givenBuilder_whenAddingRecords_thenBuildsPackInOrder() {
    SenmlPack pack = SenmlPack.builder().add(A).addAll(List.of(B, A)).build();

    assertThat(pack).isEqualTo(SenmlPack.of(A, B, A)).hasSameHashCodeAs(SenmlPack.of(A, B, A));
  }

  @Test
  void givenDifferentPacks_whenComparing_thenNotEqualWithDifferentHashCode() {
    SenmlPack pack = SenmlPack.of(A, B);

    assertThat(pack).isEqualTo(pack).isEqualTo(SenmlPack.of(A, B));
    assertThat(pack).isNotEqualTo(SenmlPack.of(B, A)).doesNotHaveSameHashCodeAs(SenmlPack.of(B, A));
    assertThat(pack).isNotEqualTo(SenmlPack.of(A)).doesNotHaveSameHashCodeAs(SenmlPack.of(A));
    assertThat(pack).isNotEqualTo(SenmlPack.of(A, A)).doesNotHaveSameHashCodeAs(SenmlPack.of(A, A));
    assertThat(pack).isNotEqualTo(SenmlPack.of()).doesNotHaveSameHashCodeAs(SenmlPack.of());
    assertThat(pack).isNotEqualTo(null).isNotEqualTo(List.of(A, B));
  }

  @Test
  void givenNullRecord_whenAddingAll_thenThrowsImmediately() {
    SenmlPack.Builder builder = SenmlPack.builder();

    assertThatThrownBy(() -> builder.addAll(Arrays.asList(A, null, B)))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("'record' must not be null");
    assertThat(builder.build()).isEqualTo(SenmlPack.of(A));
  }

  @Test
  void givenPack_whenToString_thenListsRecordsInBrackets() {
    assertThat(SenmlPack.of(A, B))
        .hasToString("SenmlPack[SenmlRecord[n=a, v=1.0], SenmlRecord[n=b, v=2.0]]");
    assertThat(SenmlPack.of()).hasToString("SenmlPack[]");
  }

  @Test
  void givenSingleRecord_whenCreatingPack_thenContainsOnlyThatRecord() {
    SenmlPack pack = SenmlPack.of(A);

    assertThat(pack.getRecords()).containsExactly(A);
    assertThat(pack.size()).isEqualTo(1);
    assertThat(pack)
        .isEqualTo(SenmlPack.of(List.of(A)))
        .isEqualTo(SenmlPack.builder().add(A).build());
    assertThatThrownBy(() -> pack.getRecords().add(B))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void givenUpToElevenRecords_whenCreatingPack_thenKeepsOrder() {
    assertThat(SenmlPack.of(R[0], R[1]).getRecords()).containsExactly(Arrays.copyOf(R, 2));
    assertThat(SenmlPack.of(R[0], R[1], R[2]).getRecords()).containsExactly(Arrays.copyOf(R, 3));
    assertThat(SenmlPack.of(R[0], R[1], R[2], R[3]).getRecords())
        .containsExactly(Arrays.copyOf(R, 4));
    assertThat(SenmlPack.of(R[0], R[1], R[2], R[3], R[4]).getRecords())
        .containsExactly(Arrays.copyOf(R, 5));
    assertThat(SenmlPack.of(R[0], R[1], R[2], R[3], R[4], R[5]).getRecords())
        .containsExactly(Arrays.copyOf(R, 6));
    assertThat(SenmlPack.of(R[0], R[1], R[2], R[3], R[4], R[5], R[6]).getRecords())
        .containsExactly(Arrays.copyOf(R, 7));
    assertThat(SenmlPack.of(R[0], R[1], R[2], R[3], R[4], R[5], R[6], R[7]).getRecords())
        .containsExactly(Arrays.copyOf(R, 8));
    assertThat(SenmlPack.of(R[0], R[1], R[2], R[3], R[4], R[5], R[6], R[7], R[8]).getRecords())
        .containsExactly(Arrays.copyOf(R, 9));
    assertThat(
            SenmlPack.of(R[0], R[1], R[2], R[3], R[4], R[5], R[6], R[7], R[8], R[9]).getRecords())
        .containsExactly(Arrays.copyOf(R, 10));
    assertThat(
            SenmlPack.of(R[0], R[1], R[2], R[3], R[4], R[5], R[6], R[7], R[8], R[9], R[10])
                .getRecords())
        .containsExactly(Arrays.copyOf(R, 11));
  }

  @SuppressWarnings("NullAway")
  @Test
  void givenNullAmongUpToElevenRecords_whenCreatingPack_thenThrows() {
    assertThatThrownBy(() -> SenmlPack.of(A, null)).isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> SenmlPack.of(A, A, null)).isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> SenmlPack.of(A, A, A, null)).isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> SenmlPack.of(A, A, A, A, null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> SenmlPack.of(A, A, A, A, A, null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> SenmlPack.of(A, A, A, A, A, A, null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> SenmlPack.of(A, A, A, A, A, A, A, null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> SenmlPack.of(A, A, A, A, A, A, A, A, null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> SenmlPack.of(A, A, A, A, A, A, A, A, A, null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> SenmlPack.of(A, A, A, A, A, A, A, A, A, A, null))
        .isInstanceOf(NullPointerException.class);
  }

  @SuppressWarnings("NullAway")
  @Test
  void givenNullSingleRecord_whenCreatingPack_thenThrows() {
    assertThatThrownBy(() -> SenmlPack.of((SenmlRecord) null))
        .isInstanceOf(NullPointerException.class);
  }

  @SuppressWarnings("NullAway")
  @Test
  void givenNullRecord_whenCreatingPack_thenThrows() {
    assertThatThrownBy(() -> SenmlPack.of(A, null)).isInstanceOf(NullPointerException.class);
  }

  @Test
  void givenRfcMultipleDatapoints_whenResolving_thenAppliesBaseFields() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder()
                .baseName("urn:dev:ow:10e2073a01080063:")
                .baseTime(1.320067464e9)
                .baseUnit("%RH")
                .value(20.0)
                .build(),
            SenmlRecord.builder().unit("lon").value(24.30621).build(),
            SenmlRecord.builder().unit("lat").value(60.07965).build(),
            SenmlRecord.builder().time(60.0).value(20.3).build());

    assertThat(pack.resolve(at(NOW)))
        .containsExactly(
            resolved("urn:dev:ow:10e2073a01080063:", 1.320067464e9).unit("%RH").value(20.0).build(),
            resolved("urn:dev:ow:10e2073a01080063:", 1.320067464e9)
                .unit("lon")
                .value(24.30621)
                .build(),
            resolved("urn:dev:ow:10e2073a01080063:", 1.320067464e9)
                .unit("lat")
                .value(60.07965)
                .build(),
            resolved("urn:dev:ow:10e2073a01080063:", 1.320067524e9)
                .unit("%RH")
                .value(20.3)
                .build());
  }

  @Test
  void givenBaseNameAndName_whenResolving_thenConcatenatesThem() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder().baseName("dev:").name("temp").value(1.0).time(1.5e9).build(),
            SenmlRecord.builder().name("hum").value(2.0).time(1.5e9).build());

    assertThat(pack.resolve(at(NOW)).getRecords())
        .extracting(SenmlRecord::getName)
        .containsExactly("dev:temp", "dev:hum");
  }

  @Test
  void givenDecimalFractions_whenResolving_thenAddsWithoutBinaryRoundingErrors() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder()
                .baseName("a")
                .baseValue(0.1)
                .baseSum(0.1)
                .baseTime(1_500_000_000.1)
                .value(0.2)
                .sum(0.2)
                .time(0.2)
                .build());

    SenmlRecord record = pack.resolve(at(NOW)).getFirst();

    assertThat(record.getValue()).isEqualTo(0.3);
    assertThat(record.getSum()).isEqualTo(0.3);
    assertThat(record.getTime()).isEqualTo(1_500_000_000.3);
  }

  @Test
  void givenRelativeTimeWithFraction_whenResolving_thenAddsToNowWithoutBinaryRoundingErrors() {
    Instant now = Instant.ofEpochSecond(1_700_000_000, 100_000_000);
    SenmlPack pack = SenmlPack.of(SenmlRecord.builder().name("a").value(1.0).time(0.2).build());

    assertThat(pack.resolve(at(now)).getFirst().getTime()).isEqualTo(1_700_000_000.3);
  }

  @Test
  void givenBaseValueAndBaseSum_whenResolving_thenAddsThemToValueAndSum() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder()
                .baseName("a")
                .baseValue(10.0)
                .baseSum(100.0)
                .value(1.0)
                .sum(2.0)
                .time(1.5e9)
                .build(),
            SenmlRecord.builder().stringValue("x").time(1.5e9).build());

    SenmlPack resolved = pack.resolve(at(NOW));

    assertThat(resolved.getRecords().get(0).getValue()).isEqualTo(11.0);
    assertThat(resolved.getRecords().get(0).getSum()).isEqualTo(102.0);
    assertThat(resolved.getRecords().get(1).getValue()).isNull();
    assertThat(resolved.getRecords().get(1).getSum()).isEqualTo(100.0);
  }

  @Test
  void givenBaseSumWithoutSum_whenResolving_thenSumIsBaseSum() {
    SenmlPack pack =
        SenmlPack.of(SenmlRecord.builder().baseName("a").baseSum(100.0).time(1.5e9).build());

    assertThat(pack.resolve(at(NOW)).getFirst().getSum()).isEqualTo(100.0);
  }

  @Test
  void givenBaseValueAndRecordWithoutValueFields_whenResolving_thenBaseValueBecomesTheValue() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder().baseName("a:").baseValue(5.0).time(1.5e9).sum(7.0).build(),
            SenmlRecord.builder().name("b").time(1.5e9).sum(8.0).build());

    assertThat(pack.resolve(at(NOW)))
        .extracting(SenmlRecord::getName, SenmlRecord::getValue, SenmlRecord::getSum)
        .containsExactly(tuple("a:", 5.0, 7.0), tuple("a:b", 5.0, 8.0));
  }

  @Test
  void givenOnlyBaseValue_whenResolving_thenRecordHasThatValue() {
    SenmlPack pack =
        SenmlPack.of(SenmlRecord.builder().baseName("a").baseValue(5.0).time(1.5e9).build());

    assertThat(pack.resolve(at(NOW)).getFirst().getValue()).isEqualTo(5.0);
  }

  @Test
  void givenBaseValueAndOtherValueField_whenResolving_thenDoesNotAddSecondValueField() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder().baseName("a").baseValue(5.0).time(1.5e9).stringValue("x").build(),
            SenmlRecord.builder().name("b").time(1.5e9).booleanValue(true).build(),
            SenmlRecord.builder()
                .name("c")
                .time(1.5e9)
                .dataValue(DataValue.wrap(new byte[] {1}))
                .build());

    assertThat(pack.resolve(at(NOW))).extracting(SenmlRecord::getValue).containsOnlyNulls();
  }

  @Test
  void givenSumWithoutBaseSum_whenResolving_thenKeepsSum() {
    SenmlPack pack = SenmlPack.of(SenmlRecord.builder().name("a").sum(5.0).time(1.5e9).build());

    assertThat(pack.resolve(at(NOW)).getFirst().getSum()).isEqualTo(5.0);
  }

  @Test
  void givenNoBaseSumAndNoSum_whenResolving_thenSumIsAbsent() {
    SenmlPack pack = SenmlPack.of(SenmlRecord.builder().name("a").value(1.0).time(1.5e9).build());

    assertThat(pack.resolve(at(NOW)).getFirst().getSum()).isNull();
  }

  @Test
  void givenValueAndSum_whenResolving_thenKeepsBoth() {
    SenmlPack pack =
        SenmlPack.of(SenmlRecord.builder().name("a").unit("W").value(1500.0).sum(3.6e6).build());

    SenmlRecord record = pack.resolve(at(NOW)).getFirst();

    assertThat(record.getValue()).isEqualTo(1500.0);
    assertThat(record.getSum()).isEqualTo(3.6e6);
  }

  @Test
  void givenRelativeTimes_whenResolving_thenMakesThemAbsolute() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder().name("now").value(1.0).build(),
            SenmlRecord.builder().name("past").value(1.0).time(-60.0).build(),
            SenmlRecord.builder().name("base").baseTime(-10.0).value(1.0).time(5.0).build());

    assertThat(pack.resolve(at(NOW)).getRecords())
        .extracting(SenmlRecord::getTime)
        .containsExactly(1_700_000_000.5, 1_699_999_940.5, 1_699_999_995.5);
  }

  @Test
  void givenInstant_whenResolving_thenUsesItAsNow() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder().name("now").value(1.0).build(),
            SenmlRecord.builder().name("past").value(1.0).time(-60.0).build());

    assertThat(pack.resolve(NOW)).isEqualTo(pack.resolve(at(NOW)));
    assertThat(pack.resolve(NOW))
        .extracting(SenmlRecord::getTime)
        .containsExactly(1_700_000_000.5, 1_699_999_940.5);
  }

  @Test
  void givenTimeAtThreshold_whenResolving_thenTreatsItAsAbsolute() {
    SenmlPack pack =
        SenmlPack.of(SenmlRecord.builder().name("a").value(1.0).time(268_435_456.0).build());

    assertThat(pack.resolve(at(NOW)).getFirst().getTime()).isEqualTo(268_435_456.0);
  }

  @Test
  void givenBaseVersionAndUpdateTime_whenResolving_thenKeepsThem() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder().baseVersion(11).name("a").value(1.0).updateTime(30.0).build(),
            SenmlRecord.builder().name("b").value(1.0).build());

    assertThat(pack.resolve(at(NOW)).getRecords())
        .allSatisfy(record -> assertThat(record.getBaseVersion()).isEqualTo(11));
    assertThat(pack.resolve(at(NOW)).getFirst().getUpdateTime()).isEqualTo(30.0);
  }

  @Test
  void givenResolvedRecords_whenResolving_thenNoBaseFieldsExceptVersionRemain() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder()
                .baseName("a")
                .baseTime(1.5e9)
                .baseUnit("V")
                .baseValue(1.0)
                .baseSum(1.0)
                .value(1.0)
                .build());

    SenmlRecord record = pack.resolve(at(NOW)).getFirst();

    assertThat(record.getBaseName()).isNull();
    assertThat(record.getBaseTime()).isNull();
    assertThat(record.getBaseUnit()).isNull();
    assertThat(record.getBaseValue()).isNull();
    assertThat(record.getBaseSum()).isNull();
  }

  @Test
  void givenMissingName_whenResolving_thenReportsViolation() {
    SenmlPack pack = SenmlPack.of(SenmlRecord.builder().value(1.0).build());

    assertThat(violationsOf(pack))
        .containsExactly(SenmlViolation.from(0, INVALID_NAME, INVALID_NAME_TEMPLATE));
  }

  @Test
  void givenNameWithInvalidCharacters_whenResolving_thenReportsViolation() {
    SenmlPack pack = SenmlPack.of(SenmlRecord.builder().name("-temp").value(1.0).build());

    assertThat(violationsOf(pack))
        .containsExactly(SenmlViolation.from(0, INVALID_NAME, INVALID_NAME_TEMPLATE));
  }

  @Test
  void givenNeitherValueNorSum_whenResolving_thenReportsViolation() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder().baseName("dev:").baseTime(1.5e9).build(),
            SenmlRecord.builder().name("a").value(1.0).build());

    assertThat(violationsOf(pack))
        .containsExactly(SenmlViolation.from(0, MISSING_VALUE, MISSING_VALUE_TEMPLATE));
  }

  @Test
  void givenMultipleValueFields_whenResolving_thenReportsViolation() {
    SenmlPack pack =
        SenmlPack.of(SenmlRecord.builder().name("a").value(1.0).booleanValue(true).build());

    assertThat(violationsOf(pack))
        .containsExactly(
            SenmlViolation.from(0, MULTIPLE_VALUE_FIELDS, MULTIPLE_VALUE_FIELDS_TEMPLATE));
  }

  @Test
  void givenTimeOverflowingToNegativeInfinity_whenResolving_thenReportsTimeOverflow() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder()
                .name("a")
                .value(1.0)
                .baseTime(-Double.MAX_VALUE)
                .time(-Double.MAX_VALUE)
                .build());

    assertThat(violationsOf(pack))
        .containsExactly(SenmlViolation.from(0, TIME_NOT_FINITE, TIME_NOT_FINITE_TEMPLATE));
  }

  @Test
  void givenOverflowingResolvedNumbers_whenResolving_thenReportsViolations() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder()
                .baseName("a")
                .baseValue(Double.MAX_VALUE)
                .baseSum(Double.MAX_VALUE)
                .baseTime(Double.MAX_VALUE)
                .value(Double.MAX_VALUE)
                .sum(Double.MAX_VALUE)
                .time(Double.MAX_VALUE)
                .build());

    assertThat(violationsOf(pack))
        .containsExactly(
            SenmlViolation.from(0, VALUE_NOT_FINITE, VALUE_NOT_FINITE_TEMPLATE),
            SenmlViolation.from(0, SUM_NOT_FINITE, SUM_NOT_FINITE_TEMPLATE),
            SenmlViolation.from(0, TIME_NOT_FINITE, TIME_NOT_FINITE_TEMPLATE));
  }

  @Test
  void givenOverflowAndOtherProblemsInOneRecord_whenResolving_thenReportsAllOfThem() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder()
                .name("-a")
                .baseValue(Double.MAX_VALUE)
                .value(Double.MAX_VALUE)
                .stringValue("x")
                .build());

    assertThat(violationsOf(pack))
        .containsExactly(
            SenmlViolation.from(0, VALUE_NOT_FINITE, VALUE_NOT_FINITE_TEMPLATE),
            SenmlViolation.from(0, INVALID_NAME, INVALID_NAME_TEMPLATE),
            SenmlViolation.from(0, MULTIPLE_VALUE_FIELDS, MULTIPLE_VALUE_FIELDS_TEMPLATE));
  }

  @Test
  void givenManyInvalidRecords_whenResolving_thenReportsAllViolationsInPackOrder() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder().name("-a").value(1.0).stringValue("x").build(),
            SenmlRecord.builder().name("ok").value(1.0).build(),
            SenmlRecord.builder().name("b").build(),
            SenmlRecord.builder().value(1.0).build());

    assertThatThrownBy(() -> pack.resolve(strict(NOW)))
        .isInstanceOfSatisfying(
            SenmlViolationException.class,
            e ->
                assertThat(e.getViolations())
                    .containsExactly(
                        SenmlViolation.from(0, INVALID_NAME, INVALID_NAME_TEMPLATE),
                        SenmlViolation.from(
                            0, MULTIPLE_VALUE_FIELDS, MULTIPLE_VALUE_FIELDS_TEMPLATE),
                        SenmlViolation.from(2, MISSING_VALUE, MISSING_VALUE_TEMPLATE),
                        SenmlViolation.from(3, INVALID_NAME, INVALID_NAME_TEMPLATE)))
        .hasMessage(
            "4 SenML violation(s): record #0 resolved name empty or contains invalid characters;"
                + " record #0 more than one value field; record #2 no value field (v, vs, vb, vd) and no sum (s); record #3"
                + " resolved name empty or contains invalid characters");
  }

  @Test
  void givenDefaultOptions_whenResolvingUnusualNames_thenAcceptsThem() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder().name("/temp").value(1.0).build(),
            SenmlRecord.builder().name("a b").value(1.0).build());

    assertThat(pack.resolve(at(NOW)).stream().map(SenmlRecord::getName))
        .containsExactly("/temp", "a b");
  }

  @Test
  void givenDefaultOptions_whenResolvingEmptyName_thenReportsViolation() {
    SenmlPack pack = SenmlPack.of(SenmlRecord.builder().value(1.0).build());

    assertThatThrownBy(() -> pack.resolve(at(NOW)))
        .isInstanceOfSatisfying(
            SenmlViolationException.class,
            e ->
                assertThat(e.getViolations())
                    .containsExactly(SenmlViolation.from(0, INVALID_NAME, INVALID_NAME_TEMPLATE)));
  }

  @Test
  void givenDefaultOptions_whenResolvingSeveralValueFields_thenKeepsThem() {
    SenmlPack pack =
        SenmlPack.of(SenmlRecord.builder().name("a").value(1.0).stringValue("x").build());

    SenmlRecord resolved = pack.resolve(at(NOW)).getFirst();

    assertThat(resolved.getValue()).isEqualTo(1.0);
    assertThat(resolved.getStringValue()).isEqualTo("x");
  }

  @Test
  void givenDefaultOptions_whenResolvingRecordWithoutValueAndSum_thenKeepsIt() {
    SenmlPack pack = SenmlPack.of(SenmlRecord.builder().name("a").build());

    SenmlRecord resolved = pack.resolve(at(NOW)).getFirst();

    assertThat(resolved.getName()).isEqualTo("a");
    assertThat(resolved.getValue()).isNull();
  }

  @Test
  void givenNamesRuleStrict_whenResolvingNameStartingWithSlash_thenReportsViolation() {
    SenmlPack pack = SenmlPack.of(SenmlRecord.builder().name("/temp").value(1.0).build());

    assertThat(violationsOf(pack))
        .containsExactly(SenmlViolation.from(0, INVALID_NAME, INVALID_NAME_TEMPLATE));
  }

  private static List<SenmlViolation> violationsOf(SenmlPack pack) {
    try {
      pack.resolve(strict(NOW));
    } catch (SenmlViolationException e) {
      return e.getViolations();
    }
    throw new AssertionError("Expected SenmlViolationException");
  }

  private static SenmlRecord.Builder resolved(String name, double time) {
    return SenmlRecord.builder().name(name).time(time);
  }

  @Test
  void givenBuilder_whenToString_thenListsRecordsAddedSoFar() {
    SenmlPack.Builder builder = SenmlPack.builder().add(A).add(B);

    assertThat(builder)
        .hasToString("SenmlPack.Builder[SenmlRecord[n=a, v=1.0], SenmlRecord[n=b, v=2.0]]");
    assertThat(SenmlPack.builder()).hasToString("SenmlPack.Builder[]");
  }

  @Test
  void givenStreamOfRecords_whenCollecting_thenCreatesPackInEncounterOrder() {
    SenmlPack pack = Stream.of(A, B, A).collect(SenmlPack.collector());

    assertThat(pack).isEqualTo(SenmlPack.of(A, B, A));
  }

  @Test
  void givenFilteredPackStream_whenCollecting_thenKeepsMatchingRecords() {
    SenmlPack pack =
        SenmlPack.of(A, B, A).stream()
            .filter(record -> "b".equals(record.getName()))
            .collect(SenmlPack.collector());

    assertThat(pack).isEqualTo(SenmlPack.of(B));
  }

  @Test
  void givenEmptyStream_whenCollecting_thenReturnsEmptySingleton() {
    assertThat(Stream.<SenmlRecord>empty().collect(SenmlPack.collector())).isSameAs(SenmlPack.of());
  }

  @Test
  void givenLargeParallelStream_whenCollecting_thenPreservesEncounterOrder() {
    List<SenmlRecord> records =
        IntStream.range(0, 1000)
            .mapToObj(i -> SenmlRecord.builder().name("r" + i).value((double) i).build())
            .toList();

    SenmlPack pack = records.parallelStream().collect(SenmlPack.collector());

    assertThat(pack.getRecords()).containsExactlyElementsOf(records);
  }

  @SuppressWarnings("NullAway")
  @Test
  void givenNullRecord_whenCollecting_thenThrows() {
    assertThatThrownBy(() -> Stream.of(A, null).collect(SenmlPack.collector()))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void
      givenCollector_whenRequestedTwiceAndReused_thenSharesInstanceAndKeepsCollectionsIndependent() {
    Collector<SenmlRecord, ?, SenmlPack> collector = SenmlPack.collector();

    SenmlPack first = Stream.of(A).collect(collector);
    SenmlPack second = Stream.of(B, B).collect(collector);

    assertThat(SenmlPack.collector()).isSameAs(collector);
    assertThat(first).isEqualTo(SenmlPack.of(A));
    assertThat(second).isEqualTo(SenmlPack.of(B, B));
  }

  @Test
  void givenDefaultBaseVersion_whenResolving_thenOmitsIt() {
    SenmlPack pack = SenmlPack.of(SenmlRecord.builder().baseVersion(10).name("a").value(1).build());

    SenmlPack resolved = pack.resolve(at(NOW));

    assertThat(resolved.getFirst().getBaseVersion()).isNull();
    assertThat(resolved.isResolved()).isTrue();
  }

  @Test
  void givenRfcExamples_whenCheckingResolved_thenOnlyResolvedDataIs() {
    assertThat(RfcExamples.RESOLVED_DATA.isResolved()).isTrue();
    assertThat(RfcExamples.MULTIPLE_MEASUREMENTS.isResolved()).isFalse();
    assertThat(RfcExamples.MULTIPLE_MEASUREMENTS.resolve().isResolved()).isTrue();
    assertThat(SenmlPack.of().isResolved()).isTrue();
  }

  @Test
  void givenRecordsNotInResolvedForm_whenCheckingResolved_thenReturnsFalse() {
    SenmlRecord resolved = SenmlRecord.builder().name("a").value(1).time(1.7e9).build();

    assertThat(SenmlPack.of(resolved).isResolved()).isTrue();
    assertThat(SenmlPack.of(resolved.toBuilder().baseUnit("V").build()).isResolved()).isFalse();
    assertThat(SenmlPack.of(resolved.toBuilder().time(null).build()).isResolved()).isFalse();
    assertThat(SenmlPack.of(resolved.toBuilder().time(-5).build()).isResolved()).isFalse();
    assertThat(SenmlPack.of(resolved.toBuilder().baseVersion(10).build()).isResolved()).isFalse();
  }

  @Test
  void givenNonDefaultBaseVersion_whenCheckingResolved_thenRequiresItInEveryRecord() {
    SenmlRecord withVersion =
        SenmlRecord.builder().baseVersion(11).name("a").value(1).time(1.7e9).build();
    SenmlRecord withoutVersion = SenmlRecord.builder().name("b").value(1).time(1.7e9).build();

    assertThat(SenmlPack.of(withVersion, withVersion).isResolved()).isTrue();
    assertThat(SenmlPack.of(withVersion, withoutVersion).isResolved()).isFalse();
  }

  @Test
  void givenResolvedValidPack_whenResolving_thenReturnsSameInstance() {
    SenmlPack pack = RfcExamples.RESOLVED_DATA;

    assertThat(pack.resolve()).isSameAs(pack);
  }

  @Test
  void givenResolvedInvalidPack_whenResolving_thenStillValidates() {
    SenmlPack withoutValue = SenmlPack.of(SenmlRecord.builder().name("a").time(1.7e9).build());

    assertThat(withoutValue.isResolved()).isTrue();
    assertThatThrownBy(() -> withoutValue.resolve(strict(NOW)))
        .isInstanceOf(SenmlViolationException.class);
  }

  @Test
  void givenResolvedPack_whenSortingByTime_thenOrdersRecordsChronologically() {
    SenmlRecord late = SenmlRecord.builder().name("a").value(1).time(1.7e9 + 60).build();
    SenmlRecord early = SenmlRecord.builder().name("b").value(2).time(1.7e9).build();
    SenmlRecord middle = SenmlRecord.builder().name("c").value(3).time(1.7e9 + 30).build();

    SenmlPack sorted = SenmlPack.of(late, early, middle).sortedByTime();

    assertThat(sorted.getRecords()).containsExactly(early, middle, late);
    assertThat(sorted.isResolved()).isTrue();
  }

  @Test
  void givenResolvedPackWithEqualKeys_whenSorting_thenKeepsTheirOrder() {
    SenmlRecord first = SenmlRecord.builder().name("a").value(1).time(1.7e9 + 60).build();
    SenmlRecord second = SenmlRecord.builder().name("b").value(2).time(1.7e9).build();
    SenmlRecord third = SenmlRecord.builder().name("c").value(3).time(1.7e9).build();

    SenmlPack sorted = SenmlPack.of(first, second, third).sortedByTime();

    assertThat(sorted.getRecords()).containsExactly(second, third, first);
  }

  @Test
  void givenReceivedPack_whenResolvingAndSorting_thenSortsResolvedRecords() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder()
                .baseName("dev:")
                .baseTime(1.7e9)
                .name("a")
                .time(60)
                .value(1)
                .build(),
            SenmlRecord.builder().name("b").value(2).build());

    SenmlPack sorted = pack.resolve().sortedByTime();

    assertThat(sorted.getRecords())
        .extracting(SenmlRecord::getName, SenmlRecord::getTime)
        .containsExactly(tuple("dev:b", 1.7e9), tuple("dev:a", 1.7e9 + 60));
  }

  @Test
  void givenEmptyPack_whenSorting_thenReturnsEmptyPack() {
    assertThat(SenmlPack.of().sortedByTime()).isEqualTo(SenmlPack.of());
  }

  @Test
  void givenUnresolvedPack_whenSorting_thenThrows() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder().baseName("dev:").name("a").value(1).time(1.7e9).build(),
            SenmlRecord.builder().name("b").value(2).time(1.6e9).build());

    assertThatThrownBy(pack::sortedByTime).isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> pack.sorted(SenmlRecord::getName))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void givenPackWithRelativeTime_whenSorting_thenThrows() {
    SenmlPack pack = SenmlPack.of(SenmlRecord.builder().name("a").value(1).time(-5).build());

    assertThatThrownBy(pack::sortedByTime).isInstanceOf(IllegalStateException.class);
  }

  @Test
  void givenRfcResolvedExample_whenSortingWithoutResolving_thenSortsIt() {
    SenmlPack pack = RfcExamples.RESOLVED_DATA;

    SenmlPack sorted = pack.sorted(SenmlRecord::getUnit);

    assertThat(sorted.getRecords()).containsExactlyInAnyOrderElementsOf(pack.getRecords());
    assertThat(sorted.getRecords())
        .isSortedAccordingTo(
            Comparator.comparing(SenmlRecord::getUnit)
                .thenComparing(SenmlRecord::getTime, Comparator.naturalOrder()));
  }

  @Test
  void givenSameNonDefaultBaseVersionInEveryRecord_whenSorting_thenSortsPack() {
    SenmlRecord late = SenmlRecord.builder().baseVersion(11).name("a").value(1).time(1.8e9).build();
    SenmlRecord early =
        SenmlRecord.builder().baseVersion(11).name("b").value(2).time(1.7e9).build();

    assertThat(SenmlPack.of(late, early).sortedByTime().getRecords()).containsExactly(early, late);
  }

  static Stream<SenmlRecord> recordsNotInResolvedForm() {
    SenmlRecord.Builder resolved = SenmlRecord.builder().name("a").value(1).time(1.7e9);
    return Stream.of(
        resolved.build().toBuilder().time(null).build(),
        resolved.build().toBuilder().time(60).build(),
        resolved.build().toBuilder().baseVersion(10).build(),
        resolved.build().toBuilder().baseTime(1.7e9).build(),
        resolved.build().toBuilder().baseUnit("V").build(),
        resolved.build().toBuilder().baseValue(1).build(),
        resolved.build().toBuilder().baseSum(1).build());
  }

  @ParameterizedTest
  @MethodSource("recordsNotInResolvedForm")
  void givenRecordNotInResolvedForm_whenSorting_thenThrows(SenmlRecord record) {
    SenmlRecord other = SenmlRecord.builder().name("b").value(2).time(1.6e9).build();
    SenmlPack pack = SenmlPack.of(other, record);

    assertThatThrownBy(pack::sortedByTime).isInstanceOf(IllegalStateException.class);
    assertThat(pack.resolve(at(Instant.ofEpochSecond(1_700_000_000))).sortedByTime()).hasSize(2);
  }

  @Test
  void givenMixedBaseVersions_whenSorting_thenThrows() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder().baseVersion(11).name("a").value(1).time(1.8e9).build(),
            SenmlRecord.builder().name("b").value(2).time(1.7e9).build());

    assertThatThrownBy(pack::sortedByTime).isInstanceOf(IllegalStateException.class);
  }

  @Test
  void givenResolvedPackWithNullKeys_whenSortingByKey_thenPutsThemFirst() {
    SenmlRecord named = SenmlRecord.builder().name("a").value(1).time(1.7e9).build();
    SenmlRecord unnamed = SenmlRecord.builder().value(2).time(1.7e9).build();

    SenmlPack sorted = SenmlPack.of(named, unnamed).sorted(SenmlRecord::getName);

    assertThat(sorted.getRecords()).containsExactly(unnamed, named);
  }

  @Test
  @SuppressWarnings("NullAway")
  void givenNullKeyExtractor_whenSorting_thenThrows() {
    SenmlPack pack = RfcExamples.RESOLVED_DATA;

    assertThatThrownBy(() -> pack.sorted((Function<SenmlRecord, Double>) null))
        .isInstanceOf(NullPointerException.class);
  }

  private static SenmlResolveOptions at(Instant now) {
    return SenmlResolveOptions.builder().now(now).build();
  }

  private static SenmlResolveOptions strict(Instant now) {
    return SenmlResolveOptions.builder()
        .now(now)
        .namesRuleStrict(true)
        .singleValueRuleStrict(true)
        .missingValueRuleStrict(true)
        .build();
  }

  @Test
  void givenRegularExtension_whenResolving_thenKeepsItOnResolvedRecord() {
    SenmlExtension extension = SenmlExtension.of("x", "text");
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder().baseName("dev:").build(),
            SenmlRecord.builder().name("a").value(1).extension(extension).build());

    SenmlPack resolved = pack.resolve(Instant.EPOCH);

    assertThat(resolved.getLast().getExtensions()).containsExactly(extension);
  }

  @Test
  void givenBaseExtension_whenResolving_thenDropsItFromResolvedRecords() {
    SenmlExtension regular = SenmlExtension.of("x", 1);
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder()
                .name("a")
                .value(1)
                .extension(SenmlExtension.of("bx", 1))
                .extension(regular)
                .build(),
            SenmlRecord.builder().name("b").value(2).build());

    SenmlPack resolved = pack.resolve(Instant.EPOCH);

    assertThat(resolved.get(0).getExtensions()).containsExactly(regular);
    assertThat(resolved.get(1).getExtensions()).isEmpty();
    assertThat(resolved.isResolved()).isTrue();
  }

  @Test
  void givenBaseExtension_whenCheckingResolved_thenIsNotResolved() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder()
                .name("a")
                .time(1.7e9)
                .value(1)
                .extension(SenmlExtension.of("bx", 1))
                .build());

    assertThat(pack.isResolved()).isFalse();
    assertThat(pack.resolve(Instant.EPOCH).isResolved()).isTrue();
  }

  @Test
  void givenUnknownMandatoryExtension_whenResolving_thenReportsItWithRecordIndex() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder().name("a").value(1).build(),
            SenmlRecord.builder().name("b").value(2).extension(SenmlExtension.of("x_", 1)).build());

    assertThatThrownBy(() -> pack.resolve(Instant.EPOCH))
        .isInstanceOfSatisfying(
            SenmlViolationException.class,
            e ->
                assertThat(e.getViolations())
                    .containsExactly(
                        SenmlViolation.from(
                            1,
                            SenmlResolution.UNKNOWN_MANDATORY_EXTENSION,
                            SenmlResolution.UNKNOWN_MANDATORY_EXTENSION_TEMPLATE + "x_")));
  }

  @Test
  void givenUnknownMandatoryBaseExtension_whenResolving_thenReportsIt() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder()
                .name("a")
                .value(1)
                .extension(SenmlExtension.of("bx_", 1))
                .build());

    assertThatThrownBy(() -> pack.resolve(Instant.EPOCH))
        .isInstanceOfSatisfying(
            SenmlViolationException.class,
            e ->
                assertThat(e.getViolations())
                    .extracting(SenmlViolation::getCode)
                    .containsExactly(SenmlResolution.UNKNOWN_MANDATORY_EXTENSION));
  }

  @Test
  void givenKnownMandatoryExtension_whenResolving_thenAcceptsAndKeepsIt() {
    SenmlExtension extension = SenmlExtension.of("x_", 1);
    SenmlPack pack =
        SenmlPack.of(SenmlRecord.builder().name("a").value(1).extension(extension).build());
    SenmlResolveOptions options =
        SenmlResolveOptions.builder().now(Instant.EPOCH).mandatoryExtension("x_").build();

    SenmlPack resolved = pack.resolve(options);

    assertThat(resolved.getFirst().getExtensions()).containsExactly(extension);
    assertThat(resolved.resolve(options)).isSameAs(resolved);
  }

  @Test
  void givenUnknownMandatoryExtension_whenResolvingResolvedPack_thenReportsIt() {
    SenmlExtension extension = SenmlExtension.of("x_", 1);
    SenmlPack resolved =
        SenmlPack.of(
            SenmlRecord.builder().name("a").value(1).time(1.7e9).extension(extension).build());
    assertThat(resolved.isResolved()).isTrue();

    assertThatThrownBy(resolved::resolve)
        .isInstanceOfSatisfying(
            SenmlViolationException.class,
            e ->
                assertThat(e.getViolations())
                    .extracting(SenmlViolation::getCode)
                    .containsExactly(SenmlResolution.UNKNOWN_MANDATORY_EXTENSION));
  }

  @Test
  void givenSeveralUnknownMandatoryExtensions_whenResolving_thenReportsEachOnce() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder()
                .name("a")
                .value(1)
                .extension(SenmlExtension.of("x_", 1))
                .extension(SenmlExtension.of("y_", 1))
                .extension(SenmlExtension.of("z", 1))
                .build());

    assertThatThrownBy(() -> pack.resolve(Instant.EPOCH))
        .isInstanceOfSatisfying(
            SenmlViolationException.class,
            e ->
                assertThat(e.getViolations())
                    .extracting(SenmlViolation::getMessage)
                    .containsExactly(
                        SenmlResolution.UNKNOWN_MANDATORY_EXTENSION_TEMPLATE + "x_",
                        SenmlResolution.UNKNOWN_MANDATORY_EXTENSION_TEMPLATE + "y_"));
  }

  @Test
  void givenMandatoryExtensionDeclared_whenResolvingItsBaseExtension_thenAccepts() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder()
                .name("a")
                .value(1)
                .extension(SenmlExtension.of("btag_", 1))
                .extension(SenmlExtension.of("tag_", 2))
                .build());
    SenmlResolveOptions options =
        SenmlResolveOptions.builder()
            .now(Instant.EPOCH)
            .mandatoryExtension("tag_")
            .baseExtension("btag_", SenmlBaseExtensionMode.DEFAULT)
            .build();

    SenmlPack resolved = pack.resolve(options);

    assertThat(resolved.getFirst().getExtensions().labels()).containsExactly("tag_");
  }

  @Test
  void givenOtherMandatoryExtensionDeclared_whenResolvingBaseExtension_thenReportsIt() {
    SenmlPack pack =
        SenmlPack.of(
            SenmlRecord.builder()
                .name("a")
                .value(1)
                .extension(SenmlExtension.of("bfoo_", 1))
                .build());
    SenmlResolveOptions options =
        SenmlResolveOptions.builder().now(Instant.EPOCH).mandatoryExtension("qux_").build();

    assertThatThrownBy(() -> pack.resolve(options))
        .isInstanceOfSatisfying(
            SenmlViolationException.class,
            e ->
                assertThat(e.getViolations())
                    .extracting(SenmlViolation::getMessage)
                    .containsExactly(
                        SenmlResolution.UNKNOWN_MANDATORY_EXTENSION_TEMPLATE + "bfoo_"));
  }
}
