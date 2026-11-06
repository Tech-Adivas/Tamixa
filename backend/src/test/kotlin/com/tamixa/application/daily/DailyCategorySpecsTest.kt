package com.tamixa.application.daily

import com.fasterxml.jackson.databind.node.ObjectNode
import com.tamixa.domain.daily.DailyCategory
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.api.Test

class DailyCategorySpecsTest {

    private fun problems(category: DailyCategory, payload: ObjectNode = DailyFixtures.payload(category)): List<String> {
        val c = PayloadCheck(payload)
        DailyCategorySpecs.validateCommon(c)
        DailyCategorySpecs.of(category).validate(c)
        return c.problems
    }

    @ParameterizedTest
    @EnumSource(DailyCategory::class)
    fun `a well-formed payload passes for every category`(category: DailyCategory) {
        assertTrue(problems(category).isEmpty(), "unexpected problems: ${problems(category)}")
    }

    @ParameterizedTest
    @EnumSource(DailyCategory::class)
    fun `every category needs explanations for all four age bands`(category: DailyCategory) {
        val p = DailyFixtures.payload(category)
        (p.get("ageNotes") as ObjectNode).remove("12-15")
        assertTrue(problems(category, p).any { it.contains("ageNotes.12-15") })
    }

    @Test
    fun `English text in a Tamil field is rejected`() {
        val p = DailyFixtures.payload(DailyCategory.RIDDLE)
        (p.get("question") as ObjectNode).put("ta", "I have a long nose")
        assertTrue(problems(DailyCategory.RIDDLE, p).any { it.contains("question.ta is not in Tamil") })
    }

    @Test
    fun `a riddle that gives away its answer is rejected`() {
        val p = DailyFixtures.payload(DailyCategory.RIDDLE)
        (p.get("question") as ObjectNode).put("en", "I am a big elephant with a long nose. Who am I?")
        assertTrue(problems(DailyCategory.RIDDLE, p).any { it.contains("gives away") })
    }

    @Test
    fun `brain teaser with an invalid correct option or repeated options is rejected`() {
        val p = DailyFixtures.payload(DailyCategory.BRAIN_TEASER)
        p.put("correctIndex", 7)
        assertTrue(problems(DailyCategory.BRAIN_TEASER, p).any { it.contains("correctIndex") })
        val q = DailyFixtures.payload(DailyCategory.BRAIN_TEASER)
        (q.get("options").get(2) as ObjectNode).put("en", "10").put("ta", "10")
        assertTrue(problems(DailyCategory.BRAIN_TEASER, q).any { it.contains("repeat") })
    }

    @Test
    fun `numbers-only options pass the script checks`() {
        assertTrue(problems(DailyCategory.BRAIN_TEASER).isEmpty())
    }

    @Test
    fun `proverb explanations must never carry their own proverb text`() {
        val p = DailyFixtures.payload(DailyCategory.PROVERB)
        p.put("proverb", "ஒன்றே கால், வெறும் கால்")
        assertTrue(problems(DailyCategory.PROVERB, p).any { it.contains("must not contain the proverb") })
    }

    @Test
    fun `word of the day must be a single word with a fill-in-the-blank`() {
        val p = DailyFixtures.payload(DailyCategory.WORD_OF_THE_DAY)
        (p.get("word") as ObjectNode).put("en", "very very curious indeed")
        ((p.get("fillBlank") as ObjectNode).get("sentence") as ObjectNode).put("en", "The child asked a question.")
        val found = problems(DailyCategory.WORD_OF_THE_DAY, p)
        assertTrue(found.any { it.contains("single word") })
        assertTrue(found.any { it.contains("___") })
    }

    @Test
    fun `Thirukkural explanations must never carry a couplet`() {
        val p = DailyFixtures.payload(DailyCategory.THIRUKKURAL)
        p.put("couplet", "ஒரு புதிய குறள்")
        assertTrue(problems(DailyCategory.THIRUKKURAL, p).any { it.contains("must not contain the couplet") })
    }

    @Test
    fun `Thirukkural needs an English translation and a romanised transliteration`() {
        val p = DailyFixtures.payload(DailyCategory.THIRUKKURAL)
        p.remove("translationEn")
        p.put("transliteration", "அகர முதல")
        val found = problems(DailyCategory.THIRUKKURAL, p)
        assertTrue(found.any { it.contains("missing translationEn") })
        assertTrue(found.any { it.contains("transliteration must be in English letters") })
    }

    @Test
    fun `blocked words in English are rejected`() {
        val p = DailyFixtures.payload(DailyCategory.AFFIRMATION)
        (p.get("explanation") as ObjectNode).put("en", "Nobody is stupid when they try.")
        assertTrue(problems(DailyCategory.AFFIRMATION, p).any { it.contains("not allowed for children") })
    }
}
