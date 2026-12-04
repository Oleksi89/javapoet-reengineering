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

import com.squareup.javapoet.CodeElement;
import com.squareup.javapoet.CodeEmitterProvider;
import com.squareup.javapoet.JavaFile;
import com.squareup.javapoet.format.FormattingWriter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Collections;

/**
 * Default {@link CodeEmitterProvider} loaded via {@link java.util.ServiceLoader}.
 */
public final class DefaultCodeEmitterProvider implements CodeEmitterProvider {
  private static final Appendable NULL_APPENDABLE = new Appendable() {
    @Override public Appendable append(CharSequence charSequence) {
      return this;
    }

    @Override public Appendable append(CharSequence charSequence, int start, int end) {
      return this;
    }

    @Override public Appendable append(char c) {
      return this;
    }
  };

  private final TypeEmissionStrategyFactory strategyFactory = new TypeEmissionStrategyFactory();

  @Override public void writeJavaFile(JavaFile file, Appendable out) throws IOException {
    try {
      ImportManager collectorImports = new ImportManager(
          Collections.emptyMap(), file.staticImports(), file.alwaysQualify());
      JavaSourceEmitter collector = new JavaSourceEmitter(
          new FormattingWriter(NULL_APPENDABLE, file.indent()),
          collectorImports,
          strategyFactory);
      file.accept(collector);

      ImportManager emitImports = new ImportManager(
          collectorImports.suggestedImports(), file.staticImports(), file.alwaysQualify());
      JavaSourceEmitter emitter = new JavaSourceEmitter(
          new FormattingWriter(out, file.indent()),
          emitImports,
          strategyFactory);
      file.accept(emitter);
    } catch (UncheckedIOException e) {
      throw e.getCause();
    }
  }

  @Override public String formatElement(CodeElement element) {
    StringBuilder out = new StringBuilder();
    if (element instanceof JavaFile) {
      try {
        writeJavaFile((JavaFile) element, out);
        return out.toString();
      } catch (IOException e) {
        throw new AssertionError(e);
      }
    }
    ImportManager imports = new ImportManager(
        Collections.emptyMap(), Collections.emptySet(), Collections.emptySet());
    JavaSourceEmitter emitter = new JavaSourceEmitter(
        new FormattingWriter(out, "  "),
        imports,
        strategyFactory);
    element.accept(emitter);
    return out.toString();
  }
}
