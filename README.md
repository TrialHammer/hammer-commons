# Hammer Commons

Shared Folia/Paper runtime utilities, SQLite WAL persistence primitives, entity protection guards, and compile-time type-safe multi-version NMS bridges (`1.21.4` through `26.4.1+`) consumed via Gradle composite builds (`includeBuild("../hammer-commons")`) across workspace plugins.

## Modules

- `commons-core`: Folia-safe scheduler helpers (`scheduler/`), SQLite WAL connection & schema migration template (`storage/`), and `/kill` selector & vehicle rig protection (`protection/`).
- `commons-dialog`: Multi-version & Folia-safe Paper `Dialog` components (`support/DialogSupport`, leak-free `support/DialogCallbackRegistry`), pixel-accurate CJK/ASCII/Nexo shift-font typography (`text/DialogTextLayout`), and high-contrast button/input/page builders (`widget/`).
- `nms:nms-api`: Version-neutral SPI (`ServerVersion`, `HammerNms`, `EntityBridge`, `LeashBridge`, `WaypointBridge`, `ChunkBridge`).
- `nms:nms-common`: Runtime adapter loader (`HammerNmsLoader`) and JUnit 5 version-resolution tests.
- `nms:nms-v1_21_4`: `1.21.4`–`1.21.5` Mojang-mapped adapter.
- `nms:nms-v1_21_8`: `1.21.6`–`1.21.10` Mojang-mapped adapter (adds native Locator Bar waypoints).
- `nms:nms-v1_21_11`: `1.21.11`–`26.1.x` Mojang-mapped adapter (`Identifier` ABI).
- `nms:nms-v26_3`: `26.2`–`26.3.x` Mojang-mapped adapter (`EntityTypes`, `ServerLevel#getNextEntityId`, 5-arg `ClientboundEntityPositionSyncPacket`).
- `nms:nms-v26_4`: `26.4` / `26.4.1+` Mojang-mapped adapter (6-arg `ClientboundEntityPositionSyncPacket`).

## Build & Test

```bash
./gradlew build test
```
