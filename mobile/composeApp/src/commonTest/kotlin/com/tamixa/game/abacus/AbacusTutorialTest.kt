package com.tamixa.game.abacus

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AbacusTutorialTest {

    /** Every worked example ends on the answer in its title ("25 + 13 = 38"), so the lesson never fakes a result. */
    @Test
    fun demosEndOnTheirAnswer() {
        for (id in AbacusTutorials.all) {
            val pages = AbacusTutorialContent.pages(id)
            assertTrue(pages.isNotEmpty(), id)
            for (page in pages.filterIsInstance<TutorialPage.Demo>()) {
                val expected = page.title.substringAfterLast("=").trim().toInt()
                assertEquals(expected, page.steps.last().soroban.value, "$id: ${page.title}")
            }
        }
    }

    @Test
    fun everyOperationLessonHasExamplesAndTwoToThreePractices() {
        for (op in AbacusOp.entries) {
            val pages = AbacusTutorialContent.pages(op.key)
            assertTrue(pages.count { it is TutorialPage.Demo } >= 3, "${op.key} has 3 worked examples")
            val practice = pages.filterIsInstance<TutorialPage.Practice>()
            assertTrue(practice.size in 2..3, "${op.key} practice count")
            assertTrue(practice.all { it.op == op && AbacusMath.fits(op, it.a, it.b) })
        }
        val basics = AbacusTutorialContent.basics
        assertEquals(listOf(3, 7, 25, 138), basics.filterIsInstance<TutorialPage.Try>().map { it.target })
        assertTrue(basics.any { it is TutorialPage.FreePlay })
    }

    @Test
    fun divisionCountsTheQuotientAndMultiplicationUsesRepeatedAddition() {
        val steps = AbacusMethod.repeatedAddition(4, 3)
        assertEquals(12, steps.last().soroban.value)
        assertEquals(listOf(4, 8, 12), steps.filter { it.rod >= 0 }.map { it.soroban.value }.distinct().filter { it % 4 == 0 })
        assertEquals(8, AbacusMethod.division(48, 6).last().tally)
    }
}
