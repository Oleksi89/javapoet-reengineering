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
import com.squareup.javapoet.CodeElement;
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

import java.util.List;
import java.util.Map;

import static com.squareup.javapoet.util.PoetUtils.checkNotNull;

/**
 * Alternative {@link CodeElementVisitor} producing a hierarchical structural summary of a JavaPoet
 * model tree without modifying any model class.
 */
public final class AstSummaryVisitor implements CodeElementVisitor {
  private final StringBuilder out = new StringBuilder();
  private int depth;

  /** Summarizes {@code element} into a deterministic tree representation. */
  public static String summarize(CodeElement element) {
    checkNotNull(element, "element == null");
    AstSummaryVisitor visitor = new AstSummaryVisitor();
    element.accept(visitor);
    return visitor.summary();
  }

  public String summary() {
    return out.toString();
  }

  @Override public void visitJavaFile(JavaFile javaFile) {
    String pkg = javaFile.packageName.isEmpty() ? "(default)" : javaFile.packageName;
    appendLine("JavaFile package=" + pkg);
    depth++;
    javaFile.typeSpec.accept(this);
    depth--;
  }

  @Override public void visitTypeSpec(TypeSpec typeSpec) {
    String header = typeSpec.anonymousTypeArguments != null
        ? "ANONYMOUS"
        : typeSpec.kind.name() + " " + typeSpec.name;
    appendLine("Type " + header);
    depth++;
    visitTypeMembers(typeSpec);
    depth--;
  }

  @Override public void visitMethodSpec(MethodSpec methodSpec) {
    appendIndent();
    if (methodSpec.isConstructor()) {
      out.append("Constructor\n");
    } else {
      out.append("Method ").append(methodSpec.name).append(" -> ");
      methodSpec.returnType.accept(this);
      out.append('\n');
    }
    depth++;
    visitAll(methodSpec.annotations);
    visitAll(methodSpec.parameters);
    if (!methodSpec.code.isEmpty()) {
      methodSpec.code.accept(this);
    }
    depth--;
  }

  @Override public void visitFieldSpec(FieldSpec fieldSpec) {
    appendIndent();
    out.append("Field ").append(fieldSpec.name).append(": ");
    fieldSpec.type.accept(this);
    out.append('\n');
    if (!fieldSpec.annotations.isEmpty()) {
      depth++;
      visitAll(fieldSpec.annotations);
      depth--;
    }
  }

  @Override public void visitParameterSpec(ParameterSpec parameterSpec) {
    appendIndent();
    out.append("Parameter ").append(parameterSpec.name).append(": ");
    parameterSpec.type.accept(this);
    out.append('\n');
    if (!parameterSpec.annotations.isEmpty()) {
      depth++;
      visitAll(parameterSpec.annotations);
      depth--;
    }
  }

  @Override public void visitAnnotationSpec(AnnotationSpec annotationSpec) {
    appendIndent();
    out.append('@');
    annotationSpec.type.accept(this);
    if (!annotationSpec.members.isEmpty()) {
      out.append(" (members: ")
          .append(String.join(", ", annotationSpec.members.keySet()))
          .append(')');
    }
    out.append('\n');
  }

  @Override public void visitCodeBlock(CodeBlock codeBlock) {
    appendLine("CodeBlock (parts=" + codeBlock.formatParts().size()
        + ", args=" + codeBlock.args().size() + ")");
  }

  @Override public void visitTypeName(TypeName typeName) {
    out.append(typeName.keyword());
  }

  @Override public void visitClassName(ClassName className) {
    out.append(className.canonicalName());
  }

  @Override public void visitParameterizedTypeName(ParameterizedTypeName typeName) {
    typeName.rawType.accept(this);
    if (typeName.typeArguments.isEmpty()) {
      return;
    }
    out.append('<');
    boolean first = true;
    for (TypeName argument : typeName.typeArguments) {
      if (!first) {
        out.append(", ");
      }
      argument.accept(this);
      first = false;
    }
    out.append('>');
  }

  @Override public void visitArrayTypeName(ArrayTypeName typeName) {
    typeName.componentType.accept(this);
    out.append("[]");
  }

  @Override public void visitTypeVariableName(TypeVariableName typeName) {
    out.append(typeName.name);
  }

  @Override public void visitWildcardTypeName(WildcardTypeName typeName) {
    if (typeName.lowerBounds.size() == 1) {
      out.append("? super ");
      typeName.lowerBounds.get(0).accept(this);
    } else if (typeName.upperBounds.get(0).equals(TypeName.OBJECT)) {
      out.append('?');
    } else {
      out.append("? extends ");
      typeName.upperBounds.get(0).accept(this);
    }
  }

  private void visitTypeMembers(TypeSpec typeSpec) {
    visitAll(typeSpec.annotations);
    for (Map.Entry<String, TypeSpec> entry : typeSpec.enumConstants.entrySet()) {
      appendLine("EnumConstant " + entry.getKey());
    }
    visitAll(typeSpec.fieldSpecs);
    visitAll(typeSpec.methodSpecs);
    visitAll(typeSpec.typeSpecs);
  }

  private void visitAll(List<? extends CodeElement> elements) {
    for (CodeElement element : elements) {
      element.accept(this);
    }
  }

  private void appendLine(String line) {
    appendIndent();
    out.append(line).append('\n');
  }

  private void appendIndent() {
    for (int i = 0; i < depth; i++) {
      out.append("  ");
    }
  }
}
