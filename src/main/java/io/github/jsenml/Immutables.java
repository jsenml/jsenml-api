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

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Factories of unmodifiable lists that reject {@code null} elements, so that collections held by
 * the model can neither be changed through the list nor contain {@code null}.
 */
final class Immutables {

  /**
   * Returns an unmodifiable list of given element.
   *
   * @param <T> element type
   * @param e1 the only element of the list
   * @return list of one element
   * @throws NullPointerException if the element is {@code null}
   */
  static <T> List<T> listOf(T e1) {
    Objects.requireNonNull(e1);
    List<T> copy = new ArrayList<>(1);
    copy.add(e1);
    return Collections.unmodifiableList(copy);
  }

  /**
   * Returns an unmodifiable list of given two elements, in order.
   *
   * @param <T> element type
   * @param e1 element 1
   * @param e2 element 2
   * @return list of the elements
   * @throws NullPointerException if any element is {@code null}
   */
  static <T> List<T> listOf(T e1, T e2) {
    Objects.requireNonNull(e1);
    Objects.requireNonNull(e2);
    List<T> copy = new ArrayList<>(2);
    copy.add(e1);
    copy.add(e2);
    return Collections.unmodifiableList(copy);
  }

  /**
   * Returns an unmodifiable list of given three elements, in order.
   *
   * @param <T> element type
   * @param e1 element 1
   * @param e2 element 2
   * @param e3 element 3
   * @return list of the elements
   * @throws NullPointerException if any element is {@code null}
   */
  static <T> List<T> listOf(T e1, T e2, T e3) {
    Objects.requireNonNull(e1);
    Objects.requireNonNull(e2);
    Objects.requireNonNull(e3);
    List<T> copy = new ArrayList<>(3);
    copy.add(e1);
    copy.add(e2);
    copy.add(e3);
    return Collections.unmodifiableList(copy);
  }

  /**
   * Returns an unmodifiable list of given four elements, in order.
   *
   * @param <T> element type
   * @param e1 element 1
   * @param e2 element 2
   * @param e3 element 3
   * @param e4 element 4
   * @return list of the elements
   * @throws NullPointerException if any element is {@code null}
   */
  static <T> List<T> listOf(T e1, T e2, T e3, T e4) {
    Objects.requireNonNull(e1);
    Objects.requireNonNull(e2);
    Objects.requireNonNull(e3);
    Objects.requireNonNull(e4);
    List<T> copy = new ArrayList<>(4);
    copy.add(e1);
    copy.add(e2);
    copy.add(e3);
    copy.add(e4);
    return Collections.unmodifiableList(copy);
  }

  /**
   * Returns an unmodifiable list of given five elements, in order.
   *
   * @param <T> element type
   * @param e1 element 1
   * @param e2 element 2
   * @param e3 element 3
   * @param e4 element 4
   * @param e5 element 5
   * @return list of the elements
   * @throws NullPointerException if any element is {@code null}
   */
  static <T> List<T> listOf(T e1, T e2, T e3, T e4, T e5) {
    Objects.requireNonNull(e1);
    Objects.requireNonNull(e2);
    Objects.requireNonNull(e3);
    Objects.requireNonNull(e4);
    Objects.requireNonNull(e5);
    List<T> copy = new ArrayList<>(5);
    copy.add(e1);
    copy.add(e2);
    copy.add(e3);
    copy.add(e4);
    copy.add(e5);
    return Collections.unmodifiableList(copy);
  }

  /**
   * Returns an unmodifiable list of given six elements, in order.
   *
   * @param <T> element type
   * @param e1 element 1
   * @param e2 element 2
   * @param e3 element 3
   * @param e4 element 4
   * @param e5 element 5
   * @param e6 element 6
   * @return list of the elements
   * @throws NullPointerException if any element is {@code null}
   */
  static <T> List<T> listOf(T e1, T e2, T e3, T e4, T e5, T e6) {
    Objects.requireNonNull(e1);
    Objects.requireNonNull(e2);
    Objects.requireNonNull(e3);
    Objects.requireNonNull(e4);
    Objects.requireNonNull(e5);
    Objects.requireNonNull(e6);
    List<T> copy = new ArrayList<>(6);
    copy.add(e1);
    copy.add(e2);
    copy.add(e3);
    copy.add(e4);
    copy.add(e5);
    copy.add(e6);
    return Collections.unmodifiableList(copy);
  }

  /**
   * Returns an unmodifiable list of given seven elements, in order.
   *
   * @param <T> element type
   * @param e1 element 1
   * @param e2 element 2
   * @param e3 element 3
   * @param e4 element 4
   * @param e5 element 5
   * @param e6 element 6
   * @param e7 element 7
   * @return list of the elements
   * @throws NullPointerException if any element is {@code null}
   */
  static <T> List<T> listOf(T e1, T e2, T e3, T e4, T e5, T e6, T e7) {
    Objects.requireNonNull(e1);
    Objects.requireNonNull(e2);
    Objects.requireNonNull(e3);
    Objects.requireNonNull(e4);
    Objects.requireNonNull(e5);
    Objects.requireNonNull(e6);
    Objects.requireNonNull(e7);
    List<T> copy = new ArrayList<>(7);
    copy.add(e1);
    copy.add(e2);
    copy.add(e3);
    copy.add(e4);
    copy.add(e5);
    copy.add(e6);
    copy.add(e7);
    return Collections.unmodifiableList(copy);
  }

