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

/**
 * Emits anonymous inner classes and enum constant declarations.
 */
public final class AnonymousClassEmissionStrategy implements TypeEmissionStrategy {
  @Override public void emit(TypeSpec type, JavaSourceEmitter emitter) {
    String enumName = emitter.consumeEnumConstantName();
    if (enumName != null) {
      emitEnumConstant(type, enumName, emitter);
    } else {
      emitAnonymousClass(type, emitter);
    }
  }

  private void emitEnumConstant(TypeSpec type, String enumName, JavaSourceEmitter emitter) {
    emitter.emitJavadoc(type.javadoc);
    emitter.emitAnnotations(type.annotations, false);
    emitter.write(enumName);
    if (!type.anonymousTypeArguments.formatParts().isEmpty()) {
      emitter.write("(");
      emitter.emitCodeBlock(type.anonymousTypeArguments, false);
      emitter.write(")");
    }
    if (isBodyEmpty(type)) {
      return;
    }
    emitBody(type, emitter);
  }

  private void emitAnonymousClass(TypeSpec type, JavaSourceEmitter emitter) {
    TypeName supertype = !type.superinterfaces.isEmpty()
        ? type.superinterfaces.get(0)
        : type.superclass;
    emitter.write("new ");
    supertype.accept(emitter);
    emitter.write("(");
    emitter.emitCodeBlock(type.anonymousTypeArguments, false);
    emitter.write(")");
    emitBody(type, emitter);
  }

  private void emitBody(TypeSpec type, JavaSourceEmitter emitter) {
    emitter.write(" {\n");
    emitter.enterTypeBody(type);
    try {
      emitter.emitStandardMembers(type, true);
    } finally {
      emitter.exitTypeBody(type);
    }
    emitter.write("}");
  }

  private boolean isBodyEmpty(TypeSpec type) {
    return type.fieldSpecs.isEmpty()
        && type.methodSpecs.isEmpty()
        && type.typeSpecs.isEmpty();
  }
}
