# Hammer Commons

`hammer-commons`（当前版本 `0.2.0`）是面向 Paper 与 Folia `1.21.4` 至 `26.4.1+` 插件生态的多模块共享基础库，统一提供区域线程安全调度、SQLite WAL 持久化模板、实体与选择器保护、跨版本 Paper 原生对话框组件，以及编译期强类型校验的五代 Mojang 映射 NMS 适配层。下游插件通过 Gradle Composite Build（`includeBuild("../hammer-commons")`）按需打包所需子模块，运行期无需在服务端单独安装前置插件。

## 模块划分

| 子模块 | 核心包与类型 | 职责说明 |
| --- | --- | --- |
| `:commons-core` | `scheduler.FoliaSchedulers`、`storage.SqliteWalDatabase`、`protection.KillCommandRewriter`、`protection.KillSelectorInspector` | 封装 Folia 全局、区域、实体与异步调度器；管理 SQLite WAL 连接、并发读写参数与单事务 DDL 初始化；拦截并改写 `/kill @e` 等目标选择器以保护插件托管的虚拟载具和锚点实体 |
| `:commons-dialog` | `dialog.support.DialogSupport`、`dialog.support.DialogCallbackRegistry`、`dialog.text.DialogTextLayout`、`dialog.widget.*` | 封装 `1.21.7+` Paper `Dialog` 可用性探测、Folia 玩家区域线程执行守卫、无闭包泄漏的自定义回调注册表、基于像素宽度的中英文与位移字体排版，以及 Adventure 4.x 与 5.x 二进制兼容的按钮、输入框和页面构建器 |
| `:nms:nms-api` | `nms.ServerVersion`、`nms.HammerNms`、`nms.EntityBridge`、`nms.LeashBridge`、`nms.WaypointBridge`、`nms.ChunkBridge` | 基于最低公共 API 基准定义的版本中立服务契约，涵盖虚拟实体同步、客户端虚拟拴绳、定位条路点与单玩家区块重发 |
| `:nms:nms-common` | `nms.common.HammerNmsLoader` | 运行期解析服务端 Minecraft 版本并按需实例化对应世代的 NMS 适配器 |
| `:nms:nms-v1_21_4` | `nms.v1_21_4.NmsV1_21_4` | 适配 `1.21.4` 至 `1.21.5` Mojang 映射服务端 |
| `:nms:nms-v1_21_8` | `nms.v1_21_8.NmsV1_21_8` | 适配 `1.21.6` 至 `1.21.10`，接入原生定位条 `ClientboundTrackedWaypointPacket` 与 `ClientboundClearDialogPacket` |
| `:nms:nms-v1_21_11` | `nms.v1_21_11.NmsV1_21_11` | 适配 `1.21.11` 至 `26.1.x` 的 `Identifier` 与只读 JOML 变换接口 |
| `:nms:nms-v26_3` | `nms.v26_3.NmsV26_3` | 适配 `26.2` 至 `26.3.x` 的 `EntityTypes`、世界级实体 ID 分配与五参数实体位置同步包 |
| `:nms:nms-v26_4` | `nms.v26_4.NmsV26_4` | 适配 `26.4` 至 `26.4.1+` 的六参数实体位置同步包与音效注册签名，并作为后续小版本前向兼容后端 |

## 接入方式

在下游插件的 `settings.gradle.kts` 中引入复合构建，并在 `build.gradle.kts` 中按需声明模块依赖与打包配置。仅需通用工具与对话框能力时无需引入 `:nms:*` 模块；需要跨版本数据包或虚拟实体能力时将 `:nms:nms-common` 与五代实现一并打入插件产物。

```kotlin
// settings.gradle.kts
includeBuild("../hammer-commons")
```

```kotlin
// build.gradle.kts
dependencies {
    implementation("ink.ziip.hammer:commons-core:0.2.0")
    implementation("ink.ziip.hammer:commons-dialog:0.2.0")
    implementation("ink.ziip.hammer:nms-api:0.2.0")
    implementation("ink.ziip.hammer:nms-common:0.2.0")
    runtimeOnly("ink.ziip.hammer:nms-v1_21_4:0.2.0")
    runtimeOnly("ink.ziip.hammer:nms-v1_21_8:0.2.0")
    runtimeOnly("ink.ziip.hammer:nms-v1_21_11:0.2.0")
    runtimeOnly("ink.ziip.hammer:nms-v26_3:0.2.0")
    runtimeOnly("ink.ziip.hammer:nms-v26_4:0.2.0")
}
```

## 关键接口与跨版本约定

`DialogSupport.isSupported()` 在缺少 Paper `Dialog` API 的 `1.21.4` 至 `1.21.6` 服务端上安全返回 `false`，避免主类加载阶段触发 `NoClassDefFoundError`。`DialogSupport.runOnPlayer(plugin, player, action)` 将区域归属探测与业务动作解耦，确保回调始终在目标玩家所属的 Folia 实体线程执行，且业务异常不会被误判为调度失败而重复触发。

`DialogCallbackRegistry` 使用弱引用或可显式清空的插件句柄管理 `DialogAction.customClick` 回调，在插件卸载或重载调用 `close()` 时彻底断开 Adventure 回调缓存对插件类加载器的引用。`commons-dialog` 内部统一通过 `ComponentLike#asComponent()` 终结文本组件构建器，绕开 Adventure 4.x 与 5.x 在 `TextComponent.Builder#build()` 返回类型上的字节码签名差异，从而使同一份编译产物可在 `1.21.7` 至 `26.4.1+` 全系列服务端直接运行。

`SqliteWalDatabase` 在建库时自动开启 `PRAGMA journal_mode=WAL`、`synchronous=NORMAL` 与 `busy_timeout=5000`，并通过 `initializeSchema(List<String>)` 在单事务内原子执行建表与索引 DDL。`HammerNmsLoader.get()` 在运行期根据 `Bukkit.getMinecraftVersion()` 懒加载并返回强类型 `HammerNms` 单例。

```java
HammerNms nms = HammerNmsLoader.get();
if (DialogSupport.isSupported()) {
    DialogSupport.runOnPlayer(this, player, () -> player.showDialog(dialog));
}
```

## 构建与测试

工程使用 JDK 25 与 Gradle 9.5 Kotlin DSL 构建，统一输出 Java 21 字节码（`--release 21`）。五代 NMS 模块在构建期解析对应版本的 Mojang 映射服务端核心 JAR 并校验 SHA-256，本地未缓存时自动通过 PaperMC 官方补丁包解包生成。

```bash
./gradlew test build
```
