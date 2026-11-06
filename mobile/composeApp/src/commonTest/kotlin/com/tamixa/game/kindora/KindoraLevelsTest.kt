package com.tamixa.game.kindora

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Plays every level for every age group with a solver that only uses legal moves, proving all 80 configurations
 * can be completed, and checks that wrong moves are explained and never solve a level.
 */
class KindoraLevelsTest {

    /** Solves [p] from [start] and returns the final feedback (must be Solved). */
    private fun solve(level: Int, age: KindoraAge, p: KindoraPuzzle, start: KindoraState = KindoraGame.initial(p)): Pair<KindoraState, KindoraFeedback> {
        var s = start
        var last: KindoraFeedback = KindoraFeedback.Info("")
        fun apply(r: Pair<KindoraState, KindoraFeedback>) { s = r.first; last = r.second }
        when (p) {
            is KindoraPuzzle.Sort -> SortEngine.required(p.spec).forEach { t -> apply(SortEngine.drop(p.spec, s as SortState, t.id, t.target!!)) }
            is KindoraPuzzle.Match -> SortEngine.required(p.spec).forEach { t -> apply(SortEngine.drop(p.spec, s as SortState, t.id, t.target!!)) }
            is KindoraPuzzle.Find -> FindEngine.targets(p.spec).forEach { spot ->
                apply(FindEngine.tap(p.spec, s as FindState, spot.id))
                apply(FindEngine.choose(p.spec, s as FindState, spot.options.indexOfFirst { it.correct }))
            }
            is KindoraPuzzle.Budget -> {
                val spec = p.spec
                // Cheapest non-wasteful option for each need, plus everything required.
                val pick = spec.needs.map { n -> spec.options.filter { it.covers == n.id && it.wasteful == null }.minBy { it.cost }.id }.toSet() +
                    spec.options.filter { it.required }.map { it.id }
                spec.options.forEach { o -> if ((o.id in pick) != (o.id in (s as BudgetState).selected)) apply(BudgetEngine.toggle(spec, s as BudgetState, o.id)) }
                apply(BudgetEngine.check(spec, s as BudgetState))
            }
            is KindoraPuzzle.Sequence -> p.spec.steps.forEach { apply(SequenceEngine.tap(p.spec, s as SequenceState, it.id)) }
            is KindoraPuzzle.Sim -> {
                val spec = p.spec
                val ranges = spec.controls.map { it.min..it.max }
                fun search(i: Int, values: Map<String, Int>): Map<String, Int>? {
                    if (i == spec.controls.size) return values.takeIf { v -> spec.meters.all { SimEngine.inZone(spec, SimState(v), it) } }
                    for (v in ranges[i]) search(i + 1, values + (spec.controls[i].id to v))?.let { return it }
                    return null
                }
                val solution = search(0, emptyMap()) ?: fail("Level $level ($age): no setting puts every meter in its healthy zone")
                spec.controls.forEach { c ->
                    var cur = (s as SimState).values[c.id] ?: c.initial
                    val target = solution.getValue(c.id)
                    while (cur != target) { apply(SimEngine.adjust(spec, s as SimState, c.id, if (target > cur) 1 else -1)); cur = (s as SimState).values.getValue(c.id) }
                }
                apply(SimEngine.check(spec, s as SimState))
            }
            is KindoraPuzzle.Choice -> repeat(20) {
                val st = s as ChoiceState
                if (st.finished) return@repeat
                val scene = p.spec.scene(st.current)
                apply(ChoiceEngine.choose(p.spec, st, scene.options.indexOfFirst { it.correct }))
            }
            is KindoraPuzzle.Route -> {
                val spec = p.spec
                // Shortest safe path, then walk it, waiting at red signals.
                val prev = mutableMapOf<Int, Int>()
                val queue = ArrayDeque(listOf(spec.start)); val seen = mutableSetOf(spec.start)
                while (queue.isNotEmpty()) { val c = queue.removeFirst(); for (n in RouteEngine.neighbours(spec, c)) if (n !in seen && RouteEngine.walkable(spec.at(n))) { seen += n; prev[n] = c; queue.add(n) } }
                if (spec.goal !in seen) fail("Level $level ($age): the library can't be reached safely")
                val path = generateSequence(spec.goal) { prev[it] }.toList().reversed().drop(1)
                for (cell in path) {
                    var guard = 0
                    while (spec.at(cell) == 's' && !RouteEngine.green(spec, s as RouteState) && guard++ < 10) apply(RouteEngine.wait(spec, s as RouteState))
                    apply(RouteEngine.step(spec, s as RouteState, cell))
                }
            }
            is KindoraPuzzle.Path -> {
                val pieces = KindoraContent.gardenSolutions.getValue(age)
                p.spec.maxPieces?.let { assertTrue(pieces.size <= it, "Level $level ($age): known solution uses ${pieces.size} > $it pieces") }
                pieces.forEach { apply(PathEngine.toggle(p.spec, s as PathState, it)) }
                apply(PathEngine.check(p.spec, s as PathState))
            }
            is KindoraPuzzle.Place -> {
                KindoraContent.placeSolutions.getValue(level).getValue(age).forEach { (cell, item) ->
                    apply(PlaceEngine.select(p.spec, s as PlaceState, item))
                    apply(PlaceEngine.tapCell(p.spec, s as PlaceState, cell))
                }
                apply(PlaceEngine.check(p.spec, s as PlaceState))
            }
            is KindoraPuzzle.Multi -> {
                p.stages.forEachIndexed { i, (_, stage) ->
                    val m = s as MultiState
                    assertEquals(i, m.stage)
                    val (inner, f) = solve(level, age, stage, m.inner)
                    val (next, wrapped) = KindoraGame.advanceMulti(p, m, inner, f)
                    s = next; last = wrapped
                }
            }
        }
        return s to last
    }

