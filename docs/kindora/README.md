# Kindora: Bot's Better World

Kindora is an educational adventure game inside the Tamixa app (Fun & Learn → Games). It has 5 worlds and 20 levels, worth up to 60 stars. Pip, the helper robot, is the companion.

## Where the code lives

Everything is in `mobile/composeApp/src/commonMain/kotlin/com/tamixa/`:

| Area | File | What it does |
|---|---|---|
| Catalogue | `game/kindora/KindoraCatalog.kt` | The worlds and the 20 levels (story, Pip line, objective, takeaway, primary mechanic), the 14 mechanics and the 4 age groups |
| Engine | `game/kindora/KindoraEngine.kt` | Pure, unit-tested puzzle engines with serialisable state, plus scoring (stars and the Kindness & Knowledge score) |
| Level content | `game/kindora/KindoraLevels.kt` | Each level's puzzle for each age group (age changes the real configuration) |
| Persistence | `game/kindora/KindoraProgress.kt` | Best result per level, settings, age, seen facts and the paused puzzle, saved as JSON through `PreferencesPort` (DataStore / NSUserDefaults) |
| Art | `ui/screen/kindora/KindoraArt.kt` | Design tokens, Pip (12 moods, 5 cosmetics), Earth and the 5 world scenes. All drawn in code, with no image assets |
| Screens | `ui/screen/kindora/KindoraUi.kt`, `KindoraLevelScreen.kt` | Home, worlds, level map, settings, plus the level flow: preview → play → pause → complete, and world complete |

Rewards go to the shared Tamixa economy as game `kindora`, level key `level-1` … `level-20`. The server (`GameRewardService`) accepts only those 20 keys and pays once per level. A replay pays only for stars it improves.

## Rules the code guarantees (unit-tested)

- The campaign has exactly 20 levels in 5 worlds of 4, and 60 stars at most.
- All 14 mechanics are used, and no level repeats the previous level's mechanic.
- Stars are 1–3 per completed level. Hints and fixed mistakes never take every star away, and ages 1–3 always earn 3.
- A replay keeps the best result. Totals never count a level twice.
- A world completes only when all 4 of its levels are done. The next world unlocks after that.
- Corrupt or tampered save data is ignored or clamped instead of crashing the game.

## Status (2026-11-06)

| Item | Status |
|---|---|
| Home, worlds, level map, settings, pause, completion, world completion | Built and tested on the emulator |
| Level 1: Pip's First Clean Park (sorting, all 4 ages) | Built. Played end to end on the emulator (wrong drop → explanation → fix → complete → reward → replay with no double reward), and resume after an app restart verified |
| Levels 2–20 | Catalogue entries exist (story, objective, takeaway). The puzzles still need to be built; until then their preview honestly says "still building" |
| Pip's Daily Discovery (4 activities) | Not built |
| Background music | Not built. There is no music track in the app, so there is no music toggle yet |
| Tamil translation of Kindora | Not built (English only so far) |

### Engines planned for levels 2–20

These reuse the shared state, scoring and UI shell:

- **Sort**: built (L1). Will be reused for L6 Ocean Rescue as a drag-out rescue.
- **Find**: tap hotspots in a scene (L2 exploration, L9 tap-to-select).
- **Budget**: choose items under a limit (L3 supplies, L13 energy).
- **Sequence**: order steps (L4).
- **Simulation**: controls feeding meters with target ranges (L5 garden, L19 planet).
- **Choice**: scenes with clues and branching options (L7 café, L10 and L16 deduction, L18 and L20 multi-step).
- **Grid**: placement, routes and paths (L8 habitat, L11 route, L15 path, L17 city).

## Release size baseline

Measured before Kindora, from commit `30eebf5` with `assembleProdRelease` / `bundleProdRelease` (R8 and resource shrinking on).

| Metric | Value |
|---|---|
| Release APK (universal; the app has no splits) | 32.29 MB (32,286,844 bytes) |
| AAB | 38.56 MB (38,555,407 bytes) |
| Device-specific download | Not measured. Needs `bundletool` (not installed) |
| Installed storage | Not measured |
| `classes.dex` | 3.98 MB compressed (8.86 MB raw) |
| `assets/` total | 21.13 MB, mostly PNG images in `composeResources/drawable` (onboarding heroes 1.4–2.1 MB each, icons around 1 MB each) |

The biggest size win available is converting those PNGs to WebP. That touches other app features, so it needs approval first. Kindora itself adds no image or audio assets.
