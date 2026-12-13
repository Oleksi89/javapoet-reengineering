package com.squareup.javapoet.emit;

import com.squareup.javapoet.TypeSpec;
import org.junit.Test;

import static com.google.common.truth.Truth.assertThat;

public final class TypeEmissionStrategyFactoryTest {
  private final TypeEmissionStrategyFactory factory = new TypeEmissionStrategyFactory();

  @Test public void selectsMatchingStrategyForEachTypeSpecKind() {
    assertThat(factory.forType(TypeSpec.classBuilder("Demo").build()))
        .isInstanceOf(ClassEmissionStrategy.class);
    assertThat(factory.forType(TypeSpec.interfaceBuilder("Demo").build()))
        .isInstanceOf(InterfaceEmissionStrategy.class);
    assertThat(factory.forType(TypeSpec.enumBuilder("Demo").addEnumConstant("A").build()))
        .isInstanceOf(EnumEmissionStrategy.class);
    assertThat(factory.forType(TypeSpec.annotationBuilder("Demo").build()))
        .isInstanceOf(AnnotationEmissionStrategy.class);
    assertThat(factory.forType(TypeSpec.anonymousClassBuilder("").build()))
        .isInstanceOf(AnonymousClassEmissionStrategy.class);
  }
}
