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

import static java.util.Collections.unmodifiableList;

import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.Function;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.jspecify.annotations.Nullable;

/**
 * Immutable SenML Pack, an ordered list of {@link SenmlRecord}s, as defined in <a
 * href="https://www.rfc-editor.org/rfc/rfc8428#section-4">RFC 8428, Section 4</a>.
 *
 * <p>Base fields of a record apply to that record and all following records of the pack until
 * overridden. Use {@link #resolve()} to obtain the equivalent pack in resolved form.
 */
public final class SenmlPack implements Iterable<SenmlRecord>, Serializable {

  private static final long serialVersionUID = 1L;

  /** Shared instance returned by {@link #of()}. */
  private static final SenmlPack EMPTY = new SenmlPack(Collections.emptyList());

  /** Stateless, so shared: each collection gets its own builder from the supplier. */
  private static final Collector<SenmlRecord, ?, SenmlPack> COLLECTOR =
      Collector.of(
          SenmlPack.Builder::new,
          SenmlPack.Builder::add,
          SenmlPack.Builder::merge,
          SenmlPack.Builder::build);

  /** Resolved form not yet determined. */
  private static final byte UNKNOWN = 0;

  /** Records are in resolved form. */
  private static final byte RESOLVED = 1;

  /** Records are not in resolved form. */
  private static final byte NOT_RESOLVED = 2;

  /** Records of this pack, in order. */
  private final List<SenmlRecord> records;

  /**
   * Whether records are in resolved form, see {@link #isResolved()}: {@link #UNKNOWN} until first
   * computed. The race between threads is benign, like {@code String.hash}, as the result is
   * deterministic. Not serialized, so recomputed after deserialization.
   */
  private transient byte resolvedState;

  /**
   * Cached {@link #hashCode()}, 0 until first computed. The race between threads is benign, like
   * {@code String.hash}, as the result is deterministic. Not serialized, so recomputed after
   * deserialization.
   */
  private transient int hash = 0;

  /** Whether {@link #hashCode()} was computed and is 0, as {@link #hash} cannot tell. */
  private transient boolean hashIsZero = false;

  private SenmlPack(List<SenmlRecord> records) {
    this(records, UNKNOWN);
  }

  private SenmlPack(List<SenmlRecord> records, byte resolvedState) {
    this.records = records;
    this.resolvedState = resolvedState;
  }

  /**
   * Returns an empty pack.
   *
   * @return empty pack
   */
  public static SenmlPack of() {
    return EMPTY;
  }

  /**
   * Creates a pack of a single record.
   *
   * @param r1 the single record
   * @return new pack
   * @throws NullPointerException if record is {@code null}
   */
  public static SenmlPack of(SenmlRecord r1) {
    return new SenmlPack(Immutables.listOf(r1));
  }

  /**
   * Creates a pack of two records, in the given order.
   *
   * @param r1 the first record
   * @param r2 the second record
   * @return new pack
   * @throws NullPointerException if any record is {@code null}
   */
  public static SenmlPack of(SenmlRecord r1, SenmlRecord r2) {
    return new SenmlPack(Immutables.listOf(r1, r2));
  }

  /**
   * Creates a pack of three records, in the given order.
   *
   * @param r1 the first record
   * @param r2 the second record
   * @param r3 the third record
   * @return new pack
   * @throws NullPointerException if any record is {@code null}
   */
  public static SenmlPack of(SenmlRecord r1, SenmlRecord r2, SenmlRecord r3) {
    return new SenmlPack(Immutables.listOf(r1, r2, r3));
  }

  /**
   * Creates a pack of four records, in the given order.
   *
   * @param r1 the first record
   * @param r2 the second record
   * @param r3 the third record
   * @param r4 the fourth record
   * @return new pack
   * @throws NullPointerException if any record is {@code null}
   */
  public static SenmlPack of(SenmlRecord r1, SenmlRecord r2, SenmlRecord r3, SenmlRecord r4) {
    return new SenmlPack(Immutables.listOf(r1, r2, r3, r4));
  }

