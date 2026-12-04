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

import com.squareup.javapoet.ClassName;
import com.squareup.javapoet.TypeSpec;
import com.squareup.javapoet.TypeVariableName;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import javax.lang.model.SourceVersion;

import static com.squareup.javapoet.util.PoetUtils.checkArgument;
import static com.squareup.javapoet.util.PoetUtils.checkNotNull;
import static com.squareup.javapoet.util.PoetUtils.checkState;

/**
 * Tracks package context, nested type scopes, active type variables, and import resolution.
 */
public final class ImportManager {
  private static final String NO_PACKAGE = new String();

  private final Set<String> staticImports;
  private final Set<String> staticImportClassNames;
  private final Set<String> alwaysQualify;
  private final Map<String, ClassName> importedTypes;

  private final Map<String, ClassName> importableTypes = new LinkedHashMap<>();
  private final Set<String> referencedNames = new LinkedHashSet<>();
  private final List<TypeScope> typeScopeStack = new ArrayList<>();
  private final Multiset<String> currentTypeVariables = new Multiset<>();
  private String packageName = NO_PACKAGE;

  public ImportManager(
      Map<String, ClassName> importedTypes,
      Set<String> staticImports,
      Set<String> alwaysQualify) {
    this.importedTypes = checkNotNull(importedTypes, "importedTypes == null");
    this.staticImports = checkNotNull(staticImports, "staticImports == null");
    this.alwaysQualify = checkNotNull(alwaysQualify, "alwaysQualify == null");
    this.staticImportClassNames = extractStaticImportClasses(staticImports);
  }

  private static Set<String> extractStaticImportClasses(Set<String> staticImports) {
    Set<String> result = new LinkedHashSet<>();
    for (String signature : staticImports) {
      result.add(signature.substring(0, signature.lastIndexOf('.')));
    }
    return result;
  }

  public void pushPackage(String packageName) {
    checkState(this.packageName == NO_PACKAGE, "package already set: %s", this.packageName);
    this.packageName = checkNotNull(packageName, "packageName == null");
  }

  public void popPackage() {
    checkState(this.packageName != NO_PACKAGE, "package not set");
    this.packageName = NO_PACKAGE;
  }

  public void pushTypeHeader(TypeSpec type) {
    typeScopeStack.add(new TypeScope(type.name, Collections.emptySet()));
  }

  public void pushTypeBody(TypeSpec type) {
    typeScopeStack.add(new TypeScope(type.name, type.nestedTypesSimpleNames()));
  }

  public void popType() {
    typeScopeStack.remove(typeScopeStack.size() - 1);
  }

  public void pushTypeVariables(List<TypeVariableName> typeVariables) {
    for (TypeVariableName typeVariable : typeVariables) {
      currentTypeVariables.add(typeVariable.name);
    }
  }

  public void popTypeVariables(List<TypeVariableName> typeVariables) {
    for (TypeVariableName typeVariable : typeVariables) {
      currentTypeVariables.remove(typeVariable.name);
    }
  }

  public boolean hasStaticImportClass(String canonicalName) {
    return staticImportClassNames.contains(canonicalName);
  }

  /**
   * Resolves a dotted member reference against active static imports. Returns the member suffix
   * without the leading dot when matched, or {@code null} otherwise.
   */
  public String resolveStaticImportMember(String canonical, String part) {
    String withoutDot = part.substring(1);
    if (withoutDot.isEmpty() || !Character.isJavaIdentifierStart(withoutDot.charAt(0))) {
      return null;
    }
    String explicit = canonical + "." + extractMemberName(withoutDot);
    String wildcard = canonical + ".*";
    if (staticImports.contains(explicit) || staticImports.contains(wildcard)) {
      return withoutDot;
    }
    return null;
  }

