# Asset pipeline

Run `python3 scripts/generate_assets.py` to create development-only GLB geometry in `androidApp/src/main/assets/models/`.

The current generated geometry is a CI smoke-test placeholder, not a production fantasy asset pack. Replace it with authored or properly licensed models before calling the game visually complete. Keep model origins centered, forward axis +Z, scale in meters, and export glTF 2.0 binary (.glb) with PBR materials.

Recommended production asset groups:
- `models/board.glb`
- `models/pieces/{king,queen,rook,bishop,knight,pawn}.glb`
- `models/biomes/{desert,forest,ice,graveyard,catacombs}.glb`
- `materials/pbr_materials.json`
- `biomes/biomes.json`
