package com.tamixa.game.kindora

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * The other Kindora puzzle engines. Each is a pure state machine: (spec, state, action) → (state, feedback).
 * Wrong actions are explained and never end the level; a right answer after a miss counts as a correction.
 */

private fun KindoraScore.right(wasMissed: Boolean) = helpful().let { if (wasMissed) it.corrected() else it }

private fun <T> List<T>.hintAt(used: Int, fallback: String): String where T : CharSequence =
    (getOrNull(used.coerceAtMost(lastIndex)) ?: fallback).toString()

// ======================================================================================================= FIND
// Exploration (find hidden things, then choose their home) and tap-to-select (spot the problems, choose the fix).

data class FindOption(val label: String, val emoji: String, val correct: Boolean, val why: String)

data class FindSpot(
    val id: String,
    val label: String,
    val emoji: String,
    /** Position on the scene, 0..1. */
    val x: Float,
    val y: Float,
    /** Hidden things are small and faint until the child taps them. */
    val hidden: Boolean = false,
    /** Empty = a decoy that is already fine. */
    val options: List<FindOption> = emptyList(),
    val decoyNote: String = "",
) {
    val isTarget: Boolean get() = options.isNotEmpty()
}

enum class FindScene { BEDROOM, HOUSE }

data class FindSpec(
    val scene: FindScene,
    val spots: List<FindSpot>,
    val question: String,
    val hints: List<String>,
    /** Tap-to-select: tapping something that is fine counts as a (gentle) mistake. */
    val decoyIsMistake: Boolean,
)

@Serializable
@SerialName("find")
data class FindState(
    val discovered: Set<String> = emptySet(),
    val resolved: Set<String> = emptySet(),
    val open: String? = null,
    val missed: Set<String> = emptySet(),
    override val score: KindoraScore = KindoraScore(),
) : KindoraState

object FindEngine {
    fun targets(spec: FindSpec) = spec.spots.filter { it.isTarget }
    fun isSolved(spec: FindSpec, s: FindState) = targets(spec).all { it.id in s.resolved }
    fun progress(spec: FindSpec, s: FindState) = targets(spec).let { t -> if (t.isEmpty()) 1f else t.count { it.id in s.resolved } / t.size.toFloat() }

    fun tap(spec: FindSpec, s: FindState, spotId: String): Pair<FindState, KindoraFeedback> {
        val spot = spec.spots.firstOrNull { it.id == spotId } ?: return s to KindoraFeedback.Info("")
        if (!spot.isTarget) {
            val score = if (spec.decoyIsMistake) s.score.mistake() else s.score
            return s.copy(score = score, open = null) to KindoraFeedback.Info(spot.decoyNote.ifBlank { "${spot.label} is fine just as it is." })
        }
        if (spot.id in s.resolved) return s to KindoraFeedback.Info("${spot.label} is already sorted out. Look for something else!")
        return s.copy(open = spot.id, discovered = s.discovered + spot.id) to
            KindoraFeedback.Info(if (spot.hidden && spot.id !in s.discovered) "You found ${spot.label}! ${spec.question}" else "${spot.label}: ${spec.question}")
    }

    fun choose(spec: FindSpec, s: FindState, optionIndex: Int): Pair<FindState, KindoraFeedback> {
        val spot = spec.spots.firstOrNull { it.id == s.open } ?: return s to KindoraFeedback.Info("")
        val option = spot.options.getOrNull(optionIndex) ?: return s to KindoraFeedback.Info("")
        if (!option.correct) {
            return s.copy(missed = s.missed + spot.id, score = s.score.mistake()) to KindoraFeedback.Incorrect(option.why)
        }
        val next = s.copy(resolved = s.resolved + spot.id, open = null, score = s.score.right(spot.id in s.missed))
        val msg = option.why.ifBlank { "Yes! ${spot.label} — sorted." }
        return next to if (isSolved(spec, next)) KindoraFeedback.Solved(msg) else KindoraFeedback.Correct(msg)
    }