  /**
   * Creates a pack of five records, in the given order.
   *
   * @param r1 the first record
   * @param r2 the second record
   * @param r3 the third record
   * @param r4 the fourth record
   * @param r5 the fifth record
   * @return new pack
   * @throws NullPointerException if any record is {@code null}
   */
  public static SenmlPack of(
      SenmlRecord r1, SenmlRecord r2, SenmlRecord r3, SenmlRecord r4, SenmlRecord r5) {
    return new SenmlPack(Immutables.listOf(r1, r2, r3, r4, r5));
  }

  /**
   * Creates a pack of six records, in the given order.
   *
   * @param r1 the first record
   * @param r2 the second record
   * @param r3 the third record
   * @param r4 the fourth record
   * @param r5 the fifth record
   * @param r6 the sixth record
   * @return new pack
   * @throws NullPointerException if any record is {@code null}
   */
  public static SenmlPack of(
      SenmlRecord r1,
      SenmlRecord r2,
      SenmlRecord r3,
      SenmlRecord r4,
      SenmlRecord r5,
      SenmlRecord r6) {
    return new SenmlPack(Immutables.listOf(r1, r2, r3, r4, r5, r6));
  }

  /**
   * Creates a pack of seven records, in the given order.
   *
   * @param r1 the first record
   * @param r2 the second record
   * @param r3 the third record
   * @param r4 the fourth record
   * @param r5 the fifth record
   * @param r6 the sixth record
   * @param r7 the seventh record
   * @return new pack
   * @throws NullPointerException if any record is {@code null}
   */
  public static SenmlPack of(
      SenmlRecord r1,
      SenmlRecord r2,
      SenmlRecord r3,
      SenmlRecord r4,
      SenmlRecord r5,
      SenmlRecord r6,
      SenmlRecord r7) {
    return new SenmlPack(Immutables.listOf(r1, r2, r3, r4, r5, r6, r7));
  }

  /**
   * Creates a pack of eight records, in the given order.
   *
   * @param r1 the first record
   * @param r2 the second record
   * @param r3 the third record
   * @param r4 the fourth record
   * @param r5 the fifth record
   * @param r6 the sixth record
   * @param r7 the seventh record
   * @param r8 the eighth record
   * @return new pack
   * @throws NullPointerException if any record is {@code null}
   */
  public static SenmlPack of(
      SenmlRecord r1,
      SenmlRecord r2,
      SenmlRecord r3,
      SenmlRecord r4,
      SenmlRecord r5,
      SenmlRecord r6,
      SenmlRecord r7,
      SenmlRecord r8) {
    return new SenmlPack(Immutables.listOf(r1, r2, r3, r4, r5, r6, r7, r8));
  }

  /**
   * Creates a pack of nine records, in the given order.
   *
   * @param r1 the first record
   * @param r2 the second record
   * @param r3 the third record
   * @param r4 the fourth record
   * @param r5 the fifth record
   * @param r6 the sixth record
   * @param r7 the seventh record
   * @param r8 the eighth record
   * @param r9 the ninth record
   * @return new pack
   * @throws NullPointerException if any record is {@code null}
   */
  public static SenmlPack of(
      SenmlRecord r1,
      SenmlRecord r2,
      SenmlRecord r3,
      SenmlRecord r4,
      SenmlRecord r5,
      SenmlRecord r6,
      SenmlRecord r7,
      SenmlRecord r8,
      SenmlRecord r9) {
    return new SenmlPack(Immutables.listOf(r1, r2, r3, r4, r5, r6, r7, r8, r9));
  }

  /**
   * Creates a pack of ten records, in the given order.
   *
   * @param r1 the first record
   * @param r2 the second record
   * @param r3 the third record
   * @param r4 the fourth record
   * @param r5 the fifth record
   * @param r6 the sixth record
   * @param r7 the seventh record
   * @param r8 the eighth record
   * @param r9 the ninth record
   * @param r10 the tenth record
   * @return new pack
   * @throws NullPointerException if any record is {@code null}
   */
  public static SenmlPack of(
      SenmlRecord r1,
      SenmlRecord r2,
      SenmlRecord r3,
      SenmlRecord r4,
      SenmlRecord r5,
      SenmlRecord r6,
      SenmlRecord r7,
      SenmlRecord r8,
      SenmlRecord r9,
      SenmlRecord r10) {
    return new SenmlPack(Immutables.listOf(r1, r2, r3, r4, r5, r6, r7, r8, r9, r10));
  }

