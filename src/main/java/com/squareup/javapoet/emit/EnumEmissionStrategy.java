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

import com.squareup.javapoet.TypeName;
import com.squareup.javapoet.TypeSpec;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Emits enum declarations including enum constants and optional member separator.
 */
public final class EnumEmissionStrategy extends AbstractNamedTypeStrategy {
  @Override protected String keyword() {
    return "enum";
  }

  @Override protected List<TypeName> extendsTypes(TypeSpec type) {
    return Collections.emptyList();
  }

  @Override protected List<TypeName> implementsTypes(TypeSpec type) {
    return type.superinterfaces;
  }

  @Override protected boolean emitLeadingMembers(TypeSpec type, JavaSourceEmitter emitter) {
    boolean firstMember = true;
    boolean needsSeparator = hasNonConstantMembers(type);
    Iterator<Map.Entry<String, TypeSpec>> it = type.enumConstants.entrySet().iterator();
    while (it.hasNext()) {
      Map.Entry<String, TypeSpec> constant = it.next();
      if (!firstMember) {
        emitter.write("\n");
      }
      emitter.emitEnumConstant(constant.getKey(), constant.getValue());
      firstMember = false;
      emitConstantDelimiter(it.hasNext(), needsSeparator, emitter);
    }
    if (needsSeparator) {
      emitter.write(";\n");
    }
    return firstMember;
  }

  private boolean hasNonConstantMembers(TypeSpec type) {
    return !type.fieldSpecs.isEmpty()
        || !type.methodSpecs.isEmpty()
        || !type.typeSpecs.isEmpty();
  }

  private void emitConstantDelimiter(
      boolean hasNext, boolean needsSeparator, JavaSourceEmitter emitter) {
    if (hasNext) {
      emitter.write(",\n");
    } else if (!needsSeparator) {
      emitter.write("\n");
    }
  }
}
