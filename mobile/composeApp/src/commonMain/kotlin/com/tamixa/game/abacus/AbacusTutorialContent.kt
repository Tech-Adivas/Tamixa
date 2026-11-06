package com.tamixa.game.abacus

/** One page of a lesson. */
sealed interface TutorialPage {
    val title: String

    /** Pip explains while the board shows [soroban]; moving from page to page animates the beads. */
    data class Explain(
        override val title: String,
        val text: String,
        val soroban: Soroban = Soroban.empty(),
        val rods: Set<Int> = emptySet(),
        val part: BeadPart = BeadPart.None,
    ) : TutorialPage

    /** A worked example, played bead move by bead move. */
    data class Demo(override val title: String, val steps: List<AbacusStep>) : TutorialPage

    /** "Make this number": the player moves the beads; the page is done when the board shows [target]. */
    data class Try(override val title: String, val text: String, val target: Int) : TutorialPage

    /** Guided practice: a question to solve on the abacus, with the worked method one tap away. */
    data class Practice(override val title: String, val op: AbacusOp, val a: Int, val b: Int) : TutorialPage {
        val answer: Int get() = AbacusMath.answer(op, a, b)!!
    }

    /** Free play with the number shown. */
    data class FreePlay(override val title: String, val text: String) : TutorialPage
}

object AbacusTutorialContent {

    fun pages(id: String): List<TutorialPage> = when (id) {
        AbacusTutorials.BASICS -> basics
        "add" -> addition
        "sub" -> subtraction
        "mul" -> multiplication
        "div" -> division
        else -> basics
    }

    private val all = setOf(0, 1, 2, 3, 4)

    val basics: List<TutorialPage> = listOf(
        TutorialPage.Explain("Meet the Soroban", "This is a Soroban, a Japanese abacus. Every rod is one place of a number. You will solve every question by moving its beads."),
        TutorialPage.Explain("The beam", "The bar across the middle is the beam. A bead counts only when it touches the beam. Right now no bead touches it, so the abacus shows 0.", rods = all),
        TutorialPage.Explain("The heaven bead", "The one bead above the beam is the heaven bead. It is worth 5.", rods = setOf(0), part = BeadPart.Heaven),
        TutorialPage.Explain("Heaven bead down = 5", "Watch: the heaven bead moves down to the beam. Now it counts, and the rod shows 5.", Soroban.of(5), setOf(0), BeadPart.Heaven),
        TutorialPage.Explain("The earth beads", "The four beads below the beam are earth beads. Each one is worth 1.", Soroban.of(0), setOf(0), BeadPart.Earth),
        TutorialPage.Explain("One earth bead up = 1", "Push one earth bead up to the beam: the rod shows 1.", Soroban.of(1), setOf(0), BeadPart.Earth),
        TutorialPage.Explain("Three earth beads = 3", "Three earth beads touch the beam: 1 + 1 + 1 = 3.", Soroban.of(3), setOf(0), BeadPart.Earth),
        TutorialPage.Explain("7 = 5 + 2", "To show 7, bring the heaven bead down (5) and push two earth beads up (2).", Soroban.of(7), setOf(0), BeadPart.Both),
        TutorialPage.Explain("9 = 5 + 4", "Every bead touches the beam: 5 + 4 = 9. That is the most one rod can show.", Soroban.of(9), setOf(0), BeadPart.Both),
        TutorialPage.Explain("Rods are places", "The rightmost rod is the ones. Next to it are the tens, then hundreds, thousands and ten-thousands. Each rod to the left is worth ten times more.", Soroban.of(0), all),
        TutorialPage.Explain("Showing 25", "25 is 2 tens and 5 ones: two earth beads on the tens rod, the heaven bead on the ones rod.", Soroban.of(25), setOf(0, 1), BeadPart.Both),
        TutorialPage.Explain("Showing 138", "138 is 1 hundred, 3 tens and 8 ones (5 + 3).", Soroban.of(138), setOf(0, 1, 2), BeadPart.Both),
        TutorialPage.Explain("Clearing the abacus", "To start again, move every bead away from the beam. The Reset button does that for you.", Soroban.of(0), all),
        TutorialPage.Try("Your turn: make 3", "Tap the third earth bead on the ones rod, or drag the earth beads up to the beam.", 3),
        TutorialPage.Try("Make 7", "Use the heaven bead and two earth beads on the ones rod.", 7),
        TutorialPage.Try("Make 25", "2 on the tens rod, 5 on the ones rod.", 25),
        TutorialPage.Try("Make 138", "1 hundred, 3 tens, 8 ones.", 138),
        TutorialPage.FreePlay("Play freely", "Move any beads you like and watch the number change. When you are ready, press Finish."),
    )