  /**
   * Creates a pack of given records.
   *
   * @param records records, in pack order
   * @return new pack
   */
  public static SenmlPack of(SenmlRecord... records) {
    return records.length == 0 ? EMPTY : new SenmlPack(Immutables.listOf(records));
  }

  /**
   * Creates a pack of given records.
   *
   * @param records records, in pack order
   * @return new pack
   */
  public static SenmlPack of(Collection<SenmlRecord> records) {
    return records.isEmpty() ? EMPTY : new SenmlPack(Immutables.copyOf(records));
  }

  /**
   * Creates a new, empty builder.
   *
   * @return new builder
   */
  public static SenmlPack.Builder builder() {
    return new SenmlPack.Builder();
  }

  /**
   * Returns a {@link Collector} accumulating records of a stream into a pack, in encounter order.
   *
   * <pre>{@code
   * SenmlPack temperatures =
   *     pack.stream()
   *         .filter(record -> "Cel".equals(record.getUnit()))
   *         .collect(SenmlPack.collector());
   * }</pre>
   *
   * <p>The returned collector is stateless and shared between calls; it can be used for any number
   * of concurrent collections.
   *
   * @return collector creating a pack; it throws {@link NullPointerException} on {@code null}
   *     records and yields {@link #of()} for an empty stream
   */
  public static Collector<SenmlRecord, ?, SenmlPack> collector() {
    return COLLECTOR;
  }

  /**
   * Resolves this pack using the default options: the current time for relative times and no
   * accepted extensions that are mandatory to understand.
   *
   * @return pack in resolved form
   * @throws SenmlViolationException if any resolved record is not valid SenML
   * @see #resolve(SenmlResolveOptions)
   */
  public SenmlPack resolve() {
    return resolve(SenmlResolveOptions.defaults());
  }

  /**
   * Resolves this pack like {@link #resolve()}, taking the given instant as "now" for relative
   * times, e.g. the moment the pack was received.
   *
   * @param now instant that relative times are resolved against
   * @return pack in resolved form
   * @throws SenmlViolationException if any resolved record is not valid SenML
   * @see #resolve(SenmlResolveOptions)
   */
  public SenmlPack resolve(Instant now) {
    return resolve(SenmlResolveOptions.builder().now(now).build());
  }

  /**
   * Resolves this pack, as defined in <a
   * href="https://www.rfc-editor.org/rfc/rfc8428#section-4.6">RFC 8428, Section 4.6</a>.
   *
   * <p>In resolved form, base fields (except Base Version) are applied to and removed from each
   * record: names are concatenated, base unit fills missing units, base value is added to value,
   * base time is added to time, and relative times (below 2<sup>28</sup>) are converted to absolute
   * times relative to given instant.
   *
   * <p>Additions are done in decimal and rounded to {@code double} once, so {@code 0.1 + 0.2}
   * resolves to {@code 0.3}.
   *
   * <p>Base sum and sum are added together, a missing one counting as zero, so a record with base
   * sum in effect but no sum of its own resolves to the base sum, and a record with base value in
   * effect but no value field of its own resolves to the base value (RFC 8428, Section 4.5.4). A
   * record with a string, boolean or data value does not get the base value, as it would then have
   * two value fields.
   *
   * <p>Any Base Version is accepted and kept on resolved records if other than the default one, so
   * that applications can build their own SenML-based models on it. Rejecting packs of a version
   * the application does not understand, or of mixed versions (RFC 8428, Section 4.4), is left to
   * the application.
   *
   * <p>Every resolved record must have a name. Apart from being empty, names are accepted as they
   * are, unless {@link SenmlResolveOptions.Builder#strictNames(boolean)} is set.
   *
   * <p>Value fields ({@code v}, {@code vs}, {@code vb}, {@code vd}) are accepted as they are,
   * unless {@link SenmlResolveOptions.Builder#strictSingleValue(boolean)} is set, which reports
   * records with more than one of them, or {@link
   * SenmlResolveOptions.Builder#strictMissingValue(boolean)}, which reports records with neither a
   * value field nor a sum (RFC 8428, Section 4.2).
   *
   * <p>Extensions are accepted as they are, unless {@link
   * SenmlResolveOptions.Builder#strictExtensions(boolean)} is set. Then extensions that are
   * mandatory to understand (names ending with {@code _}) must be listed in the accepted extensions
   * of the options, otherwise they are reported as violations, as required by RFC 8428, Section
   * 4.4. Other extensions are always accepted.
   *
   * <p>Regular extensions are kept on each resolved record. Base extensions (names starting with
   * {@code b}) are not carried over, as resolved records have no base fields and their resolution
   * is defined by the specifications introducing them; the caller handles accepted mandatory ones
   * from the original pack.
   *
   * @param options instant for relative times, accepted extensions and name validation
   * @return pack in resolved form
   * @throws SenmlViolationException if any resolved record is not valid SenML, listing violations
   *     of all records
   */
  public SenmlPack resolve(SenmlResolveOptions options) {
    SenmlResolution resolution =
        new SenmlResolution(
            options.getNow(),
            options.isStrictNames(),
            options.isStrictExtensions(),
            options.isStrictSingleValue(),
            options.isStrictMissingValue(),
            options.getAcceptedExtensions());
    if (isResolved()) {
      records.forEach(resolution::validate);
      resolution.throwIfViolated();
      return this;
    }
    List<SenmlRecord> resolved = new ArrayList<>(records.size());
    for (SenmlRecord record : records) {
      resolved.add(resolution.resolve(record));
    }
    resolution.throwIfViolated();
    return new SenmlPack(unmodifiableList(resolved), RESOLVED);
  }

