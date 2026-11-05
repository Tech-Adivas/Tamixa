package com.tamixa.ui.strings

import com.tamixa.game.tangram.TangramDifficulty

/** Tangram puzzle copy (same language switch as [Strings]). Short words — the game is mostly visual. */
object TangramStrings {
    private val lang: String get() = Strings.languageCode

    private fun t(ta: String, ka: String, ml: String, te: String, hi: String, en: String): String = when (lang) {
        "ta" -> ta
        "ka" -> ka
        "ml" -> ml
        "te" -> te
        "hi" -> hi
        else -> en
    }

    fun title(): String = t("டேங்க்ராம்", "ಟ್ಯಾಂಗ್ರಾಮ್", "ടാൻഗ്രാം", "టాంగ్రామ్", "टैनग्राम", "Tangram")

    /** Badge on the Puzzle category tile. */
    fun puzzleBadge(): String = t("1 விளையாட்டு", "1 ಆಟ", "1 കളി", "1 ఆట", "1 खेल", "1 game")

    fun levelsIntro(): String = t(
        "7 துண்டுகளால் வடிவத்தை நிரப்பு!",
        "7 ತುಂಡುಗಳಿಂದ ಆಕಾರವನ್ನು ತುಂಬು!",
        "7 കഷണങ്ങൾ കൊണ്ട് രൂപം നിറയ്ക്കൂ!",
        "7 ముక్కలతో ఆకారాన్ని నింపు!",
        "7 टुकड़ों से आकृति भरो!",
        "Fill the shape with all 7 pieces!",
    )

    fun gameInstruction(): String = t(
        "துண்டை இழுத்து வடிவத்தில் வை",
        "ತುಂಡನ್ನು ಎಳೆದು ಆಕಾರದಲ್ಲಿ ಇಡು",
        "കഷണം വലിച്ച് രൂപത്തിൽ വയ്ക്കൂ",
        "ముక్కను లాగి ఆకారంలో పెట్టు",
        "टुकड़ा खींचकर आकृति में रखो",
        "Drag a piece into the shape",
    )

    fun level(n: Int): String = t("நிலை $n", "ಹಂತ $n", "ലെവൽ $n", "స్థాయి $n", "स्तर $n", "Level $n")

    fun difficulty(d: TangramDifficulty): String = when (d) {
        TangramDifficulty.Easy -> t("எளிது", "ಸುಲಭ", "എളുപ്പം", "సులభం", "आसान", "Easy")
        TangramDifficulty.Beginner -> t("தொடக்கம்", "ಆರಂಭ", "തുടക്കം", "ప్రారంభం", "शुरुआती", "Beginner")
        TangramDifficulty.Intermediate -> t("நடுத்தரம்", "ಮಧ್ಯಮ", "ഇടത്തരം", "మధ్యస్థం", "मध्यम", "Intermediate")
        TangramDifficulty.Advanced -> t("கடினம்", "ಕಠಿಣ", "പ്രയാസം", "కష్టం", "कठिन", "Advanced")
        TangramDifficulty.Master -> t("மாஸ்டர்", "ಮಾಸ್ಟರ್", "മാസ്റ്റർ", "మాస్టర్", "मास्टर", "Master")
    }

    /** Wizard fox speech bubble. */
    fun thinkCreatively(): String = t("புதுமையாக யோசி!", "ಸೃಜನಶೀಲವಾಗಿ ಯೋಚಿಸು!", "പുതുമയോടെ ചിന്തിക്കൂ!", "సృజనాత్మకంగా ఆలోచించు!", "रचनात्मक सोचो!", "Think creatively!")

