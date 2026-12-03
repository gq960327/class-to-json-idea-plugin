package com.dxznjy.imsadmin.tojson;

import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.roots.ProjectRootManager;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiAnnotation;
import com.intellij.psi.PsiAnnotationMemberValue;
import com.intellij.psi.PsiArrayType;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiClassType;
import com.intellij.psi.PsiField;
import com.intellij.psi.PsiEnumConstant;
import com.intellij.psi.PsiExpression;
import com.intellij.psi.PsiLiteralExpression;
import com.intellij.psi.PsiMethod;
import com.intellij.psi.PsiModifier;
import com.intellij.psi.PsiModifierListOwner;
import com.intellij.psi.PsiPrimitiveType;
import com.intellij.psi.PsiType;
import com.intellij.psi.PsiTypes;
import com.intellij.psi.util.InheritanceUtil;
import com.intellij.psi.util.PsiUtil;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class JavaClassJsonConverter {
    static final int MAX_DEPTH = 5;

    private final ProgressIndicator indicator;
    private final Deque<String> recursionStack = new ArrayDeque<>();

    JavaClassJsonConverter(ProgressIndicator indicator) {
        this.indicator = indicator;
    }

    String convert(PsiClass psiClass, JsonOutputFormat format) throws ConversionException {
        indicator.checkCanceled();
        if (psiClass.isEnum()) {
            return convertEnum(psiClass, format);
        }
        List<PsiField> fields = collectFields(psiClass);
        if (fields.isEmpty()) {
            throw new ConversionException(psiClass.getName() + " 没有可转换的实例字段，未修改剪贴板");
        }
        recursionStack.push(psiClass.getQualifiedName());
        Object fieldsNode = objectFields(fields, 0);
        LinkedHashMap<String, Object> root = new LinkedHashMap<>();
        root.put("className", psiClass.getName());
        root.put("classPath", psiClass.getQualifiedName());
        root.put("fields", fieldsNode);
        return new JsonWriter(format).write(root);
    }

    private String convertEnum(PsiClass psiClass, JsonOutputFormat format) {
        List<PsiField> fields = new ArrayList<>();
        for (PsiField field : psiClass.getFields()) {
            if (!(field instanceof PsiEnumConstant) && !field.hasModifierProperty(PsiModifier.STATIC)) {
                fields.add(field);
            }
        }

        List<Object> values = new ArrayList<>();
        for (PsiField field : psiClass.getFields()) {
            if (!(field instanceof PsiEnumConstant)) {
                continue;
            }
            indicator.checkCanceled();
            PsiEnumConstant constant = (PsiEnumConstant) field;
            PsiExpression[] arguments = constant.getArgumentList() == null
                    ? new PsiExpression[0] : constant.getArgumentList().getExpressions();
            if (format == JsonOutputFormat.EXAMPLE) {
                LinkedHashMap<String, Object> item = new LinkedHashMap<>();
                Object value = fields.isEmpty() ? constant.getName()
                        : enumArgument(arguments, 0, constant.getName());
                Object label = fields.size() > 1 ? enumArgument(arguments, 1, constant.getName())
                        : constant.getName();
                item.put("value", value);
                item.put("label", label);
                values.add(item);
            } else {
                LinkedHashMap<String, Object> item = new LinkedHashMap<>();
                item.put("key", constant.getName());
                for (int i = 0; i < fields.size(); i++) {
                    item.put(fields.get(i).getName(), enumArgument(arguments, i, null));
                }
                values.add(item);
            }
        }

        if (format == JsonOutputFormat.EXAMPLE) {
            return new JsonWriter(format).write(values);
        }
        LinkedHashMap<String, Object> root = new LinkedHashMap<>();
        root.put("enumType", psiClass.getQualifiedName());
        root.put("description", psiClass.getDocComment() == null ? ""
                : JavadocMetadata.description(psiClass.getDocComment().getText()));
        root.put("values", values);
        return new JsonWriter(format).write(root);
    }

    private Object enumArgument(PsiExpression[] arguments, int index, Object fallback) {
        if (index >= arguments.length) {
            return fallback;
        }
        PsiExpression expression = arguments[index];
        if (expression instanceof PsiLiteralExpression) {
            Object value = ((PsiLiteralExpression) expression).getValue();
            if (value != null) {
                return value;
            }
        }
        return expression.getText();
    }

    private Object objectFields(List<PsiField> fields, int depth) {
        LinkedHashMap<String, Object> result = new LinkedHashMap<>();
        for (PsiField field : fields) {
            indicator.checkCanceled();
            String name = serializedName(field);
            if (result.containsKey(name)) {
                // A subclass hiding a parent field must not produce duplicate JSON keys.
                continue;
            }
            if (depth + 1 >= MAX_DEPTH) {
                result.put(name, new TruncatedValue("达到最大递归深度 5，已截断"));
                continue;
            }
            result.put(name, fieldValue(field, depth));
        }
        return result;
    }

    private Object fieldValue(PsiField field, int depth) {
        PsiType type = field.getType();
        PsiClass psiClass = PsiUtil.resolveClassInClassTypeOnly(type);
        Object value;
        String explicit = explicitExample(field);
        if (type instanceof PsiArrayType) {
            PsiType componentType = ((PsiArrayType) type).getComponentType();
            value = explicit == null ? truncatedListOf(sampleForType(componentType, depth + 1, field))
                    : ExampleValues.parse(explicit, type);
        } else if (isCollection(type)) {
            PsiType elementType = firstTypeArgument(type);
            value = explicit == null ? truncatedListOf(sampleForType(elementType, depth + 1, field))
                    : ExampleValues.parse(explicit, type);
        } else if (isMap(type)) {
            LinkedHashMap<String, Object> map = new LinkedHashMap<>();
            PsiType[] parameters = type instanceof PsiClassType
                    ? ((PsiClassType) type).getParameters() : PsiType.EMPTY_ARRAY;
            if (parameters.length == 2) {
                map.put(String.valueOf(scalarExample(parameters[0], "key")),
                        sampleForType(parameters[1], depth + 1, null));
            }
            value = map;
        } else {
            value = sampleForType(type, depth + 1, field);
        }
        String fieldDescription = value instanceof TruncatedValue
                ? ((TruncatedValue) value).reason : description(field);
        return new FieldValue(value, fieldDescription, type.getPresentableText());
    }

    private Object sampleForType(PsiType type, int depth, PsiField sourceField) {
        if (sourceField != null) {
            String example = explicitExample(sourceField);
            if (example != null) {
                return ExampleValues.parse(example, type);
            }
        }
        if (type == null) {
            return null;
        }
        if (type instanceof PsiArrayType) {
            return truncatedListOf(sampleForType(((PsiArrayType) type).getComponentType(), depth, sourceField));
        }
        PsiClass psiClass = PsiUtil.resolveClassInClassTypeOnly(type);
        if (isCollection(type)) {
            return truncatedListOf(sampleForType(firstTypeArgument(type), depth, sourceField));
        }
        if (isMap(type)) {
            return new LinkedHashMap<String, Object>();
        }
        if (isCustomClass(psiClass)) {
            return objectValue(psiClass, depth);
        }
        return scalarExample(type, null);
    }

    private Object objectValue(PsiClass psiClass, int depth) {
        String classPath = psiClass.getQualifiedName();
        if (classPath == null || recursionStack.contains(classPath)) {
            return new TruncatedValue("循环引用，已截断");
        }
        if (depth + 1 >= MAX_DEPTH) {
            return new TruncatedValue("达到最大递归深度 5，已截断");
        }
        List<PsiField> fields = collectFields(psiClass);
        if (fields.isEmpty()) {
            return new TruncatedValue("没有可转换的实例字段，已截断");
        }
        recursionStack.push(classPath);
        try {
            LinkedHashMap<String, Object> object = new LinkedHashMap<>();
            object.put("className", psiClass.getName());
            object.put("classPath", classPath);
            object.put("fields", objectFields(fields, depth));
            return object;
        } finally {
            recursionStack.pop();
        }
    }

    private List<PsiField> collectFields(PsiClass psiClass) {
        List<PsiClass> hierarchy = new ArrayList<>();
        for (PsiClass current = psiClass; current != null; current = current.getSuperClass()) {
            if (!"java.lang.Object".equals(current.getQualifiedName())) {
                hierarchy.add(current);
            }
        }
        Collections.reverse(hierarchy);
        List<PsiField> result = new ArrayList<>();
        for (PsiClass current : hierarchy) {
            for (PsiField field : current.getFields()) {
                if (isSerializable(field) && !ignoredAccessors(current).contains(field.getName())) {
                    result.add(field);
                }
            }
        }
        return result;
    }

    private boolean isSerializable(PsiField field) {
        // Source PSI has no compiler-generated synthetic fields.
        return !field.hasModifierProperty(PsiModifier.STATIC)
                && !field.hasModifierProperty(PsiModifier.TRANSIENT)
                && !(field instanceof com.intellij.psi.PsiEnumConstant)
                && !hasAnnotation(field, "com.fasterxml.jackson.annotation.JsonIgnore")
                && !jsonFieldExcluded(field);
    }

    private Set<String> ignoredAccessors(PsiClass psiClass) {
        Set<String> result = new HashSet<>();
        for (PsiMethod method : psiClass.getMethods()) {
            if (method.getParameterList().getParametersCount() != 0
                    || (!hasAnnotation(method, "com.fasterxml.jackson.annotation.JsonIgnore")
                    && !jsonFieldExcluded(method))) {
                continue;
            }
            String name = method.getName();
            if (name.startsWith("get") && name.length() > 3) {
                result.add(decapitalize(name.substring(3)));
            } else if (name.startsWith("is") && name.length() > 2) {
                result.add(decapitalize(name.substring(2)));
            }
        }
        return result;
    }

    private String serializedName(PsiField field) {
        String name = annotationValue(field, "com.fasterxml.jackson.annotation.JsonProperty", "value");
        if (name == null) {
            name = annotationValue(field, "com.alibaba.fastjson2.annotation.JSONField", "name");
        }
        return name == null || name.isEmpty() ? field.getName() : name;
    }

    private String description(PsiField field) {
        String description = annotationValue(field, "io.swagger.v3.oas.annotations.media.Schema", "description");
        if (description != null && !description.isBlank()) {
            return description.trim();
        }
        return field.getDocComment() == null ? "" : JavadocMetadata.description(field.getDocComment().getText());
    }

    private String explicitExample(PsiField field) {
        String docText = field.getDocComment() == null ? "" : field.getDocComment().getText();
        String example = JavadocMetadata.example(docText);
        if (example != null) {
            return example;
        }
        return annotationValue(field, "io.swagger.v3.oas.annotations.media.Schema", "example");
    }

    private Object scalarExample(PsiType type, String stringDefault) {
        if (type == null) {
            return null;
        }
        if (type.equals(PsiTypes.booleanType()) || "java.lang.Boolean".equals(type.getCanonicalText())) {
            return false;
        }
        if (type.equals(PsiTypes.charType()) || "java.lang.Character".equals(type.getCanonicalText())) {
            return stringDefault == null ? "" : stringDefault;
        }
        if (type instanceof PsiPrimitiveType) {
            if (type.equals(PsiTypes.floatType()) || type.equals(PsiTypes.doubleType())) {
                return 0.0;
            }
            return type.equals(PsiTypes.voidType()) ? null : 0;
        }
        PsiClass psiClass = PsiUtil.resolveClassInClassTypeOnly(type);
        if (psiClass != null && psiClass.isEnum()) {
            PsiField[] constants = psiClass.getFields();
            for (PsiField constant : constants) {
                if (constant instanceof com.intellij.psi.PsiEnumConstant) {
                    return constant.getName();
                }
            }
            return null;
        }
        String name = type.getCanonicalText();
        if ("java.lang.String".equals(name) || "java.lang.CharSequence".equals(name)
                || "java.util.UUID".equals(name) || "java.util.Date".equals(name)
                || "java.sql.Date".equals(name) || "java.sql.Timestamp".equals(name) || name.startsWith("java.time.")) {
            return stringDefault == null ? "" : stringDefault;
        }
        if ("java.math.BigDecimal".equals(name) || "java.lang.Float".equals(name)
                || "java.lang.Double".equals(name)) {
            return 0.0;
        }
        if ("java.lang.Byte".equals(name) || "java.lang.Short".equals(name)
                || "java.lang.Integer".equals(name) || "java.lang.Long".equals(name)
                || "java.math.BigInteger".equals(name) || "java.util.concurrent.atomic.AtomicInteger".equals(name)
                || "java.util.concurrent.atomic.AtomicLong".equals(name)) {
            return 0;
        }
        return null;
    }

    private boolean isCustomClass(PsiClass psiClass) {
        if (psiClass == null || psiClass.isEnum() || psiClass.isAnnotationType()
                || psiClass.getQualifiedName() == null
                || psiClass.getQualifiedName().startsWith("java.")) {
            return false;
        }
        VirtualFile file = psiClass.getContainingFile() == null
                ? null : psiClass.getContainingFile().getVirtualFile();
        return file != null && ProjectRootManager.getInstance(psiClass.getProject())
                .getFileIndex().isInSourceContent(file);
    }

    private boolean isCollection(PsiClass psiClass) {
        return psiClass != null && InheritanceUtil.isInheritor(psiClass, "java.util.Collection");
    }

    private boolean isCollection(PsiType type) {
        PsiClass psiClass = PsiUtil.resolveClassInClassTypeOnly(type);
        if (isCollection(psiClass)) {
            return true;
        }
        String name = type.getCanonicalText();
        int generic = name.indexOf('<');
        if (generic >= 0) {
            name = name.substring(0, generic);
        }
        return Set.of("java.util.Collection", "java.util.List", "java.util.ArrayList",
                "java.util.Set", "java.util.HashSet", "java.util.LinkedHashSet",
                "java.util.LinkedList", "java.util.Vector", "java.util.Queue", "java.util.Deque").contains(name);
    }

    private boolean isMap(PsiClass psiClass) {
        return psiClass != null && InheritanceUtil.isInheritor(psiClass, "java.util.Map");
    }

    private boolean isMap(PsiType type) {
        PsiClass psiClass = PsiUtil.resolveClassInClassTypeOnly(type);
        if (isMap(psiClass)) {
            return true;
        }
        String name = type.getCanonicalText();
        int generic = name.indexOf('<');
        if (generic >= 0) {
            name = name.substring(0, generic);
        }
        return Set.of("java.util.Map", "java.util.HashMap", "java.util.LinkedHashMap",
                "java.util.TreeMap", "java.util.concurrent.ConcurrentHashMap").contains(name);
    }

    private PsiType firstTypeArgument(PsiType type) {
        if (type instanceof PsiClassType) {
            PsiType[] types = ((PsiClassType) type).getParameters();
            return types.length == 0 ? null : types[0];
        }
        return null;
    }

    private List<Object> listOf(Object value) {
        return value == null ? new ArrayList<>() : Collections.singletonList(value);
    }

    private Object truncatedListOf(Object value) {
        return value instanceof TruncatedValue ? value : listOf(value);
    }

    private boolean jsonFieldExcluded(PsiModifierListOwner owner) {
        String value = annotationValue(owner, "com.alibaba.fastjson2.annotation.JSONField", "serialize");
        return "false".equals(value);
    }

    private boolean hasAnnotation(PsiModifierListOwner owner, String qualifiedName) {
        return owner.getModifierList() != null
                && owner.getModifierList().findAnnotation(qualifiedName) != null;
    }

    private String annotationValue(PsiModifierListOwner owner, String qualifiedName, String attribute) {
        PsiAnnotation annotation = owner.getModifierList() == null
                ? null : owner.getModifierList().findAnnotation(qualifiedName);
        if (annotation == null) {
            return null;
        }
        PsiAnnotationMemberValue value = annotation.findAttributeValue(attribute);
        return value == null ? null : unquote(value.getText());
    }

    private String unquote(String value) {
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1)
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\");
        }
        return value;
    }

    private String decapitalize(String name) {
        return name.length() > 1 && Character.isUpperCase(name.charAt(0))
                && Character.isUpperCase(name.charAt(1)) ? name
                : Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }
}
