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

import java.io.Serializable;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Immutable description of a single SenML rule broken by a record within a {@link SenmlPack}.
 *
 * @see SenmlViolationException#getViolations()
 */
public final class SenmlViolation implements Serializable {

  private static final long serialVersionUID = 1L;

  /** Index of the offending record in the pack. */
  private final int recordIndex;

  /** Stable identifier of the broken rule. */
  private final String code;

  /** Human-readable message. */
  private final String message;

  private SenmlViolation(int recordIndex, String code, String message) {
    this.recordIndex = recordIndex;
    this.code = code;
    this.message = message;
  }

  /**
   * Creates a violation.
   *
   * @param recordIndex zero-based index of the offending record within the pack
   * @param code stable identifier of the rule the record breaks, e.g. {@code "invalid_name"}
   * @param message human-readable description of the rule the record breaks
   * @return new violation
   */
  public static SenmlViolation from(int recordIndex, String code, String message) {
    Objects.requireNonNull(code, "'code' must not be null");
    Objects.requireNonNull(message, "'message' must not be null");
    return new SenmlViolation(recordIndex, code, message);
  }

  /**
   * Returns zero-based index of the offending record within the pack.
   *
   * @return record index
   */
  public int getRecordIndex() {
    return recordIndex;
  }

  /**
   * Returns stable identifier of the rule the record breaks, e.g. {@code "invalid_name"}. Unlike
   * {@link #getMessage()}, it is meant to be compared, so check for the codes you handle and treat
   * any other as unknown, as new ones may be added.
   *
   * @return violation code
   */
  public String getCode() {
    return code;
  }

  /**
   * Returns human-readable description of the rule the record breaks, e.g. {@code "more than one
   * value field"}.
   *
   * @return violation message
   */
  public String getMessage() {
    return message;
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
    if (!(obj instanceof SenmlViolation)) {
      return false;
    }
    SenmlViolation other = (SenmlViolation) obj;
    return recordIndex == other.recordIndex
        && code.equals(other.code)
        && message.equals(other.message);
  }

  /**
   * Returns a hash code value for the object.
   *
   * @return a hash code value for this object
   */
  @Override
  public int hashCode() {
    return 31 * (31 * (31 + recordIndex) + code.hashCode()) + message.hashCode();
  }

  /**
   * Returns a string representation of the object.
   *
   * @return a string representation of the object
   */
  @Override
  public String toString() {
    return "SenmlViolation[recordIndex="
        + recordIndex
        + ", code="
        + code
        + ", message="
        + message
        + "]";
  }
}
