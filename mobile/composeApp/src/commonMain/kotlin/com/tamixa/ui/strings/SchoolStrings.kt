package com.tamixa.ui.strings

/** Home "கற்போம்" → school lessons by class (Class 1–5). */
object SchoolStrings {
    private fun t(ta: String, en: String, hi: String? = null, te: String? = null, kn: String? = null, ml: String? = null) =
        Strings.pick(en, ta, hi, te, kn, ml)

    fun title() = t("கற்போம்", "Learn", hi = "सीखो", te = "నేర్చుకో", kn = "ಕಲಿ", ml = "പഠിക്കൂ")
    fun chooseClass() = t("உன் வகுப்பைத் தேர்ந்தெடு", "Choose your class", hi = "अपनी कक्षा चुनो", te = "నీ తరగతిని ఎంచుకో", kn = "ನಿನ್ನ ತರಗತಿಯನ್ನು ಆರಿಸು", ml = "നിന്റെ ക്ലാസ് തിരഞ്ഞെടുക്കൂ")
    fun className(grade: Int) = t("வகுப்பு $grade", "Class $grade", hi = "कक्षा $grade", te = "తరగతి $grade", kn = "ತರಗತಿ $grade", ml = "ക്ലാസ് $grade")
    fun ageRange(grade: Int) = (grade + 5).let { a ->
        t("வயது $a–${a + 1}", "Age $a–${a + 1}", hi = "उम्र $a–${a + 1}", te = "వయసు $a–${a + 1}", kn = "ವಯಸ್ಸು $a–${a + 1}", ml = "പ്രായം $a–${a + 1}")
    }
    fun subjectCount(n: Int) = t("$n பாடங்கள்", "$n subjects", hi = "$n विषय", te = "$n విషయాలు", kn = "$n ವಿಷಯಗಳು", ml = "$n വിഷയങ്ങൾ")
    fun subjects() = t("பாடங்கள்", "Subjects", hi = "विषय", te = "విషయాలు", kn = "ವಿಷಯಗಳು", ml = "വിഷയങ്ങൾ")
    fun comingSoon() = t("விரைவில்", "Soon", hi = "जल्द", te = "త్వరలో", kn = "ಶೀಘ್ರದಲ್ಲೇ", ml = "ഉടൻ")
    fun lessonsComingSoon() = t(
        "பாடங்கள் தயாராகிக்கொண்டிருக்கின்றன. விரைவில் இங்கே கற்கலாம்!",
        "Lessons are being prepared. You can learn here soon!",
        hi = "पाठ तैयार हो रहे हैं। जल्द ही यहाँ सीख सकोगे!",
        te = "పాఠాలు సిద్ధమవుతున్నాయి. త్వరలో ఇక్కడ నేర్చుకోవచ్చు!",
        kn = "ಪಾಠಗಳು ಸಿದ್ಧವಾಗುತ್ತಿವೆ. ಶೀಘ್ರದಲ್ಲೇ ಇಲ್ಲಿ ಕಲಿಯಬಹುದು!",
        ml = "പാഠങ്ങൾ തയ്യാറാകുന്നു. ഉടൻ ഇവിടെ പഠിക്കാം!",
    )

    // Tamil topics (Class 1)
    fun topics() = t("பகுதிகள்", "Topics", hi = "विषय-वस्तु", te = "అంశాలు", kn = "ವಿಷಯಗಳು", ml = "വിഷയങ്ങൾ")
    fun letterCount(n: Int) = t("$n எழுத்துகள்", "$n letters", hi = "$n अक्षर", te = "$n అక్షరాలు", kn = "$n ಅಕ್ಷರಗಳು", ml = "$n അക്ഷരങ്ങൾ")
    fun letterAndPicture() = t("எழுத்தும் படமும்", "Letters and pictures", hi = "अक्षर और चित्र", te = "అక్షరం మరియు చిత్రం", kn = "ಅಕ್ಷರ ಮತ್ತು ಚಿತ್ರ", ml = "അക്ഷരവും ചിത്രവും")
    fun previous() = t("முந்தைய", "Previous", hi = "पिछला", te = "మునుపటి", kn = "ಹಿಂದಿನ", ml = "മുമ്പത്തെ")
    fun next() = t("அடுத்த", "Next", hi = "अगला", te = "తదుపరి", kn = "ಮುಂದಿನ", ml = "അടുത്തത്")
    fun pictureComingSoon() = t("படம் விரைவில்", "Picture coming soon", hi = "चित्र जल्द", te = "చిత్రం త్వరలో", kn = "ಚಿತ್ರ ಶೀಘ್ರದಲ್ಲೇ", ml = "ചിത്രം ഉടൻ")
    fun contentLoadFailed() = t("பாடத்தைத் திறக்க முடியவில்லை", "Could not open the lesson", hi = "पाठ नहीं खुल सका", te = "పాఠం తెరవలేకపోయాం", kn = "ಪಾಠ ತೆರೆಯಲಾಗಲಿಲ್ಲ", ml = "പാഠം തുറക്കാനായില്ല")

