package com.tamixa.ui.strings

import com.tamixa.game.memory.MemoryTheme

private fun tr(ta: String, ka: String, ml: String, te: String, hi: String, en: String): String = when (Strings.languageCode) {
    "ta" -> ta
    "kn" -> ka
    "ml" -> ml
    "te" -> te
    "hi" -> hi
    else -> en
}

/** Puzzle category hub copy (same language switch as [Strings]). */
object PuzzleStrings {
    fun title(): String = tr("புதிர்கள்", "ಒಗಟುಗಳು", "പസിലുകൾ", "పజిల్స్", "पहेलियाँ", "Puzzles")

    /** The games tab in Fun & Learn. */
    fun gamesTab(): String = tr("விளையாட்டுகள்", "ಆಟಗಳು", "കളികൾ", "ఆటలు", "खेल", "Games")

    /** Badge on the Puzzle category tile. */
    fun badge(games: Int): String = tr("$games விளையாட்டுகள்", "$games ಆಟಗಳು", "$games കളികൾ", "$games ఆటలు", "$games खेल", "$games games")

    fun intro(): String = tr(
        "ஒரு விளையாட்டைத் தேர்ந்தெடு!",
        "ಒಂದು ಆಟ ಆರಿಸು!",
        "ഒരു കളി തിരഞ്ഞെടുക്കൂ!",
        "ఒక ఆట ఎంచుకో!",
        "एक खेल चुनो!",
        "Pick a game to play!",
    )

    fun levelsCount(n: Int): String = tr("$n நிலைகள்", "$n ಹಂತಗಳು", "$n ലെവലുകൾ", "$n స్థాయిలు", "$n स्तर", "$n levels")

    fun play(): String = tr("விளையாடு", "ಆಡು", "കളിക്കൂ", "ఆడు", "खेलो", "Play")

    fun tangramSubtitle(): String = tr("வடிவங்களை உருவாக்கு!", "ಆಕಾರಗಳನ್ನು ಮಾಡು!", "രൂപങ്ങൾ ഉണ്ടാക്കൂ!", "ఆకారాలు చేయి!", "आकृतियाँ बनाओ!", "Build shapes with 7 pieces!")
}

/** Memory Match copy. Short, warm and never negative ("Great try!", never "Wrong!"). */
object MemoryMatchStrings {
    fun title(): String = tr("நினைவுப் பொருத்தம்", "ನೆನಪಿನ ಜೋಡಿ", "ഓർമ്മ ജോടി", "జ్ఞాపక జోడీ", "मेमोरी मैच", "Memory Match")

    fun subtitle(): String = tr(
        "திருப்பு, நினைவில் வை, பொருத்து!",
        "ತಿರುಗಿಸು, ನೆನಪಿಡು, ಜೋಡಿಸು!",
        "മറിക്കൂ, ഓർക്കൂ, ജോടിയാക്കൂ!",
        "తిప్పు, గుర్తుంచుకో, జత చేయి!",
        "पलटो, याद रखो, मिलाओ!",
        "Flip, remember, and match!",
    )

    fun description(): String = tr(
        "ஒரே மாதிரியான படங்களைக் கண்டுபிடி, நட்சத்திரங்களைச் சேகரி, நினைவாற்றலை வளர்!",
        "ಒಂದೇ ರೀತಿಯ ಚಿತ್ರಗಳನ್ನು ಹುಡುಕು, ನಕ್ಷತ್ರಗಳನ್ನು ಸಂಗ್ರಹಿಸು, ನೆನಪನ್ನು ಬೆಳೆಸು!",
        "ഒരുപോലുള്ള ചിത്രങ്ങൾ കണ്ടെത്തൂ, നക്ഷത്രങ്ങൾ നേടൂ, ഓർമ്മ വളർത്തൂ!",
        "ఒకేలాంటి బొమ్మలను కనుగొను, నక్షత్రాలు సేకరించు, జ్ఞాపకశక్తిని పెంచుకో!",
        "एक जैसी तस्वीरें ढूँढो, सितारे जमा करो और याददाश्त बढ़ाओ!",
        "Find matching picture cards, collect stars, and train your memory!",
    )

    fun level(n: Int): String = tr("நிலை $n", "ಹಂತ $n", "ലെവൽ $n", "స్థాయి $n", "स्तर $n", "Level $n")

    fun findPairs(n: Int): String = tr(
        "$n ஜோடிகளைக் கண்டுபிடி",
        "$n ಜೋಡಿಗಳನ್ನು ಹುಡುಕು",
        "$n ജോടികൾ കണ്ടെത്തൂ",
        "$n జతలను కనుగొను",
        "$n जोड़े ढूँढो",
        "Find $n pairs",
    )

