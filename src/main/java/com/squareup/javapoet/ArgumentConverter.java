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

import java.lang.reflect.Type;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import javax.lang.model.element.Element;
import javax.lang.model.type.TypeMirror;

/**
 * Converts placeholder arguments for {@link CodeBlock} using per-placeholder strategies.
 */
final class ArgumentConverter {
    private interface ConversionStrategy {
        Object convert(Object arg);
    }

    private static final Map<Character, ConversionStrategy> STRATEGIES = buildStrategies();

    private ArgumentConverter() {
    }

    private static Map<Character, ConversionStrategy> buildStrategies() {
        Map<Character, ConversionStrategy> map = new HashMap<>();
        map.put('L', ArgumentConverter::toLiteral);
        map.put('S', ArgumentConverter::toStringValue);
        map.put('N', ArgumentConverter::toName);
        map.put('T', ArgumentConverter::toType);
        return Collections.unmodifiableMap(map);
    }

    static Object convert(String format, char placeholder, Object arg) {
        ConversionStrategy strategy = STRATEGIES.get(placeholder);
        if (strategy == null) {
            throw new IllegalArgumentException(String.format("invalid format string: '%s'", format));
        }
        return strategy.convert(arg);
    }

    private static Object toLiteral(Object arg) {
        return arg;
    }

    private static String toStringValue(Object arg) {
        return arg != null ? String.valueOf(arg) : null;
    }

    private static String toName(Object arg) {
        if (arg instanceof CharSequence) return arg.toString();
        if (arg instanceof ParameterSpec) return ((ParameterSpec) arg).name;
        if (arg instanceof FieldSpec) return ((FieldSpec) arg).name;
        if (arg instanceof MethodSpec) return ((MethodSpec) arg).name;
        if (arg instanceof TypeSpec) return ((TypeSpec) arg).name;
        throw new IllegalArgumentException("expected name but was " + arg);
    }

    private static TypeName toType(Object arg) {
        if (arg instanceof TypeName) return (TypeName) arg;
        if (arg instanceof TypeMirror) return TypeName.get((TypeMirror) arg);
        if (arg instanceof Element) return TypeName.get(((Element) arg).asType());
        if (arg instanceof Type) return TypeName.get((Type) arg);
        throw new IllegalArgumentException("expected type but was " + arg);
    }
}