# Abacus Speed Maths

A standalone Soroban game in Fun & Learn → Games, next to Tangram. It has 20 levels in 4 operations (60 stars) and 4 game modes. The player answers every question by moving abacus beads. There is no typed input.

## Where the code lives

Everything is in `mobile/composeApp/src/commonMain/kotlin/com/tamixa/`:

| Area | File | What it does |
|---|---|---|
| Soroban and methods | `game/abacus/AbacusEngine.kt` | `Soroban` bead state (heaven bead + 4 earth beads per rod, tap/drag/reset, value read from the beads); `AbacusMethod`: real bead-by-bead methods (5's and 10's friends, carrying, borrowing, partial products, place-value division with a quotient tally, repeated addition) |
| Questions | `game/abacus/AbacusQuestions.kt` | `AbacusMath` (answers, exact-division and capacity checks), the 20 levels and time limits, and the random generator with per-level boundary rules. It also builds Accuracy and Daily (seeded by date + player id) question sets |
| Runs and scoring | `game/abacus/AbacusRun.kt` | Level and mode runs: submit, skip after a wrong try, next question, timer tick, stop. Scoring: 100 first try, 50 after a fix, +100 completion, speed bonus capped at 50 |
| Progress | `game/abacus/AbacusProgress.kt` | Best result per level, unlocking, per-operation and per-mode stats, daily history and streaks, tutorials seen, paused level, settings. Saved as JSON through `PreferencesPort` (`abacus_progress`) |
| Lessons | `game/abacus/AbacusTutorialContent.kt` | Basics lesson and 4 operation lessons as data: explain pages, worked demos, "make this number" tries, guided practice |
| Screens | `ui/screen/abacus/` | `AbacusSoroban.kt` (the interactive board), `AbacusScreens.kt` (home, how to play, learn, levels, modes, daily, progress, settings), `AbacusTutorialScreen.kt`, `AbacusPlayScreen.kt` (ready, play, pause, results) |

Routes are under `puzzle/abacus/…` (`Screen.kt`, `TamixaNavHost.kt`). `openAbacusLevel` shows the basics lesson before the first level, then each operation's lesson before levels 1, 6, 11 and 16. Skipping a lesson counts as seen, and every lesson can be replayed from Learn Abacus.

Rewards use the shared Tamixa economy as game `abacus-speed-maths`, with level keys `level-1` to `level-20` (`GameRewardService` accepts only those). Only completed levels with at least 1 star are reported.

## Rules (unit-tested: `commonTest/.../game/abacus/`)

- Bead values, place value, tap/drag moves and invalid moves; every worked method ends on the right answer, and every step moves one kind of bead on one rod.
- 10 questions per level, the right operation, no repeats, inside each level's range. No negative results, remainders or division by zero, and everything fits on 5 rods.
- Harder levels need more digits, more carrying/borrowing, or bigger answers. Time limits shrink within each operation (the given table).
- Time Attack ends at 60 s, Accuracy has 10 questions, Endless ends on the first wrong answer. Daily is the same all day for a player, changes the next day, and records one official score a day.
- Stars: 3 at 90 %+ first-try accuracy, 2 at 70 %+, 1 for completing with any correct answer, 0 when time runs out. The next level unlocks with 1 star. Replays keep the best result.
- Progress, a paused level and daily history survive a restart; broken saves are ignored or clamped.

## Timer

The timer counts with `TimeSource.Monotonic` only while playing. It stops on Pause and when the app goes to the background (`OnAppBackground`). Pause hides the question. A level in progress is saved every 3 s, on pause and on leaving, so it can be continued later with the same questions and the same time left. Lessons have no timer.

## Not built / known limits

- Background music: the app has no music track, so there is no music setting (sound effects work).
- Remainder questions: every division is exact. The remainder method exists in `AbacusMethod.division`, but no level uses it.
- English only.
- Time limits are the ones given in the brief. They have not been checked with real children. Levels 15 to 20 (70 to 90 s for 10 questions) may be tight for younger players.

## Size (release, `assembleProdRelease` / `bundleProdRelease`)

| | Before Kindora and Abacus (`30eebf5`) | With Kindora and Abacus (`12350b6`) | Abacus only, Kindora removed | Abacus vs `30eebf5` |
|---|---|---|---|---|
| APK | 32,286,844 B | 32,648,216 B | 32,435,176 B | +148 KB |
| AAB | 38,555,407 B | 39,374,478 B | 38,908,780 B | +353 KB |

Abacus adds no image or audio files. Device-specific download size and installed size were not measured, because `bundletool` is not installed.