    fun levelsCompleted(done: Int, total: Int): String = tr(
        "$total இல் $done நிலைகள் முடிந்தன!",
        "$total ರಲ್ಲಿ $done ಹಂತಗಳು ಮುಗಿದಿವೆ!",
        "$total ൽ $done ലെവലുകൾ പൂർത്തിയായി!",
        "$total లో $done స్థాయిలు పూర్తయ్యాయి!",
        "$total में से $done स्तर पूरे!",
        "$done of $total levels completed!",
    )

    fun starsAndNext(stars: Int, nextLevel: Int): String = tr(
        "⭐ $stars · அடுத்து: நிலை $nextLevel",
        "⭐ $stars · ಮುಂದೆ: ಹಂತ $nextLevel",
        "⭐ $stars · അടുത്തത്: ലെവൽ $nextLevel",
        "⭐ $stars · తదుపరి: స్థాయి $nextLevel",
        "⭐ $stars · अगला: स्तर $nextLevel",
        "⭐ $stars · Next: Level $nextLevel",
    )

    fun allDone(stars: Int): String = tr(
        "⭐ $stars · எல்லாம் முடிந்தது! 🎉",
        "⭐ $stars · ಎಲ್ಲಾ ಮುಗಿಯಿತು! 🎉",
        "⭐ $stars · എല്ലാം പൂർത്തിയായി! 🎉",
        "⭐ $stars · అన్నీ పూర్తయ్యాయి! 🎉",
        "⭐ $stars · सब पूरे! 🎉",
        "⭐ $stars · All done! 🎉",
    )

    fun locked(): String = tr("பூட்டப்பட்டது", "ಲಾಕ್ ಆಗಿದೆ", "ലോക്ക് ചെയ്തു", "లాక్ అయింది", "बंद है", "Locked")

    fun pairsStat(found: Int, total: Int): String = tr("ஜோடி $found/$total", "ಜೋಡಿ $found/$total", "ജോടി $found/$total", "జతలు $found/$total", "जोड़े $found/$total", "Pairs $found/$total")
    fun movesStat(n: Int): String = tr("நகர்வு $n", "ಚಲನೆ $n", "നീക്കം $n", "కదలికలు $n", "चालें $n", "Moves $n")
    fun moves(): String = tr("நகர்வுகள்", "ಚಲನೆಗಳು", "നീക്കങ്ങൾ", "కదలికలు", "चालें", "Moves")
    fun time(): String = tr("நேரம்", "ಸಮಯ", "സമയം", "సమయం", "समय", "Time")

    fun hint(): String = tr("உதவி", "ಸುಳಿವು", "സൂചന", "సూచన", "संकेत", "Hint")
    fun restart(): String = tr("மீண்டும்", "ಮರುಆರಂಭ", "വീണ്ടും", "మళ్లీ", "फिर से", "Restart")
    fun soundOn(): String = tr("ஒலி", "ಧ್ವನಿ", "ശബ്ദം", "శబ్దం", "आवाज़", "Sound")
    fun soundOff(): String = tr("அமைதி", "ಮೌನ", "നിശ്ശബ്ദം", "నిశ్శబ్దం", "चुप", "Muted")
    fun pause(): String = tr("இடைநிறுத்து", "ವಿರಾಮ", "നിർത്തൂ", "ఆపు", "रुको", "Pause")
    fun back(): String = tr("பின்செல்", "ಹಿಂದೆ", "തിരികെ", "వెనక్కి", "वापस", "Back")

    fun paused(): String = tr("ஓய்வு நேரம்", "ವಿರಾಮ", "ഇടവേള", "విరామం", "थोड़ा आराम", "Taking a break")
    fun resume(): String = tr("தொடர்", "ಮುಂದುವರಿಸು", "തുടരൂ", "కొనసాగించు", "जारी रखो", "Resume")
    fun restartLevel(): String = tr("நிலையை மீண்டும் தொடங்கு", "ಹಂತವನ್ನು ಮತ್ತೆ ಆರಂಭಿಸು", "ലെവൽ വീണ്ടും തുടങ്ങൂ", "స్థాయిని మళ్లీ ప్రారంభించు", "स्तर फिर से शुरू करो", "Restart level")
    fun returnToLevels(): String = tr("நிலைகளுக்குத் திரும்பு", "ಹಂತಗಳಿಗೆ ಹಿಂತಿರುಗು", "ലെവലുകളിലേക്ക് മടങ്ങൂ", "స్థాయిలకు తిరిగి వెళ్లు", "स्तरों पर लौटो", "Return to levels")
    fun soundSetting(on: Boolean): String = if (on) {
        tr("ஒலி: ஆன்", "ಧ್ವನಿ: ಆನ್", "ശബ്ദം: ഓൺ", "శబ్దం: ఆన్", "आवाज़: चालू", "Sound: on")
    } else {
        tr("ஒலி: ஆஃப்", "ಧ್ವನಿ: ಆಫ್", "ശബ്ദം: ഓഫ്", "శబ్దం: ఆఫ్", "आवाज़: बंद", "Sound: off")
    }

