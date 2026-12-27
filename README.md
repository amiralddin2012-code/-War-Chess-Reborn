# ♔ War Chess Reborn

Modern reimagining of **War Chess (2026)** — Android 9→16 / ARM64.

## Features
- ✅ Complete chess engine (Castling, En-Passant, Promotion, 50-move)
- ✅ Alpha-Beta AI with Quiescence & 4 personalities
- ✅ 5 chapters • 12 campaign missions
- ✅ **Mate-in-N Puzzles** with automatic verification
- ✅ **LAN Multiplayer** via NsdManager + Socket
- ✅ **Filament 3D renderer** with glTF asset schema + Canvas fallback
- ✅ Jetpack Compose 2.5D board with animations
- ✅ Edge-to-Edge Android 15/16 support

## Build
```bash
chmod +x setup.sh && ./setup.sh
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
