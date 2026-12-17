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

import static io.github.jsenml.Immutables.copyOf;
import static io.github.jsenml.Immutables.listOf;
import static io.github.jsenml.Immutables.unmodifiable;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class ImmutablesTest {

  @Test
  void givenNoElements_whenListingThem_thenReturnsEmptyList() {
    assertThat(Immutables.<String>listOf()).isEmpty();
  }

  @Test
  void givenElements_whenListingThem_thenKeepsTheirOrder() {
    assertThat(listOf("b", "a", "c")).containsExactly("b", "a", "c");
  }

  @Test
  @SuppressWarnings("NullAway")
  void givenNullElement_whenListingThem_thenThrowsNullPointerException() {
    assertThatThrownBy(() -> listOf("a", null)).isInstanceOf(NullPointerException.class);
  }

  @Test
  void givenListedElements_whenModifyingTheList_thenThrowsUnsupportedOperationException() {
    List<String> list = listOf("a", "b");

    assertThatThrownBy(() -> list.add("c")).isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(() -> list.set(0, "c")).isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(() -> list.remove(0)).isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(list::clear).isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void givenListedArray_whenChangingTheArray_thenListDoesNotChange() {
    String[] elements = {"a", "b"};
    List<String> list = listOf(elements);

    elements[0] = "changed";

    assertThat(list).containsExactly("a", "b");
  }

  @Test
  void givenEmptyCollection_whenCopyingIt_thenReturnsEmptyList() {
    assertThat(copyOf(new ArrayList<String>())).isEmpty();
  }

  @Test
  void givenCollection_whenCopyingIt_thenKeepsOrderAndElements() {
    assertThat(copyOf(Arrays.asList("b", "a", "c"))).containsExactly("b", "a", "c");
  }

  @Test
  void givenCollectionOfSubtype_whenCopyingIt_thenReturnsListOfSupertype() {
    List<CharSequence> copy = copyOf(Collections.singletonList("a"));

    assertThat(copy).containsExactly("a");
  }

  @Test
  void givenNullElement_whenCopyingCollection_thenThrowsNullPointerException() {
    assertThatThrownBy(() -> copyOf(Arrays.asList("a", null)))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void givenCopiedList_whenModifyingTheCopy_thenThrowsUnsupportedOperationException() {
    List<String> copy = copyOf(new ArrayList<>(Arrays.asList("a", "b")));

    assertThatThrownBy(() -> copy.add("c")).isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(() -> copy.set(0, "c")).isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(() -> copy.remove(0)).isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(copy::clear).isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void givenCopiedList_whenChangingTheSource_thenCopyDoesNotChange() {
    List<String> source = new ArrayList<>(Arrays.asList("a", "b"));
    List<String> copy = copyOf(source);

    source.set(0, "changed");
    source.add("c");

    assertThat(copy).containsExactly("a", "b");
  }

  @Test
  void givenUpToTenElements_whenListingThem_thenKeepsTheirOrder() {
    assertThat(listOf("1", "2")).containsExactlyElementsOf(range(2));
    assertThat(listOf("1", "2", "3")).containsExactlyElementsOf(range(3));
    assertThat(listOf("1", "2", "3", "4")).containsExactlyElementsOf(range(4));
    assertThat(listOf("1", "2", "3", "4", "5")).containsExactlyElementsOf(range(5));
    assertThat(listOf("1", "2", "3", "4", "5", "6")).containsExactlyElementsOf(range(6));
    assertThat(listOf("1", "2", "3", "4", "5", "6", "7")).containsExactlyElementsOf(range(7));
    assertThat(listOf("1", "2", "3", "4", "5", "6", "7", "8")).containsExactlyElementsOf(range(8));
    assertThat(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9"))
        .containsExactlyElementsOf(range(9));
    assertThat(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "10"))
        .containsExactlyElementsOf(range(10));
  }

  @Test
  @SuppressWarnings("NullAway")
  void givenNullAmongUpToTenElements_whenListingThem_thenThrowsNullPointerException() {
    assertThatThrownBy(() -> listOf("x", null)).isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> listOf("x", "x", null)).isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> listOf("x", "x", "x", null)).isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> listOf("x", "x", "x", "x", null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> listOf("x", "x", "x", "x", "x", null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> listOf("x", "x", "x", "x", "x", "x", null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> listOf("x", "x", "x", "x", "x", "x", "x", null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> listOf("x", "x", "x", "x", "x", "x", "x", "x", null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> listOf("x", "x", "x", "x", "x", "x", "x", "x", "x", null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void givenFewElements_whenModifyingTheList_thenThrowsUnsupportedOperationException() {
    List<String> list = listOf("a", "b", "c");

    assertThatThrownBy(() -> list.add("d")).isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(() -> list.set(0, "d")).isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void givenList_whenWrappingIt_thenListIsNotCopiedAndCannotBeModifiedThroughTheView() {
    List<String> source = new ArrayList<>(Arrays.asList("a", "b"));

    List<String> view = unmodifiable(source);
    source.add("c");

    assertThat(view).containsExactly("a", "b", "c");
    assertThatThrownBy(() -> view.add("d")).isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(() -> view.set(0, "d")).isInstanceOf(UnsupportedOperationException.class);
  }

  private static List<String> range(int size) {
    List<String> result = new ArrayList<>();
    for (int i = 1; i <= size; i++) {
      result.add(String.valueOf(i));
    }
    return result;
  }
}