    // Vowel matching game (Topic 2)
    fun matchingTitle() = t("எழுத்தையும் படத்தையும் இணைப்போம்", "Match letters and pictures", hi = "अक्षर और चित्र मिलाओ", te = "అక్షరాన్ని చిత్రంతో జతచేద్దాం", kn = "ಅಕ್ಷರ ಮತ್ತು ಚಿತ್ರ ಜೋಡಿಸೋಣ", ml = "അക്ഷരവും ചിത്രവും ചേർക്കാം")
    fun matchingHint() = t("எழுத்திலிருந்து சரியான படத்துக்குக் கோடு இழு", "Draw a line from the letter to its picture", hi = "अक्षर से सही चित्र तक रेखा खींचो", te = "అక్షరం నుండి సరైన చిత్రానికి గీత గీయి", kn = "ಅಕ್ಷರದಿಂದ ಸರಿಯಾದ ಚಿತ್ರಕ್ಕೆ ಗೆರೆ ಎಳೆ", ml = "അക്ഷരത്തിൽ നിന്ന് ശരിയായ ചിത്രത്തിലേക്ക് വര വരയ്ക്കൂ")
    fun matchingTapHint() = t("அல்லது எழுத்தைத் தொட்டு, பிறகு படத்தைத் தொடு", "Or tap a letter, then tap a picture", hi = "या अक्षर छुओ, फिर चित्र छुओ", te = "లేదా అక్షరాన్ని తాకి, తర్వాత చిత్రాన్ని తాకు", kn = "ಅಥವಾ ಅಕ್ಷರ ಮುಟ್ಟಿ, ನಂತರ ಚಿತ್ರ ಮುಟ್ಟು", ml = "അല്ലെങ്കിൽ അക്ഷരം തൊട്ട്, പിന്നെ ചിത്രം തൊടൂ")
    fun levelCount(n: Int) = t("$n நிலைகள்", "$n levels", hi = "$n स्तर", te = "$n స్థాయిలు", kn = "$n ಹಂತಗಳು", ml = "$n ലെവലുകൾ")
    fun level(n: Int) = t("நிலை $n", "Level $n", hi = "स्तर $n", te = "స్థాయి $n", kn = "ಹಂತ $n", ml = "ലെവൽ $n")
    fun revision() = t("எல்லா எழுத்துகளும்", "All letters", hi = "सभी अक्षर", te = "అన్ని అక్షరాలు", kn = "ಎಲ್ಲಾ ಅಕ್ಷರಗಳು", ml = "എല്ലാ അക്ഷരങ്ങളും")
    fun round(n: Int, of: Int) = t("சுற்று $n / $of", "Round $n / $of", hi = "चरण $n / $of", te = "రౌండ్ $n / $of", kn = "ಸುತ್ತು $n / $of", ml = "റൗണ്ട് $n / $of")
    fun matchedCount(n: Int, of: Int) = t("$n / $of இணைத்தாய்", "$n / $of matched", hi = "$n / $of मिलाए", te = "$n / $of జతచేశావు", kn = "$n / $of ಜೋಡಿಸಿದೆ", ml = "$n / $of ചേർത്തു")
    fun resetBoard() = t("மீண்டும் தொடங்கு", "Start again", hi = "फिर से शुरू", te = "మళ్ళీ మొదలుపెట్టు", kn = "ಮತ್ತೆ ಪ್ರಾರಂಭಿಸು", ml = "വീണ്ടും തുടങ്ങൂ")
    fun correct(word: String, letter: String) = t("சரி! $word — '$letter'", "Right! $word — '$letter'", hi = "सही! $word — '$letter'", te = "సరి! $word — '$letter'", kn = "ಸರಿ! $word — '$letter'", ml = "ശരി! $word — '$letter'")
    fun tryAgain() = t("பரவாயில்லை, மீண்டும் முயல்வோம்!", "That's okay, let's try again!", hi = "कोई बात नहीं, फिर कोशिश करें!", te = "పర్వాలేదు, మళ్ళీ ప్రయత్నిద్దాం!", kn = "ಪರವಾಗಿಲ್ಲ, ಮತ್ತೆ ಪ್ರಯತ್ನಿಸೋಣ!", ml = "സാരമില്ല, വീണ്ടും ശ്രമിക്കാം!")
    fun alreadyMatched() = t("இந்தப் படம் ஏற்கனவே இணைந்துவிட்டது", "This picture is already matched", hi = "यह चित्र पहले से मिला हुआ है", te = "ఈ చిత్రం ఇప్పటికే జతచేయబడింది", kn = "ಈ ಚಿತ್ರ ಈಗಾಗಲೇ ಜೋಡಿಸಲಾಗಿದೆ", ml = "ഈ ചിത്രം ഇതിനകം ചേർത്തു")
    fun levelDone(n: Int) = t("அருமை! நிலை $n முடிந்தது", "Great! Level $n done", hi = "शाबाश! स्तर $n पूरा", te = "అద్భుతం! స్థాయి $n పూర్తి", kn = "ಅದ್ಭುತ! ಹಂತ $n ಮುಗಿಯಿತು", ml = "കൊള്ളാം! ലെവൽ $n കഴിഞ്ഞു")
    fun roundDone() = t("சுற்று முடிந்தது!", "Round done!", hi = "चरण पूरा!", te = "రౌండ్ పూర్తి!", kn = "ಸುತ್ತು ಮುಗಿಯಿತು!", ml = "റൗണ്ട് കഴിഞ്ഞു!")
    fun allLevelsDone() = t("எல்லா நிலைகளையும் முடித்தாய்!", "You finished every level!", hi = "तुमने सभी स्तर पूरे किए!", te = "అన్ని స్థాయిలు పూర్తి చేశావు!", kn = "ಎಲ್ಲಾ ಹಂತಗಳನ್ನು ಮುಗಿಸಿದೆ!", ml = "എല്ലാ ലെവലുകളും പൂർത്തിയാക്കി!")
    fun nextLevel() = t("அடுத்த நிலை", "Next level", hi = "अगला स्तर", te = "తదుపరి స్థాయి", kn = "ಮುಂದಿನ ಹಂತ", ml = "അടുത്ത ലെവൽ")
    fun nextRound() = t("அடுத்த சுற்று", "Next round", hi = "अगला चरण", te = "తదుపరి రౌండ్", kn = "ಮುಂದಿನ ಸುತ್ತು", ml = "അടുത്ത റൗണ്ട്")
    fun playAgain() = t("மீண்டும் விளையாடு", "Play again", hi = "फिर खेलो", te = "మళ్ళీ ఆడు", kn = "ಮತ್ತೆ ಆಡು", ml = "വീണ്ടും കളിക്കൂ")
    fun allLevels() = t("நிலைகள்", "Levels", hi = "स्तर", te = "స్థాయిలు", kn = "ಹಂತಗಳು", ml = "ലെവലുകൾ")
    fun locked() = t("பூட்டப்பட்டது", "Locked", hi = "बंद", te = "లాక్ చేయబడింది", kn = "ಲಾಕ್ ಆಗಿದೆ", ml = "പൂട്ടിയിരിക്കുന്നു")
    fun completed() = t("முடிந்தது", "Done", hi = "पूरा", te = "పూర్తి", kn = "ಮುಗಿದಿದೆ", ml = "കഴിഞ്ഞു")
    fun letterLabel(letter: String) = t("எழுத்து $letter", "Letter $letter", hi = "अक्षर $letter", te = "అక్షరం $letter", kn = "ಅಕ್ಷರ $letter", ml = "അക്ഷരം $letter")

