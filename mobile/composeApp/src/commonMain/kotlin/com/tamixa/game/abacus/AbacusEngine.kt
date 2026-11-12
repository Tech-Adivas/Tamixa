package com.tamixa.game.abacus

import kotlinx.serialization.Serializable
import com.tamixa.ui.strings.AbacusStrings

/**
 * A Japanese Soroban. Each rod has one heaven bead (worth 5) above the beam and four earth beads (worth 1 each)
 * below it. A bead counts only when it touches the beam.
 *
 * Rod 0 is the ones rod (rightmost), rod 1 the tens rod, and so on. Earth bead 0 is the one nearest the beam;
 * earth beads always move as a block, so `earth[rod]` is how many of them touch the beam (0–4). Every function
 * returns a new state; a move that is not possible (a rod or bead that does not exist) leaves the state unchanged.
 */
@Serializable
data class Soroban(val heaven: List<Boolean>, val earth: List<Int>) {
    init {
        require(heaven.size == earth.size && heaven.isNotEmpty()) { "rod lists must match" }
        require(earth.all { it in 0..4 }) { "an earth count must be 0–4" }
    }

    val rods: Int get() = heaven.size

    /** The digit shown on one rod (0–9); 0 for a rod that does not exist. */
    fun digit(rod: Int): Int = if (rod !in 0 until rods) 0 else (if (heaven[rod]) 5 else 0) + earth[rod]

    /** The number the beads show, read only from the bead positions. */
    val value: Int get() = (rods - 1 downTo 0).fold(0) { acc, rod -> acc * 10 + digit(rod) }

    /** Is earth bead [bead] (0 = nearest the beam) touching the beam? */
    fun earthActive(rod: Int, bead: Int): Boolean = rod in 0 until rods && bead in 0..3 && bead < earth[rod]

    /** Tapping the heaven bead moves it to the beam, or away if it is already there. */
    fun tapHeaven(rod: Int): Soroban = if (rod !in 0 until rods) this else withHeaven(rod, !heaven[rod])

    /**
     * Tapping an earth bead that is away from the beam pushes it up, together with every bead between it and the
     * beam. Tapping one that touches the beam pulls it down, together with every bead below it.
     */
    fun tapEarth(rod: Int, bead: Int): Soroban {
        if (rod !in 0 until rods || bead !in 0..3) return this
        return withEarth(rod, if (bead < earth[rod]) bead else bead + 1)
    }

    /** Dragging the heaven bead towards the beam makes it count; away from the beam, it stops counting. */
    fun dragHeaven(rod: Int, towardBeam: Boolean): Soroban = if (rod !in 0 until rods) this else withHeaven(rod, towardBeam)

    /** Dragging earth bead [bead] up (towards the beam) or down; the beads it pushes move with it. */
    fun dragEarth(rod: Int, bead: Int, towardBeam: Boolean): Soroban {
        if (rod !in 0 until rods || bead !in 0..3) return this
        val count = earth[rod]
        return withEarth(rod, if (towardBeam) maxOf(count, bead + 1) else minOf(count, bead))
    }

    fun withHeaven(rod: Int, active: Boolean): Soroban =
        if (rod !in 0 until rods) this else copy(heaven = heaven.toMutableList().also { it[rod] = active })

    fun withEarth(rod: Int, count: Int): Soroban =
        if (rod !in 0 until rods || count !in 0..4) this else copy(earth = earth.toMutableList().also { it[rod] = count })

    fun withDigit(rod: Int, digit: Int): Soroban =
        if (rod !in 0 until rods || digit !in 0..9) this else withHeaven(rod, digit >= 5).withEarth(rod, digit % 5)

    /** Every bead away from the beam (the abacus shows 0). */
    fun cleared(): Soroban = empty(rods)

    val capacity: Int get() = capacity(rods)

    companion object {
        const val DEFAULT_RODS = 5

        fun empty(rods: Int = DEFAULT_RODS): Soroban = Soroban(List(rods) { false }, List(rods) { 0 })

        fun capacity(rods: Int): Int = (1..rods).fold(1) { acc, _ -> acc * 10 } - 1

        /** The beads set to show [value]. */
        fun of(value: Int, rods: Int = DEFAULT_RODS): Soroban {
            require(value in 0..capacity(rods)) { "$value does not fit on $rods rods" }
            var s = empty(rods)
            var rest = value
            for (rod in 0 until rods) {
                s = s.withDigit(rod, rest % 10)
                rest /= 10
            }
            return s
        }

        /** Place name of a rod in the app language ("ones", "tens", ...). */
        fun placeName(rod: Int): String = when (rod) {
            0 -> AbacusStrings.placeOnes()
            1 -> AbacusStrings.placeTens()
            2 -> AbacusStrings.placeHundreds()
            3 -> AbacusStrings.placeThousands()
            4 -> AbacusStrings.placeTenThousands()
            else -> AbacusStrings.placeRod(rod + 1)
        }

        /** Short rod label in the app language ("O", "T", "H", ...). */
        fun placeShort(rod: Int): String = when (rod) {
            0 -> AbacusStrings.placeShortOnes()
            1 -> AbacusStrings.placeShortTens()
            2 -> AbacusStrings.placeShortHundreds()
            3 -> AbacusStrings.placeShortThousands()
            4 -> AbacusStrings.placeShortTenThousands()
            else -> "${rod + 1}"
        }
    }
}

