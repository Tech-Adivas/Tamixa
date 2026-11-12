package com.tamixa.game.abacus

import com.tamixa.ui.strings.AbacusStrings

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

    val basics: List<TutorialPage> get() = listOf(
        TutorialPage.Explain(AbacusStrings.basicsMeetTitle(), AbacusStrings.basicsMeetText()),
        TutorialPage.Explain(AbacusStrings.basicsBeamTitle(), AbacusStrings.basicsBeamText(), rods = all),
        TutorialPage.Explain(AbacusStrings.basicsHeavenTitle(), AbacusStrings.basicsHeavenText(), rods = setOf(0), part = BeadPart.Heaven),
        TutorialPage.Explain(AbacusStrings.basicsHeavenDownTitle(), AbacusStrings.basicsHeavenDownText(), Soroban.of(5), setOf(0), BeadPart.Heaven),
        TutorialPage.Explain(AbacusStrings.basicsEarthTitle(), AbacusStrings.basicsEarthText(), Soroban.of(0), setOf(0), BeadPart.Earth),
        TutorialPage.Explain(AbacusStrings.basicsOneEarthTitle(), AbacusStrings.basicsOneEarthText(), Soroban.of(1), setOf(0), BeadPart.Earth),
        TutorialPage.Explain(AbacusStrings.basicsThreeEarthTitle(), AbacusStrings.basicsThreeEarthText(), Soroban.of(3), setOf(0), BeadPart.Earth),
        TutorialPage.Explain("7 = 5 + 2", AbacusStrings.basicsSevenText(), Soroban.of(7), setOf(0), BeadPart.Both),
        TutorialPage.Explain("9 = 5 + 4", AbacusStrings.basicsNineText(), Soroban.of(9), setOf(0), BeadPart.Both),
        TutorialPage.Explain(AbacusStrings.basicsRodsTitle(), AbacusStrings.basicsRodsText(), Soroban.of(0), all),
        TutorialPage.Explain(AbacusStrings.basicsShowing25Title(), AbacusStrings.basicsShowing25Text(), Soroban.of(25), setOf(0, 1), BeadPart.Both),
        TutorialPage.Explain(AbacusStrings.basicsShowing138Title(), AbacusStrings.basicsShowing138Text(), Soroban.of(138), setOf(0, 1, 2), BeadPart.Both),
        TutorialPage.Explain(AbacusStrings.basicsClearingTitle(), AbacusStrings.basicsClearingText(), Soroban.of(0), all),
        TutorialPage.Try(AbacusStrings.basicsTry3Title(), AbacusStrings.basicsTry3Text(), 3),
        TutorialPage.Try(AbacusStrings.basicsTry7Title(), AbacusStrings.basicsTry7Text(), 7),
        TutorialPage.Try(AbacusStrings.basicsTry25Title(), AbacusStrings.basicsTry25Text(), 25),
        TutorialPage.Try(AbacusStrings.basicsTry138Title(), AbacusStrings.basicsTry138Text(), 138),
        TutorialPage.FreePlay(AbacusStrings.basicsFreePlayTitle(), AbacusStrings.basicsFreePlayText()),
    )

    val addition: List<TutorialPage> get() = listOf(
        TutorialPage.Explain(AbacusStrings.addIntroTitle(), AbacusStrings.addIntroText()),
        TutorialPage.Explain(AbacusStrings.addFriendsOf5Title(), AbacusStrings.addFriendsOf5Text(), Soroban.of(3), setOf(0), BeadPart.Both),
        TutorialPage.Demo("3 + 2 = 5", AbacusMethod.addition(3, 2)),
        TutorialPage.Explain(AbacusStrings.addFriendsOf10Title(), AbacusStrings.addFriendsOf10Text(), Soroban.of(8), setOf(0, 1), BeadPart.Both),
        TutorialPage.Demo("8 + 4 = 12", AbacusMethod.addition(8, 4)),
        TutorialPage.Demo("25 + 13 = 38", AbacusMethod.addition(25, 13)),
        TutorialPage.Explain(AbacusStrings.addResetTitle(), AbacusStrings.addResetText()),
        TutorialPage.Practice(AbacusStrings.practiceN(1), AbacusOp.ADD, 4, 5),
        TutorialPage.Practice(AbacusStrings.practiceN(2), AbacusOp.ADD, 7, 6),
        TutorialPage.Practice(AbacusStrings.practiceN(3), AbacusOp.ADD, 32, 16),
    )

    val subtraction: List<TutorialPage> get() = listOf(
        TutorialPage.Explain(AbacusStrings.subIntroTitle(), AbacusStrings.subIntroText()),
        TutorialPage.Demo("8 − 3 = 5", AbacusMethod.subtraction(8, 3)),
        TutorialPage.Explain(AbacusStrings.subBorrowTitle(), AbacusStrings.subBorrowText(), Soroban.of(12), setOf(0, 1), BeadPart.Both),
        TutorialPage.Demo("12 − 5 = 7", AbacusMethod.subtraction(12, 5)),
        TutorialPage.Explain(AbacusStrings.subFriendsOf5Title(), AbacusStrings.subFriendsOf5Text(), Soroban.of(6), setOf(0), BeadPart.Both),
        TutorialPage.Demo("52 − 28 = 24", AbacusMethod.subtraction(52, 28)),
        TutorialPage.Practice(AbacusStrings.practiceN(1), AbacusOp.SUB, 9, 6),
        TutorialPage.Practice(AbacusStrings.practiceN(2), AbacusOp.SUB, 13, 6),
        TutorialPage.Practice(AbacusStrings.practiceN(3), AbacusOp.SUB, 45, 27),
    )

    val multiplication: List<TutorialPage> get() = listOf(
        TutorialPage.Explain(AbacusStrings.mulGroupsTitle(), AbacusStrings.mulGroupsText()),
        TutorialPage.Demo("4 × 3 = 12", AbacusMethod.repeatedAddition(4, 3)),
        TutorialPage.Explain(AbacusStrings.mulPartialTitle(), AbacusStrings.mulPartialText()),
        TutorialPage.Demo("12 × 3 = 36", AbacusMethod.multiplication(12, 3)),
        TutorialPage.Demo("12 × 13 = 156", AbacusMethod.multiplication(12, 13)),
        TutorialPage.Practice(AbacusStrings.practiceN(1), AbacusOp.MUL, 6, 3),
        TutorialPage.Practice(AbacusStrings.practiceN(2), AbacusOp.MUL, 14, 2),
        TutorialPage.Practice(AbacusStrings.practiceN(3), AbacusOp.MUL, 11, 12),
    )

    val division: List<TutorialPage> get() = listOf(
        TutorialPage.Explain(AbacusStrings.divGroupsTitle(), AbacusStrings.divGroupsText()),
        TutorialPage.Demo("12 ÷ 3 = 4", AbacusMethod.division(12, 3)),
        TutorialPage.Demo("48 ÷ 6 = 8", AbacusMethod.division(48, 6)),
        TutorialPage.Explain(AbacusStrings.divBiggerTitle(), AbacusStrings.divBiggerText()),
        TutorialPage.Demo("144 ÷ 12 = 12", AbacusMethod.division(144, 12)),
        TutorialPage.Explain(AbacusStrings.divExactTitle(), AbacusStrings.divExactText()),
        TutorialPage.Practice(AbacusStrings.practiceN(1), AbacusOp.DIV, 15, 3),
        TutorialPage.Practice(AbacusStrings.practiceN(2), AbacusOp.DIV, 56, 7),
        TutorialPage.Practice(AbacusStrings.practiceN(3), AbacusOp.DIV, 132, 11),
    )
}
