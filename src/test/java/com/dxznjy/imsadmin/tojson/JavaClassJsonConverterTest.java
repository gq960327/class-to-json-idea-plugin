package com.dxznjy.imsadmin.tojson;

import com.intellij.openapi.progress.EmptyProgressIndicator;
import com.intellij.psi.PsiClass;
import com.intellij.testFramework.fixtures.JavaCodeInsightFixtureTestCase;

public class JavaClassJsonConverterTest extends JavaCodeInsightFixtureTestCase {
    @Override
    protected void tuneFixture(com.intellij.testFramework.builders.JavaModuleFixtureBuilder<?> moduleBuilder) {
        moduleBuilder.addJdk(System.getProperty("java.home"));
    }

    private PsiClass addClass(String source) {
        return myFixture.addClass(source);
    }
    public void testExampleAndDetailedFormatsWithInheritanceAndMetadata() {
        addClass("package com.fasterxml.jackson.annotation; public @interface JsonProperty { String value(); }");
        addClass("package com.fasterxml.jackson.annotation; public @interface JsonIgnore {}");
        addClass("package com.alibaba.fastjson2.annotation; public @interface JSONField { String name() default \"\"; boolean serialize() default true; }");
        addClass("package io.swagger.v3.oas.annotations.media; public @interface Schema { String description() default \"\"; String example() default \"\"; }");
        addClass("package sample; public class Parent { /** 父类主键 */ protected Long id; }");
        PsiClass psiClass = (PsiClass) addClass("""
                package sample;
                import com.fasterxml.jackson.annotation.*;
                import com.alibaba.fastjson2.annotation.JSONField;
                import io.swagger.v3.oas.annotations.media.Schema;
                public class User extends Parent {
                    /**
                     * 登录名
                     * @example zhangsan
                     */
                    @JsonProperty("login_name") private String name;
                    @Schema(description = "手机号", example = "13800138000") private String phone;
                    private static String ignored;
                    private transient String session;
                    @JsonIgnore private String secret;
                    @JSONField(serialize = false) private String token;
                    public boolean isAdmin() { return true; }
                }
                """);

        String example = convert(psiClass, JsonOutputFormat.EXAMPLE);
        assertTrue(example.indexOf("\"id\"") < example.indexOf("\"login_name\""));
        assertTrue(example, example.contains("\"login_name\": \"zhangsan\", // 登录名 (String)"));
        assertTrue(example, example.contains("\"phone\": \"13800138000\" // 手机号 (String)"));
        assertFalse(example.contains("secret"));
        assertFalse(example.contains("session"));
        assertFalse(example.contains("token"));
        assertFalse(example.contains("ignored"));

        String detailed = convert(psiClass, JsonOutputFormat.DETAILED);
        assertTrue(detailed.contains("\"value\": \"zhangsan\""));
        assertTrue(detailed.contains("\"description\": \"登录名\""));
        assertFalse(detailed.contains("//"));
    }

    public void testNestedObjectListCycleAndEmptyClass() {
        addClass("package sample; public class Department { private Long id; }");
        PsiClass psiClass = (PsiClass) addClass("""
                package sample;
                import java.util.List;
                public class Team {
                    private Department department;
                    private List<Department> departments;
                    private Team parent;
                }
                """);
        String json = convert(psiClass, JsonOutputFormat.DETAILED);
        assertTrue(json.contains("\"classPath\": \"sample.Department\""));
        assertTrue(json.contains("\"departments\": {"));
        assertTrue(json, json.contains("\"value\": ["));
        assertTrue(json.contains("循环引用，已截断"));

        PsiClass empty = (PsiClass) addClass("package sample; public class Empty { static int value; }");
        try {
            convert(empty, JsonOutputFormat.EXAMPLE);
            fail("An empty class must not replace clipboard content");
        } catch (ConversionException e) {
            assertTrue(e.getMessage().contains("没有可转换"));
        }
    }

    public void testDepthLimitTruncatesFifthNestedClass() {
        for (int i = 1; i <= 5; i++) {
            String next = i == 5 ? "private String value;" : "private Node" + (i + 1) + " child;";
            addClass("package sample; public class Node" + i + " { " + next + " }");
        }
        String json = convert((PsiClass) addClass("package sample; public class Root { private Node1 child; }"),
                JsonOutputFormat.EXAMPLE);
        assertTrue(json.contains("达到最大递归深度 5，已截断"));
        assertFalse(json.contains("\"Node5\""));
    }

    public void testEnumExampleAndDetailedFormats() {
        PsiClass psiClass = (PsiClass) addClass("""
                package sample;
                /** 订单来源说明 */
                public enum OrderSource {
                    INSTITUTION_SHOP(1, "机构店铺"),
                    ZHENXUAN(2, "甄选");
                    private final Integer code;
                    private final String name;
                    OrderSource(Integer code, String name) { this.code = code; this.name = name; }
                }
                """);

        assertEquals("""
                [
                    {
                        "code": 1,
                        "name": "机构店铺"
                    },
                    {
                        "code": 2,
                        "name": "甄选"
                    }
                ]
                """, convert(psiClass, JsonOutputFormat.EXAMPLE));

        String detailed = convert(psiClass, JsonOutputFormat.DETAILED);
        assertTrue(detailed, detailed.contains("\"enumType\": \"sample.OrderSource\""));
        assertTrue(detailed, detailed.contains("\"description\": \"订单来源说明\""));
        assertTrue(detailed, detailed.contains("\"key\": \"INSTITUTION_SHOP\""));
        assertTrue(detailed, detailed.contains("\"code\": 1"));
        assertTrue(detailed, detailed.contains("\"name\": \"机构店铺\""));
    }

    public void testEnumExamplePreservesAllDeclaredInstanceFieldNames() {
        PsiClass psiClass = addClass("""
                package sample;
                public enum Option {
                    ON(42, "开", true);
                    private static final int VERSION = 1;
                    private final int id;
                    private final String text;
                    private final boolean enabled;
                    Option(int id, String text, boolean enabled) {
                        this.id = id;
                        this.text = text;
                        this.enabled = enabled;
                    }
                }
                """);

        assertEquals("""
                [
                    {
                        "id": 42,
                        "text": "开",
                        "enabled": true
                    }
                ]
                """, convert(psiClass, JsonOutputFormat.EXAMPLE));
    }

    public void testEnumWithoutFieldsUsesConstantNames() {
        PsiClass psiClass = (PsiClass) addClass("package sample; public enum Status { ACTIVE, INACTIVE }");
        String example = convert(psiClass, JsonOutputFormat.EXAMPLE);
        assertTrue(example, example.contains("\"value\": \"ACTIVE\""));
        assertTrue(example, example.contains("\"label\": \"ACTIVE\""));

        String detailed = convert(psiClass, JsonOutputFormat.DETAILED);
        assertTrue(detailed, detailed.contains("\"key\": \"ACTIVE\""));
    }

    private String convert(PsiClass psiClass, JsonOutputFormat format) {
        return new JavaClassJsonConverter(new EmptyProgressIndicator()).convert(psiClass, format);
    }
}
