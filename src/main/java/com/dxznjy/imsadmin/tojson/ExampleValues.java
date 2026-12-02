package com.dxznjy.imsadmin.tojson;

import java.util.List;

final class ExampleValues {
    private ExampleValues() {
    }

    static Object parse(String text, com.intellij.psi.PsiType type) {
        if ("null".equals(text.trim())) {
            return null;
        }
        if (type != null && (type.equals(com.intellij.psi.PsiTypes.booleanType())
                || "java.lang.Boolean".equals(type.getCanonicalText()))) {
            if ("true".equalsIgnoreCase(text.trim()) || "false".equalsIgnoreCase(text.trim())) {
                return Boolean.parseBoolean(text.trim());
            }
            return false;
        }
        if (type != null && (type instanceof com.intellij.psi.PsiPrimitiveType
                || isNumber(type.getCanonicalText()))) {
            try {
                if (isFloatingPoint(type.getCanonicalText())) {
                    return Double.parseDouble(text.trim());
                }
                return Long.parseLong(text.trim());
            } catch (NumberFormatException ignored) {
                return isFloatingPoint(type.getCanonicalText()) ? 0.0 : 0;
            }
        }
        if ((text.startsWith("\"") && text.endsWith("\"")) && text.length() >= 2) {
            return text.substring(1, text.length() - 1);
        }
        return text;
    }

    private static boolean isNumber(String name) {
        return List.of("java.lang.Byte", "java.lang.Short", "java.lang.Integer", "java.lang.Long",
                "java.lang.Float", "java.lang.Double", "java.math.BigInteger", "java.math.BigDecimal").contains(name)
                || List.of("byte", "short", "int", "long", "float", "double").contains(name);
    }

    private static boolean isFloatingPoint(String name) {
        return List.of("float", "double", "java.lang.Float", "java.lang.Double", "java.math.BigDecimal").contains(name);
    }
}
