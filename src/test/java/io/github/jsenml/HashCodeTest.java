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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Arrays;
import java.util.Objects;
import org.junit.jupiter.api.Test;

/** Tests of {@code hashCode()}, which value classes compute once and keep. */
class HashCodeTest {

  private static SenmlRecord record() {
    return SenmlRecord.builder()
        .baseName("urn:dev:ow:10e2073a01080063:")
        .name("voltage")
        .unit("V")
        .value(120.1)
        .extension("accuracy", 0.1)
        .extension("raw", DataValue.wrap(new byte[] {1, 2, 3}))
        .build();
  }

  @Test
  void givenRecord_whenCallingHashCodeRepeatedly_thenReturnsSameValue() {
    SenmlRecord record = record();

    int first = record.hashCode();

    assertThat(record.hashCode()).isEqualTo(first);
    assertThat(record.hashCode()).isEqualTo(first);
  }

  @Test
  void givenEqualRecordsAndOneWithCachedHashCode_whenComparingHashCodes_thenEqual() {
    SenmlRecord cached = record();
    SenmlRecord fresh = record();
    cached.hashCode();

    assertThat(cached).isEqualTo(fresh);
    assertThat(cached.hashCode()).isEqualTo(fresh.hashCode());
  }

  @Test
  void givenRecord_whenHashing_thenDoesNotChangeFromFieldBasedValue() {
    // 'n' = "a", 'v' = 1.0 only, so the expected value is spelled out to pin the algorithm
    SenmlRecord record = SenmlRecord.builder().name("a").value(1).build();

    int expected = 1;
    for (Object field :
        new Object[] {
          null, null, null, null, null, null, "a", null, 1.0, null, null, null, null, null, null
        }) {
      expected = 31 * expected + Objects.hashCode(field);
    }
    expected = 31 * expected + SenmlExtensions.empty().hashCode();

    assertThat(record.hashCode()).isEqualTo(expected);
  }

  @Test
  void givenPack_whenCallingHashCodeRepeatedly_thenReturnsSameValueAsRecords() {
    SenmlPack pack = SenmlPack.of(record(), SenmlRecord.builder().name("a").value(1).build());

    int first = pack.hashCode();

    assertThat(pack.hashCode()).isEqualTo(first);
    assertThat(first).isEqualTo(pack.getRecords().hashCode());
  }

  @Test
  void givenExtensions_whenCallingHashCodeRepeatedly_thenReturnsSameValue() {
    SenmlExtensions extensions = record().getExtensions();

    int first = extensions.hashCode();

    assertThat(extensions.hashCode()).isEqualTo(first);
    assertThat(extensions.toBuilder().build().hashCode()).isEqualTo(first);
  }

  @Test
  void givenObjectWithZeroHashCode_whenCallingHashCodeRepeatedly_thenReturnsZero() {
    SenmlExtensions extensions = SenmlExtensions.builder().build();

    assertThat(extensions.hashCode()).isZero();
    assertThat(extensions.hashCode()).isZero();
  }

  @Test
  void givenDataValue_whenCallingHashCodeRepeatedly_thenReturnsSameValueAsArray() {
    byte[] octets = {1, 2, 3};
    DataValue value = DataValue.copyOf(octets);

    int first = value.hashCode();

    assertThat(value.hashCode()).isEqualTo(first);
    assertThat(first).isEqualTo(Arrays.hashCode(octets));
    assertThat(DataValue.empty().hashCode()).isEqualTo(Arrays.hashCode(new byte[0]));
  }

  @Test
  void givenObjectsWithCachedHashCode_whenSerializingAndDeserializing_thenHashCodeEqualsOriginal()
      throws Exception {
    SenmlRecord record = record();
    SenmlPack pack = SenmlPack.of(record);
    SenmlExtensions extensions = record.getExtensions();
    DataValue value = DataValue.copyOf(new byte[] {1, 2, 3});
    int recordHash = record.hashCode();
    int packHash = pack.hashCode();
    int extensionsHash = extensions.hashCode();
    int valueHash = value.hashCode();

    assertThat(roundTrip(record).hashCode()).isEqualTo(recordHash);
    assertThat(roundTrip(pack).hashCode()).isEqualTo(packHash);
    assertThat(roundTrip(extensions).hashCode()).isEqualTo(extensionsHash);
    assertThat(roundTrip(value).hashCode()).isEqualTo(valueHash);
  }

  @SuppressWarnings("unchecked")
  private static <T> T roundTrip(T object) throws Exception {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
      out.writeObject(object);
    }
    try (ObjectInputStream in =
        new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
      return (T) in.readObject();
    }
  }
}
