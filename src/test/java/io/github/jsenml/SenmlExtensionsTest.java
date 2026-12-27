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
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class SenmlExtensionsTest {

  private static final SenmlExtension A = SenmlExtension.of("a", 1);
  private static final SenmlExtension B = SenmlExtension.of("d", "two");
  private static final SenmlExtension C = SenmlExtension.of("c", true);

  @Test
  void givenNoExtensions_whenBuilding_thenReturnsSharedEmpty() {
    SenmlExtensions extensions = SenmlExtensions.builder().build();

    assertThat(extensions).isSameAs(SenmlExtensions.empty());
    assertThat(extensions.isEmpty()).isTrue();
    assertThat(extensions.size()).isZero();
    assertThat(extensions.labels()).isEmpty();
    assertThat(extensions).isEmpty();
  }

  @Test
  void givenExtensions_whenBuilding_thenKeepsOrderAndLooksUpByLabel() {
    SenmlExtensions extensions = SenmlExtensions.builder().add(B).add(A).add(C).build();

    assertThat(extensions.size()).isEqualTo(3);
    assertThat(extensions.labels()).containsExactly("d", "a", "c");
    assertThat(extensions).containsExactly(B, A, C);
    assertThat(extensions.get("a")).isEqualTo(A);
    assertThat(extensions.contains("c")).isTrue();
    assertThat(extensions.asMap()).containsEntry("d", B).hasSize(3);
  }

  @Test
  void givenUnknownLabel_whenLookingUp_thenReturnsNull() {
    SenmlExtensions extensions = SenmlExtensions.builder().add(A).build();

    assertThat(extensions.get("x")).isNull();
    assertThat(extensions.contains("x")).isFalse();
  }

  @Test
  void givenSameLabelAddedAgain_whenBuilding_thenReplacesInPlace() {
    SenmlExtension replacement = SenmlExtension.of("a", 99);

    SenmlExtensions extensions = SenmlExtensions.builder().add(A).add(B).add(replacement).build();

    assertThat(extensions).containsExactly(replacement, B);
  }

  @Test
  void givenAddAll_whenBuilding_thenAddsInIterationOrder() {
    SenmlExtensions extensions = SenmlExtensions.builder().addAll(Arrays.asList(C, A)).build();

    assertThat(extensions).containsExactly(C, A);
  }

  @Test
  @SuppressWarnings("NullAway")
  void givenNullExtension_whenAdding_thenThrows() {
    SenmlExtensions.Builder builder = SenmlExtensions.builder();

    assertThatThrownBy(() -> builder.add(null)).isInstanceOf(NullPointerException.class);
  }

  @Test
  void givenNullAmongExtensions_whenAddingAll_thenThrowsAndKeepsEarlierOnes() {
    SenmlExtensions.Builder builder = SenmlExtensions.builder();
    List<SenmlExtension> list = new ArrayList<>(Arrays.asList(A, null, B));

    assertThatThrownBy(() -> builder.addAll(list)).isInstanceOf(NullPointerException.class);
    assertThat(builder.build()).containsExactly(A);
  }

  @Test
  void givenRemove_whenBuilding_thenDropsExtension() {
    SenmlExtensions extensions =
        SenmlExtensions.builder().add(A).add(B).remove("a").remove("missing").build();

    assertThat(extensions).containsExactly(B);
  }

  @Test
  void givenExtensions_whenDerivingBuilder_thenCopiesAndDoesNotAffectOriginal() {
    SenmlExtensions original = SenmlExtensions.builder().add(A).build();

    SenmlExtensions derived = original.toBuilder().add(B).build();

    assertThat(original).containsExactly(A);
    assertThat(derived).containsExactly(A, B);
  }

  @Test
  void givenBuilder_whenChangingAfterBuild_thenBuiltExtensionsUnchanged() {
    SenmlExtensions.Builder builder = SenmlExtensions.builder().add(A);
    SenmlExtensions built = builder.build();

    builder.add(B);

    assertThat(built).containsExactly(A);
  }

  @Test
  void givenExtensions_whenModifyingViews_thenThrows() {
    SenmlExtensions extensions = SenmlExtensions.builder().add(A).build();

    assertThatThrownBy(() -> extensions.asMap().put("x", B))
        .isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(() -> extensions.labels().clear())
        .isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(
            () -> {
              var iterator = extensions.iterator();
              iterator.next();
              iterator.remove();
            })
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void givenSameExtensions_whenComparing_thenEqual() {
    SenmlExtensions first = SenmlExtensions.builder().add(A).add(B).build();
    SenmlExtensions second = SenmlExtensions.builder().add(A).add(B).build();

    assertThat(first).isEqualTo(second).hasSameHashCodeAs(second);
  }

  @Test
  void givenDifferentExtensions_whenComparing_thenNotEqual() {
    SenmlExtensions extensions = SenmlExtensions.builder().add(A).build();

    assertThat(extensions).isNotEqualTo(SenmlExtensions.builder().add(B).build());
    assertThat(extensions).isNotEqualTo(SenmlExtensions.empty());
    assertThat(extensions).isNotEqualTo("a");
  }

  @Test
  void givenExtensions_whenToString_thenListsThem() {
    assertThat(SenmlExtensions.builder().add(A).add(B).build())
        .hasToString("SenmlExtensions[SenmlExtension[a=1.0], SenmlExtension[d=two]]");
    assertThat(SenmlExtensions.builder().add(A))
        .hasToString("SenmlExtensions.Builder[SenmlExtension[a=1.0]]");
    assertThat(SenmlExtensions.empty()).hasToString("SenmlExtensions[]");
  }
}
