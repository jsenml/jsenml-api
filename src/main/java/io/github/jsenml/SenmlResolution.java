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

import io.github.jsenml.SenmlResolveOptions.BaseExtensionMode;
import io.github.jsenml.spi.SenmlExtensionHandlerProvider;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ServiceLoader;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * One pass of resolving records of a pack, as defined in RFC 8428, Section 4.6. Base fields seen so
 * far are its state, so records are resolved in order, one at a time, and violations of all of them
 * are collected. Not thread-safe; create one per pass.
 *
 * <p>The class is public for the codes identifying the SenML rule broken by a {@link
 * SenmlViolation}, see {@link SenmlViolation#getCode()}. They are strings rather than an enum, so
 * that new ones can be added without breaking callers.
 */
public final class SenmlResolution {

  /**
   * Code of a resolved name that is empty or, with {@link
   * SenmlResolveOptions.Builder#namesRuleStrict(boolean)}, contains invalid characters.
   */
  public static final String INVALID_NAME = "invalid_name";

  /**
   * Code of a record with more than one value field, reported only with {@link
   * SenmlResolveOptions.Builder#singleValueRuleStrict(boolean)}.
   */
  public static final String MULTIPLE_VALUE_FIELDS = "multiple_value_fields";

  /**
   * Code of a record with neither a value nor a sum, reported only with {@link
   * SenmlResolveOptions.Builder#missingValueRuleStrict(boolean)}.
   */
  public static final String MISSING_VALUE = "missing_value";

  /** Code of a resolved value that is not finite. */
  public static final String VALUE_NOT_FINITE = "value_not_finite";

  /** Code of a resolved sum that is not finite. */
  public static final String SUM_NOT_FINITE = "sum_not_finite";

  /** Code of a resolved time that is not finite. */
  public static final String TIME_NOT_FINITE = "time_not_finite";

  /**
   * Code of a mandatory extension that is not understood, see {@link
   * SenmlResolveOptions#getMandatoryExtensions()}.
   */
  public static final String UNKNOWN_MANDATORY_EXTENSION = "unknown_mandatory_extension";

  /**
   * Code of a mandatory base extension that is understood, but that nothing could apply: its mode,
   * see {@link SenmlResolveOptions#getBaseExtensions()}, is {@link BaseExtensionMode#PROVIDER} and
   * no {@link io.github.jsenml.spi.SenmlExtensionHandlerProvider} supports it.
   */
  public static final String UNSUPPORTED_MANDATORY_EXTENSION = "unsupported_mandatory_extension";

  /**
   * Code of a base extension whose value, or the value of the extension it applies to, is not of
   * the type its {@linkplain BaseExtensionMode mode} needs.
   */
  public static final String INVALID_BASE_EXTENSION_TYPE = "invalid_base_extension_type";

  /** Code of an extension that is not finite after adding its base extension. */
  public static final String EXTENSION_NOT_FINITE = "extension_not_finite";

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

  /** Template of the message of {@link #UNKNOWN_MANDATORY_EXTENSION}, followed by the label. */
  static final String UNKNOWN_MANDATORY_EXTENSION_TEMPLATE = "mandatory extension not understood: ";

  /** Template of the message of {@link #UNSUPPORTED_MANDATORY_EXTENSION}, followed by the label. */
  static final String UNSUPPORTED_MANDATORY_EXTENSION_TEMPLATE =
      "mandatory base extension that nothing applies: ";

  /** Template of the message of {@link #INVALID_BASE_EXTENSION_TYPE}, followed by the label. */
  static final String INVALID_BASE_EXTENSION_TYPE_TEMPLATE =
      "extension value does not fit the mode of its base extension: ";

  /** Template of the message of {@link #EXTENSION_NOT_FINITE}, followed by the label. */
  static final String EXTENSION_NOT_FINITE_TEMPLATE = "resolved extension not finite: ";

  /** SenML version defined by RFC 8428, omitted from resolved records. */
  static final long VERSION = 10;

  /** Times below 2^28 are relative to "now", see RFC 8428, Section 4.5.3. */
  private static final double RELATIVE_TIME_THRESHOLD = 268_435_456;

  /** "Now" in seconds, from the single reading of the clock when the pass starts. */
  private final double nowSeconds;

  private final SenmlResolveOptions options;
  private final List<SenmlViolation> violations = new ArrayList<>();

  /** Base extensions with a mode other than provider in force, by label, until overridden. */
  private final Map<String, SenmlExtension> baseExtensions = new LinkedHashMap<>();

  /** Providers of handlers, looked up when the first base extension for them is met. */
  private @Nullable List<SenmlExtensionHandlerProvider> providers;

  /** Handlers of the base extensions set to provider that a provider supported so far, by label. */
  private final Map<String, SenmlExtensionHandler> handlers = new LinkedHashMap<>();

  /**
   * Position of the record being processed, advanced only by {@link #resolve} and {@link
   * #validate(SenmlRecord)}.
   */
  private int index;

  private String baseName = "";
  private double baseTime;
  private @Nullable String baseUnit;
  private @Nullable Double baseValue;
  private @Nullable Double baseSum;
  private @Nullable Long baseVersion;

  /**
   * Starts a pass.
   *
   * @param options settings of the pass; the clock is read exactly once, here
   */
  SenmlResolution(SenmlResolveOptions options) {
    this.options = options;
    this.nowSeconds = toSeconds(options.getClock().instant());
  }

  /**
   * Returns whether given records are in resolved form: each of them is (see {@link
   * #isResolved(SenmlRecord)}) and the Base Version, if any, is the same in every record.
   *
   * @param records records to check
   * @return {@code true} if records are in resolved form, including no records at all
   */
  static boolean isResolved(List<SenmlRecord> records) {
    Long version = records.isEmpty() ? null : records.get(0).getBaseVersion();
    for (SenmlRecord record : records) {
      if (!isResolved(record) || !Objects.equals(record.getBaseVersion(), version)) {
        return false;
      }
    }
    return true;
  }

  /**
   * Returns whether given record is in resolved form: no base fields other than a Base Version
   * different from {@value #VERSION} and an absolute time.
   *
   * @param record record to check
   * @return {@code true} if the record is in resolved form
   */
  static boolean isResolved(SenmlRecord record) {
    Long version = record.getBaseVersion();
    Double time = record.getTime();
    return record.getBaseName() == null
        && record.getBaseTime() == null
        && record.getBaseUnit() == null
        && record.getBaseValue() == null
        && record.getBaseSum() == null
        && !record.getExtensions().hasBaseExtensions()
        && (version == null || version != VERSION)
        && time != null
        && time >= RELATIVE_TIME_THRESHOLD;
  }

  /**
   * Resolves the next record, applying base fields of it and of preceding records, and validates
   * the result.
   *
   * @param record next record of the pack
   * @return resolved record
   */
  SenmlRecord resolve(SenmlRecord record) {
    if (record.getBaseName() != null) {
      baseName = record.getBaseName();
    }
    if (record.getBaseTime() != null) {
      baseTime = record.getBaseTime();
    }
    if (record.getBaseUnit() != null) {
      baseUnit = record.getBaseUnit();
    }
    if (record.getBaseValue() != null) {
      baseValue = record.getBaseValue();
    }
    if (record.getBaseSum() != null) {
      baseSum = record.getBaseSum();
    }
    if (record.getBaseVersion() != null) {
      baseVersion = record.getBaseVersion();
    }

    checkExtensions(record.getExtensions());

    String recordName = record.getName();
    String name =
        recordName == null ? baseName : baseName.isEmpty() ? recordName : baseName + recordName;
    Double value = resolveValue(record);
    Double sum = resolveSum(record.getSum());
    double time = addDecimal(baseTime, record.getTime() != null ? record.getTime() : 0);
    if (time < RELATIVE_TIME_THRESHOLD) {
      time = addDecimal(nowSeconds, time);
    }

    // The builder rejects non-finite numbers, so overflows are reported here and replaced by zero,
    // which keeps the field present for the remaining checks. Any violation rejects the whole pack.
    SenmlRecord resolvedRecord =
        SenmlRecord.builder()
            .baseVersion(baseVersion != null && baseVersion != VERSION ? baseVersion : null)
            .name(name)
            .unit(record.getUnit() != null ? record.getUnit() : baseUnit)
            .value(requireFinite(value, VALUE_NOT_FINITE, VALUE_NOT_FINITE_TEMPLATE))
            .stringValue(record.getStringValue())
            .booleanValue(record.getBooleanValue())
            .dataValue(record.getDataValue())
            .sum(requireFinite(sum, SUM_NOT_FINITE, SUM_NOT_FINITE_TEMPLATE))
            .time(requireFinite(time, TIME_NOT_FINITE, TIME_NOT_FINITE_TEMPLATE))
            .updateTime(record.getUpdateTime())
            .extensions(resolveExtensions(record))
            .build();

    check(resolvedRecord);
    index++;
    return resolvedRecord;
  }

  /**
   * Validates the next record, already in resolved form, without resolving it.
   *
   * @param resolvedRecord next record of a pack in resolved form
   */
  void validate(SenmlRecord resolvedRecord) {
    checkExtensions(resolvedRecord.getExtensions());
    check(resolvedRecord);
    index++;
  }

  /**
   * Ends the pass, reporting violations of all records found so far.
   *
   * @throws SenmlViolationException if any record violates SenML rules
   */
  void throwIfViolated() {
    if (!violations.isEmpty()) {
      throw new SenmlViolationException(violations);
    }
  }

  private static double toSeconds(Instant instant) {
    return BigDecimal.valueOf(instant.getEpochSecond())
        .add(BigDecimal.valueOf(instant.getNano(), 9))
        .doubleValue();
  }

  /** Checks that every mandatory extension is understood, see RFC 8428, Section 4.4. */
  private void checkExtensions(SenmlExtensions extensions) {
    for (SenmlExtension extension : extensions) {
      if (extension.isMandatory() && !options.isUnderstood(extension.getLabel())) {
        violations.add(
            SenmlViolation.from(
                index,
                UNKNOWN_MANDATORY_EXTENSION,
                UNKNOWN_MANDATORY_EXTENSION_TEMPLATE + extension.getLabel()));
      }
    }
  }

  /** Checks the resolved record against RFC 8428, Sections 4.2 and 4.5.1. */
  private void check(SenmlRecord resolvedRecord) {
    String name = resolvedRecord.getName();
    if (name == null || name.isEmpty() || (options.isNamesRuleStrict() && !isValidName(name))) {
      violations.add(SenmlViolation.from(index, INVALID_NAME, INVALID_NAME_TEMPLATE));
    }
    int valueCount = valueFieldCount(resolvedRecord);
    if (options.isSingleValueRuleStrict() && valueCount > 1) {
      violations.add(
          SenmlViolation.from(index, MULTIPLE_VALUE_FIELDS, MULTIPLE_VALUE_FIELDS_TEMPLATE));
    }
    if (options.isMissingValueRuleStrict() && valueCount == 0 && resolvedRecord.getSum() == null) {
      violations.add(SenmlViolation.from(index, MISSING_VALUE, MISSING_VALUE_TEMPLATE));
    }
  }

  /**
   * Adds the Base Value to the Value, a missing one counting as zero (RFC 8428, Section 4.5.4). The
   * Base Value alone becomes the value only of a record without any other value field, so the
   * result never has two.
   */
  private @Nullable Double resolveValue(SenmlRecord record) {
    Double value = record.getValue();
    if (value != null) {
      return baseValue != null ? addDecimal(baseValue, value) : value;
    }
    boolean hasOtherValue =
        record.getStringValue() != null
            || record.getBooleanValue() != null
            || record.getDataValue() != null;
    return hasOtherValue ? null : baseValue;
  }

  /**
   * Drops base extensions and adds what they make of the extensions of the record, according to
   * their modes. Providers are looked up only when a base extension is met that needs them.
   */
  private SenmlExtensions resolveExtensions(SenmlRecord record) {
    SenmlExtensions extensions = record.getExtensions();
    if (!extensions.hasBaseExtensions() && baseExtensions.isEmpty() && handlers.isEmpty()) {
      return extensions;
    }
    SenmlExtensions base = extensions.filter(SenmlExtension::isBase);
    SenmlExtensions own = extensions.filter(e -> !e.isBase());
    SenmlExtensions.Builder resolved = own.toBuilder();
    Set<String> unhandled = new LinkedHashSet<>(base.labels());
    rememberBaseExtensions(base, unhandled);
    for (SenmlExtension baseExtension : baseExtensions.values()) {
      String label = baseExtension.getLabel();
      resolved.add(apply(modeOf(label), baseExtension, extensions.get(label.substring(1))));
    }
    resolveWithProviders(extensions, base, resolved, unhandled);
    reportUnsupported(unhandled);
    return resolved.build();
  }

  private void rememberBaseExtensions(SenmlExtensions base, Set<String> unhandled) {
    for (SenmlExtension extension : base) {
      BaseExtensionMode mode = modeOf(extension.getLabel());
      if (mode == BaseExtensionMode.PROVIDER || !isApplicable(extension.getLabel())) {
        continue;
      }
      unhandled.remove(extension.getLabel());
      if (fits(mode, extension)) {
        baseExtensions.put(extension.getLabel(), extension);
      } else {
        reportInvalidType(extension);
      }
    }
  }

  private BaseExtensionMode modeOf(String baseLabel) {
    return options
        .getBaseExtensions()
        .getOrDefault(baseLabel, options.getDefaultBaseExtensionMode());
  }

  /** Returns whether the label without the {@code b} can be the label of a regular extension. */
  private static boolean isApplicable(String baseLabel) {
    return SenmlExtension.isValidRegularLabel(baseLabel.substring(1));
  }

  private static boolean fits(BaseExtensionMode mode, SenmlExtension extension) {
    return mode != BaseExtensionMode.COMBINE
        || extension.getStringValue() != null
        || extension.getNumberValue() != null;
  }

  /** Returns the extension of the resolved record, made of the base one and the own one, if any. */
  private SenmlExtension apply(
      BaseExtensionMode mode, SenmlExtension base, @Nullable SenmlExtension own) {
    String label = base.getLabel().substring(1);
    if (own == null) {
      return base.withLabel(label);
    }
    if (mode == BaseExtensionMode.DEFAULT) {
      return own;
    }
    String baseText = base.getStringValue();
    String ownText = own.getStringValue();
    if (baseText != null && ownText != null) {
      return SenmlExtension.of(label, baseText + ownText);
    }
    Double baseNumber = base.getNumberValue();
    Double ownNumber = own.getNumberValue();
    if (baseNumber == null || ownNumber == null) {
      reportInvalidType(own);
      return own;
    }
    double sum = addDecimal(baseNumber, ownNumber);
    if (!Double.isFinite(sum)) {
      violations.add(
          SenmlViolation.from(index, EXTENSION_NOT_FINITE, EXTENSION_NOT_FINITE_TEMPLATE + label));
      return own;
    }
    return SenmlExtension.of(label, sum);
  }

  private void reportInvalidType(SenmlExtension extension) {
    violations.add(
        SenmlViolation.from(
            index,
            INVALID_BASE_EXTENSION_TYPE,
            INVALID_BASE_EXTENSION_TYPE_TEMPLATE + extension.getLabel()));
  }

  private void resolveWithProviders(
      SenmlExtensions extensions,
      SenmlExtensions base,
      SenmlExtensions.Builder resolved,
      Set<String> unhandled) {
    for (SenmlExtension extension : base) {
      String label = extension.getLabel();
      if (modeOf(label) == BaseExtensionMode.PROVIDER
          && isApplicable(label)
          && !handlers.containsKey(label)) {
        SenmlExtensionHandler handler = createHandler(label);
        if (handler != null) {
          handlers.put(label, handler);
        }
      }
    }
    for (Map.Entry<String, SenmlExtensionHandler> entry : handlers.entrySet()) {
      String label = entry.getKey();
      String target = label.substring(1);
      unhandled.remove(label);
      SenmlExtension result = entry.getValue().resolve(extensions.get(target), base.get(label));
      if (result != null) {
        if (!result.getLabel().equals(target)) {
          throw new IllegalStateException(
              "Handler "
                  + entry.getValue().getClass().getName()
                  + " of '"
                  + label
                  + "' returned extension '"
                  + result.getLabel()
                  + "', expected '"
                  + target
                  + "'");
        }
        resolved.add(result);
      }
    }
  }

  private @Nullable SenmlExtensionHandler createHandler(String label) {
    for (SenmlExtensionHandlerProvider provider : providers()) {
      if (provider.supports(label)) {
        return provider.create(label);
      }
    }
    return null;
  }

  /** Reports mandatory base extensions that are understood but that nothing applied. */
  private void reportUnsupported(Set<String> labels) {
    for (String label : labels) {
      if (SenmlTextFormat.isMandatoryToUnderstand(label) && options.isUnderstood(label)) {
        violations.add(
            SenmlViolation.from(
                index,
                UNSUPPORTED_MANDATORY_EXTENSION,
                UNSUPPORTED_MANDATORY_EXTENSION_TEMPLATE + label));
      }
    }
  }

  private List<SenmlExtensionHandlerProvider> providers() {
    List<SenmlExtensionHandlerProvider> loaded = providers;
    if (loaded == null) {
      ClassLoader loader = Thread.currentThread().getContextClassLoader();
      loaded = new ArrayList<>();
      for (SenmlExtensionHandlerProvider provider :
          ServiceLoader.load(
              SenmlExtensionHandlerProvider.class,
              loader != null ? loader : SenmlExtensionHandlerProvider.class.getClassLoader())) {
        loaded.add(provider);
      }
      providers = loaded;
    }
    return loaded;
  }

  private @Nullable Double resolveSum(@Nullable Double sum) {
    if (baseSum == null && sum == null) {
      return null;
    }
    return addDecimal(baseSum != null ? baseSum : 0, sum != null ? sum : 0);
  }

  private @Nullable Double requireFinite(@Nullable Double number, String code, String message) {
    if (number != null && !Double.isFinite(number)) {
      violations.add(SenmlViolation.from(index, code, message));
      return 0.0;
    }
    return number;
  }

  /** Matches {@code [A-Za-z0-9][A-Za-z0-9\-:./_]*}, see RFC 8428, Section 4.5.1. */
  private static boolean isValidName(String name) {
    if (name.isEmpty() || SenmlTextFormat.isNonAlphanumeric(name.charAt(0))) {
      return false;
    }
    for (int i = 1; i < name.length(); i++) {
      char c = name.charAt(i);
      if (SenmlTextFormat.isNonAlphanumeric(c)
          && c != '-'
          && c != ':'
          && c != '.'
          && c != '/'
          && c != '_') {
        return false;
      }
    }
    return true;
  }

  private static int valueFieldCount(SenmlRecord record) {
    int count = 0;
    if (record.getValue() != null) {
      count++;
    }
    if (record.getStringValue() != null) {
      count++;
    }
    if (record.getBooleanValue() != null) {
      count++;
    }
    if (record.getDataValue() != null) {
      count++;
    }
    return count;
  }

  /**
   * Adds two numbers in decimal and rounds the result to {@code double} once, so that e.g. {@code
   * 0.1 + 0.2} resolves to {@code 0.3} rather than {@code 0.30000000000000004}. A sum too large for
   * {@code double} becomes infinite and is reported as an overflow.
   */
  private static double addDecimal(double a, double b) {
    if (!Double.isFinite(a) || !Double.isFinite(b)) {
      return a + b;
    }
    return BigDecimal.valueOf(a).add(BigDecimal.valueOf(b)).doubleValue();
  }
}
