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
import com.squareup.javapoet.CodeBlock;
import com.squareup.javapoet.CodeElementVisitor;
import com.squareup.javapoet.FieldSpec;
import com.squareup.javapoet.JavaFile;
import com.squareup.javapoet.MethodSpec;
import com.squareup.javapoet.ParameterSpec;
import com.squareup.javapoet.ParameterizedTypeName;
import com.squareup.javapoet.TypeName;
import com.squareup.javapoet.TypeSpec;
import com.squareup.javapoet.TypeVariableName;
import com.squareup.javapoet.WildcardTypeName;
import com.squareup.javapoet.format.FormattingWriter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import javax.lang.model.element.Modifier;

import static com.squareup.javapoet.util.PoetUtils.checkNotNull;

/**
 * {@link CodeElementVisitor} coordinating Java source serialization across {@link ImportManager},
 * {@link FormattingWriter}, {@link TypeEmissionStrategyFactory}, and internal emitters.
 */
public final class JavaSourceEmitter implements CodeElementVisitor {
  private final FormattingWriter writer;
  private final ImportManager imports;
  private final TypeEmissionStrategyFactory strategyFactory;
  private final CodeBlockEmitter codeBlockEmitter;
  private final TypeNameEmitter typeNameEmitter;
  private final MemberEmitter memberEmitter;

  private Set<Modifier> implicitModifiers = Collections.emptySet();
  private String enclosingMethodTypeName = "Constructor";
  private String currentEnumConstantName;
  private boolean varargsArray;

  public JavaSourceEmitter(
      FormattingWriter writer,
      ImportManager imports,
      TypeEmissionStrategyFactory strategyFactory) {
    this.writer = checkNotNull(writer, "writer == null");
    this.imports = checkNotNull(imports, "imports == null");
    this.strategyFactory = checkNotNull(strategyFactory, "strategyFactory == null");
    this.codeBlockEmitter = new CodeBlockEmitter(writer, imports, this);
    this.typeNameEmitter = new TypeNameEmitter(writer, imports, this);
    this.memberEmitter = new MemberEmitter(writer, imports, this);
  }

  @Override public void visitJavaFile(JavaFile javaFile) {
    imports.pushPackage(javaFile.packageName);
    try {
      if (!javaFile.fileComment.isEmpty()) {
        emitComment(javaFile.fileComment);
      }
      if (!javaFile.packageName.isEmpty()) {
        write("package " + javaFile.packageName + ";\n\n");
      }
      emitStaticImports(javaFile.staticImports());
      emitImports(javaFile.skipJavaLangImports);
      emitTypeSpecWithModifiers(javaFile.typeSpec, Collections.emptySet());
    } finally {
      imports.popPackage();
    }
  }

  @Override public void visitTypeSpec(TypeSpec typeSpec) {
    int previousStatementLine = writer.stashStatementLine();
    try {
      TypeEmissionStrategy strategy = strategyFactory.forType(typeSpec);
      strategy.emit(typeSpec, this);
    } finally {
      writer.restoreStatementLine(previousStatementLine);
    }
  }

  @Override public void visitMethodSpec(MethodSpec method) {
    memberEmitter.emitMethod(method, enclosingMethodTypeName, implicitModifiers);
  }

  @Override public void visitFieldSpec(FieldSpec field) {
    memberEmitter.emitField(field, implicitModifiers);
  }

  @Override public void visitParameterSpec(ParameterSpec parameter) {
    memberEmitter.emitParameter(parameter);
  }

  @Override public void visitAnnotationSpec(AnnotationSpec annotation) {
    memberEmitter.emitAnnotation(annotation);
  }

  @Override public void visitCodeBlock(CodeBlock codeBlock) {
    emitCodeBlock(codeBlock, false);
  }

  @Override public void visitTypeName(TypeName typeName) {
    runIo(() -> typeNameEmitter.emitPrimitiveOrVoid(typeName));
  }

  @Override public void visitClassName(ClassName className) {
    runIo(() -> typeNameEmitter.emitClassName(className));
  }

  @Override public void visitParameterizedTypeName(ParameterizedTypeName typeName) {
    runIo(() -> typeNameEmitter.emitParameterized(typeName));
  }

  @Override public void visitArrayTypeName(ArrayTypeName typeName) {
    boolean currentVarargs = varargsArray;
    varargsArray = false;
    try {
      runIo(() -> typeNameEmitter.emitArray(typeName, currentVarargs));
    } finally {
      varargsArray = currentVarargs;
    }
  }

  @Override public void visitTypeVariableName(TypeVariableName typeName) {
    runIo(() -> typeNameEmitter.emitTypeVariable(typeName));
  }

  @Override public void visitWildcardTypeName(WildcardTypeName typeName) {
    runIo(() -> typeNameEmitter.emitWildcard(typeName));
  }

  public void emitJavadoc(CodeBlock javadocCodeBlock) {
    memberEmitter.emitJavadoc(javadocCodeBlock);
  }

  void emitAnnotations(List<AnnotationSpec> annotations, boolean inline) {
    memberEmitter.emitAnnotations(annotations, inline);
  }

  void emitInlineAnnotation(AnnotationSpec annotation) {
    memberEmitter.emitInlineAnnotation(annotation);
  }

  void emitModifiers(Set<Modifier> modifiers, Set<Modifier> implicit) {
    memberEmitter.emitModifiers(modifiers, implicit);
  }

  void emitTypeVariables(List<TypeVariableName> typeVariables) {
    memberEmitter.emitTypeVariables(typeVariables);
  }

