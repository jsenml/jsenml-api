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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.jsenml.SenmlResolveOptions.BaseExtensionMode;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class BaseExtensionModeTest {

  private static SenmlResolveOptions options(String baseLabel, BaseExtensionMode mode) {
    return SenmlResolveOptions.builder().now(Instant.EPOCH).baseExtension(baseLabel, mode).build();
  }

  private static SenmlRecord record(String name, SenmlExtension... extensions) {
    SenmlRecord.Builder builder = SenmlRecord.builder().name(name).value(1);
    for (SenmlExtension extension : extensions) {
      builder.extension(extension);
    }
    return builder.build();
  }

  private static List<SenmlViolation> violations(SenmlPack pack, SenmlResolveOptions options) {
    try {
      pack.resolve(options);
    } catch (SenmlViolationException e) {
      return e.getViolations();
    }
    throw new AssertionError("expected violations");
  }

  @Test
  void givenDefaultMode_whenResolving_thenUsedByRecordsWithoutOwnUntilOverridden() {
    SenmlPack pack =
        SenmlPack.of(
            record("a"),
            record("b", SenmlExtension.of("bloc", "kitchen")),
            record("c", SenmlExtension.of("loc", "hall")),
            record("d"),
            record("e", SenmlExtension.of("bloc", true)),
            record("f"));

    SenmlPack resolved = pack.resolve(options("bloc", BaseExtensionMode.DEFAULT));

    assertThat(resolved.getRecords())
        .extracting(r -> r.getExtensions().get("loc"))
        .containsExactly(
            null,
            SenmlExtension.of("loc", "kitchen"),
            SenmlExtension.of("loc", "hall"),
            SenmlExtension.of("loc", "kitchen"),
            SenmlExtension.of("loc", true),
            SenmlExtension.of("loc", true));
    assertThat(resolved.isResolved()).isTrue();
    assertThat(resolved.resolve(options("bloc", BaseExtensionMode.DEFAULT))).isSameAs(resolved);
  }

  @Test
  void givenCombineModeAndStrings_whenResolving_thenPutsBaseBeforeOwn() {
    SenmlPack pack =
        SenmlPack.of(
            record("a", SenmlExtension.of("bpath", "/home")),
            record("b", SenmlExtension.of("path", "/kitchen")),
            record("c"));

    SenmlPack resolved = pack.resolve(options("bpath", BaseExtensionMode.COMBINE));

    assertThat(resolved.getRecords())
        .extracting(r -> r.getExtensions().get("path"))
        .containsExactly(
            SenmlExtension.of("path", "/home"),
            SenmlExtension.of("path", "/home/kitchen"),
            SenmlExtension.of("path", "/home"));
  }

  @Test
  void givenCombineModeAndNumbers_whenResolving_thenAddsBaseToOwnInDecimal() {
    SenmlPack pack =
        SenmlPack.of(
            record("a", SenmlExtension.of("bscale", 0.1)),
            record("b", SenmlExtension.of("scale", 0.2)),
            record("c", SenmlExtension.of("bscale", 10), SenmlExtension.of("scale", 5)),
            record("d"));

    SenmlPack resolved = pack.resolve(options("bscale", BaseExtensionMode.COMBINE));

    assertThat(resolved.getRecords())
        .extracting(r -> r.getExtensions().get("scale"))
        .containsExactly(
            SenmlExtension.of("scale", 0.1),
            SenmlExtension.of("scale", 0.3),
            SenmlExtension.of("scale", 15),
            SenmlExtension.of("scale", 10));
  }

  @Test
  void givenBaseExtensionWithoutMode_whenResolving_thenAppliesItAsDefault() {
    SenmlPack pack =
        SenmlPack.of(
            record("a", SenmlExtension.of("bloc", "x")),
            record("b", SenmlExtension.of("loc", "own")),
            record("c"));

    SenmlPack resolved = pack.resolve(options("bother", BaseExtensionMode.COMBINE));

    assertThat(resolved.get(0).getExtensions()).containsExactly(SenmlExtension.of("loc", "x"));
    assertThat(resolved.get(1).getExtensions()).containsExactly(SenmlExtension.of("loc", "own"));
    assertThat(resolved.get(2).getExtensions()).containsExactly(SenmlExtension.of("loc", "x"));
  }

  @Test
  void givenDefaultModeSet_whenResolvingBaseExtensionWithoutMode_thenUsesIt() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("bscale", 2)), record("b"));
    SenmlResolveOptions options =
        SenmlResolveOptions.builder()
            .now(Instant.EPOCH)
            .defaultBaseExtensionMode(BaseExtensionMode.COMBINE)
            .build();

    SenmlPack resolved = pack.resolve(options);

    assertThat(resolved.get(1).getExtensions()).containsExactly(SenmlExtension.of("scale", 2));
  }

  @Test
  void givenDefaultModeSet_whenResolvingBaseExtensionWithOwnMode_thenOwnModeWins() {
    SenmlPack pack =
        SenmlPack.of(
            record("a", SenmlExtension.of("bscale", 2), SenmlExtension.of("bloc", "x")),
            record("b", SenmlExtension.of("scale", 3), SenmlExtension.of("loc", "y")));
    SenmlResolveOptions options =
        SenmlResolveOptions.builder()
            .now(Instant.EPOCH)
            .defaultBaseExtensionMode(BaseExtensionMode.COMBINE)
            .baseExtension("bloc", BaseExtensionMode.DEFAULT)
            .build();

    SenmlExtensions extensions = pack.resolve(options).get(1).getExtensions();

    assertThat(extensions.get("scale")).isEqualTo(SenmlExtension.of("scale", 5));
    assertThat(extensions.get("loc")).isEqualTo(SenmlExtension.of("loc", "y"));
  }

  @Test
  void givenBaseExtensionWithoutMode_whenResolving_thenKeepsValueOfAnyType() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("bflag", true)), record("b"));

    SenmlPack resolved = pack.resolve(options("bother", BaseExtensionMode.COMBINE));

    assertThat(resolved.get(1).getExtensions()).containsExactly(SenmlExtension.of("flag", true));
  }

  @Test
  void givenBaseExtensionNotApplicableToAnyLabel_whenResolving_thenDropsIt() {
    SenmlPack pack =
        SenmlPack.of(
            record("a", SenmlExtension.of("bbar", "x"), SenmlExtension.of("b_x", "y")),
            record("b"));

    SenmlPack resolved = pack.resolve(options("bother", BaseExtensionMode.COMBINE));

    assertThat(resolved.get(0).getExtensions()).isEmpty();
    assertThat(resolved.get(1).getExtensions()).isEmpty();
  }

  @Test
  void givenSeveralBaseExtensions_whenResolving_thenAppliesEachWithItsMode() {
    SenmlPack pack =
        SenmlPack.of(
            record(
                "a",
                SenmlExtension.of("bloc", "hall"),
                SenmlExtension.of("bscale", 2),
                SenmlExtension.of("scale", 3),
                SenmlExtension.of("x", 1)));
    SenmlResolveOptions options =
        SenmlResolveOptions.builder()
            .now(Instant.EPOCH)
            .baseExtension("bloc", BaseExtensionMode.DEFAULT)
            .baseExtension("bscale", BaseExtensionMode.COMBINE)
            .build();

    SenmlExtensions resolved = pack.resolve(options).getFirst().getExtensions();

    assertThat(resolved)
        .containsExactly(
            SenmlExtension.of("scale", 5),
            SenmlExtension.of("x", 1),
            SenmlExtension.of("loc", "hall"));
  }

  @Test
  void givenCombineModeAndBooleanBase_whenResolving_thenReportsItsRecord() {
    SenmlPack pack = SenmlPack.of(record("a"), record("b", SenmlExtension.of("bpath", true)));

    assertThat(violations(pack, options("bpath", BaseExtensionMode.COMBINE)))
        .containsExactly(
            SenmlViolation.from(
                1,
                SenmlResolution.INVALID_BASE_EXTENSION_TYPE,
                SenmlResolution.INVALID_BASE_EXTENSION_TYPE_TEMPLATE + "bpath"));
  }

  @Test
  void givenCombineModeAndDifferentTypes_whenResolving_thenReportsOwnExtension() {
    SenmlPack pack =
        SenmlPack.of(
            record("a", SenmlExtension.of("bpath", "/x")),
            record("b", SenmlExtension.of("path", 1)));

    assertThat(violations(pack, options("bpath", BaseExtensionMode.COMBINE)))
        .containsExactly(
            SenmlViolation.from(
                1,
                SenmlResolution.INVALID_BASE_EXTENSION_TYPE,
                SenmlResolution.INVALID_BASE_EXTENSION_TYPE_TEMPLATE + "path"));
  }

  @Test
  void givenCombineModeAndBooleanOwn_whenResolving_thenReportsOwnExtension() {
    SenmlPack pack =
        SenmlPack.of(
            record("a", SenmlExtension.of("bscale", 1), SenmlExtension.of("scale", false)));

    assertThat(violations(pack, options("bscale", BaseExtensionMode.COMBINE)))
        .extracting(SenmlViolation::getCode)
        .containsExactly(SenmlResolution.INVALID_BASE_EXTENSION_TYPE);
  }

  @Test
  void givenCombineModeOverflowing_whenResolving_thenReportsIt() {
    SenmlPack pack =
        SenmlPack.of(
            record(
                "a",
                SenmlExtension.of("bscale", Double.MAX_VALUE),
                SenmlExtension.of("scale", Double.MAX_VALUE)));

    assertThat(violations(pack, options("bscale", BaseExtensionMode.COMBINE)))
        .containsExactly(
            SenmlViolation.from(
                0,
                SenmlResolution.EXTENSION_NOT_FINITE,
                SenmlResolution.EXTENSION_NOT_FINITE_TEMPLATE + "scale"));
  }

  @Test
  void givenMandatoryBaseExtensionWithMode_whenResolving_thenNeedsToBeDeclared() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("bloc_", "hall")), record("b"));
    SenmlResolveOptions notDeclared = options("bloc_", BaseExtensionMode.DEFAULT);
    SenmlResolveOptions declared =
        SenmlResolveOptions.builder()
            .now(Instant.EPOCH)
            .mandatoryExtension("loc_")
            .baseExtension("bloc_", BaseExtensionMode.DEFAULT)
            .build();

    assertThat(violations(pack, notDeclared))
        .extracting(SenmlViolation::getCode)
        .containsExactly(SenmlResolution.UNKNOWN_MANDATORY_EXTENSION);
    SenmlPack resolved = pack.resolve(declared);
    assertThat(resolved.getLast().getExtensions().get("loc_"))
        .isEqualTo(SenmlExtension.of("loc_", "hall"));
    assertThat(resolved.resolve(declared)).isSameAs(resolved);
  }

  @Test
  void givenOwnExtensionBeforeBaseOne_whenResolving_thenKeepsOwnPosition() {
    SenmlPack pack =
        SenmlPack.of(record("a", SenmlExtension.of("x", 1), SenmlExtension.of("loc", "own")));

    SenmlExtensions resolved =
        pack.resolve(options("bloc", BaseExtensionMode.DEFAULT)).getFirst().getExtensions();

    assertThat(resolved.labels()).containsExactly("x", "loc");
  }

  @Test
  void givenNoBaseExtensions_whenResolvingWithModes_thenKeepsExtensions() {
    SenmlExtension extension = SenmlExtension.of("x", 1);
    SenmlPack pack = SenmlPack.of(record("a", extension));

    assertThat(pack.resolve(options("bloc", BaseExtensionMode.DEFAULT)).getFirst().getExtensions())
        .containsExactly(extension);
    assertThatThrownBy(() -> violations(pack, options("bloc", BaseExtensionMode.DEFAULT)))
        .isInstanceOf(AssertionError.class);
  }
}
