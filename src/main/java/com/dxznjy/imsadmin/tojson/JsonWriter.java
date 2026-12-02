package com.dxznjy.imsadmin.tojson;

import java.util.List;
import java.util.Map;

/** Deterministic four-space JSON/JSONC writer with no runtime serialization dependency. */
final class JsonWriter {
    private final JsonOutputFormat format;

    JsonWriter(JsonOutputFormat format) {
        this.format = format;
    }

    String write(Object value) {
        StringBuilder result = new StringBuilder();
        append(value, result, 0);
        result.append('\n');
        return result.toString();
    }

    private void append(Object value, StringBuilder out, int indent) {
        if (value == null) {
            out.append("null");
        } else if (value instanceof FieldValue) {
            appendFieldValue((FieldValue) value, out, indent);
        } else if (value instanceof TruncatedValue) {
            out.append("null");
        } else if (value instanceof String) {
            string((String) value, out);
        } else if (value instanceof Double || value instanceof Float) {
            double number = ((Number) value).doubleValue();
            out.append(Double.isFinite(number) ? number : "0.0");
        } else if (value instanceof Number || value instanceof Boolean) {
            out.append(value);
        } else if (value instanceof Map) {
            map((Map<?, ?>) value, out, indent);
        } else if (value instanceof List) {
            list((List<?>) value, out, indent);
        } else {
            string(String.valueOf(value), out);
        }
    }

    private void appendFieldValue(FieldValue field, StringBuilder out, int indent) {
        if (format == JsonOutputFormat.DETAILED) {
            out.append("{\n");
            indentation(out, indent + 1);
            out.append("\"value\": ");
            append(field.value, out, indent + 1);
            out.append(",\n");
            indentation(out, indent + 1);
            out.append("\"description\": ");
            string(field.description, out);
            out.append('\n');
            indentation(out, indent);
            out.append('}');
        } else {
            append(field.value, out, indent);
        }
    }

    private void appendComment(FieldValue field, StringBuilder out) {
        if (format != JsonOutputFormat.EXAMPLE) {
            return;
        }
        String reason = field.value instanceof TruncatedValue
                ? ((TruncatedValue) field.value).reason : null;
        if (reason == null && field.description.isEmpty() && field.javaType.isEmpty()) {
            return;
        }
        out.append(" // ");
        if (reason != null || !field.description.isEmpty()) {
            out.append(comment(reason == null ? field.description : reason));
        }
        if (!field.javaType.isEmpty()) {
            out.append(" (").append(field.javaType).append(')');
        }
    }

    private void map(Map<?, ?> map, StringBuilder out, int indent) {
        if (map.isEmpty()) {
            out.append("{}");
            return;
        }
        out.append("{\n");
        int index = 0;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            indentation(out, indent + 1);
            string(String.valueOf(entry.getKey()), out);
            out.append(": ");
            append(entry.getValue(), out, indent + 1);
            if (++index < map.size()) {
                out.append(',');
            }
            if (entry.getValue() instanceof FieldValue) {
                appendComment((FieldValue) entry.getValue(), out);
            }
            out.append('\n');
        }
        indentation(out, indent);
        out.append('}');
    }

    private void list(List<?> list, StringBuilder out, int indent) {
        if (list.isEmpty()) {
            out.append("[]");
            return;
        }
        out.append("[\n");
        for (int i = 0; i < list.size(); i++) {
            indentation(out, indent + 1);
            append(list.get(i), out, indent + 1);
            if (i + 1 < list.size()) {
                out.append(',');
            }
            out.append('\n');
        }
        indentation(out, indent);
        out.append(']');
    }

    private void string(String value, StringBuilder out) {
        out.append('"');
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            switch (character) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (character < 0x20) {
                        out.append(String.format("\\u%04x", (int) character));
                    } else {
                        out.append(character);
                    }
                }
            }
        }
        out.append('"');
    }

    private String comment(String value) {
        return value.replace('\r', ' ').replace('\n', ' ');
    }

    private void indentation(StringBuilder out, int indent) {
        out.append("    ".repeat(indent));
    }
}
