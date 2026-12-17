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
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ReadOnlyBufferException;
import org.junit.jupiter.api.Test;

class DataValueTest {

  private static final byte[] BYTES = {1, 2, 3, 4, 5};

  @Test
  void givenEmptyValue_whenCreatedInAnyWay_thenIsTheSharedSingleton() throws IOException {
    assertThat(DataValue.empty().size()).isZero();
    assertThat(DataValue.empty().isEmpty()).isTrue();
    assertThat(DataValue.wrap(new byte[0])).isSameAs(DataValue.empty());
    assertThat(DataValue.copyOf(new byte[0])).isSameAs(DataValue.empty());
    assertThat(DataValue.fromBase64("")).isSameAs(DataValue.empty());
    assertThat(DataValue.readFrom(new ByteArrayInputStream(BYTES), 0)).isSameAs(DataValue.empty());
  }

  @Test
  void givenIndex_whenByteAt_thenReturnsOctet() {
    DataValue value = DataValue.wrap(new byte[] {1, (byte) 0xff, 3});

    assertThat(value.byteAt(0)).isEqualTo((byte) 1);
    assertThat(value.byteAt(1)).isEqualTo((byte) 0xff);
    assertThat(value.byteAt(2)).isEqualTo((byte) 3);
  }

  @Test
  void givenIndexOutOfRange_whenByteAt_thenThrowsIndexOutOfBoundsException() {
    DataValue value = DataValue.wrap(BYTES);

    assertThatThrownBy(() -> value.byteAt(-1))
        .isInstanceOf(IndexOutOfBoundsException.class)
        .hasMessage("index -1 is out of bounds for size 5");
    assertThatThrownBy(() -> value.byteAt(5)).isInstanceOf(IndexOutOfBoundsException.class);
    assertThatThrownBy(() -> DataValue.empty().byteAt(0))
        .isInstanceOf(IndexOutOfBoundsException.class);
  }

  @Test
  void givenLength_whenCopyTo_thenCopiesFirstOctetsAtOffset() {
    byte[] target = new byte[6];

    DataValue.wrap(BYTES).copyTo(target, 2, 3);

    assertThat(target).containsExactly(0, 0, 1, 2, 3, 0);
  }

  @Test
  void givenZeroLength_whenCopyTo_thenCopiesNothing() {
    byte[] target = new byte[2];

    DataValue.wrap(BYTES).copyTo(target, 2, 0);

    assertThat(target).containsExactly(0, 0);
  }

  @Test
  void givenBadLengthOrOffset_whenCopyToWithLength_thenThrowsIndexOutOfBoundsException() {
    DataValue value = DataValue.wrap(BYTES);

    assertThatThrownBy(() -> value.copyTo(new byte[9], 0, 6))
        .isInstanceOf(IndexOutOfBoundsException.class);
    assertThatThrownBy(() -> value.copyTo(new byte[9], 0, -1))
        .isInstanceOf(IndexOutOfBoundsException.class);
    assertThatThrownBy(() -> value.copyTo(new byte[9], 7, 3))
        .isInstanceOf(IndexOutOfBoundsException.class);
    assertThatThrownBy(() -> value.copyTo(new byte[9], -1, 3))
        .isInstanceOf(IndexOutOfBoundsException.class);
  }

  @Test
  void givenStream_whenReadFrom_thenReadsExactlyLengthOctets() throws IOException {
    ByteArrayInputStream in = new ByteArrayInputStream(new byte[] {1, 2, 3, 4, 5, 6});

    DataValue value = DataValue.readFrom(in, 4);

    assertThat(value.toByteArray()).containsExactly(1, 2, 3, 4);
    assertThat(in.read()).isEqualTo(5);
  }

  @Test
  void givenStreamReturningFewOctetsAtATime_whenReadFrom_thenReadsAll() throws IOException {
    byte[] data = new byte[20_000];
    for (int i = 0; i < data.length; i++) {
      data[i] = (byte) i;
    }
    InputStream slow =
        new ByteArrayInputStream(data) {
          @Override
          public synchronized int read(byte[] b, int off, int len) {
            return super.read(b, off, Math.min(len, 1000));
          }
        };

    assertThat(DataValue.readFrom(slow, data.length).toByteArray()).isEqualTo(data);
  }

  @Test
  void givenStreamWithTooFewOctets_whenReadFrom_thenThrowsEofException() {
    assertThatThrownBy(() -> DataValue.readFrom(new ByteArrayInputStream(BYTES), 6))
        .isInstanceOf(EOFException.class)
        .hasMessage("Expected 6 octets, got 5");
    assertThatThrownBy(() -> DataValue.readFrom(new ByteArrayInputStream(new byte[0]), 1))
        .isInstanceOf(EOFException.class);
  }

  @Test
  void givenHugeLengthAndShortStream_whenReadFrom_thenFailsWithoutAllocatingLength() {
    assertThatThrownBy(() -> DataValue.readFrom(new ByteArrayInputStream(BYTES), Integer.MAX_VALUE))
        .isInstanceOf(EOFException.class);
  }

