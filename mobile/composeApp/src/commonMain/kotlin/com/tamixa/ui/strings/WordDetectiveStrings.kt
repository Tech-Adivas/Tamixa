package com.tamixa.ui.strings

import com.tamixa.game.worddetective.DetectiveLanguage
import com.tamixa.game.worddetective.DetectiveMode

/**
 * Word Detective copy in the two session languages. Every screen of a session passes the session language, so a Tamil
 * session is entirely Tamil and an English session entirely English (never the app language, never mixed).
 */
class WordDetectiveStrings(val language: DetectiveLanguage) {
    private fun t(en: String, ta: String) = if (language == DetectiveLanguage.Tamil) ta else en

    // ---------------------------------------------------------------- home
    fun title() = t("Word Detective", "சொல் வேட்டை")
    fun tagline() = t("Find it. Reveal it. Learn it!", "கண்டுபிடி. திறந்து பார். கற்றுக்கொள்!")
    fun description() = t(
        "Become a little word detective! Discover hidden words, unlock magical pictures, hear their names and explore a world of new words.",
        "குட்டி சொல் துப்பறிவாளர் ஆகு! மறைந்திருக்கும் சொற்களைக் கண்டுபிடி, மாயப் படங்களைத் திறந்து பார், அவற்றின் பெயர்களைக் கேட்டு, புதிய சொற்களின் உலகைச் சுற்றிப் பார்!",
    )
    fun play() = t("Play Word Detective", "சொல் வேட்டை விளையாடு")
    fun album() = t("My Discovery Album", "என் கண்டுபிடிப்பு ஆல்பம்")
    fun progress() = t("My Progress", "என் முன்னேற்றம்")
    fun back() = t("Back", "பின்செல்")
    fun welcome() = t(
        "Hello, detective! Slide your finger across the letters to find hidden words.",
        "வணக்கம், துப்பறிவாளரே! எழுத்துகளின் மேல் விரலை இழுத்து மறைந்த சொற்களைக் கண்டுபிடி.",
    )

    // ---------------------------------------------------------------- choices
    fun chooseLanguage() = t("Choose your language", "உன் மொழியைத் தேர்ந்தெடு")
    fun chooseMode() = t("How do you want to play?", "எப்படி விளையாட விரும்புகிறாய்?")
    fun chooseWorld() = t("Pick a world to explore", "ஆராய ஒரு உலகத்தைத் தேர்ந்தெடு")
    fun chooseLevel() = t("Pick a level", "ஒரு நிலையைத் தேர்ந்தெடு")
    fun modeName(m: DetectiveMode) = when (m) {
        DetectiveMode.WordHunter -> t("Word Hunter", "சொல் வேட்டைக்காரன்")
        DetectiveMode.MysteryPicture -> t("Mystery Picture", "மர்மப் படம்")
        DetectiveMode.PictureQuest -> t("Picture Quest", "படத் தேடல்")
        DetectiveMode.AiDetective -> t("Detective Challenge", "துப்பறியும் சவால்")
    }
    fun modeDescription(m: DetectiveMode) = when (m) {
        DetectiveMode.WordHunter -> t("Find all the words in the list.", "பட்டியலில் உள்ள எல்லாச் சொற்களையும் கண்டுபிடி.")
        DetectiveMode.MysteryPicture -> t("Guess the shadow from a riddle.", "புதிரைக் கேட்டு நிழலை ஊகி.")
        DetectiveMode.PictureQuest -> t("Find the names of the pictures.", "படங்களின் பெயர்களைக் கண்டுபிடி.")
        DetectiveMode.AiDetective -> t("Listen to my clues and find the word.", "என் துப்புகளைக் கேட்டுச் சொல்லைக் கண்டுபிடி.")
    }
    fun levelsCount(n: Int) = t("$n levels", "$n நிலைகள்")
    fun levelsDone(done: Int, total: Int) = t("$done of $total done", "$total இல் $done முடிந்தது")
    fun locked() = t("Locked", "பூட்டப்பட்டது")
    fun level(n: Int) = t("Level $n", "நிலை $n")
    fun unlockHint() = t("Finish 2 levels of the world before to open it", "இதைத் திறக்க முந்தைய உலகில் 2 நிலைகளை முடி")