    @Test
    fun everyLevelIsPlayableAndSolvableForEveryAge() {
        for (level in 1..KindoraCatalog.LEVEL_COUNT) for (age in KindoraAge.entries) {
            val puzzle = KindoraLevels.puzzle(level, age)
            val (state, feedback) = solve(level, age, puzzle)
            assertIs<KindoraFeedback.Solved>(feedback, "Level $level ($age) should be solved, got $feedback")
            assertTrue(KindoraGame.progress(puzzle, state) >= 0.99f, "Level $level ($age) progress should be full")
            assertEquals(3, KindoraScoring.stars(state.score, age), "A perfect play of level $level ($age) earns 3 stars")
        }
    }

    @Test
    fun everyLevelHasHintsThatCountAsHints() {
        for (level in 1..KindoraCatalog.LEVEL_COUNT) for (age in KindoraAge.entries) {
            val p = KindoraLevels.puzzle(level, age)
            val (s, text) = KindoraGame.hint(p, KindoraGame.initial(p))
            assertTrue(text.isNotBlank(), "Level $level ($age) needs a hint")
            assertEquals(1, s.score.hintsUsed)
        }
    }

    @Test
    fun ageGroupsReallyChangeEachLevel() {
        for (level in 1..KindoraCatalog.LEVEL_COUNT) {
            val sizes = KindoraAge.entries.map { size(KindoraLevels.puzzle(level, it)) }
            assertTrue(sizes.zipWithNext().all { (a, b) -> b >= a }, "Level $level should not get easier for older ages: $sizes")
            assertTrue(sizes.last() > sizes.first(), "Level $level: ages 12–15 must be bigger than ages 1–3: $sizes")
        }
    }

    @Test
    fun levelsGrowHarderAcrossTheCampaign() {
        for (age in KindoraAge.entries) {
            val sizes = (1..KindoraCatalog.LEVEL_COUNT).map { size(KindoraLevels.puzzle(it, age)) }
            val worlds = sizes.chunked(KindoraCatalog.LEVELS_PER_WORLD).map { it.average() }
            assertTrue(worlds.last() > worlds.first(), "For $age the last world should be bigger than the first: $worlds")
        }
    }

    /** Rough amount of work in a puzzle: things to handle + choices to weigh. */
    private fun size(p: KindoraPuzzle): Int = when (p) {
        is KindoraPuzzle.Sort -> p.spec.tokens.size + p.spec.bins.size
        is KindoraPuzzle.Match -> p.spec.tokens.size + p.spec.bins.size
        is KindoraPuzzle.Find -> p.spec.spots.size + p.spec.spots.sumOf { it.options.size }
        is KindoraPuzzle.Budget -> p.spec.needs.size + p.spec.options.size
        is KindoraPuzzle.Sequence -> p.spec.steps.size * 2 + p.spec.distractors.size
        is KindoraPuzzle.Sim -> p.spec.controls.size * 2 + p.spec.meters.size * 2
        is KindoraPuzzle.Choice -> p.spec.scenes.size + p.spec.scenes.sumOf { it.options.size + it.clues.size }
        is KindoraPuzzle.Route -> p.spec.width * p.spec.height
        is KindoraPuzzle.Path -> p.spec.width * p.spec.height + p.spec.beds.size * 3
        is KindoraPuzzle.Place -> p.spec.cols * p.spec.rows + p.spec.palette.size + p.spec.rules.size
        is KindoraPuzzle.Multi -> p.stages.sumOf { size(it.second) }
    }

