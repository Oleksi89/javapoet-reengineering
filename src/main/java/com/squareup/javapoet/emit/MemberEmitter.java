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
import com.squareup.javapoet.CodeBlock;
import com.squareup.javapoet.FieldSpec;
import com.squareup.javapoet.MethodSpec;
import com.squareup.javapoet.ParameterSpec;
import com.squareup.javapoet.TypeName;
import com.squareup.javapoet.TypeVariableName;
import com.squareup.javapoet.format.FormattingWriter;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.lang.model.element.Modifier;

/**
 * Emits declaration members (methods, fields, parameters, annotations) and shared header elements.
 */
final class MemberEmitter {
  private final FormattingWriter writer;
  private final ImportManager imports;
  private final JavaSourceEmitter emitter;

  private boolean inlineAnnotation = true;
  private boolean varargsParameter;

  MemberEmitter(FormattingWriter writer, ImportManager imports, JavaSourceEmitter emitter) {
    this.writer = writer;
    this.imports = imports;
    this.emitter = emitter;
  }

  void emitMethod(MethodSpec method, String enclosingTypeName, Set<Modifier> implicit) {
    emitJavadoc(javadocWithParameters(method));
    emitAnnotations(method.annotations, false);
    emitModifiers(method.modifiers, implicit);
    emitMethodSignature(method, enclosingTypeName);
    emitMethodDefaultAndThrows(method);
    emitMethodBody(method);
    imports.popTypeVariables(method.typeVariables);
  }

  void emitField(FieldSpec field, Set<Modifier> implicit) {
    emitJavadoc(field.javadoc);
    emitAnnotations(field.annotations, false);
    emitModifiers(field.modifiers, implicit);
    field.type.accept(emitter);
    emitter.write(" " + field.name);
    if (!field.initializer.isEmpty()) {
      emitter.write(" = ");
      emitter.emitCodeBlock(field.initializer, false);
    }
    emitter.write(";\n");
  }

  void emitParameter(ParameterSpec parameter) {
    emitAnnotations(parameter.annotations, true);
    emitModifiers(parameter.modifiers, Collections.emptySet());
    emitter.emitParameterType(parameter.type, varargsParameter);
    emitter.write(" " + parameter.name);
  }

  void emitAnnotation(AnnotationSpec annotation) {
    String whitespace = inlineAnnotation ? "" : "\n";
    String memberSeparator = inlineAnnotation ? ", " : ",\n";
    if (annotation.members.isEmpty()) {
      emitter.write("@");
      annotation.type.accept(emitter);
    } else if (isSingleValueAnnotation(annotation)) {
      emitter.write("@");
      annotation.type.accept(emitter);
      emitter.write("(");
      emitAnnotationValues(
          whitespace, memberSeparator, annotation.members.get(AnnotationSpec.VALUE));
      emitter.write(")");
    } else {
      emitNamedAnnotationMembers(annotation, whitespace, memberSeparator);
    }
  }

  void emitJavadoc(CodeBlock javadocCodeBlock) {
    if (javadocCodeBlock.isEmpty()) {
      return;
    }
    JavaSourceEmitter.runIo(writer::beginJavadoc);
    try {
      emitter.emitCodeBlock(javadocCodeBlock, true);
    } finally {
      writer.endJavadocMode();
    }
    emitter.write(" */\n");
  }

  void emitAnnotations(List<AnnotationSpec> annotations, boolean inline) {
    boolean previousInline = inlineAnnotation;
    inlineAnnotation = inline;
    try {
      for (AnnotationSpec annotation : annotations) {
        annotation.accept(emitter);
        emitter.write(inline ? " " : "\n");
      }
    } finally {
      inlineAnnotation = previousInline;
    }
  }

  void emitInlineAnnotation(AnnotationSpec annotation) {
    boolean previousInline = inlineAnnotation;
    inlineAnnotation = true;
    try {
      annotation.accept(emitter);
    } finally {
      inlineAnnotation = previousInline;
    }
  }

  void emitModifiers(Set<Modifier> modifiers, Set<Modifier> implicit) {
    if (modifiers.isEmpty()) {
      return;
    }
    for (Modifier modifier : EnumSet.copyOf(modifiers)) {
      if (implicit.contains(modifier)) {
        continue;
      }
      emitter.write(modifier.name().toLowerCase(Locale.US));
      emitter.write(" ");
    }
  }

  void emitTypeVariables(List<TypeVariableName> typeVariables) {
    if (typeVariables.isEmpty()) {
      return;
    }
    imports.pushTypeVariables(typeVariables);
    emitter.write("<");
    boolean firstTypeVariable = true;
    for (TypeVariableName typeVariable : typeVariables) {
      if (!firstTypeVariable) {
        emitter.write(", ");
      }
      emitAnnotations(typeVariable.annotations, true);
      emitter.write(typeVariable.name);
      emitTypeVariableBounds(typeVariable.bounds);
      firstTypeVariable = false;
    }
    emitter.write(">");
  }