    val addition: List<TutorialPage> = listOf(
        TutorialPage.Explain("Adding on the abacus", "Set the first number. Then add the second number one rod at a time, starting with its biggest place."),
        TutorialPage.Explain("Friends of 5", "When there are not enough earth beads, use 5's friend: to add 2, add 5 and take away 3 (2 + 3 = 5).", Soroban.of(3), setOf(0), BeadPart.Both),
        TutorialPage.Demo("3 + 2 = 5", AbacusMethod.addition(3, 2)),
        TutorialPage.Explain("Friends of 10 and carrying", "When a rod would go past 9, use 10's friend: to add 4, take away 6 here and carry 1 to the rod on the left (4 + 6 = 10).", Soroban.of(8), setOf(0, 1), BeadPart.Both),
        TutorialPage.Demo("8 + 4 = 12", AbacusMethod.addition(8, 4)),
        TutorialPage.Demo("25 + 13 = 38", AbacusMethod.addition(25, 13)),
        TutorialPage.Explain("Reset between questions", "In a level, the abacus is cleared for every new question. You can press Reset any time to start a question again."),
        TutorialPage.Practice("Practice 1", AbacusOp.ADD, 4, 5),
        TutorialPage.Practice("Practice 2", AbacusOp.ADD, 7, 6),
        TutorialPage.Practice("Practice 3", AbacusOp.ADD, 32, 16),
    )

    val subtraction: List<TutorialPage> = listOf(
        TutorialPage.Explain("Taking away", "Set the starting number. Then take away the second number one rod at a time, biggest place first, by moving beads away from the beam."),
        TutorialPage.Demo("8 − 3 = 5", AbacusMethod.subtraction(8, 3)),
        TutorialPage.Explain("Borrowing", "If a rod does not have enough, borrow: take 1 from the rod on the left (that is 10 on this rod) and add back the 10's friend.", Soroban.of(12), setOf(0, 1), BeadPart.Both),
        TutorialPage.Demo("12 − 5 = 7", AbacusMethod.subtraction(12, 5)),
        TutorialPage.Explain("Friends of 5 when taking away", "To take 3 from a rod showing 5 or more with too few earth beads, push up 2 (3's friend) and lift the heaven bead away (−5).", Soroban.of(6), setOf(0), BeadPart.Both),
        TutorialPage.Demo("52 − 28 = 24", AbacusMethod.subtraction(52, 28)),
        TutorialPage.Practice("Practice 1", AbacusOp.SUB, 9, 6),
        TutorialPage.Practice("Practice 2", AbacusOp.SUB, 13, 6),
        TutorialPage.Practice("Practice 3", AbacusOp.SUB, 45, 27),
    )

    val multiplication: List<TutorialPage> = listOf(
        TutorialPage.Explain("Groups of the same number", "Multiplication is repeated addition: 4 × 3 means three groups of 4, so 4 + 4 + 4."),
        TutorialPage.Demo("4 × 3 = 12", AbacusMethod.repeatedAddition(4, 3)),
        TutorialPage.Explain("Partial products", "For bigger numbers, multiply digit by digit. Each small answer is a partial product. Ones × ones lands on the ones rod, tens × ones on the tens rod, tens × tens on the hundreds rod. Add them all up on the abacus."),
        TutorialPage.Demo("12 × 3 = 36", AbacusMethod.multiplication(12, 3)),
        TutorialPage.Demo("12 × 13 = 156", AbacusMethod.multiplication(12, 13)),
        TutorialPage.Practice("Practice 1", AbacusOp.MUL, 6, 3),
        TutorialPage.Practice("Practice 2", AbacusOp.MUL, 14, 2),
        TutorialPage.Practice("Practice 3", AbacusOp.MUL, 11, 12),
    )

    val division: List<TutorialPage> = listOf(
        TutorialPage.Explain("Equal groups", "Division shares a number into equal groups. In 12 ÷ 3 = 4, 12 is the dividend, 3 is the divisor and 4 is the quotient."),
        TutorialPage.Demo("12 ÷ 3 = 4", AbacusMethod.division(12, 3)),
        TutorialPage.Demo("48 ÷ 6 = 8", AbacusMethod.division(48, 6)),
        TutorialPage.Explain("Bigger groups first", "For big numbers, take away 10 groups at a time while you can, then single groups. The quotient counts every group you took away."),
        TutorialPage.Demo("144 ÷ 12 = 12", AbacusMethod.division(144, 12)),
        TutorialPage.Explain("Exact answers", "In these levels every division comes out exactly, with nothing left over. To answer, set the quotient on the abacus."),
        TutorialPage.Practice("Practice 1", AbacusOp.DIV, 15, 3),
        TutorialPage.Practice("Practice 2", AbacusOp.DIV, 56, 7),
        TutorialPage.Practice("Practice 3", AbacusOp.DIV, 132, 11),
    )
}
