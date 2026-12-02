# Class to JSON

IntelliJ IDEA 插件：将 Java 普通类转换为示例 JSONC 或详细 JSON，自动复制到剪贴板。

## 使用

在**项目源码**的 Java 类声明名或字段声明名上右键：

- **To JSON**：生成带行尾注释的 JSONC，字段直接显示示例值。
- **To JSON (Detailed)**：生成严格 JSON，字段显示 `value` 和 `description`。

成功后在编辑器右上角显示 2 秒气泡。通知中心的 `Class to JSON` 条目提供“查看完整结果”，可以查看和再次复制。失败不修改剪贴板。

## 映射规则

- 输出根节点：`className`、完整类路径 `classPath`、字段对象 `fields`。
- 父类字段在前，子类字段在后；字段按源码顺序排列，重名时保留先出现的字段。
- 排除 `static`、`transient`、编译器生成字段和枚举常量。
- 支持字段及对应 getter 上的 `@JsonIgnore`、`@JSONField(serialize = false)` 排除规则。
- 支持 `@JsonProperty` 和 `@JSONField(name = "...")` 重命名。
- 描述优先取 `@Schema(description)`，否则取 JavaDoc 正文。
- 示例值优先取 JavaDoc `@example`，其次 `@Schema(example)`，最后按类型给默认值。
- 自定义对象递归展开为带 `className`、`classPath`、`fields` 的对象；集合输出单个示例元素。
- 仅递归项目源码中的自定义类，第三方/JDK 对象按类型默认值处理，不展开其内部实现。
- 最大深度为 5，循环引用或深度超限输出 `null` 和截断原因。
- 仅支持 Java 普通类，不支持 Kotlin、接口、枚举、注解、record、匿名类和局部类。

JavaDoc 示例写法：

```java
/**
 * 用户主键
 * @example 10086
 */
private Long userId;
```

## 构建与测试

要求 JDK 17。首次构建需下载 Gradle 和 IntelliJ Platform 依赖。

```bash
./gradlew test buildPlugin
```

插件 ZIP 位于 `build/distributions/class-to-json-idea-plugin-1.0.0.zip`。在 IDEA 中选择 **Settings → Plugins → Install Plugin from Disk** 安装。

兼容 IntelliJ IDEA Community / Ultimate 2023.3 及以上版本。`runIde` 可启动沙箱 IDE：

```bash
./gradlew runIde
```
