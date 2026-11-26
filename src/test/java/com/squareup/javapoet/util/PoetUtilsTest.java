/*
 * Copyright (C) 2016 Square, Inc.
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
package com.squareup.javapoet.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PoetUtilsTest {
  @Test public void characterLiteral() {
    assertEquals("a", PoetUtils.characterLiteralWithoutSingleQuotes('a'));
    assertEquals("b", PoetUtils.characterLiteralWithoutSingleQuotes('b'));
    assertEquals("c", PoetUtils.characterLiteralWithoutSingleQuotes('c'));
    assertEquals("%", PoetUtils.characterLiteralWithoutSingleQuotes('%'));
    // common escapes
    assertEquals("\\b", PoetUtils.characterLiteralWithoutSingleQuotes('\b'));
    assertEquals("\\t", PoetUtils.characterLiteralWithoutSingleQuotes('\t'));
    assertEquals("\\n", PoetUtils.characterLiteralWithoutSingleQuotes('\n'));
    assertEquals("\\f", PoetUtils.characterLiteralWithoutSingleQuotes('\f'));
    assertEquals("\\r", PoetUtils.characterLiteralWithoutSingleQuotes('\r'));
    assertEquals("\"", PoetUtils.characterLiteralWithoutSingleQuotes('"'));
    assertEquals("\\'", PoetUtils.characterLiteralWithoutSingleQuotes('\''));
    assertEquals("\\\\", PoetUtils.characterLiteralWithoutSingleQuotes('\\'));
    // octal escapes
    assertEquals("\\u0000", PoetUtils.characterLiteralWithoutSingleQuotes('\0'));
    assertEquals("\\u0007", PoetUtils.characterLiteralWithoutSingleQuotes('\7'));
    assertEquals("?", PoetUtils.characterLiteralWithoutSingleQuotes('\77'));
    assertEquals("\\u007f", PoetUtils.characterLiteralWithoutSingleQuotes('\177'));
    assertEquals("¿", PoetUtils.characterLiteralWithoutSingleQuotes('\277'));
    assertEquals("ÿ", PoetUtils.characterLiteralWithoutSingleQuotes('\377'));
    // unicode escapes
    assertEquals("\\u0000", PoetUtils.characterLiteralWithoutSingleQuotes('\u0000'));
    assertEquals("\\u0001", PoetUtils.characterLiteralWithoutSingleQuotes('\u0001'));
    assertEquals("\\u0002", PoetUtils.characterLiteralWithoutSingleQuotes('\u0002'));
    assertEquals("€", PoetUtils.characterLiteralWithoutSingleQuotes('\u20AC'));
    assertEquals("☃", PoetUtils.characterLiteralWithoutSingleQuotes('\u2603'));
    assertEquals("♠", PoetUtils.characterLiteralWithoutSingleQuotes('\u2660'));
    assertEquals("♣", PoetUtils.characterLiteralWithoutSingleQuotes('\u2663'));
    assertEquals("♥", PoetUtils.characterLiteralWithoutSingleQuotes('\u2665'));
    assertEquals("♦", PoetUtils.characterLiteralWithoutSingleQuotes('\u2666'));
    assertEquals("✵", PoetUtils.characterLiteralWithoutSingleQuotes('\u2735'));
    assertEquals("✺", PoetUtils.characterLiteralWithoutSingleQuotes('\u273A'));
    assertEquals("／", PoetUtils.characterLiteralWithoutSingleQuotes('\uFF0F'));
  }

  @Test public void stringLiteral() {
    stringLiteral("abc");
    stringLiteral("♦♥♠♣");
    stringLiteral("€\\t@\\t$", "€\t@\t$", " ");
    stringLiteral("abc();\\n\"\n  + \"def();", "abc();\ndef();", " ");
    stringLiteral("This is \\\"quoted\\\"!", "This is \"quoted\"!", " ");
    stringLiteral("e^{i\\\\pi}+1=0", "e^{i\\pi}+1=0", " ");
  }

  void stringLiteral(String string) {
    stringLiteral(string, string, " ");
  }

  void stringLiteral(String expected, String value, String indent) {
    assertEquals("\"" + expected + "\"", PoetUtils.stringLiteralWithDoubleQuotes(value, indent));
  }
}
