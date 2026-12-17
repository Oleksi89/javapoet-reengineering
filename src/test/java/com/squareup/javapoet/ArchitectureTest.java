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

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

public final class ArchitectureTest {
  private static final JavaClasses PRODUCTION_CLASSES = new ClassFileImporter()
      .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
      .importPackages("com.squareup.javapoet");

  @Test public void subpackagesShouldBeFreeOfCycles() {
    slices()
        .matching("com.squareup.javapoet.(*)..")
        .should().beFreeOfCycles()
        .check(PRODUCTION_CLASSES);
  }

  @Test public void rootPackageShouldNotDependOnEmitOrFormat() {
    noClasses()
        .that().resideInAPackage("com.squareup.javapoet")
        .should().dependOnClassesThat().resideInAnyPackage(
            "com.squareup.javapoet.emit..",
            "com.squareup.javapoet.format..")
        .check(PRODUCTION_CLASSES);
  }

  @Test public void leafPackagesShouldNotDependOnRootOrEmit() {
    noClasses()
        .that().resideInAnyPackage(
            "com.squareup.javapoet.util..",
            "com.squareup.javapoet.format..",
            "com.squareup.javapoet.parser..")
        .should().dependOnClassesThat().resideInAnyPackage(
            "com.squareup.javapoet",
            "com.squareup.javapoet.emit..")
        .check(PRODUCTION_CLASSES);
  }

  @Test public void utilPackageShouldNotDependOnOtherInternalPackages() {
    noClasses()
        .that().resideInAPackage("com.squareup.javapoet.util..")
        .should().dependOnClassesThat().resideInAnyPackage(
            "com.squareup.javapoet",
            "com.squareup.javapoet.emit..",
            "com.squareup.javapoet.format..",
            "com.squareup.javapoet.parser..")
        .check(PRODUCTION_CLASSES);
  }

  @Test public void formatAndParserPackagesShouldBeMutuallyIndependent() {
    noClasses()
        .that().resideInAPackage("com.squareup.javapoet.format..")
        .should().dependOnClassesThat().resideInAPackage("com.squareup.javapoet.parser..")
        .check(PRODUCTION_CLASSES);

    noClasses()
        .that().resideInAPackage("com.squareup.javapoet.parser..")
        .should().dependOnClassesThat().resideInAPackage("com.squareup.javapoet.format..")
        .check(PRODUCTION_CLASSES);
  }

  @Test public void modelNodesShouldImplementCodeElement() {
    classes()
        .that().haveSimpleNameEndingWith("Spec")
        .or().haveSimpleName("JavaFile")
        .or().haveSimpleName("CodeBlock")
        .or().areAssignableTo(TypeName.class)
        .should().beAssignableTo(CodeElement.class)
        .check(PRODUCTION_CLASSES);
  }
}