    fun close(s: FindState) = s.copy(open = null)

    fun hint(spec: FindSpec, s: FindState) = s.copy(score = s.score.hint()) to spec.hints.hintAt(s.score.hintsUsed, "Look carefully at every corner of the scene.")
}

// ======================================================================================================= BUDGET
// Resource management: buy what is needed within a budget (reuse first), or switch devices to meet an energy target.

data class BudgetNeed(val id: String, val label: String, val emoji: String)

data class BudgetOption(
    val id: String,
    val label: String,
    val emoji: String,
    val cost: Int,
    /** The need this option covers (null = covers nothing needed). */
    val covers: String? = null,
    /** Must be selected / stay on (e.g. the fridge). */
    val required: Boolean = false,
    /** Why this choice is wasteful (null = fine). */
    val wasteful: String? = null,
    val initiallyOn: Boolean = false,
    /** Said when the child taps it. */
    val note: String = "",
)

data class BudgetSpec(
    val unit: String,
    val limit: Int,
    val limitLabel: String,
    val needs: List<BudgetNeed>,
    val options: List<BudgetOption>,
    val hints: List<String>,
    /** Wording for the toggle: "Buy"/"Switch on". */
    val switchMode: Boolean,
    val requiredMessage: String = "",
)

@Serializable
@SerialName("budget")
data class BudgetState(
    val selected: Set<String> = emptySet(),
    val solved: Boolean = false,
    val checks: Int = 0,
    override val score: KindoraScore = KindoraScore(),
) : KindoraState

object BudgetEngine {
    fun initial(spec: BudgetSpec) = BudgetState(selected = spec.options.filter { it.initiallyOn }.map { it.id }.toSet())
    fun total(spec: BudgetSpec, s: BudgetState) = spec.options.filter { it.id in s.selected }.sumOf { it.cost }
    fun covered(spec: BudgetSpec, s: BudgetState) = spec.options.filter { it.id in s.selected }.mapNotNull { it.covers }.toSet()
    fun progress(spec: BudgetSpec, s: BudgetState): Float = if (s.solved) 1f else {
        val needs = spec.needs.size.coerceAtLeast(1)
        (covered(spec, s).count { c -> spec.needs.any { it.id == c } } / needs.toFloat() * 0.9f)
    }

    fun toggle(spec: BudgetSpec, s: BudgetState, id: String): Pair<BudgetState, KindoraFeedback> {
        val o = spec.options.firstOrNull { it.id == id } ?: return s to KindoraFeedback.Info("")
        val on = id !in s.selected
        val next = s.copy(selected = if (on) s.selected + id else s.selected - id)
        val verb = if (spec.switchMode) (if (on) "on" else "off") else (if (on) "chosen" else "put back")
        return next to KindoraFeedback.Info(o.note.ifBlank { "${o.label} $verb." })
    }

    /** Explains the first thing that still needs fixing, or solves the puzzle. */
    fun check(spec: BudgetSpec, s: BudgetState): Pair<BudgetState, KindoraFeedback> {
        val chosen = spec.options.filter { it.id in s.selected }
        val problem: String? =
            spec.options.firstOrNull { it.required && it.id !in s.selected }?.let { it.note.ifBlank { spec.requiredMessage.ifBlank { "${it.label} is needed." } } }
                ?: spec.needs.firstOrNull { n -> chosen.none { it.covers == n.id } }?.let { "We still need ${it.emoji} ${it.label}." }
                ?: chosen.firstOrNull { it.wasteful != null }?.wasteful
                ?: total(spec, s).takeIf { it > spec.limit }?.let { "That's ${it} ${spec.unit} — more than ${spec.limit}. ${if (spec.switchMode) "What else can be switched off or swapped for something that uses less?" else "Which things could we reuse instead of buying new?"}" }
        val checked = s.copy(checks = s.checks + 1)
        return if (problem != null) {
            checked.copy(score = checked.score.mistake()) to KindoraFeedback.Incorrect(problem)
        } else {
            val helpful = chosen.count { it.covers != null || it.required }
            checked.copy(solved = true, score = checked.score.copy(helpfulActions = checked.score.helpfulActions + helpful, corrections = checked.score.corrections + if (s.checks > 0) 1 else 0)) to
                KindoraFeedback.Solved("Perfect! Everything we need for ${total(spec, s)} ${spec.unit}.")
        }
    }

