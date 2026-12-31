# Hammer Commons

[简体中文](README.zh-CN.md)

Hammer Commons gives Paper and Folia plugins shared code for scheduling work in the right region, storing data in SQLite, protecting plugin entities and displaying dialogs. Plugins that send packets or manage virtual entities can add native server adapters compiled against Mojang mappings. Bundle the modules you use. Server operators need no separate plugin.

## Select modules

| Module | Interfaces and behavior |
| --- | --- |
| `:commons-core` | `scheduler.FoliaSchedulers` handles global, region, entity and asynchronous tasks. `storage.SqliteWalDatabase` manages connections and schema initialization. `protection.KillCommandRewriter` and `protection.KillSelectorInspector` protect virtual vehicles and anchors from selectors such as `/kill @e`. |
| `:commons-dialog` | `dialog.support.DialogSupport` and `DialogCallbackRegistry` handle availability, scheduling and callbacks. `dialog.text.DialogTextLayout` measures Chinese, English and offset fonts in pixels. `dialog.widget.*` supplies buttons, inputs and pages. |
| `:nms:nms-api` | `nms.ServerVersion`, `HammerNms`, `EntityBridge`, `LeashBridge`, `WaypointBridge` and `ChunkBridge` cover virtual entities and leashes, locator waypoints and per-player chunk resends. |
| `:nms:nms-common` | `nms.common.HammerNmsLoader` chooses the matching native adapter at runtime. |

## Include the library

Place this repository beside the plugin. Set the Gradle property `commonsVersion` to match the library, then add these declarations to the plugin and include the selected modules in its JAR.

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

For native access, also include `nms-api`, `nms-common` and every implementation in [settings.gradle.kts](settings.gradle.kts) at runtime. Adapters cover waypoint and dialog packets, identifiers, read-only JOML transforms, world entity IDs, position packet constructors and sound registration.

## Runtime behavior

Without Paper dialogs, `DialogSupport.isSupported()` returns `false` to avoid loading missing classes. `runOnPlayer` schedules on the player's entity thread. A callback exception never triggers a scheduling retry. Call `close()` on `DialogCallbackRegistry` at reload or shutdown to release references from Adventure’s `DialogAction.customClick` cache. The dialog module uses `ComponentLike#asComponent()` to avoid changes in the binary return type of `TextComponent.Builder#build()`.

The database uses `PRAGMA journal_mode=WAL`, `synchronous=NORMAL` and `busy_timeout=5000`. Use `initializeSchema(List<String>)` to create tables and indexes in one transaction. `HammerNmsLoader.get()` reads `Bukkit.getMinecraftVersion()` to load a shared adapter on first use.

```java
HammerNms nms = HammerNmsLoader.get();
if (DialogSupport.isSupported()) {
    DialogSupport.runOnPlayer(this, player, () -> player.showDialog(dialog));
}
```

Run `./gradlew test build` with a JDK. The build validates the SHA-256 digest of each mapped server JAR and generates missing ones from official PaperMC patches.