    fun rotate(): String = t("சுழற்று", "ತಿರುಗಿಸು", "തിരിക്കൂ", "తిప్పు", "घुमाओ", "Rotate")
    fun flip(): String = t("புரட்டு", "ಮಗುಚು", "മറിക്കൂ", "తిరగేయి", "पलटो", "Flip")
    fun hint(): String = t("உதவி", "ಸುಳಿವು", "സൂചന", "సూచన", "संकेत", "Hint")
    fun reset(): String = t("மீண்டும்", "ಮರುಹೊಂದಿಸು", "പുനഃക്രമീകരിക്കൂ", "రీసెట్", "फिर से", "Reset")
    fun nextLevel(): String = t("அடுத்த நிலை", "ಮುಂದಿನ ಹಂತ", "അടുത്ത ലെവൽ", "తదుపరి స్థాయి", "अगला स्तर", "Next level")
    fun replay(): String = t("மீண்டும் விளையாடு", "ಮತ್ತೆ ಆಡು", "വീണ്ടും കളിക്കൂ", "మళ్లీ ఆడు", "फिर खेलो", "Replay")
    fun allLevels(): String = t("எல்லா நிலைகள்", "ಎಲ್ಲಾ ಹಂತಗಳು", "എല്ലാ ലെവലുകളും", "అన్ని స్థాయిలు", "सभी स्तर", "All levels")
    fun locked(): String = t("பூட்டப்பட்டது", "ಲಾಕ್ ಆಗಿದೆ", "ലോക്ക് ചെയ്തു", "లాక్ అయింది", "बंद है", "Locked")

    fun piecesPlaced(placed: Int, total: Int): String =
        t("$placed/$total துண்டுகள்", "$placed/$total ತುಂಡುಗಳು", "$placed/$total കഷണങ്ങൾ", "$placed/$total ముక్కలు", "$placed/$total टुकड़े", "$placed/$total pieces")

    fun hintsLeft(n: Int): String = t("$n உதவி", "$n ಸುಳಿವು", "$n സൂചന", "$n సూచనలు", "$n संकेत", "$n left")

    fun starsSummary(stars: Int, completed: Int, total: Int): String = t(
        "⭐ $stars · $completed/$total முடிந்தது",
        "⭐ $stars · $completed/$total ಮುಗಿದಿದೆ",
        "⭐ $stars · $completed/$total പൂർത്തിയായി",
        "⭐ $stars · $completed/$total పూర్తయింది",
        "⭐ $stars · $completed/$total पूरे",
        "⭐ $stars · $completed/$total done",
    )

    fun tryAnotherSpot(): String = t(
        "வேறு இடத்தில் முயற்சி செய் 🙂",
        "ಬೇರೆ ಜಾಗದಲ್ಲಿ ಪ್ರಯತ್ನಿಸು 🙂",
        "മറ്റൊരിടത്ത് ശ്രമിക്കൂ 🙂",
        "వేరే చోట ప్రయత్నించు 🙂",
        "दूसरी जगह आज़माओ 🙂",
        "Try another spot 🙂",
    )

    fun hintPiece(): String = t("இந்தத் துண்டை முயற்சி செய்!", "ಈ ತುಂಡನ್ನು ಪ್ರಯತ್ನಿಸು!", "ഈ കഷണം നോക്കൂ!", "ఈ ముక్కను ప్రయత్నించు!", "यह टुकड़ा आज़माओ!", "Try this piece!")
    fun hintSpot(): String = t("இது இங்கே பொருந்தும்!", "ಇದು ಇಲ್ಲಿ ಹೊಂದುತ್ತದೆ!", "ഇത് ഇവിടെ ചേരും!", "ఇది ఇక్కడ సరిపోతుంది!", "यह यहाँ फिट होगा!", "It fits here!")
    fun hintDirection(): String = t("இப்படித் திருப்பி இங்கே வை", "ಹೀಗೆ ತಿರುಗಿಸಿ ಇಲ್ಲಿ ಇಡು", "ഇങ്ങനെ തിരിച്ച് ഇവിടെ വയ്ക്കൂ", "ఇలా తిప్పి ఇక్కడ పెట్టు", "ऐसे घुमाकर यहाँ रखो", "Turn it like this and slide it here")
    fun hintBlocker(): String = t("இந்தத் துண்டை நகர்த்திப் பார்", "ಈ ತುಂಡನ್ನು ಸರಿಸಿ ನೋಡು", "ഈ കഷണം മാറ്റി നോക്കൂ", "ఈ ముక్కను జరిపి చూడు", "यह टुकड़ा हटाकर देखो", "Try moving this piece")
    fun noHintsLeft(): String = t("நீயே முடியும்! 💪", "ನೀನೇ ಮಾಡಬಲ್ಲೆ! 💪", "നിനക്ക് കഴിയും! 💪", "నువ్వే చేయగలవు! 💪", "तुम कर सकते हो! 💪", "You can do it! 💪")

