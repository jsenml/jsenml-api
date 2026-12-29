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

import java.io.Serializable;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

/**
 * Immutable set of the {@link SenmlExtension}s of a {@link SenmlRecord}, at most one per label, in
 * the order they were added.
 *
 * <p>Use {@link #builder()} to create instances and {@link #toBuilder()} to derive modified copies.
 */
public final class SenmlExtensions implements Iterable<SenmlExtension>, Serializable {

  private static final long serialVersionUID = 1L;

  /** Shared instance returned by {@link #empty()}. */
  private static final SenmlExtensions EMPTY = new SenmlExtensions(Collections.emptyMap());

  /** Extensions by label, unmodifiable. */
  private final Map<String, SenmlExtension> extensions;

  private SenmlExtensions(Map<String, SenmlExtension> extensions) {
    this.extensions = extensions;
  }

  /**
   * Returns the set without extensions.
   *
   * @return empty set
   */
  public static SenmlExtensions empty() {
    return EMPTY;
  }

  /**
   * Creates a new, empty builder.
   *
   * @return new builder
   */
  public static Builder builder() {
    return new Builder();
  }

  /**
   * Creates a builder initialized with all extensions of this set.
   *
   * @return new builder
   */
  public Builder toBuilder() {
    return new Builder(this);
  }

  /**
   * Returns the extension with given label.
   *
   * @param label label to look for
   * @return the extension or {@code null} if there is none with this label
   */
  public @Nullable SenmlExtension get(String label) {
    return extensions.get(label);
  }

  /**
   * Returns whether there is an extension with given label.
   *
   * @param label label to look for
   * @return {@code true} if there is such an extension
   */
  public boolean contains(String label) {
    return extensions.containsKey(label);
  }

  /**
   * Returns whether any extension is a base extension, see {@link SenmlExtension#isBase()}.
   *
   * @return {@code true} if any label starts with {@code b}
   */
  public boolean hasBaseExtensions() {
    for (SenmlExtension extension : extensions.values()) {
      if (extension.isBase()) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns the extensions that match the filter, in order.
   *
   * @param filter condition the extensions have to meet
   * @return this set if all match, otherwise a new set of those that do
   */
  SenmlExtensions filter(Predicate<SenmlExtension> filter) {
    Builder builder = builder();
    for (SenmlExtension extension : extensions.values()) {
      if (filter.test(extension)) {
        builder.add(extension);
      }
    }
    SenmlExtensions filtered = builder.build();
    return filtered.size() == size() ? this : filtered;
  }

  /**
   * Returns the labels of the extensions, in order.
   *
   * @return unmodifiable set of labels
   */
  public Set<String> labels() {
    return extensions.keySet();
  }

  /**
   * Returns the extensions by label, in order.
   *
   * @return unmodifiable map of extensions
   */
  public Map<String, SenmlExtension> asMap() {
    return extensions;
  }

  /**
   * Returns the number of extensions.
   *
   * @return number of extensions
   */
  public int size() {
    return extensions.size();
  }

  /**
   * Returns whether there are no extensions.
   *
   * @return {@code true} if there are no extensions
   */
  public boolean isEmpty() {
    return extensions.isEmpty();
  }

  /**
   * Returns an iterator over the extensions, in order. It does not support removal.
   *
   * @return iterator over the extensions
   */
  @Override
  public Iterator<SenmlExtension> iterator() {
    return extensions.values().iterator();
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
    if (!(obj instanceof SenmlExtensions)) {
      return false;
    }
    return extensions.equals(((SenmlExtensions) obj).extensions);
  }

  /**
   * Returns a hash code value for the object.
   *
   * @return a hash code value for this object
   */
  @Override
  public int hashCode() {
    return extensions.hashCode();
  }

  /**
   * Returns a string representation of the object.
   *
   * @return a string representation of the object
   */
  @Override
  public String toString() {
    return "SenmlExtensions" + extensions.values();
  }

  /** Mutable builder of {@link SenmlExtensions} instances. Not thread-safe. */
  public static final class Builder implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Map<String, SenmlExtension> extensions = new LinkedHashMap<>();

    private Builder() {}

    private Builder(SenmlExtensions source) {
      extensions.putAll(source.extensions);
    }

    /**
     * Adds an extension. It replaces the one with the same label, if any, which keeps its position.
     *
     * @param extension extension to add
     * @return this builder
     */
    public Builder add(SenmlExtension extension) {
      Objects.requireNonNull(extension, "'extension' must not be null");
      extensions.put(extension.getLabel(), extension);
      return this;
    }

    /**
     * Adds all given extensions, in iteration order, like {@link #add(SenmlExtension)}.
     *
     * @param extensions extensions to add
     * @return this builder
     * @throws NullPointerException if any extension is {@code null}; extensions before it stay
     *     added
     */
    public Builder addAll(Iterable<SenmlExtension> extensions) {
      for (SenmlExtension extension : extensions) {
        add(extension);
      }
      return this;
    }

    /**
     * Removes the extension with given label, if any.
     *
     * @param label label of the extension to remove
     * @return this builder
     */
    public Builder remove(String label) {
      extensions.remove(label);
      return this;
    }

    /**
     * Removes all extensions.
     *
     * @return this builder
     */
    public Builder clear() {
      extensions.clear();
      return this;
    }

    /**
     * Creates an immutable {@link SenmlExtensions} from the current state of this builder.
     *
     * @return new set of extensions
     */
    public SenmlExtensions build() {
      if (extensions.isEmpty()) {
        return EMPTY;
      }
      return new SenmlExtensions(unmodifiableMap(new LinkedHashMap<>(extensions)));
    }

    /**
     * Returns a string representation of the object.
     *
     * @return a string representation of the object
     */
    @Override
    public String toString() {
      return "SenmlExtensions.Builder" + extensions.values();
    }
  }
}
