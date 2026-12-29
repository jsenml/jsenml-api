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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class SerializationTest {

  private static final SenmlRecord RECORD =
      SenmlRecord.builder()
          .baseName("urn:dev:ow:10e2073a01080063:")
          .baseTime(1.320067464e9)
          .baseUnit("V")
          .baseValue(1)
          .baseSum(2)
          .baseVersion(10)
          .name("voltage")
          .unit("A")
          .time(-1.25)
          .updateTime(60)
          .value(120.1)
          .sum(3.5)
          .build();

  private static final SenmlPack PACK =
      SenmlPack.of(
          RECORD,
          SenmlRecord.builder().name("label").stringValue("żółć").build(),
          SenmlRecord.builder().name("open").booleanValue(false).build(),
          SenmlRecord.builder()
              .name("blob")
              .dataValue(DataValue.wrap(new byte[] {1, 2, 3}))
              .build());

  private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

  private static final SenmlResolveOptions AT_NOW = SenmlResolveOptions.builder().now(NOW).build();

  /** Has base fields and records out of chronological order, so it is not in resolved form. */
  private static final SenmlPack UNRESOLVED =
      SenmlPack.of(
          SenmlRecord.builder()
              .baseName("urn:dev:ow:10e2073a01080063:")
              .baseTime(1.7e9)
              .baseUnit("V")
              .name("late")
              .time(10)
              .value(1)
              .build(),
          SenmlRecord.builder().name("early").time(5).value(2).build());

  @Test
  void givenRecord_whenSerializingAndDeserializing_thenEqualsOriginal() throws Exception {
    assertThat(roundTrip(RECORD)).isEqualTo(RECORD);
  }

  @Test
  void givenPack_whenSerializingAndDeserializing_thenEqualsOriginal() throws Exception {
    assertThat(roundTrip(PACK)).isEqualTo(PACK);
  }

  @Test
  void givenDataValue_whenSerializingAndDeserializing_thenEqualsOriginal() throws Exception {
    DataValue value = DataValue.wrap(new byte[] {1, 2, 3});

    assertThat(roundTrip(value)).isEqualTo(value);
    assertThat(roundTrip(DataValue.empty())).isEqualTo(DataValue.empty());
  }

  @Test
  void givenEmptyPack_whenSerializingAndDeserializing_thenEqualsEmpty() throws Exception {
    assertThat(roundTrip(SenmlPack.of())).isEqualTo(SenmlPack.of());
  }

  @Test
  void givenBuilders_whenSerializingAndDeserializing_thenBuildEqualObjects() throws Exception {
    SenmlRecord.Builder recordBuilder = RECORD.toBuilder();
    SenmlPack.Builder packBuilder = SenmlPack.builder().addAll(PACK);

    assertThat(roundTrip(recordBuilder).build()).isEqualTo(RECORD);
    assertThat(roundTrip(packBuilder).build()).isEqualTo(PACK);
  }

  @Test
  void givenResolveOptions_whenSerializingAndDeserializing_thenEqualsOriginal() throws Exception {
    SenmlResolveOptions options =
        SenmlResolveOptions.builder()
            .now(NOW)
            .namesRuleStrict(true)
            .singleValueRuleStrict(true)
            .missingValueRuleStrict(true)
            .defaultBaseExtensionMode(SenmlResolveOptions.BaseExtensionMode.COMBINE)
            .build();

    assertThat(roundTrip(options)).isEqualTo(options);
    assertThat(roundTrip(SenmlResolveOptions.defaults())).isEqualTo(SenmlResolveOptions.defaults());
    assertThat(
            roundTrip(
                    SenmlResolveOptions.builder()
                        .now(NOW)
                        .namesRuleStrict(true)
                        .singleValueRuleStrict(true)
                        .missingValueRuleStrict(true)
                        .defaultBaseExtensionMode(SenmlResolveOptions.BaseExtensionMode.COMBINE))
                .build())
        .isEqualTo(options);
  }

  @Test
  void givenDeserializedBuilder_whenModifying_thenOriginalIsUnchanged() throws Exception {
    SenmlRecord.Builder original = SenmlRecord.builder().name("a").value(1);

    roundTrip(original).value(2);

    assertThat(original.build().getValue()).isEqualTo(1.0);
  }

  @Test
  void givenResolvedPack_whenSerializingAndDeserializing_thenStaysResolved() throws Exception {
    assertThat(roundTrip(RfcExamples.RESOLVED_DATA).isResolved()).isTrue();
    assertThat(roundTrip(RfcExamples.MULTIPLE_MEASUREMENTS).isResolved()).isFalse();
  }

  @Test
  void
      givenUnresolvedPackSerializedBeforeResolving_whenResolvingAfterDeserializing_thenResolvesAsOriginal()
          throws Exception {
    SenmlPack deserialized = roundTrip(UNRESOLVED);

    assertThat(deserialized).isEqualTo(UNRESOLVED);
    assertThat(deserialized.isResolved()).isFalse();
    assertThat(deserialized.resolve(AT_NOW)).isEqualTo(UNRESOLVED.resolve(AT_NOW));
    assertThat(deserialized.resolve(AT_NOW).isResolved()).isTrue();
  }

  @Test
  void givenUnresolvedPackSerializedBeforeResolving_whenSortingAfterDeserializing_thenThrows()
      throws Exception {
    SenmlPack deserialized = roundTrip(UNRESOLVED);

    assertThatThrownBy(deserialized::sortedByTime).isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> deserialized.sorted(SenmlRecord::getName))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void
      givenUnresolvedPackSerializedBeforeResolving_whenResolvingAndSortingAfterDeserializing_thenSortsChronologically()
          throws Exception {
    SenmlPack sorted = roundTrip(UNRESOLVED).resolve(AT_NOW).sortedByTime();

    assertThat(sorted).isEqualTo(UNRESOLVED.resolve(AT_NOW).sortedByTime());
    assertThat(sorted.stream().map(SenmlRecord::getName))
        .containsExactly("urn:dev:ow:10e2073a01080063:early", "urn:dev:ow:10e2073a01080063:late");
  }

  @Test
  void
      givenResolvedPackSerializedAfterResolving_whenUsingItAfterDeserializing_thenBehavesAsOriginal()
          throws Exception {
    SenmlPack resolved = UNRESOLVED.resolve(AT_NOW);

    SenmlPack deserialized = roundTrip(resolved);

    assertThat(deserialized).isEqualTo(resolved);
    assertThat(deserialized.isResolved()).isTrue();
    assertThat(deserialized.resolve(AT_NOW)).isSameAs(deserialized);
    assertThat(deserialized.sortedByTime()).isEqualTo(resolved.sortedByTime());
  }

  @Test
  void givenResolvedStateCachedBeforeSerializing_whenCheckingAfterDeserializing_thenComputesAgain()
      throws Exception {
    SenmlPack resolved = UNRESOLVED.resolve(AT_NOW);
    assertThat(resolved.isResolved()).isTrue();
    assertThat(UNRESOLVED.isResolved()).isFalse();

    assertThat(roundTrip(resolved).isResolved()).isTrue();
    assertThat(roundTrip(UNRESOLVED).isResolved()).isFalse();
  }

  @Test
  void givenSortedPackSerialized_whenDeserializing_thenStaysResolvedAndSorted() throws Exception {
    SenmlPack sorted = UNRESOLVED.resolve(AT_NOW).sortedByTime();

    SenmlPack deserialized = roundTrip(sorted);

    assertThat(deserialized).isEqualTo(sorted);
    assertThat(deserialized.isResolved()).isTrue();
    assertThat(deserialized.sortedByTime()).isEqualTo(sorted);
  }

  @SuppressWarnings("unchecked")
  private static <T> T roundTrip(T object) throws Exception {
    assertThat(object).isInstanceOf(Serializable.class);
    return (T) deserialize(serialize((Serializable) object));
  }

  private static byte[] serialize(Serializable object) throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ObjectOutputStream output = new ObjectOutputStream(bytes)) {
      output.writeObject(object);
    }
    return bytes.toByteArray();
  }

  private static Object deserialize(byte[] bytes) throws IOException, ClassNotFoundException {
    try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
      return input.readObject();
    }
  }

  @Test
  void givenRecordWithExtensions_whenSerializingAndDeserializing_thenEqualsOriginal()
      throws Exception {
    SenmlRecord record =
        SenmlRecord.builder()
            .name("n")
            .value(1)
            .extension(SenmlExtension.of("a", "text"))
            .extension(SenmlExtension.of("b_", 2.5))
            .extension(SenmlExtension.of("c", true))
            .extension(SenmlExtension.of("d", DataValue.wrap(new byte[] {1, 2})))
            .build();

    SenmlRecord deserialized = roundTrip(record);

    assertThat(deserialized).isEqualTo(record);
    assertThat(deserialized.getExtensions().labels()).containsExactly("a", "b_", "c", "d");
  }

  @Test
  void givenEmptyExtensions_whenSerializingAndDeserializing_thenEqualsEmpty() throws Exception {
    assertThat(roundTrip(SenmlExtensions.empty())).isEqualTo(SenmlExtensions.empty());
  }
}