    fun restartConfirmTitle(): String = tr("மீண்டும் தொடங்கலாமா?", "ಮತ್ತೆ ಆರಂಭಿಸೋಣವೇ?", "വീണ്ടും തുടങ്ങട്ടേ?", "మళ్లీ మొదలుపెడదామా?", "फिर से शुरू करें?", "Start again?")
    fun restartConfirmBody(): String = tr(
        "அட்டைகள் கலக்கப்பட்டு புதிதாகத் தொடங்கும்.",
        "ಕಾರ್ಡ್‌ಗಳು ಕಲಸಿ ಹೊಸದಾಗಿ ಆರಂಭವಾಗುತ್ತದೆ.",
        "കാർഡുകൾ കലർത്തി പുതുതായി തുടങ്ങും.",
        "కార్డులు కలిపి కొత్తగా మొదలవుతుంది.",
        "कार्ड फिर से मिलाए जाएँगे और खेल नए सिरे से शुरू होगा।",
        "The cards will be shuffled and the level starts fresh.",
    )
    fun yesRestart(): String = tr("ஆம், மீண்டும்", "ಹೌದು, ಮತ್ತೆ", "അതെ, വീണ്ടും", "అవును, మళ్లీ", "हाँ, फिर से", "Yes, restart")
    fun keepPlaying(): String = tr("தொடர்ந்து விளையாடு", "ಆಟ ಮುಂದುವರಿಸು", "കളി തുടരൂ", "ఆట కొనసాగించు", "खेलते रहो", "Keep playing")

    // Preview countdown.
    fun rememberPictures(): String = tr("படங்களை நினைவில் வை!", "ಚಿತ್ರಗಳನ್ನು ನೆನಪಿಡು!", "ചിത്രങ്ങൾ ഓർത്തുവയ്ക്കൂ!", "బొమ్మలను గుర్తుంచుకో!", "तस्वीरें याद रखो!", "Remember the pictures!")
    fun ready(): String = tr("தயாரா?", "ಸಿದ್ಧವೇ?", "തയ്യാറാണോ?", "సిద్ధమా?", "तैयार?", "Ready?")
    fun letsPlay(): String = tr("விளையாடலாம்!", "ಆಡೋಣ!", "കളിക്കാം!", "ఆడదాం!", "चलो खेलें!", "Let's play!")

    fun hintLook(): String = tr("கவனமாகப் பார்!", "ಗಮನವಿಟ್ಟು ನೋಡು!", "ശ്രദ്ധിച്ചു നോക്കൂ!", "జాగ్రత్తగా చూడు!", "ध्यान से देखो!", "Look carefully!")
    fun noHintsLeft(): String = tr("நீயே முடியும்! 💪", "ನೀನೇ ಮಾಡಬಲ್ಲೆ! 💪", "നിനക്ക് കഴിയും! 💪", "నువ్వే చేయగలవు! 💪", "तुम कर सकते हो! 💪", "You can do it! 💪")

    /** After two different pictures — always encouraging. */
    fun encouragement(seed: Int): String = when (((seed % 4) + 4) % 4) {
        0 -> tr("நல்ல முயற்சி!", "ಒಳ್ಳೆಯ ಪ್ರಯತ್ನ!", "നല്ല ശ്രമം!", "మంచి ప్రయత్నం!", "बढ़िया कोशिश!", "Great try!")
        1 -> tr("கவனமாகப் பார்!", "ಗಮನವಿಟ್ಟು ನೋಡು!", "ശ്രദ്ധിച്ചു നോക്കൂ!", "జాగ్రత్తగా చూడు!", "ध्यान से देखो!", "Look carefully!")
        2 -> tr("நீ முன்னேறுகிறாய்!", "ನೀನು ಉತ್ತಮವಾಗುತ್ತಿದ್ದೀಯ!", "നീ മെച്ചപ്പെടുന്നു!", "నువ్వు మెరుగవుతున్నావు!", "तुम और अच्छे हो रहे हो!", "You're getting better!")
        else -> tr("மீண்டும் முயற்சி செய்!", "ಮತ್ತೆ ಪ್ರಯತ್ನಿಸು!", "വീണ്ടും ശ്രമിക്കൂ!", "మళ్లీ ప్రయత్నించు!", "फिर से कोशिश करो!", "Almost — keep going!")
    }

