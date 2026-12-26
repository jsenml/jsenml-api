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

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Serializable;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Base64;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Octets of the SenML Data Value ({@code vd}), see {@link SenmlRecord#getDataValue()}.
 *
 * <p>Instances are immutable as long as the array passed to {@link #wrap(byte[])} is not modified
 * afterward. Accessors never expose the underlying array.
 */
public final class DataValue implements Serializable {

  private static final long serialVersionUID = 1L;

  /** Shared instance without bytes. */
  private static final DataValue EMPTY = new DataValue(new byte[0]);

  /** Size of the first buffer of {@link #readFrom(InputStream, int)}, doubled while it fills. */
  private static final int INITIAL_READ_BUFFER_SIZE = 8192;

  /** Octets of the value, not exposed by accessors. */
  private final byte[] value;

  /**
   * Cached {@link #hashCode()}, 0 until first computed. The race between threads is benign, like
   * {@code String.hash}, as the result is deterministic. Not serialized, so recomputed after
   * deserialization.
   */
  private transient int hash = 0;

  /** Whether {@link #hashCode()} was computed and is 0, as {@link #hash} cannot tell. */
  private transient boolean hashIsZero = false;

  private DataValue(byte[] value) {
    this.value = value;
  }

  /**
   * Returns the data value without octets.
   *
   * @return shared empty data value
   */
  public static DataValue empty() {
    return EMPTY;
  }

  /**
   * Returns a data value backed by the given array, without copying it, or {@link #empty()} if the
   * array is empty. The caller must not modify the array afterward; use {@link #copyOf(byte[])}
   * otherwise.
   *
   * @param dataValue octets of the value
   * @return data value
   * @throws NullPointerException if the array is {@code null}
   */
  public static DataValue wrap(byte[] dataValue) {
    Objects.requireNonNull(dataValue, "'dataValue' must not be null");
    return of(dataValue);
  }

  /**
   * Returns a data value of a copy of the given array, or {@link #empty()} if the array is empty.
   *
   * @param dataValue octets of the value
   * @return data value
   * @throws NullPointerException if the array is {@code null}
   */
  public static DataValue copyOf(byte[] dataValue) {
    Objects.requireNonNull(dataValue, "'dataValue' must not be null");
    return of(dataValue.clone());
  }

  /**
   * Decodes base64url text. Padding is optional.
   *
   * @param dataValue base64url text
   * @return data value
   * @throws NullPointerException if the text is {@code null}
   * @throws IllegalArgumentException if the text is not valid base64url
   */
  public static DataValue fromBase64(String dataValue) {
    Objects.requireNonNull(dataValue, "'dataValue' must not be null");
    try {
      return of(Base64.getUrlDecoder().decode(dataValue));
    } catch (IllegalArgumentException e) {
      throw new IllegalArgumentException(
          "SenML field '" + SenmlTextFormat.DATA_VALUE + "' must be base64url text", e);
    }
  }

  /**
   * Reads exactly {@code length} octets from the given stream. The stream is not closed. The buffer
   * grows as octets arrive, so a {@code length} larger than the stream does not allocate that much
   * memory up front.
   *
   * @param in stream to read from
   * @param length number of octets to read
   * @return data value of the octets read, {@link #empty()} if {@code length} is zero
   * @throws NullPointerException if {@code in} is {@code null}
   * @throws IllegalArgumentException if {@code length} is negative
   * @throws EOFException if the stream ends before {@code length} octets are read
   * @throws IOException if reading fails
   */
  public static DataValue readFrom(InputStream in, int length) throws IOException {
    Objects.requireNonNull(in, "'in' must not be null");
    if (length < 0) {
      throw new IllegalArgumentException("Length must not be negative, got " + length);
    }
    if (length == 0) {
      return EMPTY;
    }
    byte[] buffer = new byte[Math.min(length, INITIAL_READ_BUFFER_SIZE)];
    int read = 0;
    while (read < length) {
      if (read == buffer.length) {
        buffer = Arrays.copyOf(buffer, (int) Math.min(length, 2L * buffer.length));
      }
      int count = in.read(buffer, read, buffer.length - read);
      if (count < 0) {
        throw new EOFException("Expected " + length + " octets, got " + read);
      }
      read += count;
    }
    return new DataValue(buffer);
  }

  /**
   * Returns the number of octets.
   *
   * @return number of octets
   */
  public int size() {
    return value.length;
  }

  /**
   * Tells whether there are no octets.
   *
   * @return {@code true} if {@link #size()} is zero
   */
  public boolean isEmpty() {
    return value.length == 0;
  }

  /**
   * Returns the octet at the given index.
   *
   * @param index index of the octet, from zero
   * @return the octet
   * @throws IndexOutOfBoundsException if {@code index} is negative or not less than {@link #size()}
   */
  public byte byteAt(int index) {
    if (index < 0 || index >= value.length) {
      throw new IndexOutOfBoundsException(
          "Index " + index + " is out of bounds for size " + value.length);
    }
    return value[index];
  }

  /**
   * Returns a copy of the octets.
   *
   * @return new array of {@link #size()} octets
   */
  public byte[] toByteArray() {
    return value.clone();
  }

  /**
   * Copies the octets to the given array.
   *
   * @param target array to copy to
   * @param offset index in {@code target} of the first copied octet
   * @throws NullPointerException if {@code target} is {@code null}
   * @throws IndexOutOfBoundsException if the octets do not fit in {@code target} at {@code offset}
   */
  public void copyTo(byte[] target, int offset) {
    copyTo(target, offset, value.length);
  }

  /**
   * Copies the first {@code length} octets to the given array.
   *
   * @param target array to copy to
   * @param offset index in {@code target} of the first copied octet
   * @param length number of octets to copy
   * @throws NullPointerException if {@code target} is {@code null}
   * @throws IndexOutOfBoundsException if {@code length} is negative or greater than {@link
   *     #size()}, or the octets do not fit in {@code target} at {@code offset}
   */
  public void copyTo(byte[] target, int offset, int length) {
    Objects.requireNonNull(target, "'target' must not be null");
    if (length < 0 || length > value.length) {
      throw new IndexOutOfBoundsException(
          "Length " + length + " is out of bounds for size " + value.length);
    }
    if (offset < 0 || offset > target.length - length) {
      throw new IndexOutOfBoundsException(
          "Offset " + offset + " with length " + length + " exceeds length " + target.length);
    }
    System.arraycopy(value, 0, target, offset, length);
  }

  /**
   * Writes the octets to the given stream.
   *
   * @param out stream to write to
   * @throws NullPointerException if {@code out} is {@code null}
   * @throws IOException if writing fails
   */
  public void writeTo(OutputStream out) throws IOException {
    Objects.requireNonNull(out, "'out' must not be null");
    out.write(value);
  }

  /**
   * Returns a read-only view of the octets, without copying them.
   *
   * @return new buffer positioned at zero, with limit {@link #size()}
   */
  public ByteBuffer asReadOnlyByteBuffer() {
    return ByteBuffer.wrap(value).asReadOnlyBuffer();
  }

  /**
   * Returns the octets as unpadded base64url text, as in text representations (RFC 8428, Section
   * 5).
   *
   * @return base64url text without padding
   */
  public String toBase64() {
    return SenmlTextFormat.formatBytes(value);
  }

  /**
   * Returns a string representation of the object.
   *
   * @return a string representation of the object
   */
  @Override
  public String toString() {
    return "DataValue[size=" + value.length + "]";
  }

  /**
   * Indicates whether some other object is "equal to" this one.
   *
   * @param obj the reference object with which to compare
   * @return {@code true} if this object is the same as the {@code obj} argument; {@code false}
   *     otherwise
   */
  @Override
  public boolean equals(@Nullable Object obj) {
    if (this == obj) {
      return true;
    }
    if (!(obj instanceof DataValue)) {
      return false;
    }
    DataValue other = (DataValue) obj;
    return Arrays.equals(value, other.value);
  }

  /**
   * Returns a hash code value for the object.
   *
   * @return a hash code value for this object
   */
  @Override
  public int hashCode() {
    int h = hash;
    if (h == 0 && !hashIsZero) {
      h = computeHashCode();
      if (h == 0) {
        hashIsZero = true;
      } else {
        hash = h;
      }
    }
    return h;
  }

  private static DataValue of(byte[] value) {
    return value.length == 0 ? EMPTY : new DataValue(value);
  }

  private int computeHashCode() {
    return Arrays.hashCode(value);
  }
}
