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

import static java.util.Collections.emptyMap;
import static java.util.Collections.unmodifiableList;
import static java.util.Collections.unmodifiableMap;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.StringJoiner;
import java.util.function.Predicate;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.jspecify.annotations.Nullable;

/**
 * Immutable, ordered set of extension fields of a {@link SenmlRecord}, i.e. fields not defined by
 * RFC 8428 itself, as allowed by <a href="https://www.rfc-editor.org/rfc/rfc8428#section-4.4">RFC
 * 8428, Section 4.4</a>.
 *
 * <p>Values are scalars only: {@code String}, finite number ({@code Double}), {@code Boolean} or
 * octets ({@link DataValue}). Names follow the SenML label syntax and must not collide with
 * registered labels (see {@link SenmlExtension#isValidName(String)}). Names ending with {@code _}
 * denote extensions that are mandatory to understand; names starting with {@code b} denote base
 * extensions.
 *
 * <p>Use {@link SenmlRecord.Builder#extension(String, String)} and its overloads, or {@link
 * #builder()}, to create instances.
 */
public final class SenmlExtensions implements Iterable<SenmlExtension>, Serializable {

  private static final long serialVersionUID = 1L;

  /** Shared instance without extensions. */
  private static final SenmlExtensions EMPTY = new SenmlExtensions(emptyMap());

  /**
   * Extensions by name, in insertion order. Always unmodifiable, as {@link #names()} and {@link
   * #iterator()} rely on.
   */
  private final Map<String, SenmlExtension> values;

  private SenmlExtensions(Map<String, SenmlExtension> values) {
    this.values = values;
  }

  /**
   * Returns an empty set of extensions.
   *
   * @return empty extensions
   */
  public static SenmlExtensions empty() {
    return EMPTY;
  }

  /**
   * Creates a new, empty builder.
   *
   * @return new builder
   */
  public static SenmlExtensions.Builder builder() {
    return new SenmlExtensions.Builder();
  }

  /**
   * Creates a builder initialized with all extensions of this instance.
   *
   * @return new builder
   */
  public SenmlExtensions.Builder toBuilder() {
    return new SenmlExtensions.Builder(values);
  }

  /**
   * Returns names of all extensions, in insertion order.
   *
   * @return unmodifiable set of names
   */
  public Set<String> names() {
    return values.keySet();
  }

  /**
   * Returns whether an extension with given name is present.
   *
   * @param name extension name
   * @return {@code true} if present
   */
  public boolean contains(String name) {
    return values.containsKey(name);
  }

  /**
   * Returns number of extensions.
   *
   * @return number of extensions
   */
  public int size() {
    return values.size();
  }

  /**
   * Returns whether there are no extensions.
   *
   * @return {@code true} if there are no extensions
   */
  public boolean isEmpty() {
    return values.isEmpty();
  }

  /**
   * Returns the extensions as a list.
   *
   * @return unmodifiable list of the extensions
   */
  public List<SenmlExtension> toList() {
    return unmodifiableList(new ArrayList<>(values.values()));
  }

  /**
   * Returns extension of given name.
   *
   * @param name extension name
   * @return extension or {@code null} if absent
   */
  public @Nullable SenmlExtension get(String name) {
    return values.get(name);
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
    SenmlExtensions other = (SenmlExtensions) obj;
    return values.equals(other.values);
  }

  /**
   * Returns a hash code value for the object.
   *
   * @return a hash code value for this object
   */
  @Override
  public int hashCode() {
    return values.hashCode();
  }

  /**
   * Returns a string representation of the object.
   *
   * @return a string representation of the object
   */
  @Override
  public String toString() {
    return toString("SenmlExtensions");
  }

  /**
   * Returns an iterator over the extensions. It does not support removal.
   *
   * @return iterator over the extensions
   */
  @Override
  public Iterator<SenmlExtension> iterator() {
    return values.values().iterator();
  }

  /**
   * Returns a spliterator over the extensions.
   *
   * @return immutable spliterator over the extensions
   */
  @Override
  public Spliterator<SenmlExtension> spliterator() {
    return Spliterators.spliterator(
        values.values(), Spliterator.DISTINCT | Spliterator.IMMUTABLE | Spliterator.NONNULL);
  }