    // Handwriting (Topic 3)
    fun writingTitle() = t("எழுதிப் பழகுவோம்", "Let's practise writing", hi = "लिखने का अभ्यास करें", te = "రాసి నేర్చుకుందాం", kn = "ಬರೆದು ಕಲಿಯೋಣ", ml = "എഴുതി പഠിക്കാം")
    fun writingSubtitle() = t("பார் · தொட்டெழுது", "Watch · Trace", hi = "देखो · ट्रेस करो", te = "చూడు · దిద్దు", kn = "ನೋಡು · ತಿದ್ದು", ml = "കാണൂ · തൊട്ടെഴുതൂ")
    fun chooseLetter() = t("ஓர் எழுத்தைத் தேர்ந்தெடு", "Choose a letter", hi = "एक अक्षर चुनो", te = "ఒక అక్షరం ఎంచుకో", kn = "ಒಂದು ಅಕ್ಷರ ಆರಿಸು", ml = "ഒരു അക്ഷരം തിരഞ്ഞെടുക്കൂ")
    fun stageWatch() = t("பார்", "Watch", hi = "देखो", te = "చూడు", kn = "ನೋಡು", ml = "കാണൂ")
    fun stageTrace() = t("தொட்டெழுது", "Trace", hi = "ट्रेस करो", te = "దిద్దు", kn = "ತಿದ್ದು", ml = "തൊട്ടെഴുതൂ")
    fun stageWatchHint() = t("முதல்ல எப்படி எழுதுறதுன்னு பார்ப்போம்!", "First, let's watch how to write it!", hi = "पहले देखें इसे कैसे लिखते हैं!", te = "ముందు ఎలా రాయాలో చూద్దాం!", kn = "ಮೊದಲು ಹೇಗೆ ಬರೆಯುವುದು ನೋಡೋಣ!", ml = "ആദ്യം എങ്ങനെ എഴുതണമെന്ന് നോക്കാം!")
    fun stageTraceHint() = t("புள்ளிகளின் மேல் விரலால் எழுது", "Trace over the dots with your finger", hi = "उंगली से बिंदुओं पर लिखो", te = "చుక్కల మీద వేలితో దిద్దు", kn = "ಚುಕ್ಕೆಗಳ ಮೇಲೆ ಬೆರಳಿನಿಂದ ತಿದ್ದು", ml = "കുത്തുകൾക്കു മുകളിൽ വിരൽ കൊണ്ട് എഴുതൂ")
    fun undo() = t("பின்செல்", "Undo", hi = "पूर्ववत", te = "వెనక్కి", kn = "ರದ್ದು", ml = "പഴയപടി")
    fun retry() = t("மீண்டும் எழுது", "Retry", hi = "फिर से", te = "మళ్ళీ రాయి", kn = "ಮತ್ತೆ ಬರೆ", ml = "വീണ്ടും എഴുതൂ")
    fun finishPractice() = t("முடித்தேன்", "I'm done", hi = "हो गया", te = "పూర్తయింది", kn = "ಮುಗಿಸಿದೆ", ml = "കഴിഞ്ഞു")
    fun writingDone() = t("அருமை! நல்லா முயற்சி பண்ணின!", "Great! You tried really well!", hi = "शाबाश! बहुत अच्छी कोशिश!", te = "అద్భుతం! బాగా ప్రయత్నించావు!", kn = "ಅದ್ಭುತ! ಚೆನ್ನಾಗಿ ಪ್ರಯತ್ನಿಸಿದೆ!", ml = "കൊള്ളാം! നന്നായി ശ്രമിച്ചു!")
    fun replay() = t("மீண்டும்", "Replay", hi = "फिर से", te = "మళ్ళీ", kn = "ಮತ್ತೆ", ml = "വീണ്ടും")
    fun backToLetters() = t("எழுத்துகள்", "Letters", hi = "अक्षर", te = "అక్షరాలు", kn = "ಅಕ್ಷರಗಳು", ml = "അക്ഷരങ്ങൾ")
    fun traceNotYet() = t("புள்ளிகளின் மேலேயே முழுசா எழுதிப் பார்!", "Trace over the whole dotted letter!", hi = "पूरे बिंदु वाले अक्षर पर लिखो!", te = "చుక్కల అక్షరం మొత్తం మీద దిద్దు!", kn = "ಚುಕ್ಕೆ ಅಕ್ಷರದ ಮೇಲೆ ಪೂರ್ತಿ ತಿದ್ದು!", ml = "കുത്തുകളുള്ള അക്ഷരം മുഴുവൻ തൊട്ടെഴുതൂ!")
    fun continueStep() = t("தொடர்", "Continue", hi = "आगे", te = "కొనసాగించు", kn = "ಮುಂದುವರಿಸು", ml = "തുടരൂ")
    fun capitalLetters() = t("பெரிய எழுத்துகள்", "Capital letters", hi = "बड़े अक्षर", te = "పెద్ద అక్షరాలు", kn = "ದೊಡ್ಡ ಅಕ್ಷರಗಳು", ml = "വലിയ അക്ഷരങ്ങൾ")
    fun smallLetters() = t("சிறிய எழுத்துகள்", "Small letters", hi = "छोटे अक्षर", te = "చిన్న అక్షరాలు", kn = "ಸಣ್ಣ ಅಕ್ಷರಗಳು", ml = "ചെറിയ അക്ഷരങ്ങൾ")
    fun stepOf(n: Int, of: Int) =t("படி $n / $of", "Step $n / $of", hi = "चरण $n / $of", te = "దశ $n / $of", kn = "ಹಂತ $n / $of", ml = "ഘട്ടം $n / $of")