  /**
   * Returns an unmodifiable list of given eight elements, in order.
   *
   * @param <T> element type
   * @param e1 element 1
   * @param e2 element 2
   * @param e3 element 3
   * @param e4 element 4
   * @param e5 element 5
   * @param e6 element 6
   * @param e7 element 7
   * @param e8 element 8
   * @return list of the elements
   * @throws NullPointerException if any element is {@code null}
   */
  static <T> List<T> listOf(T e1, T e2, T e3, T e4, T e5, T e6, T e7, T e8) {
    Objects.requireNonNull(e1);
    Objects.requireNonNull(e2);
    Objects.requireNonNull(e3);
    Objects.requireNonNull(e4);
    Objects.requireNonNull(e5);
    Objects.requireNonNull(e6);
    Objects.requireNonNull(e7);
    Objects.requireNonNull(e8);
    List<T> copy = new ArrayList<>(8);
    copy.add(e1);
    copy.add(e2);
    copy.add(e3);
    copy.add(e4);
    copy.add(e5);
    copy.add(e6);
    copy.add(e7);
    copy.add(e8);
    return Collections.unmodifiableList(copy);
  }

  /**
   * Returns an unmodifiable list of given nine elements, in order.
   *
   * @param <T> element type
   * @param e1 element 1
   * @param e2 element 2
   * @param e3 element 3
   * @param e4 element 4
   * @param e5 element 5
   * @param e6 element 6
   * @param e7 element 7
   * @param e8 element 8
   * @param e9 element 9
   * @return list of the elements
   * @throws NullPointerException if any element is {@code null}
   */
  static <T> List<T> listOf(T e1, T e2, T e3, T e4, T e5, T e6, T e7, T e8, T e9) {
    Objects.requireNonNull(e1);
    Objects.requireNonNull(e2);
    Objects.requireNonNull(e3);
    Objects.requireNonNull(e4);
    Objects.requireNonNull(e5);
    Objects.requireNonNull(e6);
    Objects.requireNonNull(e7);
    Objects.requireNonNull(e8);
    Objects.requireNonNull(e9);
    List<T> copy = new ArrayList<>(9);
    copy.add(e1);
    copy.add(e2);
    copy.add(e3);
    copy.add(e4);
    copy.add(e5);
    copy.add(e6);
    copy.add(e7);
    copy.add(e8);
    copy.add(e9);
    return Collections.unmodifiableList(copy);
  }

  /**
   * Returns an unmodifiable list of given ten elements, in order.
   *
   * @param <T> element type
   * @param e1 element 1
   * @param e2 element 2
   * @param e3 element 3
   * @param e4 element 4
   * @param e5 element 5
   * @param e6 element 6
   * @param e7 element 7
   * @param e8 element 8
   * @param e9 element 9
   * @param e10 element 10
   * @return list of the elements
   * @throws NullPointerException if any element is {@code null}
   */
  static <T> List<T> listOf(T e1, T e2, T e3, T e4, T e5, T e6, T e7, T e8, T e9, T e10) {
    Objects.requireNonNull(e1);
    Objects.requireNonNull(e2);
    Objects.requireNonNull(e3);
    Objects.requireNonNull(e4);
    Objects.requireNonNull(e5);
    Objects.requireNonNull(e6);
    Objects.requireNonNull(e7);
    Objects.requireNonNull(e8);
    Objects.requireNonNull(e9);
    Objects.requireNonNull(e10);
    List<T> copy = new ArrayList<>(10);
    copy.add(e1);
    copy.add(e2);
    copy.add(e3);
    copy.add(e4);
    copy.add(e5);
    copy.add(e6);
    copy.add(e7);
    copy.add(e8);
    copy.add(e9);
    copy.add(e10);
    return Collections.unmodifiableList(copy);
  }

  /**
   * Returns an unmodifiable list of given elements, in order. The array is copied, so later changes
   * to it do not show in the list.
   *
   * @param <T> element type
   * @param elements elements of the list
   * @return list of the elements, empty if there are none
   * @throws NullPointerException if any element is {@code null}
   */
  @SafeVarargs
  static <T> List<T> listOf(T... elements) {
    if (elements.length == 0) {
      return Collections.emptyList();
    }
    ArrayList<T> copy = new ArrayList<>(elements.length);
    Collections.addAll(copy, elements);
    for (T element : copy) {
      Objects.requireNonNull(element);
    }
    return Collections.unmodifiableList(copy);
  }

  /**
   * Returns an unmodifiable copy of given elements, in iteration order. The collection is copied,
   * so later changes to it do not show in the list.
   *
   * @param <T> element type
   * @param elements elements of the list
   * @return list of the elements, empty if there are none
   * @throws NullPointerException if any element is {@code null}
   */
  static <T> List<T> copyOf(Collection<? extends T> elements) {
    if (elements.isEmpty()) {
      return Collections.emptyList();
    }
    List<T> copy = new ArrayList<>(elements);
    for (T element : copy) {
      Objects.requireNonNull(element);
    }
    return Collections.unmodifiableList(copy);
  }

  private Immutables() {}
}
