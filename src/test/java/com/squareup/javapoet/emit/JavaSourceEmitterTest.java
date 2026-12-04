package com.squareup.javapoet.emit;

import com.squareup.javapoet.CodeBlock;
import com.squareup.javapoet.format.FormattingWriter;

import java.util.Collections;

import org.junit.Test;

import static com.google.common.truth.Truth.assertThat;

public final class JavaSourceEmitterTest {
  @Test public void emptyLineInJavaDocDosEndings() {
    CodeBlock javadocCodeBlock = CodeBlock.of("A\r\n\r\nB\r\n");
    StringBuilder out = new StringBuilder();
    JavaSourceEmitter emitter = new JavaSourceEmitter(
        new FormattingWriter(out, "  "),
        new ImportManager(Collections.emptyMap(), Collections.emptySet(), Collections.emptySet()),
        new TypeEmissionStrategyFactory());
    emitter.emitJavadoc(javadocCodeBlock);
    assertThat(out.toString()).isEqualTo(
        "/**\n"
            + " * A\n"
            + " *\n"
            + " * B\n"
            + " */\n");
  }
}
