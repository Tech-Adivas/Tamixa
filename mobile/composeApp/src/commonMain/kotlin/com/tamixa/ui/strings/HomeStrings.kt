package com.tamixa.ui.strings

/**
 * Home (Pastel Sky redesign) labels. Tamil and English; other app languages fall back to English until translated.
 * Follows the app language ([Strings.languageCode]).
 */
object HomeStrings {
    private fun t(ta: String, en: String, hi: String? = null, te: String? = null, kn: String? = null, ml: String? = null) =
        Strings.pick(en, ta, hi, te, kn, ml)

    fun readyForAdventure() = t("இன்றைய சாகசத்துக்கு தயாரா?", "Ready for today's adventure?", hi = "आज के रोमांच के लिए तैयार हो?", te = "ఈరోజు సాహసానికి సిద్ధమా?", kn = "ಇಂದಿನ ಸಾಹಸಕ್ಕೆ ತಯಾರಾ?", ml = "ഇന്നത്തെ സാഹസികയാത്രയ്ക്ക് തയ്യാറാണോ?")
    fun dayStreak() = t("நாள் தொடர்", "Day Streak", hi = "दिनों की लड़ी", te = "రోజుల వరుస", kn = "ದಿನಗಳ ಸರಣಿ", ml = "ദിവസ തുടർച്ച")
    fun stars() = t("நட்சத்திரங்கள்", "Stars", hi = "सितारे", te = "నక్షత్రాలు", kn = "ನಕ್ಷತ್ರಗಳು", ml = "നക്ഷത്രങ്ങൾ")
    fun thisWeek() = t("இந்த வாரம்", "This Week", hi = "इस हफ़्ते", te = "ఈ వారం", kn = "ಈ ವಾರ", ml = "ഈ ആഴ്ച")
    fun keepLearning() = t("தினமும் கற்றுக்கொள்!", "Keep learning every day!", hi = "हर दिन सीखते रहो!", te = "రోజూ నేర్చుకుంటూ ఉండు!", kn = "ಪ್ರತಿದಿನ ಕಲಿಯುತ್ತಾ ಇರು!", ml = "എല്ലാ ദിവസവും പഠിച്ചുകൊണ്ടിരിക്കൂ!")
    fun notifications() = t("அறிவிப்புகள்", "Notifications", hi = "सूचनाएँ", te = "నోటిఫికేషన్‌లు", kn = "ಅಧಿಸೂಚನೆಗಳು", ml = "അറിയിപ്പുകൾ")
    fun openProfile() = t("என் சுயவிவரம்", "My profile", hi = "मेरी प्रोफ़ाइल", te = "నా ప్రొఫైల్", kn = "ನನ್ನ ಪ್ರೊಫೈಲ್", ml = "എന്റെ പ്രൊഫൈൽ")