    // ---------------------------------------------------------------- play
    fun findWords() = t("Find the hidden words!", "மறைந்திருக்கும் சொற்களைக் கண்டுபிடி!")
    fun findPictures() = t("Find the names of these pictures!", "இந்தப் படங்களின் பெயர்களைக் கண்டுபிடி!")
    fun mysteryPrompt() = t("Who is hiding in the shadow? Find the word!", "நிழலில் ஒளிந்திருப்பது யார்? சொல்லைக் கண்டுபிடி!")
    fun listenClue() = t("Listen to my clue!", "என் துப்பைக் கேள்!")
    fun hint() = t("Hint", "உதவி")
    fun pause() = t("Pause", "இடைநிறுத்து")
    fun paused() = t("Taking a break", "ஓய்வு நேரம்")
    fun resume() = t("Resume", "தொடர்")
    fun restart() = t("Start again", "மீண்டும் தொடங்கு")
    fun backToLevels() = t("Back to levels", "நிலைகளுக்குத் திரும்பு")
    fun wordsFound(found: Int, total: Int) = t("$found of $total words", "$total இல் $found சொற்கள்")
    fun praise(seed: Int) = when (((seed % 4) + 4) % 4) {
        0 -> t("Amazing! You found it!", "அருமை! சரியாகக் கண்டுபிடித்துவிட்டாய்!")
        1 -> t("Super detective!", "சூப்பர் துப்பறிவாளர்!")
        2 -> t("Wonderful eyes!", "அற்புதமான கண்கள்!")
        else -> t("You cracked it!", "கண்டுபிடித்துவிட்டாய்!")
    }
    fun gentleMiss(seed: Int) = when (((seed % 3) + 3) % 3) {
        0 -> t("That's okay! Try again!", "பரவாயில்லை! மீண்டும் முயற்சி செய்!")
        1 -> t("Look carefully!", "கவனமாகப் பார்!")
        else -> t("Almost! Try another line.", "கிட்டத்தட்ட! வேறு வரிசையை முயற்சி செய்.")
    }
    fun alreadyFound() = t("You already found that one!", "அதை ஏற்கனவே கண்டுபிடித்துவிட்டாய்!")
    fun hintGiven() = t("Look at the glowing tile — the word starts there!", "ஒளிரும் கட்டத்தைப் பார் — சொல் அங்கே தொடங்குகிறது!")
    fun noHints() = t("No hints left — you can do it!", "உதவிகள் தீர்ந்தன — உன்னால் முடியும்!")

    // ---------------------------------------------------------------- discovery
    fun hear() = t("Hear it", "கேள்")
    fun didYouKnow() = t("Did you know?", "உனக்குத் தெரியுமா?")
    fun continueButton() = t("Continue", "தொடர்")
    fun soundUnavailable() = t("The voice is resting — read the word aloud!", "குரல் ஓய்வெடுக்கிறது — சொல்லை நீயே சத்தமாகப் படி!")

    // ---------------------------------------------------------------- completion
    fun caseSolved() = t("Case solved!", "வழக்கு தீர்ந்தது!")
    fun allFound(n: Int) = t("You found all $n words!", "நீ $n சொற்களையும் கண்டுபிடித்தாய்!")
    fun playAgain() = t("Play again", "மீண்டும் விளையாடு")
    fun nextLevel() = t("Next level", "அடுத்த நிலை")
    fun chooseCategory() = t("Choose another world", "வேறு உலகம்")
    fun backToGames() = t("Back to games", "விளையாட்டுகளுக்குத் திரும்பு")

    // ---------------------------------------------------------------- album / progress
    fun albumEmpty() = t("Your album is empty. Find words to fill it!", "உன் ஆல்பம் காலியாக உள்ளது. சொற்களைக் கண்டுபிடித்து நிரப்பு!")
    fun foundTimes(n: Int) = t("Found $n×", "$n முறை கண்டுபிடித்தாய்")
    fun discoveredOn(date: String) = t("Found on $date", "$date அன்று கண்டுபிடித்தாய்")
    fun wordsInAlbum(n: Int) = t("$n words discovered", "$n சொற்கள் கண்டுபிடிக்கப்பட்டன")
    fun achievements() = t("Achievements", "சாதனைகள்")
    fun loadFailed() = t("Something went wrong. Let's try again.", "ஏதோ தவறு நடந்தது. மீண்டும் முயற்சிப்போம்.")
    fun retry() = t("Try again", "மீண்டும் முயற்சி")

    companion object {
        /** Labels of the language cards are always shown in their own language. */
        const val ENGLISH_CARD = "ENGLISH"
        const val ENGLISH_CARD_SUB = "Let's discover words!"
        const val TAMIL_CARD = "தமிழ்"
        const val TAMIL_CARD_SUB = "சொற்களைக் கண்டுபிடிப்போம்!"
    }
}
