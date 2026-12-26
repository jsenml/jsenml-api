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

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Spliterator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SenmlExtensionsTest {

  @Test
  void givenValuesOfEachType_whenBuilding_thenExposesThem() {
    SenmlExtensions extensions =
        SenmlExtensions.builder()
            .put("foo", "bar")
            .put("accuracy", 0.1)
            .put("ok", true)
            .put("raw", DataValue.wrap(new byte[] {1, 2, 3}))
            .build();

    assertThat(extensions.get("foo")).isEqualTo(SenmlExtension.from("foo", "bar"));
    assertThat(extensions.get("accuracy")).isEqualTo(SenmlExtension.from("accuracy", 0.1));
    assertThat(extensions.get("ok")).isEqualTo(SenmlExtension.from("ok", true));
    assertThat(extensions.get("raw"))
        .isEqualTo(SenmlExtension.from("raw", DataValue.wrap(new byte[] {1, 2, 3})));
    assertThat(extensions.names()).containsExactly("foo", "accuracy", "ok", "raw");
    assertThat(extensions.size()).isEqualTo(4);
    assertThat(extensions.contains("ok")).isTrue();
    assertThat(extensions.contains("missing")).isFalse();
  }

  @Test
  void givenMissingExtension_whenGettingIt_thenReturnsNull() {
    SenmlExtensions extensions = SenmlExtensions.builder().put("foo", "bar").build();

    assertThat(extensions.get("missing")).isNull();
  }

  @Test
  void givenDataValue_whenBuildingAndReading_thenReturnsTheSameInstance() {
    DataValue input = DataValue.wrap(new byte[] {1, 2, 3});
    SenmlExtensions extensions = SenmlExtensions.builder().put("raw", input).build();

    assertThat(extensions.get("raw")).extracting(SenmlExtension::getValue).isSameAs(input);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"n", "v", "bn", "bver", "vd", "ut", "", "-foo", "_foo", "a b", "a/b", "żółć"})
  void givenInvalidName_whenPutting_thenThrows(String name) {
    assertThat(SenmlExtension.isValidName(name)).isFalse();
    assertThatThrownBy(() -> SenmlExtensions.builder().put(name, "x"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @ParameterizedTest
  @ValueSource(strings = {"foo", "foo_", "bfoo", "a-b_c:d.e", "0", "X1"})
  void givenValidName_whenPutting_thenAccepts(String name) {
    assertThat(SenmlExtension.isValidName(name)).isTrue();
    assertThat(SenmlExtensions.builder().put(name, "x").build().contains(name)).isTrue();
  }

  @ParameterizedTest
  @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
  void givenNonFiniteNumber_whenPutting_thenThrows(double number) {
    assertThatThrownBy(() -> SenmlExtensions.builder().put("foo", number))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void givenSameExtensionsInOtherOrder_whenComparing_thenEqualAndSameHashCode() {
    SenmlExtensions a =
        SenmlExtensions.builder()
            .put("x", 1.0)
            .put("raw", DataValue.wrap(new byte[] {1, 2}))
            .build();
    SenmlExtensions b =
        SenmlExtensions.builder()
            .put("raw", DataValue.wrap(new byte[] {1, 2}))
            .put("x", 1.0)
            .build();

    assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
    assertThat(a).isNotEqualTo(a.toBuilder().put("raw", DataValue.wrap(new byte[] {1, 3})).build());
    assertThat(a).isNotEqualTo(a.toBuilder().remove("x").build());
    assertThat(a).isNotEqualTo(null);
    assertThat(a).isNotEqualTo("x");
  }

  @Test
  void givenExtensions_whenToBuilderAndModifying_thenOriginalIsUnchanged() {
    SenmlExtensions original = SenmlExtensions.builder().put("foo", "bar").build();

    SenmlExtensions modified = original.toBuilder().put("foo", "baz").put("ok", false).build();

    assertThat(original.get("foo")).isEqualTo(SenmlExtension.from("foo", "bar"));
    assertThat(modified.get("foo")).isEqualTo(SenmlExtension.from("foo", "baz"));
    assertThat(modified.names()).containsExactly("foo", "ok");
  }

  @Test
  void givenNoExtensions_whenBuilding_thenReturnsEmptySingleton() {
    assertThat(SenmlExtensions.builder().build()).isSameAs(SenmlExtensions.empty());
    assertThat(SenmlExtensions.empty().isEmpty()).isTrue();
    assertThat(SenmlExtensions.empty().names()).isEmpty();
  }

  @Test
  void givenExtensions_whenCallingNamesTwice_thenReturnsSameSetWithoutWrapping() {
    SenmlExtensions extensions = SenmlExtensions.builder().put("foo", "bar").build();

    assertThat(extensions.names()).isSameAs(extensions.names());
    assertThat(SenmlExtensions.empty().names()).isSameAs(SenmlExtensions.empty().names());
  }

  @Test
  void givenEmptyExtensions_whenModifyingNames_thenThrows() {
    assertThatThrownBy(() -> SenmlExtensions.empty().names().add("x"))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void givenExtensions_whenRemovingFromNames_thenThrows() {
    SenmlExtensions extensions = SenmlExtensions.builder().put("foo", "bar").build();

    assertThatThrownBy(() -> extensions.names().remove("foo"))
        .isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(() -> extensions.names().iterator().remove())
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void givenExtensions_whenModifyingNames_thenThrows() {
    SenmlExtensions extensions = SenmlExtensions.builder().put("foo", "bar").build();

    assertThatThrownBy(() -> extensions.names().add("x"))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void givenExtensions_whenToString_thenListsThemWithoutBytesOfData() {
    SenmlExtensions extensions =
        SenmlExtensions.builder()
            .put("foo", "bar")
            .put("accuracy", 0.1)
            .put("raw", DataValue.wrap(new byte[] {(byte) 0xfb, (byte) 0xff}))
            .build();

    assertThat(extensions)
        .hasToString("SenmlExtensions[foo=bar, accuracy=0.1, raw=DataValue[size=2]]");
  }

  @Test
  void givenBuilder_whenToString_thenListsCurrentStateLikeExtensions() {
    SenmlExtensions.Builder builder =
        SenmlExtensions.builder()
            .put("foo", "bar")
            .put("raw", DataValue.wrap(new byte[] {1, 2, 3}));

    assertThat(builder).hasToString("SenmlExtensions.Builder[foo=bar, raw=DataValue[size=3]]");
    assertThat(SenmlExtensions.builder()).hasToString("SenmlExtensions.Builder[]");
  }

  @Test
  void givenOtherNumericTypes_whenPutting_thenConvertsToDouble() {
    SenmlExtensions extensions =
        SenmlExtensions.builder()
            .put("xs", (short) 1)
            .put("xi", 2)
            .put("xl", 3L)
            .put("xf", 0.1f)
            .build();

    assertThat(extensions.get("xs")).isEqualTo(SenmlExtension.from("xs", 1.0));
    assertThat(extensions.get("xi")).isEqualTo(SenmlExtension.from("xi", 2.0));
    assertThat(extensions.get("xl")).isEqualTo(SenmlExtension.from("xl", 3.0));
    assertThat(extensions.get("xf")).isEqualTo(SenmlExtension.from("xf", 0.1));
  }

  @Test
  void givenExtension_whenPutting_thenReplacesPreviousValueOfSameName() {
    SenmlExtensions extensions =
        SenmlExtensions.builder()
            .put("foo", "bar")
            .put(SenmlExtension.from("foo", 1))
            .put(SenmlExtension.from("baz", true))
            .build();

    assertThat(extensions.names()).containsExactly("foo", "baz");
    assertThat(extensions.get("foo")).isEqualTo(SenmlExtension.from("foo", 1.0));
    assertThat(extensions.get("baz")).isEqualTo(SenmlExtension.from("baz", true));
  }

  @Test
  @SuppressWarnings("NullAway")
  void givenNullExtension_whenPutting_thenThrows() {
    assertThatThrownBy(() -> SenmlExtensions.builder().put((SenmlExtension) null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void givenExtensions_whenIterating_thenReturnsThemInInsertionOrder() {
    SenmlExtensions extensions =
        SenmlExtensions.builder().put("foo", "bar").put("accuracy", 0.1).put("ok", true).build();

    List<SenmlExtension> iterated = new ArrayList<>();
    for (SenmlExtension extension : extensions) {
      iterated.add(extension);
    }

    assertThat(iterated)
        .containsExactly(
            SenmlExtension.from("foo", "bar"),
            SenmlExtension.from("accuracy", 0.1),
            SenmlExtension.from("ok", true));
  }

  @Test
  void givenEmptyExtensions_whenIterating_thenHasNoElements() {
    assertThat(SenmlExtensions.empty().iterator().hasNext()).isFalse();
  }

  @Test
  void givenExtensions_whenRemovingThroughIterator_thenThrows() {
    SenmlExtensions extensions = SenmlExtensions.builder().put("foo", "bar").build();
    Iterator<SenmlExtension> iterator = extensions.iterator();
    iterator.next();

    assertThatThrownBy(iterator::remove).isInstanceOf(UnsupportedOperationException.class);
    assertThat(extensions.contains("foo")).isTrue();
  }

  @Test
  void givenExtensions_whenStreaming_thenReturnsThemInInsertionOrder() {
    SenmlExtensions extensions =
        SenmlExtensions.builder().put("foo", "bar").put("accuracy", 0.1).put("ok", true).build();

    assertThat(extensions.stream().map(SenmlExtension::getName))
        .containsExactly("foo", "accuracy", "ok");
    assertThat(extensions.stream().map(SenmlExtension::getValue)).containsExactly("bar", 0.1, true);
  }

  @Test
  void givenEmptyExtensions_whenStreaming_thenIsEmpty() {
    assertThat(SenmlExtensions.empty().stream()).isEmpty();
  }

  @Test
  void givenExtensions_whenConvertingToList_thenReturnsThemInInsertionOrder() {
    SenmlExtensions extensions =
        SenmlExtensions.builder().put("foo", "bar").put("accuracy", 0.1).put("ok", true).build();

    assertThat(extensions.toList())
        .containsExactly(
            SenmlExtension.from("foo", "bar"),
            SenmlExtension.from("accuracy", 0.1),
            SenmlExtension.from("ok", true));
  }

  @Test
  void givenEmptyExtensions_whenConvertingToList_thenIsEmpty() {
    assertThat(SenmlExtensions.empty().toList()).isEmpty();
  }

  @Test
  void givenExtensions_whenModifyingList_thenThrows() {
    List<SenmlExtension> list = SenmlExtensions.builder().put("foo", "bar").build().toList();
    SenmlExtension extension = SenmlExtension.from("baz", 1);

    assertThatThrownBy(() -> list.add(extension)).isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(() -> list.remove(0)).isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void givenExtensions_whenGettingSpliterator_thenReportsSizedDistinctImmutableNonNull() {
    Spliterator<SenmlExtension> spliterator =
        SenmlExtensions.builder().put("foo", "bar").put("ok", true).build().spliterator();

    assertThat(spliterator.estimateSize()).isEqualTo(2);
    assertThat(spliterator.getExactSizeIfKnown()).isEqualTo(2);
    assertThat(
            spliterator.hasCharacteristics(
                Spliterator.DISTINCT
                    | Spliterator.SIZED
                    | Spliterator.SUBSIZED
                    | Spliterator.IMMUTABLE
                    | Spliterator.NONNULL))
        .isTrue();
  }

  @Test
  void givenEmptyExtensions_whenGettingSpliterator_thenHasNoElements() {
    assertThat(SenmlExtensions.empty().spliterator().tryAdvance(extension -> {})).isFalse();
  }

  @Test
  void givenExtensions_whenStreaming_thenStreamIsSequential() {
    assertThat(SenmlExtensions.builder().put("foo", "bar").build().stream().isParallel()).isFalse();
  }
}
