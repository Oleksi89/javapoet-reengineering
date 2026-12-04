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

import com.squareup.javapoet.ClassName;
import com.squareup.javapoet.TypeName;
import com.squareup.javapoet.TypeSpec;

import java.util.Collections;
import java.util.List;

/**
 * Emits named class declarations.
 */
public final class ClassEmissionStrategy extends AbstractNamedTypeStrategy {
  @Override protected String keyword() {
    return "class";
  }

  @Override protected List<TypeName> extendsTypes(TypeSpec type) {
    return type.superclass.equals(ClassName.OBJECT)
        ? Collections.emptyList()
        : Collections.singletonList(type.superclass);
  }

  @Override protected List<TypeName> implementsTypes(TypeSpec type) {
    return type.superinterfaces;
  }
}
