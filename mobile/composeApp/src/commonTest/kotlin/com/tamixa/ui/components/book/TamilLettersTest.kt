package com.tamixa.ui.components.book

import kotlin.test.Test
import kotlin.test.assertEquals

class TamilLettersTest {
    @Test
    fun keepsVowelSignsAndViramaWithTheirConsonant() {
        assertEquals(listOf("பா", "ட", "ல்", "க", "ள்"), tamilLetters("பாடல்கள்"))
        assertEquals(listOf("க", "தை", "யோ", "டு"), tamilLetters("கதையோடு"))
        assertEquals(listOf("வி", "ளை", "யா", "டு"), tamilLetters("விளையாடு"))
        assertEquals(listOf("க", "ல்", "வி"), tamilLetters("கல்வி"))
        assertEquals(listOf("வி", "னா"), tamilLetters("வினா"))
    }

    @Test
    fun independentVowelsStandAlone() {
        assertEquals(listOf("அ", "றி", "வு"), tamilLetters("அறிவு"))
    }

    @Test
    fun latinTitlesSplitPerCharacter() {
        assertEquals(listOf("Q", "u", "i", "z"), tamilLetters("Quiz"))
    }
}
