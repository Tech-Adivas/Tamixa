package com.tamixa.game.abacus

import kotlinx.serialization.Serializable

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

        private val PLACES = listOf("ones", "tens", "hundreds", "thousands", "ten-thousands")
        fun placeName(rod: Int): String = PLACES.getOrElse(rod) { "rod ${rod + 1}" }
        private val SHORT = listOf("O", "T", "H", "Th", "TTh")
        fun placeShort(rod: Int): String = SHORT.getOrElse(rod) { "${rod + 1}" }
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
        set(a, "Set the first number, $a.")
        note("Now add $b. Work from the left: the biggest place first.")
        addNumber(b, 0)
        note("The abacus shows ${state.value}. So $a + $b = ${state.value}.")
        steps
    }

    fun subtraction(a: Int, b: Int, rods: Int = Soroban.DEFAULT_RODS): List<AbacusStep> = Builder(rods).run {
        set(a, "Set the starting number, $a.")
        note("Now take away $b, the biggest place first.")
        subNumber(b, 0)
        note("The abacus shows ${state.value}. So $a − $b = ${state.value}.")
        steps
    }

    fun multiplication(a: Int, b: Int, rods: Int = Soroban.DEFAULT_RODS): List<AbacusStep> = Builder(rods).run {
        note("Start with a clear abacus. We multiply digit by digit and add each small answer (a partial product) in its place.")
        val da = digitsOf(a)
        val db = digitsOf(b)
        for (i in da.indices.reversed()) for (j in db.indices.reversed()) {
            val x = da[i] * 10.pow(i)
            val y = db[j] * 10.pow(j)
            val p = da[i] * db[j]
            if (p == 0) {
                note("${da[i]} × ${db[j]} = 0, so nothing to add.")
                continue
            }
            val shift = i + j
            note("$x × $y: ${da[i]} × ${db[j]} = $p, so add ${p * 10.pow(shift)} (starting on the ${Soroban.placeName(shift + if (p >= 10) 1 else 0)} rod).")
            addNumber(p, shift)
        }
        note("All partial products are added. The abacus shows ${state.value}. So $a × $b = ${state.value}.")
        steps
    }

    /** Multiplication as repeated addition: add [a] to a clear abacus [times] times (for the first lesson). */
    fun repeatedAddition(a: Int, times: Int, rods: Int = Soroban.DEFAULT_RODS): List<AbacusStep> = Builder(rods).run {
        note("$a × $times means $times groups of $a: $a added $times times. Start with a clear abacus.")
        for (n in 1..times) {
            note("Add $a (group $n of $times).")
            addNumber(a, 0)
        }
        note("After $times groups the abacus shows ${state.value}. So $a × $times = ${state.value}.")
        steps
    }

    fun division(a: Int, b: Int, rods: Int = Soroban.DEFAULT_RODS): List<AbacusStep> = Builder(rods).run {
        require(b > 0) { "cannot divide by zero" }
        set(a, "Set $a, the number we share out (the dividend).")
        note("Division is equal sharing: how many groups of $b fit in $a? Take away $b-sized groups, biggest place first, and count them.")
        var quotient = 0
        for (k in (digitsOf(a).size - 1) downTo 0) {
            val chunk = b * 10.pow(k)
            if (chunk > state.value) {
                if (chunk <= a) note("$chunk is more than ${state.value}, so no more groups of ${10.pow(k)}.")
                continue
            }
            while (chunk <= state.value) {
                val group = 10.pow(k)
                note("${state.value} is at least $chunk ($group group${if (group == 1) "" else "s"} of $b). Take away $chunk.", tally = quotient)
                subNumber(chunk, 0)
                quotient += group
                note("We have taken away $quotient group${if (quotient == 1) "" else "s"} of $b so far.", tally = quotient)
            }
        }
        val left = state.value
        note(
            if (left == 0) "Nothing is left, so $b fits exactly $quotient times: $a ÷ $b = $quotient."
            else "$left is left over (the remainder): $a ÷ $b = $quotient remainder $left.",
            tally = quotient,
        )
        set(quotient, "To answer, clear the abacus and set the quotient, $quotient.", tally = quotient)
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

        private fun beads(n: Int) = if (n == 1) "1 earth bead" else "$n earth beads"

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
                note("On the ${Soroban.placeName(rod)} rod, $c + $d = ${c + d}: too much for one rod. Use 10's friend: $d = 10 − $k. Take away $k here and carry 1 to the ${Soroban.placeName(rod + 1)} rod.")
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
                note("On the ${Soroban.placeName(rod)} rod, $c is less than $d, so borrow: take 1 from the ${Soroban.placeName(rod + 1)} rod (that is 10 here) and add 10 − $d = ${10 - d}.")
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
                    move(state.withEarth(rod, l + d), rod, BeadPart.Earth, "Add $d on the $place rod: push ${beads(d)} up to the beam.")
                } else {
                    val f = 5 - d
                    move(state.withHeaven(rod, true), rod, BeadPart.Heaven, "Add $d on the $place rod with 5's friend: $d = 5 − $f. Bring the heaven bead down (+5)…")
                    move(state.withEarth(rod, l - f), rod, BeadPart.Earth, "…and push ${beads(f)} down (−$f).")
                }
            } else {
                move(state.withHeaven(rod, true), rod, BeadPart.Heaven, "Add ${if (d == 5) "5" else "$d = 5 + ${d - 5}"} on the $place rod: bring the heaven bead down (+5).")
                if (d > 5) move(state.withEarth(rod, l + d - 5), rod, BeadPart.Earth, "Push ${beads(d - 5)} up (+${d - 5}).")
            }
        }

        /** Takes [d] from one rod when it has enough (c ≥ d), using 5's friend when there are not enough earth beads. */
        private fun subDirect(rod: Int, d: Int) {
            val place = Soroban.placeName(rod)
            val l = state.earth[rod]
            if (d < 5) {
                if (l >= d) {
                    move(state.withEarth(rod, l - d), rod, BeadPart.Earth, "Take away $d on the $place rod: push ${beads(d)} down, away from the beam.")
                } else {
                    val f = 5 - d
                    move(state.withEarth(rod, l + f), rod, BeadPart.Earth, "Take away $d on the $place rod with 5's friend: −$d = +$f − 5. Push ${beads(f)} up (+$f)…")
                    move(state.withHeaven(rod, false), rod, BeadPart.Heaven, "…and lift the heaven bead away (−5).")
                }
            } else {
                move(state.withHeaven(rod, false), rod, BeadPart.Heaven, "Take away ${if (d == 5) "5" else "$d = 5 + ${d - 5}"} on the $place rod: lift the heaven bead away (−5).")
                if (d > 5) move(state.withEarth(rod, l - (d - 5)), rod, BeadPart.Earth, "Push ${beads(d - 5)} down (−${d - 5}).")
            }
        }
    }
}