/** Which beads a tutorial step points at. */
enum class BeadPart { None, Heaven, Earth, Both }

/**
 * One step of a worked calculation. [soroban] is the abacus after the step; [rod] is the rod that changed (or -1).
 * [tally] is the quotient counted so far in a division (null otherwise).
 */
@Serializable
data class AbacusStep(
    val soroban: Soroban,
    val caption: String,
    val rod: Int = -1,
    val part: BeadPart = BeadPart.None,
    val tally: Int? = null,
)

/**
 * The real Soroban methods, bead move by bead move: direct moves, 5's friends, 10's friends with carrying,
 * borrowing, partial products for multiplication and place-value repeated subtraction for division.
 * Every step is an actual bead move, so following the steps on an abacus gives the answer.
 */
object AbacusMethod {

    fun steps(op: AbacusOp, a: Int, b: Int, rods: Int = Soroban.DEFAULT_RODS): List<AbacusStep> = when (op) {
        AbacusOp.ADD -> addition(a, b, rods)
        AbacusOp.SUB -> subtraction(a, b, rods)
        AbacusOp.MUL -> multiplication(a, b, rods)
        AbacusOp.DIV -> division(a, b, rods)
    }

    fun addition(a: Int, b: Int, rods: Int = Soroban.DEFAULT_RODS): List<AbacusStep> = Builder(rods).run {
        set(a, AbacusStrings.methodSetFirst(a))
        note(AbacusStrings.methodNowAdd(b))
        addNumber(b, 0)
        note(AbacusStrings.methodAddResult(state.value, a, b))
        steps
    }

    fun subtraction(a: Int, b: Int, rods: Int = Soroban.DEFAULT_RODS): List<AbacusStep> = Builder(rods).run {
        set(a, AbacusStrings.methodSetStarting(a))
        note(AbacusStrings.methodNowTakeAway(b))
        subNumber(b, 0)
        note(AbacusStrings.methodSubResult(state.value, a, b))
        steps
    }

    fun multiplication(a: Int, b: Int, rods: Int = Soroban.DEFAULT_RODS): List<AbacusStep> = Builder(rods).run {
        note(AbacusStrings.methodMulStart())
        val da = digitsOf(a)
        val db = digitsOf(b)
        for (i in da.indices.reversed()) for (j in db.indices.reversed()) {
            val x = da[i] * 10.pow(i)
            val y = db[j] * 10.pow(j)
            val p = da[i] * db[j]
            if (p == 0) {
                note(AbacusStrings.methodMulZero(da[i], db[j]))
                continue
            }
            val shift = i + j
            note(AbacusStrings.methodMulPartial(x, y, da[i], db[j], p, p * 10.pow(shift), Soroban.placeName(shift + if (p >= 10) 1 else 0)))
            addNumber(p, shift)
        }
        note(AbacusStrings.methodMulResult(state.value, a, b))
        steps
    }

    /** Multiplication as repeated addition: add [a] to a clear abacus [times] times (for the first lesson). */
    fun repeatedAddition(a: Int, times: Int, rods: Int = Soroban.DEFAULT_RODS): List<AbacusStep> = Builder(rods).run {
        note(AbacusStrings.methodRepeatedStart(a, times))
        for (n in 1..times) {
            note(AbacusStrings.methodRepeatedGroup(a, n, times))
            addNumber(a, 0)
        }
        note(AbacusStrings.methodRepeatedResult(times, state.value, a))
        steps
    }

    fun division(a: Int, b: Int, rods: Int = Soroban.DEFAULT_RODS): List<AbacusStep> = Builder(rods).run {
        require(b > 0) { "cannot divide by zero" }
        set(a, AbacusStrings.methodDivSet(a))
        note(AbacusStrings.methodDivIntro(a, b))
        var quotient = 0
        for (k in (digitsOf(a).size - 1) downTo 0) {
            val chunk = b * 10.pow(k)
            if (chunk > state.value) {
                if (chunk <= a) note(AbacusStrings.methodDivNoMoreGroups(chunk, state.value, 10.pow(k)))
                continue
            }
            while (chunk <= state.value) {
                val group = 10.pow(k)
                note(if (group == 1) AbacusStrings.methodDivAtLeastOneGroup(state.value, chunk, b) else AbacusStrings.methodDivAtLeastGroups(state.value, chunk, group, b), tally = quotient)
                subNumber(chunk, 0)
                quotient += group
                note(if (quotient == 1) AbacusStrings.methodDivTakenOneGroup(b) else AbacusStrings.methodDivTakenGroups(quotient, b), tally = quotient)
            }
        }
        val left = state.value
        note(
            if (left == 0) AbacusStrings.methodDivExact(a, b, quotient)
            else AbacusStrings.methodDivRemainder(left, a, b, quotient),
            tally = quotient,
        )
        set(quotient, AbacusStrings.methodDivAnswer(quotient), tally = quotient)
        steps
    }

