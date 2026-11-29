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
package com.squareup.javapoet.parser;

import static com.squareup.javapoet.util.PoetUtils.checkNotNull;

/**
 * Immutable lexical token produced by {@link FormatTokenParser}.
 */
public final class FormatToken {
    private static final int NO_INDEX = -1;

    private final FormatTokenType type;
    private final String formatPart;
    private final char placeholderChar;
    private final int argumentIndex;
    private final String argumentName;
    private final String rawPlaceholder;

    private FormatToken(FormatTokenType type, String formatPart, char placeholderChar,
                        int argumentIndex, String argumentName, String rawPlaceholder) {
        this.type = checkNotNull(type, "type == null");
        this.formatPart = checkNotNull(formatPart, "formatPart == null");
        this.placeholderChar = placeholderChar;
        this.argumentIndex = argumentIndex;
        this.argumentName = argumentName;
        this.rawPlaceholder = rawPlaceholder;
    }

    public static FormatToken literal(String text) {
        return new FormatToken(FormatTokenType.LITERAL, text, '\0', NO_INDEX, null, null);
    }

    public static FormatToken noArg(FormatTokenType type) {
        return new FormatToken(type, type.formatPart(), '\0', NO_INDEX, null, null);
    }

    public static FormatToken relative(FormatTokenType type, char placeholderChar) {
        String part = "$" + placeholderChar;
        return new FormatToken(type, part, placeholderChar, NO_INDEX, null, part);
    }

    public static FormatToken indexed(
            FormatTokenType type, char placeholderChar, int argumentIndex, String rawPlaceholder) {
        return new FormatToken(
                type, "$" + placeholderChar, placeholderChar, argumentIndex, null, rawPlaceholder);
    }

    public static FormatToken named(
            FormatTokenType type, char placeholderChar, String argumentName) {
        return new FormatToken(
                type, "$" + placeholderChar, placeholderChar, NO_INDEX, argumentName, null);
    }

    public FormatTokenType type() {
        return type;
    }

    public String formatPart() {
        return formatPart;
    }

    public char placeholderChar() {
        return placeholderChar;
    }

    public int argumentIndex() {
        return argumentIndex;
    }

    public String argumentName() {
        return argumentName;
    }

    public String rawPlaceholder() {
        return rawPlaceholder;
    }

    public boolean isIndexed() {
        return argumentIndex != NO_INDEX || (rawPlaceholder != null && rawPlaceholder.length() > 2);
    }

    public boolean requiresArgument() {
        return argumentName != null || type.requiresArgument();
    }

    @Override public String toString() {
        return "FormatToken{" + type + ", '" + formatPart + "'}";
    }
}
