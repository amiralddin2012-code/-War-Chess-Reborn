# War Chess Reborn

A fantasy-war chess game with a shared Kotlin chess core and a native Android renderer.

## Repository layout

- `core/`: Kotlin Multiplatform rules engine, FEN, AI search, and shared tests.
- `androidApp/`: Android application, Compose HUD, Filament renderer, GLB assets, camera and platform storage.
- `iosApp/`: reserved for the second delivery phase; Android remains the active platform until its 3D gameplay is validated.
- `scripts/`: procedural development assets and ambient audio generation.

The Android source tree has been moved into `androidApp/src/main`; shared rules, AI, campaign, puzzle, animation and protocol code live in `core/src/commonMain`. The former `app/` module has been removed from the active project structure.

## Current Android baseline

- Android 9+ (API 28+) and ARM64.
- Kotlin 2.1 / Gradle 8.11.1 / Android Gradle Plugin 8.9.1.
- Filament 1.71.6 for real-time 3D rendering.
- Jetpack Compose HUD and native Android surface integration.
- In-game 3D camera presets: cinematic framing, tactical overview, 90-degree rotation, and reset; touch orbit and pinch zoom remain available.
- Shared chess rules and AI are isolated from Android APIs to enable the later iOS target.

## Build and validate

```bash
gradle :core:compileDebugKotlinAndroid
gradle :core:allTests
gradle :androidApp:assembleDebug
gradle :androidApp:testDebugUnitTest
gradle :androidApp:lintDebug
```

The debug APK is published by the Android CI workflow as `war-chess-android-debug-arm64`.

## Important asset policy

Generated placeholder geometry is development scaffolding only. A production fantasy battlefield requires authored or properly licensed GLB models, PBR materials, skeletal/transform animations, and audio. The renderer must not be described as a finished fantasy 3D game until those assets are loaded and chess pieces are synchronized with the engine state.
