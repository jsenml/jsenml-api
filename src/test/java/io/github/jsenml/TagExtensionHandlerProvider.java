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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Test provider of handlers of base extensions {@code btag*}: each one becomes the extension
 * without the leading {@code b} on that record and on every following one, until overridden.
 */
public final class TagExtensionHandlerProvider implements SenmlExtensionHandlerProvider {

  static final AtomicInteger INSTANCES = new AtomicInteger();

  static final AtomicReference<SenmlExtensions> LAST_EXTENSIONS = new AtomicReference<>();

  public TagExtensionHandlerProvider() {
    INSTANCES.incrementAndGet();
  }

  @Override
  public boolean supports(String label) {
    return label.startsWith("btag");
  }

  @Override
  public SenmlExtensionHandler create() {
    return new SenmlExtensionHandler() {

      private final Map<String, SenmlExtension> current = new LinkedHashMap<>();

      @Override
      public SenmlExtensions resolve(SenmlExtensions extensions, SenmlExtensions baseExtensions) {
        LAST_EXTENSIONS.set(extensions);
        for (SenmlExtension base : baseExtensions) {
          current.put(
              base.getLabel().substring(1),
              SenmlExtension.of(base.getLabel().substring(1), base.getValue().toString()));
        }
        return SenmlExtensions.builder().addAll(current.values()).build();
      }
    };
  }
}
