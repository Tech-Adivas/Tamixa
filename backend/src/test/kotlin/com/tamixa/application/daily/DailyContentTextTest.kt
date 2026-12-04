package com.tamixa.application.daily

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DailyContentTextTest {

    @Test
    fun `normalize lowercases, drops punctuation and keeps Tamil vowel signs`() {
        assertEquals("what has keys but cant open locks", DailyContentText.normalize("What has KEYS, but can't open locks?!"))
        assertEquals("யானை வந்தது", DailyContentText.normalize("யானை   வந்தது!"))
    }

    @Test
    fun `script ratios tell Tamil from English`() {
        assertTrue(DailyContentText.tamilRatio("நான் ஆர்வமுள்ளவன்") > 0.9)
        assertTrue(DailyContentText.tamilRatio("I am curious") < 0.1)
        assertTrue(DailyContentText.latinRatio("I am curious") > 0.9)
    }

    @Test
    fun `exact and normalised repeats are duplicates`() {
        val old = DailyContentText.fingerprint("I have a long nose and big ears. Who am I?", "நீண்ட மூக்கு உண்டு")
        val same = DailyContentText.fingerprint("i have a LONG nose and big ears — who am i", "வேறு")
        assertNotNull(DailyContentText.findDuplicate(same, listOf(old)))
    }

    @Test
    fun `slightly reworded repeat is a duplicate, a different riddle is not`() {
        val old = DailyContentText.fingerprint("I have a long nose and very big ears. Who am I?", null)
        val reworded = DailyContentText.fingerprint("I have a long nose and big ears. Who am I?", null)
        val different = DailyContentText.fingerprint("What has hands but cannot clap?", null)
        assertNotNull(DailyContentText.findDuplicate(reworded, listOf(old)))
        assertNull(DailyContentText.findDuplicate(different, listOf(old)))
    }

    @Test
    fun `Tamil-only repeats are caught too`() {
        val old = DailyContentText.fingerprint(null, "சிறு துளி பெரு வெள்ளம்")
        val again = DailyContentText.fingerprint("Little drops make an ocean", "சிறு துளி பெரு வெள்ளம்!")
        assertNotNull(DailyContentText.findDuplicate(again, listOf(old)))
    }

    @Test
    fun `exact-only mode compares single words exactly`() {
        val old = DailyContentText.fingerprint("Curious", "ஆர்வமுள்ள")
        assertNotNull(DailyContentText.findDuplicate(DailyContentText.fingerprint("curious", "ஆர்வம்"), listOf(old), exactOnly = true))
        assertNull(DailyContentText.findDuplicate(DailyContentText.fingerprint("Curiosity", "ஆர்வம்"), listOf(old), exactOnly = true))
    }

    @Test
    fun `answers match with articles, case and small typos`() {
        val accepted = listOf("elephant", "an elephant")
        assertTrue(DailyContentText.answerMatches("Elephant", accepted))
        assertTrue(DailyContentText.answerMatches("the elephant!", accepted))
        assertTrue(DailyContentText.answerMatches("elepant", accepted))
        assertTrue(DailyContentText.answerMatches("யானை", listOf("யானை")))
        assertFalse(DailyContentText.answerMatches("cat", accepted))
        assertFalse(DailyContentText.answerMatches("", accepted))
    }

    @Test
    fun `blocked words are found as whole words only`() {
        assertEquals("stupid", DailyContentText.blockedWordIn("That was a stupid idea"))
        assertNull(DailyContentText.blockedWordIn("The skilled farmer grew pumpkins")) // "skilled" contains "kill"
        assertNull(DailyContentText.blockedWordIn("Killer whales are dolphins")) // "killer" is not "kill"
    }
}
