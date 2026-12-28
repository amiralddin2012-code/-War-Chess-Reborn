# War Chess Reborn — Design Reference

## Asset Pack v1.0

The source SVG is preserved at [war-chess-reborn-asset-pack-v1.svg](./war-chess-reborn-asset-pack-v1.svg).

Use it as the visual direction reference for the Android-first game implementation. It describes:

- **10 fantasy factions:** Celestial Order, Emerald Enclave, Frostborn Legion, Royal Dawn, Stormweaver, Bone Legion, Crimson Pact, Shadow Covenant, Plagueborn, and Infernal Court.
- **Six chess roles:** pawn, rook, knight, bishop, queen, and king.
- **Six board biomes:** Desert, Forest, Frozen, Graveyard, Catacombs, and Sky Sanctum.
- **Four isometric battlefield concepts:** Desert Battlefield, Frozen Wastes, Shadow Realm, and Sky Sanctum.
- **Visual effects:** Holy Aura, Fire Blast, Ice Shield, Shadow Veil, and Target Glow.

## Integration guidance

1. Treat the SVG as an art-direction and layout reference, not as the final real-time 3D asset set.
2. Keep the existing Kotlin Multiplatform project structure. Runtime Android assets belong under `androidApp/src/main/assets/`; shared game rules and data models belong in `core/`.
3. Convert approved piece concepts into optimized, individually named GLB models with consistent scale, pivot/origin, materials, and level-of-detail variants before wiring them into Filament.
4. Implement biomes as reusable PBR material and environment configurations. Keep board geometry, faction identity, and VFX definitions separate so they can be combined without duplicating models.
5. Recreate animated SVG effects as runtime particle/shader/animation effects; do not assume SVG animation will play inside Filament.
6. Build a faction-to-piece mapping and validate all six roles for every faction. The reference currently reuses common silhouettes and only supplies a few explicit evil overlays, so unique faction models still require production work.

## Current status

This commit adds the source design reference and this integration guide only. It does not replace existing runtime models, generate production GLB files, or claim that the 3D factions/biomes/VFX are implemented.
