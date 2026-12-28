# War Chess Reborn — Army Art Direction v2

This document translates the supplied 2003 gameplay references into an original, implementation-ready visual direction. It is not a claim that the current procedural meshes are already fully rigged or animated.

## Composition taken from the references

- The battlefield is the primary full-screen view, with a low-contrast 8×8 grid integrated into the terrain.
- The 2D chess board is a compact, gold-framed tactical inset in the upper-right corner. It mirrors the exact same board state and accepts taps.
- The camera is a wide three-quarter/isometric view. The army formations and environment must remain visible together.
- The two sides need distinct silhouettes and material palettes, not just different team colours.

## Original white host

Palette: polished silver, ivory, royal blue cloth, restrained gold trim, warm skin tones and luminous white/blue magic.

| Chess role | Character direction |
|---|---|
| Pawn | Human foot soldier, closed steel helm, blue tabard, short sword and kite shield. |
| Rook | Heavy fortress guard, broad tower shield, squared plate shoulders and crenellated helmet. |
| Knight | Mounted Pegasus lancer: complete four-legged white winged horse, armoured rider, feathered wings and lance. |
| Bishop | Elven cleric, long ivory/blue vestments, hood or circlet, ornate staff and restrained holy glow. |
| Queen | Elven sorceress/queen, flowing violet-blue gown, delicate crown, long hair, luminous spell in one hand. |
| King | Regal human commander, crown, layered plate, royal mantle and ceremonial sword. |

## Original dark host

Palette: charcoal iron, aged bone, dark crimson cloth, muted bronze, ember-red eyes and violet/black magic.

| Chess role | Character direction |
|---|---|
| Pawn | Skeletal infantry, exposed rib cage, battered shield and corroded blade. |
| Rook | Undead bulwark, massive spiked armour, heavy shield and fortress-like helmet. |
| Knight | Skeletal war mount with a distinct quadruped silhouette, ragged barding and undead rider. |
| Bishop | Hooded necromancer, bone staff, ritual ornaments and low violet aura. |
| Queen | Dark witch/sorceress, deep hood, long torn robes, crooked staff and controlled purple spell effects. |
| King | Lich warlord, jagged crown, layered black plate, bone trophies and restrained red fire. |

## Asset and animation contract

- Export separate GLB assets for each of the twelve role/faction combinations; never bake the entire army into one static mesh.
- Use a humanoid skeleton for biped roles and a separate quadruped skeleton for mounts. A mounted knight needs rider and mount rigs with a shared movement controller.
- Required clips: idle loop, locomotion, attack, hit reaction, capture/death, victory/defeat. Keep root motion disabled; the chess engine owns square-to-square movement.
- Animation events trigger VFX and audio cues; they must not alter legal chess state.
- Keep materials mobile-friendly: limited material slots, packed textures, sensible polygon budgets, and LODs for small screens.
- Preserve clear silhouettes at the tactical camera distance; small decorative details must not obscure the piece type.

## Current implementation boundary

The repository currently has faction-specific procedural geometry, individual piece instances, whole-piece movement interpolation, idle transform motion, procedural sound effects and procedural lighting. These are useful scaffolding, but they are not equivalent to skinned meshes, skeletal clips, a complete mount/rider rig, or a finished orchestral score. The next character milestone is the rigged GLB pipeline and animation playback in Filament.
