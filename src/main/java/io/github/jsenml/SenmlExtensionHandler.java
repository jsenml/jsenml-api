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
 * Resolves the base extensions of one pack, see {@link SenmlExtension#isBase()}. It is created by a
 * {@link io.github.jsenml.spi.SenmlExtensionHandlerProvider} for every resolving, so it can hold
 * the state of that resolving. Not thread-safe.
 */
public interface SenmlExtensionHandler {

  /**
   * Resolves the next record. It is called for each record, in order, from the first one that has a
   * base extension supported by the provider, so the handler can carry the base extensions along
   * the following records, until overridden.
   *
   * <p>Exceptions thrown here are not caught by the library.
   *
   * @param extensions regular extensions of the record, as received
   * @param baseExtensions base extensions of the record that the provider supports, empty if there
   *     are none
   * @return extensions to add to the resolved record, replacing the record's own extensions with
   *     the same label; none of them may be a base extension, as resolved records have none
   */
  SenmlExtensions resolve(SenmlExtensions extensions, SenmlExtensions baseExtensions);
}
