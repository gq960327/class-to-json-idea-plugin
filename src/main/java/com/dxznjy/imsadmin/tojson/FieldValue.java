package com.dxznjy.imsadmin.tojson;

final class FieldValue {
    final Object value;
    final String description;
    final String javaType;

    FieldValue(Object value, String description, String javaType) {
        this.value = value;
        this.description = description;
        this.javaType = javaType;
    }
}
