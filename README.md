# Class to JSON

IntelliJ IDEA 插件：将 Java 普通类或枚举转换为 JSON，并自动复制到剪贴板。

## 安装

从 [GitHub Releases](https://github.com/gq960327/class-to-json-idea-plugin/releases) 下载插件 ZIP（枚举支持从 **v1.0.3** 起提供）。在 IDEA 中打开 **设置 → 插件 → ⚙ → 从磁盘安装插件**，直接选择 ZIP，无需解压；按提示重启 IDEA。

## 使用

在 IDEA **编辑器**中打开项目源码，右键点击 Java 类名、枚举名或字段声明名（不是左侧项目树中的文件）。

| 菜单项 | 普通类 | 枚举 |
| --- | --- | --- |
| **To JSON** | 带行尾注释的 JSONC，字段直接显示示例值 | 严格 JSON 数组，保留原始实例字段名 |
| **To JSON (Detailed)** | 严格 JSON，每个字段包含 `value` 和 `description` | 严格 JSON 对象，包含枚举类型、描述、常量名和原始实例字段 |

转换成功后，可在通知中心的 `Class to JSON` 条目中选择“查看完整结果”并再次复制。转换失败不会修改剪贴板。

## 枚举输出示例

以下示例使用 `sample.OrderSourceEnum` 的常量 `INSTITUTION_SHOP(1, "机构店铺")`，枚举的实例字段依次是 `code` 和 `name`。

**To JSON**：

```json
[
    { "code": 1, "name": "机构店铺" }
]
```

**To JSON (Detailed)**：

```json
{
    "enumType": "sample.OrderSourceEnum",
    "description": "订单来源",
    "values": [
        { "key": "INSTITUTION_SHOP", "code": 1, "name": "机构店铺" }
    ]
}
```

枚举常量按源码顺序输出。每个常量的构造参数按位置与声明的实例字段对应，不包含静态字段。详细版的 `description` 取自枚举的 JavaDoc 正文，没有说明时为空字符串。对于没有实例字段的枚举，简化版的 `value` 和 `label` 均为常量名，详细版的每项仅包含 `key`。

## 普通类映射规则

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

不支持 Kotlin、Java 接口、注解类型、record、匿名类和局部类。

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

插件 ZIP 位于 `build/distributions/`，文件名为 `class-to-json-idea-plugin-<版本>.zip`。

兼容 IntelliJ IDEA Community / Ultimate 2023.3 及以上版本。`runIde` 可启动沙箱 IDE：

```bash
./gradlew runIde
```
