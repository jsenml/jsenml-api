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

import static java.util.Collections.unmodifiableMap;
import static java.util.Collections.unmodifiableSet;

import java.io.Serializable;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Immutable settings of {@link SenmlPack#resolve(SenmlResolveOptions)}: the clock that relative
 * times refer to, whether names and value fields are validated strictly.
 *
 * <p>By default, relative times refer to the moment of resolving (the system clock), any non-empty
 * name and any number of value fields, including none, are accepted, see {@link #defaults()}. Use
 * {@link #builder()} to change that, e.g.:
 *
 * <pre>{@code
 * SenmlPack resolved =
 *     pack.resolve(
 *         SenmlResolveOptions.builder()
 *             .clock(clock)
 *             .namesRuleStrict(true)
 *             .singleValueRuleStrict(true)
 *             .missingValueRuleStrict(true)
 *             .build());
 * }</pre>
 *
 * <p>New settings are added here, rather than as more overloads of {@code resolve}.
 */
public final class SenmlResolveOptions implements Serializable {

  private static final long serialVersionUID = 1L;

  /** Shared instance with default settings. */
  private static final SenmlResolveOptions DEFAULTS = builder().build();

  private final Clock clock;
  private final boolean namesRuleStrict;
  private final boolean singleValueRuleStrict;
  private final boolean missingValueRuleStrict;
  private final Set<String> mandatoryExtensions;
  private final Map<String, BaseExtensionMode> baseExtensionModes;
  private final BaseExtensionMode defaultBaseExtensionMode;

  private SenmlResolveOptions(Builder builder) {
    this.clock = builder.clock != null ? builder.clock : Clock.systemUTC();
    this.namesRuleStrict = builder.namesRuleStrict;
    this.singleValueRuleStrict = builder.singleValueRuleStrict;
    this.missingValueRuleStrict = builder.missingValueRuleStrict;
    this.mandatoryExtensions = unmodifiableSet(new LinkedHashSet<>(builder.mandatoryExtensions));
    this.baseExtensionModes = unmodifiableMap(new LinkedHashMap<>(builder.baseExtensionModes));
    this.defaultBaseExtensionMode = builder.defaultBaseExtensionMode;
  }

  /**
   * Returns the default options: relative times refer to the moment of resolving, any non-empty
   * name is accepted.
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
   * Returns the clock that relative times refer to. It is read exactly once per resolving, whether
   * the pack has relative times. An instant set with {@link Builder#now(Instant)} is returned as a
   * fixed clock.
   *
   * @return the clock, the system UTC clock by default
   */
  public Clock getClock() {
    return clock;
  }

  /**
   * Returns whether resolved names are validated strictly: starting with a letter or a digit and
   * made of letters, digits and {@code - : . / _} only (RFC 8428, Section 4.5.1). Empty names are
   * always reported.
   *
   * @return {@code true} if names are validated, {@code false} if any non-empty name is accepted
   */
  public boolean isNamesRuleStrict() {
    return namesRuleStrict;
  }

  /**
   * Returns whether a record must not have more than one value field ({@code v}, {@code vs}, {@code
   * vb}, {@code vd}), as RFC 8428, Section 4.2 requires.
   *
   * @return {@code true} if records with several value fields are reported, {@code false} if they
   *     are accepted
   */
  public boolean isSingleValueRuleStrict() {
    return singleValueRuleStrict;
  }

  /**
   * Returns whether a record must have a value field ({@code v}, {@code vs}, {@code vb}, {@code
   * vd}) or a sum, as RFC 8428, Section 4.2 requires.
   *
   * @return {@code true} if records without a value and a sum are reported, {@code false} if they
   *     are accepted
   */
  public boolean isMissingValueRuleStrict() {
    return missingValueRuleStrict;
  }

  /**
   * Returns the labels of mandatory extensions that the application understands. A record with a
   * mandatory extension (a label ending with {@code _}) that is not understood is reported, as RFC
   * 8428, Section 4.4 requires. Understanding a label means understanding the base extension made
   * of it by prepending {@code b} too, so {@code foo_} covers {@code bfoo_}.
   *
   * @return unmodifiable set of labels that do not start with {@code b}, empty by default
   */
  public Set<String> getMandatoryExtensions() {
    return mandatoryExtensions;
  }

  /**
   * Returns how base extensions are applied, by their labels. A base extension with another label
   * is applied with {@link #getDefaultBaseExtensionMode()}.
   *
   * @return unmodifiable map of labels starting with {@code b}, empty by default
   */
  public Map<String, BaseExtensionMode> getBaseExtensions() {
    return baseExtensionModes;
  }

  /**
   * Returns how base extensions are applied that have no mode of their own, see {@link
   * #getBaseExtensions()}.
   *
   * @return the mode, {@link BaseExtensionMode#DEFAULT} by default
   */
  public BaseExtensionMode getDefaultBaseExtensionMode() {
    return defaultBaseExtensionMode;
  }

  /**
   * Returns whether a mandatory extension with given label is understood: the label is among {@link
   * #getMandatoryExtensions()}, or it is the base extension of one of them.
   */
  boolean isUnderstood(String label) {
    return mandatoryExtensions.contains(label.charAt(0) == 'b' ? label.substring(1) : label);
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
    return clock.equals(other.clock)
        && namesRuleStrict == other.namesRuleStrict
        && singleValueRuleStrict == other.singleValueRuleStrict
        && missingValueRuleStrict == other.missingValueRuleStrict
        && mandatoryExtensions.equals(other.mandatoryExtensions)
        && baseExtensionModes.equals(other.baseExtensionModes)
        && defaultBaseExtensionMode == other.defaultBaseExtensionMode;
  }

  /**
   * Returns a hash code value for the object.
   *
   * @return a hash code value for this object
   */
  @Override
  public int hashCode() {
    int result = 31 + clock.hashCode();
    result = 31 * result + Boolean.hashCode(namesRuleStrict);
    result = 31 * result + Boolean.hashCode(singleValueRuleStrict);
    result = 31 * result + Boolean.hashCode(missingValueRuleStrict);
    result = 31 * result + mandatoryExtensions.hashCode();
    result = 31 * result + baseExtensionModes.hashCode();
    return 31 * result + defaultBaseExtensionMode.hashCode();
  }

  /**
   * Returns a string representation of the object.
   *
   * @return a string representation of the object
   */
  @Override
  public String toString() {
    return "SenmlResolveOptions[clock="
        + clock
        + ", namesRuleStrict="
        + namesRuleStrict
        + ", singleValueRuleStrict="
        + singleValueRuleStrict
        + ", missingValueRuleStrict="
        + missingValueRuleStrict
        + ", mandatoryExtensions="
        + mandatoryExtensions
        + ", baseExtensions="
        + baseExtensionModes
        + ", defaultBaseExtensionMode="
        + defaultBaseExtensionMode
        + "]";
  }

  /** Mutable builder of {@link SenmlResolveOptions} instances. Not thread-safe. */
  public static final class Builder implements Serializable {

    private static final long serialVersionUID = 1L;

    private @Nullable Clock clock;
    private boolean namesRuleStrict;
    private boolean singleValueRuleStrict;
    private boolean missingValueRuleStrict;
    private final Set<String> mandatoryExtensions = new LinkedHashSet<>();
    private final Map<String, BaseExtensionMode> baseExtensionModes = new LinkedHashMap<>();
    private BaseExtensionMode defaultBaseExtensionMode = BaseExtensionMode.DEFAULT;

    private Builder() {}

    /**
     * Sets the instant that relative times refer to, e.g. the time the pack was received. It
     * replaces any clock set before. If neither is set, they refer to the moment of resolving.
     *
     * @param now instant of "now"
     * @return this builder
     */
    public Builder now(Instant now) {
      Objects.requireNonNull(now, "'now' must not be null");
      this.clock = Clock.fixed(now, ZoneOffset.UTC);
      return this;
    }

    /**
     * Sets the clock that relative times refer to. It is read exactly once per resolving. It
     * replaces any instant set before. If neither is set, they refer to the moment of resolving. A
     * clock must be serializable for the options to be.
     *
     * @param clock clock giving "now"
     * @return this builder
     */
    public Builder clock(Clock clock) {
      Objects.requireNonNull(clock, "'clock' must not be null");
      this.clock = clock;
      return this;
    }

    /**
     * Sets whether resolved names are validated strictly, see {@link
     * SenmlResolveOptions#isNamesRuleStrict()}. If not set, any non-empty name is accepted.
     *
     * @param namesRuleStrict {@code true} to report names that RFC 8428 does not allow
     * @return this builder
     */
    public Builder namesRuleStrict(boolean namesRuleStrict) {
      this.namesRuleStrict = namesRuleStrict;
      return this;
    }

    /**
     * Sets whether records with more than one value field are reported, see {@link
     * SenmlResolveOptions#isSingleValueRuleStrict()}. If not set, they are accepted.
     *
     * @param singleValueRuleStrict {@code true} to report records with more than one value field
     * @return this builder
     */
    public Builder singleValueRuleStrict(boolean singleValueRuleStrict) {
      this.singleValueRuleStrict = singleValueRuleStrict;
      return this;
    }

    /**
     * Sets whether records without a value field and without a sum are reported, see {@link
     * SenmlResolveOptions#isMissingValueRuleStrict()}. If not set, they are accepted.
     *
     * @param missingValueRuleStrict {@code true} to report records without a value and a sum
     * @return this builder
     */
    public Builder missingValueRuleStrict(boolean missingValueRuleStrict) {
      this.missingValueRuleStrict = missingValueRuleStrict;
      return this;
    }

    /**
     * Adds the label of a mandatory extension that the application understands, see {@link
     * SenmlResolveOptions#getMandatoryExtensions()}. Its base extension, the label with {@code b}
     * prepended, is understood too. If none is added, any record with a mandatory extension is
     * reported.
     *
     * @param label valid label ending with {@code _} and not starting with {@code b}, as base
     *     labels are understood with the label they are made of
     * @return this builder
     * @throws IllegalArgumentException if the label does not end with {@code _}, starts with {@code
     *     b} or is not a valid label
     */
    public Builder mandatoryExtension(String label) {
      Objects.requireNonNull(label, "'label' must not be null");
      if (!SenmlTextFormat.isMandatoryToUnderstand(label)) {
        throw new IllegalArgumentException(
            "SenML mandatory extension label must end with '_', got '" + label + "'");
      }
      if (label.charAt(0) == 'b') {
        throw new IllegalArgumentException(
            "SenML mandatory extension label must not start with 'b', as the base extension is"
                + " understood with the label it is made of, got '"
                + label
                + "'");
      }
      if (!SenmlExtension.isValidLabel(label)) {
        throw new IllegalArgumentException(
            "SenML mandatory extension label is not valid, got '" + label + "'");
      }
      this.mandatoryExtensions.add(label);
      return this;
    }

    /**
     * Sets how the base extension with given label is applied, see {@link
     * SenmlResolveOptions#getBaseExtensions()}. It replaces the mode set for the label before. The
     * mode acts on the extension with the label without the {@code b}. A mandatory base extension
     * has to be understood too, see {@link #mandatoryExtension(String)}.
     *
     * @param label valid label starting with {@code b}, e.g. {@code bscale}
     * @param mode how the base extension applies to the records
     * @return this builder
     * @throws IllegalArgumentException if the label does not start with {@code b}, is not a valid
     *     label, or it or the label without the {@code b} is defined by RFC 8428 or starts with
     *     {@code b}
     */
    public Builder baseExtension(String label, BaseExtensionMode mode) {
      Objects.requireNonNull(label, "'label' must not be null");
      Objects.requireNonNull(mode, "'mode' must not be null");
      if (!SenmlExtension.isValidLabel(label) || label.charAt(0) != 'b') {
        throw new IllegalArgumentException(
            "SenML base extension label must be valid and start with 'b', got '" + label + "'");
      }
      String target = label.substring(1);
      if (SenmlExtension.isReservedLabel(label)
          || SenmlExtension.isReservedLabel(target)
          || !SenmlExtension.isValidRegularLabel(target)) {
        throw new IllegalArgumentException(
            "SenML base extension label must not be defined by RFC 8428 and what follows 'b' must"
                + " not be, and must be a valid label not starting with 'b', got '"
                + label
                + "'");
      }
      this.baseExtensionModes.put(label, mode);
      return this;
    }

    /**
     * Sets how base extensions are applied that have no mode set with {@link #baseExtension}, see
     * {@link SenmlResolveOptions#getDefaultBaseExtensionMode()}. If not set, it is {@link
     * BaseExtensionMode#DEFAULT}.
     *
     * @param mode how base extensions apply to the records
     * @return this builder
     */
    public Builder defaultBaseExtensionMode(BaseExtensionMode mode) {
      Objects.requireNonNull(mode, "'mode' must not be null");
      this.defaultBaseExtensionMode = mode;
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

  /**
   * How a base extension, a label starting with {@code b}, applies to the extension of the records
   * it covers: the one with the same label without the {@code b}. Set per label with {@link
   * Builder#baseExtension(String, SenmlResolveOptions.BaseExtensionMode)}.
   *
   * <p>Like the other base fields, a base extension covers the records from the one that has it,
   * until a following record overrides it.
   */
  public enum BaseExtensionMode {

    /**
     * The base value is used by the records that have no extension of their own, like Base Unit
     * does for Unit. Values can be of any type. It is the mode of a base extension that has none
     * set.
     */
    DEFAULT,

    /**
     * The base value is combined with the value of the record, like Base Name and Base Value are.
     * Two strings are joined, the base one first, and two numbers are added in decimal. A record
     * without the extension gets the base value alone. Values of other types, or of different ones,
     * are reported.
     */
    COMBINE,

    /**
     * The base extension is resolved by a {@link
     * io.github.jsenml.spi.SenmlExtensionHandlerProvider} that supports it. Without one it is
     * dropped, or reported if it is mandatory.
     */
    PROVIDER
  }
}
