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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.squareup.javapoet.util.PoetUtils.checkArgument;
import static com.squareup.javapoet.util.PoetUtils.checkNotNull;

/**
 * Lexical parser for JavaPoet positional, indexed, and named code block format templates.
 */
public final class FormatTokenParser {
    private static final Pattern NAMED_ARGUMENT =
            Pattern.compile("\\$(?<argumentName>[\\w_]+):(?<typeChar>[\\w]).*");
    private static final Pattern LOWERCASE = Pattern.compile("[a-z]+[\\w_]*");

    private FormatTokenParser() {
    }

    public static boolean isValidArgumentName(String argumentName) {
        return argumentName != null && LOWERCASE.matcher(argumentName).matches();
    }

    /**
     * Parses a template containing relative or indexed placeholders.
     */
    public static List<FormatToken> parsePositional(String format) {
        checkNotNull(format, "format == null");
        List<FormatToken> tokens = new ArrayList<>();
        int pos = 0;
        while (pos < format.length()) {
            if (format.charAt(pos) != '$') {
                int nextPos = nextDollarOrEnd(format, pos + 1);
                tokens.add(FormatToken.literal(format.substring(pos, nextPos)));
                pos = nextPos;
            } else {
                pos = readPositionalPlaceholder(format, pos + 1, tokens);
            }
        }
        return Collections.unmodifiableList(tokens);
    }

    /**
     * Parses a template containing named placeholders such as {@code $name:T}.
     */
    public static List<FormatToken> parseNamed(String format) {
        checkNotNull(format, "format == null");
        List<FormatToken> tokens = new ArrayList<>();
        int pos = 0;
        while (pos < format.length()) {
            int nextPos = format.indexOf('$', pos);
            if (nextPos == -1) {
                tokens.add(FormatToken.literal(format.substring(pos)));
                break;
            }
            if (pos != nextPos) {
                tokens.add(FormatToken.literal(format.substring(pos, nextPos)));
                pos = nextPos;
            }
            pos = readNamedPlaceholder(format, pos, tokens);
        }
        return Collections.unmodifiableList(tokens);
    }

    private static int nextDollarOrEnd(String format, int start) {
        int next = format.indexOf('$', start);
        return next == -1 ? format.length() : next;
    }

    private static int readPositionalPlaceholder(
            String format, int start, List<FormatToken> tokens) {
        int pos = start;
        char c;
        do {
            checkArgument(pos < format.length(), "dangling format characters in '%s'", format);
            c = format.charAt(pos++);
        } while (c >= '0' && c <= '9');

        int indexEnd = pos - 1;
        FormatTokenType tokenType = FormatTokenType.fromPlaceholderChar(c);
        if (tokenType.isNoArg()) {
            checkArgument(start == indexEnd,
                    "$$, $>, $<, $[, $], $W, and $Z may not have an index");
            tokens.add(FormatToken.noArg(tokenType));
        } else if (start < indexEnd) {
            int index = Integer.parseInt(format.substring(start, indexEnd)) - 1;
            String raw = format.substring(start - 1, indexEnd + 1);
            tokens.add(FormatToken.indexed(tokenType, c, index, raw));
        } else {
            tokens.add(FormatToken.relative(tokenType, c));
        }
        return pos;
    }

    private static int readNamedPlaceholder(String format, int pos, List<FormatToken> tokens) {
        Matcher matcher = matchNamedArgument(format, pos);
        if (matcher != null) {
            String argumentName = matcher.group("argumentName");
            char formatChar = matcher.group("typeChar").charAt(0);
            FormatTokenType tokenType = FormatTokenType.fromPlaceholderChar(formatChar);
            tokens.add(FormatToken.named(tokenType, formatChar, argumentName));
            return pos + matcher.regionEnd();
        }

        checkArgument(pos < format.length() - 1, "dangling $ at end");
        char nextChar = format.charAt(pos + 1);
        FormatTokenType tokenType = FormatTokenType.fromPlaceholderChar(nextChar);
        checkArgument(tokenType.isNoArg(),
                "unknown format $%s at %s in '%s'", nextChar, pos + 1, format);
        tokens.add(FormatToken.noArg(tokenType));
        return pos + 2;
    }

    private static Matcher matchNamedArgument(String format, int pos) {
        int colon = format.indexOf(':', pos);
        if (colon == -1) {
            return null;
        }
        int endIndex = Math.min(colon + 2, format.length());
        Matcher matcher = NAMED_ARGUMENT.matcher(format.substring(pos, endIndex));
        return matcher.lookingAt() ? matcher : null;
    }
}