    fun hint(spec: BudgetSpec, s: BudgetState) = s.copy(score = s.score.hint()) to spec.hints.hintAt(s.score.hintsUsed, "Check each need one at a time.")
}

// ======================================================================================================= SEQUENCE

data class SeqStep(val id: String, val label: String, val emoji: String, val why: String)

data class SequenceSpec(val steps: List<SeqStep>, val distractors: List<SeqStep>, val hints: List<String>)

@Serializable
@SerialName("sequence")
data class SequenceState(
    val placed: List<String> = emptyList(),
    val missed: Set<String> = emptySet(),
    override val score: KindoraScore = KindoraScore(),
) : KindoraState

object SequenceEngine {
    fun isSolved(spec: SequenceSpec, s: SequenceState) = s.placed.size == spec.steps.size
    fun progress(spec: SequenceSpec, s: SequenceState) = s.placed.size / spec.steps.size.toFloat()

    /** Cards in a fixed shuffled order (same for every play of this spec). */
    fun deck(spec: SequenceSpec): List<SeqStep> = (spec.steps + spec.distractors).sortedBy { (it.id.hashCode() * 31 + it.label.length * 7) and 0xFFFF }

    fun tap(spec: SequenceSpec, s: SequenceState, id: String): Pair<SequenceState, KindoraFeedback> {
        if (id in s.placed) return s to KindoraFeedback.Info("That step is already in place.")
        spec.distractors.firstOrNull { it.id == id }?.let { d ->
            return s.copy(missed = s.missed + d.id, score = s.score.mistake()) to KindoraFeedback.Incorrect(d.why)
        }
        val expected = spec.steps[s.placed.size]
        if (id != expected.id) {
            val step = spec.steps.first { it.id == id }
            return s.copy(missed = s.missed + expected.id, score = s.score.mistake()) to
                KindoraFeedback.Incorrect("Not yet! “${step.label}” comes later. What has to happen right after “${spec.steps.getOrNull(s.placed.size - 1)?.label ?: "the start"}”?")
        }
        val next = s.copy(placed = s.placed + id, score = s.score.right(expected.id in s.missed))
        return next to if (isSolved(spec, next)) KindoraFeedback.Solved("${expected.why} The journey is complete!") else KindoraFeedback.Correct(expected.why)
    }

    fun hint(spec: SequenceSpec, s: SequenceState) = s.copy(score = s.score.hint()) to spec.hints.hintAt(s.score.hintsUsed, "Think about what must happen first.")
}

// ======================================================================================================= SIMULATION

data class SimControl(val id: String, val label: String, val emoji: String, val min: Int, val max: Int, val initial: Int, val unit: String)

data class SimMeter(
    val id: String,
    val label: String,
    val emoji: String,
    val base: Int,
    /** Change per unit of each control. */
    val effects: Map<String, Int>,
    val targetMin: Int,
    val targetMax: Int,
    val scaleMax: Int,
    val lowMessage: String,
    val highMessage: String,
)

data class SimSpec(val controls: List<SimControl>, val meters: List<SimMeter>, val hints: List<String>, val checkLabel: String)

@Serializable
@SerialName("sim")
data class SimState(
    val values: Map<String, Int> = emptyMap(),
    val solved: Boolean = false,
    val checks: Int = 0,
    override val score: KindoraScore = KindoraScore(),
) : KindoraState

