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
import com.squareup.javapoet.ClassName;
import com.squareup.javapoet.CodeBlock;
import com.squareup.javapoet.TypeName;
import com.squareup.javapoet.TypeSpec;
import com.squareup.javapoet.format.FormattingWriter;
import com.squareup.javapoet.parser.FormatTokenType;

import java.io.IOException;
import java.util.List;

import static com.squareup.javapoet.util.PoetUtils.checkState;
import static com.squareup.javapoet.util.PoetUtils.stringLiteralWithDoubleQuotes;

/**
 * Interprets {@link CodeBlock} format tokens and coordinates formatting and static imports.
 */
final class CodeBlockEmitter {
  private final FormattingWriter writer;
  private final ImportManager imports;
  private final JavaSourceEmitter emitter;

  CodeBlockEmitter(
      FormattingWriter writer, ImportManager imports, JavaSourceEmitter emitter) {
    this.writer = writer;
    this.imports = imports;
    this.emitter = emitter;
  }

  void emit(CodeBlock codeBlock, boolean ensureTrailingNewline) throws IOException {
    int argIndex = 0;
    ClassName deferredType = null;
    List<String> parts = codeBlock.formatParts();
    List<Object> args = codeBlock.args();

    for (int i = 0; i < parts.size(); i++) {
      String part = parts.get(i);
      FormatTokenType tokenType = FormatTokenType.fromFormatPart(part);
      if (tokenType == FormatTokenType.TYPE_ARG) {
        TypeName typeName = (TypeName) args.get(argIndex++);
        deferredType = emitOrDeferType(typeName, parts, i, deferredType);
      } else if (tokenType == FormatTokenType.LITERAL) {
        deferredType = emitLiteralPart(part, deferredType);
      } else if (tokenType.requiresArgument()) {
        emitValueArg(tokenType, args.get(argIndex++));
      } else {
        emitControlToken(tokenType);
      }
    }

    if (ensureTrailingNewline) {
      writer.ensureTrailingNewline();
    }
  }

  private ClassName emitOrDeferType(
      TypeName typeName, List<String> parts, int index, ClassName deferredType) {
    if (canDeferStaticImport(typeName, parts, index)) {
      checkState(deferredType == null, "pending type for static import?!");
      return (ClassName) typeName;
    }
    typeName.accept(emitter);
    return deferredType;
  }

  private boolean canDeferStaticImport(TypeName typeName, List<String> parts, int index) {
    if (!(typeName instanceof ClassName) || index + 1 >= parts.size()) {
      return false;
    }
    String nextPart = parts.get(index + 1);
    return !nextPart.startsWith("$")
        && imports.hasStaticImportClass(((ClassName) typeName).canonicalName());
  }

  private ClassName emitLiteralPart(String part, ClassName deferredType) throws IOException {
    if (deferredType != null) {
      if (part.startsWith(".")) {
        String member = imports.resolveStaticImportMember(deferredType.canonicalName(), part);
        if (member != null) {
          writer.emitAndIndent(member);
          return null;
        }
      }
      deferredType.accept(emitter);
    }
    writer.emitAndIndent(part);
    return null;
  }

  private void emitValueArg(FormatTokenType tokenType, Object arg) throws IOException {
    switch (tokenType) {
      case LITERAL_ARG:
        emitLiteralArg(arg);
        break;
      case NAME_ARG:
        writer.emitAndIndent((String) arg);
        break;
      case STRING_ARG:
        String value = (String) arg;
        writer.emitAndIndent(value != null
            ? stringLiteralWithDoubleQuotes(value, writer.indentString())
            : "null");
        break;
      default:
        throw new IllegalArgumentException("Unexpected value token: " + tokenType);
    }
  }

  private void emitLiteralArg(Object arg) throws IOException {
    if (arg instanceof TypeSpec) {
      emitter.emitEmbeddedTypeSpec((TypeSpec) arg);
    } else if (arg instanceof AnnotationSpec) {
      emitter.emitInlineAnnotation((AnnotationSpec) arg);
    } else if (arg instanceof CodeBlock) {
      emit((CodeBlock) arg, false);
    } else {
      writer.emitAndIndent(String.valueOf(arg));
    }
  }

  private void emitControlToken(FormatTokenType tokenType) throws IOException {
    switch (tokenType) {
      case DOLLAR_ESCAPE:
        writer.emitAndIndent("$");
        break;
      case INDENT:
        writer.indent();
        break;
      case UNINDENT:
        writer.unindent();
        break;
      case STATEMENT_START:
        writer.enterStatement();
        break;
      case STATEMENT_END:
        writer.exitStatement();
        break;
      case WRAPPING_SPACE:
        writer.wrappingSpace();
        break;
      case ZERO_WIDTH_SPACE:
        writer.zeroWidthSpace();
        break;
      default:
        throw new IllegalArgumentException("Unexpected control token: " + tokenType);
    }
  }
}
