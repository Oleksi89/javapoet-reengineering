/*
 * Copyright (C) 2015 Square, Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.squareup.javapoet;

import java.util.Iterator;
import java.util.ServiceLoader;

/**
 * Loads and caches the {@link CodeEmitterProvider} implementation through {@link ServiceLoader}.
 */
final class CodeEmitterRegistry {
  private static final CodeEmitterProvider PROVIDER = loadProvider();

  private CodeEmitterRegistry() {
  }

  static CodeEmitterProvider provider() {
    return PROVIDER;
  }

  private static CodeEmitterProvider loadProvider() {
    ServiceLoader<CodeEmitterProvider> loader = ServiceLoader.load(
        CodeEmitterProvider.class, CodeEmitterProvider.class.getClassLoader());
    Iterator<CodeEmitterProvider> iterator = loader.iterator();
    if (!iterator.hasNext()) {
      throw new IllegalStateException(
          "No CodeEmitterProvider implementation found via ServiceLoader");
    }
    return iterator.next();
  }
}