    /** Celebration lines, picked by level so replays feel fresh. */
    fun celebration(seed: Int): String = when (((seed % 4) + 4) % 4) {
        0 -> t("அற்புதமான யோசனை!", "ಅದ್ಭುತ ಯೋಚನೆ!", "അതിശയകരമായ ചിന്ത!", "అద్భుతమైన ఆలోచన!", "शानदार सोच!", "Wonderful thinking!")
        1 -> t("நீ செய்துவிட்டாய்!", "ನೀನು ಮಾಡಿದೆ!", "നീ ചെയ്തു!", "నువ్వు చేశావు!", "तुमने कर दिखाया!", "You did it!")
        2 -> t("உன் கற்பனை அருமை!", "ನಿನ್ನ ಕಲ್ಪನೆ ಅದ್ಭುತ!", "നിന്റെ ഭാവന ഗംഭീരം!", "నీ ఊహ అద్భుతం!", "तुम्हारी कल्पना कमाल है!", "Your imagination is amazing!")
        else -> t("சூப்பர், குட்டி ஆய்வாளரே!", "ಭೇಷ್, ಪುಟ್ಟ ಅನ್ವೇಷಕ!", "മിടുക്കൻ, കുഞ്ഞു പര്യവേക്ഷകാ!", "భేష్, చిన్ని అన్వేషకా!", "बहुत बढ़िया, नन्हे खोजी!", "Great job, little explorer!")
    }

    /** Display name of a level's silhouette ([com.tamixa.game.tangram.TangramLevel.shapeKey]). */
    fun shapeName(key: String, levelNumber: Int): String = when (key) {
        "house" -> t("வீடு", "ಮನೆ", "വീട്", "ఇల్లు", "घर", "House")
        "fish" -> t("மீன்", "ಮೀನು", "മീൻ", "చేప", "मछली", "Fish")
        "sailboat" -> t("பாய்மரப் படகு", "ಹಾಯಿದೋಣಿ", "പായ്വഞ്ചി", "తెరచాప పడవ", "पाल वाली नाव", "Sailboat")
        "tree" -> t("மரம்", "ಮರ", "മരം", "చెట్టు", "पेड़", "Tree")
        "cat" -> t("பூனை", "ಬೆಕ್ಕು", "പൂച്ച", "పిల్లి", "बिल्ली", "Cat")
        "duck" -> t("வாத்து", "ಬಾತುಕೋಳಿ", "താറാവ്", "బాతు", "बत्तख", "Duck")
        "car" -> t("கார்", "ಕಾರು", "കാർ", "కారు", "कार", "Car")
        "giraffe" -> t("ஒட்டகச்சிவிங்கி", "ಜಿರಾಫೆ", "ജിറാഫ്", "జిరాఫీ", "जिराफ़", "Giraffe")
        "bird" -> t("பறவை", "ಹಕ್ಕಿ", "പക്ഷി", "పక్షి", "चिड़िया", "Bird")
        "rabbit" -> t("முயல்", "ಮೊಲ", "മുയൽ", "కుందేలు", "खरगोश", "Rabbit")
        "mushroom" -> t("காளான்", "ಅಣಬೆ", "കൂൺ", "పుట్టగొడుగు", "मशरूम", "Mushroom")
        "airplane" -> t("விமானம்", "ವಿಮಾನ", "വിമാനം", "విమానం", "हवाई जहाज़", "Airplane")
        "teacup" -> t("தேநீர்க் கோப்பை", "ಟೀ ಕಪ್", "ചായക്കപ്പ്", "టీ కప్పు", "चाय का कप", "Teacup")
        "square" -> t("பெரிய சதுரம்", "ದೊಡ್ಡ ಚೌಕ", "വലിയ ചതുരം", "పెద్ద చతురస్రం", "बड़ा वर्ग", "Big square")
        "heart" -> t("இதயம்", "ಹೃದಯ", "ഹൃദയം", "హృదయం", "दिल", "Heart")
        "dog" -> t("நாய்", "ನಾಯಿ", "നായ", "కుక్క", "कुत्ता", "Dog")
        else -> t(
            "மர்ம வடிவம் $levelNumber",
            "ರಹಸ್ಯ ಆಕಾರ $levelNumber",
            "രഹസ്യ രൂപം $levelNumber",
            "రహస్య ఆకారం $levelNumber",
            "रहस्य आकृति $levelNumber",
            "Mystery shape $levelNumber",
        )
    }
}
