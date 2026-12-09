package com.squareup.javapoet.emit;

import com.squareup.javapoet.AnnotationSpec;
import com.squareup.javapoet.ArrayTypeName;
import com.squareup.javapoet.ClassName;
import com.squareup.javapoet.FieldSpec;
import com.squareup.javapoet.JavaFile;
import com.squareup.javapoet.MethodSpec;
import com.squareup.javapoet.ParameterSpec;
import com.squareup.javapoet.ParameterizedTypeName;
import com.squareup.javapoet.TypeName;
import com.squareup.javapoet.TypeSpec;
import com.squareup.javapoet.WildcardTypeName;

import java.util.List;
import javax.lang.model.element.Modifier;

import org.junit.Test;

import static com.google.common.truth.Truth.assertThat;

public final class AstSummaryVisitorTest {
  @Test public void summarizesCompleteJavaFileTree() {
    TypeName listOfNumbers = ParameterizedTypeName.get(
        ClassName.get(List.class), WildcardTypeName.subtypeOf(Number.class));
    TypeSpec nested = TypeSpec.interfaceBuilder("Callback").build();
    TypeSpec type = TypeSpec.classBuilder("OrderService")
        .addModifiers(Modifier.PUBLIC)
        .addAnnotation(AnnotationSpec.builder(SuppressWarnings.class)
            .addMember("value", "$S", "unchecked")
            .build())
        .addField(FieldSpec.builder(listOfNumbers, "totals", Modifier.PRIVATE).build())
        .addMethod(MethodSpec.constructorBuilder().build())
        .addMethod(MethodSpec.methodBuilder("process")
            .addModifiers(Modifier.PUBLIC)
            .returns(TypeName.INT)
            .addParameter(ParameterSpec.builder(ArrayTypeName.of(String.class), "args").build())
            .addStatement("return $L", 0)
            .build())
        .addType(nested)
        .build();

    JavaFile javaFile = JavaFile.builder("com.example.orders", type).build();
    String summary = AstSummaryVisitor.summarize(javaFile);

    assertThat(summary).isEqualTo(
        "JavaFile package=com.example.orders\n"
            + "  Type CLASS OrderService\n"
            + "    @java.lang.SuppressWarnings (members: value)\n"
            + "    Field totals: java.util.List<? extends java.lang.Number>\n"
            + "    Constructor\n"
            + "    Method process -> int\n"
            + "      Parameter args: java.lang.String[]\n"
            + "      CodeBlock (parts=5, args=1)\n"
            + "    Type INTERFACE Callback\n");
  }

  @Test public void summarizesEnumAndWildcards() {
    TypeSpec status = TypeSpec.enumBuilder("Status")
        .addEnumConstant("OPEN")
        .addEnumConstant("CLOSED")
        .build();

    assertThat(AstSummaryVisitor.summarize(status)).isEqualTo(
        "Type ENUM Status\n"
            + "  EnumConstant OPEN\n"
            + "  EnumConstant CLOSED\n");
    assertThat(AstSummaryVisitor.summarize(WildcardTypeName.subtypeOf(Object.class)))
        .isEqualTo("?");
    assertThat(AstSummaryVisitor.summarize(WildcardTypeName.supertypeOf(String.class)))
        .isEqualTo("? super java.lang.String");
  }
}
