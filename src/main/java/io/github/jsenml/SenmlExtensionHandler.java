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

import org.jspecify.annotations.Nullable;

/**
 * Resolves a base extension of one pack, see {@link SenmlExtension#isBase()}, together with the
 * extension of the records that it covers, the one with the label without the {@code b}. It is
 * created by a {@link io.github.jsenml.spi.SenmlExtensionHandlerProvider} for every resolving and
 * every base label, so it can hold the state of that resolving. Not thread-safe.
 */
public interface SenmlExtensionHandler {

  /**
   * Resolves the next record. It is called for each record, in order, from the first one that has
   * the base extension, so the handler can carry it along the following records, until overridden.
   *
   * <p>Exceptions thrown here are not caught by the library.
   *
   * @param extension extension of the record, as received, or {@code null} if it has none
   * @param baseExtension base extension of the record, or {@code null} if it does not set it
   * @return extension of the resolved record, replacing the one of the record, with the label of
   *     the base extension without the {@code b}; {@code null} to leave the record as it is
   */
  @Nullable SenmlExtension resolve(
      @Nullable SenmlExtension extension, @Nullable SenmlExtension baseExtension);
}
