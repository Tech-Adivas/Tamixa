package com.tamixa.ui.strings

/** General Knowledge → World (globe + continent quiz). Tamil first; other languages fall back to English. */
object WorldStrings {
    private fun t(ta: String, en: String) = Strings.pick(en, ta)

    /** Content language for the bundled questions: Tamil, else English. */
    val lang: String get() = if (Strings.languageCode == "ta") "ta" else "en"

    fun title() = t("உலகம்", "The World")
    fun hint() = t("உலக உருண்டையைச் சுற்றி, ஒரு கண்டத்தைத் தொடு!", "Spin the globe and tap a continent!")
    fun back() = t("பின் செல்", "Back")
    fun cardsCount(n: Int) = t("$n கேள்வி-பதில்கள்", "$n questions and answers")
    fun startReading() = t("படிக்கத் தொடங்கு", "Start reading")
    fun continueReading() = t("தொடர்ந்து படி", "Continue reading")
    fun readAgain() = t("மீண்டும் படி", "Read again")
    fun comingSoon() = t("கேள்விகள் விரைவில் வரும்!", "Questions coming soon!")
    fun readSoFar(read: Int, total: Int) = t("படித்தவை: $read / $total", "Read: $read of $total")
    fun allRead() = t("எல்லாம் படித்துவிட்டாய்! அருமை!", "You've read them all! Well done!")
    fun cardOf(i: Int, n: Int) = t("$i / $n", "$i of $n")
    fun questionLabel() = t("கேள்வி", "Question")
    fun answerLabel() = t("விடை", "Answer")
    fun previous() = t("முந்தையது", "Previous")
    fun next() = t("அடுத்தது", "Next")
    fun done() = t("முடிந்தது", "Done")
    fun readAloud() = t("படித்துக் காட்டு", "Read aloud")
    fun loading() = t("ஏற்றுகிறது…", "Loading…")
}
