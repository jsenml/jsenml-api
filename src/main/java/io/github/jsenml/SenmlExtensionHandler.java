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
 * Service provider that resolves base extensions, see {@link SenmlExtension#isBase()}. The library
 * cannot know how a base extension applies to the records that follow it, so {@link
 * SenmlPack#resolve(SenmlResolveOptions)} asks the handlers found with {@link
 * java.util.ServiceLoader}, using the context class loader.
 *
 * <p>Handlers are looked up only when a record has a base extension, so packs without them do not
 * pay for it. A base extension that no handler supports is dropped from resolved records. A handler
 * does not make a mandatory extension understood, which is still declared with {@link
 * SenmlResolveOptions.Builder#mandatoryExtension(String)}.
 *
 * <p>Implementations need a public constructor without arguments. A handler holds no state of a
 * single resolving, as it may be used by several threads at once; the state is held by the {@link
 * Resolver} it creates.
 */
public interface SenmlExtensionHandler {

  /**
   * Returns whether this handler resolves base extensions with given label.
   *
   * @param label label of a base extension
   * @return {@code true} if this handler resolves it
   */
  boolean supports(String label);

  /**
   * Creates the resolver for a single resolving of a pack.
   *
   * @return new resolver
   */
  Resolver newResolver();

  /**
   * Resolves base extensions of one pack. Not thread-safe; a new one is created for every
   * resolving.
   */
  interface Resolver {

    /**
     * Resolves the next record. It is called for each record, in order, from the first one that has
     * a base extension supported by the handler, so the resolver can carry the base extensions
     * along the following records, until overridden.
     *
     * <p>Exceptions thrown here are not caught by the library.
     *
     * @param record the record being resolved, as received
     * @param baseExtensions base extensions of the record that the handler supports, empty if there
     *     are none
     * @return extensions to add to the resolved record, replacing the record's own extensions with
     *     the same label; none of them may be a base extension, as resolved records have none
     */
    SenmlExtensions resolve(SenmlRecord record, SenmlExtensions baseExtensions);
  }
}