  @Test
  @SuppressWarnings("NullAway")
  void givenNegativeLengthOrNullStream_whenReadFrom_thenThrows() {
    assertThatThrownBy(() -> DataValue.readFrom(new ByteArrayInputStream(BYTES), -1))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> DataValue.readFrom(null, 1)).isInstanceOf(NullPointerException.class);
  }

  @Test
  void givenArray_whenWrap_thenArrayIsNotCopied() {
    byte[] bytes = BYTES.clone();
    DataValue value = DataValue.wrap(bytes);

    bytes[0] = 9;

    assertThat(value.toByteArray()).startsWith(9);
  }

  @Test
  void givenArray_whenCopyOf_thenArrayIsCopied() {
    byte[] bytes = BYTES.clone();
    DataValue value = DataValue.copyOf(bytes);

    bytes[0] = 9;

    assertThat(value.toByteArray()).isEqualTo(BYTES);
  }

  @Test
  @SuppressWarnings("NullAway")
  void givenNull_whenWrapOrCopyOfOrFromBase64_thenThrowsNullPointerException() {
    assertThatThrownBy(() -> DataValue.wrap(null)).isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> DataValue.copyOf(null)).isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> DataValue.fromBase64(null)).isInstanceOf(NullPointerException.class);
  }

  @Test
  void givenValue_whenToByteArray_thenReturnsCopy() {
    DataValue value = DataValue.wrap(BYTES.clone());

    value.toByteArray()[0] = 9;

    assertThat(value.toByteArray()).isEqualTo(BYTES);
  }

  @Test
  void givenBase64Text_whenFromBase64_thenDecodesWithOrWithoutPadding() {
    DataValue expected = DataValue.wrap(new byte[] {(byte) 0xfb, (byte) 0xff});

    assertThat(DataValue.fromBase64("-_8")).isEqualTo(expected);
    assertThat(DataValue.fromBase64("-_8=")).isEqualTo(expected);
  }

  @Test
  void givenInvalidBase64_whenFromBase64_thenThrowsIllegalArgumentException() {
    assertThatThrownBy(() -> DataValue.fromBase64("+/8="))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("SenML field 'vd' must be base64url text")
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void givenValue_whenToBase64_thenIsUnpaddedBase64Url() {
    assertThat(DataValue.wrap(new byte[] {(byte) 0xfb, (byte) 0xff}).toBase64()).isEqualTo("-_8");
    assertThat(DataValue.wrap(new byte[] {1}).toBase64()).isEqualTo("AQ");
    assertThat(DataValue.wrap(new byte[0]).toBase64()).isEmpty();
  }

  @Test
  void givenValue_whenSizeAndIsEmpty_thenReflectOctets() {
    assertThat(DataValue.wrap(BYTES).size()).isEqualTo(5);
    assertThat(DataValue.wrap(BYTES).isEmpty()).isFalse();
    assertThat(DataValue.wrap(new byte[0]).size()).isZero();
    assertThat(DataValue.wrap(new byte[0]).isEmpty()).isTrue();
  }

  @Test
  void givenValue_whenCopyTo_thenCopiesAtOffset() {
    byte[] target = new byte[7];

    DataValue.wrap(BYTES).copyTo(target, 2);

    assertThat(target).containsExactly(0, 0, 1, 2, 3, 4, 5);
  }

  @Test
  @SuppressWarnings("NullAway")
  void givenTooSmallTargetOrBadOffset_whenCopyTo_thenThrowsIndexOutOfBoundsException() {
    DataValue value = DataValue.wrap(BYTES);

    assertThatThrownBy(() -> value.copyTo(new byte[7], 3))
        .isInstanceOf(IndexOutOfBoundsException.class);
    assertThatThrownBy(() -> value.copyTo(new byte[7], -1))
        .isInstanceOf(IndexOutOfBoundsException.class);
    assertThatThrownBy(() -> value.copyTo(new byte[4], 0))
        .isInstanceOf(IndexOutOfBoundsException.class);
    assertThatThrownBy(() -> value.copyTo(null, 0)).isInstanceOf(NullPointerException.class);
  }

  @Test
  void givenEmptyValue_whenCopyTo_thenAcceptsOffsetAtEnd() {
    byte[] target = new byte[2];

    DataValue.wrap(new byte[0]).copyTo(target, 2);

    assertThat(target).containsExactly(0, 0);
  }

  @Test
  void givenValue_whenWriteTo_thenWritesOctets() throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();

    DataValue.wrap(BYTES).writeTo(out);

    assertThat(out.toByteArray()).isEqualTo(BYTES);
  }

  @Test
  @SuppressWarnings("NullAway")
  void givenFailingStream_whenWriteTo_thenPropagatesIoException() {
    OutputStream failing =
        new OutputStream() {
          @Override
          public void write(int b) throws IOException {
            throw new IOException("boom");
          }
        };

    assertThatThrownBy(() -> DataValue.wrap(BYTES).writeTo(failing))
        .isInstanceOf(IOException.class)
        .hasMessage("boom");
    assertThatThrownBy(() -> DataValue.wrap(BYTES).writeTo(null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void givenValue_whenAsReadOnlyByteBuffer_thenViewIsReadOnlyAndIndependent() {
    DataValue value = DataValue.wrap(BYTES.clone());

    ByteBuffer first = value.asReadOnlyByteBuffer();
    first.get();
    ByteBuffer second = value.asReadOnlyByteBuffer();

    assertThat(first.isReadOnly()).isTrue();
    assertThat(second.position()).isZero();
    assertThat(second.remaining()).isEqualTo(5);
    assertThatThrownBy(() -> second.put((byte) 1)).isInstanceOf(ReadOnlyBufferException.class);
  }

  @Test
  void givenEqualOctets_whenEqualsAndHashCode_thenEqual() {
    DataValue a = DataValue.wrap(BYTES.clone());
    DataValue b = DataValue.copyOf(BYTES);

    assertThat(a).isEqualTo(a).isEqualTo(b).hasSameHashCodeAs(b);
    assertThat(a).isNotEqualTo(DataValue.wrap(new byte[] {1})).isNotEqualTo(null);
    assertThat(a).isNotEqualTo(BYTES);
  }

  @Test
  void givenValue_whenToString_thenDoesNotExposeOctets() {
    assertThat(DataValue.wrap(BYTES).toString()).isEqualTo("DataValue[size=5]");
  }
}
