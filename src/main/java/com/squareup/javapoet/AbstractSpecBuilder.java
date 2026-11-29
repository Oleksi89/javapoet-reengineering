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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.lang.model.element.Modifier;

import static com.squareup.javapoet.util.PoetUtils.checkArgument;
import static com.squareup.javapoet.util.PoetUtils.checkNotNull;

/**
 * Base builder for Java declaration specifications implementing the Template Method pattern for
 * validation, construction, and common Javadoc, annotation, and modifier handling.
 *
 * @param <B> concrete builder type for fluent method chaining.
 * @param <S> immutable specification type produced by {@link #build()}.
 */
public abstract class AbstractSpecBuilder<B extends AbstractSpecBuilder<B, S>, S> {
  protected final CodeBlock.Builder javadoc = CodeBlock.builder();

  public final List<AnnotationSpec> annotations = new ArrayList<>();
  public final List<Modifier> modifiers = new ArrayList<>();

  protected AbstractSpecBuilder() {
  }

  public B addJavadoc(String format, Object... args) {
    javadoc.add(format, args);
    return self();
  }

  public B addJavadoc(CodeBlock block) {
    javadoc.add(block);
    return self();
  }

  public B addAnnotations(Iterable<AnnotationSpec> annotationSpecs) {
    checkArgument(annotationSpecs != null, "annotationSpecs == null");
    for (AnnotationSpec annotationSpec : annotationSpecs) {
      this.annotations.add(annotationSpec);
    }
    return self();
  }

  public B addAnnotation(AnnotationSpec annotationSpec) {
    validateAnnotation(annotationSpec);
    this.annotations.add(annotationSpec);
    return self();
  }

  public B addAnnotation(ClassName annotation) {
    return addAnnotation(AnnotationSpec.builder(annotation).build());
  }

  public B addAnnotation(Class<?> annotation) {
    return addAnnotation(ClassName.get(annotation));
  }

  public B addModifiers(Modifier... modifiers) {
    checkNotNull(modifiers, "modifiers == null");
    this.modifiers.addAll(Arrays.asList(modifiers));
    return self();
  }

  protected final B addModifierIterable(Iterable<Modifier> modifiers) {
    checkNotNull(modifiers, "modifiers == null");
    for (Modifier modifier : modifiers) {
      validateIterableModifier(modifier);
      this.modifiers.add(modifier);
    }
    return self();
  }

  /** Validates builder invariants via {@link #validate()} and builds the specification. */
  public final S build() {
    validate();
    return createSpec();
  }

  /** Hook for subclass-specific invariant checks executed before {@link #createSpec()}. */
  protected void validate() {
  }

  /** Hook for validating an individual annotation passed to {@link #addAnnotation}. */
  protected void validateAnnotation(AnnotationSpec annotationSpec) {
  }

  /** Hook for validating a modifier passed through {@link #addModifierIterable(Iterable)}. */
  protected void validateIterableModifier(Modifier modifier) {
  }

  /** Constructs the immutable specification after validation completes. */
  protected abstract S createSpec();

  /** Returns this builder typed as {@code B}. */
  protected abstract B self();
}
