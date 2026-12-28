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
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.jspecify.annotations.Nullable;

/**
 * Test provider of handlers of base extensions {@code btag*}: each one becomes the extension
 * without the leading {@code b} on that record and on every following one, until overridden.
 */
public final class TagExtensionHandlerProvider implements SenmlExtensionHandlerProvider {

  static final AtomicInteger INSTANCES = new AtomicInteger();

  static final AtomicReference<@Nullable SenmlExtension> LAST_EXTENSION = new AtomicReference<>();

  public TagExtensionHandlerProvider() {
    INSTANCES.incrementAndGet();
  }

  @Override
  public boolean supports(String label) {
    return label.startsWith("btag");
  }

  @Override
  public SenmlExtensionHandler create(String label) {
    String target = label.substring(1);
    return new SenmlExtensionHandler() {

      private @Nullable SenmlExtension current;

      @Override
      public @Nullable SenmlExtension resolve(
          @Nullable SenmlExtension extension, @Nullable SenmlExtension baseExtension) {
        LAST_EXTENSION.set(extension);
        if (baseExtension != null) {
          current = SenmlExtension.of(target, baseExtension.getValue().toString());
        }
        return current;
      }
    };
  }
}
