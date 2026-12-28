# 3D Asset Schema — War Chess Reborn

Filament 3D rendering uses glTF 2.0. Assets are **optional**;
the app falls back to Canvas 2.5D if they are missing.

## Files
- `board_arena.glb` — 8x8 board plane, ~4×4 units, Y-up
- `pieces.glb` — 12 piece meshes (6 types × 2 colors)

## Expected Nodes
- `board_arena` root node containing `plane_0`
- `piece_pawn_white`, `piece_pawn_black`, ...
- Each piece: origin at center-bottom, size 0.4×0.8×0.4

## Generate Placeholders
```bash
python3 scripts/generate_placeholders.py