  /**
   * Returns this pack with records in chronological order, as required for resolved form by <a
   * href="https://www.rfc-editor.org/rfc/rfc8428#section-4.6">RFC 8428, Section 4.6</a>, which
   * {@link #resolve()} does not do on its own. The sort is stable, so records with equal times keep
   * their order.
   *
   * <pre>{@code
   * SenmlPack chronological = pack.resolve().sortedByTime();
   * }</pre>
   *
   * @return pack with records sorted by time, in resolved form
   * @throws IllegalStateException if this pack is not in resolved form (see {@link #isResolved()})
   * @see #sorted(Function)
   */
  public SenmlPack sortedByTime() {
    return sorted(SenmlRecord::getTime);
  }

  /**
   * Returns this pack with records sorted by a key, in natural order of keys. Records with a {@code
   * null} key come first. The sort is stable, so records with equal keys keep their order.
   *
   * <pre>{@code
   * SenmlPack byName = pack.resolve().sorted(SenmlRecord::getName);
   * }</pre>
   *
   * <p>Only a pack in resolved form can be sorted: base fields apply to the records following them,
   * so reordering records of other packs would change their meaning. In resolved form every record
   * has an absolute time, as resolution turns a missing time into "now".
   *
   * @param <U> key type
   * @param keyExtractor extracts the key of a record
   * @return pack with sorted records, in resolved form
   * @throws IllegalStateException if this pack is not in resolved form (see {@link #isResolved()})
   * @see #sortedByTime()
   */
  public <U extends Comparable<? super U>> SenmlPack sorted(
      Function<? super SenmlRecord, ? extends @Nullable U> keyExtractor) {
    Objects.requireNonNull(keyExtractor, "'keyExtractor' must not be null");
    if (!isResolved()) {
      throw new IllegalStateException("SenML pack must be in resolved form to be sorted");
    }
    Comparator<@Nullable U> keyOrder = Comparator.nullsFirst(Comparator.naturalOrder());
    Comparator<SenmlRecord> order = Comparator.comparing(keyExtractor, keyOrder);
    return new SenmlPack(
        unmodifiableList(records.stream().sorted(order).collect(Collectors.toList())), RESOLVED);
  }

  /**
   * Returns records of this pack.
   *
   * @return unmodifiable list of records, in pack order
   */
  public List<SenmlRecord> getRecords() {
    return records;
  }

  /**
   * Returns record at given position.
   *
   * @param index zero-based position of the record within this pack
   * @return record at given position
   * @throws IndexOutOfBoundsException if index is out of range
   */
  public SenmlRecord get(int index) {
    return records.get(index);
  }

