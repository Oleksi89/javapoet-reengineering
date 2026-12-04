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
package com.squareup.javapoet.emit;

import com.squareup.javapoet.TypeSpec;

import java.util.EnumMap;
import java.util.Map;

import static com.squareup.javapoet.util.PoetUtils.checkNotNull;

/**
 * Factory selecting the appropriate {@link TypeEmissionStrategy} for a given {@link TypeSpec}.
 */
public final class TypeEmissionStrategyFactory {
  private final TypeEmissionStrategy anonymousStrategy = new AnonymousClassEmissionStrategy();
  private final Map<TypeSpec.Kind, TypeEmissionStrategy> namedStrategies;

  public TypeEmissionStrategyFactory() {
    Map<TypeSpec.Kind, TypeEmissionStrategy> map = new EnumMap<>(TypeSpec.Kind.class);
    map.put(TypeSpec.Kind.CLASS, new ClassEmissionStrategy());
    map.put(TypeSpec.Kind.INTERFACE, new InterfaceEmissionStrategy());
    map.put(TypeSpec.Kind.ENUM, new EnumEmissionStrategy());
    map.put(TypeSpec.Kind.ANNOTATION, new AnnotationEmissionStrategy());
    this.namedStrategies = map;
  }

  public TypeEmissionStrategy forType(TypeSpec type) {
    checkNotNull(type, "type == null");
    if (type.anonymousTypeArguments != null) {
      return anonymousStrategy;
    }
    TypeEmissionStrategy strategy = namedStrategies.get(type.kind);
    if (strategy == null) {
      throw new IllegalArgumentException("Unsupported TypeSpec.Kind: " + type.kind);
    }
    return strategy;
  }
}
