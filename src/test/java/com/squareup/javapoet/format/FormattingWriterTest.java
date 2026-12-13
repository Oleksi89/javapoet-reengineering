package com.squareup.javapoet.format;

import org.junit.Test;

import static com.google.common.truth.Truth.assertThat;
import static org.junit.Assert.fail;

public final class FormattingWriterTest {
  @Test public void omitsIndentationOnEmptyLines() throws Exception {
    StringBuilder out = new StringBuilder();
    FormattingWriter writer = new FormattingWriter(out, "  ");
    writer.indent();
    writer.emitAndIndent("int a = 1;\n\nint b = 2;\n");

    assertThat(out.toString()).isEqualTo("int a = 1;\n\n  int b = 2;\n");
  }

  @Test public void doubleIndentsMultilineStatements() throws Exception {
    StringBuilder out = new StringBuilder();
    FormattingWriter writer = new FormattingWriter(out, "  ");
    writer.enterStatement();
    writer.emitAndIndent("return foo\n+ bar;\n");
    writer.exitStatement();
    writer.emitAndIndent("next();\n");

    assertThat(out.toString()).isEqualTo("return foo\n    + bar;\nnext();\n");
  }

  @Test public void rejectsNegativeUnindent() {
    FormattingWriter writer = new FormattingWriter(new StringBuilder(), "  ");
    try {
      writer.unindent();
      fail();
    } catch (IllegalArgumentException expected) {
      assertThat(expected.getMessage()).contains("cannot unindent");
    }
  }
}