    // Today's Discovery carousel
    fun todaysDiscovery() = t("இன்றைய கண்டுபிடிப்பு", "Today's Discovery", hi = "आज की खोज", te = "ఈరోజు ఆవిష్కరణ", kn = "ಇಂದಿನ ಅನ್ವೇಷಣೆ", ml = "ഇന്നത്തെ കണ്ടെത്തൽ")
    fun didYouKnowTitle() = t("உனக்குத் தெரியுமா?", "Did you know?", hi = "क्या तुम जानते हो?", te = "నీకు తెలుసా?", kn = "ನಿನಗೆ ಗೊತ್ತೇ?", ml = "നിനക്കറിയാമോ?")
    fun explore() = t("பார்ப்போம்", "Explore", hi = "खोजो", te = "అన్వేషించు", kn = "ಅನ್ವೇಷಿಸು", ml = "കണ്ടെത്തൂ")
    fun createStoryTitle() = t("உன் கதையை உருவாக்கு", "Make your own story", hi = "अपनी कहानी बनाओ", te = "నీ సొంత కథ తయారు చెయ్యి", kn = "ನಿನ್ನದೇ ಕಥೆ ಮಾಡು", ml = "നിന്റെ സ്വന്തം കഥ ഉണ്ടാക്കൂ")
    fun createStoryBody() = t("உனக்கே உனக்கான ஒரு கதையை Tamixa சொல்லும்!", "Tamixa will tell a story made just for you!", hi = "Tamixa तुम्हारे लिए खास कहानी सुनाएगा!", te = "Tamixa నీ కోసమే తయారైన కథ చెబుతుంది!", kn = "Tamixa ನಿನಗಾಗಿಯೇ ಮಾಡಿದ ಕಥೆ ಹೇಳುತ್ತದೆ!", ml = "Tamixa നിനക്കായി മാത്രം ഉണ്ടാക്കിയ ഒരു കഥ പറയും!")
    fun create() = t("உருவாக்கு", "Create", hi = "बनाओ", te = "తయారు చెయ్యి", kn = "ರಚಿಸು", ml = "ഉണ്ടാക്കൂ")
    fun riddleSlideTitle() = t("இன்றைய விடுகதை", "Riddle of the Day", hi = "आज की पहेली", te = "ఈరోజు పొడుపు కథ", kn = "ಇಂದಿನ ಒಗಟು", ml = "ഇന്നത്തെ കടങ്കഥ")
    fun riddleSlideBody() = t("இன்றைய விடுகதையை உன்னால் கண்டுபிடிக்க முடியுமா?", "Can you crack today's riddle?", hi = "क्या तुम आज की पहेली सुलझा सकते हो?", te = "ఈరోజు పొడుపు కథను విప్పగలవా?", kn = "ಇಂದಿನ ಒಗಟನ್ನು ಬಿಡಿಸಬಲ್ಲೆಯಾ?", ml = "ഇന്നത്തെ കടങ്കഥയുടെ ഉത്തരം കണ്ടെത്താമോ?")
    fun play() = t("விளையாடு", "Play", hi = "खेलो", te = "ఆడు", kn = "ಆಡು", ml = "കളിക്കൂ")

    /** Kid-safe facts for the "Did you know?" slide; one per day. */
    fun factAt(index: Int): String {
        val list = listOf(
            t("ஆக்டோபஸுக்கு மூன்று இதயங்கள் உண்டு!", "Octopuses have three hearts!", hi = "ऑक्टोपस के तीन दिल होते हैं!", te = "ఆక్టోపస్‌కు మూడు గుండెలు ఉంటాయి!", kn = "ಆಕ್ಟೋಪಸ್‌ಗೆ ಮೂರು ಹೃದಯಗಳಿವೆ!", ml = "നീരാളിക്ക് മൂന്ന് ഹൃദയങ്ങളുണ്ട്!"),
            t("தேன் ஒருபோதும் கெட்டுப்போவதில்லை!", "Honey never goes bad!", hi = "शहद कभी खराब नहीं होता!", te = "తేనె ఎప్పటికీ పాడవదు!", kn = "ಜೇನುತುಪ್ಪ ಎಂದಿಗೂ ಹಾಳಾಗುವುದಿಲ್ಲ!", ml = "തേൻ ഒരിക്കലും കേടാകില്ല!"),
            t("நட்சத்திர மீனுக்கு மூளையே இல்லை!", "Starfish have no brain!", hi = "स्टारफ़िश का दिमाग नहीं होता!", te = "నక్షత్ర చేపకు మెదడు ఉండదు!", kn = "ನಕ್ಷತ್ರ ಮೀನಿಗೆ ಮೆದುಳೇ ಇಲ್ಲ!", ml = "നക്ഷത്രമത്സ്യത്തിന് തലച്ചോറില്ല!"),
            t("யானைகளால் குதிக்க முடியாது!", "Elephants can't jump!", hi = "हाथी कूद नहीं सकते!", te = "ఏనుగులు దూకలేవు!", kn = "ಆನೆಗಳು ನೆಗೆಯಲಾರವು!", ml = "ആനകൾക്ക് ചാടാൻ കഴിയില്ല!"),
            t("வண்ணத்துப்பூச்சிகள் கால்களால் சுவைக்கின்றன!", "Butterflies taste with their feet!", hi = "तितलियाँ अपने पैरों से स्वाद लेती हैं!", te = "సీతాకోకచిలుకలు కాళ్ళతో రుచి చూస్తాయి!", kn = "ಚಿಟ್ಟೆಗಳು ಕಾಲುಗಳಿಂದ ರುಚಿ ನೋಡುತ್ತವೆ!", ml = "ചിത്രശലഭങ്ങൾ കാലുകൾ കൊണ്ട് രുചി അറിയുന്നു!"),
            t("நத்தை மூன்று வருடம் தூங்கும்!", "A snail can sleep for three years!", hi = "घोंघा तीन साल तक सो सकता है!", te = "నత్త మూడు సంవత్సరాలు నిద్రపోగలదు!", kn = "ಬಸವನಹುಳು ಮೂರು ವರ್ಷ ನಿದ್ದೆ ಮಾಡಬಲ್ಲದು!", ml = "ഒരു ഒച്ചിന് മൂന്ന് വർഷം ഉറങ്ങാൻ കഴിയും!"),
            t("நம் உடலின் வலிமையான தசை நாக்கு!", "Your tongue is a super strong muscle!", hi = "तुम्हारी जीभ एक बहुत मज़बूत मांसपेशी है!", te = "నీ నాలుక చాలా బలమైన కండరం!", kn = "ನಿನ್ನ ನಾಲಿಗೆ ತುಂಬಾ ಬಲವಾದ ಸ್ನಾಯು!", ml = "നിന്റെ നാക്ക് വളരെ ശക്തിയുള്ള ഒരു പേശിയാണ്!"),
        )
        return list[((index % list.size) + list.size) % list.size]
    }