  private void emitMethodSignature(MethodSpec method, String enclosingTypeName) {
    if (!method.typeVariables.isEmpty()) {
      emitTypeVariables(method.typeVariables);
      emitter.write(" ");
    }
    if (method.isConstructor()) {
      emitter.write(enclosingTypeName + "(");
    } else {
      method.returnType.accept(emitter);
      emitter.write(" " + method.name + "(");
    }
    JavaSourceEmitter.runIo(writer::zeroWidthSpace);
    emitMethodParameters(method);
    emitter.write(")");
  }

  private void emitMethodParameters(MethodSpec method) {
    boolean firstParameter = true;
    for (Iterator<ParameterSpec> it = method.parameters.iterator(); it.hasNext(); ) {
      ParameterSpec parameter = it.next();
      if (!firstParameter) {
        emitter.write(",");
        JavaSourceEmitter.runIo(writer::wrappingSpace);
      }
      boolean previousVarargs = varargsParameter;
      varargsParameter = !it.hasNext() && method.varargs;
      try {
        parameter.accept(emitter);
      } finally {
        varargsParameter = previousVarargs;
      }
      firstParameter = false;
    }
  }

  private void emitMethodDefaultAndThrows(MethodSpec method) {
    if (method.defaultValue != null && !method.defaultValue.isEmpty()) {
      emitter.write(" default ");
      emitter.emitCodeBlock(method.defaultValue, false);
    }
    if (method.exceptions.isEmpty()) {
      return;
    }
    JavaSourceEmitter.runIo(writer::wrappingSpace);
    emitter.write("throws");
    boolean first = true;
    for (TypeName exception : method.exceptions) {
      if (!first) {
        emitter.write(",");
      }
      JavaSourceEmitter.runIo(writer::wrappingSpace);
      exception.accept(emitter);
      first = false;
    }
  }

  private void emitMethodBody(MethodSpec method) {
    if (method.hasModifier(Modifier.ABSTRACT)) {
      emitter.write(";\n");
    } else if (method.hasModifier(Modifier.NATIVE)) {
      emitter.emitCodeBlock(method.code, false);
      emitter.write(";\n");
    } else {
      emitter.write(" {\n");
      writer.indent();
      emitter.emitCodeBlock(method.code, true);
      writer.unindent();
      emitter.write("}\n");
    }
  }

  private CodeBlock javadocWithParameters(MethodSpec method) {
    CodeBlock.Builder builder = method.javadoc.toBuilder();
    boolean emitTagNewline = true;
    for (ParameterSpec parameter : method.parameters) {
      if (!parameter.javadoc.isEmpty()) {
        if (emitTagNewline && !method.javadoc.isEmpty()) {
          builder.add("\n");
        }
        emitTagNewline = false;
        builder.add("@param $L $L", parameter.name, parameter.javadoc);
      }
    }
    return builder.build();
  }

  private boolean isSingleValueAnnotation(AnnotationSpec annotation) {
    return annotation.members.size() == 1
        && annotation.members.containsKey(AnnotationSpec.VALUE);
  }

  private void emitNamedAnnotationMembers(
      AnnotationSpec annotation, String whitespace, String memberSeparator) {
    emitter.write("@");
    annotation.type.accept(emitter);
    emitter.write("(" + whitespace);
    writer.indent(2);
    Iterator<Map.Entry<String, List<CodeBlock>>> it = annotation.members.entrySet().iterator();
    while (it.hasNext()) {
      Map.Entry<String, List<CodeBlock>> entry = it.next();
      emitter.write(entry.getKey() + " = ");
      emitAnnotationValues(whitespace, memberSeparator, entry.getValue());
      if (it.hasNext()) {
        emitter.write(memberSeparator);
      }
    }
    writer.unindent(2);
    emitter.write(whitespace + ")");
  }

  private void emitAnnotationValues(
      String whitespace, String memberSeparator, List<CodeBlock> values) {
    if (values.size() == 1) {
      writer.indent(2);
      emitter.emitCodeBlock(values.get(0), false);
      writer.unindent(2);
      return;
    }
    emitter.write("{" + whitespace);
    writer.indent(2);
    boolean first = true;
    for (CodeBlock codeBlock : values) {
      if (!first) {
        emitter.write(memberSeparator);
      }
      emitter.emitCodeBlock(codeBlock, false);
      first = false;
    }
    writer.unindent(2);
    emitter.write(whitespace + "}");
  }

  private void emitTypeVariableBounds(List<TypeName> bounds) {
    boolean firstBound = true;
    for (TypeName bound : bounds) {
      emitter.write(firstBound ? " extends " : " & ");
      bound.accept(emitter);
      firstBound = false;
    }
  }
}
