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

import static java.util.Collections.unmodifiableSet;

import java.io.Serializable;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Immutable settings of {@link SenmlPack#resolve(SenmlResolveOptions)}: the instant that relative
 * times refer to, whether names, extensions and value fields are validated strictly and the
 * extensions, mandatory to understand, that the caller understands.
 *
 * <p>By default, relative times refer to the moment of resolving, any non-empty name, any extension
 * and any number of value fields, including none, are accepted, see {@link #defaults()}. Use {@link
 * #builder()} to change that, e.g.:
 *
 * <pre>{@code
 * SenmlPack resolved =
 *     pack.resolve(
 *         SenmlResolveOptions.builder()
 *             .now(receivedAt)
 *             .strictNames(true)
 *             .strictExtensions(true)
 *             .strictSingleValue(true)
 *             .strictMissingValue(true)
 *             .acceptExtension("accuracy_")
 *             .build());
 * }</pre>
 *
 * <p>New settings are added here, rather than as more overloads of {@code resolve}.
 */
public final class SenmlResolveOptions implements Serializable {

  private static final long serialVersionUID = 1L;

  /** Shared instance with default settings. */
  private static final SenmlResolveOptions DEFAULTS = builder().build();

  private final @Nullable Instant now;
  private final boolean strictNames;
  private final boolean strictExtensions;
  private final boolean strictSingleValue;
  private final boolean strictMissingValue;
  private final Set<String> acceptedExtensions;

  private SenmlResolveOptions(Builder builder) {
    this.now = builder.now;
    this.strictNames = builder.strictNames;
    this.strictExtensions = builder.strictExtensions;
    this.strictSingleValue = builder.strictSingleValue;
    this.strictMissingValue = builder.strictMissingValue;
    this.acceptedExtensions = unmodifiableSet(new LinkedHashSet<>(builder.acceptedExtensions));
  }

  /**
   * Returns the default options: relative times refer to the moment of resolving, any non-empty
   * name is accepted and any extension is accepted.
   *
   * @return default options
   */
  public static SenmlResolveOptions defaults() {
    return DEFAULTS;
  }

  /**
   * Creates a builder initialized with the default options.
   *
   * @return new builder
   */
  public static Builder builder() {
    return new Builder();
  }

  /**
   * Returns the instant that relative times refer to.
   *
   * @return the instant, or {@code null} if relative times refer to the moment of resolving
   */
  public @Nullable Instant getNow() {
    return now;
  }

  /**
   * Returns whether resolved names are validated strictly: starting with a letter or a digit and
   * made of letters, digits and {@code - : . / _} only (RFC 8428, Section 4.5.1). Empty names are
   * always reported.
   *
   * @return {@code true} if names are validated, {@code false} if any non-empty name is accepted
   */
  public boolean isStrictNames() {
    return strictNames;
  }

  /**
   * Returns whether extensions that are mandatory to understand (ending with {@code _}) are
   * validated strictly: each of them must be one of {@link #getAcceptedExtensions()}.
   *
   * @return {@code true} if mandatory extensions are validated, {@code false} if any extension is
   *     accepted
   */
  public boolean isStrictExtensions() {
    return strictExtensions;
  }

  /**
   * Returns whether a record must not have more than one value field ({@code v}, {@code vs}, {@code
   * vb}, {@code vd}), as RFC 8428, Section 4.2 requires.
   *
   * @return {@code true} if records with several value fields are reported, {@code false} if they
   *     are accepted
   */
  public boolean isStrictSingleValue() {
    return strictSingleValue;
  }

  /**
   * Returns whether a record must have a value field ({@code v}, {@code vs}, {@code vb}, {@code
   * vd}) or a sum, as RFC 8428, Section 4.2 requires.
   *
   * @return {@code true} if records without a value and a sum are reported, {@code false} if they
   *     are accepted
   */
  public boolean isStrictMissingValue() {
    return strictMissingValue;
  }

  /**
   * Returns names of the extensions that are mandatory to understand (ending with {@code _}) and
   * that the caller understands, so that resolving with {@link #isStrictExtensions()} does not
   * report them as violations.
   *
   * @return unmodifiable set of names, in insertion order
   */
  public Set<String> getAcceptedExtensions() {
    return acceptedExtensions;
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
    if (!(obj instanceof SenmlResolveOptions)) {
      return false;
    }
    SenmlResolveOptions other = (SenmlResolveOptions) obj;
    return Objects.equals(now, other.now)
        && strictNames == other.strictNames
        && strictExtensions == other.strictExtensions
        && strictSingleValue == other.strictSingleValue
        && strictMissingValue == other.strictMissingValue
        && acceptedExtensions.equals(other.acceptedExtensions);
  }

  /**
   * Returns a hash code value for the object.
   *
   * @return a hash code value for this object
   */
  @Override
  public int hashCode() {
    int result = 31 + Objects.hashCode(now);
    result = 31 * result + Boolean.hashCode(strictNames);
    result = 31 * result + Boolean.hashCode(strictExtensions);
    result = 31 * result + Boolean.hashCode(strictSingleValue);
    result = 31 * result + Boolean.hashCode(strictMissingValue);
    return 31 * result + acceptedExtensions.hashCode();
  }

  /**
   * Returns a string representation of the object.
   *
   * @return a string representation of the object
   */
  @Override
  public String toString() {
    return "SenmlResolveOptions[now="
        + now
        + ", strictNames="
        + strictNames
        + ", strictExtensions="
        + strictExtensions
        + ", strictSingleValue="
        + strictSingleValue
        + ", strictMissingValue="
        + strictMissingValue
        + ", acceptedExtensions="
        + acceptedExtensions
        + "]";
  }

  /** Mutable builder of {@link SenmlResolveOptions} instances. Not thread-safe. */
  public static final class Builder implements Serializable {

    private static final long serialVersionUID = 1L;

    private @Nullable Instant now;
    private boolean strictNames;
    private boolean strictExtensions;
    private boolean strictSingleValue;
    private boolean strictMissingValue;
    private final Set<String> acceptedExtensions = new LinkedHashSet<>();

    private Builder() {}

    /**
     * Sets the instant that relative times refer to, e.g. the time the pack was received. If not
     * set, they refer to the moment of resolving.
     *
     * @param now instant of "now"
     * @return this builder
     */
    public Builder now(Instant now) {
      Objects.requireNonNull(now, "'now' must not be null");
      this.now = now;
      return this;
    }

    /**
     * Sets whether resolved names are validated strictly, see {@link
     * SenmlResolveOptions#isStrictNames()}. If not set, any non-empty name is accepted.
     *
     * @param strictNames {@code true} to report names that RFC 8428 does not allow
     * @return this builder
     */
    public Builder strictNames(boolean strictNames) {
      this.strictNames = strictNames;
      return this;
    }

    /**
     * Sets whether extensions that are mandatory to understand are validated strictly, see {@link
     * SenmlResolveOptions#isStrictExtensions()}. If not set, any extension is accepted.
     *
     * @param strictExtensions {@code true} to report mandatory extensions that are not accepted
     * @return this builder
     */
    public Builder strictExtensions(boolean strictExtensions) {
      this.strictExtensions = strictExtensions;
      return this;
    }

    /**
     * Sets whether records with more than one value field are reported, see {@link
     * SenmlResolveOptions#isStrictSingleValue()}. If not set, they are accepted.
     *
     * @param strictSingleValue {@code true} to report records with more than one value field
     * @return this builder
     */
    public Builder strictSingleValue(boolean strictSingleValue) {
      this.strictSingleValue = strictSingleValue;
      return this;
    }

    /**
     * Sets whether records without a value field and without a sum are reported, see {@link
     * SenmlResolveOptions#isStrictMissingValue()}. If not set, they are accepted.
     *
     * @param strictMissingValue {@code true} to report records without a value and a sum
     * @return this builder
     */
    public Builder strictMissingValue(boolean strictMissingValue) {
      this.strictMissingValue = strictMissingValue;
      return this;
    }

    /**
     * Declares that the caller understands an extension that is mandatory to understand. It matters
     * only with {@link #strictExtensions(boolean)}.
     *
     * @param name extension name, ending with {@code _}
     * @return this builder
     * @throws IllegalArgumentException if the name is not a mandatory extension name
     */
    public Builder acceptExtension(String name) {
      Objects.requireNonNull(name, "'name' must not be null");
      if (!SenmlTextFormat.isMandatoryToUnderstand(name) || !SenmlExtension.isValidName(name)) {
        throw new IllegalArgumentException(
            "Name '" + name + "' is not a mandatory-to-understand SenML extension name");
      }
      acceptedExtensions.add(name);
      return this;
    }

    /**
     * Declares that the caller understands extensions that are mandatory to understand. They matter
     * only with {@link #strictExtensions(boolean)}.
     *
     * @param names extension names, each ending with {@code _}
     * @return this builder
     * @throws IllegalArgumentException if any name is not a mandatory extension name
     */
    public Builder acceptExtensions(Iterable<String> names) {
      for (String name : names) {
        acceptExtension(name);
      }
      return this;
    }

    /**
     * Creates immutable {@link SenmlResolveOptions} from the current state of this builder.
     *
     * @return new options
     */
    public SenmlResolveOptions build() {
      return new SenmlResolveOptions(this);
    }
  }
}
