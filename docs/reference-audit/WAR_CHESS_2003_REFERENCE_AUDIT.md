# War Chess (2003) — Reference Audit and Reproduction Specification

**Status:** Phase B baseline implementation in progress — reference study and repository gap audit  
**Target:** Windows release of War Chess (© 2003 XS Games / SuperEmpire Interactive), with PC/PS2 differences to be verified before implementation.  
**Rule:** Do not invent replacement mechanics, factions, menus, arenas, or presentation while claiming fidelity to the reference.

## 1. Evidence and confidence

Primary evidence currently available:
- Windows readme: https://oldgamesdownload.com/readme/war-chess-windows-readme-english/
- Gameplay and pause-menu guide: https://strategywiki.org/wiki/War_Chess/Gameplay
- Controls guide: https://strategywiki.org/wiki/War_Chess/Controls
- Piece guide: https://strategywiki.org/wiki/War_Chess/Pieces
- Screenshot captions: https://www.mobygames.com/game/31199/war-chess/screenshots/
- Press-kit/game description and videos: https://www.igdb.com/games/war-chess/presskit
- Box/manual scan: https://schaakcomputers.nl/computerschaak/War%20Chess/War%20Chess.pdf

The Windows readme is the strongest version-specific source for controls and feature claims. Some secondary guides conflict on arena count (10 vs 11), and the readme explicitly says save/load and audio-volume controls did not work in that particular build. Treat those as version-dependent, not silently resolved facts.

## 2. Original game identity and core promise

War Chess is a full-3D fantasy presentation of orthodox chess. The chess rules remain the strategic foundation; fantasy warriors and creatures physically represent the chess pieces. The two sides are fantasy hosts:
- Light/White: humans, elves, dwarves and other light-aligned fantasy creatures.
- Dark/Black: undead and other dark creatures.
- The Windows screenshot captions identify a Pegasus-like Knight, an Elven Queen, a Skeleton Pawn, and a dark Queen depicted as a witch/sorceress. These are concrete reference clues; do not replace them with unrelated generic chess tokens.

The reference describes 6 chess piece roles and 16 pieces per side (32 total): Pawn, Rook, Knight, Bishop, Queen, King. Piece colors are described in the in-game guide as blue for White and red for Dark. The exact model-to-role mapping for every piece still requires frame-by-frame visual inspection of the original game.

## 3. Arena and world presentation

- Windows readme: 11 different arenas.
- Public descriptions name forests, deserts, ice, lava, dragon cave, ancient temples/ruins and jungle sanctuaries.
- All arena environments and chess characters are 3D.
- Camera supports manual control and automatic camera behavior that follows/exposes exciting moments.
- Exact full list, visual layout, lighting, board geometry, environmental props, camera start position and per-arena ambience are not fully established from text sources yet. They must be recorded from original gameplay footage or a legally obtained running copy before being treated as final.

**Do not substitute a newly invented six-biome set and label it a faithful recreation of the original eleven arenas.**

## 4. Gameplay and game flow

### Main menu / setup
The gameplay guide lists these main-menu destinations:
- New Game
- Load Game
- Network Game
- Options
- Help
- Credits
- Exit

The guide's sentence says “six options” but enumerates seven; preserve the enumerated destinations pending confirmation from an original menu capture.

New Game setup asks for an arena and difficulty. The guide lists these play modes:
- Single Player as White against the Dark computer opponent.
- Single Player as Dark against the White computer opponent.
- Turn-by-turn / pass-and-play for two people.
- Automatic Battle, with the computer controlling both sides.

Difficulty is described as 10 levels in the Windows readme. The guide also describes a difficulty slider.