object SimEngine {
    fun initial(spec: SimSpec) = SimState(values = spec.controls.associate { it.id to it.initial })
    fun meter(spec: SimSpec, s: SimState, m: SimMeter): Int = m.base + m.effects.entries.sumOf { (c, k) -> k * (s.values[c] ?: spec.controls.first { it.id == c }.initial) }
    fun inZone(spec: SimSpec, s: SimState, m: SimMeter) = meter(spec, s, m) in m.targetMin..m.targetMax
    fun progress(spec: SimSpec, s: SimState) = if (s.solved) 1f else spec.meters.count { inZone(spec, s, it) } / spec.meters.size.toFloat() * 0.9f

    fun adjust(spec: SimSpec, s: SimState, controlId: String, delta: Int): Pair<SimState, KindoraFeedback> {
        val c = spec.controls.firstOrNull { it.id == controlId } ?: return s to KindoraFeedback.Info("")
        val v = ((s.values[controlId] ?: c.initial) + delta).coerceIn(c.min, c.max)
        val next = s.copy(values = s.values + (controlId to v))
        val changed = spec.meters.filter { (it.effects[controlId] ?: 0) != 0 }.joinToString(", ") { "${it.emoji} ${it.label}" }
        return next to KindoraFeedback.Info("${c.emoji} ${c.label}: $v ${c.unit}." + if (changed.isNotEmpty()) " That changes $changed." else "")
    }

    fun check(spec: SimSpec, s: SimState): Pair<SimState, KindoraFeedback> {
        val checked = s.copy(checks = s.checks + 1)
        val off = spec.meters.firstOrNull { !inZone(spec, s, it) }
        return if (off != null) {
            val msg = if (meter(spec, s, off) < off.targetMin) off.lowMessage else off.highMessage
            checked.copy(score = checked.score.mistake()) to KindoraFeedback.Incorrect(msg)
        } else {
            checked.copy(solved = true, score = checked.score.copy(helpfulActions = checked.score.helpfulActions + spec.meters.size, corrections = checked.score.corrections + if (s.checks > 0) 1 else 0)) to
                KindoraFeedback.Solved("Everything is in the healthy zone — beautifully balanced!")
        }
    }

    fun hint(spec: SimSpec, s: SimState) = s.copy(score = s.score.hint()) to spec.hints.hintAt(s.score.hintsUsed, "Change one thing at a time and watch the meters.")
}

// ======================================================================================================= CHOICE
// Branching stories, deduction from clues and multi-step reasoning (observe → explain → test → act).

data class ChoiceOption(val text: String, val correct: Boolean, val response: String, val next: String? = null)

data class ChoiceScene(
    val id: String,
    val title: String,
    val emoji: String,
    val prompt: String,
    val clues: List<String> = emptyList(),
    val options: List<ChoiceOption>,
    /** Where a correct answer goes when the option has no own branch; null = the end. */
    val next: String? = null,
    val hint: String = "",
)

data class ChoiceSpec(val scenes: List<ChoiceScene>, val hints: List<String>) {
    val start: String get() = scenes.first().id
    fun scene(id: String) = scenes.first { it.id == id }

    /** Length of the longest path from the start (for the progress bar). */
    val pathLength: Int get() {
        fun depth(id: String?, seen: Set<String>): Int {
            if (id == null || id in seen) return 0
            val sc = scene(id)
            val nexts = sc.options.filter { it.correct }.map { it.next ?: sc.next }.ifEmpty { listOf(sc.next) }
            return 1 + (nexts.maxOfOrNull { depth(it, seen + id) } ?: 0)
        }
        return depth(start, emptySet()).coerceAtLeast(1)
    }
}

@Serializable
@SerialName("choice")
data class ChoiceState(
    val current: String,
    val done: List<String> = emptyList(),
    val missedHere: Boolean = false,
    val wrongPicks: Set<Int> = emptySet(),
    val finished: Boolean = false,
    override val score: KindoraScore = KindoraScore(),
) : KindoraState

object ChoiceEngine {
    fun initial(spec: ChoiceSpec) = ChoiceState(current = spec.start)
    fun progress(spec: ChoiceSpec, s: ChoiceState) = if (s.finished) 1f else (s.done.size / spec.pathLength.toFloat()).coerceAtMost(0.95f)

