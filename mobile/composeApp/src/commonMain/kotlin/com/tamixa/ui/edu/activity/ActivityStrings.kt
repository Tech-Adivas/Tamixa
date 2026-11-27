package com.tamixa.ui.edu.activity

import com.tamixa.ui.strings.Strings

/** Default instructions of the activity games (shown when Admin wrote none), in the app's language. */
internal object ActivityStrings {
    private fun tr(ta: String, ka: String, ml: String, te: String, hi: String, en: String): String =
        when (Strings.languageCode) {
            "ta" -> ta
            "kn" -> ka
            "ml" -> ml
            "te" -> te
            "hi" -> hi
            else -> en
        }

    fun hiddenObject() = tr(
        "படத்தில் மறைந்திருப்பதைக் கண்டுபிடித்துத் தொடு", "ಚಿತ್ರದಲ್ಲಿ ಅಡಗಿರುವುದನ್ನು ಹುಡುಕಿ ಮುಟ್ಟು",
        "ചിത്രത്തിൽ ഒളിച്ചിരിക്കുന്നത് കണ്ടെത്തി തൊടൂ", "చిత్రంలో దాగి ఉన్నదాన్ని కనిపెట్టి తాకు",
        "तस्वीर में छिपी चीज़ ढूँढकर छुओ", "Find what is hidden in the picture and tap it",
    )

    fun dragAndDrop() = tr(
        "ஒவ்வொன்றையும் இழுத்து அதன் சரியான இடத்தில் வை", "ಪ್ರತಿಯೊಂದನ್ನೂ ಎಳೆದು ಸರಿಯಾದ ಜಾಗದಲ್ಲಿ ಇಡು",
        "ഓരോന്നും വലിച്ച് ശരിയായ സ്ഥലത്ത് വെക്കൂ", "ప్రతిదాన్ని లాగి సరైన చోట పెట్టు",
        "हर चीज़ खींचकर सही जगह पर रखो", "Drag each one to its right place",
    )

    fun pathBuilding() = tr(
        "சரியான துண்டுகளை வைத்துப் பாதையை உருவாக்கு", "ಸರಿಯಾದ ತುಂಡುಗಳನ್ನು ಇಟ್ಟು ದಾರಿ ಮಾಡು",
        "ശരിയായ കഷണങ്ങൾ വെച്ച് വഴി ഉണ്ടാക്കൂ", "సరైన ముక్కలు పెట్టి దారి కట్టు",
        "सही टुकड़े रखकर रास्ता बनाओ", "Place the right pieces to build the path",
    )

    fun maze() = tr(
        "அம்புகளைத் தொட்டு வழியைக் கண்டுபிடி", "ಬಾಣಗಳನ್ನು ಮುಟ್ಟಿ ದಾರಿ ಹುಡುಕು",
        "അമ്പുകളിൽ തൊട്ട് വഴി കണ്ടെത്തൂ", "బాణాలు తాకి దారి కనుక్కో",
        "तीरों को छूकर रास्ता ढूँढो", "Tap the arrows to find the way",
    )

    fun coloring() = tr(
        "சரியான நிறத்தைத் தேர்ந்தெடுத்து ஒவ்வொன்றையும் தொடு", "ಸರಿಯಾದ ಬಣ್ಣ ಆರಿಸಿ ಪ್ರತಿಯೊಂದನ್ನೂ ಮುಟ್ಟು",
        "ശരിയായ നിറം തിരഞ്ഞെടുത്ത് ഓരോന്നിലും തൊടൂ", "సరైన రంగు ఎంచుకుని ప్రతిదాన్నీ తాకు",
        "सही रंग चुनकर हर एक को छुओ", "Pick the right colour and tap each one",
    )

    fun shapeMatching() = tr(
        "ஒவ்வொரு வடிவத்தையும் அதன் இடத்தில் பொருத்து", "ಪ್ರತಿ ಆಕಾರವನ್ನು ಅದರ ಜಾಗಕ್ಕೆ ಹೊಂದಿಸು",
        "ഓരോ രൂപവും അതിന്റെ സ്ഥലത്ത് ചേർക്കൂ", "ప్రతి ఆకారాన్ని దాని చోటులో అమర్చు",
        "हर आकार को उसकी जगह पर लगाओ", "Fit each shape into its place",
    )

    fun logicPuzzle() = tr(
        "வரிசையைக் கவனி; காலியான கட்டங்களில் சரியானதை வை", "ಸಾಲನ್ನು ಗಮನಿಸಿ; ಖಾಲಿ ಚೌಕಗಳಲ್ಲಿ ಸರಿಯಾದದ್ದನ್ನು ಇಡು",
        "നിര ശ്രദ്ധിക്കൂ; ഒഴിഞ്ഞ കള്ളികളിൽ ശരിയായത് വെക്കൂ", "వరుస గమనించి ఖాళీ గడుల్లో సరైనది పెట్టు",
        "पैटर्न देखो; खाली खानों में सही चीज़ रखो", "Look at the pattern and fill the empty boxes",
    )

    fun objectMatching() = tr(
        "ஒவ்வொன்றையும் அதன் ஜோடியுடன் சேர்", "ಪ್ರತಿಯೊಂದನ್ನೂ ಅದರ ಜೋಡಿಯೊಂದಿಗೆ ಸೇರಿಸು",
        "ഓരോന്നിനെയും അതിന്റെ ജോടിയുമായി ചേർക്കൂ", "ప్రతిదాన్ని దాని జతతో కలుపు",
        "हर चीज़ को उसकी जोड़ी से मिलाओ", "Match each one with its pair",
    )

