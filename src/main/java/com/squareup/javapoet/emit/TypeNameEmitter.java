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

import com.squareup.javapoet.AnnotationSpec;
import com.squareup.javapoet.ArrayTypeName;
import com.squareup.javapoet.ClassName;
import com.squareup.javapoet.ParameterizedTypeName;
import com.squareup.javapoet.TypeName;
import com.squareup.javapoet.TypeVariableName;
import com.squareup.javapoet.WildcardTypeName;
import com.squareup.javapoet.format.FormattingWriter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Renders {@link TypeName} hierarchy nodes using {@link ImportManager} and
 * {@link FormattingWriter}.
 */
final class TypeNameEmitter {
  private final FormattingWriter writer;
  private final ImportManager imports;
  private final JavaSourceEmitter emitter;

  TypeNameEmitter(
      FormattingWriter writer, ImportManager imports, JavaSourceEmitter emitter) {
    this.writer = writer;
    this.imports = imports;
    this.emitter = emitter;
  }

  void emitPrimitiveOrVoid(TypeName typeName) throws IOException {
    String keyword = typeName.keyword();
    if (keyword == null) {
      throw new AssertionError();
    }
    if (typeName.isAnnotated()) {
      emitTypeAnnotations(typeName.annotations);
    }
    writer.emitAndIndent(keyword);
  }

  void emitClassName(ClassName target) throws IOException {
    boolean charsEmitted = false;
    for (ClassName current : enclosingClasses(target)) {
      String simpleName;
      if (charsEmitted) {
        writer.emitAndIndent(".");
        simpleName = current.simpleName();
      } else if (current.isAnnotated() || current == target) {
        String qualified = imports.lookupName(current, writer.isInJavadoc());
        int dot = qualified.lastIndexOf('.');
        if (dot != -1) {
          writer.emitAndIndent(qualified.substring(0, dot + 1));
          simpleName = qualified.substring(dot + 1);
          charsEmitted = true;
        } else {
          simpleName = qualified;
        }
      } else {
        continue;
      }

      if (current.isAnnotated()) {
        if (charsEmitted) {
          writer.emitAndIndent(" ");
        }
        emitTypeAnnotations(current.annotations);
      }

      writer.emitAndIndent(simpleName);
      charsEmitted = true;
    }
  }

  void emitParameterized(ParameterizedTypeName typeName) throws IOException {
    if (typeName.enclosingType() != null) {
      typeName.enclosingType().accept(emitter);
      writer.emitAndIndent(".");
      if (typeName.isAnnotated()) {
        writer.emitAndIndent(" ");
        emitTypeAnnotations(typeName.annotations);
      }
      writer.emitAndIndent(typeName.rawType.simpleName());
    } else {
      typeName.rawType.accept(emitter);
    }
    emitTypeArguments(typeName.typeArguments);
  }

  void emitArray(ArrayTypeName typeName, boolean varargs) throws IOException {
    emitArrayLeafType(typeName);
    emitArrayBrackets(typeName, varargs);
  }

  void emitTypeVariable(TypeVariableName typeName) throws IOException {
    emitTypeAnnotations(typeName.annotations);
    writer.emitAndIndent(typeName.name);
  }

  void emitWildcard(WildcardTypeName typeName) throws IOException {
    if (typeName.lowerBounds.size() == 1) {
      writer.emitAndIndent("? super ");
      typeName.lowerBounds.get(0).accept(emitter);
    } else if (typeName.upperBounds.get(0).equals(TypeName.OBJECT)) {
      writer.emitAndIndent("?");
    } else {
      writer.emitAndIndent("? extends ");
      typeName.upperBounds.get(0).accept(emitter);
    }
  }

  private void emitTypeArguments(List<TypeName> typeArguments) throws IOException {
    if (typeArguments.isEmpty()) {
      return;
    }
    writer.emitAndIndent("<");
    boolean first = true;
    for (TypeName argument : typeArguments) {
      if (!first) {
        writer.emitAndIndent(", ");
      }
      argument.accept(emitter);
      first = false;
    }
    writer.emitAndIndent(">");
  }

  private void emitArrayLeafType(ArrayTypeName arrayType) {
    if (arrayType.componentType instanceof ArrayTypeName) {
      emitArrayLeafType((ArrayTypeName) arrayType.componentType);
    } else {
      arrayType.componentType.accept(emitter);
    }
  }

  private void emitArrayBrackets(ArrayTypeName arrayType, boolean varargs) throws IOException {
    if (arrayType.isAnnotated()) {
      writer.emitAndIndent(" ");
      emitTypeAnnotations(arrayType.annotations);
    }
    if (!(arrayType.componentType instanceof ArrayTypeName)) {
      writer.emitAndIndent(varargs ? "..." : "[]");
      return;
    }
    writer.emitAndIndent("[]");
    emitArrayBrackets((ArrayTypeName) arrayType.componentType, varargs);
  }

  private void emitTypeAnnotations(List<AnnotationSpec> annotations) throws IOException {
    for (AnnotationSpec annotation : annotations) {
      emitter.emitInlineAnnotation(annotation);
      writer.emitAndIndent(" ");
    }
  }

  private static List<ClassName> enclosingClasses(ClassName target) {
    List<ClassName> result = new ArrayList<>();
    for (ClassName c = target; c != null; c = c.enclosingClassName()) {
      result.add(c);
    }
    Collections.reverse(result);
    return result;
  }
}