    // Thirukkural banner
    fun kuralOfTheDay() = t("இன்றைய திருக்குறள்", "Thirukkural of the Day", hi = "आज का थिरुक्कुरल", te = "ఈరోజు తిరుక్కురళ్", kn = "ಇಂದಿನ ತಿರುಕ್ಕುರಳ್", ml = "ഇന്നത്തെ തിരുക്കുറൾ")
    fun kuralNumber(n: Int) = t("குறள் $n", "Kural $n", hi = "कुरल $n", te = "కురళ్ $n", kn = "ಕುರಳ್ $n", ml = "കുറൾ $n")
    fun read() = t("படி", "Read", hi = "पढ़ो", te = "చదువు", kn = "ಓದು", ml = "വായിക്കൂ")
    fun kuralDone() = t("படித்தாயிற்று ✓", "Done ✓", hi = "हो गया ✓", te = "పూర్తయింది ✓", kn = "ಮುಗಿಯಿತು ✓", ml = "കഴിഞ്ഞു ✓")

    // Sections
    fun curiosityCorner() = t("ஆர்வ மூலை", "Curiosity Corner", hi = "जिज्ञासा कोना", te = "కుతూహల మూల", kn = "ಕುತೂಹಲದ ಮೂಲೆ", ml = "ജിജ്ഞാസ കോർണർ")
    fun seeAll() = t("அனைத்தும்", "See all", hi = "सब देखो", te = "అన్నీ చూడు", kn = "ಎಲ್ಲಾ ನೋಡು", ml = "എല്ലാം കാണൂ")
    fun exploreSection() = t("ஆராய்வோம்", "Explore", hi = "खोजो", te = "అన్వేషించు", kn = "ಅನ್ವೇಷಿಸು", ml = "കണ്ടെത്തൂ")
    fun continueYourStory() = t("கதையைத் தொடரு", "Continue Your Story", hi = "अपनी कहानी जारी रखो", te = "నీ కథ కొనసాగించు", kn = "ನಿನ್ನ ಕಥೆ ಮುಂದುವರಿಸು", ml = "നിന്റെ കഥ തുടരൂ")
    fun viewAll() = t("அனைத்தும்", "View all", hi = "सब देखो", te = "అన్నీ చూడు", kn = "ಎಲ್ಲಾ ನೋಡು", ml = "എല്ലാം കാണൂ")
    fun percentCompleted(percent: Int) = t("$percent% முடிந்தது", "$percent% completed", hi = "$percent% पूरा हुआ", te = "$percent% పూర్తయింది", kn = "$percent% ಮುಗಿದಿದೆ", ml = "$percent% പൂർത്തിയായി")
    fun skillQuest() = t("திறன் தேடல்", "Skill Quest", hi = "कौशल खोज", te = "నైపుణ్య యాత్ర", kn = "ಕೌಶಲ ಸಾಹಸ", ml = "കഴിവ് യാത്ര")
    fun allGames() = t("எல்லா விளையாட்டுகளும்", "All Games", hi = "सभी खेल", te = "అన్ని ఆటలు", kn = "ಎಲ್ಲಾ ಆಟಗಳು", ml = "എല്ലാ കളികളും")

