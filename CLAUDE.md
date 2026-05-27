# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Purpose

WearFocus forwards HyperOS Focus notifications from an Android phone to a Wear OS watch. HyperOS Focus is Xiaomi's equivalent of the iOS Dynamic Island — a live-activity display that surfaces real-time app state (calls, timers, navigation, etc.) in a compact overlay. The phone app captures these notifications via `NotificationListenerService` and relays them to the watch via the Wearable Data Layer API.

## Build Commands

```bash
./gradlew assembleDebug              # Build both modules (debug)
./gradlew :mobile:assembleDebug      # Build phone app only
./gradlew :wear:assembleDebug        # Build watch app only
./gradlew test                       # Unit tests
./gradlew :mobile:test               # Phone unit tests only
./gradlew connectedAndroidTest       # Instrumented tests (device required)
./gradlew lint                       # Lint all modules
```

Both modules share `applicationId = "moe.reimu.wearfocus"` — this is required for Wearable Data Layer pairing.

## Module Architecture

Two Gradle modules in the root:

- **`:mobile`** — Phone companion app (Android 14+, minSdk 34). Uses AppCompat + ConstraintLayout. Hosts a `NotificationListenerService` (`FocusNotificationService`) to capture HyperOS Focus notifications and will relay them to the watch via `WearableListenerService`.
- **`:wear`** — Wear OS app (minSdk 34). Uses Jetpack Compose for the main UI, ProtoLayout for tiles, and the Complications API for watch face integration.

Shared centralized dependency versions live in `gradle/libs.versions.toml`.

## Phone ↔ Watch Communication

Both modules depend on `play-services-wearable:18.0.0`. The intended pattern:

- **Phone → Watch**: `MessageClient.sendMessage()` or `DataClient.putDataItem()` to push focus-notification payloads.
- **Watch → Phone**: `CapabilityClient` / `NodeClient` to discover connected nodes.
- Both sides register a `WearableListenerService` subclass in their `AndroidManifest.xml` to receive incoming messages/data changes.

This communication layer is **not yet implemented** — the current code is template scaffolding.

## Wear OS Components

The watch module has three entry points:

| Class | Type | Notes |
|---|---|---|
| `presentation/MainActivity.kt` | `ComponentActivity` | Compose UI, main watch screen |
| `tile/MainTileService.kt` | `TileService` | ProtoLayout (not Compose) tiles |
| `complication/MainComplicationService.kt` | `SuspendingComplicationDataSourceService` | SHORT_TEXT complications |

Tiles use `AsyncListenableFuture` (Guava) for async responses; complications use Kotlin suspend functions.

## Key Dependencies

- **Compose BOM `2025.12.00`** — pins all Compose library versions
- **Wear Compose Material3 `1.5.6`** — `WearApp`, `AppScaffold`, `ScreenScaffold`, `TransformingLazyColumn`, `EdgeButton`
- **Wear ProtoLayout Material3 `1.3.0`** — used in `MainTileService` for tile layouts
- **Kotlin `2.2.10`**, **AGP `9.1.1`**, **Gradle `9.3.1`**