  /**
   * Returns the shortest unambiguous name for {@code className} in the current scope and records
   * importable types for two-pass file emission.
   */
  public String lookupName(ClassName className, boolean inJavadoc) {
    String topLevelSimpleName = className.topLevelClassName().simpleName();
    if (currentTypeVariables.contains(topLevelSimpleName)) {
      return className.canonicalName();
    }

    String resolvedSuffix = resolveShortestVisibleSuffix(className);
    if (resolvedSuffix != null) {
      return resolvedSuffix;
    }

    if (hasConflictingResolution(className)) {
      return className.canonicalName();
    }

    if (Objects.equals(packageName, className.packageName())) {
      referencedNames.add(topLevelSimpleName);
      return String.join(".", className.simpleNames());
    }

    if (!inJavadoc) {
      recordImportableType(className);
    }
    return className.canonicalName();
  }

  public Map<String, ClassName> suggestedImports() {
    Map<String, ClassName> result = new LinkedHashMap<>(importableTypes);
    result.keySet().removeAll(referencedNames);
    return result;
  }

  public Set<ClassName> sortedImportsToEmit(boolean skipJavaLangImports) {
    Set<ClassName> result = new TreeSet<>();
    for (ClassName className : importedTypes.values()) {
      if (skipJavaLangImports
          && className.packageName().equals("java.lang")
          && !alwaysQualify.contains(className.simpleName())) {
        continue;
      }
      result.add(className);
    }
    return result;
  }

  private String resolveShortestVisibleSuffix(ClassName className) {
    for (ClassName current = className; current != null; current = current.enclosingClassName()) {
      ClassName resolved = resolve(current.simpleName());
      if (resolved != null && Objects.equals(resolved.canonicalName(), current.canonicalName())) {
        int suffixOffset = current.simpleNames().size() - 1;
        return String.join(".", className.simpleNames().subList(
            suffixOffset, className.simpleNames().size()));
      }
    }
    return null;
  }

  private boolean hasConflictingResolution(ClassName className) {
    return resolve(className.topLevelClassName().simpleName()) != null;
  }

  private void recordImportableType(ClassName className) {
    if (className.packageName().isEmpty() || alwaysQualify.contains(className.simpleName())) {
      return;
    }
    ClassName topLevel = className.topLevelClassName();
    importableTypes.putIfAbsent(topLevel.simpleName(), topLevel);
  }

  private ClassName resolve(String simpleName) {
    for (int i = typeScopeStack.size() - 1; i >= 0; i--) {
      if (typeScopeStack.get(i).nestedTypesSimpleNames.contains(simpleName)) {
        return stackClassName(i, simpleName);
      }
    }
    if (!typeScopeStack.isEmpty() && Objects.equals(typeScopeStack.get(0).name, simpleName)) {
      return ClassName.get(packageName, simpleName);
    }
    return importedTypes.get(simpleName);
  }

  private ClassName stackClassName(int stackDepth, String simpleName) {
    ClassName className = ClassName.get(packageName, typeScopeStack.get(0).name);
    for (int i = 1; i <= stackDepth; i++) {
      className = className.nestedClass(typeScopeStack.get(i).name);
    }
    return className.nestedClass(simpleName);
  }

  private static String extractMemberName(String part) {
    checkArgument(Character.isJavaIdentifierStart(part.charAt(0)), "not an identifier: %s", part);
    for (int i = 1; i <= part.length(); i++) {
      if (!SourceVersion.isIdentifier(part.substring(0, i))) {
        return part.substring(0, i - 1);
      }
    }
    return part;
  }

  private static final class TypeScope {
    final String name;
    final Set<String> nestedTypesSimpleNames;

    TypeScope(String name, Set<String> nestedTypesSimpleNames) {
      this.name = name;
      this.nestedTypesSimpleNames = nestedTypesSimpleNames;
    }
  }

  private static final class Multiset<T> {
    private final Map<T, Integer> counts = new LinkedHashMap<>();

    void add(T element) {
      counts.put(element, counts.getOrDefault(element, 0) + 1);
    }

    void remove(T element) {
      int count = counts.getOrDefault(element, 0);
      if (count == 0) {
        throw new IllegalStateException(element + " is not in the multiset");
      }
      counts.put(element, count - 1);
    }

    boolean contains(T element) {
      return counts.getOrDefault(element, 0) > 0;
    }
  }
}
