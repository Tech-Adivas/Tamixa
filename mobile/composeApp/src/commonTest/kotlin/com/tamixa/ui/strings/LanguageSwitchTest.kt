package com.tamixa.ui.strings

import com.tamixa.activities.ActivityCatalog
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class LanguageSwitchTest {
    @AfterTest
    fun reset() = Strings.setLanguage("en")

    @Test
    fun legacyKannadaCodeAndUnknownCodesAreNormalised() {
        Strings.setLanguage("ka")
        assertEquals("kn", Strings.languageCode)
        Strings.setLanguage("xx")
        assertEquals("en", Strings.languageCode)
    }

    @Test
    fun pickFallsBackToEnglishOnlyWhenATranslationIsMissing() {
        Strings.setLanguage("te")
        assertEquals("తెలుగు", Strings.pick("English", te = "తెలుగు"))
        assertEquals("English", Strings.pick("English", ta = "தமிழ்"))
    }

    @Test
    fun everySettingsLanguageChangesTheMainScreens() {
        Strings.setLanguage("en")
        val english = listOf(Strings.login(), HomeStrings.exploreSection(), ActivitiesStrings.iDidIt())
        for (lang in Strings.supportedLanguages - "en") {
            Strings.setLanguage(lang)
            assertNotEquals(english[0], Strings.login(), "login in $lang")
            assertNotEquals(english[1], HomeStrings.exploreSection(), "home in $lang")
            assertNotEquals(english[2], ActivitiesStrings.iDidIt(), "activities in $lang")
        }
    }

    @Test
    fun craftContentIsTranslatedIntoEveryLanguage() {
        for (activity in ActivityCatalog.all) {
            val texts = listOf(activity.title, activity.tagline, activity.badge.title) +
                activity.steps.flatMap { listOf(it.voiceLine, it.textInstruction) } +
                activity.materials.flatMap { listOf(it.item) + it.substitutes } + activity.bonusIdeas + activity.makerTips + activity.skills
            texts.forEach { text ->
                for (lang in Strings.supportedLanguages) {
                    assertTrue(lang in text.values, "${activity.id}: '${text.resolve("en")}' has no $lang")
                }
            }
        }
    }
}
