# Hammer Commons

[English](README.md)

Hammer Commons 为 Paper 和 Folia 插件提供区域调度、SQLite 存储、实体保护和对话框。需要虚拟实体或数据包的插件还可加入按 Mojang 映射编译的 NMS 适配器。下游按需打包模块，服务器无需另装前置插件。

## 模块划分

| 子模块 | 核心包与类型 | 职责说明 |
| --- | --- | --- |
| `:commons-core` | `scheduler.FoliaSchedulers`、`storage.SqliteWalDatabase`、`protection.KillCommandRewriter`、`protection.KillSelectorInspector` | 封装 Folia 全局、区域、实体与异步调度器；管理 SQLite WAL 连接、并发读写参数与单事务 DDL 初始化；拦截并改写 `/kill @e` 等目标选择器以保护插件托管的虚拟载具和锚点实体 |
| `:commons-dialog` | `dialog.support.DialogSupport`、`dialog.support.DialogCallbackRegistry`、`dialog.text.DialogTextLayout`、`dialog.widget.*` | 封装 Paper `Dialog` 可用性探测、Folia 玩家区域线程执行守卫、无闭包泄漏的自定义回调注册表、基于像素宽度的中英文与位移字体排版，以及兼容不同 Adventure 发行版的按钮、输入框和页面构建器 |
| `:nms:nms-api` | `nms.ServerVersion`、`nms.HammerNms`、`nms.EntityBridge`、`nms.LeashBridge`、`nms.WaypointBridge`、`nms.ChunkBridge` | 基于最低公共 API 基准定义的版本中立服务契约，涵盖虚拟实体同步、客户端虚拟拴绳、定位条路点与单玩家区块重发 |
| `:nms:nms-common` | `nms.common.HammerNmsLoader` | 运行期解析服务端 Minecraft 版本并按需实例化对应世代的 NMS 适配器 |

## 接入方式

将仓库放在下游项目同级目录。在 Gradle 中设置 `commonsVersion`，并按下例声明依赖。打包时包含所用模块。

```kotlin
// settings.gradle.kts
includeBuild("../hammer-commons")
```

```kotlin
// build.gradle.kts
val commonsVersion = providers.gradleProperty("commonsVersion").get()
dependencies {
    implementation("ink.ziip.hammer:commons-core:$commonsVersion")
    implementation("ink.ziip.hammer:commons-dialog:$commonsVersion")
}
```

如需 NMS，另加入 `nms-api`、`nms-common` 和 [settings.gradle.kts](settings.gradle.kts) 中列出的全部实现模块。各适配器处理路点、对话框关闭、标识符、只读 JOML 变换、实体 ID、位置同步包与音效注册签名的差异。

## 关键接口与跨版本约定

`DialogSupport.isSupported()` 在缺少 Paper `Dialog` API 的服务端上安全返回 `false`，避免主类加载阶段触发 `NoClassDefFoundError`。`DialogSupport.runOnPlayer(plugin, player, action)` 将区域归属探测与业务动作解耦，确保回调始终在目标玩家所属的 Folia 实体线程执行，且业务异常不会被误判为调度失败而重复触发。

`DialogCallbackRegistry` 使用弱引用或可显式清空的插件句柄管理 `DialogAction.customClick` 回调，在插件卸载或重载调用 `close()` 时彻底断开 Adventure 回调缓存对插件类加载器的引用。`commons-dialog` 内部统一通过 `ComponentLike#asComponent()` 终结文本组件构建器，绕开不同 Adventure 发行版在 `TextComponent.Builder#build()` 返回类型上的字节码签名差异，让同一份产物可在支持对话框的服务端运行。

`SqliteWalDatabase` 在建库时自动开启 `PRAGMA journal_mode=WAL`、`synchronous=NORMAL` 与 `busy_timeout=5000`，并通过 `initializeSchema(List<String>)` 在单事务内原子执行建表与索引 DDL。`HammerNmsLoader.get()` 在运行期根据 `Bukkit.getMinecraftVersion()` 懒加载并返回强类型 `HammerNms` 单例。

```java
HammerNms nms = HammerNmsLoader.get();
if (DialogSupport.isSupported()) {
    DialogSupport.runOnPlayer(this, player, () -> player.showDialog(dialog));
}
```

## 构建与测试

使用 JDK 和 Gradle 包装器运行 `./gradlew test build`。构建时校验各 NMS 模块所需的 Mojang 映射服务端 JAR 的 SHA-256。缓存缺失时从 PaperMC 官方补丁包生成。