### Board and move interaction
- Standard 8×8 board: 64 squares, 32 light and 32 dark.
- The 3D battlefield is accompanied by a movable/pop-up 2D mini chessboard that mirrors the live position.
- A player can select/move pieces through either the 3D view or the 2D mini-board.
- Windows readme: left-click selects a piece; right-click selects the destination square; drag-and-drop is supported in the 2D board.
- Legal moves are highlighted.
- The game interface includes captured-piece display and move notation.
- Standard chess notation is shown, including piece letters, captures, castling, check (+) and checkmate (#).

### Capture, checkmate and end states
- A capture moves the attacking piece onto the occupied destination square and removes the captured piece.
- Pieces have attack and death animations. Secondary descriptions say these are generic per piece and are not unique for every attacker-victim pairing.
- After checkmate, a hurricane sweeps the losing side's remaining pieces around the board (documented by the gameplay guide).
- Draw is possible when neither side can possibly checkmate.

### Pause/options overlay
The gameplay guide lists 14 in-game pause controls:
1. Difficulty
2. Fast Movement
3. Automatic Camera
4. Show Board
5. Show Captured
6. Show Game Status
7. Gamma
8. Sound
9. Music
10. Save Game
11. Load Game
12. Main Menu
13. Hint!
14. Continue

The Windows readme warns that sound/music volume controls and save/load were not implemented in that particular build. Therefore, their presence in the guide does not prove they worked in every release.

### Camera controls (Windows)
- Drag with left mouse button in the 3D view to orbit/look around the board.
- Mouse wheel zoom; + / - and Page Up / Page Down also zoom.
- W/A/S/D and arrow keys move the camera (controls guide).
- ESC opens the pause/options menu.
- Automatic camera can focus on the moving piece / exciting events.

### Network
- Windows readme advertises network play through DirectPlay.
- Other descriptions mention local two-player and network multiplayer.
- The exact lobby, connection, synchronization and disconnect behavior must be observed from the original build; the current project's LAN discovery is not evidence of compatibility with the original network flow.

## 5. Current War Chess Reborn repository audit

Branch audited: `feature/android3d-kmp-restructure`.

### Existing work that is genuinely present
- Shared Kotlin chess rules engine and tests.
- Android Compose interface.
- Filament renderer and camera orbit/pinch-zoom input.
- Board tap-to-square ray mapping.
- Procedurally generated GLB development assets.
- Six currently selectable arena assets.
- Two new baseline army variants (White/light host and Dark/undead host), with six GLB role models per side; legacy experimental faction assets remain generated but are no longer selectable in the match UI.
- Selection/legal/last-move highlights.
- Basic move interpolation and procedural sound effects.
- Android CI currently compiles, tests, lints and packages a debug APK.

### Material fidelity gaps
1. **Main menu mismatch:** current menu offers Quick Match, Campaign, Puzzles and LAN. It does not reproduce the original New Game / Load Game / Network Game / Options / Help / Credits / Exit flow. Campaign and puzzle navigation are additions, not original War Chess menu behavior.
2. **Game setup mismatch:** Quick Match hardcodes White vs AI, tactical personality and depth 2. There is no faithful side selection, four-mode setup, arena selection screen or ten-step difficulty selection before the match.
3. **Arena mismatch:** current UI exposes six generated arenas, while the Windows readme says eleven. Current names/themes are newly invented and not verified as original arena reproductions.
4. **Army/model progress and remaining mismatch:** the match UI now fixes the sides to a White/light host and a Dark/undead host, and the generator exports 12 corresponding GLB role variants. These are still procedural approximations; the documented Pegasus Knight, Elven Queen, Skeleton Pawn and witch/sorceress Dark Queen silhouettes have not yet been individually recreated or visually validated. Legacy experimental faction assets remain in the generator for compatibility but are no longer exposed as selectable armies.
5. **Character quality mismatch:** current `scripts/generate_assets.py` constructs geometry procedurally from primitive shapes and vertex colors. This is placeholder geometry, not the original authored character meshes, and not production cinematic models.
6. **Capture animation missing:** current renderer animates a surviving piece between squares. The capture path does not run a dedicated attacker action plus victim death animation. It rebuilds visible instances from the new board state; the captured piece is removed without a reference-matched combat sequence.
7. **Identity mapping risk:** the renderer associates old and new pieces using only side and piece type, then nearest-square matching. With multiple pawns/rooks/etc., this can associate the wrong physical model to a logical piece and animate the wrong miniature. Stable piece identity and explicit move/capture events are required.
8. **2D mini-board missing from the 3D game screen:** current `GameScreen` shows the 3D view and a short text strip of recent moves, not the original movable 2D board overlay.
9. **Captured pieces panel missing:** no captured-piece rack/list matching the original UI.
10. **Game HUD/pause menu incomplete:** no equivalent of the original fourteen pause controls, notation/status visibility toggles, fast movement, automatic camera toggle, gamma, independent sound/music controls, hint, save/load, or continue menu.
11. **End-game presentation missing:** no checkmate hurricane sequence.
12. **Network mode not equivalent:** current network screen uses a custom LAN service discovery flow and renders a 2D board in network play; it does not reproduce the documented original network game experience.
13. **Audio mismatch:** current sounds are synthesized procedural effects; no verified original-style fantasy soundtrack, ambient arena beds, or independent music/SFX mixing.
14. **Visual validation gap:** GLB validation checks file structure, attributes and triangle counts only. It does not validate character anatomy, materials, texture maps, rigging, animation clips, lighting, arena composition, camera framing or visual similarity.
15. **No original-reference acceptance tests:** existing tests validate chess rules, camera math and selected view-model behavior, not parity with War Chess's UI, modes, controls, capture choreography or arenas.

## 6. Required faithful-recreation plan (do not skip order)

### Phase A — reference capture and specification lock
- Capture every original menu, setup screen, arena preview, in-game HUD, pause panel, help/tutorial page and end-game screen.
- Record all 11 arena names and visual features from the Windows build.
- Record each of the 12 side/role character designs (six roles × two sides), scale, silhouette, colors, weapons, idle stance and animation clips.
- Record camera defaults, orbit limits, zoom limits, automatic-camera triggers and framing.
- Record every interaction and sound/music behavior.
- Resolve Windows vs PS2 differences and documented build-specific save/load/audio limitations.

### Phase B — faithful core loop and UI
- Rebuild original menu, new-game setup, four game modes, 10-level difficulty, mini-board, 3D board input, legal-move highlighting, captured-piece panel, notation and pause options.
- Preserve orthodox chess legality and match state.
- Add persistent piece IDs and explicit Move / Capture / Check / Checkmate events.

### Phase C — faithful 3D presentation
- Replace procedural primitive pieces with authored/licensed humanoid and creature models matching the observed reference silhouettes.
- Use rigged skeletal animation clips for idle, move, attack, hit/death and victory/defeat.
- Recreate the 11 arenas with distinct board architecture, surrounding set dressing, lighting, fog/atmosphere and camera composition.
- Implement the original generic attack/death choreography first; only add differentiated combat later if deliberately chosen as an enhancement.

### Phase D — acceptance and only then modernization
- Verify every mode, every piece role, legal and illegal moves, captures, promotion, castling, check, checkmate, draw and game restart.
- Verify all camera gestures and all UI panels on target Android devices.
- Compare captured reference frames against the implementation at matching camera angles.
- Only after the faithful baseline is accepted should Reborn-specific changes be proposed and implemented.

## 7. Legal and asset boundary

Recreate the documented rules, interaction patterns, game flow and high-level visual direction. Do not copy proprietary source code, extracted meshes, textures, music or sound recordings unless the user supplies assets they are authorized to use. Original screenshots/video may be used as visual reference; newly authored or properly licensed assets should be used in the remake.

## 8. Acceptance gate

The current repository is **not yet a faithful War Chess remake**. Passing CI proves code compiles/tests and an APK is packaged; it does not prove visual parity, full gameplay parity, device performance or original-game fidelity.

No further faction/arena/FX expansion should be treated as priority until Phase A is complete and the user approves the locked reference specification.
