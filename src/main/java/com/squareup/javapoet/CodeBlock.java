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

import com.squareup.javapoet.parser.FormatToken;
import com.squareup.javapoet.parser.FormatTokenParser;
import com.squareup.javapoet.util.PoetUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collector;
import java.util.stream.StreamSupport;

import static com.squareup.javapoet.util.PoetUtils.checkArgument;

/**
 * A fragment of a .java file, potentially containing declarations, statements, and documentation.
 * Code blocks are not necessarily well-formed Java code, and are not validated. This class assumes
 * javac will check correctness later!
 *
 * <p>Code blocks support placeholders like {@link java.text.Format}. Where {@link String#format}
 * uses percent {@code %} to reference target values, this class uses dollar sign {@code $} and has
 * its own set of permitted placeholders:
 *
 * <ul>
 *   <li>{@code $L} emits a <em>literal</em> value with no escaping. Arguments for literals may be
 *       strings, primitives, {@linkplain TypeSpec type declarations}, {@linkplain AnnotationSpec
 *       annotations} and even other code blocks.
 *   <li>{@code $N} emits a <em>name</em>, using name collision avoidance where necessary. Arguments
 *       for names may be strings (actually any {@linkplain CharSequence character sequence}),
 *       {@linkplain ParameterSpec parameters}, {@linkplain FieldSpec fields}, {@linkplain
 *       MethodSpec methods}, and {@linkplain TypeSpec types}.
 *   <li>{@code $S} escapes the value as a <em>string</em>, wraps it with double quotes, and emits
 *       that. For example, {@code 6" sandwich} is emitted {@code "6\" sandwich"}.
 *   <li>{@code $T} emits a <em>type</em> reference. Types will be imported if possible. Arguments
 *       for types may be {@linkplain Class classes}, {@linkplain javax.lang.model.type.TypeMirror
 * ,*       type mirrors}, and {@linkplain javax.lang.model.element.Element elements}.
 *   <li>{@code $$} emits a dollar sign.
 *   <li>{@code $W} emits a space or a newline, depending on its position on the line. This prefers
 *       to wrap lines before 100 columns.
 *   <li>{@code $Z} acts as a zero-width space. This prefers to wrap lines before 100 columns.
 *   <li>{@code $>} increases the indentation level.
 *   <li>{@code $<} decreases the indentation level.
 *   <li>{@code $[} begins a statement. For multiline statements, every line after the first line
 *       is double-indented.
 *   <li>{@code $]} ends a statement.
 * </ul>
 */
public final class CodeBlock {
  /**
   * A heterogeneous list containing string literals and value placeholders.
   */
  final List<String> formatParts;
  final List<Object> args;

  private CodeBlock(Builder builder) {
    this.formatParts = PoetUtils.immutableList(builder.formatParts);
    this.args = PoetUtils.immutableList(builder.args);
  }

  public List<String> formatParts() {
    return formatParts;
  }

  public List<Object> args() {
    return args;
  }

  public boolean isEmpty() {
    return formatParts.isEmpty();
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (o == null) return false;
    if (getClass() != o.getClass()) return false;
    return toString().equals(o.toString());
  }

  @Override
  public int hashCode() {
    return toString().hashCode();
  }

  @Override
  public String toString() {
    StringBuilder out = new StringBuilder();
    try {
      new CodeWriter(out).emit(this);
      return out.toString();
    } catch (IOException e) {
      throw new AssertionError();
    }
  }

  public static CodeBlock of(String format, Object... args) {
    return new Builder().add(format, args).build();
  }

  /**
   * Joins {@code codeBlocks} into a single {@link CodeBlock}, each separated by {@code separator}.
   * For example, joining {@code String s}, {@code Object o} and {@code int i} using {@code ", "}
   * would produce {@code String s, Object o, int i}.
   */
  public static CodeBlock join(Iterable<CodeBlock> codeBlocks, String separator) {
    return StreamSupport.stream(codeBlocks.spliterator(), false).collect(joining(separator));
  }

