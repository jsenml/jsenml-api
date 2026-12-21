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
import org.junit.jupiter.api.Test;

/**
 * Tests of {@code hashCode()}, which {@link DataValue} and {@link SenmlPack} compute once and keep.
 */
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
  void givenPack_whenCallingHashCodeRepeatedly_thenReturnsSameValueAsRecords() {
    SenmlPack pack = SenmlPack.of(record(), SenmlRecord.builder().name("a").value(1).build());

    int first = pack.hashCode();

    assertThat(pack.hashCode()).isEqualTo(first);
    assertThat(first).isEqualTo(pack.getRecords().hashCode());
  }

  @Test
  void givenObjectWithZeroHashCode_whenCallingHashCodeRepeatedly_thenReturnsZero() {
    DataValue value = DataValue.copyOf(new byte[] {-31});

    assertThat(value.hashCode()).isZero();
    assertThat(value.hashCode()).isZero();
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
    SenmlPack pack = SenmlPack.of(record());
    DataValue value = DataValue.copyOf(new byte[] {1, 2, 3});
    int packHash = pack.hashCode();
    int valueHash = value.hashCode();

    assertThat(roundTrip(pack).hashCode()).isEqualTo(packHash);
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
