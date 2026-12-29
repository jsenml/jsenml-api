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

/**
 * How a base extension, a label starting with {@code b}, applies to the extension of the records it
 * covers: the one with the same label without the {@code b}. Set per label with {@link
 * SenmlResolveOptions.Builder#baseExtension(String, SenmlBaseExtensionMode)}.
 *
 * <p>Like the other base fields, a base extension covers the records from the one that has it,
 * until a following record overrides it.
 */
public enum SenmlBaseExtensionMode {

  /**
   * The base value is used by the records that have no extension of their own, like Base Unit does
   * for Unit. Values can be of any type. It is the mode of a base extension that has none set.
   */
  DEFAULT,

  /**
   * The base value is combined with the value of the record, like Base Name and Base Value are. Two
   * strings are joined, the base one first, and two numbers are added in decimal. A record without
   * the extension gets the base value alone. Values of other types, or of different ones, are
   * reported.
   */
  COMBINE,

  /**
   * The base extension is resolved by a {@link io.github.jsenml.spi.SenmlExtensionHandlerProvider}
   * that supports it. Without one it is dropped, or reported if it is mandatory.
   */
  PROVIDER
}
