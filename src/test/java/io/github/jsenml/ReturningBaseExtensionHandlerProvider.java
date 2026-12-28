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

import io.github.jsenml.spi.SenmlExtensionHandlerProvider;

/** Test provider of handlers of {@code bwrong}, which wrongly return a base extension. */
public final class ReturningBaseExtensionHandlerProvider implements SenmlExtensionHandlerProvider {

  @Override
  public boolean supports(String label) {
    return label.equals("bwrong");
  }

  @Override
  public SenmlExtensionHandler create() {
    return (extensions, baseExtensions) ->
        SenmlExtensions.builder().add(SenmlExtension.of("bout", 1)).build();
  }
}