  void emitParameterType(TypeName type, boolean varargs) {
    boolean previousVarargs = varargsArray;
    varargsArray = varargs;
    try {
      type.accept(this);
    } finally {
      varargsArray = previousVarargs;
    }
  }

  void emitCodeBlock(CodeBlock codeBlock, boolean ensureTrailingNewline) {
    runIo(() -> codeBlockEmitter.emit(codeBlock, ensureTrailingNewline));
  }

  void write(String s) {
    runIo(() -> writer.emitAndIndent(s));
  }

  Set<Modifier> currentImplicitModifiers() {
    return implicitModifiers;
  }

  void pushTypeHeader(TypeSpec type) {
    imports.pushTypeHeader(type);
  }

  void popTypeScope() {
    imports.popType();
  }

  void enterTypeBody(TypeSpec type) {
    imports.pushTypeBody(type);
    writer.indent();
  }

  void exitTypeBody(TypeSpec type) {
    writer.unindent();
    imports.popType();
    imports.popTypeVariables(type.typeVariables);
  }

  String consumeEnumConstantName() {
    String name = currentEnumConstantName;
    currentEnumConstantName = null;
    return name;
  }

  void emitEnumConstant(String enumName, TypeSpec constantSpec) {
    String previousName = currentEnumConstantName;
    Set<Modifier> previousImplicit = implicitModifiers;
    currentEnumConstantName = enumName;
    implicitModifiers = Collections.emptySet();
    try {
      constantSpec.accept(this);
    } finally {
      currentEnumConstantName = previousName;
      implicitModifiers = previousImplicit;
    }
  }

  void emitEmbeddedTypeSpec(TypeSpec typeSpec) {
    String previousEnumName = currentEnumConstantName;
    currentEnumConstantName = null;
    try {
      emitTypeSpecWithModifiers(typeSpec, Collections.emptySet());
    } finally {
      currentEnumConstantName = previousEnumName;
    }
  }

  void emitStandardMembers(TypeSpec type, boolean firstMember) {
    boolean first = emitFields(type, true, firstMember);
    first = emitBlockMember(type.staticBlock, first);
    first = emitFields(type, false, first);
    first = emitBlockMember(type.initializerBlock, first);
    first = emitMethods(type, true, first);
    first = emitMethods(type, false, first);
    emitNestedTypes(type, first);
  }

  private void emitComment(CodeBlock commentBlock) {
    writer.beginComment();
    try {
      emitCodeBlock(commentBlock, false);
      write("\n");
    } finally {
      writer.endComment();
    }
  }

  private void emitStaticImports(Set<String> staticImports) {
    if (staticImports.isEmpty()) {
      return;
    }
    for (String signature : staticImports) {
      write("import static " + signature + ";\n");
    }
    write("\n");
  }

  private void emitImports(boolean skipJavaLangImports) {
    Set<ClassName> toEmit = imports.sortedImportsToEmit(skipJavaLangImports);
    if (toEmit.isEmpty()) {
      return;
    }
    for (ClassName className : toEmit) {
      write("import " + className.withoutAnnotations().canonicalName() + ";\n");
    }
    write("\n");
  }

  private boolean emitFields(TypeSpec type, boolean staticOnly, boolean firstMember) {
    boolean first = firstMember;
    Set<Modifier> previousImplicit = implicitModifiers;
    implicitModifiers = type.kind.implicitFieldModifiers();
    try {
      for (FieldSpec field : type.fieldSpecs) {
        if (field.hasModifier(Modifier.STATIC) != staticOnly) {
          continue;
        }
        if (!first) {
          write("\n");
        }
        field.accept(this);
        first = false;
      }
    } finally {
      implicitModifiers = previousImplicit;
    }
    return first;
  }

  private boolean emitBlockMember(CodeBlock block, boolean firstMember) {
    if (block.isEmpty()) {
      return firstMember;
    }
    if (!firstMember) {
      write("\n");
    }
    emitCodeBlock(block, false);
    return false;
  }

  private boolean emitMethods(TypeSpec type, boolean constructorsOnly, boolean firstMember) {
    boolean first = firstMember;
    String previousEnclosing = enclosingMethodTypeName;
    Set<Modifier> previousImplicit = implicitModifiers;
    enclosingMethodTypeName = type.name;
    implicitModifiers = type.kind.implicitMethodModifiers();
    try {
      for (MethodSpec method : type.methodSpecs) {
        if (method.isConstructor() != constructorsOnly) {
          continue;
        }
        if (!first) {
          write("\n");
        }
        method.accept(this);
        first = false;
      }
    } finally {
      enclosingMethodTypeName = previousEnclosing;
      implicitModifiers = previousImplicit;
    }
    return first;
  }

  private void emitNestedTypes(TypeSpec type, boolean firstMember) {
    boolean first = firstMember;
    for (TypeSpec nested : type.typeSpecs) {
      if (!first) {
        write("\n");
      }
      emitTypeSpecWithModifiers(nested, type.kind.implicitTypeModifiers());
      first = false;
    }
  }

  private void emitTypeSpecWithModifiers(TypeSpec typeSpec, Set<Modifier> implicit) {
    Set<Modifier> previousImplicit = implicitModifiers;
    implicitModifiers = implicit;
    try {
      typeSpec.accept(this);
    } finally {
      implicitModifiers = previousImplicit;
    }
  }

  static void runIo(IoAction action) {
    try {
      action.run();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  interface IoAction {
    void run() throws IOException;
  }
}