    fun choose(spec: ChoiceSpec, s: ChoiceState, index: Int): Pair<ChoiceState, KindoraFeedback> {
        if (s.finished) return s to KindoraFeedback.Info("")
        val scene = spec.scene(s.current)
        val o = scene.options.getOrNull(index) ?: return s to KindoraFeedback.Info("")
        if (!o.correct) return s.copy(missedHere = true, wrongPicks = s.wrongPicks + index, score = s.score.mistake()) to KindoraFeedback.Incorrect(o.response)
        val score = s.score.right(s.missedHere)
        val nextId = o.next ?: scene.next
        return if (nextId == null) {
            s.copy(done = s.done + scene.id, finished = true, missedHere = false, wrongPicks = emptySet(), score = score) to KindoraFeedback.Solved(o.response)
        } else {
            s.copy(current = nextId, done = s.done + scene.id, missedHere = false, wrongPicks = emptySet(), score = score) to KindoraFeedback.Correct(o.response)
        }
    }

    fun hint(spec: ChoiceSpec, s: ChoiceState): Pair<ChoiceState, String> {
        val sceneHint = spec.scene(s.current).hint
        return s.copy(score = s.score.hint()) to sceneHint.ifBlank { spec.hints.hintAt(s.score.hintsUsed, "Think about how each choice would make someone feel.") }
    }
}

// ======================================================================================================= ROUTE
// Route planning on a street grid: '.' footpath, '#' road, '=' zebra crossing, 's' signal crossing,
// 'B' building, 'T' trees, 'S' start, 'G' goal.

data class RouteSpec(val rows: List<String>, val signalPeriod: Int, val hints: List<String>) {
    val width: Int get() = rows.first().length
    val height: Int get() = rows.size
    fun at(i: Int): Char = rows[i / width][i % width]
    val start: Int get() = (0 until width * height).first { at(it) == 'S' }
    val goal: Int get() = (0 until width * height).first { at(it) == 'G' }
}

@Serializable
@SerialName("route")
data class RouteState(
    val position: Int,
    val path: List<Int> = emptyList(),
    /** Ticks of time (moves and waits) — drives the traffic light. */
    val time: Int = 0,
    val finished: Boolean = false,
    override val score: KindoraScore = KindoraScore(),
) : KindoraState

object RouteEngine {
    fun initial(spec: RouteSpec) = RouteState(position = spec.start, path = listOf(spec.start))
    fun green(spec: RouteSpec, s: RouteState) = spec.signalPeriod <= 0 || (s.time % (spec.signalPeriod * 2)) < spec.signalPeriod
    fun walkable(c: Char) = c in ".=sSG"

    fun progress(spec: RouteSpec, s: RouteState): Float {
        if (s.finished) return 1f
        val total = distance(spec, spec.start).coerceAtLeast(1)
        return (1f - distance(spec, s.position) / total.toFloat()).coerceIn(0f, 0.95f)
    }

    /** Safe walking distance to the goal (BFS over walkable cells). */
    fun distance(spec: RouteSpec, from: Int): Int {
        val w = spec.width
        val dist = mutableMapOf(from to 0)
        val queue = ArrayDeque(listOf(from))
        while (queue.isNotEmpty()) {
            val c = queue.removeFirst()
            if (c == spec.goal) return dist.getValue(c)
            for (n in neighbours(spec, c)) if (n !in dist && walkable(spec.at(n))) { dist[n] = dist.getValue(c) + 1; queue.add(n) }
        }
        return w * spec.height
    }

    fun neighbours(spec: RouteSpec, i: Int): List<Int> {
        val w = spec.width
        val x = i % w
        val y = i / w
        return listOfNotNull(
            (i - w).takeIf { y > 0 }, (i + w).takeIf { y < spec.height - 1 },
            (i - 1).takeIf { x > 0 }, (i + 1).takeIf { x < w - 1 },
        )
    }