    /** After a pair. */
    fun praise(seed: Int): String = when (((seed % 4) + 4) % 4) {
        0 -> tr("அருமையான நினைவாற்றல்!", "ಅದ್ಭುತ ನೆನಪು!", "ഗംഭീര ഓർമ്മ!", "అద్భుతమైన జ్ఞాపకశక్తి!", "शानदार याददाश्त!", "Wonderful memory!")
        1 -> tr("ஜோடி கிடைத்தது!", "ಜೋಡಿ ಸಿಕ್ಕಿತು!", "ജോടി കിട്ടി!", "జత దొరికింది!", "जोड़ा मिल गया!", "You found a pair!")
        2 -> tr("சூப்பர்!", "ಸೂಪರ್!", "സൂപ്പർ!", "సూపర్!", "बहुत बढ़िया!", "Super!")
        else -> tr("அசத்தல்!", "ಭೇಷ್!", "കൊള്ളാം!", "భేష్!", "कमाल!", "Brilliant!")
    }

    // Completion.
    fun amazing(): String = tr("அற்புதம்!", "ಅದ್ಭುತ!", "അതിശയം!", "అద్భుతం!", "शानदार!", "Amazing!")
    fun matchedAll(): String = tr(
        "எல்லா அட்டைகளையும் பொருத்திவிட்டாய்!",
        "ಎಲ್ಲಾ ಕಾರ್ಡ್‌ಗಳನ್ನು ಜೋಡಿಸಿದೆ!",
        "എല്ലാ കാർഡുകളും ജോടിയാക്കി!",
        "అన్ని కార్డులను జత చేశావు!",
        "तुमने सारे कार्ड मिला दिए!",
        "You matched all the cards!",
    )
    fun continueNext(): String = tr("தொடர்", "ಮುಂದುವರಿಸು", "തുടരൂ", "కొనసాగించు", "आगे बढ़ो", "Continue")
    fun replay(): String = tr("மீண்டும் விளையாடு", "ಮತ್ತೆ ಆಡು", "വീണ്ടും കളിക്കൂ", "మళ్లీ ఆడు", "फिर खेलो", "Replay")
    fun allLevels(): String = tr("எல்லா நிலைகள்", "ಎಲ್ಲಾ ಹಂತಗಳು", "എല്ലാ ലെവലുകളും", "అన్ని స్థాయిలు", "सभी स्तर", "All levels")
    fun champion(): String = tr(
        "நீ நினைவுச் சாம்பியன்! 🏆",
        "ನೀನು ನೆನಪಿನ ಚಾಂಪಿಯನ್! 🏆",
        "നീ ഓർമ്മയുടെ ചാമ്പ്യൻ! 🏆",
        "నువ్వు జ్ఞాపక ఛాంపియన్! 🏆",
        "तुम मेमोरी चैंपियन हो! 🏆",
        "You're a memory champion! 🏆",
    )

    fun cardDescription(position: Int, picture: String?, matched: Boolean): String {
        val base = tr("அட்டை $position", "ಕಾರ್ಡ್ $position", "കാർഡ് $position", "కార్డు $position", "कार्ड $position", "Card $position")
        val face = picture?.let { ", $it" } ?: tr(", மூடியுள்ளது", ", ಮುಚ್ಚಿದೆ", ", അടച്ചിരിക്കുന്നു", ", మూసి ఉంది", ", बंद", ", face down")
        val done = if (matched) tr(", பொருந்தியது", ", ಜೋಡಿಯಾಗಿದೆ", ", ജോടിയായി", ", జత అయింది", ", मिल गया", ", matched") else ""
        return base + face + done
    }

