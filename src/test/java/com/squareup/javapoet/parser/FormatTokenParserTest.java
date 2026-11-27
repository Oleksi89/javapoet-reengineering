package com.squareup.javapoet.parser;

import java.util.List;

import org.junit.Test;

import static com.google.common.truth.Truth.assertThat;

public final class FormatTokenParserTest {
  @Test public void parsePositionalMixedLiteralAndPlaceholders() {
    List<FormatToken> tokens = FormatTokenParser.parsePositional("return $1T.$2N($S)$$");
    assertThat(tokens).hasSize(8);
    assertThat(tokens.get(0).type()).isEqualTo(FormatTokenType.LITERAL);
    assertThat(tokens.get(0).formatPart()).isEqualTo("return ");
    assertThat(tokens.get(1).type()).isEqualTo(FormatTokenType.TYPE_ARG);
    assertThat(tokens.get(1).argumentIndex()).isEqualTo(0);
    assertThat(tokens.get(2).type()).isEqualTo(FormatTokenType.LITERAL);
    assertThat(tokens.get(2).formatPart()).isEqualTo(".");
    assertThat(tokens.get(3).type()).isEqualTo(FormatTokenType.NAME_ARG);
    assertThat(tokens.get(3).argumentIndex()).isEqualTo(1);
    assertThat(tokens.get(4).type()).isEqualTo(FormatTokenType.LITERAL);
    assertThat(tokens.get(4).formatPart()).isEqualTo("(");
    assertThat(tokens.get(5).type()).isEqualTo(FormatTokenType.STRING_ARG);
    assertThat(tokens.get(5).isIndexed()).isFalse();
    assertThat(tokens.get(6).type()).isEqualTo(FormatTokenType.LITERAL);
    assertThat(tokens.get(6).formatPart()).isEqualTo(")");
    assertThat(tokens.get(7).type()).isEqualTo(FormatTokenType.DOLLAR_ESCAPE);
    assertThat(tokens.get(7).formatPart()).isEqualTo("$$");
  }

  @Test public void parseNamedTemplate() {
    List<FormatToken> tokens = FormatTokenParser.parseNamed("$type:T $name:N = $value:L;$W");
    assertThat(tokens).hasSize(7);
    assertThat(tokens.get(0).argumentName()).isEqualTo("type");
    assertThat(tokens.get(0).type()).isEqualTo(FormatTokenType.TYPE_ARG);
    assertThat(tokens.get(2).argumentName()).isEqualTo("name");
    assertThat(tokens.get(4).argumentName()).isEqualTo("value");
    assertThat(tokens.get(6).type()).isEqualTo(FormatTokenType.WRAPPING_SPACE);
  }

  @Test public void validAndInvalidArgumentNames() {
    assertThat(FormatTokenParser.isValidArgumentName("fooBar_1")).isTrue();
    assertThat(FormatTokenParser.isValidArgumentName("Foo")).isFalse();
    assertThat(FormatTokenParser.isValidArgumentName("_foo")).isFalse();
    assertThat(FormatTokenParser.isValidArgumentName(null)).isFalse();
  }
}