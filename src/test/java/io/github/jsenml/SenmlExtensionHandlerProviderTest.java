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
import org.junit.jupiter.api.Test;

class SenmlExtensionHandlerProviderTest {

  private static final SenmlResolveOptions AT_EPOCH =
      SenmlResolveOptions.builder().now(Instant.EPOCH).build();

  private static final SenmlResolveOptions WITH_PROVIDERS = withProviders().build();

  private static SenmlResolveOptions.Builder withProviders() {
    return SenmlResolveOptions.builder()
        .now(Instant.EPOCH)
        .baseExtension("btag", BaseExtensionMode.PROVIDER)
        .baseExtension("btag_", BaseExtensionMode.PROVIDER)
        .baseExtension("bwrong", BaseExtensionMode.PROVIDER)
        .baseExtension("bnone", BaseExtensionMode.PROVIDER)
        .baseExtension("bnone_", BaseExtensionMode.PROVIDER);
  }

  private static SenmlRecord record(String name, SenmlExtension... extensions) {
    SenmlRecord.Builder builder = SenmlRecord.builder().name(name).value(1);
    for (SenmlExtension extension : extensions) {
      builder.extension(extension);
    }
    return builder.build();
  }

  @Test
  void givenBaseExtension_whenResolving_thenAppliesToFollowingRecordsUntilOverridden() {
    SenmlPack pack =
        SenmlPack.of(
            record("a"),
            record("b", SenmlExtension.of("btag", "one")),
            record("c"),
            record("d", SenmlExtension.of("btag", "two")),
            record("e"));

    SenmlPack resolved = pack.resolve(WITH_PROVIDERS);

    assertThat(resolved.getRecords())
        .extracting(r -> r.getExtensions().get("tag"))
        .containsExactly(
            null,
            SenmlExtension.of("tag", "one"),
            SenmlExtension.of("tag", "one"),
            SenmlExtension.of("tag", "two"),
            SenmlExtension.of("tag", "two"));
    assertThat(resolved.isResolved()).isTrue();
  }