    fun step(spec: RouteSpec, s: RouteState, target: Int): Pair<RouteState, KindoraFeedback> {
        if (s.finished) return s to KindoraFeedback.Info("")
        if (target !in neighbours(spec, s.position)) return s to KindoraFeedback.Info("Pip walks one square at a time — tap a square right next to Pip.")
        val c = spec.at(target)
        when (c) {
            'B', 'T' -> return s to KindoraFeedback.Info(if (c == 'B') "That's a building — Pip can't walk through walls!" else "Those are trees and bushes. Find the footpath.")
            '#' -> return s.copy(score = s.score.mistake()) to KindoraFeedback.Incorrect("Stop! That's the road, with cars and bikes. Only cross at a zebra crossing or a traffic signal.")
            's' -> if (!green(spec, s)) return s.copy(score = s.score.mistake()) to KindoraFeedback.Incorrect("The signal is red for walkers. Wait for the green walking person, then look both ways.")
        }
        val back = s.path.size >= 2 && s.path[s.path.size - 2] == target
        val next = s.copy(
            position = target,
            path = if (back) s.path.dropLast(1) else s.path + target,
            time = s.time + 1,
            score = if (back) s.score else s.score.helpful(),
        )
        return when {
            c == 'G' -> next.copy(finished = true) to KindoraFeedback.Solved("We made it to the library safely!")
            c == '=' -> next to KindoraFeedback.Correct("Zebra crossing: stop, look both ways, and cross when it's clear.")
            c == 's' -> next to KindoraFeedback.Correct("Green walking light — look both ways, then cross.")
            else -> next to KindoraFeedback.Correct(if (back) "Back one step." else "Safe on the footpath.")
        }
    }

    fun wait(spec: RouteSpec, s: RouteState) = s.copy(time = s.time + 1) to
        KindoraFeedback.Info(if (green(spec, s.copy(time = s.time + 1))) "The walking light is green now." else "Waiting… the light is still red.")

    fun hint(spec: RouteSpec, s: RouteState) = s.copy(score = s.score.hint()) to spec.hints.hintAt(s.score.hintsUsed, "Look for the white zebra stripes before crossing.")
}

// ======================================================================================================= PATH
// Path building: lay water channels from the tank ('T') to every garden bed ('B'); 'R' rock, '.' free ground.

data class PathSpec(val rows: List<String>, val maxPieces: Int?, val hints: List<String>) {
    val width: Int get() = rows.first().length
    val height: Int get() = rows.size
    fun at(i: Int): Char = rows[i / width][i % width]
    val beds: List<Int> get() = (0 until width * height).filter { at(it) == 'B' }
}

@Serializable
@SerialName("path")
data class PathState(
    val pipes: Set<Int> = emptySet(),
    val wet: Set<Int> = emptySet(),
    val solved: Boolean = false,
    val checks: Int = 0,
    override val score: KindoraScore = KindoraScore(),
) : KindoraState

object PathEngine {
    fun neighbours(spec: PathSpec, i: Int): List<Int> {
        val w = spec.width
        val x = i % w
        val y = i / w
        return listOfNotNull((i - w).takeIf { y > 0 }, (i + w).takeIf { y < spec.height - 1 }, (i - 1).takeIf { x > 0 }, (i + 1).takeIf { x < w - 1 })
    }

    /** Cells water reaches from the tank through channels (beds fill when touched). */
    fun flow(spec: PathSpec, pipes: Set<Int>): Set<Int> {
        val tank = (0 until spec.width * spec.height).first { spec.at(it) == 'T' }
        val seen = mutableSetOf(tank)
        val queue = ArrayDeque(listOf(tank))
        while (queue.isNotEmpty()) {
            val c = queue.removeFirst()
            if (spec.at(c) == 'B') continue // beds soak water up; they don't pass it on
            for (n in neighbours(spec, c)) if (n !in seen && (n in pipes || spec.at(n) == 'B')) { seen += n; queue.add(n) }
        }
        return seen
    }

    fun progress(spec: PathSpec, s: PathState) = if (s.solved) 1f else spec.beds.count { it in flow(spec, s.pipes) } / spec.beds.size.toFloat() * 0.9f

