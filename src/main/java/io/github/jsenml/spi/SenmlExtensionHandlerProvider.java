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

package io.github.jsenml.spi;

import io.github.jsenml.SenmlExtensionHandler;
import io.github.jsenml.SenmlPack;
import io.github.jsenml.SenmlResolveOptions;

/**
 * Service provider of {@link SenmlExtensionHandler}s. The library cannot know how a base extension
 * applies to the records that follow it, so for the labels set to {@link
 * io.github.jsenml.SenmlResolveOptions.BaseExtensionMode#PROVIDER} with {@link
 * SenmlResolveOptions.Builder#baseExtension(String,
 * io.github.jsenml.SenmlResolveOptions.BaseExtensionMode)}, {@link
 * SenmlPack#resolve(SenmlResolveOptions)} asks the providers found with {@link
 * java.util.ServiceLoader}, using the context class loader.
 *
 * <p>Providers are looked up only when a record has such a base extension, so packs without them do
 * not pay for it. A base extension that no provider supports is dropped from resolved records,
 * unless it is mandatory, which is reported. A provider does not make a mandatory extension
 * understood, which is still declared with {@link
 * SenmlResolveOptions.Builder#mandatoryExtension(String)}, by the label of the regular extension.
 *
 * <p>Implementations need a public constructor without arguments. A provider holds no state of a
 * single resolving, as it may be used by several threads at once; the state is held by the {@link
 * SenmlExtensionHandler}s it creates.
 */
public interface SenmlExtensionHandlerProvider {

  /**
   * Returns whether handlers of this provider resolve base extensions with given label. It is asked
   * only for the labels set to {@link
   * io.github.jsenml.SenmlResolveOptions.BaseExtensionMode#PROVIDER}.
   *
   * @param label label of a base extension
   * @return {@code true} if they resolve it
   */
  boolean supports(String label);

  /**
   * Creates the handler of a base extension for a single resolving of a pack. It is called once per
   * label, for a label this provider supports, and when several providers support it, for the first
   * one found.
   *
   * @param label label of the base extension, e.g. {@code bscale}
   * @return new handler
   */
  SenmlExtensionHandler create(String label);
}
