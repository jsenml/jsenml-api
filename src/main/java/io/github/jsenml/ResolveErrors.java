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

/**
 * Codes identifying the SenML rule broken by a {@link SenmlViolation}, see {@link
 * SenmlViolation#getCode()}. They are strings rather than an enum, so that new ones can be added
 * without breaking callers.
 */
public final class ResolveErrors {

  /**
   * Code of a mandatory extension (name ending with {@code _}) that is not accepted, reported only
   * with {@link SenmlResolveOptions.Builder#strictExtensions(boolean)}.
   */
  public static final String UNSUPPORTED_EXTENSION = "unsupported_extension";

  /**
   * Code of a resolved name that is empty or, with {@link
   * SenmlResolveOptions.Builder#strictNames(boolean)}, contains invalid characters.
   */
  public static final String INVALID_NAME = "invalid_name";

  /**
   * Code of a record with more than one value field, reported only with {@link
   * SenmlResolveOptions.Builder#strictSingleValue(boolean)}.
   */
  public static final String MULTIPLE_VALUE_FIELDS = "multiple_value_fields";

  /**
   * Code of a record with neither a value nor a sum, reported only with {@link
   * SenmlResolveOptions.Builder#strictMissingValue(boolean)}.
   */
  public static final String MISSING_VALUE = "missing_value";

  /** Code of a resolved value that is not finite. */
  public static final String VALUE_NOT_FINITE = "value_not_finite";

  /** Code of a resolved sum that is not finite. */
  public static final String SUM_NOT_FINITE = "sum_not_finite";

  /** Code of a resolved time that is not finite. */
  public static final String TIME_NOT_FINITE = "time_not_finite";

  /**
   * Template of the message of {@link #UNSUPPORTED_EXTENSION}, a {@link java.util.Formatter}
   * template with the extension name.
   */
  static final String UNSUPPORTED_EXTENSION_TEMPLATE = "mandatory extension '%s' not supported";

  /** Template of the message of {@link #INVALID_NAME}. */
  static final String INVALID_NAME_TEMPLATE = "resolved name empty or contains invalid characters";

  /** Template of the message of {@link #MULTIPLE_VALUE_FIELDS}. */
  static final String MULTIPLE_VALUE_FIELDS_TEMPLATE = "more than one value field";

  /** Template of the message of {@link #MISSING_VALUE}. */
  static final String MISSING_VALUE_TEMPLATE = "no value field (v, vs, vb, vd) and no sum (s)";

  /** Template of the message of {@link #VALUE_NOT_FINITE}. */
  static final String VALUE_NOT_FINITE_TEMPLATE = "resolved value not finite";

  /** Template of the message of {@link #SUM_NOT_FINITE}. */
  static final String SUM_NOT_FINITE_TEMPLATE = "resolved sum not finite";

  /** Template of the message of {@link #TIME_NOT_FINITE}. */
  static final String TIME_NOT_FINITE_TEMPLATE = "resolved time not finite";

  private ResolveErrors() {}
}
