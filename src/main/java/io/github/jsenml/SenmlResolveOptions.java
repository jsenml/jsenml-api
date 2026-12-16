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
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Immutable settings of {@link SenmlPack#resolve(SenmlResolveOptions)}: the instant that relative
 * times refer to and the extensions, mandatory to understand, that the caller understands.
 *
 * <p>By default relative times refer to the moment of resolving and no extensions are accepted, see
 * {@link #defaults()}. Use {@link #builder()} to change that, e.g.:
 *
 * <pre>{@code
 * SenmlPack resolved =
 *     pack.resolve(
 *         SenmlResolveOptions.builder().now(receivedAt).acceptExtension("accuracy_").build());
 * }</pre>
 *
 * <p>New settings are added here, rather than as more overloads of {@code resolve}.
 */
public final class SenmlResolveOptions implements Serializable {

  private static final long serialVersionUID = 1L;

  private static final SenmlResolveOptions DEFAULTS = builder().build();

  private final @Nullable Instant now;
  private final Set<String> acceptedExtensions;

  private SenmlResolveOptions(Builder builder) {
    this.now = builder.now;
    this.acceptedExtensions = Collections.unmodifiableSet(new LinkedHashSet<>(builder.accepted));
  }

  /**
   * Returns the default options: relative times refer to the moment of resolving and no extensions
   * are accepted.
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
   * Creates a builder initialized with these options.
   *
   * @return new builder
   */
  public Builder toBuilder() {
    Builder builder = new Builder();
    builder.now = now;
    builder.accepted.addAll(acceptedExtensions);
    return builder;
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
   * Returns names of the extensions that are mandatory to understand (ending with {@code _}) and
   * that the caller understands, so that resolving does not report them as violations.
   *
   * @return unmodifiable set of names, in insertion order
   */
  public Set<String> getAcceptedExtensions() {
    return acceptedExtensions;
  }

  /**
   * Compares these options with another object by value: equal instants of "now" and the same
   * accepted extensions.
   *
   * @param obj object to compare with
   * @return {@code true} if {@code obj} is equal options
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
    return Objects.equals(now, other.now) && acceptedExtensions.equals(other.acceptedExtensions);
  }

  /**
   * Returns a hash code consistent with {@link #equals(Object)}.
   *
   * @return hash code of the instant and the accepted extensions
   */
  @Override
  public int hashCode() {
    return Objects.hash(now, acceptedExtensions);
  }

  /**
   * Returns the instant and the accepted extensions, for logging only.
   *
   * @return text describing these options
   */
  @Override
  public String toString() {
    return "SenmlResolveOptions[now=" + now + ", acceptedExtensions=" + acceptedExtensions + "]";
  }

  /** Mutable builder of {@link SenmlResolveOptions} instances. Not thread-safe. */
  public static final class Builder implements Serializable {

    private static final long serialVersionUID = 1L;

    private @Nullable Instant now;
    private final Set<String> accepted = new LinkedHashSet<>();

    private Builder() {}

    /**
     * Sets the instant that relative times refer to, e.g. the time the pack was received. If not
     * set, they refer to the moment of resolving.
     *
     * @param now instant of "now"
     * @return this builder
     */
    public Builder now(Instant now) {
      this.now = Objects.requireNonNull(now, "now");
      return this;
    }

    /**
     * Declares that the caller understands an extension that is mandatory to understand.
     *
     * @param name extension name, ending with {@code _}
     * @return this builder
     * @throws IllegalArgumentException if the name is not a mandatory extension name
     */
    public Builder acceptExtension(String name) {
      if (!SenmlTextFormat.isMandatoryToUnderstand(name) || !SenmlExtensions.isValidName(name)) {
        throw new IllegalArgumentException(
            "'" + name + "' is not a mandatory-to-understand SenML extension name");
      }
      accepted.add(name);
      return this;
    }

    /**
     * Declares that the caller understands extensions that are mandatory to understand.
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
