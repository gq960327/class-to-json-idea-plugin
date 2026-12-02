package com.dxznjy.imsadmin.tojson;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class JavadocMetadataTest {
    @Test
    public void readsDescriptionAndExplicitExample() {
        String comment = "/**\n * 用户编号，第一行\n * 第二行\n * @example 10086\n */";
        assertEquals("用户编号，第一行 第二行", JavadocMetadata.description(comment));
        assertEquals("10086", JavadocMetadata.example(comment));
    }

    @Test
    public void doesNotTreatOrdinaryNumbersAsExamples() {
        assertNull(JavadocMetadata.example("/** 用户渠道：0-平台用户，1-机构用户 */"));
    }

    @Test
    public void ignoresLaterTags() {
        assertEquals("名称", JavadocMetadata.description("/** 名称\n * @example \"张三\"\n * @since 1.0\n */"));
        assertEquals("\"张三\"", JavadocMetadata.example("/** 名称\n * @example \"张三\"\n * @since 1.0\n */"));
    }
}