    fun theme(theme: MemoryTheme): String = when (theme) {
        MemoryTheme.BabyAnimals -> tr("குட்டி விலங்குகள்", "ಮರಿ ಪ್ರಾಣಿಗಳು", "കുഞ്ഞു മൃഗങ്ങൾ", "చిన్ని జంతువులు", "नन्हे जानवर", "Baby Animals")
        MemoryTheme.Fruits -> tr("பழங்கள்", "ಹಣ್ಣುಗಳು", "പഴങ്ങൾ", "పండ్లు", "फल", "Fruits")
        MemoryTheme.ColorfulToys -> tr("வண்ண பொம்மைகள்", "ಬಣ್ಣದ ಆಟಿಕೆಗಳು", "നിറമുള്ള കളിപ്പാട്ടങ്ങൾ", "రంగుల బొమ్మలు", "रंगीन खिलौने", "Colorful Toys")
        MemoryTheme.FarmAnimals -> tr("பண்ணை விலங்குகள்", "ಹೊಲದ ಪ್ರಾಣಿಗಳು", "ഫാം മൃഗങ്ങൾ", "పొలం జంతువులు", "खेत के जानवर", "Farm Animals")
        MemoryTheme.SeaAnimals -> tr("கடல் விலங்குகள்", "ಸಮುದ್ರ ಜೀವಿಗಳು", "കടൽ ജീവികൾ", "సముద్ర జీవులు", "समुद्री जीव", "Sea Animals")
        MemoryTheme.Vehicles -> tr("வாகனங்கள்", "ವಾಹನಗಳು", "വാഹനങ്ങൾ", "వాహనాలు", "गाड़ियाँ", "Vehicles")
        MemoryTheme.Nature -> tr("இயற்கை", "ಪ್ರಕೃತಿ", "പ്രകൃതി", "ప్రకృతి", "प्रकृति", "Nature")
        MemoryTheme.ShapesAndColors -> tr("வடிவங்களும் வண்ணங்களும்", "ಆಕಾರ ಮತ್ತು ಬಣ್ಣಗಳು", "രൂപങ്ങളും നിറങ്ങളും", "ఆకారాలు, రంగులు", "आकार और रंग", "Shapes and Colors")
        MemoryTheme.Space -> tr("விண்வெளி", "ಬಾಹ್ಯಾಕಾಶ", "ബഹിരാകാശം", "అంతరిక్షం", "अंतरिक्ष", "Space")
        MemoryTheme.Dinosaurs -> tr("டைனோசர் உலகம்", "ಡೈನೋಸಾರ್ ಲೋಕ", "ദിനോസർ ലോകം", "డైనోసార్ లోకం", "डायनासोर की दुनिया", "Dinosaurs")
        MemoryTheme.Insects -> tr("பூச்சிகள்", "ಕೀಟಗಳು", "പ്രാണികൾ", "కీటకాలు", "कीड़े", "Insects")
        MemoryTheme.MusicalInstruments -> tr("இசைக் கருவிகள்", "ಸಂಗೀತ ವಾದ್ಯಗಳು", "സംഗീതോപകരണങ്ങൾ", "సంగీత వాయిద్యాలు", "वाद्य यंत्र", "Musical Instruments")
        MemoryTheme.Food -> tr("உணவு", "ಆಹಾರ", "ഭക്ഷണം", "ఆహారం", "खाना", "Food")
        MemoryTheme.UnderwaterWorld -> tr("கடலடி உலகம்", "ಸಮುದ್ರದಾಳದ ಲೋಕ", "കടലിനടിയിലെ ലോകം", "సముద్ర గర్భ లోకం", "पानी के नीचे की दुनिया", "Underwater World")
        MemoryTheme.MagicalCreatures -> tr("மாய உயிரினங்கள்", "ಮಾಯಾ ಜೀವಿಗಳು", "മാന്ത്രിക ജീവികൾ", "మాయా జీవులు", "जादुई जीव", "Magical Creatures")
        MemoryTheme.MixedAnimals -> tr("பல விலங்குகள்", "ಬಗೆಬಗೆಯ ಪ್ರಾಣಿಗಳು", "പലതരം മൃഗങ്ങൾ", "రకరకాల జంతువులు", "तरह-तरह के जानवर", "Mixed Animals")
        MemoryTheme.MixedObjects -> tr("பல பொருட்கள்", "ಬಗೆಬಗೆಯ ವಸ್ತುಗಳು", "പലതരം വസ്തുക്കൾ", "రకరకాల వస్తువులు", "तरह-तरह की चीज़ें", "Mixed Objects")
        MemoryTheme.AdvancedMixed -> tr("கடினமான கலவை", "ಕಠಿಣ ಮಿಶ್ರಣ", "കടുപ്പമുള്ള മിശ്രണം", "కష్టమైన మిశ్రమం", "मुश्किल मिलीजुली तस्वीरें", "Advanced Mixed Pictures")
        MemoryTheme.UltimateChallenge -> tr("இறுதி நினைவுச் சவால்", "ಅಂತಿಮ ನೆನಪಿನ ಸವಾಲು", "അവസാന ഓർമ്മ വെല്ലുവിളി", "చివరి జ్ఞాపక సవాలు", "सबसे बड़ी मेमोरी चुनौती", "Ultimate Memory Challenge")
    }
}