    // ------------------------------------------------------------------------------------------- wrong moves

    @Test
    fun wrongMovesAreExplainedAndCanBeCorrected() {
        // Ocean: a sea creature never goes in the boat.
        val ocean = KindoraContent.oceanRescue(KindoraAge.INVENTOR)
        val jelly = ocean.tokens.first { it.id == "jelly" }
        val (s1, f1) = SortEngine.drop(ocean, SortState(), jelly.id, "boat")
        assertIs<KindoraFeedback.Incorrect>(f1); assertTrue(f1.message.contains("alive"))
        assertTrue(jelly.id !in s1.placed)

        // Water saver: a wrong fix is explained; the right one after it is a correction.
        val water = KindoraContent.waterSaver(KindoraAge.CREATOR)
        val drip = water.spots.first { it.id == "drip" }
        var fs = FindEngine.tap(water, FindState(), drip.id).first
        val (afterWrong, wrong) = FindEngine.choose(water, fs, drip.options.indexOfFirst { !it.correct })
        assertIs<KindoraFeedback.Incorrect>(wrong)
        fs = FindEngine.choose(water, afterWrong, drip.options.indexOfFirst { it.correct }).first
        assertEquals(1, fs.score.corrections)

        // Recycling factory: a distractor and an out-of-order step are both explained.
        val seq = KindoraContent.recyclingFactory(KindoraAge.CREATOR)
        assertIs<KindoraFeedback.Incorrect>(SequenceEngine.tap(seq, SequenceState(), "burn").second)
        assertIs<KindoraFeedback.Incorrect>(SequenceEngine.tap(seq, SequenceState(), "melt").second)

        // Safe street: stepping onto the road is refused.
        val street = KindoraContent.safeStreet(KindoraAge.EXPLORER)
        val road = (0 until street.width * street.height).first { street.at(it) == '#' && it in RouteEngine.neighbours(street, street.width) }
        val walked = RouteEngine.step(street, RouteEngine.step(street, RouteEngine.initial(street), street.width).first, road)
        assertIs<KindoraFeedback.Incorrect>(walked.second)

        // Habitat: milk is harmful and is not placed.
        val habitat = KindoraContent.habitatBuilder(KindoraAge.EXPLORER)
        val (ps, pf) = PlaceEngine.select(habitat, PlaceState(), "milk")
        assertIs<KindoraFeedback.Incorrect>(pf); assertEquals(null, ps.selected)

        // Energy: leaving the empty hall's lights on fails the check with a reason.
        val energy = KindoraContent.energyExplorer(KindoraAge.TODDLER)
        val es = BudgetEngine.toggle(energy, BudgetEngine.initial(energy), "led").first
        val (_, ef) = BudgetEngine.check(energy, es)
        assertIs<KindoraFeedback.Incorrect>(ef); assertTrue(ef.message.contains("Nobody"))

        // Planet: the starting coal-heavy planet is out of balance.
        val planet = KindoraContent.planetBalance(KindoraAge.INVENTOR)
        assertIs<KindoraFeedback.Incorrect>(SimEngine.check(planet, SimEngine.initial(planet)).second)

        // Garden channels: an empty channel network leaves beds dry.
        val garden = KindoraContent.communityGarden(KindoraAge.EXPLORER)
        assertIs<KindoraFeedback.Incorrect>(PathEngine.check(garden, PathState()).second)
    }

    @Test
    fun everyPuzzleStateSurvivesSaving() {
        val json = Json { ignoreUnknownKeys = true }
        for (level in 1..KindoraCatalog.LEVEL_COUNT) {
            val p = KindoraLevels.puzzle(level, KindoraAge.CREATOR)
            val state = KindoraGame.hint(p, KindoraGame.initial(p)).first
            val saved = KindoraSave.encode(KindoraSave(suspended = KindoraSuspended(level, KindoraAge.CREATOR.key, state = state)))
            val back = KindoraSave.decode(saved).suspended?.puzzleState
            assertEquals(state, back, "Level $level state should round-trip")
            assertTrue(KindoraGame.fits(p, back!!))
        }
        // The old Level-1-only save format still resumes.
        val old = KindoraSave.decode("""{"suspended":{"level":1,"age":"4-7","sort":{"placed":{"bottle":"plastic"}}}}""")
        assertEquals(mapOf("bottle" to "plastic"), (old.suspended?.puzzleState as SortState).placed)
        json.hashCode()
    }
}