    // Missing vowel game (Topic 4)
    fun missingTitle() = t("விடுபட்ட எழுத்தை நிரப்புவோம்", "Fill in the missing letter", hi = "छूटा अक्षर भरो", te = "తప్పిన అక్షరం నింపుదాం", kn = "ಬಿಟ್ಟ ಅಕ್ಷರ ತುಂಬೋಣ", ml = "വിട്ടുപോയ അക്ഷരം നിറയ്ക്കാം")
    fun missingSubtitle() = t("சொல்லின் முதல் உயிரெழுத்தைக் கண்டுபிடி", "Find the first vowel of the word", hi = "शब्द का पहला स्वर खोजो", te = "పదంలోని మొదటి అచ్చు కనుక్కో", kn = "ಪದದ ಮೊದಲ ಸ್ವರ ಹುಡುಕು", ml = "വാക്കിന്റെ ആദ്യ സ്വരം കണ്ടെത്തൂ")
    fun completeTheWord() = t("இந்தப் படத்திற்கான சொல்லை நிறைவு செய்!", "Complete the word for this picture!", hi = "इस चित्र का शब्द पूरा करो!", te = "ఈ చిత్రానికి పదం పూర్తి చేయి!", kn = "ಈ ಚಿತ್ರದ ಪದ ಪೂರ್ಣಗೊಳಿಸು!", ml = "ഈ ചിത്രത്തിന്റെ വാക്ക് പൂർത്തിയാക്കൂ!")
    fun hintLabel() = t("குறிப்பு", "Hint", hi = "संकेत", te = "సూచన", kn = "ಸುಳಿವು", ml = "സൂചന")
    fun checkAnswer() = t("சரிபார்க்கவும்", "Check", hi = "जाँचो", te = "తనిఖీ చేయి", kn = "ಪರಿಶೀಲಿಸು", ml = "പരിശോധിക്കൂ")
    fun nextLabel() = t("அடுத்தது", "Next", hi = "अगला", te = "తదుపరి", kn = "ಮುಂದಿನದು", ml = "അടുത്തത്")
    fun soundLabel() = t("ஒலி", "Sound", hi = "आवाज़", te = "శబ్దం", kn = "ಧ್ವನಿ", ml = "ശബ്ദം")
    fun replayLevel() = t("மீண்டும் தொடங்கு", "Start again", hi = "फिर से शुरू", te = "మళ్ళీ మొదలుపెట్టు", kn = "ಮತ್ತೆ ಪ್ರಾರಂಭಿಸು", ml = "വീണ്ടും തുടങ്ങൂ")
    fun starsLabel(n: Int) = t("$n நட்சத்திரங்கள்", "$n stars", hi = "$n तारे", te = "$n నక్షత్రాలు", kn = "$n ನಕ್ಷತ್ರಗಳು", ml = "$n നക്ഷത്രങ്ങൾ")
    fun missingHint() = t("படத்தின் பெயரைச் சொல்லிப் பார். ஒளிரும் எழுத்தைக் கவனி!", "Say the picture's name. Look at the glowing letter!", hi = "चित्र का नाम बोलो। चमकते अक्षर को देखो!", te = "చిత్రం పేరు చెప్పు. మెరిసే అక్షరం చూడు!", kn = "ಚಿತ್ರದ ಹೆಸರು ಹೇಳು. ಹೊಳೆಯುವ ಅಕ್ಷರ ನೋಡು!", ml = "ചിത്രത്തിന്റെ പേര് പറയൂ. തിളങ്ങുന്ന അക്ഷരം നോക്കൂ!")
    fun correctWord() = t("சரி! அருமை!", "Correct! Well done!", hi = "सही! शाबाश!", te = "సరి! అద్భుతం!", kn = "ಸರಿ! ಅದ್ಭುತ!", ml = "ശരി! കൊള്ളാം!")
    fun tryAgainGently() = t("அருகில் வந்துவிட்டாய்! மீண்டும் முயல்வோம்.", "So close! Let's try again.", hi = "बहुत पास! फिर कोशिश करें।", te = "దగ్గరికి వచ్చావు! మళ్ళీ ప్రయత్నిద్దాం.", kn = "ಹತ್ತಿರ ಬಂದೆ! ಮತ್ತೆ ಪ್ರಯತ್ನಿಸೋಣ.", ml = "അടുത്തെത്തി! വീണ്ടും ശ്രമിക്കാം.")
    fun chooseLetterFirst() = t("முதலில் ஓர் எழுத்தைத் தேர்ந்தெடு", "Choose a letter first", hi = "पहले एक अक्षर चुनो", te = "ముందు ఒక అక్షరం ఎంచుకో", kn = "ಮೊದಲು ಒಂದು ಅಕ್ಷರ ಆರಿಸು", ml = "ആദ്യം ഒരു അക്ഷരം തിരഞ്ഞെടുക്കൂ")
    fun notYetPlayable() = t("இந்தப் படம் விரைவில்!", "This picture is coming soon!", hi = "यह चित्र जल्द!", te = "ఈ చిత్రం త్వరలో!", kn = "ಈ ಚಿತ್ರ ಶೀಘ್ರದಲ್ಲೇ!", ml = "ഈ ചിത്രം ഉടൻ!")
    fun moreQuestionsSoon() = t("அடுத்த கேள்விகள் விரைவில் வரும்!", "More questions are coming soon!", hi = "और प्रश्न जल्द आएँगे!", te = "మరిన్ని ప్రశ్నలు త్వరలో!", kn = "ಇನ್ನಷ್ಟು ಪ್ರಶ್ನೆಗಳು ಶೀಘ್ರದಲ್ಲೇ!", ml = "കൂടുതൽ ചോദ്യങ്ങൾ ഉടൻ!")
    fun objectLabel(meaning: String) = t("படம்: $meaning", "Picture: $meaning", hi = "चित्र: $meaning", te = "చిత్రం: $meaning", kn = "ಚಿತ್ರ: $meaning", ml = "ചിത്രം: $meaning")