  /**
   * Returns a sequential stream of the extensions.
   *
   * @return stream of the extensions
   */
  public Stream<SenmlExtension> stream() {
    return StreamSupport.stream(spliterator(), false);
  }

  /**
   * Returns extensions whose names match given predicate, in the same order.
   *
   * @param extensions extensions to filter
   * @param filter predicate on extension names
   * @return matching extensions
   */
  static SenmlExtensions filter(SenmlExtensions extensions, Predicate<String> filter) {
    Map<String, SenmlExtension> matching = new LinkedHashMap<>();
    extensions.values.forEach((name, value) -> {
      if (filter.test(name)) {
        matching.put(name, value);
      }
    });
    return matching.isEmpty() ? EMPTY : new SenmlExtensions(unmodifiableMap(matching));
  }

  private String toString(String label) {
    StringJoiner joiner = new StringJoiner(", ", label + "[", "]");
    values.forEach((name, extension) -> joiner.add(name + "=" + extension.getValue()));
    return joiner.toString();
  }

  /**
   * Mutable builder of {@link SenmlExtensions} instances. Not thread-safe.
   *
   * <p>Numeric values accept any {@link Number}, converted to {@code double} as described in {@link
   * SenmlRecord.Builder}.
   */
  public static final class Builder implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Extensions set so far, by name, in insertion order. */
    private final Map<String, SenmlExtension> values;

    private Builder() {
      this.values = new LinkedHashMap<>();
    }

    private Builder(Map<String, SenmlExtension> values) {
      this.values = new LinkedHashMap<>(values);
    }

    /**
     * Sets a string extension, replacing any previous value of given name.
     *
     * @param name extension name, see {@link SenmlExtension#isValidName(String)}
     * @param value value
     * @return this builder
     * @throws IllegalArgumentException if the name is not a valid extension name
     */
    public Builder put(String name, String value) {
      return set(SenmlExtension.from(name, value));
    }

    /**
     * Sets a numeric extension, replacing any previous value of given name.
     *
     * @param name extension name, see {@link SenmlExtension#isValidName(String)}
     * @param value finite value
     * @return this builder
     * @throws IllegalArgumentException if the name is not a valid extension name or the value is
     *     not finite
     */
    public Builder put(String name, Number value) {
      return set(SenmlExtension.from(name, value));
    }

    /**
     * Sets a boolean extension, replacing any previous value of given name.
     *
     * @param name extension name, see {@link SenmlExtension#isValidName(String)}
     * @param value value
     * @return this builder
     * @throws IllegalArgumentException if the name is not a valid extension name
     */
    public Builder put(String name, boolean value) {
      return set(SenmlExtension.from(name, value));
    }

    /**
     * Sets an octets extension, replacing any previous value of given name.
     *
     * @param name extension name, see {@link SenmlExtension#isValidName(String)}
     * @param value value
     * @return this builder
     * @throws IllegalArgumentException if the name is not a valid extension name
     */
    public Builder put(String name, DataValue value) {
      return set(SenmlExtension.from(name, value));
    }

    /**
     * Sets an extension, replacing any previous value of its name.
     *
     * @param extension extension to set
     * @return this builder
     * @throws NullPointerException if the extension is {@code null}
     */
    public Builder put(SenmlExtension extension) {
      Objects.requireNonNull(extension, "'extension' must not be null");
      return set(extension);
    }

    /**
     * Removes extension of given name, if present.
     *
     * @param name extension name
     * @return this builder
     */
    public Builder remove(String name) {
      values.remove(name);
      return this;
    }

    /**
     * Creates an immutable {@link SenmlExtensions} from the current state of this builder.
     *
     * @return new extensions
     */
    public SenmlExtensions build() {
      return values.isEmpty()
          ? SenmlExtensions.empty()
          : new SenmlExtensions(unmodifiableMap(new LinkedHashMap<>(values)));
    }

    /**
     * Returns a string representation of the object.
     *
     * @return a string representation of the object
     */
    @Override
    public String toString() {
      return build().toString("SenmlExtensions.Builder");
    }

    private Builder set(SenmlExtension extension) {
      values.put(extension.getName(), extension);
      return this;
    }
  }
}
