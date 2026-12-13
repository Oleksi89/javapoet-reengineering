package com.squareup.javapoet.emit;

import com.squareup.javapoet.ClassName;
import com.squareup.javapoet.TypeVariableName;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import org.junit.Test;

import static com.google.common.truth.Truth.assertThat;

public final class ImportManagerTest {
  @Test public void collectsAndResolvesImportsAcrossPasses() {
    ClassName list = ClassName.get("java.util", "List");
    ClassName awtList = ClassName.get("java.awt", "List");

    ImportManager collector = new ImportManager(
        Collections.emptyMap(), Collections.emptySet(), Collections.emptySet());
    collector.pushPackage("com.example");
    assertThat(collector.lookupName(list, false)).isEqualTo("java.util.List");
    assertThat(collector.lookupName(awtList, false)).isEqualTo("java.awt.List");

    Map<String, ClassName> suggested = collector.suggestedImports();
    assertThat(suggested).containsEntry("List", list);

    ImportManager emitter = new ImportManager(
        suggested, Collections.emptySet(), Collections.emptySet());
    emitter.pushPackage("com.example");
    assertThat(emitter.lookupName(list, false)).isEqualTo("List");
    assertThat(emitter.lookupName(awtList, false)).isEqualTo("java.awt.List");
  }

  @Test public void respectsAlwaysQualifyAndTypeVariableMasking() {
    ClassName date = ClassName.get("java.util", "Date");
    ClassName masked = ClassName.get("com.other", "T");

    ImportManager manager = new ImportManager(
        Collections.singletonMap("T", masked),
        Collections.emptySet(),
        Collections.singleton("Date"));
    manager.pushPackage("com.example");

    assertThat(manager.lookupName(date, false)).isEqualTo("java.util.Date");
    assertThat(manager.suggestedImports()).doesNotContainKey("Date");

    manager.pushTypeVariables(Collections.singletonList(TypeVariableName.get("T")));
    assertThat(manager.lookupName(masked, false)).isEqualTo("com.other.T");
    manager.popTypeVariables(Collections.singletonList(TypeVariableName.get("T")));
    assertThat(manager.lookupName(masked, false)).isEqualTo("T");
  }

  @Test public void resolvesExplicitAndWildcardStaticImports() {
    Set<String> staticImports = new LinkedHashSet<>(Arrays.asList(
        "java.util.Collections.emptyList",
        "java.util.Arrays.*"));
    ImportManager manager = new ImportManager(
        Collections.emptyMap(), staticImports, Collections.emptySet());

    assertThat(manager.hasStaticImportClass("java.util.Collections")).isTrue();
    assertThat(manager.resolveStaticImportMember("java.util.Collections", ".emptyList()"))
        .isEqualTo("emptyList()");
    assertThat(manager.resolveStaticImportMember("java.util.Collections", ".singletonList()"))
        .isNull();
    assertThat(manager.hasStaticImportClass("java.util.Arrays")).isTrue();
    assertThat(manager.resolveStaticImportMember("java.util.Arrays", ".asList()"))
        .isEqualTo("asList()");
  }
}