  /**
   * A {@link Collector} implementation that joins {@link CodeBlock} instances together into one
   * separated by {@code separator}. For example, joining {@code String s}, {@code Object o} and
   * {@code int i} using {@code ", "} would produce {@code String s, Object o, int i}.
   */
  public static Collector<CodeBlock, ?, CodeBlock> joining(String separator) {
    return Collector.of(
        () -> new CodeBlockJoiner(separator, builder()),
        CodeBlockJoiner::add,
        CodeBlockJoiner::merge,
        CodeBlockJoiner::join);
  }

  /**
   * A {@link Collector} implementation that joins {@link CodeBlock} instances together into one
   * separated by {@code separator}. For example, joining {@code String s}, {@code Object o} and
   * {@code int i} using {@code ", "} would produce {@code String s, Object o, int i}.
   */
  public static Collector<CodeBlock, ?, CodeBlock> joining(
      String separator, String prefix, String suffix) {
    Builder builder = builder().add("$N", prefix);
    return Collector.of(
        () -> new CodeBlockJoiner(separator, builder),
        CodeBlockJoiner::add,
        CodeBlockJoiner::merge,
        joiner -> {
          builder.add(CodeBlock.of("$N", suffix));
          return joiner.join();
        });
  }

  public static Builder builder() {
    return new Builder();
  }

  public Builder toBuilder() {
    Builder builder = new Builder();
    builder.formatParts.addAll(formatParts);
    builder.args.addAll(args);
    return builder;
  }

  public static final class Builder {
    final List<String> formatParts = new ArrayList<>();
    final List<Object> args = new ArrayList<>();

    private Builder() {
    }

    public boolean isEmpty() {
      return formatParts.isEmpty();
    }

    /**
     * Adds code using named arguments.
     *
     * <p>Named arguments specify their name after the '$' followed by : and the corresponding type
     * character. Argument names consist of characters in {@code a-z, A-Z, 0-9, and _} and must
     * start with a lowercase character.
     */
    public Builder addNamed(String format, Map<String, ?> arguments) {
      for (String argument : arguments.keySet()) {
        checkArgument(FormatTokenParser.isValidArgumentName(argument),
            "argument '%s' must start with a lowercase character", argument);
      }

      List<FormatToken> tokens = FormatTokenParser.parseNamed(format);
      for (FormatToken token : tokens) {
        bindNamedToken(format, token, arguments);
      }
      return this;
    }

    private void bindNamedToken(String format, FormatToken token, Map<String, ?> arguments) {
      if (!token.requiresArgument()) {
        formatParts.add(token.formatPart());
        return;
      }
      String argumentName = token.argumentName();
      checkArgument(arguments.containsKey(argumentName),
          "Missing named argument for $%s", argumentName);
      Object converted = ArgumentConverter.convert(
          format, token.placeholderChar(), arguments.get(argumentName));
      this.args.add(converted);
      formatParts.add(token.formatPart());
    }

    /**
     * Add code with positional or relative arguments.
     *
     * <p>Relative arguments map 1:1 with the placeholders in the format string.
     *
     * <p>Positional arguments use an index after the placeholder to identify which argument index
     * to use. For example, for a literal to reference the 3rd argument: "$3L" (1 based index).
     */
    public Builder add(String format, Object... args) {
      List<FormatToken> tokens = FormatTokenParser.parsePositional(format);
      PositionalBindingState state = new PositionalBindingState(args.length);

      for (FormatToken token : tokens) {
        bindPositionalToken(format, token, args, state);
      }
      state.verifyAllArgumentsUsed(args.length);
      return this;
    }

    private void bindPositionalToken(
        String format, FormatToken token, Object[] args, PositionalBindingState state) {
      if (!token.requiresArgument()) {
        formatParts.add(token.formatPart());
        return;
      }
      int index = state.resolveIndex(token, args.length);
      this.args.add(ArgumentConverter.convert(format, token.placeholderChar(), args[index]));
      formatParts.add(token.formatPart());
    }

