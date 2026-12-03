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

/**
 * Visitor contract decoupling JavaPoet model nodes from code emission and analysis operations.
 */
public interface CodeElementVisitor {
  void visitJavaFile(JavaFile javaFile);

  void visitTypeSpec(TypeSpec typeSpec);

  void visitMethodSpec(MethodSpec methodSpec);

  void visitFieldSpec(FieldSpec fieldSpec);

  void visitParameterSpec(ParameterSpec parameterSpec);

  void visitAnnotationSpec(AnnotationSpec annotationSpec);

  void visitCodeBlock(CodeBlock codeBlock);

  void visitTypeName(TypeName typeName);

  void visitClassName(ClassName className);

  void visitParameterizedTypeName(ParameterizedTypeName typeName);

  void visitArrayTypeName(ArrayTypeName typeName);

  void visitTypeVariableName(TypeVariableName typeName);

  void visitWildcardTypeName(WildcardTypeName typeName);
}
