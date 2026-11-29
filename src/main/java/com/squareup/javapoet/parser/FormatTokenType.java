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

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Token types recognized in JavaPoet format templates and serialized format parts.
 */
public enum FormatTokenType {
    LITERAL(null, '\0', false),
    LITERAL_ARG("$L", 'L', false),
    NAME_ARG("$N", 'N', false),
    STRING_ARG("$S", 'S', false),
    TYPE_ARG("$T", 'T', false),
    DOLLAR_ESCAPE("$$", '$', true),
    INDENT("$>", '>', true),
    UNINDENT("$<", '<', true),
    STATEMENT_START("$[", '[', true),
    STATEMENT_END("$]", ']', true),
    WRAPPING_SPACE("$W", 'W', true),
    ZERO_WIDTH_SPACE("$Z", 'Z', true),
    UNKNOWN_PLACEHOLDER(null, '\0', false);

    private static final Map<String, FormatTokenType> BY_PART;
    private static final Map<Character, FormatTokenType> BY_CHAR;

    static {
        Map<String, FormatTokenType> byPart = new HashMap<>();
        Map<Character, FormatTokenType> byChar = new HashMap<>();
        for (FormatTokenType type : values()) {
            if (type.formatPart != null) {
                byPart.put(type.formatPart, type);
                byChar.put(type.placeholderChar, type);
            }
        }
        BY_PART = Collections.unmodifiableMap(byPart);
        BY_CHAR = Collections.unmodifiableMap(byChar);
    }

    private final String formatPart;
    private final char placeholderChar;
    private final boolean noArg;

    FormatTokenType(String formatPart, char placeholderChar, boolean noArg) {
        this.formatPart = formatPart;
        this.placeholderChar = placeholderChar;
        this.noArg = noArg;
    }

    public String formatPart() {
        return formatPart;
    }

    public boolean isNoArg() {
        return noArg;
    }

    public boolean requiresArgument() {
        return !noArg && this != LITERAL;
    }

    public static FormatTokenType fromPlaceholderChar(char c) {
        FormatTokenType type = BY_CHAR.get(c);
        return type != null ? type : UNKNOWN_PLACEHOLDER;
    }

    public static FormatTokenType fromFormatPart(String part) {
        FormatTokenType type = BY_PART.get(part);
        return type != null ? type : LITERAL;
    }
}