    private fun Int.pow(n: Int): Int = (1..n).fold(1) { acc, _ -> acc * this }

    /** Digits of [n], ones first. */
    private fun digitsOf(n: Int): List<Int> = if (n == 0) listOf(0) else generateSequence(n) { it / 10 }.takeWhile { it > 0 }.map { it % 10 }.toList()

    private class Builder(rods: Int) {
        var state: Soroban = Soroban.empty(rods)
        val steps = mutableListOf<AbacusStep>()

        fun set(value: Int, caption: String, tally: Int? = null) {
            state = Soroban.of(value, state.rods)
            steps += AbacusStep(state, caption, tally = tally)
        }

        fun note(caption: String, tally: Int? = null) {
            steps += AbacusStep(state, caption, tally = steps.lastOrNull()?.tally.let { tally ?: it })
        }

        private fun move(next: Soroban, rod: Int, part: BeadPart, caption: String) {
            state = next
            steps += AbacusStep(state, caption, rod, part, steps.lastOrNull()?.tally)
        }

        private fun beads(n: Int) = if (n == 1) AbacusStrings.oneEarthBead() else AbacusStrings.earthBeads(n)

        /** Adds [n] × 10^[shift], the biggest place first. */
        fun addNumber(n: Int, shift: Int) {
            for ((i, d) in digitsOf(n).withIndex().reversed()) addDigit(i + shift, d)
        }

        /** Takes away [n] × 10^[shift], the biggest place first. */
        fun subNumber(n: Int, shift: Int) {
            for ((i, d) in digitsOf(n).withIndex().reversed()) subDigit(i + shift, d)
        }

        fun addDigit(rod: Int, d: Int) {
            if (d == 0) return
            require(rod < state.rods) { "the answer does not fit on the abacus" }
            val c = state.digit(rod)
            if (c + d <= 9) {
                addDirect(rod, d)
            } else {
                val k = 10 - d
                note(AbacusStrings.methodCarry(Soroban.placeName(rod), c, d, c + d, k, Soroban.placeName(rod + 1)))
                subDirect(rod, k)
                addDigit(rod + 1, 1)
            }
        }

        fun subDigit(rod: Int, d: Int) {
            if (d == 0) return
            val c = state.digit(rod)
            if (c >= d) {
                subDirect(rod, d)
            } else {
                require(rod + 1 < state.rods) { "the result would be negative" }
                note(AbacusStrings.methodBorrow(Soroban.placeName(rod), c, d, Soroban.placeName(rod + 1), 10 - d))
                subDigit(rod + 1, 1)
                addDirect(rod, 10 - d)
            }
        }

        /** Adds [d] to one rod when it fits (c + d ≤ 9), using 5's friend when the earth beads run out. */
        private fun addDirect(rod: Int, d: Int) {
            val place = Soroban.placeName(rod)
            val l = state.earth[rod]
            if (d < 5) {
                if (l + d <= 4) {
                    move(state.withEarth(rod, l + d), rod, BeadPart.Earth, AbacusStrings.methodAddDirect(d, place, beads(d)))
                } else {
                    val f = 5 - d
                    move(state.withHeaven(rod, true), rod, BeadPart.Heaven, AbacusStrings.methodAddFive(d, place, f))
                    move(state.withEarth(rod, l - f), rod, BeadPart.Earth, AbacusStrings.methodAddFiveThen(beads(f), f))
                }
            } else {
                move(state.withHeaven(rod, true), rod, BeadPart.Heaven, AbacusStrings.methodAddHeaven(if (d == 5) "5" else "$d = 5 + ${d - 5}", place))
                if (d > 5) move(state.withEarth(rod, l + d - 5), rod, BeadPart.Earth, AbacusStrings.methodPushUp(beads(d - 5), d - 5))
            }
        }

        /** Takes [d] from one rod when it has enough (c ≥ d), using 5's friend when there are not enough earth beads. */
        private fun subDirect(rod: Int, d: Int) {
            val place = Soroban.placeName(rod)
            val l = state.earth[rod]
            if (d < 5) {
                if (l >= d) {
                    move(state.withEarth(rod, l - d), rod, BeadPart.Earth, AbacusStrings.methodSubDirect(d, place, beads(d)))
                } else {
                    val f = 5 - d
                    move(state.withEarth(rod, l + f), rod, BeadPart.Earth, AbacusStrings.methodSubFive(d, place, f, beads(f)))
                    move(state.withHeaven(rod, false), rod, BeadPart.Heaven, AbacusStrings.methodSubFiveThen())
                }
            } else {
                move(state.withHeaven(rod, false), rod, BeadPart.Heaven, AbacusStrings.methodSubHeaven(if (d == 5) "5" else "$d = 5 + ${d - 5}", place))
                if (d > 5) move(state.withEarth(rod, l - (d - 5)), rod, BeadPart.Earth, AbacusStrings.methodPushDown(beads(d - 5), d - 5))
            }
        }
    }
}