  /**
   * Returns the first record of this pack.
   *
   * @return first record
   * @throws NoSuchElementException if this pack is empty
   */
  public SenmlRecord getFirst() {
    if (records.isEmpty()) {
      throw new NoSuchElementException();
    }
    return records.get(0);
  }

  /**
   * Returns the last record of this pack.
   *
   * @return last record
   * @throws NoSuchElementException if this pack is empty
   */
  public SenmlRecord getLast() {
    if (records.isEmpty()) {
      throw new NoSuchElementException();
    }
    return records.get(records.size() - 1);
  }

  /**
   * Returns number of records in this pack.
   *
   * @return number of records
   */
  public int size() {
    return records.size();
  }

  /**
   * Returns whether this pack has no records.
   *
   * @return {@code true} if this pack has no records
   */
  public boolean isEmpty() {
    return records.isEmpty();
  }

  /**
   * Returns whether this pack is in resolved form, as defined in <a
   * href="https://www.rfc-editor.org/rfc/rfc8428#section-4.6">RFC 8428, Section 4.6</a>: no record
   * has base fields or base extensions, every record has an absolute time, and the Base Version, if
   * other than the default one, is present in every record. Resolving such a pack returns it as is.
   *
   * <p>Resolved form does not imply validity, e.g. records may still lack a name; only {@link
   * #resolve()} validates records.
   *
   * @return {@code true} if this pack is in resolved form, including an empty pack
   */
  public boolean isResolved() {
    byte state = resolvedState;
    if (state == UNKNOWN) {
      state = SenmlResolution.isResolved(records) ? RESOLVED : NOT_RESOLVED;
      resolvedState = state;
    }
    return state == RESOLVED;
  }

  /**
   * Returns an iterator over the records of this pack, in order. It does not support removal.
   *
   * @return iterator over the records
   */
  @Override
  public Iterator<SenmlRecord> iterator() {
    return records.iterator();
  }

  /**
   * Returns a spliterator over the records of this pack, in order.
   *
   * @return ordered, immutable spliterator over the records
   */
  @Override
  public Spliterator<SenmlRecord> spliterator() {
    return Spliterators.spliterator(
        records, Spliterator.ORDERED | Spliterator.IMMUTABLE | Spliterator.NONNULL);
  }

  /**
   * Returns a sequential stream of records of this pack.
   *
   * @return stream of records, in pack order
   */
  public Stream<SenmlRecord> stream() {
    return StreamSupport.stream(spliterator(), false);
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
    if (!(obj instanceof SenmlPack)) {
      return false;
    }
    SenmlPack other = (SenmlPack) obj;
    return records.equals(other.records);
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

  /**
   * Returns a string representation of the object.
   *
   * @return a string representation of the object
   */
  @Override
  public String toString() {
    return "SenmlPack" + records;
  }

  private int computeHashCode() {
    return Objects.hashCode(records);
  }

  /** Mutable builder of {@link SenmlPack} instances. Not thread-safe. */
  public static final class Builder implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Records added so far, in order. */
    private final List<SenmlRecord> records = new ArrayList<>();

    private Builder() {}

    /**
     * Appends a record.
     *
     * @param record record to append
     * @return this builder
     */
    public Builder add(SenmlRecord record) {
      Objects.requireNonNull(record, "'record' must not be null");
      records.add(record);
      return this;
    }

    /**
     * Appends all given records, in iteration order.
     *
     * @param records records to append
     * @return this builder
     * @throws NullPointerException if any record is {@code null}; records before it stay added
     */
    public Builder addAll(Iterable<SenmlRecord> records) {
      for (SenmlRecord record : records) {
        add(record);
      }
      return this;
    }

    /**
     * Creates an immutable {@link SenmlPack} from the current state of this builder.
     *
     * @return new pack
     */
    public SenmlPack build() {
      return SenmlPack.of(records);
    }

    /**
     * Returns a string representation of the object.
     *
     * @return a string representation of the object
     */
    @Override
    public String toString() {
      return "SenmlPack.Builder" + records;
    }

    /**
     * Appends records of given builder, which were already validated when added to it.
     *
     * @param other builder to append records of
     * @return this builder
     */
    private Builder merge(Builder other) {
      records.addAll(other.records);
      return this;
    }
  }
}