    // Subjects
    fun tamil() = t("தமிழ்", "Tamil", hi = "तमिल", te = "తమిళం", kn = "ತಮಿಳು", ml = "തമിഴ്")
    fun english() = t("ஆங்கிலம்", "English", hi = "अंग्रेज़ी", te = "ఆంగ్లం", kn = "ಇಂಗ್ಲಿಷ್", ml = "ഇംഗ്ലീഷ്")
    fun maths() = t("கணிதம்", "Maths", hi = "गणित", te = "గణితం", kn = "ಗಣಿತ", ml = "ഗണിതം")
    fun evs() = t("சூழ்நிலையியல்", "EVS", hi = "पर्यावरण अध्ययन", te = "పరిసరాల విజ్ఞానం", kn = "ಪರಿಸರ ಅಧ್ಯಯನ", ml = "പരിസര പഠനം")
    fun science() = t("அறிவியல்", "Science", hi = "विज्ञान", te = "సైన్స్", kn = "ವಿಜ್ಞಾನ", ml = "ശാസ്ത്രം")
    fun social() = t("சமூக அறிவியல்", "Social Science", hi = "सामाजिक विज्ञान", te = "సాంఘిక శాస్త్రం", kn = "ಸಮಾಜ ವಿಜ್ಞಾನ", ml = "സാമൂഹ്യ ശാസ്ത്രം")
}