    fun toggle(spec: PathSpec, s: PathState, cell: Int): Pair<PathState, KindoraFeedback> {
        when (spec.at(cell)) {
            'R' -> return s to KindoraFeedback.Info("That's a big rock — water can't go through it. Go around!")
            'T' -> return s to KindoraFeedback.Info("That's the water tank. Build channels away from it.")
            'B' -> return s to KindoraFeedback.Info("That's a garden bed. Bring a channel right next to it.")
        }
        if (cell in s.pipes) return s.copy(pipes = s.pipes - cell, wet = emptySet()) to KindoraFeedback.Info("Channel piece removed.")
        val max = spec.maxPieces
        if (max != null && s.pipes.size >= max) return s to KindoraFeedback.Info("We only have $max channel pieces. Remove one that isn't needed and plan a shorter path.")
        return s.copy(pipes = s.pipes + cell, wet = emptySet()) to KindoraFeedback.Info("Channel piece placed (${s.pipes.size + 1}${max?.let { "/$it" } ?: ""}).")
    }

    fun check(spec: PathSpec, s: PathState): Pair<PathState, KindoraFeedback> {
        val reached = flow(spec, s.pipes)
        val dry = spec.beds.indexOfFirst { it !in reached }
        val checked = s.copy(wet = reached, checks = s.checks + 1)
        return if (dry >= 0) {
            checked.copy(score = checked.score.mistake()) to KindoraFeedback.Incorrect("Bed ${dry + 1} is still dry. Water only flows along connected channels — follow it from the tank.")
        } else {
            checked.copy(solved = true, score = checked.score.copy(helpfulActions = checked.score.helpfulActions + spec.beds.size * 2, corrections = checked.score.corrections + if (s.checks > 0) 1 else 0)) to
                KindoraFeedback.Solved("Water flows to every bed! The whole garden can grow.")
        }
    }

    fun hint(spec: PathSpec, s: PathState) = s.copy(score = s.score.hint()) to spec.hints.hintAt(s.score.hintsUsed, "Start next to the tank and lead the channel towards the nearest bed.")
}

// ======================================================================================================= PLACE
// Construction on a grid: habitats and city blocks. Items have tags; rules check the finished layout.

data class PlaceItem(val id: String, val label: String, val emoji: String, val tags: Set<String>, val harmful: String? = null, val note: String = "")

sealed interface PlaceRule {
    val label: String
    val message: String

    /** At least [count] items tagged [tag]. */
    data class Need(val tag: String, val count: Int, override val label: String, override val message: String) : PlaceRule

    /** At most [count] items tagged [tag]. */
    data class AtMost(val tag: String, val count: Int, override val label: String, override val message: String) : PlaceRule

    /** Some [a] item must be next to some [b] item. */
    data class Next(val a: String, val b: String, override val label: String, override val message: String) : PlaceRule

    /** No [a] item may be next to a [b] item. */
    data class Apart(val a: String, val b: String, override val label: String, override val message: String) : PlaceRule
}

data class PlaceSpec(val cols: Int, val rows: Int, val palette: List<PlaceItem>, val rules: List<PlaceRule>, val hints: List<String>)

@Serializable
@SerialName("place")
data class PlaceState(
    val cells: Map<Int, String> = emptyMap(),
    val selected: String? = null,
    val solved: Boolean = false,
    val checks: Int = 0,
    override val score: KindoraScore = KindoraScore(),
) : KindoraState

object PlaceEngine {
    private fun neighbours(spec: PlaceSpec, i: Int): List<Int> {
        val x = i % spec.cols
        val y = i / spec.cols
        return listOfNotNull((i - spec.cols).takeIf { y > 0 }, (i + spec.cols).takeIf { y < spec.rows - 1 }, (i - 1).takeIf { x > 0 }, (i + 1).takeIf { x < spec.cols - 1 })
    }

