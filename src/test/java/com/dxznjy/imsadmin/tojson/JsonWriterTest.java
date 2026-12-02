package com.dxznjy.imsadmin.tojson;

import org.junit.Test;

import java.util.LinkedHashMap;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class JsonWriterTest {
    @Test
    public void writesDetailedFormatAndEscapesText() {
        LinkedHashMap<String, Object> fields = new LinkedHashMap<>();
        fields.put("name", new FieldValue("张\n\"三\"", "登录名", "String"));
        LinkedHashMap<String, Object> root = new LinkedHashMap<>();
        root.put("className", "LoginUser");
        root.put("classPath", "sample.LoginUser");
        root.put("fields", fields);

        String json = new JsonWriter(JsonOutputFormat.DETAILED).write(root);
        assertTrue(json.contains("\"value\": \"张\\n\\\"三\\\"\""));
        assertTrue(json.contains("\"description\": \"登录名\""));
        assertFalse(json.contains("//"));
    }

    @Test
    public void writesJsoncMetadataAndTruncation() {
        LinkedHashMap<String, Object> fields = new LinkedHashMap<>();
        fields.put("id", new FieldValue(10086, "主键", "Long"));
        fields.put("parent", new FieldValue(new TruncatedValue("循环引用，已截断"), "父级", "Node"));
        String jsonc = new JsonWriter(JsonOutputFormat.EXAMPLE).write(fields);
        assertTrue(jsonc, jsonc.contains("\"id\": 10086, // 主键 (Long)"));
        assertTrue(jsonc, jsonc.contains("\"parent\": null // 循环引用，已截断 (Node)"));
    }
}
