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
package com.squareup.javapoet.format;

import java.io.IOException;
import java.util.regex.Pattern;

import static com.squareup.javapoet.util.PoetUtils.checkArgument;
import static com.squareup.javapoet.util.PoetUtils.checkNotNull;
import static com.squareup.javapoet.util.PoetUtils.checkState;

/**
 * Manages lazy indentation, Javadoc/comment prefixes, statement line wrapping, and column limits.
 */
public final class FormattingWriter {
  private static final int DEFAULT_COLUMN_LIMIT = 100;
  private static final Pattern LINE_BREAKING_PATTERN = Pattern.compile("\\R");

  private final String indent;
  private final LineWrapper out;
  private int indentLevel;
  private boolean javadoc;
  private boolean comment;
  private boolean trailingNewline;
  private int statementLine = -1;

  public FormattingWriter(Appendable out, String indent) {
    this(out, indent, DEFAULT_COLUMN_LIMIT);
  }

  public FormattingWriter(Appendable out, String indent, int columnLimit) {
    this.indent = checkNotNull(indent, "indent == null");
    this.out = new LineWrapper(out, indent, columnLimit);
  }

  public String indentString() {
    return indent;
  }

  public boolean isInJavadoc() {
    return javadoc;
  }

  public void indent() {
    indent(1);
  }

  public void indent(int levels) {
    indentLevel += levels;
  }

  public void unindent() {
    unindent(1);
  }

  public void unindent(int levels) {
    checkArgument(indentLevel - levels >= 0, "cannot unindent %s from %s", levels, indentLevel);
    indentLevel -= levels;
  }

  public void enterStatement() {
    checkState(statementLine == -1, "statement enter $[ followed by statement enter $[");
    statementLine = 0;
  }

  public void exitStatement() {
    checkState(statementLine != -1, "statement exit $] has no matching statement enter $[");
    if (statementLine > 0) {
      unindent(2);
    }
    statementLine = -1;
  }

  public int stashStatementLine() {
    int previous = statementLine;
    statementLine = -1;
    return previous;
  }

  public void restoreStatementLine(int previous) {
    statementLine = previous;
  }

  public void beginComment() {
    trailingNewline = true;
    comment = true;
  }

  public void endComment() {
    comment = false;
  }

  public void beginJavadoc() throws IOException {
    emitAndIndent("/**\n");
    javadoc = true;
  }

  public void endJavadocMode() {
    javadoc = false;
  }

  public void wrappingSpace() throws IOException {
    out.wrappingSpace(indentLevel + 2);
  }

  public void zeroWidthSpace() throws IOException {
    out.zeroWidthSpace(indentLevel + 2);
  }

  public void ensureTrailingNewline() throws IOException {
    if (out.lastChar() != '\n') {
      emitAndIndent("\n");
    }
  }

  /** Writes {@code s} applying lazy indentation and active Javadoc or comment prefixes. */
  public void emitAndIndent(String s) throws IOException {
    boolean first = true;
    for (String line : LINE_BREAKING_PATTERN.split(s, -1)) {
      if (!first) {
        writeLineBreak();
      }
      first = false;
      if (line.isEmpty()) {
        continue;
      }
      if (trailingNewline) {
        writeLinePrefix();
      }
      out.append(line);
      trailingNewline = false;
    }
  }

  private void writeLineBreak() throws IOException {
    if ((javadoc || comment) && trailingNewline) {
      emitIndentation();
      out.append(javadoc ? " *" : "//");
    }
    out.append("\n");
    trailingNewline = true;
    advanceStatementLine();
  }

  private void writeLinePrefix() throws IOException {
    emitIndentation();
    if (javadoc) {
      out.append(" * ");
    } else if (comment) {
      out.append("// ");
    }
  }

  private void advanceStatementLine() {
    if (statementLine == -1) {
      return;
    }
    if (statementLine == 0) {
      indent(2);
    }
    statementLine++;
  }

  private void emitIndentation() throws IOException {
    for (int i = 0; i < indentLevel; i++) {
      out.append(indent);
    }
  }
}
