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
import com.squareup.javapoet.util.PoetUtils;

import java.util.List;
import java.util.Set;
import javax.lang.model.element.Modifier;

/**
 * Shared emission template for named type declarations (class, interface, enum, annotation).
 */
abstract class AbstractNamedTypeStrategy implements TypeEmissionStrategy {
  @Override public final void emit(TypeSpec type, JavaSourceEmitter emitter) {
    emitHeader(type, emitter);
    emitter.enterTypeBody(type);
    try {
      boolean firstMember = emitLeadingMembers(type, emitter);
      emitter.emitStandardMembers(type, firstMember);
    } finally {
      emitter.exitTypeBody(type);
    }
    emitter.write("}\n");
  }

  protected abstract String keyword();

  protected abstract List<TypeName> extendsTypes(TypeSpec type);

  protected abstract List<TypeName> implementsTypes(TypeSpec type);

  protected boolean emitLeadingMembers(TypeSpec type, JavaSourceEmitter emitter) {
    return true;
  }

  private void emitHeader(TypeSpec type, JavaSourceEmitter emitter) {
    emitter.pushTypeHeader(type);
    try {
      emitter.emitJavadoc(type.javadoc);
      emitter.emitAnnotations(type.annotations, false);
      Set<Modifier> implicit = PoetUtils.union(
          emitter.currentImplicitModifiers(), type.kind.asMemberModifiers());
      emitter.emitModifiers(type.modifiers, implicit);
      emitter.write(keyword() + " " + type.name);
      emitter.emitTypeVariables(type.typeVariables);
      emitTypeList(" extends", extendsTypes(type), emitter);
      emitTypeList(" implements", implementsTypes(type), emitter);
    } finally {
      emitter.popTypeScope();
    }
    emitter.write(" {\n");
  }

  private void emitTypeList(String clause, List<TypeName> types, JavaSourceEmitter emitter) {
    if (types.isEmpty()) {
      return;
    }
    emitter.write(clause);
    boolean first = true;
    for (TypeName typeName : types) {
      if (!first) {
        emitter.write(",");
      }
      emitter.write(" ");
      typeName.accept(emitter);
      first = false;
    }
  }
}