    /**
     * Begins a control flow construct such as {@code if (foo == 5)}.
     *
     * @param controlFlow the control flow construct without braces or newline characters.
     */
    public Builder beginControlFlow(String controlFlow, Object... args) {
      add(controlFlow + " {\n", args);
      indent();
      return this;
    }

    /**
     * Continues a control flow construct such as {@code else if (foo == 10)}.
     *
     * @param controlFlow the control flow construct without braces or newline characters.
     */
    public Builder nextControlFlow(String controlFlow, Object... args) {
      unindent();
      add("} " + controlFlow + " {\n", args);
      indent();
      return this;
    }

    public Builder endControlFlow() {
      unindent();
      add("}\n");
      return this;
    }

    /**
     * Ends a control flow construct with a trailing clause such as {@code while (foo == 20)}.
     *
     * @param controlFlow the trailing clause for do/while control flows.
     */
    public Builder endControlFlow(String controlFlow, Object... args) {
      unindent();
      add("} " + controlFlow + ";\n", args);
      return this;
    }

    public Builder addStatement(String format, Object... args) {
      add("$[");
      add(format, args);
      add(";\n$]");
      return this;
    }

    public Builder addStatement(CodeBlock codeBlock) {
      return addStatement("$L", codeBlock);
    }

    public Builder add(CodeBlock codeBlock) {
      formatParts.addAll(codeBlock.formatParts);
      args.addAll(codeBlock.args);
      return this;
    }

    public Builder indent() {
      this.formatParts.add("$>");
      return this;
    }

    public Builder unindent() {
      this.formatParts.add("$<");
      return this;
    }

    public Builder clear() {
      formatParts.clear();
      args.clear();
      return this;
    }

    public CodeBlock build() {
      return new CodeBlock(this);
    }
  }

  private static final class PositionalBindingState {
    private final int[] indexedCounts;
    private boolean hasRelative;
    private boolean hasIndexed;
    private int relativeCount;

    PositionalBindingState(int argCount) {
      this.indexedCounts = new int[argCount];
    }

    int resolveIndex(FormatToken token, int argCount) {
      int index;
      if (token.isIndexed()) {
        index = token.argumentIndex();
        hasIndexed = true;
      } else {
        index = relativeCount;
        hasRelative = true;
        relativeCount++;
      }

      checkArgument(index >= 0 && index < argCount,
          "index %d for '%s' not in range (received %s arguments)",
          index + 1, token.rawPlaceholder(), argCount);
      checkArgument(!hasIndexed || !hasRelative,
          "cannot mix indexed and positional parameters");

      if (token.isIndexed()) {
        indexedCounts[index]++;
      }
      return index;
    }

    void verifyAllArgumentsUsed(int argCount) {
      if (hasRelative) {
        checkArgument(relativeCount >= argCount,
            "unused arguments: expected %s, received %s", relativeCount, argCount);
      }
      if (hasIndexed) {
        verifyIndexedArgumentsUsed(argCount);
      }
    }

    private void verifyIndexedArgumentsUsed(int argCount) {
      List<String> unused = new ArrayList<>();
      for (int i = 0; i < argCount; i++) {
        if (indexedCounts[i] == 0) {
          unused.add("$" + (i + 1));
        }
      }
      String suffix = unused.size() == 1 ? "" : "s";
      checkArgument(unused.isEmpty(), "unused argument%s: %s", suffix, String.join(", ", unused));
    }
  }

  private static final class CodeBlockJoiner {
    private final String delimiter;
    private final Builder builder;
    private boolean first = true;

    CodeBlockJoiner(String delimiter, Builder builder) {
      this.delimiter = delimiter;
      this.builder = builder;
    }

    CodeBlockJoiner add(CodeBlock codeBlock) {
      if (!first) {
        builder.add(delimiter);
      }
      first = false;

      builder.add(codeBlock);
      return this;
    }

    CodeBlockJoiner merge(CodeBlockJoiner other) {
      CodeBlock otherBlock = other.builder.build();
      if (!otherBlock.isEmpty()) {
        add(otherBlock);
      }
      return this;
    }

    CodeBlock join() {
      return builder.build();
    }
  }
}