    fun jigsaw() = tr(
        "இரண்டு துண்டுகளைத் தொட்டு இடம் மாற்றி, படத்தை முழுமையாக்கு", "ಎರಡು ತುಂಡುಗಳನ್ನು ಮುಟ್ಟಿ ಜಾಗ ಬದಲಿಸಿ ಚಿತ್ರ ಪೂರ್ಣಗೊಳಿಸು",
        "രണ്ട് കഷണങ്ങളിൽ തൊട്ട് സ്ഥലം മാറ്റി ചിത്രം പൂർത്തിയാക്കൂ", "రెండు ముక్కలు తాకి స్థానం మార్చి చిత్రం పూర్తి చేయి",
        "दो टुकड़ों को छूकर जगह बदलो और तस्वीर पूरी करो", "Tap two pieces to swap them and complete the picture",
    )

    fun memory() = tr(
        "இரண்டு அட்டைகளைத் திருப்பி ஒரே மாதிரியானவற்றைக் கண்டுபிடி", "ಎರಡು ಕಾರ್ಡ್ ತಿರುಗಿಸಿ ಒಂದೇ ತರಹದವನ್ನು ಹುಡುಕು",
        "രണ്ട് കാർഡുകൾ തിരിച്ച് ഒരുപോലെയുള്ളവ കണ്ടെത്തൂ", "రెండు కార్డులు తిప్పి ఒకేలాంటివి కనుక్కో",
        "दो कार्ड पलटकर एक जैसे जोड़े ढूँढो", "Turn over two cards and find the matching pairs",
    )

    fun choice() = tr(
        "சரியான பதிலைத் தொடு", "ಸರಿಯಾದ ಉತ್ತರ ಮುಟ್ಟು", "ശരിയായ ഉത്തരത്തിൽ തൊടൂ",
        "సరైన జవాబు తాకు", "सही जवाब छुओ", "Tap the right answer",
    )

    fun catalogueSearch() = tr(
        "ஒரு வார்த்தையைத் தேடி, சரியான புத்தகத்தைத் தொடு", "ಪದ ಹುಡುಕಿ ಸರಿಯಾದ ಪುಸ್ತಕ ಮುಟ್ಟು", "ഒരു വാക്ക് തിരഞ്ഞ് ശരിയായ പുസ്തകത്തിൽ തൊടൂ",
        "ఒక పదం వెతికి సరైన పుస్తకం తాకు", "एक शब्द खोजो और सही किताब छुओ", "Search a word and tap the right book",
    )

    fun floorPlan() = tr(
        "சரியான இடத்தைத் தொடு", "ಸರಿಯಾದ ಜಾಗ ಮುಟ್ಟು", "ശരിയായ സ്ഥലത്ത് തൊടൂ",
        "సరైన చోటు తాకు", "सही जगह छुओ", "Tap the right place",
    )

    fun calendarDate() = tr(
        "சரியான தேதியைத் தொடு", "ಸರಿಯಾದ ದಿನಾಂಕ ಮುಟ್ಟು", "ശരിയായ തീയതിയിൽ തൊടൂ",
        "సరైన తేదీ తాకు", "सही तारीख छुओ", "Tap the right date",
    )

    fun counting() = tr(
        "எண்ணிப் பார்த்துச் சரியான எண்ணைத் தொடு", "ಎಣಿಸಿ ಸರಿಯಾದ ಸಂಖ್ಯೆ ಮುಟ್ಟು", "എണ്ണി ശരിയായ സംഖ്യയിൽ തൊടൂ",
        "లెక్కపెట్టి సరైన సంఖ్య తాకు", "गिनकर सही संख्या छुओ", "Count them and tap the right number",
    )

    fun found(found: Int, total: Int) = tr(
        "$total-இல் $found கண்டுபிடித்தாய்", "$total ರಲ್ಲಿ $found ಸಿಕ್ಕಿದೆ", "$total-ൽ $found കണ്ടെത്തി",
        "$total లో $found దొరికాయి", "$total में से $found मिले", "Found $found of $total",
    )

    // ---- immersive player HUD (button labels are also their accessibility names)

    fun hint() = tr("உதவி", "ಸುಳಿವು", "സൂചന", "సూచన", "संकेत", "Hint")

    fun replayVoice() = tr(
        "மீண்டும் கேள்", "ಮತ್ತೆ ಕೇಳು", "വീണ്ടും കേൾക്കൂ", "మళ్ళీ విను", "फिर से सुनो", "Hear again",
    )

    /** Story progress chip, e.g. "காட்சி 2 / 13". */
    fun chapter(index: Int, total: Int) = tr(
        "காட்சி $index / $total", "ದೃಶ್ಯ $index / $total", "രംഗം $index / $total",
        "దృశ్యం $index / $total", "दृश्य $index / $total", "Scene $index / $total",
    )

    /** Shown with the star when the activity was solved without a wrong try. */
    fun starEarned() = tr(
        "ஒரு நட்சத்திரம் கிடைத்தது!", "ಒಂದು ನಕ್ಷತ್ರ ಸಿಕ್ಕಿತು!", "ഒരു നക്ഷത്രം കിട്ടി!",
        "ఒక నక్షత్రం దొరికింది!", "एक सितारा मिला!", "You earned a star!",
    )

    /** Shown instead when it was solved after wrong tries (no star, still praised). */
    fun solved() = tr(
        "கண்டுபிடித்துவிட்டாய்!", "ಹುಡುಕಿಬಿಟ್ಟೆ!", "കണ്ടെത്തി!", "కనిపెట్టేశావు!", "ढूँढ लिया!", "You did it!",
    )
}