  @Test
  void givenBaseExtension_whenResolvingTwice_thenStartsFromScratch() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("btag", "one")), record("b"));
    SenmlPack other = SenmlPack.of(record("c"), record("d"));

    pack.resolve(WITH_PROVIDERS);

    assertThat(other.resolve(WITH_PROVIDERS).getFirst().getExtensions()).isEmpty();
    assertThat(pack.resolve(WITH_PROVIDERS)).isEqualTo(pack.resolve(WITH_PROVIDERS));
  }

  @Test
  void givenRegularExtensionWithLabelOfHandlerOutput_whenResolving_thenHandlerOutputWins() {
    SenmlPack pack =
        SenmlPack.of(
            record("a", SenmlExtension.of("tag", "own"), SenmlExtension.of("btag", "base")));

    assertThat(pack.resolve(WITH_PROVIDERS).getFirst().getExtensions().get("tag"))
        .isEqualTo(SenmlExtension.of("tag", "base"));
  }

  @Test
  void givenPackWithoutBaseExtensions_whenResolving_thenDoesNotLoadHandlers() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("x", 1)), record("b"));
    int before = TagExtensionHandlerProvider.INSTANCES.get();

    pack.resolve(WITH_PROVIDERS);

    assertThat(TagExtensionHandlerProvider.INSTANCES.get()).isEqualTo(before);
  }

  @Test
  void givenPackWithBaseExtension_whenResolving_thenLoadsHandlers() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("btag", "x")));
    int before = TagExtensionHandlerProvider.INSTANCES.get();

    pack.resolve(WITH_PROVIDERS);

    assertThat(TagExtensionHandlerProvider.INSTANCES.get()).isGreaterThan(before);
  }

  @Test
  void givenHandlerReturningOtherLabel_whenResolving_thenThrows() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("bwrong", 1)));

    assertThatThrownBy(() -> pack.resolve(WITH_PROVIDERS))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("ReturningBaseExtensionHandlerProvider")
        .hasMessageContaining("'other'")
        .hasMessageContaining("'wrong'");
  }

  @Test
  void givenMandatoryBaseExtensionOfHandler_whenResolving_thenStillNeedsToBeDeclared() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("btag_", "x")));

    assertThatThrownBy(() -> pack.resolve(WITH_PROVIDERS))
        .isInstanceOfSatisfying(
            SenmlViolationException.class,
            e ->
                assertThat(e.getViolations())
                    .extracting(SenmlViolation::getCode)
                    .containsExactly(SenmlResolution.UNKNOWN_MANDATORY_EXTENSION));
    SenmlResolveOptions declared = withProviders().mandatoryExtension("tag_").build();
    assertThat(pack.resolve(declared).getFirst().getExtensions().get("tag_"))
        .isEqualTo(SenmlExtension.of("tag_", "x"));
  }

  @Test
  void givenResolvedPackWithMandatoryHandlerOutput_whenResolvingAgain_thenAcceptsIt() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("btag_", "x")), record("b"));
    SenmlResolveOptions options = withProviders().mandatoryExtension("tag_").build();

    SenmlPack resolved = pack.resolve(options);

    assertThat(resolved.getLast().getExtensions().get("tag_"))
        .isEqualTo(SenmlExtension.of("tag_", "x"));
    assertThat(resolved.resolve(options)).isSameAs(resolved);
  }

  @Test
  void givenUnderstoodMandatoryBaseExtensionWithoutMode_whenResolving_thenAppliesIt() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("bfoo_", 1)), record("b"));
    SenmlResolveOptions options = withProviders().mandatoryExtension("foo_").build();

    SenmlPack resolved = pack.resolve(options);

    assertThat(resolved.get(0).getExtensions()).containsExactly(SenmlExtension.of("foo_", 1));
    assertThat(resolved.get(1).getExtensions()).containsExactly(SenmlExtension.of("foo_", 1));
  }

  @Test
  void givenUnderstoodMandatoryBaseExtensionNoProviderSupports_whenResolving_thenReportsIt() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("bnone_", 1)), record("b"));
    SenmlResolveOptions options = withProviders().mandatoryExtension("none_").build();

    assertThatThrownBy(() -> pack.resolve(options))
        .isInstanceOfSatisfying(
            SenmlViolationException.class,
            e ->
                assertThat(e.getViolations())
                    .containsExactly(
                        SenmlViolation.from(
                            0,
                            SenmlResolution.UNSUPPORTED_MANDATORY_EXTENSION,
                            SenmlResolution.UNSUPPORTED_MANDATORY_EXTENSION_TEMPLATE + "bnone_")));
  }

  @Test
  void givenNotUnderstoodMandatoryBaseExtension_whenResolving_thenReportsOnlyUnknown() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("bfoo_", 1)));

    assertThatThrownBy(() -> pack.resolve(AT_EPOCH))
        .isInstanceOfSatisfying(
            SenmlViolationException.class,
            e ->
                assertThat(e.getViolations())
                    .extracting(SenmlViolation::getCode)
                    .containsExactly(SenmlResolution.UNKNOWN_MANDATORY_EXTENSION));
  }

  @Test
  void givenMandatoryRegularExtensionWithoutProvider_whenResolving_thenKeepsIt() {
    SenmlExtension extension = SenmlExtension.of("foo_", 1);
    SenmlPack pack = SenmlPack.of(record("a", extension));
    SenmlResolveOptions options = withProviders().mandatoryExtension("foo_").build();

    assertThat(pack.resolve(options).getFirst().getExtensions()).containsExactly(extension);
  }

  @Test
  void givenNonMandatoryBaseExtensionWithoutMode_whenResolving_thenAppliesIt() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("bfoo", 1)));

    assertThat(pack.resolve(AT_EPOCH).getFirst().getExtensions())
        .containsExactly(SenmlExtension.of("foo", 1));
  }

  @Test
  void givenUnsupportedMandatoryBaseExtensionInLaterRecord_whenResolving_thenReportsItsIndex() {
    SenmlPack pack =
        SenmlPack.of(record("a"), record("b"), record("c", SenmlExtension.of("bnone_", 1)));
    SenmlResolveOptions options = withProviders().mandatoryExtension("none_").build();

    assertThatThrownBy(() -> pack.resolve(options))
        .isInstanceOfSatisfying(
            SenmlViolationException.class,
            e ->
                assertThat(e.getViolations())
                    .extracting(SenmlViolation::getRecordIndex)
                    .containsExactly(2));
  }

  @Test
  void givenProviderSupportingLabelWithoutMode_whenResolving_thenDoesNotAskProvider() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("btag", "x")), record("b"));
    int before = TagExtensionHandlerProvider.INSTANCES.get();

    SenmlPack resolved = pack.resolve(AT_EPOCH);

    assertThat(resolved.get(1).getExtensions()).containsExactly(SenmlExtension.of("tag", "x"));
    assertThat(TagExtensionHandlerProvider.INSTANCES.get()).isEqualTo(before);
  }

  @Test
  void givenModeOtherThanProvider_whenResolving_thenDoesNotAskProvider() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("btag", "x")), record("b"));
    SenmlResolveOptions options =
        SenmlResolveOptions.builder()
            .now(Instant.EPOCH)
            .baseExtension("btag", BaseExtensionMode.DEFAULT)
            .build();
    int before = TagExtensionHandlerProvider.INSTANCES.get();

    SenmlPack resolved = pack.resolve(options);

    assertThat(resolved.get(1).getExtensions().get("tag")).isEqualTo(SenmlExtension.of("tag", "x"));
    assertThat(TagExtensionHandlerProvider.INSTANCES.get()).isEqualTo(before);
  }

  @Test
  void givenProviderAsDefaultMode_whenResolvingBaseExtensionWithoutMode_thenAsksProvider() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("btag", "x")), record("b"));
    SenmlResolveOptions options =
        SenmlResolveOptions.builder()
            .now(Instant.EPOCH)
            .defaultBaseExtensionMode(BaseExtensionMode.PROVIDER)
            .build();

    SenmlPack resolved = pack.resolve(options);

    assertThat(resolved.get(1).getExtensions()).containsExactly(SenmlExtension.of("tag", "x"));
  }

  @Test
  void givenProviderAsDefaultMode_whenNoProviderSupportsLabel_thenDropsIt() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("bother", 1)), record("b"));
    SenmlResolveOptions options =
        SenmlResolveOptions.builder()
            .now(Instant.EPOCH)
            .defaultBaseExtensionMode(BaseExtensionMode.PROVIDER)
            .build();

    SenmlPack resolved = pack.resolve(options);

    assertThat(resolved.get(0).getExtensions()).isEmpty();
    assertThat(resolved.get(1).getExtensions()).isEmpty();
  }

  @Test
  void givenProviderAsDefaultMode_whenBaseExtensionCannotBeRegular_thenDoesNotAskProvider() {
    SenmlPack pack =
        SenmlPack.of(record("a", SenmlExtension.of("btag", "x"), SenmlExtension.of("bbar", 1)));
    SenmlResolveOptions options =
        SenmlResolveOptions.builder()
            .now(Instant.EPOCH)
            .defaultBaseExtensionMode(BaseExtensionMode.PROVIDER)
            .build();

    assertThat(pack.resolve(options).getFirst().getExtensions())
        .containsExactly(SenmlExtension.of("tag", "x"));
  }

  @Test
  void givenProviderModeNoProviderSupports_whenResolving_thenDropsIt() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("bnone", 1)), record("b"));

    SenmlPack resolved = pack.resolve(WITH_PROVIDERS);

    assertThat(resolved.get(0).getExtensions()).isEmpty();
    assertThat(resolved.get(1).getExtensions()).isEmpty();
  }

  @Test
  void givenUnderstoodMandatoryProviderModeNoProviderSupports_whenResolving_thenReportsIt() {
    SenmlPack pack = SenmlPack.of(record("a", SenmlExtension.of("bnone_", 1)));
    SenmlResolveOptions options = withProviders().mandatoryExtension("none_").build();

    assertThatThrownBy(() -> pack.resolve(options))
        .isInstanceOfSatisfying(
            SenmlViolationException.class,
            e ->
                assertThat(e.getViolations())
                    .extracting(SenmlViolation::getCode)
                    .containsExactly(SenmlResolution.UNSUPPORTED_MANDATORY_EXTENSION));
  }

  @Test
  void givenHandler_whenResolving_thenGetsExtensionOfRecordWithTheLabel() {
    SenmlExtension own = SenmlExtension.of("tag", "own");
    SenmlPack pack =
        SenmlPack.of(
            record("a", SenmlExtension.of("x", 1), own, SenmlExtension.of("btag", "base")));

    pack.resolve(WITH_PROVIDERS);

    assertThat(TagExtensionHandlerProvider.LAST_EXTENSION.get()).isEqualTo(own);
  }

  @Test
  void givenSeveralBaseExtensionsOfProvider_whenResolving_thenEachHasItsOwnHandler() {
    SenmlPack pack =
        SenmlPack.of(
            record("a", SenmlExtension.of("btag1", "one"), SenmlExtension.of("btag2", "two")),
            record("b", SenmlExtension.of("btag1", "three")),
            record("c"));
    SenmlResolveOptions options =
        SenmlResolveOptions.builder()
            .now(Instant.EPOCH)
            .baseExtension("btag1", BaseExtensionMode.PROVIDER)
            .baseExtension("btag2", BaseExtensionMode.PROVIDER)
            .build();

    SenmlPack resolved = pack.resolve(options);

    assertThat(resolved.getLast().getExtensions())
        .containsExactly(SenmlExtension.of("tag1", "three"), SenmlExtension.of("tag2", "two"));
  }
}
