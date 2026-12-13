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

final class Immutables {

  /**
   * Returns an unmodifiable list of given element.
   *
   * @throws NullPointerException if the element is {@code null}
   */
  static <T> List<T> listOf(T element) {
    Objects.requireNonNull(element);
    List<T> copy = new ArrayList<>(1);
    copy.add(element);
    return Collections.unmodifiableList(copy);
  }

  /**
   * Returns an unmodifiable list of given elements.
   *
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
   * Returns an unmodifiable copy of given elements.
   *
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