    // Explore Categories tiles
    fun riddles() = t("விடுகதைகள்", "Riddles", hi = "पहेलियाँ", te = "పొడుపు కథలు", kn = "ಒಗಟುಗಳು", ml = "കടങ്കഥകൾ")
    fun tongueTwisters() = t("நா நெகிழ்", "Tongue Twisters", hi = "टंग ट्विस्टर", te = "నాలుక మెలికలు", kn = "ನಾಲಿಗೆ ತಿರುಗಿಸುವ ಪದಗಳು", ml = "നാക്കുളുക്കികൾ")
    fun didYouKnow() = t("தெரியுமா?", "Did You Know?", hi = "क्या तुम जानते हो?", te = "నీకు తెలుసా?", kn = "ನಿನಗೆ ಗೊತ್ತೇ?", ml = "നിനക്കറിയാമോ?")
    fun brainTeasers() = t("மூளைக்கு வேலை", "Brain Teasers", hi = "दिमागी पहेलियाँ", te = "మెదడుకు మేత", kn = "ಬುದ್ಧಿ ಕಸರತ್ತು", ml = "ബുദ്ധിക്കളികൾ")
    fun proverbs() = t("பழமொழிகள்", "Proverbs", hi = "कहावतें", te = "సామెతలు", kn = "ಗಾದೆಗಳು", ml = "പഴഞ്ചൊല്ലുകൾ")
    fun thirukkural() = t("திருக்குறள்", "Thirukkural", hi = "थिरुक्कुरल", te = "తిరుక్కురళ్", kn = "ತಿರುಕ್ಕುರಳ್", ml = "തിരുക്കുറൾ")

    // A–Z tiles
    fun series() = t("தொடர்கள்", "Series", hi = "सीरीज़", te = "సిరీస్", kn = "ಸರಣಿ", ml = "പരമ്പര")
    fun pov() = t("பார்வை", "POV", hi = "POV", te = "POV", kn = "ದೃಷ್ಟಿಕೋನ", ml = "POV")
    fun activities() = t("செயல்பாடுகள்", "Activities", hi = "गतिविधियाँ", te = "కార్యకలాపాలు", kn = "ಚಟುವಟಿಕೆಗಳು", ml = "പ്രവർത്തനങ്ങൾ")

    // Games
    fun tangram() = t("டேன்கிராம்", "Tangram", hi = "टैनग्राम", te = "టాంగ్రామ్", kn = "ಟ್ಯಾಂಗ್ರಾಮ್", ml = "ടാൻഗ്രാം")
    fun abacusSpeedMaths() = t("அபாகஸ் கணிதம்", "Abacus Speed Maths", hi = "अबेकस स्पीड मैथ्स", te = "అబాకస్ స్పీడ్ మ్యాథ్స్", kn = "ಅಬ್ಯಾಕಸ್ ವೇಗದ ಗಣಿತ", ml = "അബാക്കസ് സ്പീഡ് കണക്ക്")

    // Daily Challenge
    fun dailyChallenge() = t("தினசரி சவால்", "Daily Challenge", hi = "आज की चुनौती", te = "రోజువారీ సవాలు", kn = "ದಿನದ ಸವಾಲು", ml = "ദിവസ വെല്ലുവിളി")
    fun dailyChallengeHint() = t("இன்றைய மூளைப் புதிரைத் தீர்க்க முடியுமா?", "Can you solve today's brain puzzle?", hi = "क्या तुम आज की दिमागी पहेली सुलझा सकते हो?", te = "ఈరోజు మెదడు పజిల్‌ను పరిష్కరించగలవా?", kn = "ಇಂದಿನ ಬುದ್ಧಿ ಒಗಟನ್ನು ಬಿಡಿಸಬಲ್ಲೆಯಾ?", ml = "ഇന്നത്തെ ബുദ്ധിപ്രശ്നം പരിഹരിക്കാമോ?")
    fun starsReward(stars: Int) = t("$stars நட்சத்திரங்கள்", "$stars Stars", hi = "$stars सितारे", te = "$stars నక్షత్రాలు", kn = "$stars ನಕ್ಷತ್ರಗಳು", ml = "$stars നക്ഷത്രങ്ങൾ")
    fun startChallenge() = t("தொடங்கு", "Start Challenge", hi = "चुनौती शुरू करो", te = "సవాలు ప్రారంభించు", kn = "ಸವಾಲು ಶುರುಮಾಡು", ml = "വെല്ലുവിളി തുടങ്ങൂ")
}