    private fun tagsAt(spec: PlaceSpec, s: PlaceState, i: Int) = s.cells[i]?.let { id -> spec.palette.firstOrNull { it.id == id }?.tags }.orEmpty()

    fun ruleMet(spec: PlaceSpec, s: PlaceState, r: PlaceRule): Boolean {
        val placed = s.cells.values.mapNotNull { id -> spec.palette.firstOrNull { it.id == id } }
        return when (r) {
            is PlaceRule.Need -> placed.count { r.tag in it.tags } >= r.count
            is PlaceRule.AtMost -> placed.count { r.tag in it.tags } <= r.count
            is PlaceRule.Next -> s.cells.keys.any { i -> r.a in tagsAt(spec, s, i) && neighbours(spec, i).any { r.b in tagsAt(spec, s, it) } }
            is PlaceRule.Apart -> s.cells.keys.none { i -> r.a in tagsAt(spec, s, i) && neighbours(spec, i).any { r.b in tagsAt(spec, s, it) } }
        }
    }

    fun progress(spec: PlaceSpec, s: PlaceState) = if (s.solved) 1f else spec.rules.count { it !is PlaceRule.Apart && it !is PlaceRule.AtMost && ruleMet(spec, s, it) } /
        spec.rules.count { it !is PlaceRule.Apart && it !is PlaceRule.AtMost }.coerceAtLeast(1).toFloat() * 0.9f

    fun select(spec: PlaceSpec, s: PlaceState, itemId: String): Pair<PlaceState, KindoraFeedback> {
        val item = spec.palette.firstOrNull { it.id == itemId } ?: return s to KindoraFeedback.Info("")
        if (item.harmful != null) return s.copy(selected = null, score = s.score.mistake()) to KindoraFeedback.Incorrect(item.harmful)
        return s.copy(selected = itemId) to KindoraFeedback.Info(item.note.ifBlank { "${item.label} selected — tap an empty square to place it." })
    }

    fun tapCell(spec: PlaceSpec, s: PlaceState, cell: Int): Pair<PlaceState, KindoraFeedback> {
        s.cells[cell]?.let { id ->
            val item = spec.palette.first { it.id == id }
            return s.copy(cells = s.cells - cell) to KindoraFeedback.Info("${item.label} picked up.")
        }
        val sel = s.selected ?: return s to KindoraFeedback.Info("First choose something from the tray, then tap a square.")
        val item = spec.palette.first { it.id == sel }
        return s.copy(cells = s.cells + (cell to sel), score = s.score.helpful()) to KindoraFeedback.Correct("${item.emoji} ${item.label} placed.")
    }

    fun check(spec: PlaceSpec, s: PlaceState): Pair<PlaceState, KindoraFeedback> {
        val checked = s.copy(checks = s.checks + 1)
        val unmet = spec.rules.firstOrNull { !ruleMet(spec, s, it) }
        return if (unmet != null) checked.copy(score = checked.score.mistake()) to KindoraFeedback.Incorrect(unmet.message)
        else checked.copy(solved = true, score = checked.score.copy(corrections = checked.score.corrections + if (s.checks > 0) 1 else 0)) to
            KindoraFeedback.Solved("Every need is met — it's a wonderful place to live!")
    }

    fun hint(spec: PlaceSpec, s: PlaceState) = s.copy(score = s.score.hint()) to spec.hints.hintAt(s.score.hintsUsed, "Read the checklist and tick off one need at a time.")
}

// ======================================================================================================= MULTI
// A level made of several stages (each its own puzzle), solved one after another.

@Serializable
@SerialName("multi")
data class MultiState(
    val stage: Int = 0,
    val inner: KindoraState,
    /** Score of the stages already finished. */
    val earlier: KindoraScore = KindoraScore(),
) : KindoraState {
    override val score: KindoraScore
        get() = KindoraScore(
            earlier.helpfulActions + inner.score.helpfulActions, earlier.mistakes + inner.score.mistakes,
            earlier.corrections + inner.score.corrections, earlier.hintsUsed + inner.score.hintsUsed,
        )
}
