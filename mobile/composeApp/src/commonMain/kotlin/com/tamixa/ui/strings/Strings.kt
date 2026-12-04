package com.tamixa.ui.strings

import com.tamixa.ui.safety.CrisisHelpline
import com.tamixa.ui.safety.CrisisHelplineSection

object Strings {
    /** App languages offered in Settings. Every UI string is translated into each of these. */
    val supportedLanguages = listOf("en", "ta", "hi", "te", "kn", "ml")

    // Snapshot state: every composable that reads any string recomposes when the language changes in Settings,
    // so the whole app switches at once (not only screens opened afterwards).
    private val language = androidx.compose.runtime.mutableStateOf(com.tamixa.util.TamixaConstants.DEFAULT_LANGUAGE)

    val languageCode: String get() = language.value

    fun setLanguage(code: String) {
        // "ka" was used by older builds for Kannada; Settings stores "kn".
        val normalized = code.lowercase().let { if (it == "ka") "kn" else it }
        language.value = normalized.takeIf { it in supportedLanguages } ?: com.tamixa.util.TamixaConstants.DEFAULT_LANGUAGE
    }

    /** Text for the app language; English when a translation is missing. */
    fun pick(en: String, ta: String? = null, hi: String? = null, te: String? = null, kn: String? = null, ml: String? = null): String =
        when (languageCode) {
            "ta" -> ta
            "hi" -> hi
            "te" -> te
            "kn" -> kn
            "ml" -> ml
            else -> null
        } ?: en

    fun appName(): String = "Tamixa"

    fun appTagline(): String = when (languageCode) {
        "ta" -> "கேள் · கற்றுக் கொள் · ஒளிர்"
        "hi" -> "सुनें · सीखें · चमकें"
        "te" -> "విను · నేర్చుకో · మెరువు"
        "kn" -> "ಕೇಳು · ಕಲಿ · ಮಿಂಚು"
        "ml" -> "കേൾക്കൂ · പഠിക്കൂ · തിളങ്ങൂ"
        else -> "Listen · Learn · Shine"
    }

    fun bedtimeReminderSubline(): String = when (languageCode) {
        "ta" -> "இன்று இரவு கதை கேட்க உங்களுக்கு நினைவூட்டுவோம்."
        "hi" -> "आज रात कहानी सुनने की याद दिलाएंगे।"
        "te" -> "ఈ రాత్రి ఒక కథ వినమని మీకు గుర్తు చేస్తాం."
        "kn" -> "ಇಂದು ರಾತ್ರಿ ಕಥೆ ಕೇಳಲು ನಾವು ನಿಮಗೆ ನೆನಪಿಸುತ್ತೇವೆ."
        "ml" -> "ഇന്ന് രാത്രി ഒരു കഥ കേൾക്കാൻ ഞങ്ങൾ ഓർമ്മിപ്പിക്കാം."
        else -> "We'll remind you to listen to a story tonight."
    }

    fun login(): String = when (languageCode) {
        "ta" -> "உள் நுழை"
        "hi" -> "लॉग इन"
        "te" -> "లాగిన్"
        "kn" -> "ಲಾಗಿನ್"
        "ml" -> "ലോഗിൻ"
        else -> "Login"
    }

    fun register(): String = when (languageCode) {
        "ta" -> "பதிவு"
        "hi" -> "पंजीकरण"
        "te" -> "నమోదు చేసుకోండి"
        "kn" -> "ನೋಂದಣಿ"
        "ml" -> "രജിസ്റ്റർ ചെയ്യുക"
        else -> "Register"
    }

    /** Login screen: alternative path when the user prefers email + password. */
    fun registerWithEmail(): String = when (languageCode) {
        "ta" -> "மின்னஞ்சலுடன் பதிவு செய்யவும்"
        "hi" -> "ईमेल से पंजीकरण करें"
        "te" -> "ఈమెయిల్‌తో నమోదు చేసుకోండి"
        "kn" -> "ಇಮೇಲ್ ಮೂಲಕ ನೋಂದಣಿ"
        "ml" -> "ഇമെയിൽ ഉപയോഗിച്ച് രജിസ്റ്റർ ചെയ്യുക"
        else -> "Register with email"
    }

    fun storyQuiz(): String = when (languageCode) {
        "ta" -> "கதை வினாடி வினா"
        "hi" -> "कहानी क्विज़"
        "te" -> "కథ క్విజ్"
        "kn" -> "ಕಥೆಯ ರಸಪ್ರಶ್ನೆ"
        "ml" -> "കഥ ക്വിസ്"
        else -> "Story quiz"
    }

    fun storyQuizNeedsChildProfile(): String = when (languageCode) {
        "ta" -> "வினாடி வினாவுக்கு குழந்தை சுயவிவரம் தேவை. இந்தக் கதையில் குழந்தை இணைக்கப்படவில்லை."
        "hi" -> "क्विज़ के लिए बच्चे की प्रोफ़ाइल चाहिए. इस कहानी में बच्चा लिंक नहीं है."
        "te" -> "క్విజ్ కోసం పిల్లల ప్రొఫైల్ అవసరం. ఈ కథ ఏ పిల్లలతోనూ అనుసంధానించబడలేదు."
        "kn" -> "ರಸಪ್ರಶ್ನೆಗೆ ಮಗುವಿನ ಪ್ರೊಫೈಲ್ ಬೇಕು. ಈ ಕಥೆ ಯಾವುದೇ ಮಗುವಿಗೆ ಜೋಡಿಸಲಾಗಿಲ್ಲ."
        "ml" -> "ക്വിസിന് ഒരു കുട്ടിയുടെ പ്രൊഫൈൽ ആവശ്യമാണ്. ഈ കഥ ഒരു കുട്ടിയുമായും ബന്ധിപ്പിച്ചിട്ടില്ല."
        else -> "A child profile is needed for the quiz. This story is not linked to a child."
    }

    fun storyQuizNoQuizAvailable(): String = when (languageCode) {
        "ta" -> "இந்தக் கதைக்கு இன்னும் வினாடி வினா இல்லை."
        "hi" -> "इस कहानी के लिए अभी कोई क्विज़ नहीं है."
        "te" -> "ఈ కథకు ఇంకా క్విజ్ అందుబాటులో లేదు."
        "kn" -> "ಈ ಕಥೆಗೆ ಇನ್ನೂ ರಸಪ್ರಶ್ನೆ ಇಲ್ಲ."
        "ml" -> "ഈ കഥയ്ക്ക് ഇതുവരെ ക്വിസ് ലഭ്യമല്ല."
        else -> "No quiz is available for this story yet."
    }

    fun storyQuizYourAnswerPlaceholder(): String = when (languageCode) {
        "ta" -> "உங்கள் பதில்"
        "hi" -> "आपका उत्तर"
        "te" -> "నీ జవాబు"
        "kn" -> "ನಿನ್ನ ಉತ್ತರ"
        "ml" -> "നിന്റെ ഉത്തരം"
        else -> "Your answer"
    }

    fun storyQuizQuestionCount(count: Int): String = when (languageCode) {
        "ta" -> if (count == 1) "1 கேள்வி" else "$count கேள்விகள்"
        "hi" -> if (count == 1) "1 प्रश्न" else "$count प्रश्न"
        "te" -> if (count == 1) "1 ప్రశ్న" else "$count ప్రశ్నలు"
        "kn" -> if (count == 1) "1 ಪ್ರಶ್ನೆ" else "$count ಪ್ರಶ್ನೆಗಳು"
        "ml" -> if (count == 1) "1 ചോദ്യം" else "$count ചോദ്യങ്ങൾ"
        else -> if (count == 1) "1 question" else "$count questions"
    }

    fun storyQuizSubmit(): String = when (languageCode) {
        "ta" -> "சமர்ப்பி"
        "hi" -> "सबमिट करें"
        "te" -> "క్విజ్ సమర్పించు"
        "kn" -> "ರಸಪ್ರಶ್ನೆ ಸಲ್ಲಿಸು"
        "ml" -> "ക്വിസ് സമർപ്പിക്കൂ"
        else -> "Submit quiz"
    }

    fun storyQuizDone(): String = when (languageCode) {
        "ta" -> "முடிந்தது"
        "hi" -> "हो गया"
        "te" -> "పూర్తయింది"
        "kn" -> "ಮುಗಿಯಿತು"
        "ml" -> "കഴിഞ്ഞു"
        else -> "Done"
    }

    fun storyQuizScoreLine(score: Int, max: Int): String = when (languageCode) {
        "ta" -> "$score / $max சரியானவை"
        "hi" -> "$score / $max सही"
        "te" -> "$max లో $score సరైనవి"
        "kn" -> "$score / $max ಸರಿ"
        "ml" -> "$max ൽ $score ശരി"
        else -> "$score / $max correct"
    }

    fun myClassrooms(): String = when (languageCode) {
        "ta" -> "எனது வகுப்பறைகள்"
        "hi" -> "मेरी कक्षाएँ"
        "te" -> "నా తరగతులు"
        "kn" -> "ನನ್ನ ತರಗತಿಗಳು"
        "ml" -> "എന്റെ ക്ലാസ് മുറികൾ"
        else -> "My classrooms"
    }

    fun classroomJoinCardTitle(): String = when (languageCode) {
        "ta" -> "வகுப்பறையில் சேரவும்"
        "hi" -> "कक्षा में शामिल हों"
        "te" -> "తరగతిలో చేరు"
        "kn" -> "ತರಗತಿಗೆ ಸೇರು"
        "ml" -> "ഒരു ക്ലാസ് മുറിയിൽ ചേരൂ"
        else -> "Join a classroom"
    }

    fun classroomCodeLabel(): String = when (languageCode) {
        "ta" -> "வகுப்பு குறியீடு"
        "hi" -> "कक्षा कोड"
        "te" -> "తరగతి కోడ్"
        "kn" -> "ತರಗತಿ ಕೋಡ್"
        "ml" -> "ക്ലാസ് മുറി കോഡ്"
        else -> "Classroom code"
    }

    fun classroomCodePlaceholder(): String = when (languageCode) {
        "ta" -> "எ.கா. ABC123"
        "hi" -> "जैसे ABC123"
        "te" -> "ఉదా. ABC123"
        "kn" -> "ಉದಾ. ABC123"
        "ml" -> "ഉദാ. ABC123"
        else -> "e.g. ABC123"
    }

    fun classroomJoinButton(): String = when (languageCode) {
        "ta" -> "சேர்"
        "hi" -> "जोड़ें"
        "te" -> "చేరు"
        "kn" -> "ಸೇರು"
        "ml" -> "ചേരൂ"
        else -> "Join"
    }

    fun classroomsEmptyMessage(): String = when (languageCode) {
        "ta" -> "இன்னும் வகுப்பறைகள் இல்லை. ஆசிரியரிடம் குறியீட்டைக் கேளுங்கள்!"
        "hi" -> "अभी कोई कक्षा नहीं। अपने शिक्षक से कोड माँगें!"
        "te" -> "ఇంకా తరగతులు లేవు. మీ టీచర్‌ను కోడ్ అడుగు!"
        "kn" -> "ಇನ್ನೂ ತರಗತಿಗಳಿಲ್ಲ. ನಿನ್ನ ಶಿಕ್ಷಕರಿಂದ ಕೋಡ್ ಕೇಳು!"
        "ml" -> "ഇതുവരെ ക്ലാസ് മുറികളൊന്നുമില്ല. നിന്റെ ടീച്ചറോട് ഒരു കോഡ് ചോദിക്കൂ!"
        else -> "No classrooms yet. Ask your teacher for a code!"
    }

    fun classroomCodeDisplay(code: String): String = when (languageCode) {
        "ta" -> "குறியீடு: $code"
        "hi" -> "कोड: $code"
        "te" -> "కోడ్: $code"
        "kn" -> "ಕೋಡ್: $code"
        "ml" -> "കോഡ്: $code"
        else -> "Code: $code"
    }

    fun classroomGradeLabel(grade: String): String = when (languageCode) {
        "ta" -> "வகுப்பு $grade"
        "hi" -> "कक्षा $grade"
        "te" -> "$grade వ తరగతి"
        "kn" -> "ತರಗತಿ $grade"
        "ml" -> "ക്ലാസ് $grade"
        else -> "Grade $grade"
    }

    fun dashboardDailySparkAtIndex(dayBucket: Int): String {
        val tips = dashboardDailySparkTips()
        if (tips.isEmpty()) return ""
        val n = tips.size
        val idx = ((dayBucket % n) + n) % n
        return tips[idx]
    }

    private fun dashboardDailySparkTips(): List<String> = when (languageCode) {
        "ta" -> listOf(
            "இன்றிரவு ஒரு புதிய குரலில் கேட்க முயலுங்கள் — சிறு மாற்றம் பெரிய நினைவுகள்.",
            "கதைக்குப் பிறகு: உங்களுக்குப் பிடித்த கதாபாத்திரம் யார் எனக் கேளுங்கள்.",
            "நாளைய கதையை யார் தேர்வு செய்வது — நீங்கள், குழந்தை, அல்லது ஆச்சரியம்?",
            "பிளே பட்டனை அழுத்தும் முன் தலைப்பை உரக்கப் படியுங்கள் — உங்களின் ஆர்வம் இங்கே தொடங்குகிறது.",
            "கதாநாயகனின் பெயரை ஒன்றாக மெதுவாகச் சொல்லுங்கள் — நண்பர்கள் போல் உணர்வார்கள்.",
            "தொடங்குவதற்கு இரண்டு நிமிடங்கள் முன் விளக்குகளை மங்கலாக்குங்கள் — இது அமைதி நேரம் என்று மூளைக்குத் தெரியும்.",
        )
        "hi" -> listOf(
            "आज रात नई आवाज़ में सुनने की कोशिश करें — छोटे बदलाव, बड़ी यादें।",
            "कहानी के बाद पूछें: आपको कौन सा पात्र सबसे अच्छा लगा?",
            "कल की कहानी कौन चुनेगा — आप, बच्चा, या सरप्राइज़?",
            "प्ले दबाने से पहले शीर्षक ज़ोर से पढ़ें — जिज्ञासा यहीं शुरू होती है।",
            "नायक का नाम साथ में धीरे से बोलें — पात्र दोस्त जैसे लगेंगे।",
            "शुरू करने से दो मिनट पहले लाइट कम करें — दिमाग को पता चले कि यह आराम का समय है।",
        )
        "te" -> listOf(
            "ఈ రాత్రి కొత్త గొంతులో ఒక కథ ప్రయత్నించండి — చిన్న అలవాట్లు పెద్ద జ్ఞాపకాలు అవుతాయి.",
            "విన్న తర్వాత, ఏ పాత్రను భోజనానికి పిలుస్తారని అడగండి.",
            "రేపటి కథను వంతులవారీగా ఎంచుకోండి: తల్లిదండ్రులు, పిల్లలు, లేదా ఆశ్చర్యకర ఎంపిక.",
            "ప్లే నొక్కే ముందు శీర్షికను పైకి చదవండి — కుతూహలం అక్కడే మొదలవుతుంది.",
            "హీరో పేరును కలిసి మెల్లగా చెప్పండి — పాత్రలు స్నేహితుల్లా అనిపిస్తాయి.",
            "రెండు నిమిషాలు ముందే లైట్లు తగ్గించండి — ఇది హాయిగా ఉండే సమయమని మెదడు నేర్చుకుంటుంది.",
        )
        "kn" -> listOf(
            "ಇಂದು ರಾತ್ರಿ ಹೊಸ ಧ್ವನಿಯಲ್ಲಿ ಕಥೆ ಕೇಳಿ — ಪುಟ್ಟ ಅಭ್ಯಾಸಗಳು ದೊಡ್ಡ ನೆನಪುಗಳನ್ನು ಕಟ್ಟುತ್ತವೆ.",
            "ಕೇಳಿದ ನಂತರ, ಯಾವ ಪಾತ್ರವನ್ನು ಊಟಕ್ಕೆ ಕರೆಯುತ್ತಾರೆ ಎಂದು ಮಗುವನ್ನು ಕೇಳಿ.",
            "ನಾಳಿನ ಕಥೆಯನ್ನು ಸರದಿಯಲ್ಲಿ ಆರಿಸಿ: ಪೋಷಕರು, ಮಗು ಅಥವಾ ಅಚ್ಚರಿಯ ಆಯ್ಕೆ.",
            "ಪ್ಲೇ ಒತ್ತುವ ಮೊದಲು ಶೀರ್ಷಿಕೆಯನ್ನು ಜೋರಾಗಿ ಓದಿ — ಕುತೂಹಲ ಅಲ್ಲಿಂದಲೇ ಶುರು.",
            "ನಾಯಕನ ಹೆಸರನ್ನು ಜೊತೆಯಾಗಿ ಮೆಲ್ಲಗೆ ಹೇಳಿ — ಪಾತ್ರಗಳು ಗೆಳೆಯರಂತೆ ಅನಿಸುತ್ತವೆ.",
            "ಎರಡು ನಿಮಿಷ ಮುಂಚೆಯೇ ದೀಪ ಮಂದ ಮಾಡಿ — ಇದು ಬೆಚ್ಚಗಿನ ಸಮಯ ಎಂದು ಮಿದುಳು ಕಲಿಯುತ್ತದೆ.",
        )
        "ml" -> listOf(
            "ഇന്ന് രാത്രി ഒരു പുതിയ ശബ്ദത്തിൽ കഥ പരീക്ഷിക്കൂ — ചെറിയ ശീലങ്ങൾ വലിയ ഓർമ്മകളാകും.",
            "കേട്ടതിനുശേഷം, ഏത് കഥാപാത്രത്തെ അത്താഴത്തിന് ക്ഷണിക്കുമെന്ന് ചോദിക്കൂ.",
            "നാളത്തെ കഥ മാറിമാറി തിരഞ്ഞെടുക്കൂ: രക്ഷിതാവ്, കുട്ടി, അല്ലെങ്കിൽ ഒരു സർപ്രൈസ്.",
            "പ്ലേ അമർത്തുന്നതിന് മുമ്പ് തലക്കെട്ട് ഉറക്കെ വായിക്കൂ — ജിജ്ഞാസ അവിടെ തുടങ്ങുന്നു.",
            "നായകന്റെ പേര് ഒരുമിച്ച് മെല്ലെ പറയൂ — കഥാപാത്രങ്ങൾ കൂട്ടുകാരെപ്പോലെ തോന്നും.",
            "രണ്ട് മിനിറ്റ് നേരത്തേ വെളിച്ചം കുറയ്ക്കൂ — ഇത് സുഖമുള്ള ഉറക്കസമയമാണെന്ന് മനസ്സ് പഠിക്കും.",
        )
        else -> listOf(
            "Tonight, try a story in a new voice — tiny rituals make big memories.",
            "After listening, ask which character they’d invite to dinner.",
            "Take turns picking tomorrow’s tale: parent, child, or surprise pick.",
            "Read the title out loud before you press play — curiosity starts there.",
            "Say the hero’s name together softly — characters feel like friends.",
            "Dim the lights two minutes early — brains learn it’s cozy time.",
        )
    }

    fun readingStreakTitle(): String = when (languageCode) {
        "ta" -> "படிப்புத் தொடர்"
        "hi" -> "पढ़ने की लकीर"
        "te" -> "చదువు వరుస"
        "kn" -> "ಓದುವ ಸರಣಿ"
        "ml" -> "വായനാ തുടർച്ച"
        else -> "Reading streak"
    }

    fun profileLearningProgressSection(): String = when (languageCode) {
        "ta" -> "கற்றல் மற்றும் முன்னேற்றம்"
        "hi" -> "सीखने और प्रगति"
        "te" -> "నేర్చుకోవడం & పురోగతి"
        "kn" -> "ಕಲಿಕೆ ಮತ್ತು ಪ್ರಗತಿ"
        "ml" -> "പഠനവും പുരോഗതിയും"
        else -> "Learning & progress"
    }

    fun streakLengthSubtitle(days: Int): String = when (languageCode) {
        "ta" -> if (days == 1) "நாள் தொடர்" else "நாட்கள் தொடர்"
        "hi" -> if (days == 1) "दिन की लकीर" else "दिनों की लकीर"
        "te" -> if (days == 1) "రోజు వరుస" else "రోజుల వరుస"
        "kn" -> if (days == 1) "ದಿನದ ಸರಣಿ" else "ದಿನಗಳ ಸರಣಿ"
        "ml" -> if (days == 1) "ദിവസ തുടർച്ച" else "ദിവസ തുടർച്ച"
        else -> if (days == 1) "day streak" else "days streak"
    }

    fun streakStatusActive(): String = when (languageCode) {
        "ta" -> "🔥 செயலில்"
        "hi" -> "🔥 सक्रिय"
        "te" -> "🔥 చురుకుగా"
        "kn" -> "🔥 ಸಕ್ರಿಯ"
        "ml" -> "🔥 സജീവം"
        else -> "🔥 Active"
    }

    fun streakBestLabel(): String = when (languageCode) {
        "ta" -> "சிறந்த தொடர்"
        "hi" -> "सबसे लंबी लकीर"
        "te" -> "అత్యుత్తమ వరుస"
        "kn" -> "ಅತ್ಯುತ್ತಮ ಸರಣಿ"
        "ml" -> "ഏറ്റവും മികച്ച തുടർച്ച"
        else -> "Best streak"
    }

    fun streakBestDays(count: Int): String = when (languageCode) {
        "ta" -> "$count நாட்கள்"
        "hi" -> "$count दिन"
        "te" -> if (count == 1) "1 రోజు" else "$count రోజులు"
        "kn" -> if (count == 1) "1 ದಿನ" else "$count ದಿನಗಳು"
        "ml" -> if (count == 1) "1 ദിവസം" else "$count ദിവസം"
        else -> if (count == 1) "1 day" else "$count days"
    }

    fun streakLastReadLabel(): String = when (languageCode) {
        "ta" -> "கடைசியாகக் கேட்டது"
        "hi" -> "आख़िरी बार सुना"
        "te" -> "చివరిగా విన్నది"
        "kn" -> "ಕೊನೆಯದಾಗಿ ಕೇಳಿದ್ದು"
        "ml" -> "അവസാനം കേട്ടത്"
        else -> "Last listened"
    }

    fun streakNoDataYet(): String = when (languageCode) {
        "ta" -> "இன்னும் தொடர் தரவு இல்லை. கதை கேட்டுத் தொடங்குங்கள்!"
        "hi" -> "अभी कोई स्ट्रीक डेटा नहीं। सुनना शुरू करें!"
        "te" -> "ఇంకా వరుస వివరాలు లేవు. వినడం మొదలుపెట్టి వరుస పెంచుకో!"
        "kn" -> "ಇನ್ನೂ ಸರಣಿ ಮಾಹಿತಿ ಇಲ್ಲ. ಸರಣಿ ಕಟ್ಟಲು ಕೇಳಲು ಶುರುಮಾಡಿ!"
        "ml" -> "ഇതുവരെ തുടർച്ച വിവരങ്ങളില്ല. ഒരെണ്ണം ഉണ്ടാക്കാൻ കേട്ടുതുടങ്ങൂ!"
        else -> "No streak data yet. Start listening to build one!"
    }

    fun readingLevelTitle(): String = when (languageCode) {
        "ta" -> "படிப்பு நிலை"
        "hi" -> "पढ़ने का स्तर"
        "te" -> "చదువు స్థాయి"
        "kn" -> "ಓದುವ ಮಟ್ಟ"
        "ml" -> "വായനാ നില"
        else -> "Reading level"
    }

    fun readingLevelNumber(level: Int): String = when (languageCode) {
        "ta" -> "நிலை $level"
        "hi" -> "स्तर $level"
        "te" -> "స్థాయి $level"
        "kn" -> "ಮಟ್ಟ $level"
        "ml" -> "നില $level"
        else -> "Level $level"
    }

    fun readingLevelOutOf(max: Int): String = when (languageCode) {
        "ta" -> "$max இல்"
        "hi" -> "$max में से"
        "te" -> "$max లో"
        "kn" -> "$max ರಲ್ಲಿ"
        "ml" -> "$max ൽ"
        else -> "out of $max"
    }

    fun readingLevelLastUpdated(): String = when (languageCode) {
        "ta" -> "கடைசி புதுப்பிப்பு"
        "hi" -> "आख़री अपडेट"
        "te" -> "చివరిగా నవీకరించబడింది"
        "kn" -> "ಕೊನೆಯ ಬಾರಿ ನವೀಕರಿಸಿದ್ದು"
        "ml" -> "അവസാനം പുതുക്കിയത്"
        else -> "Last updated"
    }

    fun readingLevelNoDataYet(): String = when (languageCode) {
        "ta" -> "இன்னும் படிப்பு நிலை தரவு இல்லை."
        "hi" -> "अभी पढ़ने के स्तर का डेटा नहीं है।"
        "te" -> "ఇంకా చదువు స్థాయి వివరాలు లేవు."
        "kn" -> "ಇನ್ನೂ ಓದುವ ಮಟ್ಟದ ಮಾಹಿತಿ ಇಲ್ಲ."
        "ml" -> "ഇതുവരെ വായനാ നില വിവരങ്ങളില്ല."
        else -> "No reading level data yet."
    }

    fun vocabularyTitle(): String = when (languageCode) {
        "ta" -> "சொற்களஞ்சியம்"
        "hi" -> "शब्दावली"
        "te" -> "పదజాలం"
        "kn" -> "ಪದಸಂಪತ್ತು"
        "ml" -> "പദസമ്പത്ത്"
        else -> "Vocabulary"
    }

    fun vocabularyProgress(): String = when (languageCode) {
        "ta" -> "முன்னேற்றம்"
        "hi" -> "प्रगति"
        "te" -> "పురోగతి"
        "kn" -> "ಪ್ರಗತಿ"
        "ml" -> "പുരോഗതി"
        else -> "Progress"
    }

    fun vocabularyWordsLearned(count: Int): String = when (languageCode) {
        "ta" -> "$count கற்றுக்கொண்டவை"
        "hi" -> "$count सीखे"
        "te" -> "$count నేర్చుకున్నవి"
        "kn" -> "$count ಕಲಿತಿದೆ"
        "ml" -> "$count പഠിച്ചു"
        else -> "$count learned"
    }

    fun vocabularyWordsMastered(count: Int): String = when (languageCode) {
        "ta" -> "$count தேர்ச்சி"
        "hi" -> "$count में निपुण"
        "te" -> "$count బాగా వచ్చినవి"
        "kn" -> "$count ಚೆನ್ನಾಗಿ ಬರುತ್ತದೆ"
        "ml" -> "$count നന്നായി അറിയാം"
        else -> "$count mastered"
    }

    fun vocabularyMyWords(): String = when (languageCode) {
        "ta" -> "என் சொற்கள்"
        "hi" -> "मेरे शब्द"
        "te" -> "నా పదాలు"
        "kn" -> "ನನ್ನ ಪದಗಳು"
        "ml" -> "എന്റെ വാക്കുകൾ"
        else -> "My words"
    }

    fun vocabularySuggestedWords(): String = when (languageCode) {
        "ta" -> "பரிந்துரை சொற்கள்"
        "hi" -> "सुझाए गए शब्द"
        "te" -> "సూచించిన పదాలు"
        "kn" -> "ಸೂಚಿಸಿದ ಪದಗಳು"
        "ml" -> "നിർദ്ദേശിച്ച വാക്കുകൾ"
        else -> "Suggested words"
    }

    fun vocabularyLearnAction(): String = when (languageCode) {
        "ta" -> "கற்க"
        "hi" -> "सीखें"
        "te" -> "నేర్చుకో"
        "kn" -> "ಕಲಿ"
        "ml" -> "പഠിക്കൂ"
        else -> "Learn"
    }

    fun vocabularyMasteryLabel(level: Int): String = when (languageCode) {
        "ta" -> when (level) {
            3 -> "நிபுணர்"
            2 -> "தேர்ச்சி"
            1 -> "பழக்கம்"
            else -> "கற்றல்"
        }
        "hi" -> when (level) {
            3 -> "विशेषज्ञ"
            2 -> "निपुण"
            1 -> "परिचित"
            else -> "सीख रहे"
        }
        "te" -> when (level) {
            3 -> "నిపుణుడు"
            2 -> "బాగా వచ్చు"
            1 -> "పరిచయం ఉంది"
            else -> "నేర్చుకుంటున్నాను"
        }
        "kn" -> when (level) {
            3 -> "ಪರಿಣತ"
            2 -> "ಪ್ರವೀಣ"
            1 -> "ಪರಿಚಿತ"
            else -> "ಕಲಿಯುತ್ತಿದೆ"
        }
        "ml" -> when (level) {
            3 -> "വിദഗ്ധൻ"
            2 -> "നല്ല പരിചയം"
            1 -> "പരിചിതം"
            else -> "പഠിക്കുന്നു"
        }
        else -> when (level) {
            3 -> "Expert"
            2 -> "Proficient"
            1 -> "Familiar"
            else -> "Learning"
        }
    }

    fun email(): String = when (languageCode) {
        "ta" -> "மின்னஞ்சல்"
        "hi" -> "ईमेल"
        "te" -> "ఈమెయిల్"
        "kn" -> "ಇಮೇಲ್"
        "ml" -> "ഇമെയിൽ"
        else -> "Email"
    }

    fun password(): String = when (languageCode) {
        "ta" -> "கடவுச்சொல்"
        "hi" -> "पासवर्ड"
        "te" -> "పాస్‌వర్డ్"
        "kn" -> "ಪಾಸ್‌ವರ್ಡ್"
        "ml" -> "പാസ്‌വേഡ്"
        else -> "Password"
    }

    fun children(): String = when (languageCode) {
        "ta" -> "குழந்தைகள்"
        "hi" -> "बच्चे"
        "te" -> "పిల్లలు"
        "kn" -> "ಮಕ್ಕಳು"
        "ml" -> "കുട്ടികൾ"
        else -> "Children"
    }

    fun addChild(): String = when (languageCode) {
        "ta" -> "குழந்தையைச் சேர்"
        "hi" -> "बच्चा जोड़ें"
        "te" -> "పిల్లలను జోడించండి"
        "kn" -> "ಮಗುವನ್ನು ಸೇರಿಸಿ"
        "ml" -> "കുട്ടിയെ ചേർക്കുക"
        else -> "Add Child"
    }

    fun name(): String = when (languageCode) {
        "ta" -> "பெயர்"
        "hi" -> "नाम"
        "te" -> "పేరు"
        "kn" -> "ಹೆಸರು"
        "ml" -> "പേര്"
        else -> "Name"
    }

    fun dateOfBirth(): String = when (languageCode) {
        "ta" -> "பிறந்த தேதி"
        "hi" -> "जन्म तिथि"
        "te" -> "పుట్టిన తేదీ"
        "kn" -> "ಹುಟ್ಟಿದ ದಿನಾಂಕ"
        "ml" -> "ജനനത്തീയതി"
        else -> "Date of Birth"
    }

    fun languagePreference(): String = when (languageCode) {
        "ta" -> "மொழி விருப்பம்"
        "hi" -> "भाषा पसंद"
        "te" -> "భాష ప్రాధాన్యత"
        "kn" -> "ಭಾಷೆಯ ಆಯ್ಕೆ"
        "ml" -> "ഭാഷാ മുൻഗണന"
        else -> "Language Preference"
    }

    fun stories(): String = when (languageCode) {
        "ta" -> "கதைகள்"
        "hi" -> "कहानियाँ"
        "te" -> "కథలు"
        "kn" -> "ಕಥೆಗಳು"
        "ml" -> "കഥകൾ"
        else -> "Stories"
    }

    fun generateStory(): String = when (languageCode) {
        "ta" -> "கதையை உருவாக்கு"
        "hi" -> "कहानी बनाएं"
        "te" -> "కథ తయారు చేయండి"
        "kn" -> "ಕಥೆ ರಚಿಸಿ"
        "ml" -> "കഥ ഉണ്ടാക്കുക"
        else -> "Generate Story"
    }

    /** Home "Generate Story" card: what tapping it does. */
    fun generateStoryHint(): String = when (languageCode) {
        "ta" -> "ஒரு சிறிய யோசனை சொல்லுங்கள் — AI உங்கள் குழந்தைக்கான ஆடியோ கதையை உருவாக்கும்"
        "hi" -> "एक छोटा-सा विचार बताएं — AI आपके बच्चे के लिए ऑडियो कहानी बनाएगा"
        "te" -> "ఒక చిన్న ఆలోచన చెప్పండి — AI మీ పిల్లల కోసం ఆడియో కథ తయారు చేస్తుంది"
        "kn" -> "ಒಂದು ಪುಟ್ಟ ಉಪಾಯ ಹಂಚಿಕೊಳ್ಳಿ — AI ನಿಮ್ಮ ಮಗುವಿಗಾಗಿ ಧ್ವನಿ ಕಥೆ ರಚಿಸುತ್ತದೆ"
        "ml" -> "ഒരു ചെറിയ ആശയം പങ്കിടൂ — AI നിങ്ങളുടെ കുട്ടിക്കായി ഒരു ഓഡിയോ കഥ ഉണ്ടാക്കും"
        else -> "Share a short idea — AI creates an audio story for your child"
    }

    fun theme(): String = when (languageCode) {
        "ta" -> "தீம்"
        "hi" -> "थीम"
        "te" -> "అంశం"
        "kn" -> "ವಿಷಯ"
        "ml" -> "വിഷയം"
        else -> "Theme"
    }

    fun emotionMode(): String = when (languageCode) {
        "ta" -> "நிலை"
        "hi" -> "मोड"
        "te" -> "విధానం"
        "kn" -> "ವಿಧಾನ"
        "ml" -> "മോഡ്"
        else -> "Mode"
    }

    fun parentInstructions(): String = when (languageCode) {
        "ta" -> "பெற்றோரின் விருப்பம்"
        "hi" -> "अभिभावक निर्देश (वैकल्पिक)"
        "te" -> "తల్లిదండ్రుల సూచనలు (ఐచ్ఛికం)"
        "kn" -> "ಪೋಷಕರ ಸೂಚನೆಗಳು (ಐಚ್ಛಿಕ)"
        "ml" -> "രക്ഷിതാവിന്റെ നിർദ്ദേശങ്ങൾ (ഐച്ഛികം)"
        else -> "Parent instructions (optional)"
    }

    fun interests(): String = when (languageCode) {
        "ta" -> "விருப்பங்கள்"
        "hi" -> "रुचियाँ"
        "te" -> "ఆసక్తులు"
        "kn" -> "ಆಸಕ್ತಿಗಳು"
        "ml" -> "താൽപ്പര്യങ്ങൾ"
        else -> "Interests"
    }

    fun childName(): String = when (languageCode) {
        "ta" -> "குழந்தையின் பெயர்"
        "hi" -> "बच्चे का नाम"
        "te" -> "పిల్లల పేరు"
        "kn" -> "ಮಗುವಿನ ಹೆಸರು"
        "ml" -> "കുട്ടിയുടെ പേര്"
        else -> "Child Name"
    }

    fun age(): String = when (languageCode) {
        "ta" -> "வயது"
        "hi" -> "उम्र"
        "te" -> "వయసు"
        "kn" -> "ವಯಸ್ಸು"
        "ml" -> "പ്രായം"
        else -> "Age"
    }

    fun language(): String = when (languageCode) {
        "ta" -> "மொழி"
        "hi" -> "भाषा"
        "te" -> "భాష"
        "kn" -> "ಭಾಷೆ"
        "ml" -> "ഭാഷ"
        else -> "Language"
    }

    fun voiceUpload(): String = when (languageCode) {
        "ta" -> "சொந்தக்குரல் பதிவேற்றம்"
        "hi" -> "आवाज़ अपलोड"
        "te" -> "గొంతు అప్‌లోడ్"
        "kn" -> "ಧ್ವನಿ ಅಪ್‌ಲೋಡ್"
        "ml" -> "ശബ്ദം അപ്‌ലോഡ് ചെയ്യുക"
        else -> "Voice Upload"
    }

    fun subscription(): String = when (languageCode) {
        "ta" -> "சந்தா"
        "hi" -> "सदस्यता"
        "te" -> "సబ్‌స్క్రిప్షన్"
        "kn" -> "ಚಂದಾದಾರಿಕೆ"
        "ml" -> "സബ്സ്ക്രിപ്ഷൻ"
        else -> "Subscription"
    }

    fun settings(): String = when (languageCode) {
        "ta" -> "அமைப்புகள்"
        "hi" -> "सेटिंग्स"
        "te" -> "సెట్టింగ్‌లు"
        "kn" -> "ಸೆಟ್ಟಿಂಗ್‌ಗಳು"
        "ml" -> "ക്രമീകരണങ്ങൾ"
        else -> "Settings"
    }

    fun darkMode(): String = when (languageCode) {
        "ta" -> "இருண்ட முறை"
        "hi" -> "डार्क मोड"
        "te" -> "డార్క్ మోడ్"
        "kn" -> "ಡಾರ್ಕ್ ಮೋಡ್"
        "ml" -> "ഡാർക്ക് മോഡ്"
        else -> "Dark Mode"
    }

    fun useSystemTheme(): String = when (languageCode) {
        "ta" -> "அமைப்பு வண்ணம் \n(பகல்/இரவு)"
        "hi" -> "सिस्टम थीम (दिन/रात)"
        "te" -> "సిస్టమ్ థీమ్ వాడండి (పగలు/రాత్రి)"
        "kn" -> "ಸಿಸ್ಟಂ ಥೀಮ್ ಬಳಸಿ (ಹಗಲು/ರಾತ್ರಿ)"
        "ml" -> "സിസ്റ്റം തീം ഉപയോഗിക്കുക (പകൽ/രാത്രി)"
        else -> "Use system theme (day/night)"
    }

    fun serverEnvironmentTitle(): String = when (languageCode) {
        "ta" -> "சேவையகம் (மேம்பட்டது)"
        "hi" -> "सर्वर (उन्नत)"
        "te" -> "సర్వర్ (అధునాతనం)"
        "kn" -> "ಸರ್ವರ್ (ಸುಧಾರಿತ)"
        "ml" -> "സെർവർ (വിപുലമായത്)"
        else -> "Server (advanced)"
    }

    fun serverEnvironmentDescription(): String = when (languageCode) {
        "ta" -> "சோதனை / ஸ்டேஜிங். API மாற்றத்திற்கு பயன்பாட்டை மீண்டும் தொடங்கவும்."
        "hi" -> "टेस्ट / स्टेजिंग। API बदलने के लिए ऐप पूरी तरह बंद करके खोलें।"
        "te" -> "టెస్టింగ్ లేదా స్టేజింగ్ కోసం. API URL మార్చిన తర్వాత యాప్‌ను పూర్తిగా రీస్టార్ట్ చేయండి."
        "kn" -> "ಪರೀಕ್ಷೆ ಅಥವಾ ಸ್ಟೇಜಿಂಗ್‌ಗಾಗಿ. API URL ಬದಲಿಸಿದ ನಂತರ ಆ್ಯಪ್ ಅನ್ನು ಸಂಪೂರ್ಣವಾಗಿ ಮರುಪ್ರಾರಂಭಿಸಿ."
        "ml" -> "ടെസ്റ്റിംഗിനോ സ്റ്റേജിംഗിനോ വേണ്ടി. API URL മാറ്റിയ ശേഷം ആപ്പ് പൂർണ്ണമായി റീസ്റ്റാർട്ട് ചെയ്യുക."
        else -> "For testing or staging. Fully restart the app after changing the API URL."
    }

    fun apiBaseUrlHint(): String = when (languageCode) {
        "ta" -> "API அடிப்படை URL (https://…, பாதை இல்லாமல்)"
        "hi" -> "API बेस URL (https://…, बिना पथ)"
        "te" -> "API బేస్ URL (https://…, పాత్ లేకుండా)"
        "kn" -> "API ಮೂಲ URL (https://…, ಪಾತ್ ಇಲ್ಲದೆ)"
        "ml" -> "API ബേസ് URL (https://…, പാത്ത് ഇല്ലാതെ)"
        else -> "API base URL (https://…, no path)"
    }

    fun subscriptionWebUrlHint(): String = when (languageCode) {
        "ta" -> "சந்தா / நிர்வாக URL (முழு https)"
        "hi" -> "सदस्यता प्रबंधन URL (पूरा https)"
        "te" -> "సబ్‌స్క్రిప్షన్ నిర్వహణ URL (పూర్తి https)"
        "kn" -> "ಚಂದಾದಾರಿಕೆ ನಿರ್ವಹಣೆ URL (ಪೂರ್ಣ https)"
        "ml" -> "സബ്സ്ക്രിപ്ഷൻ മാനേജ് URL (പൂർണ്ണ https)"
        else -> "Subscription manage URL (full https)"
    }

    fun saveServerEnvironment(): String = when (languageCode) {
        "ta" -> "சேமி"
        "hi" -> "सहेजें"
        "te" -> "సేవ్ చేయండి"
        "kn" -> "ಉಳಿಸಿ"
        "ml" -> "സേവ് ചെയ്യുക"
        else -> "Save"
    }

    fun clearServerEnvironment(): String = when (languageCode) {
        "ta" -> "இயல்புநிலைக்கு மீட்டமை"
        "hi" -> "डिफ़ॉल्ट पर रीसेट"
        "te" -> "డిఫాల్ట్‌లకు రీసెట్ చేయండి"
        "kn" -> "ಮೂಲ ಸೆಟ್ಟಿಂಗ್‌ಗಳಿಗೆ ಮರಳಿಸಿ"
        "ml" -> "ഡിഫോൾട്ടിലേക്ക് റീസെറ്റ് ചെയ്യുക"
        else -> "Reset to defaults"
    }

    fun serverEnvironmentInvalidUrl(): String = when (languageCode) {
        "ta" -> "http:// அல்லது https:// உடன் செல்லுபடியாகும் URL ஐ உள்ளிடவும்."
        "hi" -> "मान्य URL http:// या https:// से शुरू होना चाहिए।"
        "te" -> "http:// లేదా https:// తో మొదలయ్యే సరైన URL ఇవ్వండి."
        "kn" -> "http:// ಅಥವಾ https:// ನಿಂದ ಶುರುವಾಗುವ ಸರಿಯಾದ URL ನಮೂದಿಸಿ."
        "ml" -> "http:// അല്ലെങ്കിൽ https:// എന്ന് തുടങ്ങുന്ന സാധുവായ URL നൽകുക."
        else -> "Enter a valid URL starting with http:// or https://."
    }

    fun serverEnvironmentSavedHint(): String = when (languageCode) {
        "ta" -> "சேமிக்கப்பட்டது. சந்தா இணைப்பு உடனே புதுப்பிக்கப்படும். API க்கு பயன்பாட்டை முழுவதுமாக மீண்டும் தொடங்கவும்."
        "hi" -> "सहेजा गया। सदस्यता लिंक तुरंत अपडेट। API के लिए ऐप पूरी तरह रीस्टार्ट करें।"
        "te" -> "సేవ్ అయింది. సబ్‌స్క్రిప్షన్ లింక్ ఇప్పుడే మారుతుంది. కొత్త API సర్వర్ కోసం యాప్‌ను పూర్తిగా రీస్టార్ట్ చేయండి."
        "kn" -> "ಉಳಿಸಲಾಗಿದೆ. ಚಂದಾದಾರಿಕೆ ಲಿಂಕ್ ಈಗಲೇ ನವೀಕರಿಸುತ್ತದೆ. ಹೊಸ API ಸರ್ವರ್‌ಗಾಗಿ ಆ್ಯಪ್ ಅನ್ನು ಸಂಪೂರ್ಣವಾಗಿ ಮರುಪ್ರಾರಂಭಿಸಿ."
        "ml" -> "സേവ് ചെയ്തു. സബ്സ്ക്രിപ്ഷൻ ലിങ്ക് ഇപ്പോൾ പുതുക്കി. പുതിയ API സെർവറിനായി ആപ്പ് പൂർണ്ണമായി റീസ്റ്റാർട്ട് ചെയ്യുക."
        else -> "Saved. Subscription link updates now. Fully restart the app for the new API server."
    }

    fun serverEnvironmentClearedHint(): String = when (languageCode) {
        "ta" -> "மீட்டமைக்கப்பட்டது. மாற்றங்களுக்கு பயன்பாட்டை மீண்டும் தொடங்கவும்."
        "hi" -> "रीसेट। परिवर्तनों के लिए ऐप रीस्टार्ट करें।"
        "te" -> "రీసెట్ అయింది. అమలు చేయడానికి యాప్‌ను రీస్టార్ట్ చేయండి."
        "kn" -> "ಮರಳಿಸಲಾಗಿದೆ. ಅನ್ವಯಿಸಲು ಆ್ಯಪ್ ಮರುಪ್ರಾರಂಭಿಸಿ."
        "ml" -> "റീസെറ്റ് ചെയ്തു. പ്രാബല്യത്തിൽ വരാൻ ആപ്പ് റീസ്റ്റാർട്ട് ചെയ്യുക."
        else -> "Reset. Restart the app to apply."
    }

    fun selectLanguage(): String = when (languageCode) {
        "ta" -> "மொழியைத் தேர்ந்தெடு"
        "hi" -> "भाषा चुनें"
        "te" -> "భాష ఎంచుకోండి"
        "kn" -> "ಭಾಷೆ ಆಯ್ಕೆಮಾಡಿ"
        "ml" -> "ഭാഷ തിരഞ്ഞെടുക്കുക"
        else -> "Select Language"
    }

    fun tamil(): String = when (languageCode) {
        "ta" -> "தமிழ்"
        "hi" -> "तामिल"
        "te" -> "తమిళం"
        "kn" -> "ತಮಿಳು"
        "ml" -> "തമിഴ്"
        else -> "Tamil"
    }

    fun english(): String = when (languageCode) {
        "ta" -> "ஆங்கிலம்"
        "hi" -> "अंग्रेज़ी"
        "te" -> "ఇంగ్లీష్"
        "kn" -> "ಇಂಗ್ಲಿಷ್"
        "ml" -> "ഇംഗ്ലീഷ്"
        else -> "English"
    }

    fun hindi(): String = when (languageCode) {
        "ta" -> "இந்தி"
        "hi" -> "हिन्दी"
        "te" -> "హిందీ"
        "kn" -> "ಹಿಂದಿ"
        "ml" -> "ഹിന്ദി"
        else -> "Hindi"
    }

    fun telugu(): String = when (languageCode) {
        "ta" -> "தெலுங்கு"
        "te" -> "తెలుగు"
        "hi" -> "तेलुगु"
        "kn" -> "ತೆಲುಗು"
        "ml" -> "തെലുങ്ക്"
        else -> "Telugu"
    }

    fun kannada(): String = when (languageCode) {
        "ta" -> "கன்னடம்"
        "kn" -> "ಕನ್ನಡ"
        "hi" -> "कन्नड़"
        "te" -> "కన్నడ"
        "ml" -> "കന്നഡ"
        else -> "Kannada"
    }

    fun malayalam(): String = when (languageCode) {
        "ta" -> "மலையாளம்"
        "ml" -> "മലയാളം"
        "hi" -> "मलयालम"
        "te" -> "మలయాళం"
        "kn" -> "ಮಲಯಾಳಂ"
        else -> "Malayalam"
    }

    fun loading(): String = when (languageCode) {
        "ta" -> "ஏற்றுகிறது..."
        "hi" -> "लोड हो रहा है..."
        "te" -> "లోడ్ అవుతోంది..."
        "kn" -> "ತೆರೆಯುತ್ತಿದೆ..."
        "ml" -> "ലോഡ് ചെയ്യുന്നു..."
        else -> "Loading..."
    }

    fun generatingStory(): String = when (languageCode) {
        "ta" -> "கதை உருவாக்கப்படுகிறது..."
        "hi" -> "कहानी बन रही है..."
        "te" -> "నీ కథ తయారవుతోంది..."
        "kn" -> "ನಿನ್ನ ಕಥೆ ತಯಾರಾಗುತ್ತಿದೆ..."
        "ml" -> "നിന്റെ കഥ ഉണ്ടാക്കുന്നു..."
        else -> "Creating your story..."
    }

    fun retry(): String = when (languageCode) {
        "ta" -> "மீண்டும் முயற்சிக்கவும்"
        "hi" -> "पुनः प्रयास करें"
        "te" -> "మళ్ళీ ప్రయత్నించు"
        "kn" -> "ಮತ್ತೆ ಪ್ರಯತ್ನಿಸು"
        "ml" -> "വീണ്ടും ശ്രമിക്കൂ"
        else -> "Retry"
    }

    fun play(): String = when (languageCode) {
        "ta" -> "இயக்கு"
        "hi" -> "चलाएं"
        "te" -> "ప్లే"
        "kn" -> "ಆಡು"
        "ml" -> "പ്ലേ"
        else -> "Play"
    }

    /** Hero / featured row: TalkBack hint when the whole row opens the story. */
    fun openStoryAction(): String = when (languageCode) {
        "ta" -> "திறக்க தட்டவும்"
        "hi" -> "खोलने के लिए टैप करें"
        "te" -> "కథ తెరవడానికి తాకు"
        "kn" -> "ಕಥೆ ತೆರೆಯಲು ಒತ್ತು"
        "ml" -> "കഥ തുറക്കാൻ തൊടൂ"
        else -> "Tap to open story"
    }

    /** Featured carousel: current slide index is 1-based for parents. */
    fun featuredStoriesPager(oneBasedIndex: Int, total: Int): String = when (languageCode) {
        "ta" -> "சிறப்பு கதைகள், $oneBasedIndex / $total"
        "hi" -> "विशेष कहानियाँ, $oneBasedIndex में से $total"
        "te" -> "ప్రత్యేక కథలు, $total లో $oneBasedIndex"
        "kn" -> "ವಿಶೇಷ ಕಥೆಗಳು, $total ರಲ್ಲಿ $oneBasedIndex"
        "ml" -> "തിരഞ്ഞെടുത്ത കഥകൾ, $total ൽ $oneBasedIndex"
        else -> "Featured stories, $oneBasedIndex of $total"
    }

    fun pause(): String = when (languageCode) {
        "ta" -> "இடைநிறுத்து"
        "hi" -> "रोकें"
        "te" -> "ఆపు"
        "kn" -> "ನಿಲ್ಲಿಸು"
        "ml" -> "നിർത്തൂ"
        else -> "Pause"
    }

    fun logout(): String = when (languageCode) {
        "ta" -> "வெளியேறு"
        "hi" -> "लॉग आउट"
        "te" -> "లాగౌట్"
        "kn" -> "ಲಾಗ್ ಔಟ್"
        "ml" -> "ലോഗൗട്ട്"
        else -> "Logout"
    }

    fun logoutConfirmTitle(): String = when (languageCode) {
        "ta" -> "வெளியேறவா?"
        "hi" -> "लॉग आउट करें?"
        "te" -> "లాగౌట్ చేయాలా?"
        "kn" -> "ಲಾಗ್ ಔಟ್ ಮಾಡಬೇಕೇ?"
        "ml" -> "ലോഗൗട്ട് ചെയ്യണോ?"
        else -> "Log out?"
    }

    fun logoutConfirmMessage(): String = when (languageCode) {
        "ta" -> "நீங்கள் வெளியேறுவீர்கள். மீண்டும் உள்நுழைய நீங்கள் உள்நுழைய வேண்டும்."
        "hi" -> "आप लॉग आउट हो जाएंगे। दोबारा प्रवेश करने के लिए साइन इन करें।"
        "te" -> "మీరు సైన్ అవుట్ అవుతారు. కొనసాగడానికి మళ్ళీ సైన్ ఇన్ చేయండి."
        "kn" -> "ನಿಮ್ಮನ್ನು ಸೈನ್ ಔಟ್ ಮಾಡಲಾಗುತ್ತದೆ. ಮುಂದುವರಿಸಲು ಮತ್ತೆ ಸೈನ್ ಇನ್ ಮಾಡಿ."
        "ml" -> "നിങ്ങൾ സൈൻ ഔട്ട് ആകും. തുടരാൻ വീണ്ടും സൈൻ ഇൻ ചെയ്യുക."
        else -> "You will be signed out. Sign in again to continue."
    }

    fun deleteAccount(): String = when (languageCode) {
        "ta" -> "கணக்கை நீக்கு"
        "hi" -> "खाता हटाएं"
        "te" -> "ఖాతాను తొలగించండి"
        "kn" -> "ಖಾತೆ ಅಳಿಸಿ"
        "ml" -> "അക്കൗണ്ട് ഡിലീറ്റ് ചെയ്യുക"
        else -> "Delete account"
    }

    fun deleteAccountDescription(): String = when (languageCode) {
        "ta" -> "உங்கள் கணக்கு மற்றும் அனைத்து தரவையும் நிரந்தரமாக நீக்குங்கள். இதை மீளமைக்க முடியாது."
        "hi" -> "अपना खाता और सभी डेटा स्थायी रूप से हटाएं। इसे पूर्ववत नहीं किया जा सकता।"
        "te" -> "మీ ఖాతా, మొత్తం డేటా శాశ్వతంగా తొలగించబడతాయి. దీన్ని వెనక్కి తీసుకోలేరు."
        "kn" -> "ನಿಮ್ಮ ಖಾತೆ ಮತ್ತು ಎಲ್ಲಾ ಡೇಟಾವನ್ನು ಶಾಶ್ವತವಾಗಿ ಅಳಿಸಿ. ಇದನ್ನು ಹಿಂಪಡೆಯಲು ಆಗುವುದಿಲ್ಲ."
        "ml" -> "നിങ്ങളുടെ അക്കൗണ്ടും എല്ലാ ഡാറ്റയും സ്ഥിരമായി ഡിലീറ്റ് ചെയ്യുക. ഇത് പഴയപടിയാക്കാൻ കഴിയില്ല."
        else -> "Permanently delete your account and all data. This cannot be undone."
    }

    fun deleteAccountConfirm(): String = when (languageCode) {
        "ta" -> "நீக்கு"
        "hi" -> "हटाएं"
        "te" -> "తొలగించు"
        "kn" -> "ಅಳಿಸಿ"
        "ml" -> "ഡിലീറ്റ് ചെയ്യുക"
        else -> "Delete"
    }

    fun newStory(): String = when (languageCode) {
        "ta" -> "புதியக் கதை"
        "hi" -> "नई कहानी"
        "te" -> "కొత్త కథ"
        "kn" -> "ಹೊಸ ಕಥೆ"
        "ml" -> "പുതിയ കഥ"
        else -> "New Story"
    }

    fun goodMorning(): String = when (languageCode) {
        "ta" -> "காலை வணக்கம்"
        "hi" -> "शुभ प्रभात"
        "te" -> "శుభోదయం"
        "kn" -> "ಶುಭೋದಯ"
        "ml" -> "സുപ്രഭാതം"
        else -> "Good morning"
    }

    fun goodAfternoon(): String = when (languageCode) {
        "ta" -> "மதிய வணக்கம்"
        "hi" -> "शुभ दोपहर"
        "te" -> "శుభ మధ్యాహ్నం"
        "kn" -> "ಶುಭ ಮಧ್ಯಾಹ್ನ"
        "ml" -> "ശുഭ ഉച്ചയ്ക്ക്"
        else -> "Good afternoon"
    }

    fun goodEvening(): String = when (languageCode) {
        "ta" -> "மாலை வணக்கம்"
        "hi" -> "शुभ संध्या"
        "te" -> "శుభ సాయంత్రం"
        "kn" -> "ಶುಭ ಸಂಜೆ"
        "ml" -> "ശുഭ സന്ധ്യ"
        else -> "Good evening"
    }

    fun chooseLanguage(): String = when (languageCode) {
        "ta" -> "மொழியைத் தேர்ந்தெடுங்கள்"
        "hi" -> "भाषा चुनें"
        "te" -> "నీ భాష ఎంచుకో"
        "kn" -> "ನಿನ್ನ ಭಾಷೆ ಆರಿಸು"
        "ml" -> "നിന്റെ ഭാഷ തിരഞ്ഞെടുക്കൂ"
        else -> "Choose your language"
    }

    fun passwordlessLogin(): String = when (languageCode) {
        "ta" -> "பாஸ்வர்ட் இல்லாமல் உள்நுழை"
        "hi" -> "बिना पासवर्ड लॉगिन"
        "te" -> "పాస్‌వర్డ్ లేని లాగిన్"
        "kn" -> "ಪಾಸ್‌ವರ್ಡ್ ಇಲ್ಲದ ಲಾಗಿನ್"
        "ml" -> "പാസ്‌വേഡില്ലാത്ത ലോഗിൻ"
        else -> "Passwordless login"
    }

    fun finishEmailLinkSignIn(): String = when (languageCode) {
        "ta" -> "மின்னஞ்சல் இணைப்புடன் உள்நுழைவை முடிக்கவும்"
        "hi" -> "ईमेल लिंक से साइन इन पूरा करें"
        "te" -> "మీ ఈమెయిల్ నుండి సైన్ ఇన్ పూర్తి చేయండి"
        "kn" -> "ನಿಮ್ಮ ಇಮೇಲ್‌ನಿಂದ ಸೈನ್ ಇನ್ ಪೂರ್ಣಗೊಳಿಸಿ"
        "ml" -> "നിങ്ങളുടെ ഇമെയിലിൽ നിന്ന് സൈൻ ഇൻ പൂർത്തിയാക്കുക"
        else -> "Finish signing in from your email"
    }

    fun mobileNumber(): String = when (languageCode) {
        "ta" -> "மொபைல் எண்"
        "hi" -> "मोबाइल नंबर"
        "te" -> "మొబైల్ నంబర్"
        "kn" -> "ಮೊಬೈಲ್ ಸಂಖ್ಯೆ"
        "ml" -> "മൊബൈൽ നമ്പർ"
        else -> "Mobile number"
    }

    fun enterMobileNumber(): String = when (languageCode) {
        "ta" -> "மொபைல் எண்ணை பதிவிடவும்"
        "hi" -> "मोबाइल नंबर दर्ज करें"
        "te" -> "మొబైల్ నంబర్ ఇవ్వండి"
        "kn" -> "ಮೊಬೈಲ್ ಸಂಖ್ಯೆ ನಮೂದಿಸಿ"
        "ml" -> "മൊബൈൽ നമ്പർ നൽകുക"
        else -> "Enter mobile number"
    }

    fun sendOtp(): String = when (languageCode) {
        "ta" -> "OTPயை அனுப்பு"
        "hi" -> "OTP भेजें"
        "te" -> "OTP పంపండి"
        "kn" -> "OTP ಕಳುಹಿಸಿ"
        "ml" -> "OTP അയയ്ക്കുക"
        else -> "Send OTP"
    }

    fun continueWith(): String = when (languageCode) {
        "ta" -> "தொடர்க..."
        "hi" -> "जारी रखें"
        "te" -> "కొనసాగించు"
        "kn" -> "ಮುಂದುವರಿಸಿ"
        "ml" -> "തുടരുക"
        else -> "Continue"
    }

    fun chooseSignIn(): String = when (languageCode) {
        "ta" -> "உள்நுழையத் தேர்ந்தெடு"
        "hi" -> "साइन इन चुनें"
        "te" -> "సైన్ ఇన్ ఎలా చేయాలో ఎంచుకోండి"
        "kn" -> "ಸೈನ್ ಇನ್ ಮಾಡುವ ವಿಧಾನ ಆರಿಸಿ"
        "ml" -> "എങ്ങനെ സൈൻ ഇൻ ചെയ്യണമെന്ന് തിരഞ്ഞെടുക്കുക"
        else -> "Choose how to sign in"
    }

    fun usageThisMonth(): String = when (languageCode) {
        "ta" -> "இந்த மாத பயன்பாடு"
        "hi" -> "इस महीने का उपयोग"
        "te" -> "ఈ నెల వినియోగం"
        "kn" -> "ಈ ತಿಂಗಳ ಬಳಕೆ"
        "ml" -> "ഈ മാസത്തെ ഉപയോഗം"
        else -> "Usage this month"
    }

    /** e.g. "3 / 5 stories this month" or "Unlimited" */
    fun usageStoriesSummary(used: Int, limit: Int?): String = when (languageCode) {
        "ta" -> if (limit != null) "இந்த மாதம் $used / $limit கதைகள்" else "வரம்பற்ற கதைகள்"
        "hi" -> if (limit != null) "इस महीने $used / $limit कहानियाँ" else "असीमित कहानियाँ"
        "te" -> if (limit != null) "ఈ నెల $limit లో $used కథలు" else "అపరిమిత కథలు"
        "kn" -> if (limit != null) "ಈ ತಿಂಗಳು $used / $limit ಕಥೆಗಳು" else "ಅನಿಯಮಿತ ಕಥೆಗಳು"
        "ml" -> if (limit != null) "ഈ മാസം $limit ൽ $used കഥകൾ" else "പരിധിയില്ലാത്ത കഥകൾ"
        else -> if (limit != null) "$used / $limit stories this month" else "Unlimited stories"
    }

    fun storiesUsed(): String = when (languageCode) {
        "ta" -> "கதைகள் பயன்படுத்தப்பட்டது"
        "hi" -> "कहानियाँ उपयोग"
        "te" -> "వాడిన కథలు"
        "kn" -> "ಬಳಸಿದ ಕಥೆಗಳು"
        "ml" -> "ഉപയോഗിച്ച കഥകൾ"
        else -> "Stories used"
    }

    fun voiceGenerations(): String = when (languageCode) {
        "ta" -> "குரல் உருவாக்கங்கள்"
        "hi" -> "आवाज़ जनरेशन"
        "te" -> "వాయిస్ తయారీలు"
        "kn" -> "ಧ್ವನಿ ರಚನೆಗಳು"
        "ml" -> "ശബ്ദ നിർമ്മാണങ്ങൾ"
        else -> "Voice generations"
    }

    fun cancelAtPeriodEnd(): String = when (languageCode) {
        "ta" -> "கால முடிவில் ரத்து செய்"
        "hi" -> "अवधि के अंत में रद्द करें"
        "te" -> "కాలం ముగిసినప్పుడు రద్దు చేయండి"
        "kn" -> "ಅವಧಿ ಮುಗಿಯುವಾಗ ರದ್ದುಮಾಡಿ"
        "ml" -> "കാലാവധി തീരുമ്പോൾ റദ്ദാക്കുക"
        else -> "Cancel at period end"
    }

    fun canceling(): String = when (languageCode) {
        "ta" -> "ரத்து செய்கிறது..."
        "hi" -> "रद्द किया जा रहा है..."
        "te" -> "రద్దు చేస్తోంది..."
        "kn" -> "ರದ್ದುಮಾಡಲಾಗುತ್ತಿದೆ..."
        "ml" -> "റദ്ദാക്കുന്നു..."
        else -> "Canceling..."
    }

    fun manage(): String = when (languageCode) {
        "ta" -> "மேலாண்மை"
        "hi" -> "प्रबंधित करें"
        "te" -> "నిర్వహించండి"
        "kn" -> "ನಿರ್ವಹಿಸಿ"
        "ml" -> "നിയന്ത്രിക്കുക"
        else -> "Manage"
    }

    fun subscribe(): String = when (languageCode) {
        "ta" -> "சந்தா செய்"
        "hi" -> "सब्सक्राइब करें"
        "te" -> "సబ్‌స్క్రైబ్ చేయండి"
        "kn" -> "ಚಂದಾದಾರರಾಗಿ"
        "ml" -> "സബ്സ്ക്രൈബ് ചെയ്യുക"
        else -> "Subscribe"
    }

    fun listeningProgress(): String = when (languageCode) {
        "ta" -> "கேட்டுக்கொண்டிருக்கிறது..."
        "hi" -> "सुनने की प्रगति"
        "te" -> "వినడంలో పురోగతి"
        "kn" -> "ಕೇಳುವ ಪ್ರಗತಿ"
        "ml" -> "കേൾക്കൽ പുരോഗതി"
        else -> "Listening progress"
    }

    fun storiesStarted(): String = when (languageCode) {
        "ta" -> "கதைகள் தொடங்கப்பட்டது!"
        "hi" -> "शुरू की गई कहानियाँ"
        "te" -> "మొదలుపెట్టిన కథలు"
        "kn" -> "ಆರಂಭಿಸಿದ ಕಥೆಗಳು"
        "ml" -> "തുടങ്ങിയ കഥകൾ"
        else -> "Stories started"
    }

    fun storiesCompleted(): String = when (languageCode) {
        "ta" -> "கதைகள் முடிந்தது!"
        "hi" -> "पूरी की गई कहानियाँ"
        "te" -> "పూర్తి చేసిన కథలు"
        "kn" -> "ಮುಗಿಸಿದ ಕಥೆಗಳು"
        "ml" -> "പൂർത്തിയാക്കിയ കഥകൾ"
        else -> "Stories completed"
    }

    fun completionRate(): String = when (languageCode) {
        "ta" -> "முடிவு விகிதம்"
        "hi" -> "पूरा करने की दर"
        "te" -> "పూర్తి చేసిన శాతం"
        "kn" -> "ಪೂರ್ಣಗೊಳಿಸಿದ ಪ್ರಮಾಣ"
        "ml" -> "പൂർത്തീകരണ നിരക്ക്"
        else -> "Completion rate"
    }

    fun consentHistory(): String = when (languageCode) {
        "ta" -> "பயனர் ஒப்புதல்"
        "hi" -> "सहमति इतिहास"
        "te" -> "సమ్మతి చరిత్ర"
        "kn" -> "ಒಪ್ಪಿಗೆಯ ಇತಿಹಾಸ"
        "ml" -> "സമ്മത ചരിത്രം"
        else -> "Consent history"
    }

    fun noConsentRecords(): String = when (languageCode) {
        "ta" -> "இன்னும் சம்மத பதிவுகள் இல்லை"
        "hi" -> "अभी तक कोई सहमति रिकॉर्ड नहीं"
        "te" -> "ఇంకా సమ్మతి రికార్డులు లేవు"
        "kn" -> "ಇನ್ನೂ ಯಾವುದೇ ಒಪ್ಪಿಗೆ ದಾಖಲೆಗಳಿಲ್ಲ"
        "ml" -> "ഇതുവരെ സമ്മത രേഖകളൊന്നുമില്ല"
        else -> "No consent records yet"
    }

    fun dataExport(): String = when (languageCode) {
        "ta" -> "தரவு ஏற்றுமதி"
        "hi" -> "डेटा एक्सपोर्ट"
        "te" -> "డేటా ఎగుమతి"
        "kn" -> "ಡೇಟಾ ರಫ್ತು"
        "ml" -> "ഡാറ്റ എക്സ്പോർട്ട്"
        else -> "Data export"
    }

    fun requestDataExport(): String = when (languageCode) {
        "ta" -> "தரவு ஏற்றுமதி கோரிக்கை"
        "hi" -> "डेटा एक्सपोर्ट का अनुरोध करें"
        "te" -> "డేటా ఎగుమతిని అభ్యర్థించండి"
        "kn" -> "ಡೇಟಾ ರಫ್ತಿಗೆ ವಿನಂತಿಸಿ"
        "ml" -> "ഡാറ്റ എക്സ്പോർട്ട് അഭ്യർത്ഥിക്കുക"
        else -> "Request data export"
    }

    fun requesting(): String = when (languageCode) {
        "ta" -> "கோருகிறது..."
        "hi" -> "अनुरोध भेजा जा रहा है…"
        "te" -> "అభ్యర్థిస్తోంది…"
        "kn" -> "ವಿನಂತಿಸಲಾಗುತ್ತಿದೆ…"
        "ml" -> "അഭ്യർത്ഥിക്കുന്നു…"
        else -> "Requesting…"
    }

    fun download(): String = when (languageCode) {
        "ta" -> "பதிவிறக்கு"
        "hi" -> "डाउनलोड करें"
        "te" -> "డౌన్‌లోడ్"
        "kn" -> "ಡೌನ್‌ಲೋಡ್"
        "ml" -> "ഡൗൺലോഡ് ചെയ്യുക"
        else -> "Download"
    }

    fun back(): String = when (languageCode) {
        "ta" -> "பின்"
        "hi" -> "वापस"
        "te" -> "వెనక్కి"
        "kn" -> "ಹಿಂದೆ"
        "ml" -> "തിരികെ"
        else -> "Back"
    }

    fun next(): String = when (languageCode) {
        "ta" -> "அடுத்தது"
        "hi" -> "अगला"
        "te" -> "తర్వాత"
        "kn" -> "ಮುಂದೆ"
        "ml" -> "അടുത്തത്"
        else -> "Next"
    }

    fun refresh(): String = when (languageCode) {
        "ta" -> "புதுப்பிப்பு"
        "hi" -> "रीफ़्रेश"
        "te" -> "రిఫ్రెష్"
        "kn" -> "ರಿಫ್ರೆಶ್"
        "ml" -> "പുതുക്കുക"
        else -> "Refresh"
    }

    fun cancel(): String = when (languageCode) {
        "ta" -> "ரத்து"
        "hi" -> "रद्द करें"
        "te" -> "రద్దు"
        "kn" -> "ರದ್ದುಮಾಡಿ"
        "ml" -> "റദ്ദാക്കുക"
        else -> "Cancel"
    }

    fun close(): String = when (languageCode) {
        "ta" -> "மூடு"
        "hi" -> "बंद करें"
        "te" -> "మూసివేయి"
        "kn" -> "ಮುಚ್ಚಿ"
        "ml" -> "അടയ്ക്കുക"
        else -> "Close"
    }

    fun activePlan(): String = when (languageCode) {
        "ta" -> "செயலில் உள்ள திட்டம்"
        "hi" -> "सक्रिय प्लान"
        "te" -> "ప్రస్తుత ప్లాన్"
        "kn" -> "ಸಕ್ರಿಯ ಯೋಜನೆ"
        "ml" -> "സജീവ പ്ലാൻ"
        else -> "Active plan"
    }

    fun noActivePlan(): String = when (languageCode) {
        "ta" -> "செயலில் உள்ள திட்டம் இல்லை"
        "hi" -> "कोई सक्रिय प्लान नहीं"
        "te" -> "ప్రస్తుతం ప్లాన్ లేదు"
        "kn" -> "ಸಕ್ರಿಯ ಯೋಜನೆ ಇಲ್ಲ"
        "ml" -> "സജീവ പ്ലാൻ ഇല്ല"
        else -> "No active plan"
    }

    fun plan(): String = when (languageCode) {
        "ta" -> "திட்டம்"
        "hi" -> "प्लान"
        "te" -> "ప్లాన్"
        "kn" -> "ಯೋಜನೆ"
        "ml" -> "പ്ലാൻ"
        else -> "Plan"
    }

    fun endsAt(): String = when (languageCode) {
        "ta" -> "முடிவடைகிறது"
        "hi" -> "समाप्ति"
        "te" -> "ముగుస్తుంది"
        "kn" -> "ಕೊನೆಗೊಳ್ಳುವುದು"
        "ml" -> "അവസാനിക്കുന്നത്"
        else -> "Ends"
    }

    fun cancelsAtPeriodEnd(): String = when (languageCode) {
        "ta" -> "கால முடிவில் ரத்து செய்யப்படும்"
        "hi" -> "अवधि के अंत में रद्द हो जाएगा"
        "te" -> "కాలం ముగిసినప్పుడు రద్దవుతుంది"
        "kn" -> "ಅವಧಿ ಮುಗಿಯುವಾಗ ರದ್ದಾಗುತ್ತದೆ"
        "ml" -> "കാലാവധി തീരുമ്പോൾ റദ്ദാകും"
        else -> "Cancels at period end"
    }

    fun maxChildren(): String = when (languageCode) {
        "ta" -> "அதிகபட்ச குழந்தைகள்"
        "hi" -> "अधिकतम बच्चे"
        "te" -> "గరిష్ఠ పిల్లలు"
        "kn" -> "ಗರಿಷ್ಠ ಮಕ್ಕಳು"
        "ml" -> "പരമാവധി കുട്ടികൾ"
        else -> "Max children"
    }

    fun subscriptionFullAccess(): String = when (languageCode) {
        "ta" -> "கதைகள் மற்றும் ஒலிகளை முழுமையாக அணுகும் அனுமதி உங்களுக்கு உள்ளது."
        "hi" -> "आपके पास कहानियों और ऑडियो की पूरी पहुँच है।"
        "te" -> "మీకు కథలు, ఆడియో పూర్తిగా అందుబాటులో ఉన్నాయి."
        "kn" -> "ನಿಮಗೆ ಕಥೆಗಳು ಮತ್ತು ಆಡಿಯೋಗೆ ಪೂರ್ಣ ಪ್ರವೇಶವಿದೆ."
        "ml" -> "കഥകളും ഓഡിയോയും പൂർണ്ണമായി ഉപയോഗിക്കാം."
        else -> "You have full access to stories and audio."
    }

    fun subscribeToUnlock(): String = when (languageCode) {
        "ta" -> "அனைத்து அம்சங்களையும் பயன்படுத்த சந்தா செலுத்துங்கள்."
        "hi" -> "सभी सुविधाएँ अनलॉक करने के लिए सब्सक्राइब करें।"
        "te" -> "అన్ని ఫీచర్లు పొందడానికి సబ్‌స్క్రైబ్ చేయండి."
        "kn" -> "ಎಲ್ಲಾ ವೈಶಿಷ್ಟ್ಯಗಳನ್ನು ಪಡೆಯಲು ಚಂದಾದಾರರಾಗಿ."
        "ml" -> "എല്ലാ സൗകര്യങ്ങളും തുറക്കാൻ സബ്സ്ക്രൈബ് ചെയ്യുക."
        else -> "Subscribe to unlock all features."
    }

    fun premiumBenefits(): String = when (languageCode) {
        "ta" -> "பிரீமியம் நன்மைகள்"
        "hi" -> "प्रीमियम लाभ"
        "te" -> "ప్రీమియం ప్రయోజనాలు"
        "kn" -> "ಪ್ರೀಮಿಯಂ ಪ್ರಯೋಜನಗಳು"
        "ml" -> "പ്രീമിയം ആനുകൂല്യങ്ങൾ"
        else -> "Premium benefits"
    }

    fun benefitRecordYourVoice(): String = when (languageCode) {
        "ta" -> "கதைகளுக்காக உங்கள் சொந்த குரலை பதிவு செய்யுங்கள்."
        "hi" -> "अपनी आवाज़ में कहानियाँ रिकॉर्ड करें"
        "te" -> "కథల కోసం మీ స్వంత గొంతును రికార్డ్ చేయండి"
        "kn" -> "ಕಥೆಗಳಿಗಾಗಿ ನಿಮ್ಮ ಸ್ವಂತ ಧ್ವನಿಯನ್ನು ರೆಕಾರ್ಡ್ ಮಾಡಿ"
        "ml" -> "കഥകൾക്കായി നിങ്ങളുടെ ശബ്ദം റെക്കോർഡ് ചെയ്യുക"
        else -> "Record your own voice for stories"
    }

    fun benefitUnlimitedStories(): String = when (languageCode) {
        "ta" -> "வரம்பற்ற கதைகள்"
        "hi" -> "असीमित कहानियाँ"
        "te" -> "అపరిమిత కథలు"
        "kn" -> "ಅನಿಯಮಿತ ಕಥೆಗಳು"
        "ml" -> "പരിധിയില്ലാത്ത കഥകൾ"
        else -> "Unlimited stories"
    }

    fun benefitAdFree(): String = when (languageCode) {
        "ta" -> "விளம்பரமற்ற"
        "hi" -> "विज्ञापन मुक्त"
        "te" -> "ప్రకటనలు లేని అనుభవం"
        "kn" -> "ಜಾಹೀರಾತು ರಹಿತ ಅನುಭವ"
        "ml" -> "പരസ്യങ്ങളില്ലാത്ത അനുഭവം"
        else -> "Ad-free experience"
    }

    fun voiceUploadPremiumRequired(): String = when (languageCode) {
        "ta" -> "கதைகளில் உங்கள் குரலை பதிவேற்றவும் மற்றும் பயன்படுத்தவும் சந்தா செய்யுங்கள்."
        "hi" -> "कहानियों में अपनी आवाज़ अपलोड और इस्तेमाल करने के लिए सब्सक्राइब करें."
        "te" -> "కథల్లో మీ స్వంత గొంతును అప్‌లోడ్ చేసి వాడటానికి సబ్‌స్క్రైబ్ చేయండి."
        "kn" -> "ಕಥೆಗಳಲ್ಲಿ ನಿಮ್ಮ ಸ್ವಂತ ಧ್ವನಿಯನ್ನು ಅಪ್‌ಲೋಡ್ ಮಾಡಿ ಬಳಸಲು ಚಂದಾದಾರರಾಗಿ."
        "ml" -> "കഥകളിൽ നിങ്ങളുടെ സ്വന്തം ശബ്ദം അപ്‌ലോഡ് ചെയ്ത് ഉപയോഗിക്കാൻ സബ്സ്ക്രൈബ് ചെയ്യുക."
        else -> "Subscribe to upload and use your own voice in stories."
    }

    /** In-player dialog when user has no cloned voice: ask to upload voice (Premium). */
    fun uploadVoicePremiumPrompt(): String = when (languageCode) {
        "ta" -> "கதைகளை உங்கள் குரலில் கேட்க குரல் பதிவேற்றுங்கள். பிரீமியம்."
        "hi" -> "कहानियाँ अपनी आवाज़ में सुनने के लिए आवाज़ अपलोड करें. प्रीमियम."
        "te" -> "మీ గొంతులో కథలు చెప్పడానికి మీ వాయిస్‌ను అప్‌లోడ్ చేయండి. ప్రీమియం."
        "kn" -> "ನಿಮ್ಮ ಧ್ವನಿಯಲ್ಲೇ ಕಥೆ ಹೇಳಲು ನಿಮ್ಮ ಧ್ವನಿಯನ್ನು ಅಪ್‌ಲೋಡ್ ಮಾಡಿ. ಪ್ರೀಮಿಯಂ."
        "ml" -> "നിങ്ങളുടെ ശബ്ദത്തിൽ കഥ പറയാൻ ശബ്ദം അപ്‌ലോഡ് ചെയ്യുക. പ്രീമിയം."
        else -> "Upload your voice to tell stories in your voice. Premium."
    }

    /** Avatar requires voice + image (Super premium). */
    fun avatarSuperPremiumPrompt(): String = when (languageCode) {
        "ta" -> "கதை சொல்லும் அவதாரத்திற்கு குரல் மற்றும் படம் (சொந்தப் புகைப்படம்) பதிவேற்றுங்கள். சூப்பர் பிரீமியம்."
        "hi" -> "कहानी अवतार के लिए आवाज़ और फोटो अपलोड करें. सुपर प्रीमियम."
        "te" -> "కథ చెప్పే అవతార్ కోసం మీ వాయిస్, ఫోటో అప్‌లోడ్ చేయండి. సూపర్ ప్రీమియం."
        "kn" -> "ಕಥೆ ಹೇಳುವ ಅವತಾರಕ್ಕಾಗಿ ನಿಮ್ಮ ಧ್ವನಿ ಮತ್ತು ಫೋಟೋ ಅಪ್‌ಲೋಡ್ ಮಾಡಿ. ಸೂಪರ್ ಪ್ರೀಮಿಯಂ."
        "ml" -> "കഥ പറയുന്ന അവതാറിനായി നിങ്ങളുടെ ശബ്ദവും ഫോട്ടോയും അപ്‌ലോഡ് ചെയ്യുക. സൂപ്പർ പ്രീമിയം."
        else -> "Upload your voice and photo for storytelling avatar. Super premium."
    }

    fun pricePerMonthInr(): String = when (languageCode) {
        "ta" -> "மாதம்"
        "hi" -> "महीना"
        "te" -> "నెలకు"
        "kn" -> "ಪ್ರತಿ ತಿಂಗಳು"
        "ml" -> "പ്രതിമാസം"
        else -> "per month"
    }

    fun cancelAtPeriodEndMessage(): String = when (languageCode) {
        "ta" -> "நடப்பு காலம் முடியும் வரை நீங்கள் அணுகலைத் தொடர்வீர்கள்."
        "hi" -> "मौजूदा अवधि के अंत तक आपकी पहुँच बनी रहेगी।"
        "te" -> "ప్రస్తుత కాలం ముగిసే వరకు మీకు యాక్సెస్ ఉంటుంది."
        "kn" -> "ಈಗಿನ ಅವಧಿ ಮುಗಿಯುವವರೆಗೂ ನಿಮಗೆ ಪ್ರವೇಶ ಇರುತ್ತದೆ."
        "ml" -> "ഇപ്പോഴത്തെ കാലാവധി തീരുന്നതുവരെ നിങ്ങൾക്ക് ഉപയോഗിക്കാം."
        else -> "You'll keep access until the end of the current period."
    }

    fun childDetails(): String = when (languageCode) {
        "ta" -> "குழந்தையின் விவரங்கள்"
        "hi" -> "बच्चे का विवरण"
        "te" -> "పిల్లల వివరాలు"
        "kn" -> "ಮಗುವಿನ ವಿವರಗಳು"
        "ml" -> "കുട്ടിയുടെ വിവരങ്ങൾ"
        else -> "Child details"
    }

    fun childConsentMessage(): String = when (languageCode) {
        "ta" -> "தனிப்பட்ட கதைசொல்லலுக்கு என் குழந்தையின் தரவு சேகரிப்பிற்கு நான் சம்மதிக்கிறேன்"
        "hi" -> "मैं व्यक्तिगत कहानियों के लिए अपने बच्चे का डेटा एकत्र करने की सहमति देता/देती हूँ"
        "te" -> "వ్యక్తిగత కథల కోసం నా పిల్లల డేటా సేకరణకు నేను సమ్మతిస్తున్నాను"
        "kn" -> "ವೈಯಕ್ತಿಕ ಕಥೆ ಹೇಳುವಿಕೆಗಾಗಿ ನನ್ನ ಮಗುವಿನ ಡೇಟಾ ಸಂಗ್ರಹಿಸಲು ನಾನು ಒಪ್ಪುತ್ತೇನೆ"
        "ml" -> "വ്യക്തിഗത കഥപറച്ചിലിനായി എന്റെ കുട്ടിയുടെ ഡാറ്റ ശേഖരിക്കുന്നതിന് ഞാൻ സമ്മതിക്കുന്നു"
        else -> "I consent to the collection of my child's data for personalized storytelling"
    }

    fun dataExportDescription(): String = when (languageCode) {
        "ta" -> "உங்கள் தரவின் நகலைக் கோருங்கள் (GDPR/DPDP)"
        "hi" -> "अपने डेटा की एक कॉपी का अनुरोध करें (GDPR/DPDP)"
        "te" -> "మీ డేటా కాపీని అభ్యర్థించండి (GDPR/DPDP)"
        "kn" -> "ನಿಮ್ಮ ಡೇಟಾದ ಪ್ರತಿಗಾಗಿ ವಿನಂತಿಸಿ (GDPR/DPDP)"
        "ml" -> "നിങ്ങളുടെ ഡാറ്റയുടെ പകർപ്പ് അഭ്യർത്ഥിക്കുക (GDPR/DPDP)"
        else -> "Request a copy of your data (GDPR/DPDP)"
    }

    fun sendCode(): String = when (languageCode) {
        "ta" -> "குறியீடு அனுப்பவும்"
        "hi" -> "कोड भेजें"
        "te" -> "కోడ్ పంపండి"
        "kn" -> "ಕೋಡ್ ಕಳುಹಿಸಿ"
        "ml" -> "കോഡ് അയയ്ക്കുക"
        else -> "Send code"
    }

    fun enterCode(): String = when (languageCode) {
        "ta" -> "குறியீடு உள்ளிடவும்"
        "hi" -> "कोड दर्ज करें"
        "te" -> "కోడ్ నమోదు చేయండి"
        "kn" -> "ಕೋಡ್ ನಮೂದಿಸಿ"
        "ml" -> "കോഡ് നൽകുക"
        else -> "Enter code"
    }

    fun code(): String = when (languageCode) {
        "ta" -> "குறியீடு"
        "hi" -> "कोड"
        "te" -> "కోడ్"
        "kn" -> "ಕೋಡ್"
        "ml" -> "കോഡ്"
        else -> "Code"
    }

    fun invalidEmail(): String = when (languageCode) {
        "ta" -> "செல்லுபடியான மின்னஞ்சலை உள்ளிடவும்"
        "hi" -> "मान्य ईमेल दर्ज करें"
        "te" -> "దయచేసి సరైన ఇమెయిల్ చిరునామా ఇవ్వండి"
        "kn" -> "ದಯವಿಟ್ಟು ಸರಿಯಾದ ಇಮೇಲ್ ವಿಳಾಸ ನಮೂದಿಸಿ"
        "ml" -> "ദയവായി ശരിയായ ഇമെയിൽ വിലാസം നൽകുക"
        else -> "Please enter a valid email address"
    }

    fun invalidCode(): String = when (languageCode) {
        "ta" -> "குறியீடு 4-8 இலக்கங்களாக இருக்க வேண்டும்"
        "hi" -> "कोड 4-8 अंकों का होना चाहिए"
        "te" -> "కోడ్ 4–8 అంకెలు ఉండాలి"
        "kn" -> "ಕೋಡ್ 4–8 ಅಂಕಿಗಳಾಗಿರಬೇಕು"
        "ml" -> "കോഡ് 4–8 അക്കങ്ങൾ ആയിരിക്കണം"
        else -> "Code must be 4–8 digits"
    }

    fun agreeTerms(): String = when (languageCode) {
        "ta" -> "சேவை விதிமுறைகளுக்கு நான் ஒப்புக்கொள்கிறேன்"
        "hi" -> "मैं सेवा की शर्तों से सहमत हूँ"
        "te" -> "సేవా నిబంధనలకు నేను అంగీకరిస్తున్నాను"
        "kn" -> "ಸೇವಾ ನಿಯಮಗಳಿಗೆ ನಾನು ಒಪ್ಪುತ್ತೇನೆ"
        "ml" -> "സേവന നിബന്ധനകൾ ഞാൻ അംഗീകരിക്കുന്നു"
        else -> "I agree to Terms of Service"
    }

    fun agreePrivacy(): String = when (languageCode) {
        "ta" -> "தனியுரிமைக் கொள்கைக்கு நான் ஒப்புக்கொள்கிறேன்"
        "hi" -> "मैं गोपनीयता नीति से सहमत हूँ"
        "te" -> "గోప్యతా విధానానికి నేను అంగీకరిస్తున్నాను"
        "kn" -> "ಗೌಪ್ಯತಾ ನೀತಿಗೆ ನಾನು ಒಪ್ಪುತ್ತೇನೆ"
        "ml" -> "സ്വകാര്യതാ നയം ഞാൻ അംഗീകരിക്കുന്നു"
        else -> "I agree to Privacy Policy"
    }

    fun requiredForNewAccounts(): String = when (languageCode) {
        "ta" -> "புதிய கணக்குகளுக்கு தேவை"
        "hi" -> "नए खातों के लिए आवश्यक"
        "te" -> "కొత్త ఖాతాలకు అవసరం"
        "kn" -> "ಹೊಸ ಖಾತೆಗಳಿಗೆ ಅಗತ್ಯ"
        "ml" -> "പുതിയ അക്കൗണ്ടുകൾക്ക് ആവശ്യമാണ്"
        else -> "Required for new accounts"
    }

    fun acceptTerms(): String = when (languageCode) {
        "ta" -> "சேவை விதிமுறைகளை ஏற்கிறேன்"
        "hi" -> "मैं सेवा की शर्तें स्वीकार करता/करती हूँ"
        "te" -> "సేవా నిబంధనలను నేను అంగీకరిస్తున్నాను"
        "kn" -> "ಸೇವಾ ನಿಯಮಗಳನ್ನು ನಾನು ಸ್ವೀಕರಿಸುತ್ತೇನೆ"
        "ml" -> "സേവന നിബന്ധനകൾ ഞാൻ സ്വീകരിക്കുന്നു"
        else -> "I accept the Terms of Service"
    }

    fun acceptPrivacy(): String = when (languageCode) {
        "ta" -> "தனியுரிமைக் கொள்கையை ஏற்கிறேன்"
        "hi" -> "मैं गोपनीयता नीति स्वीकार करता/करती हूँ"
        "te" -> "గోప్యతా విధానాన్ని నేను అంగీకరిస్తున్నాను"
        "kn" -> "ಗೌಪ್ಯತಾ ನೀತಿಯನ್ನು ನಾನು ಸ್ವೀಕರಿಸುತ್ತೇನೆ"
        "ml" -> "സ്വകാര്യതാ നയം ഞാൻ സ്വീകരിക്കുന്നു"
        else -> "I accept the Privacy Policy"
    }

    fun parentalAttestation(): String = when (languageCode) {
        "ta" -> "நான் பிரதான பாதுகாவலர்/பெற்றோர் மற்றும் 18 வயதுக்கு மேற்பட்டவர்"
        "hi" -> "मैं अभिभावक/संरक्षक हूं और 18 वर्ष से अधिक का हूं"
        "te" -> "నేను తల్లిదండ్రి లేదా సంరక్షకుడిని, నాకు కనీసం 18 సంవత్సరాలు"
        "kn" -> "ನಾನು ಪೋಷಕ ಅಥವಾ ರಕ್ಷಕ, ಮತ್ತು ಕನಿಷ್ಠ 18 ವರ್ಷ ವಯಸ್ಸಿನವನು/ಳು"
        "ml" -> "ഞാൻ രക്ഷിതാവ് അല്ലെങ്കിൽ സംരക്ഷകനാണ്, എനിക്ക് കുറഞ്ഞത് 18 വയസ്സുണ്ട്"
        else -> "I am the parent or guardian and am at least 18 years old"
    }

    fun enterOtp(): String = when (languageCode) {
        "ta" -> "OTP உள்ளிடவும்"
        "hi" -> "OTP दर्ज करें"
        "te" -> "OTP నమోదు చేయండి"
        "kn" -> "OTP ನಮೂದಿಸಿ"
        "ml" -> "OTP നൽകുക"
        else -> "Enter OTP"
    }

    fun noChildrenYet(): String = when (languageCode) {
        "ta" -> "இன்னும் குழந்தைகள் இல்லை"
        "hi" -> "अभी तक कोई बच्चा नहीं जोड़ा गया"
        "te" -> "ఇంకా పిల్లలను చేర్చలేదు"
        "kn" -> "ಇನ್ನೂ ಮಕ್ಕಳನ್ನು ಸೇರಿಸಿಲ್ಲ"
        "ml" -> "ഇതുവരെ കുട്ടികളെ ചേർത്തിട്ടില്ല"
        else -> "No children yet"
    }

    fun addFirstChildPrompt(): String = when (languageCode) {
        "ta" -> "தொடங்குவதற்கு உங்கள் முதல் குழந்தையைச் சேர்க்கவும்."
        "hi" -> "शुरू करने के लिए अपना पहला बच्चा जोड़ें"
        "te" -> "మొదలుపెట్టడానికి మీ మొదటి పిల్లను చేర్చండి"
        "kn" -> "ಪ್ರಾರಂಭಿಸಲು ನಿಮ್ಮ ಮೊದಲ ಮಗುವನ್ನು ಸೇರಿಸಿ"
        "ml" -> "തുടങ്ങാൻ നിങ്ങളുടെ ആദ്യ കുട്ടിയെ ചേർക്കുക"
        else -> "Add your first child to get started"
    }

    fun useVoiceForStories(): String = when (languageCode) {
        "ta" -> "தனிப்பட்ட கதைகளுக்கு உங்கள் குரலைப் பயன்படுத்துங்கள்"
        "hi" -> "व्यक्तिगत कहानियों के लिए अपनी आवाज़ का उपयोग करें"
        "te" -> "వ్యక్తిగత కథల కోసం మీ గొంతును వాడండి"
        "kn" -> "ವೈಯಕ್ತಿಕ ಕಥೆಗಳಿಗೆ ನಿಮ್ಮ ಧ್ವನಿ ಬಳಸಿ"
        "ml" -> "വ്യക്തിഗത കഥകൾക്കായി നിങ്ങളുടെ ശബ്ദം ഉപയോഗിക്കുക"
        else -> "Use your voice for personalized stories"
    }

    fun recordingSaved(): String = when (languageCode) {
        "ta" -> "உங்கள் குரல் சேமிக்கப்பட்டது!"
        "hi" -> "आपकी आवाज़ सहेज ली गई!"
        "te" -> "మీ గొంతు సేవ్ అయింది!"
        "kn" -> "ನಿಮ್ಮ ಧ್ವನಿ ಉಳಿಸಲಾಗಿದೆ!"
        "ml" -> "നിങ്ങളുടെ ശബ്ദം സേവ് ചെയ്തു!"
        else -> "Your voice is saved!"
    }

    fun noVoiceProfiles(): String = when (languageCode) {
        "ta" -> "இன்னும் குரல் சுயவிவரங்கள் இல்லை"
        "hi" -> "अभी तक कोई आवाज़ प्रोफ़ाइल नहीं"
        "te" -> "ఇంకా వాయిస్ ప్రొఫైల్‌లు లేవు"
        "kn" -> "ಇನ್ನೂ ಧ್ವನಿ ಪ್ರೊಫೈಲ್‌ಗಳಿಲ್ಲ"
        "ml" -> "ഇതുവരെ ശബ്ദ പ്രൊഫൈലുകളില്ല"
        else -> "No voice profiles yet"
    }

    fun uploadVoiceToGetStarted(): String = when (languageCode) {
        "ta" -> "தொடங்க குரல் பதிவேற்றம் செய்யுங்கள்"
        "hi" -> "शुरू करने के लिए अपनी आवाज़ अपलोड करें"
        "te" -> "మొదలుపెట్టడానికి మీ వాయిస్‌ను అప్‌లోడ్ చేయండి"
        "kn" -> "ಪ್ರಾರಂಭಿಸಲು ನಿಮ್ಮ ಧ್ವನಿಯನ್ನು ಅಪ್‌ಲೋಡ್ ಮಾಡಿ"
        "ml" -> "തുടങ്ങാൻ നിങ്ങളുടെ ശബ്ദം അപ്‌ലോഡ് ചെയ്യുക"
        else -> "Upload your voice to get started"
    }

    fun minCharacters(): String = when (languageCode) {
        "ta" -> "குறைந்தபட்சம் 8 எழுத்துக்கள்"
        "hi" -> "कम से कम 8 अक्षर"
        "te" -> "కనీసం 8 అక్షరాలు"
        "kn" -> "ಕನಿಷ್ಠ 8 ಅಕ್ಷರಗಳು"
        "ml" -> "കുറഞ്ഞത് 8 അക്ഷരങ്ങൾ"
        else -> "Min 8 characters"
    }

    fun createAccountSafe(): String = when (languageCode) {
        "ta" -> "கணக்கு உருவாக்குங்கள் • குடும்பங்களுக்கு பாதுகாப்பானது"
        "hi" -> "खाता बनाएँ • परिवारों के लिए सुरक्षित"
        "te" -> "ఖాతా సృష్టించండి • కుటుంబాలకు సురక్షితం"
        "kn" -> "ಖಾತೆ ರಚಿಸಿ • ಕುಟುಂಬಗಳಿಗೆ ಸುರಕ್ಷಿತ"
        "ml" -> "അക്കൗണ്ട് ഉണ്ടാക്കുക • കുടുംബങ്ങൾക്ക് സുരക്ഷിതം"
        else -> "Create an account • Safe for families"
    }

    fun storiesSparkImagination(): String = when (languageCode) {
        "ta" -> "கற்பனையைத் தூண்டும் கதைகள் • குழந்தைகளுக்கு பாதுகாப்பானது"
        "hi" -> "कल्पना जगाने वाली कहानियाँ • बच्चों के लिए सुरक्षित"
        "te" -> "ఊహలకు రెక్కలిచ్చే కథలు • పిల్లలకు సురక్షితం"
        "kn" -> "ಕಲ್ಪನೆಗೆ ರೆಕ್ಕೆ ಕೊಡುವ ಕಥೆಗಳು • ಮಕ್ಕಳಿಗೆ ಸುರಕ್ಷಿತ"
        "ml" -> "ഭാവനയുണർത്തുന്ന കഥകൾ • കുട്ടികൾക്ക് സുരക്ഷിതം"
        else -> "Stories that spark imagination • Safe for kids"
    }

    fun sleepTimer(): String = when (languageCode) {
        "ta" -> "தூக்க நேர அமைப்பி"
        "hi" -> "स्लीप टाइमर"
        "te" -> "నిద్ర టైమర్"
        "kn" -> "ನಿದ್ರೆ ಟೈಮರ್"
        "ml" -> "ഉറക്ക ടൈമർ"
        else -> "Sleep timer"
    }

    fun sleepTimerHint(): String = when (languageCode) {
        "ta" -> "எத்தனை நிமிடங்களுக்குப் பிறகு நிறுத்தவும்"
        "hi" -> "इतनी देर बाद प्लेबैक रोकें"
        "te" -> "ఇంత సమయం తర్వాత ఆపండి"
        "kn" -> "ಇಷ್ಟು ಸಮಯದ ನಂತರ ಪ್ಲೇ ನಿಲ್ಲಿಸಿ"
        "ml" -> "ഇതിനുശേഷം പ്ലേ നിർത്തുക"
        else -> "Stop playback after"
    }

    fun cancelTimer(): String = when (languageCode) {
        "ta" -> "நதூக்க நேர அமைப்பியை ரத்து செய்"
        "hi" -> "टाइमर रद्द करें"
        "te" -> "టైమర్ రద్దు చేయండి"
        "kn" -> "ಟೈಮರ್ ರದ್ದುಮಾಡಿ"
        "ml" -> "ടൈമർ റദ്ദാക്കുക"
        else -> "Cancel timer"
    }

    fun premiumVoiceTitle(): String = when (languageCode) {
        "ta" -> "பிரீமியம் குரல்"
        "hi" -> "प्रीमियम आवाज़"
        "te" -> "ప్రీమియం వాయిస్"
        "kn" -> "ಪ್ರೀಮಿಯಂ ಧ್ವನಿ"
        "ml" -> "പ്രീമിയം ശബ്ദം"
        else -> "Premium Voice"
    }

    fun recordYourVoiceNow(): String = when (languageCode) {
        "ta" -> "உங்கள் குரலை இப்போது பதிவு செய்யுங்கள்"
        "hi" -> "अभी अपनी आवाज़ रिकॉर्ड करें"
        "te" -> "ఇప్పుడే మీ గొంతును రికార్డ్ చేయండి"
        "kn" -> "ಈಗಲೇ ನಿಮ್ಮ ಧ್ವನಿ ರೆಕಾರ್ಡ್ ಮಾಡಿ"
        "ml" -> "ഇപ്പോൾ നിങ്ങളുടെ ശബ്ദം റെക്കോർഡ് ചെയ്യുക"
        else -> "Record your voice now"
    }

    /** In-player option: record voice for this story (then clone). */
    fun recordVoiceForThisStory(): String = when (languageCode) {
        "ta" -> "இந்த கதைக்கு குரல் பதிவு செய்"
        "hi" -> "इस कहानी के लिए आवाज़ रिकॉर्ड करें"
        "te" -> "ఈ కథ కోసం గొంతును రికార్డ్ చేయండి"
        "kn" -> "ಈ ಕಥೆಗೆ ಧ್ವನಿ ರೆಕಾರ್ಡ್ ಮಾಡಿ"
        "ml" -> "ഈ കഥയ്ക്കായി ശബ്ദം റെക്കോർഡ് ചെയ്യുക"
        else -> "Record voice for this story"
    }

    /** In-player option: upload an audio file as family voice for this story. */
    fun uploadAudioForThisStory(): String = when (languageCode) {
        "ta" -> "இந்த கதைக்கு ஆடியோ பதிவேற்று"
        "hi" -> "इस कहानी के लिए ऑडियो अपलोड करें"
        "te" -> "ఈ కథ కోసం ఆడియో అప్‌లోడ్ చేయండి"
        "kn" -> "ಈ ಕಥೆಗೆ ಆಡಿಯೋ ಅಪ್‌ಲೋಡ್ ಮಾಡಿ"
        "ml" -> "ഈ കഥയ്ക്കായി ഓഡിയോ അപ്‌ലോഡ് ചെയ്യുക"
        else -> "Upload audio for this story"
    }

    /** Shown on story screen when user has no cloned voice; opens voice upload to create a profile. */
    fun uploadVoiceToCreateMyVoice(): String = when (languageCode) {
        "ta" -> "குரல் பதிவேற்றி என் குரலை உருவாக்கு"
        "hi" -> "आवाज़ अपलोड करके अपनी आवाज़ बनाएं"
        "te" -> "నా వాయిస్ తయారుచేయడానికి గొంతును అప్‌లోడ్ చేయండి"
        "kn" -> "ನನ್ನ ಧ್ವನಿ ರಚಿಸಲು ಧ್ವನಿ ಅಪ್‌ಲೋಡ್ ಮಾಡಿ"
        "ml" -> "എന്റെ ശബ്ദം ഉണ്ടാക്കാൻ ശബ്ദം അപ്‌ലോഡ് ചെയ്യുക"
        else -> "Upload voice to create my voice"
    }

    /** CTA after voice clone success: add avatar if they have credits. */
    fun addAvatarAfterVoice(): String = when (languageCode) {
        "ta" -> "உங்கள் படத்தைச் சேர்த்து கதைகளை உயிர்ப்பிக்கவும்"
        "hi" -> "अपनी फोटो जोड़ें और कहानियों को जीवंत करें"
        "te" -> "మీ ఫోటో చేర్చండి — కథలకు ప్రాణం పోయండి"
        "kn" -> "ನಿಮ್ಮ ಫೋಟೋ ಸೇರಿಸಿ — ಕಥೆಗಳಿಗೆ ಜೀವ ತುಂಬಿ"
        "ml" -> "നിങ്ങളുടെ ഫോട്ടോ ചേർക്കൂ — കഥകൾക്ക് ജീവൻ നൽകൂ"
        else -> "Add your photo — bring stories to life"
    }

    fun tapToStartRecording(): String = when (languageCode) {
        "ta" -> "பதிவைத் தொடங்க கிளிக் செய்யுங்கள்"
        "hi" -> "रिकॉर्डिंग शुरू करने के लिए टैप करें"
        "te" -> "రికార్డింగ్ మొదలుపెట్టడానికి నొక్కండి"
        "kn" -> "ರೆಕಾರ್ಡಿಂಗ್ ಆರಂಭಿಸಲು ಟ್ಯಾಪ್ ಮಾಡಿ"
        "ml" -> "റെക്കോർഡിംഗ് തുടങ്ങാൻ തൊടൂ"
        else -> "Tap to start recording"
    }

    fun tapToStopRecording(): String = when (languageCode) {
        "ta" -> "நிறுத்த கிளிக் செய்யுங்கள்"
        "hi" -> "रोकने के लिए टैप करें"
        "te" -> "రికార్డింగ్ ఆపడానికి నొక్కండి"
        "kn" -> "ರೆಕಾರ್ಡಿಂಗ್ ನಿಲ್ಲಿಸಲು ಟ್ಯಾಪ್ ಮಾಡಿ"
        "ml" -> "റെക്കോർഡിംഗ് നിർത്താൻ തൊടൂ"
        else -> "Tap to stop recording"
    }

    fun uploading(): String = when (languageCode) {
        "ta" -> "பதிவேற்றுகிறது..."
        "hi" -> "अपलोड हो रहा है..."
        "te" -> "అప్‌లోడ్ అవుతోంది..."
        "kn" -> "ಅಪ್‌ಲೋಡ್ ಆಗುತ್ತಿದೆ..."
        "ml" -> "അപ്‌ലോഡ് ചെയ്യുന്നു..."
        else -> "Uploading..."
    }

    fun useThisRecording(): String = when (languageCode) {
        "ta" -> "இந்த பதிவைப் பயன்படுத்து"
        "hi" -> "इस रिकॉर्डिंग का उपयोग करें"
        "te" -> "ఈ రికార్డింగ్ వాడండి"
        "kn" -> "ಈ ರೆಕಾರ್ಡಿಂಗ್ ಬಳಸಿ"
        "ml" -> "ഈ റെക്കോർഡിംഗ് ഉപയോഗിക്കുക"
        else -> "Use this recording"
    }

    fun useThisVoiceForStory(): String = when (languageCode) {
        "ta" -> "இந்த கதைக்கு இந்த குரலைப் பயன்படுத்தவா?"
        "hi" -> "क्या इस कहानी के लिए यह आवाज़ उपयोग करें?"
        "te" -> "ఈ కథకు ఈ గొంతును వాడాలా?"
        "kn" -> "ಈ ಕಥೆಗೆ ಈ ಧ್ವನಿ ಬಳಸಬೇಕೆ?"
        "ml" -> "ഈ കഥയ്ക്ക് ഈ ശബ്ദം ഉപയോഗിക്കണോ?"
        else -> "Use this voice for this story?"
    }

    fun useThisVoice(): String = when (languageCode) {
        "ta" -> "இந்த குரலைப் பயன்படுத்து"
        "hi" -> "यह आवाज़ उपयोग करें"
        "te" -> "ఈ గొంతును వాడండి"
        "kn" -> "ಈ ಧ್ವನಿ ಬಳಸಿ"
        "ml" -> "ഈ ശബ്ദം ഉപയോഗിക്കുക"
        else -> "Use this voice"
    }

    fun uploadYourVoiceForStory(): String = when (languageCode) {
        "ta" -> "இந்தக் கதைக்கு உங்கள் குரலைப் பதிவேற்றுங்கள்"
        "hi" -> "इस कहानी के लिए अपनी आवाज़ अपलोड करें"
        "te" -> "ఈ కథ కోసం మీ గొంతును అప్‌లోడ్ చేయండి"
        "kn" -> "ಈ ಕಥೆಗೆ ನಿಮ್ಮ ಧ್ವನಿ ಅಪ್‌ಲೋಡ್ ಮಾಡಿ"
        "ml" -> "ഈ കഥയ്ക്കായി നിങ്ങളുടെ ശബ്ദം അപ്‌ലോഡ് ചെയ്യുക"
        else -> "Upload your voice for this story"
    }

    fun familyVoiceUploaded(): String = when (languageCode) {
        "ta" -> "உங்கள் குரல் சேமிக்கப்பட்டது!"
        "hi" -> "आपकी आवाज़ सेव हो गई!"
        "te" -> "మీ గొంతు సేవ్ చేయబడింది!"
        "kn" -> "ನಿಮ್ಮ ಧ್ವನಿ ಉಳಿಸಲಾಗಿದೆ!"
        "ml" -> "നിങ്ങളുടെ ശബ്ദം സേവ് ചെയ്തു!"
        else -> "Your voice has been saved!"
    }

    fun preferredNarrationVoice(): String = when (languageCode) {
        "ta" -> "விரும்பிய கதை குரல்"
        "hi" -> "पसंदीदा कहानी आवाज़"
        "te" -> "ఇష్టమైన కథ గొంతు"
        "kn" -> "ಇಷ್ಟದ ಕಥೆ ಧ್ವನಿ"
        "ml" -> "ഇഷ്ടപ്പെട്ട കഥാ ശബ്ദം"
        else -> "Preferred story voice"
    }

    fun useVoiceGloballyHint(): String = when (languageCode) {
        "ta" -> "அனைத்து கதைகளுக்கும் பயன்படுத்தப்படும்"
        "hi" -> "सभी कहानियों के लिए लागू होगा"
        "te" -> "అన్ని కథలకూ వర్తిస్తుంది"
        "kn" -> "ಎಲ್ಲಾ ಕಥೆಗಳಿಗೆ ಅನ್ವಯಿಸಲಾಗಿದೆ"
        "ml" -> "എല്ലാ കഥകൾക്കും ബാധകം"
        else -> "Applied to all stories"
    }

    /**
     * User-facing label for voice options (story screen, settings).
     * Naming: "Default" = system; "My voice" = user's own (family or cloned); premium = name + ★.
     */
    fun voiceLabel(voiceProfile: String, isPremium: Boolean = false): String {
        val base = when (voiceProfile.lowercase()) {
            "default" -> when (languageCode) {
                "ta" -> "இயல்புநிலை"
                "hi" -> "डिफ़ॉल्ट"
                "te" -> "డిఫాల్ట్"
                "kn" -> "ಡೀಫಾಲ್ಟ್"
                "ml" -> "സ്ഥിരം"
                else -> "Default"
            }
            "family" -> myVoiceLabel()
            else -> when {
                voiceProfile.startsWith("cloned:") -> myVoiceLabel()
                else -> voiceProfile.replaceFirstChar { it.uppercase() }
            }
        }
        return base + if (isPremium) " ★" else ""
    }

    /** Single label for user's own voice (family or cloned); aligns with "My voice & Avatar" tab. */
    fun myVoiceLabel(): String = when (languageCode) {
        "ta" -> "என் குரல்"
        "hi" -> "मेरी आवाज़"
        "te" -> "నా గొంతు"
        "kn" -> "ನನ್ನ ಧ್ವನಿ"
        "ml" -> "എന്റെ ശബ്ദം"
        else -> "My voice"
    }

    /** Story play screen: single menu option – default narrator voice. */
    fun playScreenDefaultVoice(): String = when (languageCode) {
        "ta" -> "இயல்பு குரல்"
        "hi" -> "डिफ़ॉल्ट आवाज़"
        "te" -> "డిఫాల్ట్ వాయిస్"
        "kn" -> "ಡೀಫಾಲ್ಟ್ ಧ್ವನಿ"
        "ml" -> "സ്ഥിരം ശബ്ദം"
        else -> "Default Voice"
    }

    /** Story play screen: single menu option – play in my voice; if missing, navigates to record/upload. */
    fun playScreenMyVoice(): String = when (languageCode) {
        "ta" -> "என் குரல்"
        "hi" -> "मेरी आवाज़"
        "te" -> "నా వాయిస్"
        "kn" -> "ನನ್ನ ಧ್ವನಿ"
        "ml" -> "എന്റെ ശബ്ദം"
        else -> "My Voice"
    }

    /** Story play screen: single menu option – play with my avatar; if missing, navigates to voice + photo setup. */
    fun playScreenAvatar(): String = when (languageCode) {
        "ta" -> "அவதாரம்"
        "hi" -> "अवतार"
        "te" -> "అవతార్"
        "kn" -> "ಅವತಾರ"
        "ml" -> "അവതാർ"
        else -> "Avatar"
    }

    /** My voice menu: add first cloned voice when none exist. */
    fun playScreenUploadRecordVoice(): String = when (languageCode) {
        "ta" -> "பதிவு / வாக்கைப் பதிவு செய்யுங்கள்"
        "hi" -> "रिकॉर्ड / अपनी आवाज़ अपलोड करें"
        "te" -> "వాయిస్ అప్‌లోడ్ / రికార్డ్ చేయండి"
        "kn" -> "ಧ್ವನಿ ಅಪ್‌ಲೋಡ್ / ರೆಕಾರ್ಡ್ ಮಾಡಿ"
        "ml" -> "ശബ്ദം അപ്‌ലോഡ് / റെക്കോർഡ് ചെയ്യുക"
        else -> "Upload / Record voice"
    }

    /** My voice menu: add another cloned voice when under max (5). */
    fun playScreenUploadRecordAnotherVoice(): String = when (languageCode) {
        "ta" -> "மற்றொரு குரலைப் பதிவு செய்யுங்கள்"
        "hi" -> "दूसरी आवाज़ रिकॉर्ड / अपलोड करें"
        "te" -> "మరో వాయిస్ అప్‌లోడ్ / రికార్డ్ చేయండి"
        "kn" -> "ಇನ್ನೊಂದು ಧ್ವನಿ ಅಪ್‌ಲೋಡ್ / ರೆಕಾರ್ಡ್ ಮಾಡಿ"
        "ml" -> "മറ്റൊരു ശബ്ദം അപ്‌ലോഡ് / റെക്കോർഡ് ചെയ്യുക"
        else -> "Upload / Record another voice"
    }

    /** Bottom sheet section header – list of cloned voices. */
    fun playScreenYourVoices(): String = when (languageCode) {
        "ta" -> "உங்கள் குரல்கள்"
        "hi" -> "आपकी आवाज़ें"
        "te" -> "మీ వాయిస్‌లు"
        "kn" -> "ನಿಮ್ಮ ಧ್ವನಿಗಳು"
        "ml" -> "നിങ്ങളുടെ ശബ്ദങ്ങൾ"
        else -> "Your voices"
    }

    /** Bottom sheet section header – list of avatar images. */
    fun playScreenYourAvatars(): String = when (languageCode) {
        "ta" -> "உங்கள் அவதாரங்கள்"
        "hi" -> "आपके अवतार"
        "te" -> "మీ అవతార్‌లు"
        "kn" -> "ನಿಮ್ಮ ಅವತಾರಗಳು"
        "ml" -> "നിങ്ങളുടെ അവതാറുകൾ"
        else -> "Your avatars"
    }

    /** Bottom sheet: upload new avatar when under max (5). */
    fun playScreenUploadAvatar(): String = when (languageCode) {
        "ta" -> "அவதாரம் பதிவேற்றம்"
        "hi" -> "अवतार अपलोड करें"
        "te" -> "అవతార్ అప్‌లోడ్ చేయండి"
        "kn" -> "ಅವತಾರ ಅಪ್‌ಲೋಡ್ ಮಾಡಿ"
        "ml" -> "അവതാർ അപ്‌ലോഡ് ചെയ്യുക"
        else -> "Upload Avatar"
    }

    /** Audio is being prepared/generated; shown while stream URL is fetched or backend generates narration. */
    fun preparingAudio(): String = when (languageCode) {
        "ta" -> "ஒலி தயார் செய்யப்படுகிறது..."
        "hi" -> "ऑडियो तैयार हो रहा है..."
        "te" -> "ఆడియో సిద్ధం అవుతోంది..."
        "kn" -> "ಆಡಿಯೋ ಸಿದ್ಧವಾಗುತ್ತಿದೆ..."
        "ml" -> "ഓഡിയോ തയ്യാറാക്കുന്നു..."
        else -> "Preparing audio..."
    }

    /** Audio failed to load; shown with Retry when stream URL or playback fails. */
    fun audioLoadFailed(): String = when (languageCode) {
        "ta" -> "ஒலி ஏற்றப்படவில்லை"
        "hi" -> "ऑडियो लोड नहीं हो पाया"
        "te" -> "ఆడియో లోడ్ కాలేదు"
        "kn" -> "ಆಡಿಯೋ ಲೋಡ್ ಆಗಲಿಲ್ಲ"
        "ml" -> "ഓഡിയോ ലോഡ് ആയില്ല"
        else -> "Audio couldn't load"
    }

    /** Shown briefly when narrative scene advances on Learn stories (optional family pause). */
    fun playerReflectionCue(): String = when (languageCode) {
        "ta" -> "புதிய காட்சி — விரும்பினால் ஒரு நிமிடம் இடைநிறுத்தி பகிர்ந்து கொள்ளுங்கள்."
        "hi" -> "नया दृश्य — चाहें तो रोककर एक साथ बात करें।"
        "te" -> "కొత్త సన్నివేశం — కాసేపు కలిసి మాట్లాడుకోవాలంటే ఆపండి."
        "kn" -> "ಹೊಸ ದೃಶ್ಯ — ಸ್ವಲ್ಪ ಹೊತ್ತು ಒಟ್ಟಿಗೆ ಮಾತನಾಡಬೇಕೆಂದರೆ ವಿರಾಮ ಕೊಡಿ."
        "ml" -> "പുതിയ രംഗം — ഒരു നിമിഷം ഒരുമിച്ച് സംസാരിക്കണമെങ്കിൽ നിർത്താം."
        else -> "New scene — pause if you’d like to chat together for a moment."
    }

    /** Avatar video is being generated; shown while backend prepares talking-head video. */
    fun playScreenAvatarGenerating(): String = when (languageCode) {
        "ta" -> "அவதாரம் (உருவாகுகிறது...)"
        "hi" -> "अवतार (बन रहा है...)"
        "te" -> "అవతార్ (తయారవుతోంది…)"
        "kn" -> "ಅವತಾರ (ರಚನೆಯಾಗುತ್ತಿದೆ…)"
        "ml" -> "അവതാർ (തയ്യാറാക്കുന്നു…)"
        else -> "Avatar (generating…)"
    }

    /** Avatar video generation failed; fallback to voice only. */
    fun playScreenAvatarTrouble(): String = when (languageCode) {
        "ta" -> "அவதாரம் தடை"
        "hi" -> "अवतार समस्या"
        "te" -> "అవతార్ (కొంచెం ఇబ్బంది)"
        "kn" -> "ಅವತಾರ (ಸ್ವಲ್ಪ ತೊಂದರೆ ಇದೆ)"
        "ml" -> "അവതാർ (ചെറിയ പ്രശ്നം)"
        else -> "Avatar (having trouble)"
    }

    fun premiumVoiceMessage(): String = when (languageCode) {
        "ta" -> "பிரீமியம் குரலைப் பயன்படுத்த சந்தாவை மேம்படுத்தவும்."
        "hi" -> "प्रीमियम आवाज़ के लिए अपना सब्सक्रिप्शन अपग्रेड करें।"
        "te" -> "ప్రీమియం వాయిస్‌లు వాడటానికి మీ సబ్‌స్క్రిప్షన్‌ను అప్‌గ్రేడ్ చేయండి."
        "kn" -> "ಪ್ರೀಮಿಯಂ ಧ್ವನಿಗಳನ್ನು ಬಳಸಲು ನಿಮ್ಮ ಚಂದಾದಾರಿಕೆಯನ್ನು ಅಪ್‌ಗ್ರೇಡ್ ಮಾಡಿ."
        "ml" -> "പ്രീമിയം ശബ്ദങ്ങൾ ഉപയോഗിക്കാൻ സബ്സ്ക്രിപ്ഷൻ അപ്ഗ്രേഡ് ചെയ്യുക."
        else -> "Upgrade your subscription to use premium voices."
    }

    fun avatarUpload(): String = when (languageCode) {
        "ta" -> "கதை சொல்லும் அவதாரம் \n(சொந்தப் புகைப்படம்)"
        "hi" -> "कहानी सुनाने वाला अवतार"
        "te" -> "కథ చెప్పే అవతార్"
        "kn" -> "ಕಥೆ ಹೇಳುವ ಅವತಾರ"
        "ml" -> "കഥ പറയുന്ന അവതാർ"
        else -> "Storytelling Avatar"
    }

    /** Short tab label for bottom nav — one word to avoid overlap */
    fun tabStoryTellingAvatar(): String = when (languageCode) {
        "ta" -> "அவதாரம்"
        "hi" -> "अवतार"
        "te" -> "అవతార్"
        "kn" -> "ಅವತಾರ"
        "ml" -> "അവതാർ"
        else -> "Avatar"
    }

    /** Short tab label for bottom nav */
    fun tabVoiceUpload(): String = when (languageCode) {
        "ta" -> "குரல்"
        "hi" -> "आवाज़"
        "te" -> "వాయిస్"
        "kn" -> "ಧ್ವನಿ"
        "ml" -> "ശബ്ദം"
        else -> "Voice"
    }

    /** Combined tab label: My voice & Avatar (replaces separate Voice / Avatar tabs). */
    fun tabMyVoiceAndAvatar(): String = when (languageCode) {
        "ta" -> "குரல் & அவதாரம்"
        "hi" -> "आवाज़ और अवतार"
        "te" -> "నా వాయిస్ & అవతార్"
        "kn" -> "ನನ್ನ ಧ್ವನಿ & ಅವತಾರ"
        "ml" -> "എന്റെ ശബ്ദവും അവതാറും"
        else -> "My voice & Avatar"
    }

    fun avatarScreenHeadline(): String = when (languageCode) {
        "ta" -> "உங்கள் முகம் கதைசொல்லியாக மாறும்"
        "hi" -> "आपका चेहरा कहानी सुनाएगा"
        "te" -> "మీ ముఖమే కథ చెబుతుంది"
        "kn" -> "ನಿಮ್ಮ ಮುಖವೇ ಕಥೆಗಾರ"
        "ml" -> "നിങ്ങളുടെ മുഖം കഥ പറയും"
        else -> "Your face becomes the storyteller"
    }

    fun avatarScreenSubline(): String = when (languageCode) {
        "ta" -> "படம் பதிவேற்றுங்கள் — கதைகள் உங்கள் குரலில், உங்கள் தோற்றத்தில்"
        "hi" -> "फोटो अपलोड करें — कहानियाँ आपकी आवाज़ और चेहरे में"
        "te" -> "మీ ఫోటో అప్‌లోడ్ చేయండి — మీ గొంతుతో, మీ ముఖంతో కథలు ప్రాణం పోసుకుంటాయి"
        "kn" -> "ನಿಮ್ಮ ಫೋಟೋ ಅಪ್‌ಲೋಡ್ ಮಾಡಿ — ನಿಮ್ಮ ಧ್ವನಿ ಮತ್ತು ಮುಖದಲ್ಲಿ ಕಥೆಗಳು ಜೀವಂತವಾಗುತ್ತವೆ"
        "ml" -> "നിങ്ങളുടെ ഫോട്ടോ അപ്‌ലോഡ് ചെയ്യൂ — നിങ്ങളുടെ ശബ്ദത്തിലും മുഖത്തിലും കഥകൾ ജീവിക്കും"
        else -> "Upload your photo — stories come alive in your voice and your face"
    }

    fun avatarSectionStoriesWithAvatar(): String = when (languageCode) {
        "ta" -> "உங்கள் அவதாரத்துடன் கதைகள்"
        "hi" -> "आपके अवतार वाली कहानियाँ"
        "te" -> "మీ అవతార్‌తో కథలు"
        "kn" -> "ನಿಮ್ಮ ಅವತಾರದೊಂದಿಗೆ ಕಥೆಗಳು"
        "ml" -> "നിങ്ങളുടെ അവതാറുള്ള കഥകൾ"
        else -> "Stories with your avatar"
    }

    fun avatarSectionNoStoriesYet(): String = when (languageCode) {
        "ta" -> "கதை உருவாக்கி, உங்கள் அவதாரத்தை சேர்த்து பார்க்கவும்"
        "hi" -> "कहानी बनाएं और अपना अवतार जोड़ें"
        "te" -> "ఇక్కడ చూడటానికి ఒక కథ సృష్టించి మీ అవతార్‌ను చేర్చండి"
        "kn" -> "ಇಲ್ಲಿ ನೋಡಲು ಒಂದು ಕಥೆ ರಚಿಸಿ ಮತ್ತು ನಿಮ್ಮ ಅವತಾರ ಸೇರಿಸಿ"
        "ml" -> "ഇവിടെ കാണാൻ ഒരു കഥ ഉണ്ടാക്കി നിങ്ങളുടെ അവതാർ ചേർക്കുക"
        else -> "Create a story and add your avatar to see it here"
    }

    fun avatarCtaAddPhoto(): String = when (languageCode) {
        "ta" -> "என் படத்தை சேர் — நான் கதை சொல்லுவேன்"
        "hi" -> "अपनी फोटो जोड़ें — मैं कहानी सुनाऊंगा"
        "te" -> "నా ఫోటో చేర్చండి — నేనే కథ చెబుతాను"
        "kn" -> "ನನ್ನ ಫೋಟೋ ಸೇರಿಸಿ — ನಾನೇ ಕಥೆ ಹೇಳುತ್ತೇನೆ"
        "ml" -> "എന്റെ ഫോട്ടോ ചേർക്കൂ — ഞാൻ കഥ പറയാം"
        else -> "Add my photo — I'll tell the story"
    }

    /** Shown on Avatar card when user has no cloned voice yet. */
    fun avatarCreateVoiceFirst(): String = when (languageCode) {
        "ta" -> "முதலில் உங்கள் குரலை உருவாக்குங்கள்"
        "hi" -> "पहले अपनी आवाज़ बनाएं"
        "te" -> "ముందు మీ వాయిస్ తయారుచేయండి"
        "kn" -> "ಮೊದಲು ನಿಮ್ಮ ಧ್ವನಿ ರಚಿಸಿ"
        "ml" -> "ആദ്യം നിങ്ങളുടെ ശബ്ദം ഉണ്ടാക്കുക"
        else -> "Create your voice first"
    }

    fun voiceScreenHeadline(): String = when (languageCode) {
        "ta" -> "கதைகள் உங்கள் குரலில்"
        "hi" -> "कहानियाँ आपकी आवाज़ में"
        "te" -> "మీ గొంతులో కథలు"
        "kn" -> "ನಿಮ್ಮ ಧ್ವನಿಯಲ್ಲಿ ಕಥೆಗಳು"
        "ml" -> "നിങ്ങളുടെ ശബ്ദത്തിലുള്ള കഥകൾ"
        else -> "Stories in your voice"
    }

    fun voiceScreenSubline(): String = when (languageCode) {
        "ta" -> "உங்கள் குரலைப் பதிவு செய்யுங்கள் — குழந்தைகள் உங்கள் குரலில் கதைகள் கேட்பார்கள்"
        "hi" -> "अपनी आवाज़ रिकॉर्ड करें — बच्चे आपकी आवाज़ में कहानियाँ सुनेंगे"
        "te" -> "మీ గొంతును రికార్డ్ చేయండి — పిల్లలు తమకు ఇష్టమైన గొంతులో కథలు వింటారు"
        "kn" -> "ನಿಮ್ಮ ಧ್ವನಿ ರೆಕಾರ್ಡ್ ಮಾಡಿ — ಮಕ್ಕಳು ತಮಗೆ ಇಷ್ಟವಾದ ಧ್ವನಿಯಲ್ಲಿ ಕಥೆ ಕೇಳುತ್ತಾರೆ"
        "ml" -> "നിങ്ങളുടെ ശബ്ദം റെക്കോർഡ് ചെയ്യൂ — കുട്ടികൾക്ക് ഇഷ്ടമുള്ള ശബ്ദത്തിൽ കഥ കേൾക്കാം"
        else -> "Record your voice — kids hear stories in the voice they love"
    }

    fun voiceSectionStoriesWithYourVoice(): String = when (languageCode) {
        "ta" -> "உங்கள் குரலில் சொல்லப்பட்ட கதைகள்"
        "hi" -> "आपकी आवाज़ में कहानियाँ"
        "te" -> "మీ గొంతుతో కథలు"
        "kn" -> "ನಿಮ್ಮ ಧ್ವನಿಯೊಂದಿಗೆ ಕಥೆಗಳು"
        "ml" -> "നിങ്ങളുടെ ശബ്ദമുള്ള കഥകൾ"
        else -> "Stories with your voice"
    }

    fun voiceSectionNoStoriesYet(): String = when (languageCode) {
        "ta" -> "குரலை சேர்க்கவும், பின்னர் கதைகள் இங்கே தோன்றும்"
        "hi" -> "आवाज़ जोड़ें — यहाँ आपकी आवाज़ वाली कहानियाँ दिखेंगी"
        "te" -> "మీ గొంతును చేర్చండి — మీరు చెప్పే కథలు ఇక్కడ కనిపిస్తాయి"
        "kn" -> "ನಿಮ್ಮ ಧ್ವನಿ ಸೇರಿಸಿ — ನೀವು ಹೇಳುವ ಕಥೆಗಳು ಇಲ್ಲಿ ಕಾಣಿಸುತ್ತವೆ"
        "ml" -> "നിങ്ങളുടെ ശബ്ദം ചേർക്കൂ — നിങ്ങൾ പറയുന്ന കഥകൾ ഇവിടെ കാണാം"
        else -> "Add your voice — stories you narrate will appear here"
    }

    fun voiceCtaCloneYourVoice(): String = when (languageCode) {
        "ta" -> "என் குரலை பதிவு செய் — கதைகள் என் குரலில்"
        "hi" -> "अपनी आवाज़ रिकॉर्ड करें — कहानियाँ मेरी आवाज़ में"
        "te" -> "నా గొంతు రికార్డ్ చేయండి — నా గొంతులో కథలు"
        "kn" -> "ನನ್ನ ಧ್ವನಿ ರೆಕಾರ್ಡ್ ಮಾಡಿ — ನನ್ನ ಧ್ವನಿಯಲ್ಲಿ ಕಥೆಗಳು"
        "ml" -> "എന്റെ ശബ്ദം റെക്കോർഡ് ചെയ്യൂ — എന്റെ ശബ്ദത്തിൽ കഥകൾ"
        else -> "Record my voice — stories in my voice"
    }

    /** Shown when cloned voice was requested but default audio is served (TTS temporarily unavailable). */
    fun voiceFallbackMessage(): String = when (languageCode) {
        "ta" -> "உங்கள் குரல் தற்காலிகமாக கிடைக்கவில்லை — இயல்புநிலை குரலில் இயக்கப்படுகிறது"
        "hi" -> "आपकी आवाज़ अस्थायी रूप से उपलब्ध नहीं — डिफ़ॉल्ट आवाज़ में चल रहा है"
        "te" -> "మీ గొంతు ప్రస్తుతం అందుబాటులో లేదు — డిఫాల్ట్ వాయిస్‌తో ప్లే అవుతోంది"
        "kn" -> "ನಿಮ್ಮ ಧ್ವನಿ ತಾತ್ಕಾಲಿಕವಾಗಿ ಲಭ್ಯವಿಲ್ಲ — ಡೀಫಾಲ್ಟ್ ಧ್ವನಿಯಲ್ಲಿ ಪ್ಲೇ ಆಗುತ್ತಿದೆ"
        "ml" -> "നിങ്ങളുടെ ശബ്ദം തൽക്കാലം ലഭ്യമല്ല — സ്ഥിരം ശബ്ദത്തിൽ പ്ലേ ചെയ്യുന്നു"
        else -> "Your voice is temporarily unavailable — playing with default voice"
    }

    fun tapToUploadAvatar(): String = when (languageCode) {
        "ta" -> "படத்தைப் பதிவேற்ற பட்டனை அழுத்துங்கள்"
        "hi" -> "अपना अवतार अपलोड करने के लिए टैप करें"
        "te" -> "మీ ఫోటో అప్‌లోడ్ చేయడానికి నొక్కండి"
        "kn" -> "ನಿಮ್ಮ ಫೋಟೋ ಅಪ್‌ಲೋಡ್ ಮಾಡಲು ಟ್ಯಾಪ್ ಮಾಡಿ"
        "ml" -> "ഫോട്ടോ അപ്‌ലോഡ് ചെയ്യാൻ തൊടൂ"
        else -> "Tap to upload your photo"
    }

    fun avatarTellsStoriesHint(): String = when (languageCode) {
        "ta" -> "உங்கள் முகம் கதைகளைச் சொல்லும்"
        "hi" -> "आपकी तस्वीर कहानियाँ सुनाएगी"
        "te" -> "మీ ముఖం కథలు చెబుతుంది"
        "kn" -> "ನಿಮ್ಮ ಮುಖವೇ ಕಥೆಗಳನ್ನು ಹೇಳುತ್ತದೆ"
        "ml" -> "നിങ്ങളുടെ മുഖം കഥകൾ പറയും"
        else -> "Your face will tell the stories"
    }

    fun avatarUploadSuccess(): String = when (languageCode) {
        "ta" -> "அவதாரம் சேமிக்கப்பட்டது!"
        "hi" -> "अवतार सेव हो गया!"
        "te" -> "అవతార్ సేవ్ అయింది!"
        "kn" -> "ಅವತಾರ ಉಳಿಸಲಾಗಿದೆ!"
        "ml" -> "അവതാർ സേവ് ചെയ്തു!"
        else -> "Avatar saved!"
    }

    fun removeAvatar(): String = when (languageCode) {
        "ta" -> "அவதாரத்தை அகற்று"
        "hi" -> "अवतार हटाएं"
        "te" -> "అవతార్ తీసివేయండి"
        "kn" -> "ಅವತಾರ ತೆಗೆದುಹಾಕಿ"
        "ml" -> "അവതാർ നീക്കം ചെയ്യുക"
        else -> "Remove avatar"
    }

    fun yourAvatar(): String = when (languageCode) {
        "ta" -> "உங்கள் அவதாரம்"
        "hi" -> "आपका अवतार"
        "te" -> "మీ అవతార్"
        "kn" -> "ನಿಮ್ಮ ಅವತಾರ"
        "ml" -> "നിങ്ങളുടെ അവതാർ"
        else -> "Your avatar"
    }

    /** Label above avatar in story player: this story is narrated with your avatar. */
    fun storyWithYourAvatar(): String = when (languageCode) {
        "ta" -> "உங்கள் அவதாரத்துடன் கதை"
        "hi" -> "आपके अवतार के साथ कहानी"
        "te" -> "మీ అవతార్‌తో కథ"
        "kn" -> "ನಿಮ್ಮ ಅವತಾರದೊಂದಿಗೆ ಕಥೆ"
        "ml" -> "നിങ്ങളുടെ അവതാറുള്ള കഥ"
        else -> "Story with your avatar"
    }

    /** Optional host / brand clip (muted) shown with story audio. */
    fun hostStoryClipSectionLabel(): String = when (languageCode) {
        "ta" -> "சிறப்பு காட்சி"
        "hi" -> "विशेष दृश्य"
        "te" -> "కథలో ఒక క్షణం"
        "kn" -> "ಕಥೆಯ ಕ್ಷಣ"
        "ml" -> "കഥാ നിമിഷം"
        else -> "Story moment"
    }

    /** Avatar menu label on story screen. */
    fun avatarMenuLabel(): String = when (languageCode) {
        "ta" -> "அவதாரம்"
        "hi" -> "अवतार"
        "te" -> "అవతార్"
        "kn" -> "ಅವತಾರ"
        "ml" -> "അവതാർ"
        else -> "Avatar"
    }

    /** Avatar menu: upload photo for storytelling. */
    fun avatarUploadPhoto(): String = when (languageCode) {
        "ta" -> "படம் பதிவேற்று"
        "hi" -> "फोटो अपलोड करें"
        "te" -> "ఫోటో అప్‌లోడ్ చేయండి"
        "kn" -> "ಫೋಟೋ ಅಪ್‌ಲೋಡ್ ಮಾಡಿ"
        "ml" -> "ഫോട്ടോ അപ്‌ലോഡ് ചെയ്യുക"
        else -> "Upload photo"
    }

    fun avatarPremiumRequired(): String = when (languageCode) {
        "ta" -> "கதை சொல்லும் அவதாரத்திற்கு பிரீமியம் தேவை"
        "hi" -> "कहानी अवतार के लिए प्रीमियम चाहिए"
        "te" -> "కథ చెప్పే అవతార్ కోసం ప్రీమియం అవసరం"
        "kn" -> "ಕಥೆ ಹೇಳುವ ಅವತಾರಕ್ಕೆ ಪ್ರೀಮಿಯಂ ಅಗತ್ಯ"
        "ml" -> "കഥ പറയുന്ന അവതാറിന് പ്രീമിയം ആവശ്യമാണ്"
        else -> "Premium required for storytelling avatar"
    }

    /** Avatar card when not entitled: voice + image = Super premium. */
    fun avatarUploadVoiceAndImageSuperPremium(): String = when (languageCode) {
        "ta" -> "குரல் மற்றும் படம் பதிவேற்றுங்கள் (சூப்பர் பிரீமியம்)"
        "hi" -> "आवाज़ और फोटो अपलोड करें (सुपर प्रीमियम)"
        "te" -> "వాయిస్, ఫోటో అప్‌లోడ్ చేయండి (సూపర్ ప్రీమియం)"
        "kn" -> "ಧ್ವನಿ ಮತ್ತು ಫೋಟೋ ಅಪ್‌ಲೋಡ್ ಮಾಡಿ (ಸೂಪರ್ ಪ್ರೀಮಿಯಂ)"
        "ml" -> "ശബ്ദവും ഫോട്ടോയും അപ്‌ലോഡ് ചെയ്യുക (സൂപ്പർ പ്രീമിയം)"
        else -> "Upload voice and photo (Super premium)"
    }

    fun avatarTellsStoriesDescription(): String = when (languageCode) {
        "ta" -> "பிரீமியம் உறுப்பினர்கள் தங்கள் படத்தைப் பதிவேற்றலாம். அந்த முகம் கதைகளைச் சொல்லும் வீடியோவாக மாறும்."
        "hi" -> "प्रीमियम सदस्य अपनी फोटो अपलोड कर सकते हैं। वह चेहरा कहानियाँ सुनाने वाला वीडियो बन जाएगा।"
        "te" -> "ప్రీమియం సభ్యులు తమ ఫోటో అప్‌లోడ్ చేయవచ్చు. వీడియోలలో ఆ ముఖమే కథ చెబుతుంది."
        "kn" -> "ಪ್ರೀಮಿಯಂ ಸದಸ್ಯರು ತಮ್ಮ ಫೋಟೋ ಅಪ್‌ಲೋಡ್ ಮಾಡಬಹುದು. ಆ ಮುಖವೇ ವೀಡಿಯೊಗಳಲ್ಲಿ ಕಥೆಗಾರನಾಗುತ್ತದೆ."
        "ml" -> "പ്രീമിയം അംഗങ്ങൾക്ക് ഫോട്ടോ അപ്‌ലോഡ് ചെയ്യാം. ആ മുഖം വീഡിയോകളിൽ കഥ പറയും."
        else -> "Premium members can upload their photo. That face will become the storyteller in videos."
    }

    fun upgrade(): String = when (languageCode) {
        "ta" -> "மேம்படுத்து"
        "hi" -> "अपग्रेड करें"
        "te" -> "అప్‌గ్రేడ్"
        "kn" -> "ಅಪ್‌ಗ್ರೇಡ್"
        "ml" -> "അപ്ഗ്രേഡ് ചെയ്യുക"
        else -> "Upgrade"
    }

    fun referralCodePlaceholder(): String = when (languageCode) {
        "ta" -> "பரிந்துரை குறியீடு (எ.கா AMAZ5)"
        "hi" -> "रेफरल कोड (जैसे AMAZ5)"
        "te" -> "రిఫరల్ కోడ్ (ఉదా. AMAZ5)"
        "kn" -> "ರೆಫರಲ್ ಕೋಡ್ (ಉದಾ. AMAZ5)"
        "ml" -> "റഫറൽ കോഡ് (ഉദാ. AMAZ5)"
        else -> "Referral code (e.g. AMAZ5)"
    }

    /** Short hint inside the referral code field (codes are typically Latin). */
    fun referralCodeShortHint(): String = "AMAZ5"

    fun applyCode(): String = when (languageCode) {
        "ta" -> "பயன்படுத்து"
        "hi" -> "लागू करें"
        "te" -> "వర్తింపజేయండి"
        "kn" -> "ಅನ್ವಯಿಸಿ"
        "ml" -> "പ്രയോഗിക്കുക"
        else -> "Apply"
    }

    fun referralDiscount(percent: Int, shopName: String): String = when (languageCode) {
        "ta" -> "$percent% தள்ளுபடி — $shopName"
        "hi" -> "$percent% छूट — $shopName"
        "te" -> "$percent% తగ్గింపు — $shopName"
        "kn" -> "$percent% ರಿಯಾಯಿತಿ — $shopName"
        "ml" -> "$percent% കിഴിവ് — $shopName"
        else -> "$percent% off — $shopName"
    }

    fun invalidReferralCode(): String = when (languageCode) {
        "ta" -> "குறியீடு செல்லுபடியாகவில்லை அல்லது காலாவதியானது"
        "hi" -> "कोड अमान्य या समाप्त हो गया"
        "te" -> "కోడ్ సరైనది కాదు లేదా గడువు ముగిసింది"
        "kn" -> "ಕೋಡ್ ಸರಿಯಿಲ್ಲ ಅಥವಾ ಅವಧಿ ಮುಗಿದಿದೆ"
        "ml" -> "കോഡ് ശരിയല്ല അല്ലെങ്കിൽ കാലാവധി കഴിഞ്ഞു"
        else -> "Invalid or expired code"
    }

    fun minutesShort(min: Int): String = when (languageCode) {
        "ta" -> "$min நிமி"
        "hi" -> "$min मिनट"
        "te" -> "$min నిమి"
        "kn" -> "$min ನಿಮಿಷ"
        "ml" -> "$min മിനിറ്റ്"
        else -> "$min min"
    }

    fun getOtp(): String = when (languageCode) {
        "ta" -> "OTP பெறு"
        "hi" -> "OTP प्राप्त करें"
        "te" -> "OTP పొందండి"
        "kn" -> "OTP ಪಡೆಯಿರಿ"
        "ml" -> "OTP നേടുക"
        else -> "Get OTP"
    }

    fun verifyOtp(): String = when (languageCode) {
        "ta" -> "OTP சரிபார்க்க"
        "hi" -> "OTP सत्यापित करें"
        "te" -> "OTP ధృవీకరించండి"
        "kn" -> "OTP ಪರಿಶೀಲಿಸಿ"
        "ml" -> "OTP പരിശോധിക്കുക"
        else -> "Verify OTP"
    }

    fun enterOtpCode(): String = when (languageCode) {
        "ta" -> "OTP குறியீட்டை உள்ளிடவும்"
        "hi" -> "OTP कोड दर्ज करें"
        "te" -> "OTP కోడ్ నమోదు చేయండి"
        "kn" -> "OTP ಕೋಡ್ ನಮೂದಿಸಿ"
        "ml" -> "OTP കോഡ് നൽകുക"
        else -> "Enter the OTP Code"
    }

    fun otpSentTo(): String = when (languageCode) {
        "ta" -> "6 இலக்க குறியீட்டை நாங்கள் அனுப்பியுள்ளோம். அதை உள்ளிடவும்."
        "hi" -> "हमने भेजा 6 अंकों का कोड। इसे दर्ज करें।"
        "te" -> "మేము పంపిన 6 అంకెల కోడ్‌ను దయచేసి నమోదు చేయండి."
        "kn" -> "ನಾವು ಕಳುಹಿಸಿದ 6 ಅಂಕಿಯ ಕೋಡ್ ಅನ್ನು ದಯವಿಟ್ಟು ನಮೂದಿಸಿ."
        "ml" -> "ഞങ്ങൾ അയച്ച 6 അക്ക കോഡ് നൽകുക."
        else -> "Please enter the 6-digit code we sent."
    }

    fun resendOtpIn(seconds: Int): String = when (languageCode) {
        "ta" -> "${seconds}s இல் OTP மீண்டும் அனுப்பு"
        "hi" -> "${seconds}s में OTP फिर से भेजें"
        "te" -> "${seconds}సె లో OTP మళ్ళీ పంపండి"
        "kn" -> "${seconds} ಸೆಕೆಂಡಿನಲ್ಲಿ OTP ಮರುಕಳುಹಿಸಿ"
        "ml" -> "${seconds}s-ൽ OTP വീണ്ടും അയയ്ക്കാം"
        else -> "Resend OTP in ${seconds}s"
    }

    fun haventReceivedCode(): String = when (languageCode) {
        "ta" -> "குறியீடு வரவில்லையா?"
        "hi" -> "कोड नहीं मिला?"
        "te" -> "కోడ్ రాలేదా?"
        "kn" -> "ಕೋಡ್ ಬಂದಿಲ್ಲವೇ?"
        "ml" -> "കോഡ് കിട്ടിയില്ലേ?"
        else -> "Haven't received the code?"
    }

    /**
     * OTP send returned success=false (invalid number, SMS provider failure, or server could not deliver).
     * Prefer this over implying the phone format is always wrong.
     */
    fun otpSendFailed(): String = when (languageCode) {
        "ta" -> "உள்நுழைவு குறியீட்டை அனுப்ப முடியவில்லை. மொபைல் எண்ணைச் சரிபார்த்து மீண்டும் முயலவும்."
        "hi" -> "लॉगिन कोड नहीं भेजा जा सका। अपना मोबाइल नंबर जाँचें और फिर कोशिश करें।"
        "te" -> "మీ లాగిన్ కోడ్ పంపలేకపోయాము. మీ మొబైల్ నంబర్ చూసి మళ్ళీ ప్రయత్నించండి."
        "kn" -> "ನಿಮ್ಮ ಲಾಗಿನ್ ಕೋಡ್ ಕಳುಹಿಸಲು ಆಗಲಿಲ್ಲ. ನಿಮ್ಮ ಮೊಬೈಲ್ ಸಂಖ್ಯೆ ಪರಿಶೀಲಿಸಿ ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ."
        "ml" -> "ലോഗിൻ കോഡ് അയയ്ക്കാൻ കഴിഞ്ഞില്ല. മൊബൈൽ നമ്പർ പരിശോധിച്ച് വീണ്ടും ശ്രമിക്കുക."
        else -> "We couldn't send your login code. Check your mobile number and try again."
    }

    fun termsAndPrivacyDisclaimer(): String = when (languageCode) {
        "ta" -> "உள்ளிடுவதன் மூலம், எங்கள் விதிமுறைகள் மற்றும் தனியுரிமைக் கொள்கைக்கு நீங்கள் சம்மதிக்கிறீர்கள்."
        "hi" -> "दर्ज करके, आप हमारी शर्तों और गोपनीयता नीति से सहमत हैं।"
        "te" -> "ప్రవేశించడం ద్వారా, మీరు మా నిబంధనలు, గోప్యతా విధానానికి అంగీకరిస్తున్నారు."
        "kn" -> "ಮುಂದುವರಿಯುವ ಮೂಲಕ ನೀವು ನಮ್ಮ ನಿಯಮಗಳು ಮತ್ತು ಗೌಪ್ಯತಾ ನೀತಿಗೆ ಒಪ್ಪುತ್ತೀರಿ."
        "ml" -> "തുടരുന്നതിലൂടെ ഞങ്ങളുടെ നിബന്ധനകളും സ്വകാര്യതാ നയവും നിങ്ങൾ അംഗീകരിക്കുന്നു."
        else -> "By entering, you agree to our Terms and Privacy Policy."
    }

    fun welcomeToTamixa(): String = when (languageCode) {
        "ta" -> "Tamixa-க்கு வரவேற்கிறோம்"
        "hi" -> "Tamixa में आपका स्वागत है"
        "te" -> "Tamixa కి స్వాగతం"
        "kn" -> "Tamixa ಗೆ ಸುಸ್ವಾಗತ"
        "ml" -> "Tamixa-യിലേക്ക് സ്വാഗതം"
        else -> "Welcome to Tamixa"
    }

    fun loginWelcomeTagline(): String = when (languageCode) {
        "ta" -> "உங்கள் வழியில் கேளுங்கள்—உங்களுக்கான தனிப்பட்ட அனுபவம்."
        "hi" -> "अपने तरीके से सुनें—आपके लिए व्यक्तिगत।"
        "te" -> "మీకు నచ్చినట్టు వినండి—మీ కోసమే ప్రత్యేకంగా."
        "kn" -> "ನಿಮಗೆ ಇಷ್ಟವಾದಂತೆ ಕೇಳಿ—ನಿಮಗಾಗಿಯೇ ವೈಯಕ್ತಿಕಗೊಳಿಸಲಾಗಿದೆ."
        "ml" -> "നിങ്ങളുടെ ഇഷ്ടം പോലെ കേൾക്കൂ—നിങ്ങൾക്കായി തയ്യാറാക്കിയത്."
        else -> "Listen your way—personalized for you."
    }

    fun recommended(): String = when (languageCode) {
        "ta" -> "பரிந்துரைக்கப்பட்டது"
        "hi" -> "अनुशंसित"
        "te" -> "సిఫార్సు చేసినవి"
        "kn" -> "ಶಿಫಾರಸು ಮಾಡಲಾದವು"
        "ml" -> "നിർദ്ദേശിച്ചവ"
        else -> "Recommended"
    }

    fun recommendedForYou(): String = when (languageCode) {
        "ta" -> "உங்களுக்காக"  // For You (casual)
        "kn" -> "ನಿಮಗಾಗಿ"  // For You
        "ml" -> "നിങ്ങൾക്കായി"  // For You
        "te" -> "మీ కోసం"  // For You
        "hi" -> "आपके लिए"  // For You
        else -> "For You"
    }

    fun becauseYouListenedTo(title: String): String = when (languageCode) {
        "ta" -> "\"$title\" கேட்டதால்"
        "hi" -> "\"$title\" सुनने के कारण"
        "te" -> "మీరు \"$title\" విన్నందుకు"
        "kn" -> "ನೀವು \"$title\" ಕೇಳಿದ್ದರಿಂದ"
        "ml" -> "നിങ്ങൾ \"$title\" കേട്ടതുകൊണ്ട്"
        else -> "Because you listened to \"$title\""
    }

    fun allAges(): String = when (languageCode) {
        "ta" -> "அனைத்து வயது"
        "hi" -> "सभी उम्र"
        "te" -> "అన్ని వయసులు"
        "kn" -> "ಎಲ್ಲಾ ವಯಸ್ಸಿನವರಿಗೆ"
        "ml" -> "എല്ലാ പ്രായക്കാർക്കും"
        else -> "All ages"
    }

    fun ageRange(min: Int, max: Int): String = when (languageCode) {
        "ta" -> "$min-$max வயது"
        "hi" -> "$min-$max साल"
        "te" -> "వయసు $min-$max"
        "kn" -> "ವಯಸ್ಸು $min-$max"
        "ml" -> "പ്രായം $min-$max"
        else -> "Ages $min-$max"
    }

    fun freePlanLimit(used: Int, limit: Int): String = when (languageCode) {
        "ta" -> "இலவச திட்டம்: $used / $limit கதைகள்"
        "hi" -> "फ्री प्लान: $used / $limit कहानियाँ"
        "te" -> "ఉచిత ప్లాన్: $used / $limit కథలు"
        "kn" -> "ಉಚಿತ ಯೋಜನೆ: $used / $limit ಕಥೆಗಳು"
        "ml" -> "സൗജന്യ പ്ലാൻ: $used / $limit കഥകൾ"
        else -> "Free plan: $used / $limit stories"
    }

    fun storyLimitReachedUpgradeMessage(): String = when (languageCode) {
        "ta" -> "இந்த மாதம் உங்கள் இலவச கதைகள் முடிந்துவிட்டன. வரம்பற்ற கதைகள் மற்றும் உங்கள் குரலுக்கு மேம்படுத்துங்கள்."
        "hi" -> "इस महीने आपकी मुफ्त कहानियाँ खत्म हो गईं। अनलिमिटेड कहानियाँ और अपनी आवाज़ के लिए अपग्रेड करें।"
        "te" -> "ఈ నెల మీ ఉచిత కథలు అయిపోయాయి. అపరిమిత కథలు, మీ గొంతు కోసం అప్‌గ్రేడ్ చేయండి."
        "kn" -> "ಈ ತಿಂಗಳ ನಿಮ್ಮ ಉಚಿತ ಕಥೆಗಳು ಮುಗಿದಿವೆ. ಅನಿಯಮಿತ ಕಥೆಗಳು ಮತ್ತು ನಿಮ್ಮ ಧ್ವನಿಗಾಗಿ ಅಪ್‌ಗ್ರೇಡ್ ಮಾಡಿ."
        "ml" -> "ഈ മാസത്തെ സൗജന്യ കഥകൾ ഉപയോഗിച്ചുകഴിഞ്ഞു. പരിധിയില്ലാത്ത കഥകൾക്കും നിങ്ങളുടെ ശബ്ദത്തിനും അപ്ഗ്രേഡ് ചെയ്യുക."
        else -> "You've used your free stories this month. Upgrade for unlimited stories and your voice."
    }

    fun trialDaysLeft(days: Int): String = when (languageCode) {
        "ta" -> "$days நாட்கள் சோதனை மீதம்"
        "hi" -> "$days दिन ट्रायल बचा"
        "te" -> "ట్రయల్‌లో ఇంకా $days రోజులు ఉన్నాయి"
        "kn" -> "ಟ್ರಯಲ್‌ನಲ್ಲಿ $days ದಿನಗಳು ಉಳಿದಿವೆ"
        "ml" -> "ട്രയലിന് $days ദിവസം ബാക്കി"
        else -> "$days days trial left"
    }

    fun editStory(): String = when (languageCode) {
        "ta" -> "கதையைத் திருத்து"
        "hi" -> "कहानी संपादित करें"
        "te" -> "కథను మార్చండి"
        "kn" -> "ಕಥೆ ತಿದ್ದಿ"
        "ml" -> "കഥ എഡിറ്റ് ചെയ്യുക"
        else -> "Edit story"
    }

    fun remixInstruction(): String = when (languageCode) {
        "ta" -> "மாற்றத்தை விவரிக்கவும் (எ.கா. டிராகனை நட்பாக மாற்று)"
        "hi" -> "बदलाव बताएं (जैसे: ड्रैगन को दोस्ताना बनाएं)"
        "te" -> "మార్పును వివరించండి (ఉదా. డ్రాగన్‌ను స్నేహంగా చేయండి)"
        "kn" -> "ಬದಲಾವಣೆಯನ್ನು ವಿವರಿಸಿ (ಉದಾ. ಡ್ರ್ಯಾಗನ್ ಅನ್ನು ಸ್ನೇಹಪರವಾಗಿಸಿ)"
        "ml" -> "മാറ്റം വിവരിക്കുക (ഉദാ. വ്യാളിയെ സൗഹൃദമുള്ളതാക്കുക)"
        else -> "Describe the change (e.g. make the dragon friendly)"
    }

    fun featured(): String = when (languageCode) {
        "ta" -> "சிறப்பு கதைகள்"
        "hi" -> "विशेष कहानियाँ"
        "te" -> "ప్రత్యేకమైనవి"
        "kn" -> "ವಿಶೇಷ"
        "ml" -> "പ്രത്യേകം"
        else -> "Featured"
    }

    fun allStories(): String = when (languageCode) {
        "ta" -> "அனைத்து கதைகள்"
        "hi" -> "सभी कहानियाँ"
        "te" -> "అన్ని కథలు"
        "kn" -> "ಎಲ್ಲಾ ಕಥೆಗಳು"
        "ml" -> "എല്ലാ കഥകളും"
        else -> "All Stories"
    }

    fun upNext(): String = when (languageCode) {
        "ta" -> "பரிந்துரைக்கப்பட்ட கதைகள்"
        "hi" -> "अनुशंसित कहानियाँ"
        "te" -> "సిఫార్సు చేసిన కథలు"
        "kn" -> "ಶಿಫಾರಸು ಮಾಡಲಾದ ಕಥೆಗಳು"
        "ml" -> "നിർദ്ദേശിച്ച കഥകൾ"
        else -> "Recommended Stories"
    }

    fun seeAll(): String = when (languageCode) {
        "ta" -> "அனைத்தையும் காண்க"
        "hi" -> "सभी देखें"
        "te" -> "అన్నీ చూడండి"
        "kn" -> "ಎಲ್ಲವನ್ನೂ ನೋಡಿ"
        "ml" -> "എല്ലാം കാണുക"
        else -> "See all"
    }

    fun moralOfStory(): String = when (languageCode) {
        "ta" -> "கதையின் நீதி"
        "hi" -> "कहानी का सबक"
        "te" -> "కథలోని నీతి"
        "kn" -> "ಕಥೆಯ ನೀತಿ"
        "ml" -> "കഥയുടെ ഗുണപാഠം"
        else -> "Moral of the Story"
    }

    fun readAlong(): String = when (languageCode) {
        "ta" -> "படித்துப் பயிற்சி"
        "hi" -> "पढ़कर अभ्यास करें"
        "te" -> "కలిసి చదవండి"
        "kn" -> "ಜೊತೆಯಲ್ಲಿ ಓದಿ"
        "ml" -> "കൂടെ വായിക്കാം"
        else -> "Read along"
    }

    fun readAlongUnavailable(): String = when (languageCode) {
        "ta" -> "கதை உரை இல்லை"
        "hi" -> "कहानी का पाठ उपलब्ध नहीं"
        "te" -> "కథ పాఠ్యం అందుబాటులో లేదు"
        "kn" -> "ಕಥೆಯ ಪಠ್ಯ ಲಭ್ಯವಿಲ್ಲ"
        "ml" -> "കഥയുടെ വാചകം ലഭ്യമല്ല"
        else -> "Story text not available"
    }

    /** Label for the audio transcript (spoken text) in the player. */
    fun transcript(): String = when (languageCode) {
        "ta" -> "பேசும் உரை"
        "hi" -> "बोला गया पाठ"
        "te" -> "పాఠ్యం"
        "kn" -> "ಪಠ್ಯ ರೂಪ"
        "ml" -> "ട്രാൻസ്ക്രിപ്റ്റ്"
        else -> "Transcript"
    }

    fun transcriptUnavailable(): String = when (languageCode) {
        "ta" -> "உரை இல்லை"
        "hi" -> "पाठ उपलब्ध नहीं"
        "te" -> "పాఠ్యం అందుబాటులో లేదు"
        "kn" -> "ಪಠ್ಯ ರೂಪ ಲಭ್ಯವಿಲ್ಲ"
        "ml" -> "ട്രാൻസ്ക്രിപ്റ്റ് ലഭ്യമല്ല"
        else -> "Transcript not available"
    }

    fun confirmLanguage(): String = when (languageCode) {
        "ta" -> "மொழியை உறுதிப்படுத்து"
        "hi" -> "भाषा की पुष्टि करें"
        "te" -> "భాషను నిర్ధారించండి"
        "kn" -> "ಭಾಷೆಯನ್ನು ಖಚಿತಪಡಿಸಿ"
        "ml" -> "ഭാഷ ഉറപ്പാക്കുക"
        else -> "Confirm Language"
    }

    fun storiesInPreferredLanguage(): String = when (languageCode) {
        "ta" -> "உங்கள் விரும்பிய மொழியில் கதைகள் கேளுங்கள்"
        "hi" -> "अपनी पसंदीदा भाषा में कहानियाँ सुनें"
        "te" -> "మీకు ఇష్టమైన భాషలో కథలు వినండి."
        "kn" -> "ನಿಮಗೆ ಇಷ್ಟವಾದ ಭಾಷೆಯಲ್ಲಿ ಕಥೆಗಳನ್ನು ಕೇಳಿ."
        "ml" -> "നിങ്ങൾക്ക് ഇഷ്ടമുള്ള ഭാഷയിൽ കഥകൾ കേൾക്കൂ."
        else -> "Listen to stories in your preferred language."
    }

    /** First-run language screen — explains scope (library, narration, learn). */
    fun languageSelectionSubtitle(): String = when (languageCode) {
        "ta" -> "நூலகம், விளக்கம் மற்றும் செயல்பாடுகள் இந்த மொழியில். அமைப்புகளில் எப்போதும் மாற்றலாம்."
        "hi" -> "लाइब्रेरी, बोलकर सुनाना और गतिविधियाँ इसी भाषा में। सेटिंग्स में कभी भी बदलें।"
        "te" -> "లైబ్రరీ, కథనం (నేరేషన్) మరియు కార్యకలాపాలు ఈ భాషలో ఉంటాయి. సెట్టింగ్‌లలో ఎప్పుడైనా మార్చుకోవచ్చు."
        "kn" -> "ಲೈಬ್ರರಿ, ನಿರೂಪಣೆ ಮತ್ತು ಚಟುವಟಿಕೆಗಳು ಈ ಭಾಷೆಯಲ್ಲಿರುತ್ತವೆ. ಸೆಟ್ಟಿಂಗ್‌ಗಳಲ್ಲಿ ಯಾವಾಗ ಬೇಕಾದರೂ ಬದಲಿಸಬಹುದು."
        "ml" -> "ലൈബ്രറി, വിവരണവും പ്രവർത്തനങ്ങളും ഈ ഭാഷയിലായിരിക്കും. ക്രമീകരണങ്ങളിൽ എപ്പോൾ വേണമെങ്കിലും മാറ്റാം."
        else -> "Library, narration, and activities follow this language. Change anytime in Settings."
    }

    fun generateNewStory(): String = when (languageCode) {
        "ta" -> "புதிய கதை உருவாக்கு"
        "hi" -> "नई कहानी बनाएं"
        "te" -> "కొత్త కథను సృష్టించండి"
        "kn" -> "ಹೊಸ ಕಥೆ ರಚಿಸಿ"
        "ml" -> "പുതിയൊരു കഥ ഉണ്ടാക്കുക"
        else -> "Generate a new story"
    }

    fun childFirstName(): String = when (languageCode) {
        "ta" -> "குழந்தையின் முதல் பெயர்"
        "hi" -> "बच्चे का पहला नाम"
        "te" -> "పిల్లల మొదటి పేరు"
        "kn" -> "ಮಗುವಿನ ಮೊದಲ ಹೆಸರು"
        "ml" -> "കുട്ടിയുടെ പേര്"
        else -> "Child's first Name"
    }

    fun selectStoryTheme(): String = when (languageCode) {
        "ta" -> "கதை தீம் தேர்ந்தெடு"
        "hi" -> "कहानी का विषय चुनें"
        "te" -> "కథ థీమ్ ఎంచుకోండి"
        "kn" -> "ಕಥೆಯ ವಿಷಯ ಆಯ್ಕೆಮಾಡಿ"
        "ml" -> "കഥയുടെ വിഷയം തിരഞ്ഞെടുക്കുക"
        else -> "Select Story Theme"
    }

    fun createStory(): String = when (languageCode) {
        "ta" -> "கதை உருவாக்கு"
        "hi" -> "कहानी बनाएं"
        "te" -> "కథ సృష్టించండి"
        "kn" -> "ಕಥೆ ರಚಿಸಿ"
        "ml" -> "കഥ ഉണ്ടാക്കുക"
        else -> "Create Story"
    }

    fun chooseThemeAndGenerate(): String = when (languageCode) {
        "ta" -> "தீம் தேர்ந்தெடுத்து கதையை உருவாக்குங்கள்"
        "hi" -> "थीम चुनें और कहानी बनाएं"
        "te" -> "ఒక థీమ్ ఎంచుకుని మీ కథను సృష్టించండి"
        "kn" -> "ಒಂದು ವಿಷಯ ಆಯ್ಕೆಮಾಡಿ ನಿಮ್ಮ ಕಥೆ ರಚಿಸಿ"
        "ml" -> "ഒരു വിഷയം തിരഞ്ഞെടുത്ത് നിങ്ങളുടെ കഥ ഉണ്ടാക്കൂ"
        else -> "Choose a theme and create your story"
    }

    fun createStoryForChild(name: String): String = when (languageCode) {
        "ta" -> "$name க்கான கதை"
        "hi" -> "$name के लिए कहानी"
        "te" -> "$name కోసం కథ"
        "kn" -> "$name ಗಾಗಿ ಕಥೆ"
        "ml" -> "$name-നുള്ള കഥ"
        else -> "Story for $name"
    }

    fun addChildToCreateStories(): String = when (languageCode) {
        "ta" -> "கதை உருவாக்க குழந்தையைச் சேர்க்கவும் (செட்‌டிங்ஸ்)"
        "hi" -> "कहानी बनाने के लिए सेटिंग्स में बच्चा जोड़ें"
        "te" -> "కథలు సృష్టించడానికి సెట్టింగ్‌లలో పిల్లలను చేర్చండి"
        "kn" -> "ಕಥೆಗಳನ್ನು ರಚಿಸಲು ಸೆಟ್ಟಿಂಗ್ಸ್‌ನಲ್ಲಿ ಮಗುವನ್ನು ಸೇರಿಸಿ"
        "ml" -> "കഥകൾ ഉണ്ടാക്കാൻ ക്രമീകരണങ്ങളിൽ ഒരു കുട്ടിയെ ചേർക്കുക"
        else -> "Add a child in Settings to create stories"
    }

    /** Default character name when no child profile is selected. */
    fun listener(): String = when (languageCode) {
        "ta" -> "கேட்பவர்"
        "hi" -> "श्रोता"
        "te" -> "వినేవారు"
        "kn" -> "ಕೇಳುಗ"
        "ml" -> "കേൾക്കുന്നയാൾ"
        else -> "Listener"
    }

    fun listenerNameOptional(): String = when (languageCode) {
        "ta" -> "கதை கேட்பவர் பெயர் (விரும்பினால்)"
        "hi" -> "कहानी सुनने वाले का नाम (वैकल्पिक)"
        "te" -> "వినేవారి పేరు (ఐచ్ఛికం)"
        "kn" -> "ಕೇಳುಗರ ಹೆಸರು (ಐಚ್ಛಿಕ)"
        "ml" -> "കേൾക്കുന്നയാളുടെ പേര് (ഐച്ഛികം)"
        else -> "Listener name (optional)"
    }

    fun ageForStory(): String = when (languageCode) {
        "ta" -> "வயது (5–10)"
        "hi" -> "उम्र (5–10)"
        "te" -> "వయసు (5–10)"
        "kn" -> "ವಯಸ್ಸು (5–10)"
        "ml" -> "പ്രായം (5–10)"
        else -> "Age (5–10)"
    }

    /** Label above the library / home age filter. */
    fun childAgeFilterLabel(): String = when (languageCode) {
        "ta" -> "குழந்தையின் வயது"
        "kn" -> "ಮಗುವಿನ ವಯಸ್ಸು"
        "ml" -> "കുട്ടിയുടെ പ്രായം"
        "te" -> "పిల్లల వయసు"
        "hi" -> "बच्चे की उम्र"
        else -> "Child's age"
    }

    fun bedtimeStory(): String = when (languageCode) {
        "ta" -> "இரவு கதை (அமைதியான)"
        "hi" -> "रात की कहानी (शांत)"
        "te" -> "నిద్రపోయే కథ (ప్రశాంతంగా)"
        "kn" -> "ಮಲಗುವ ಸಮಯದ ಕಥೆ (ಶಾಂತ)"
        "ml" -> "ഉറക്കക്കഥ (ശാന്തം)"
        else -> "Bedtime story (calm)"
    }

    fun learningFocusOptional(): String = when (languageCode) {
        "ta" -> "கற்றல் நோக்கம் (விரும்பினால்)"
        "hi" -> "सीखने पर ध्यान (वैकल्पिक)"
        "te" -> "నేర్చుకునే అంశం (ఐచ్ఛికం)"
        "kn" -> "ಕಲಿಕೆಯ ಗಮನ (ಐಚ್ಛಿಕ)"
        "ml" -> "പഠന ലക്ഷ്യം (ഐച്ഛികം)"
        else -> "Learning focus (optional)"
    }

    fun learningFocusNone(): String = when (languageCode) {
        "ta" -> "இல்லை"
        "hi" -> "कोई नहीं"
        "te" -> "ఏదీ లేదు"
        "kn" -> "ಯಾವುದೂ ಇಲ್ಲ"
        "ml" -> "ഒന്നുമില്ല"
        else -> "None"
    }

    fun learningFocusPublicSpeaking(): String = when (languageCode) {
        "ta" -> "பேச்சு திறன்"
        "hi" -> "बोलने का आत्मविश्वास"
        "te" -> "అందరి ముందు మాట్లాడటం"
        "kn" -> "ಸಭೆಯಲ್ಲಿ ಮಾತನಾಡುವುದು"
        "ml" -> "സദസ്സിൽ സംസാരിക്കൽ"
        else -> "Public speaking"
    }

    fun learningFocusMoneyLiteracy(): String = when (languageCode) {
        "ta" -> "பண அறிவு"
        "hi" -> "पैसे की समझ"
        "te" -> "డబ్బు తెలివి"
        "kn" -> "ಹಣದ ಜಾಣ್ಮೆ"
        "ml" -> "പണത്തിന്റെ ബുദ്ധി"
        else -> "Money smarts"
    }

    fun learningFocusResearchSkills(): String = when (languageCode) {
        "ta" -> "ஆராய்ச்சி & உண்மைகள்"
        "hi" -> "जाँच और सच्चाई"
        "te" -> "పరిశోధన & వాస్తవాలు"
        "kn" -> "ಸಂಶೋಧನೆ & ಸತ್ಯಾಂಶಗಳು"
        "ml" -> "അന്വേഷണവും വസ്തുതകളും"
        else -> "Research & facts"
    }

    fun learningFocusEmpathy(): String = when (languageCode) {
        "ta" -> "புரிதல்"
        "hi" -> "सहानुभूति"
        "te" -> "సహానుభూతి"
        "kn" -> "ಸಹಾನುಭೂತಿ"
        "ml" -> "സഹാനുഭൂതി"
        else -> "Empathy"
    }

    fun learningFocusProblemSolving(): String = when (languageCode) {
        "ta" -> "சிக்கல் தீர்ப்பு"
        "hi" -> "समस्या सुलझाना"
        "te" -> "సమస్యల పరిష్కారం"
        "kn" -> "ಸಮಸ್ಯೆ ಪರಿಹಾರ"
        "ml" -> "പ്രശ്നപരിഹാരം"
        else -> "Problem solving"
    }

    fun learningFocusVocabulary(): String = when (languageCode) {
        "ta" -> "சொற்கள்"
        "hi" -> "शब्दावली"
        "te" -> "పదసంపద"
        "kn" -> "ಶಬ್ದ ಸಂಪತ್ತು"
        "ml" -> "പദസമ്പത്ത്"
        else -> "Vocabulary"
    }

    fun learningFocusCuriosity(): String = when (languageCode) {
        "ta" -> "ஆர்வம்"
        "hi" -> "जिज्ञासा"
        "te" -> "కుతూహలం"
        "kn" -> "ಕುತೂಹಲ"
        "ml" -> "ജിജ്ഞാസ"
        else -> "Curiosity"
    }

    fun libraryBrowseTab(): String = when (languageCode) {
        "ta" -> "எல்லாம்"  // All (casual)
        "kn" -> "ಎಲ್ಲಾ"  // All
        "ml" -> "എല്ലാം"  // All
        "te" -> "అన్నీ"  // All
        "hi" -> "सभी"  // All
        else -> "All"
    }

    /** Library second lane: lighter classics (category Fun stories / Funny Stories). */
    fun libraryFunCornerTab(): String = when (languageCode) {
        "ta" -> "சிரிப்பு"  // Fun (casual)
        "kn" -> "ಮಜಾ"  // Fun
        "ml" -> "രസം"  // Fun
        "te" -> "సరదా"  // Fun
        "hi" -> "मज़ा"  // Fun
        else -> "Fun"
    }

    /** Library third lane: Learn-prefixed and Digital Safety stories. */
    fun libraryLearnSafetyTab(): String = when (languageCode) {
        "ta" -> "புதுமை செய்"  // Innovate / Do something new
        "kn" -> "ಹೊಸತು ಮಾಡು"  // Do something new
        "ml" -> "പുതുമ കണ്ടെത്തൂ"  // Find/Create novelty
        "te" -> "కొత్తగా చేయి"  // Do it in a new way
        "hi" -> "कुछ नया करो"  // Do something new
        else -> "Be Smart"
    }

    /** Library section: stories without questions (All / Fun / Be Smart filters inside). */
    fun libraryStoriesSection(): String = when (languageCode) {
        "ta" -> "கதைகள்"
        "kn" -> "ಕಥೆಗಳು"
        "ml" -> "കഥകൾ"
        "te" -> "కథలు"
        "hi" -> "कहानियाँ"
        else -> "Stories"
    }

    /** Library section: stories where the child answers questions while listening. */
    fun libraryInteractiveSection(): String = when (languageCode) {
        "ta" -> "ஊடாடும் கதைகள்"
        "kn" -> "ಸಂವಾದಾತ್ಮಕ ಕಥೆಗಳು"
        "ml" -> "ഇന്ററാക്ടീവ് കഥകൾ"
        "te" -> "ఇంటరాక్టివ్ కథలు"
        "hi" -> "इंटरैक्टिव कहानियाँ"
        else -> "Interactive stories"
    }

    /** Stories tab category: listen-only stories (All / Fun / Be Smart filters inside). */
    fun libraryCategoryStories(): String = when (languageCode) {
        "ta" -> "கதைகள்"
        "kn" -> "ಕಥೆಗಳು"
        "ml" -> "കഥകൾ"
        "te" -> "కథలు"
        "hi" -> "कहानियाँ"
        else -> "Stories"
    }

    fun libraryCategoryStoriesSubtitle(): String = when (languageCode) {
        "ta" -> "கேட்டு மகிழும் அழகான கதைகள்"
        "kn" -> "ಕೇಳಿ ಆನಂದಿಸುವ ಸುಂದರ ಕಥೆಗಳು"
        "ml" -> "കേട്ട് ആസ്വദിക്കാൻ മനോഹരമായ കഥകൾ"
        "te" -> "విని ఆనందించే అందమైన కథలు"
        "hi" -> "सुनो और मज़े लो — सुंदर कहानियाँ"
        else -> "Beautiful stories to listen to and enjoy"
    }

    /** Stories tab category: interactive stories (the child answers and chooses while listening). */
    fun libraryCategoryPlay(): String = when (languageCode) {
        "ta" -> "கதையோடு விளையாடு"
        "kn" -> "ಕಥೆಯೊಂದಿಗೆ ಆಟ"
        "ml" -> "കഥയോടൊപ്പം കളിക്കാം"
        "te" -> "కథతో ఆడుకో"
        "hi" -> "कहानी के साथ खेलो"
        else -> "Play with Stories"
    }

    fun libraryCategoryPlaySubtitle(): String = when (languageCode) {
        "ta" -> "கதை கேட்டு, பதில் சொல்லி, அடுத்து என்ன என்று நீயே தேர்ந்தெடு!"
        "kn" -> "ಕಥೆ ಕೇಳಿ, ಪ್ರಶ್ನೆಗಳಿಗೆ ಉತ್ತರಿಸಿ, ಮುಂದೆ ಏನಾಗಬೇಕೆಂದು ನೀನೇ ಆರಿಸು"
        "ml" -> "കഥ കേട്ട്, ചോദ്യങ്ങൾക്ക് ഉത്തരം പറഞ്ഞ്, അടുത്തത് എന്ത് എന്ന് നീ തന്നെ തിരഞ്ഞെടുക്കൂ"
        "te" -> "కథ విని, ప్రశ్నలకు జవాబు చెప్పి, తర్వాత ఏమవుతుందో నువ్వే ఎంచుకో"
        "hi" -> "कहानी सुनो, सवालों के जवाब दो और आगे क्या होगा, खुद चुनो"
        else -> "Listen, answer questions and choose what happens next"
    }

    /** Stories tab category: episode-based series (UI only for now). */
    fun libraryCategorySeries(): String = when (languageCode) {
        "ta" -> "தொடர் கதைகள்"
        "kn" -> "ಧಾರಾವಾಹಿ ಕಥೆಗಳು"
        "ml" -> "തുടർക്കഥകൾ"
        "te" -> "ధారావాహిక కథలు"
        "hi" -> "धारावाहिक कहानियाँ"
        else -> "Story Series"
    }

    fun libraryCategorySeriesSubtitle(): String = when (languageCode) {
        "ta" -> "ஒவ்வொரு அத்தியாயமாகத் தொடரும் கதைகள்"
        "kn" -> "ಅಧ್ಯಾಯದಿಂದ ಅಧ್ಯಾಯಕ್ಕೆ ಮುಂದುವರಿಯುವ ಕಥೆಗಳು"
        "ml" -> "ഓരോ അധ്യായമായി തുടരുന്ന കഥകൾ"
        "te" -> "ఒక్కో భాగంగా కొనసాగే కథలు"
        "hi" -> "एपिसोड दर एपिसोड चलने वाली कहानियाँ"
        else -> "Stories that continue episode by episode"
    }

    /** Badge on a category that has no stories yet (e.g. தொடர் கதைகள்). */
    fun libraryCategoryComingSoon(): String = when (languageCode) {
        "ta" -> "விரைவில்"
        "kn" -> "ಶೀಘ್ರದಲ್ಲೇ"
        "ml" -> "ഉടൻ വരുന്നു"
        "te" -> "త్వరలో"
        "hi" -> "जल्द आ रहा है"
        else -> "Coming soon"
    }

    /** Bottom-bar tab and title of the category grid (was "Stories"). */
    fun categoriesTab(): String = when (languageCode) {
        "ta" -> "வகைகள்"
        "kn" -> "ವರ್ಗಗಳು"
        "ml" -> "വിഭാഗങ്ങൾ"
        "te" -> "వర్గాలు"
        "hi" -> "श्रेणियाँ"
        else -> "Categories"
    }

    fun categoryTales(): String = when (languageCode) {
        "ta" -> "நீதிக் கதைகள்"
        "kn" -> "ನೀತಿ ಕಥೆಗಳು"
        "ml" -> "ഗുണപാഠ കഥകൾ"
        "te" -> "నీతి కథలు"
        "hi" -> "नैतिक कहानियाँ"
        else -> "Tales"
    }

    /** Same story told from different characters' points of view. */
    fun categoryPovStories(): String = when (languageCode) {
        "ta" -> "பார்வைக் கதைகள்"
        "kn" -> "ದೃಷ್ಟಿಕೋನ ಕಥೆಗಳು"
        "ml" -> "കാഴ്ചപ്പാട് കഥകൾ"
        "te" -> "దృక్కోణ కథలు"
        "hi" -> "नज़रिया कहानियाँ"
        else -> "POV Stories"
    }

    fun categorySeriesStories(): String = when (languageCode) {
        "ta" -> "தொடர் கதைகள்"
        "kn" -> "ಧಾರಾವಾಹಿ ಕಥೆಗಳು"
        "ml" -> "തുടർക്കഥകൾ"
        "te" -> "ధారావాహిక కథలు"
        "hi" -> "धारावाहिक कहानियाँ"
        else -> "Series Stories"
    }

    fun categoryLearnWithTamixa(): String = when (languageCode) {
        "ta" -> "Tamixa உடன் கற்போம்"
        "kn" -> "Tamixa ಜೊತೆ ಕಲಿಯೋಣ"
        "ml" -> "Tamixa-യോടൊപ്പം പഠിക്കാം"
        "te" -> "Tamixa తో నేర్చుకుందాం"
        "hi" -> "Tamixa के साथ सीखें"
        else -> "Learn with Tamixa"
    }

    fun categoryRhymes(): String = when (languageCode) {
        "ta" -> "பாடல்கள்"
        "kn" -> "ಶಿಶುಗೀತೆಗಳು"
        "ml" -> "പാട്ടുകൾ"
        "te" -> "పాటలు"
        "hi" -> "कविताएँ"
        else -> "Rhymes"
    }

    fun categoryPuzzle(): String = when (languageCode) {
        "ta" -> "புதிர்கள்"
        "kn" -> "ಒಗಟುಗಳು"
        "ml" -> "കടങ്കഥകൾ"
        "te" -> "పజిల్స్"
        "hi" -> "पहेलियाँ"
        else -> "Puzzle"
    }

    /** Number of stories on a category card. */
    fun libraryCategoryStoryCount(count: Int): String = when (languageCode) {
        "ta" -> "$count கதைகள்"
        "kn" -> "$count ಕಥೆಗಳು"
        "ml" -> "$count കഥകൾ"
        "te" -> "$count కథలు"
        "hi" -> "$count कहानियाँ"
        else -> if (count == 1) "1 story" else "$count stories"
    }

    /** Question at the top of the Stories tab category picker. */
    fun libraryCategoriesPrompt(): String = when (languageCode) {
        "ta" -> "இன்று எந்தக் கதை உலகத்துக்குப் போகலாம்?"
        "kn" -> "ಇಂದು ಯಾವ ಕಥಾ ಲೋಕಕ್ಕೆ ಹೋಗೋಣ?"
        "ml" -> "ഇന്ന് ഏത് കഥാലോകത്തേക്ക് പോകാം?"
        "te" -> "ఈ రోజు ఏ కథా లోకానికి వెళ్దాం?"
        "hi" -> "आज किस कहानी की दुनिया में चलें?"
        else -> "Which story world shall we visit today?"
    }

    /** Story intro: start button once a character is chosen, e.g. "குரங்காக விளையாடு". */
    fun storyIntroPlayAs(name: String): String = when (languageCode) {
        "ta" -> "$name ஆக விளையாடு"
        "kn" -> "$name ಆಗಿ ಆಡು"
        "ml" -> "$name ആയി കളിക്കൂ"
        "te" -> "$name లా ఆడు"
        "hi" -> "$name बनकर खेलो"
        else -> "Play as $name"
    }

    /** Story intro: start button before a character is chosen (disabled). */
    fun storyIntroPickCharacterFirst(): String = when (languageCode) {
        "ta" -> "கதாபாத்திரத்தைத் தேர்ந்தெடு"
        "kn" -> "ಒಂದು ಪಾತ್ರವನ್ನು ಆರಿಸು"
        "ml" -> "ഒരു കഥാപാത്രത്തെ തിരഞ്ഞെടുക്കൂ"
        "te" -> "ఒక పాత్రను ఎంచుకో"
        "hi" -> "एक किरदार चुनो"
        else -> "Choose a character"
    }

    /** Story intro, first step: button under the summary that opens the character select. */
    /** Story intro of a story told straight through by the narrator (no character to choose). */
    fun storyIntroListen(): String = when (languageCode) {
        "ta" -> "கதையைக் கேள்"
        "kn" -> "ಕಥೆ ಕೇಳು"
        "ml" -> "കഥ കേൾക്കൂ"
        "te" -> "కథ విను"
        "hi" -> "कहानी सुनो"
        else -> "Listen to the story"
    }

    fun storyIntroNext(): String = when (languageCode) {
        "ta" -> "கதை உலகிற்கு வரவேற்கிறோம்"
        "kn" -> "ಮುಂದೆ"
        "ml" -> "അടുത്തത്"
        "te" -> "తరువాత"
        "hi" -> "आगे"
        else -> "Next"
    }

    /** Character select: arrow to the next character (screen readers). */
    fun characterSelectNext(): String = when (languageCode) {
        "ta" -> "அடுத்த கதாபாத்திரம்"
        "kn" -> "ಮುಂದಿನ ಪಾತ್ರ"
        "ml" -> "അടുത്ത കഥാപാത്രം"
        "te" -> "తరువాతి పాత్ర"
        "hi" -> "अगला किरदार"
        else -> "Next character"
    }

    /** Character select: arrow to the previous character (screen readers). */
    fun characterSelectPrevious(): String = when (languageCode) {
        "ta" -> "முந்தைய கதாபாத்திரம்"
        "kn" -> "ಹಿಂದಿನ ಪಾತ್ರ"
        "ml" -> "മുമ്പത്തെ കഥാപാത്രം"
        "te" -> "మునుపటి పాత్ర"
        "hi" -> "पिछला किरदार"
        else -> "Previous character"
    }

    /** Learning question: title of the explanation box shown before the child answers. */
    fun interactiveLearnTitle(): String = when (languageCode) {
        "ta" -> "கற்றுக்கொள்ளலாம்"
        "kn" -> "ಕಲಿಯೋಣ"
        "ml" -> "നമുക്ക് പഠിക്കാം"
        "te" -> "నేర్చుకుందాం"
        "hi" -> "चलो सीखें"
        else -> "Let's learn"
    }

    /** Learning question: button after the explanation when Admin wrote no prompt of its own. */
    fun interactiveLearnAnswerNow(): String = when (languageCode) {
        "ta" -> "இப்போது நீ பதில் சொல்லலாம்!"
        "kn" -> "ಈಗ ನೀನು ಉತ್ತರ ಹೇಳಬಹುದು!"
        "ml" -> "ഇനി നിനക്ക് ഉത്തരം പറയാം!"
        "te" -> "ఇప్పుడు నువ్వు జవాబు చెప్పవచ్చు!"
        "hi" -> "अब तुम जवाब दे सकते हो!"
        else -> "Now you can answer!"
    }

    /** Answer card of a learning question: line between the microphone and the answers to tap. */
    fun interactiveOrTapAnswer(): String = when (languageCode) {
        "ta" -> "அல்லது ஒரு பதிலைத் தொடு"
        "kn" -> "ಅಥವಾ ಒಂದು ಉತ್ತರವನ್ನು ಮುಟ್ಟು"
        "ml" -> "അല്ലെങ്കിൽ ഒരു ഉത്തരം തൊടൂ"
        "te" -> "లేదా ఒక జవాబును తాకు"
        "hi" -> "या एक जवाब छुओ"
        else -> "or tap an answer"
    }

    /** Danger scene after a wrong answer: heading. */
    fun interactiveDangerTitle(): String = when (languageCode) {
        "ta" -> "அச்சச்சோ!"
        "kn" -> "ಅಯ್ಯೋ!"
        "ml" -> "അയ്യോ!"
        "te" -> "అయ్యో!"
        "hi" -> "अरे नहीं!"
        else -> "Oh no!"
    }

    /** Tamixa's doubt between scenes: heading. */
    fun interactiveDoubtTitle(): String = when (languageCode) {
        "ta" -> "Tamixa-வுக்கு ஒரு சந்தேகம்!"
        "kn" -> "Tamixa-ಗೆ ಒಂದು ಸಂದೇಹ!"
        "ml" -> "Tamixa-യ്ക്ക് ഒരു സംശയം!"
        "te" -> "Tamixa కి ఒక సందేహం!"
        "hi" -> "Tamixa का एक सवाल!"
        else -> "Tamixa has a question!"
    }

    /** Tamixa's doubt (comic style): label on the narrator's caption box. */
    fun interactiveNarratorLabel(): String = when (languageCode) {
        "ta" -> "கதைசொல்லி"
        "kn" -> "ಕಥೆಗಾರ"
        "ml" -> "കഥാകാരൻ"
        "te" -> "కథకుడు"
        "hi" -> "कथावाचक"
        else -> "Narrator"
    }

    /** Tamixa's doubt: button to hear the narrator's explanation. */
    fun interactiveDoubtTellMe(): String = when (languageCode) {
        "ta" -> "சொல்லுங்க!"
        "kn" -> "ಹೇಳಿ!"
        "ml" -> "പറയൂ!"
        "te" -> "చెప్పండి!"
        "hi" -> "बताइए!"
        else -> "Tell me!"
    }

    /** Tamixa's doubt: button after the explanation, back to the story. */
    fun interactiveDoubtContinue(): String = when (languageCode) {
        "ta" -> "கதை தொடரட்டும்"
        "kn" -> "ಕಥೆ ಮುಂದುವರಿಯಲಿ"
        "ml" -> "കഥ തുടരട്ടെ"
        "te" -> "కథ కొనసాగనివ్వండి"
        "hi" -> "कहानी आगे चले"
        else -> "On with the story"
    }

    /** Teaching activity: button after Tamixa's "can you teach …?" line, opens the form. */
    fun interactiveTeachStart(): String = when (languageCode) {
        "ta" -> "கற்றுக் கொடுக்கலாம்!"
        "kn" -> "ಕಲಿಸೋಣ!"
        "ml" -> "പഠിപ്പിക്കാം!"
        "te" -> "నేర్పిద్దాం!"
        "hi" -> "चलो सिखाएँ!"
        else -> "Let's teach!"
    }

    /** Story activity: button after Tamixa's introduction that starts the game (when Admin wrote no label). */
    fun interactiveActivityStart(): String = when (languageCode) {
        "ta" -> "விளையாடலாம்!"
        "kn" -> "ಆಡೋಣ!"
        "ml" -> "കളിക്കാം!"
        "te" -> "ఆడుకుందాం!"
        "hi" -> "चलो खेलें!"
        else -> "Let's play!"
    }

    /** Optional story activity: skip it after several wrong tries. */
    fun interactiveActivitySkip(): String = when (languageCode) {
        "ta" -> "அடுத்து போகலாம்"
        "kn" -> "ಮುಂದೆ ಹೋಗೋಣ"
        "ml" -> "മുന്നോട്ട് പോകാം"
        "te" -> "ముందుకు వెళ్దాం"
        "hi" -> "आगे बढ़ें"
        else -> "Skip"
    }

    /** Story activity: Tamixa's encouragement after a wrong try (when Admin wrote no retry line). */
    fun interactiveActivityTryAgain(): String = when (languageCode) {
        "ta" -> "பரவாயில்லை! இன்னொரு முறை முயற்சி செய்!"
        "kn" -> "ಪರವಾಗಿಲ್ಲ! ಇನ್ನೊಮ್ಮೆ ಪ್ರಯತ್ನಿಸು!"
        "ml" -> "സാരമില്ല! ഒന്നുകൂടി ശ്രമിക്കൂ!"
        "te" -> "పర్వాలేదు! మళ్లీ ప్రయత్నించు!"
        "hi" -> "कोई बात नहीं! एक बार और कोशिश करो!"
        else -> "That's okay! Try once more!"
    }

    /** Teaching activity: what to do on the form. */
    fun interactiveTeachInstruction(): String = when (languageCode) {
        "ta" -> "சரியான அட்டையை இழுத்து, சரியான கட்டத்தில் வை"
        "kn" -> "ಸರಿಯಾದ ಕಾರ್ಡ್ ಅನ್ನು ಎಳೆದು ಸರಿಯಾದ ಚೌಕದಲ್ಲಿ ಇಡು"
        "ml" -> "ശരിയായ കാർഡ് വലിച്ച് ശരിയായ കള്ളിയിൽ വെക്കൂ"
        "te" -> "సరైన కార్డును లాగి సరైన గడిలో పెట్టు"
        "hi" -> "सही कार्ड खींचकर सही खाने में रखो"
        else -> "Drag the right card into each box"
    }

    /** Teaching activity: a card dropped in the wrong box. */
    fun interactiveTeachWrong(): String = when (languageCode) {
        "ta" -> "இது இங்கே இல்லை, மீண்டும் முயற்சி செய்!"
        "kn" -> "ಇದು ಇಲ್ಲಿ ಅಲ್ಲ, ಮತ್ತೆ ಪ್ರಯತ್ನಿಸು!"
        "ml" -> "ഇത് ഇവിടെയല്ല, വീണ്ടും ശ്രമിക്കൂ!"
        "te" -> "ఇది ఇక్కడ కాదు, మళ్లీ ప్రయత్నించు!"
        "hi" -> "यह यहाँ नहीं, फिर से कोशिश करो!"
        else -> "Not this box, try again!"
    }

    /** Teaching activity finished and Admin wrote no praise line. */
    fun interactiveTeachDefaultPraise(): String = when (languageCode) {
        "ta" -> "அருமை! நீ சரியாகக் கற்றுக் கொடுத்தாய்!"
        "kn" -> "ಅದ್ಭುತ! ನೀನು ಸರಿಯಾಗಿ ಕಲಿಸಿದೆ!"
        "ml" -> "അടിപൊളി! നീ നന്നായി പഠിപ്പിച്ചു!"
        "te" -> "అద్భుతం! నువ్వు బాగా నేర్పించావు!"
        "hi" -> "शाबाश! तुमने बहुत अच्छे से सिखाया!"
        else -> "Well done! You taught it perfectly!"
    }

    /** Reply to a correct answer: button to continue the story. */
    fun interactiveReplyContinue(): String = when (languageCode) {
        "ta" -> "கதையைத் தொடரலாம்"
        "kn" -> "ಕಥೆ ಮುಂದುವರಿಸೋಣ"
        "ml" -> "കഥ തുടരാം"
        "te" -> "కథ కొనసాగిద్దాం"
        "hi" -> "कहानी आगे बढ़ाएँ"
        else -> "Continue the story"
    }

    /** Reply to a wrong answer: button to answer the same question again. */
    fun interactiveReplyTryAgain(): String = when (languageCode) {
        "ta" -> "மீண்டும் முயற்சி செய்"
        "kn" -> "ಮತ್ತೆ ಪ್ರಯತ್ನಿಸು"
        "ml" -> "വീണ്ടും ശ്രമിക്കൂ"
        "te" -> "మళ్లీ ప్రయత్నించు"
        "hi" -> "फिर से कोशिश करो"
        else -> "Try again"
    }

    /** Stars at the end of a learning story: heading. */
    fun interactiveStarsTitle(): String = when (languageCode) {
        "ta" -> "அருமை!"
        "kn" -> "ಅದ್ಭುತ!"
        "ml" -> "അടിപൊളി!"
        "te" -> "అద్భుతం!"
        "hi" -> "शाबाश!"
        else -> "Well done!"
    }

    /** Stars at the end when Admin wrote no reward message: correct-first-try count out of all questions. */
    fun interactiveStarsDefaultMessage(count: Int, total: Int): String = when (languageCode) {
        "ta" -> "$total கேள்விகளில் $count கேள்விகளுக்கு முதல் முயற்சியிலேயே சரியான பதில் சொன்னாய்!"
        "kn" -> "$total ಪ್ರಶ್ನೆಗಳಲ್ಲಿ $count ಕ್ಕೆ ಮೊದಲ ಪ್ರಯತ್ನದಲ್ಲೇ ಸರಿಯಾದ ಉತ್ತರ ಕೊಟ್ಟೆ!"
        "ml" -> "$total ചോദ്യങ്ങളിൽ $count എണ്ണത്തിന് ആദ്യ ശ്രമത്തിൽ തന്നെ ശരിയായ ഉത്തരം പറഞ്ഞു!"
        "te" -> "$total ప్రశ్నల్లో $count కి మొదటి ప్రయత్నంలోనే సరైన జవాబు చెప్పావు!"
        "hi" -> "$total में से $count सवालों का सही जवाब पहली बार में दिया!"
        else -> "You got $count of $total questions right on the first try!"
    }

    /** Stars at the end: close button. */
    fun interactiveStarsDone(): String = when (languageCode) {
        "ta" -> "சரி"
        "kn" -> "ಸರಿ"
        "ml" -> "ശരി"
        "te" -> "సరే"
        "hi" -> "ठीक है"
        else -> "Done"
    }

    /** Story intro: label above the summary. */
    fun storyIntroAboutStory(): String = when (languageCode) {
        "ta" -> "கதைச் சுருக்கம்"
        "kn" -> "ಕಥೆಯ ಬಗ್ಗೆ"
        "ml" -> "കഥയെക്കുറിച്ച്"
        "te" -> "కథ గురించి"
        "hi" -> "कहानी के बारे में"
        else -> "About the story"
    }

    /** Empty தொடர் கதைகள் screen until series are added. */
    fun librarySeriesEmptyHint(): String = when (languageCode) {
        "ta" -> "தொடர் கதைகள் விரைவில் வருகின்றன!"
        "kn" -> "ಧಾರಾವಾಹಿ ಕಥೆಗಳು ಶೀಘ್ರದಲ್ಲೇ ಬರಲಿವೆ!"
        "ml" -> "തുടർക്കഥകൾ ഉടൻ വരുന്നു!"
        "te" -> "ధారావాహిక కథలు త్వరలో వస్తున్నాయి!"
        "hi" -> "धारावाहिक कहानियाँ जल्द आ रही हैं!"
        else -> "Story series are coming soon!"
    }

    fun spotlightEmptyHint(): String = when (languageCode) {
        "ta" -> "நூலகக் கதைகள் தயாரானதும் இங்கே தோன்றும் — இழுத்து புதுப்பிக்கவும்."
        "hi" -> "लाइब्रेरी की कहानियाँ तैयार होते ही यहाँ दिखेंगी—खींचकर रीफ़्रेश करें।"
        "te" -> "ఆమోదించిన లైబ్రరీ కథలు ఇక్కడ కనిపిస్తాయి—రిఫ్రెష్ చేయడానికి కిందకు లాగండి."
        "kn" -> "ಅನುಮೋದಿತ ಲೈಬ್ರರಿ ಕಥೆಗಳು ಇಲ್ಲಿ ಕಾಣಿಸುತ್ತವೆ—ರಿಫ್ರೆಶ್ ಮಾಡಲು ಕೆಳಗೆ ಎಳೆಯಿರಿ."
        "ml" -> "അംഗീകരിച്ച ലൈബ്രറി കഥകൾ ഇവിടെ കാണാം—പുതുക്കാൻ താഴേക്ക് വലിക്കൂ."
        else -> "Approved library tales will show up here—pull to refresh."
    }

    fun funCornerEmptyHint(): String = when (languageCode) {
        "ta" -> "இங்கே 'Fun stories' அல்லது 'Funny Stories' வகையில் கதைகள் தோன்றும் — பழைய, இலகுவான கதைகளை நிர்வாகத்தில் அந்த வகைக்கு நகர்த்தலாம்."
        "hi" -> "यहाँ 'Fun stories' या 'Funny Stories' श्रेणी वाली कहानियाँ दिखेंगी—हल्की पुरानी कहानियों को एडमिन में उस श्रेणी में ले जाएँ।"
        "te" -> "Fun stories లేదా Funny Stories ట్యాగ్ ఉన్న కథలు ఇక్కడ కనిపిస్తాయి—తేలికపాటి క్లాసిక్‌లను అడ్మిన్‌లో ఆ వర్గాలకు మార్చండి."
        "kn" -> "Fun stories ಅಥವಾ Funny Stories ಟ್ಯಾಗ್ ಇರುವ ಕಥೆಗಳು ಇಲ್ಲಿ ಕಾಣಿಸುತ್ತವೆ—ಹಗುರವಾದ ಕ್ಲಾಸಿಕ್ ಕಥೆಗಳನ್ನು admin ನಲ್ಲಿ ಆ ವರ್ಗಗಳಿಗೆ ಸರಿಸಿ."
        "ml" -> "Fun stories അല്ലെങ്കിൽ Funny Stories ടാഗുള്ള കഥകൾ ഇവിടെ കാണാം—ലഘുവായ ക്ലാസിക്കുകൾ അഡ്മിനിൽ ആ വിഭാഗങ്ങളിലേക്ക് മാറ്റുക."
        else -> "Stories tagged Fun stories or Funny Stories show up here—move lighter classics to those categories in admin."
    }

    fun learnSafetyEmptyHint(): String = when (languageCode) {
        "ta" -> "இங்கே 'Learn · …' அல்லது 'Digital Safety' தலைப்புடன் கூடிய நூலகக் கதைகள் தோன்றும்."
        "hi" -> "यहाँ 'Learn · …' या 'Digital Safety' वाली लाइब्रेरी कहानियाँ दिखेंगी।"
        "te" -> "విద్యా మరియు డిజిటల్-భద్రత లైబ్రరీ కథలు ఇక్కడ కనిపిస్తాయి (థీమ్/వర్గం Learn తో మొదలైతే లేదా Digital Safety ప్రస్తావిస్తే)."
        "kn" -> "ಶೈಕ್ಷಣಿಕ ಮತ್ತು ಡಿಜಿಟಲ್ ಸುರಕ್ಷತೆಯ ಲೈಬ್ರರಿ ಕಥೆಗಳು ಇಲ್ಲಿ ಕಾಣಿಸುತ್ತವೆ (ವಿಷಯ/ವರ್ಗ Learn ನಿಂದ ಆರಂಭವಾದರೆ ಅಥವಾ Digital Safety ಎಂದು ಉಲ್ಲೇಖಿಸಿದರೆ)."
        "ml" -> "പഠന, ഡിജിറ്റൽ സുരക്ഷാ ലൈബ്രറി കഥകൾ ഇവിടെ കാണാം (വിഷയം/വിഭാഗം Learn എന്ന് തുടങ്ങുന്നതോ Digital Safety പരാമർശിക്കുന്നതോ)."
        else -> "Educational and digital-safety library stories appear here (theme/category starts with Learn or mentions Digital Safety)."
    }

    /** Tamixa உடன் கற்போம் list is empty. */
    // ── Play the story (become a character, decide by tapping the picture) ──

    fun categoryPlayTheStory(): String = when (languageCode) {
        "ta" -> "சொல்லியடி"
        else -> "You Decide"
    }

    fun playTheStoryTileSubtitle(): String = when (languageCode) {
        "ta" -> "கதையில நீயே முடிவு எடு! நீ சொல்றபடி கதை மாறும்."
        else -> "Become a character. You decide what happens!"
    }

    fun playTheStoryEmptyHint(): String = when (languageCode) {
        "ta" -> "நீயே கதாபாத்திரமாக மாறி விளையாடும் கதைகள் தயாரானதும் இங்கே தோன்றும்."
        else -> "Stories where your child becomes a character and decides what happens will appear here when they're ready."
    }

    // ── Rashomon stories (one event, a different version from each character, no choices) ──

    // ── திரையாட்டம் (its own கதைக்களம் category) ──

    fun categoryThiraiyattam(): String = when (languageCode) {
        "ta" -> "திரையாட்டம்"
        else -> "Screen Play"
    }

    fun thiraiyattamEmptyHint(): String = when (languageCode) {
        "ta" -> "திரையாட்டம் கதைகள் விரைவில் இங்கே வரும்."
        else -> "Screen Play stories are coming here soon."
    }

    // ── கதை கேளு (Tamixa's storyteller stories, a கதைக்களம் category) ──

    fun categoryKathaiKelu(): String = when (languageCode) {
        "ta" -> "கதை கேளு"
        else -> "Story Time"
    }

    fun kathaiKeluEmptyHint(): String = when (languageCode) {
        "ta" -> "Tamixa-வோட கதைகள் விரைவில் இங்கே வரும்."
        else -> "Tamixa's storyteller stories are coming here soon."
    }

    fun categoryRashomon(): String = when (languageCode) {
        "ta" -> "எதிர் புதிர்"
        else -> "Think Differently"
    }

    fun rashomonTileSubtitle(): String = when (languageCode) {
        "ta" -> "ஒரே நிகழ்வு, ஒவ்வொருவருக்கும் ஒரு கதை. உண்மையைக் கண்டுபிடி!"
        else -> "One event, a different story from everyone. Find the truth!"
    }

    fun rashomonEmptyHint(): String = when (languageCode) {
        "ta" -> "ஒவ்வொருவரும் தன் பார்வையில் சொல்லும் கதைகள் தயாரானதும் இங்கே தோன்றும்."
        else -> "Stories told by each character from their own side will appear here when they're ready."
    }

    fun playTransformDefault(name: String): String = when (languageCode) {
        "ta" -> "இப்போது நீ தான் $name!"
        else -> "Now you are $name!"
    }

    fun playEndingFound(): String = when (languageCode) {
        "ta" -> "நீ ஒரு முடிவைக் கண்டுபிடித்தாய்!"
        else -> "You found an ending!"
    }

    fun playEndingsFound(found: Int, total: Int): String = when (languageCode) {
        "ta" -> "கண்டுபிடித்த முடிவுகள் $found/$total"
        else -> "Endings found $found/$total"
    }

    fun playMomentsTitle(): String = when (languageCode) {
        "ta" -> "ஒரே நிகழ்வு, வேறு கண்கள்"
        else -> "Same moment, other eyes"
    }

    fun playMomentSeen(): String = when (languageCode) {
        "ta" -> "பார்த்தாய்"
        else -> "Seen"
    }

    fun playMomentNotSeen(): String = when (languageCode) {
        "ta" -> "இன்னும் பார்க்கவில்லை"
        else -> "Not seen yet"
    }

    fun playAgain(): String = when (languageCode) {
        "ta" -> "மீண்டும் விளையாடு"
        else -> "Play again"
    }

    /** Decision dialog: the tag under the thinking character ("Arulvendhan is thinking…"). */
    fun playIsThinking(name: String?): String = when (languageCode) {
        "ta" -> if (name != null) "$name யோசிக்கிறார்…" else "யோசிக்கிறார்…"
        else -> if (name != null) "$name is thinking…" else "Thinking…"
    }

    fun playStartFresh(): String = when (languageCode) {
        "ta" -> "புதிதாகத் தொடங்கு"
        else -> "Start fresh"
    }

    fun playAsMe(): String = when (languageCode) {
        "ta" -> "📷 நானாக விளையாடு"
        else -> "📷 Play as me"
    }

    fun playAsMeTitle(): String = when (languageCode) {
        "ta" -> "நானாக விளையாடு"
        else -> "Play as me"
    }

    fun playAsMePickHint(name: String): String = when (languageCode) {
        "ta" -> "ஒரு படத்தைத் தேர்ந்தெடு. அதை $name ஆக கார்ட்டூனாக வரைவோம்!"
        else -> "Choose a picture and we'll draw it as $name, in cartoon style!"
    }

    fun playAsMeChoosePicture(): String = when (languageCode) {
        "ta" -> "படத்தைத் தேர்ந்தெடு"
        else -> "Choose a picture"
    }

    fun playAsMeGrownUpTitle(): String = when (languageCode) {
        "ta" -> "பெரியவர்களுக்கு மட்டும்"
        else -> "For grown-ups"
    }

    fun playAsMeGrownUpHint(): String = when (languageCode) {
        "ta" -> "ஒரு படத்தைப் பயன்படுத்த, பெரியவர் இந்தக் கணக்கிற்குப் பதில் சொல்லவும்:"
        else -> "To use a picture, a grown-up please answer:"
    }

    fun playAsMeNext(): String = when (languageCode) {
        "ta" -> "அடுத்து"
        else -> "Next"
    }

    fun playAsMeConsentTitle(): String = when (languageCode) {
        "ta" -> "படத்தைப் பயன்படுத்த அனுமதி"
        else -> "Allow using a picture"
    }

    fun playAsMeConsentMessage(): String = when (languageCode) {
        "ta" -> "கார்ட்டூனை வரைய, நீங்கள் தேர்ந்தெடுக்கும் படம் எங்கள் AI படம் வரையும் சேவைக்கு (Google) அனுப்பப்படும். " +
            "அந்தப் படத்தையோ கார்ட்டூனையோ எங்கள் சர்வர்களில் நாங்கள் சேமிப்பதில்லை; கார்ட்டூன் இந்த போனில் மட்டும் இருக்கும். " +
            "பயன்படுத்த உங்களுக்கு அனுமதி உள்ள படத்தை மட்டும் தேர்ந்தெடுக்கவும்."
        else -> "To draw the cartoon, the picture you choose is sent to our AI picture service (Google). We don't keep the " +
            "picture or the cartoon on our servers; the cartoon stays on this phone only. Please only use a picture you " +
            "have permission to use."
    }

    fun playAsMeConsentAgree(): String = when (languageCode) {
        "ta" -> "சம்மதிக்கிறேன்"
        else -> "I agree"
    }

    fun playAsMeMaking(name: String): String = when (languageCode) {
        "ta" -> "உன்னை $name ஆக வரைகிறோம்…"
        else -> "Drawing you as $name…"
    }

    fun playAsMeMakingHint(): String = when (languageCode) {
        "ta" -> "இதற்கு ஒரு நிமிடம் ஆகலாம்"
        else -> "This can take about a minute"
    }

    fun playAsMePlay(): String = when (languageCode) {
        "ta" -> "விளையாடு!"
        else -> "Play!"
    }

    fun playAsMeAnotherPicture(): String = when (languageCode) {
        "ta" -> "வேறு படம்"
        else -> "Another picture"
    }

    fun playAsMeFailed(): String = when (languageCode) {
        "ta" -> "இந்தப் படத்தை வரைய முடியவில்லை. வேறு படத்தை முயற்சிக்கவும்."
        else -> "We couldn't draw this picture. Please try another one."
    }

    fun playDone(): String = when (languageCode) {
        "ta" -> "முடிந்தது"
        else -> "Done"
    }

    fun learnWithTamixaEmptyHint(): String = when (languageCode) {
        "ta" -> "Tamixa-வுடன் சேர்ந்து சின்னச் சின்ன விஷயங்களைக் கற்கும் கதைகள் தயாரானதும் இங்கே தோன்றும்."
        "kn" -> "Tamixa ಜೊತೆ ಚಿಕ್ಕ ಚಿಕ್ಕ ವಿಷಯಗಳನ್ನು ಕಲಿಯುವ ಕಥೆಗಳು ಸಿದ್ಧವಾದಾಗ ಇಲ್ಲಿ ಕಾಣಿಸುತ್ತವೆ."
        "ml" -> "Tamixa-യോടൊപ്പം ചെറിയ കാര്യങ്ങൾ പഠിക്കുന്ന കഥകൾ തയ്യാറാകുമ്പോൾ ഇവിടെ കാണാം."
        "te" -> "Tamixa తో చిన్న చిన్న విషయాలు నేర్చుకునే కథలు సిద్ధమైనప్పుడు ఇక్కడ కనిపిస్తాయి."
        "hi" -> "Tamixa के साथ छोटी-छोटी बातें सीखने वाली कहानियाँ तैयार होते ही यहाँ दिखेंगी।"
        else -> "Short stories where your child learns a small real-life skill with Tamixa will appear here when they're ready."
    }

    fun simulatorHubEmptyHint(): String = when (languageCode) {
        "ta" -> "கேட்கும்போதே உங்கள் குழந்தை பதில் சொல்லும் கதைகள் தயாரானதும் இங்கே தோன்றும்."
        "kn" -> "ಕೇಳುತ್ತಲೇ ನಿಮ್ಮ ಮಗು ಉತ್ತರಿಸುವ ಕಥೆಗಳು ಸಿದ್ಧವಾದಾಗ ಇಲ್ಲಿ ಕಾಣಿಸುತ್ತವೆ."
        "ml" -> "കേൾക്കുമ്പോൾ തന്നെ കുട്ടി ഉത്തരം നൽകുന്ന കഥകൾ തയ്യാറാകുമ്പോൾ ഇവിടെ കാണാം."
        "te" -> "వింటూనే మీ పిల్లలు సమాధానం చెప్పే కథలు సిద్ధమైనప్పుడు ఇక్కడ కనిపిస్తాయి."
        "hi" -> "सुनते-सुनते आपका बच्चा जिन कहानियों में जवाब चुनता है, वे तैयार होते ही यहाँ दिखेंगी।"
        else -> "Stories where your child answers questions while listening will appear here when they're ready."
    }

    fun crisisHelpTitle(): String = when (languageCode) {
        "ta" -> "உதவி & பாதுகாப்பு"
        "hi" -> "मदद और सुरक्षा"
        "te" -> "సంక్షోభ సహాయం & భద్రత"
        "kn" -> "ತುರ್ತು ಸಹಾಯ & ಸುರಕ್ಷತೆ"
        "ml" -> "അടിയന്തര സഹായവും സുരക്ഷയും"
        else -> "Crisis help & safety"
    }

    fun crisisHelpIntro(): String = when (languageCode) {
        "ta" -> "அரசு மற்றும் தேசிய உதவி எண்கள். தகவல்கள் மாறலாம்—அதிகாரப்பூர்வ தளங்களில் உறுதிப்படுத்தவும். Tamixa இந்த நிறுவனங்களுடன் இணைந்ததல்ல."
        "hi" -> "सरकारी/राष्ट्रीय हेल्पलाइन। जानकारी बदल सकती है—आधिकारिक साइटों पर जाँचें। Tamixa इन संगठनों से संबद्ध नहीं है।"
        "te" -> "భారతదేశంలోని ప్రజా హెల్ప్‌లైన్‌లు, పోర్టల్‌లు. నంబర్లు, సైట్లు మారవచ్చు—అధికారిక వనరుల్లో సరిచూసుకోండి. Tamixa కి ఈ సంస్థలతో సంబంధం లేదు."
        "kn" -> "ಭಾರತದ ಸಾರ್ವಜನಿಕ ಸಹಾಯವಾಣಿಗಳು ಮತ್ತು ಪೋರ್ಟಲ್‌ಗಳು. ಸಂಖ್ಯೆಗಳು ಮತ್ತು ಸೈಟ್‌ಗಳು ಬದಲಾಗಬಹುದು—ಅಧಿಕೃತ ಮೂಲಗಳಲ್ಲಿ ಪರಿಶೀಲಿಸಿ. Tamixa ಈ ಸಂಸ್ಥೆಗಳೊಂದಿಗೆ ಸಂಬಂಧ ಹೊಂದಿಲ್ಲ."
        "ml" -> "ഇന്ത്യയിലെ പൊതു ഹെൽപ്‌ലൈനുകളും പോർട്ടലുകളും. നമ്പറുകളും സൈറ്റുകളും മാറാം—ഔദ്യോഗിക ഉറവിടങ്ങളിൽ പരിശോധിക്കുക. Tamixa ഈ ഏജൻസികളുമായി ബന്ധപ്പെട്ടതല്ല."
        else -> "Public helplines and portals for India. Numbers and sites can change—verify on official sources. Tamixa is not affiliated with these agencies."
    }

    fun crisisHelp1930Title(): String = when (languageCode) {
        "ta" -> "முதல் 60 நிமிடங்கள் (ஆன்லைன் திருட்டு / ஏமாற்றம்)"
        "hi" -> "पहले 60 मिनट (ऑनलाइन चोरी / धोखा)"
        "te" -> "ఆన్‌లైన్ దొంగతనం లేదా మోసం అనుమానం వచ్చిన మొదటి గంట"
        "kn" -> "ಆನ್‌ಲೈನ್ ಕಳ್ಳತನ ಅಥವಾ ವಂಚನೆಯ ಶಂಕೆಯಾದ ನಂತರದ ಮೊದಲ ಗಂಟೆ"
        "ml" -> "ഓൺലൈൻ മോഷണമോ തട്ടിപ്പോ സംശയിച്ചതിനു ശേഷമുള്ള ആദ്യ മണിക്കൂർ"
        else -> "First hour after suspected online theft or fraud"
    }

    fun crisisHelpOpenWebsite(): String = when (languageCode) {
        "ta" -> "வலைத்தளம் திற"
        "hi" -> "वेबसाइट खोलें"
        "te" -> "వెబ్‌సైట్ తెరవండి"
        "kn" -> "ವೆಬ್‌ಸೈಟ್ ತೆರೆಯಿರಿ"
        "ml" -> "വെബ്സൈറ്റ് തുറക്കുക"
        else -> "Open website"
    }

    fun crisisHelpCall(displayNumber: String): String = when (languageCode) {
        "ta" -> "அழைப்பு: $displayNumber"
        "hi" -> "कॉल: $displayNumber"
        "te" -> "$displayNumber కి కాల్ చేయండి"
        "kn" -> "$displayNumber ಗೆ ಕರೆ ಮಾಡಿ"
        "ml" -> "$displayNumber-ലേക്ക് വിളിക്കുക"
        else -> "Call $displayNumber"
    }

    fun crisisHelpSms(displayNumber: String): String = when (languageCode) {
        "ta" -> "SMS: $displayNumber"
        "hi" -> "SMS: $displayNumber"
        "te" -> "$displayNumber కి SMS పంపండి"
        "kn" -> "$displayNumber ಗೆ SMS ಮಾಡಿ"
        "ml" -> "$displayNumber-ലേക്ക് SMS"
        else -> "SMS $displayNumber"
    }

    fun crisisHelpVaultTitle(): String = when (languageCode) {
        "ta" -> "உங்கள் பாதுகாப்பு குறிப்பேடு (சாதனத்தில் மட்டும்)"
        "hi" -> "आपकी सुरक्षा नोटबुक (केवल डिवाइस पर)"
        "te" -> "మీ భద్రతా నోట్‌బుక్ (ఈ పరికరంలో మాత్రమే)"
        "kn" -> "ನಿಮ್ಮ ಸುರಕ್ಷತಾ ನೋಟ್‌ಬುಕ್ (ಈ ಸಾಧನದಲ್ಲಿ ಮಾತ್ರ)"
        "ml" -> "നിങ്ങളുടെ സുരക്ഷാ നോട്ട്ബുക്ക് (ഈ ഉപകരണത്തിൽ മാത്രം)"
        else -> "Your safety notebook (on this device only)"
    }

    fun crisisHelpVaultHint(): String = when (languageCode) {
        "ta" -> "உள்ளூர் நிலையம், வங்கி RM, காப்பீட்டு TPA போன்ற எண்களை இங்கே எழுதவும். இது Tamixa சேவையகத்திற்கு அனுப்பப்படாது."
        "hi" -> "थाना, बैंक RM, बीमा TPA आदि के नंबर यहाँ लिखें। यह Tamixa सर्वर पर नहीं जाता।"
        "te" -> "స్థానిక పోలీసు, బ్యాంక్ RM, బీమా TPA మొదలైనవి రాసుకోండి. ఈ పాఠ్యం మీ ఫోన్‌లోనే ఉంటుంది, Tamixa కి పంపబడదు."
        "kn" -> "ಸ್ಥಳೀಯ ಪೊಲೀಸ್, ಬ್ಯಾಂಕ್ RM, ವಿಮಾ TPA ಮುಂತಾದವನ್ನು ಬರೆದಿಡಿ. ಈ ಪಠ್ಯ ನಿಮ್ಮ ಫೋನ್‌ನಲ್ಲೇ ಇರುತ್ತದೆ, Tamixa ಗೆ ಕಳುಹಿಸಲಾಗುವುದಿಲ್ಲ."
        "ml" -> "പ്രാദേശിക പോലീസ്, ബാങ്ക് RM, ഇൻഷുറൻസ് TPA തുടങ്ങിയവ കുറിച്ചിടുക. ഈ വാചകം നിങ്ങളുടെ ഫോണിൽ മാത്രം ഇരിക്കും, Tamixa-യിലേക്ക് അയയ്ക്കില്ല."
        else -> "Jot local police, bank RM, insurance TPA, etc. This text stays on your phone and is not sent to Tamixa."
    }

    fun crisisHelpVaultPlaceholder(): String = when (languageCode) {
        "ta" -> "எ.கா: நிலையம் …, RM …"
        "hi" -> "उदा.: थाना …, RM …"
        "te" -> "ఉదా. పోలీస్ స్టేషన్ …, RM …"
        "kn" -> "ಉದಾ. ಪೊಲೀಸ್ ಠಾಣೆ …, RM …"
        "ml" -> "ഉദാ. പോലീസ് സ്റ്റേഷൻ …, RM …"
        else -> "e.g. Police station …, RM …"
    }

    fun crisisHelpVaultSave(): String = when (languageCode) {
        "ta" -> "சேமி"
        "hi" -> "सेव करें"
        "te" -> "పరికరంలో సేవ్ చేయండి"
        "kn" -> "ಸಾಧನದಲ್ಲಿ ಉಳಿಸಿ"
        "ml" -> "ഉപകരണത്തിൽ സേവ് ചെയ്യുക"
        else -> "Save locally"
    }

    fun crisisHelpVaultSaved(): String = when (languageCode) {
        "ta" -> "சேமிக்கப்பட்டது"
        "hi" -> "सेव हो गया"
        "te" -> "పరికరంలో సేవ్ అయింది"
        "kn" -> "ಸಾಧನದಲ್ಲಿ ಉಳಿಸಲಾಗಿದೆ"
        "ml" -> "ഉപകരണത്തിൽ സേവ് ചെയ്തു"
        else -> "Saved on device"
    }

    fun crisisHelpDisclaimer(): String = when (languageCode) {
        "ta" -> "இது சட்ட அல்லது மருத்துவ ஆலோசனை அல்ல. அவசரத்தில் 108/100 அல்லது உங்கள் மருத்துவரை அணுகவும்."
        "hi" -> "यह कानूनी या चिकित्सा सलाह नहीं है। आपात में 108/100 या डॉक्टर से संपर्क करें।"
        "te" -> "ఇది చట్టపరమైన లేదా వైద్య సలహా కాదు. అత్యవసర పరిస్థితుల్లో స్థానిక అత్యవసర నంబర్లను లేదా మీ వైద్యుడిని సంప్రదించండి."
        "kn" -> "ಇದು ಕಾನೂನು ಅಥವಾ ವೈದ್ಯಕೀಯ ಸಲಹೆ ಅಲ್ಲ. ತುರ್ತು ಸಂದರ್ಭಗಳಲ್ಲಿ ಸ್ಥಳೀಯ ತುರ್ತು ಸಂಖ್ಯೆಗಳನ್ನು ಅಥವಾ ನಿಮ್ಮ ವೈದ್ಯರನ್ನು ಸಂಪರ್ಕಿಸಿ."
        "ml" -> "ഇത് നിയമ ഉപദേശമോ വൈദ്യ ഉപദേശമോ അല്ല. അടിയന്തര സാഹചര്യങ്ങളിൽ പ്രാദേശിക അടിയന്തര നമ്പറുകളോ നിങ്ങളുടെ ഡോക്ടറെയോ ബന്ധപ്പെടുക."
        else -> "Not legal or medical advice. For emergencies use local emergency numbers or your clinician."
    }

    // --- Crisis workflow navigator (offline checklists; not legal/medical advice) ---

    fun crisisNavigatorTitle(): String = when (languageCode) {
        "ta" -> "அவசர வழிகாட்டி"
        "hi" -> "संकट नेविगेटर"
        "te" -> "సంక్షోభ దశలు"
        "kn" -> "ತುರ್ತು ಕ್ರಮಗಳು"
        "ml" -> "അടിയന്തര നടപടിക്രമം"
        else -> "Crisis workflow"
    }

    fun crisisNavigatorIntro(): String = when (languageCode) {
        "ta" ->
            "இணையம் மெதுவாக இருந்தாலும் இந்த திரை வேலை செய்யும். படிகளை உரத்தாகப் படித்து அல்லது அணுகல்தன்மை உதவியைப் பயன்படுத்தவும். Tamixa அரசு/என்ஜிஓக்களுடன் இணைந்ததல்ல—அதிகாரப்பூர்வ தளங்களைச் சரிபார்க்கவும்."
        "hi" ->
            "इंटरनेट धीमा हो तब भी यह स्क्रीन काम करती है। कदम ज़ोर से पढ़ें या एक्सेसिबिलिटी से सुनें। Tamixa सरकार/NGO से जुड़ा नहीं—आधिकारिक स्रोत चेक करें।"
        "te" -> "నెమ్మదైన కనెక్షన్‌లో కూడా పనిచేస్తుంది—అన్ని దశలూ మీ ఫోన్‌లోనే ఉన్నాయి. వాటిని గట్టిగా చదవండి లేదా యాక్సెసిబిలిటీ రీడ్-అవుట్ వాడండి. Tamixa ప్రభుత్వ లేదా NGO సేవ కాదు—అధికారిక వనరుల్లో సరిచూసుకోండి."
        "kn" -> "ನಿಧಾನ ಸಂಪರ್ಕದಲ್ಲೂ ಕೆಲಸ ಮಾಡುತ್ತದೆ—ಎಲ್ಲಾ ಹಂತಗಳು ನಿಮ್ಮ ಫೋನ್‌ನಲ್ಲೇ ಇವೆ. ಅವುಗಳನ್ನು ಜೋರಾಗಿ ಓದಿ ಅಥವಾ ಪ್ರವೇಶಸಾಧ್ಯತೆಯ ಓದುವಿಕೆ ಬಳಸಿ. Tamixa ಸರ್ಕಾರಿ ಅಥವಾ NGO ಸೇವೆಯಲ್ಲ—ಅಧಿಕೃತ ಮೂಲಗಳಲ್ಲಿ ಪರಿಶೀಲಿಸಿ."
        "ml" -> "വേഗം കുറഞ്ഞ കണക്ഷനിലും പ്രവർത്തിക്കും—എല്ലാ ഘട്ടങ്ങളും നിങ്ങളുടെ ഫോണിൽ തന്നെയുണ്ട്. ഉറക്കെ വായിക്കുക അല്ലെങ്കിൽ ആക്സസിബിലിറ്റി റീഡ്-ഔട്ട് ഉപയോഗിക്കുക. Tamixa ഒരു സർക്കാർ അല്ലെങ്കിൽ NGO സേവനമല്ല—ഔദ്യോഗിക ഉറവിടങ്ങളിൽ പരിശോധിക്കുക."
        else ->
            "Works even on a slow connection—all steps are on your phone. Read them aloud or use accessibility read-out. Tamixa is not a government or NGO service—verify on official sources."
    }

    fun crisisNavigatorChoosePrompt(): String = when (languageCode) {
        "ta" -> "எது நடக்கிறது?"
        "hi" -> "क्या हुआ है?"
        "te" -> "ఏ రకమైన అత్యవసర పరిస్థితి?"
        "kn" -> "ಯಾವ ರೀತಿಯ ತುರ್ತು ಪರಿಸ್ಥಿತಿ?"
        "ml" -> "ഏതുതരം അടിയന്തര സാഹചര്യം?"
        else -> "What kind of emergency?"
    }

    fun crisisNavigatorWorkflowMoney(): String = when (languageCode) {
        "ta" -> "பணம் / ஆன்லைன் மோசடி"
        "hi" -> "पैसा / ऑनलाइन धोखा"
        "te" -> "డబ్బు / ఆన్‌లైన్ మోసం"
        "kn" -> "ಹಣ / ಆನ್‌ಲೈನ್ ವಂಚನೆ"
        "ml" -> "പണം / ഓൺലൈൻ തട്ടിപ്പ്"
        else -> "Money / online fraud"
    }

    fun crisisNavigatorWorkflowPolice(): String = when (languageCode) {
        "ta" -> "காவல்துறை / புகார்"
        "hi" -> "पुलिस / शिकायत"
        "te" -> "పోలీసు / ఫిర్యాదు"
        "kn" -> "ಪೊಲೀಸ್ / ದೂರು"
        "ml" -> "പോലീസ് / പരാതി"
        else -> "Police / complaint"
    }

    fun crisisNavigatorWorkflowMedical(): String = when (languageCode) {
        "ta" -> "மருத்துவ அவசரம்"
        "hi" -> "चिकित्सा आपात"
        "te" -> "వైద్య అత్యవసరం"
        "kn" -> "ವೈದ್ಯಕೀಯ ತುರ್ತು"
        "ml" -> "വൈദ്യ അടിയന്തരാവസ്ഥ"
        else -> "Medical emergency"
    }

    fun crisisNavigatorScriptMoneyTitle(): String = when (languageCode) {
        "ta" -> "முதல் 60 நிமிடங்கள் — பணம் / UPI / கார்டு"
        "hi" -> "पहले 60 मिनट — पैसा / UPI / कार्ड"
        "te" -> "మొదటి గంట — డబ్బు / UPI / కార్డ్ మోసం"
        "kn" -> "ಮೊದಲ ಗಂಟೆ — ಹಣ / UPI / ಕಾರ್ಡ್ ವಂಚನೆ"
        "ml" -> "ആദ്യ മണിക്കൂർ — പണം / UPI / കാർഡ് തട്ടിപ്പ്"
        else -> "First hour — money / UPI / card fraud"
    }

    fun crisisNavigatorScriptMoneyBody(): String = when (languageCode) {
        "ta" ->
            "1) 1930-ஐ உடனே அழைக்கவும். வங்கி பெயர், தோராயத் தொகை, நேரம், உங்கள் பெயர் (முழு PAN சொல்ல வேண்டியதில்லை) தயாராக வைக்கவும்.\n" +
                "2) வங்கி செயலியைத் திறந்து கார்டு/கணக்கு முடக்கம் அல்லது 'Block' தேடுங்கள்—வங்கிக்கு வங்கி பொத்தான் வேறுபடும்.\n" +
                "3) SMS, UPI, மின்னஞ்சல் திரைப்பிடிப்புகளை எடுக்கவும்; சான்றுகளை நீக்காதீர்கள்.\n" +
                "4) பாதுகாப்பான பிணையத்தில் cybercrime.gov.in புகார் பதிவு செய்யவும்.\n" +
                "5) சாதனம் சந்தேகமானால் முக்கிய கடவுச்சொற்களை சுத்தமான சாதனத்தில் மாற்றவும்.\n" +
                "6) நம்பகமான ஒருவருக்குத் தெரிவிக்கவும்."
        "hi" ->
            "1) तुरंत 1930 पर कॉल करें। बैंक नाम, लगभग राशि, समय, आपका नाम (पूरा PAN ज़रूरी नहीं) तैयार रखें।\n" +
                "2) बैंक ऐप खोलकर कार्ड/खाता ब्लॉक या 'Block' ढूँढें—हर बैंक में जगह अलग हो सकती है।\n" +
                "3) SMS, UPI, ईमेल के स्क्रीनशॉट लें; सबूत मिटाएँ नहीं।\n" +
                "4) सुरक्षित नेटवर्क पर cybercrime.gov.in पर रिपोर्ट दर्ज करें।\n" +
                "5) डिवाइस पर शक हो तो साफ़ डिवाइस से अहम पासवर्ड बदलें।\n" +
                "6) भरोसेमंद व्यक्ति को बताएँ।"
        "te" -> "1) వెంటనే 1930 కి కాల్ చేయండి. సిద్ధంగా ఉంచుకోండి: బ్యాంక్ పేరు, సుమారు మొత్తం, సమయం, మీ పేరు (పూర్తి PAN నోటితో చెప్పాల్సిన అవసరం ఉండకూడదు).\n" +
                "2) మీ బ్యాంక్ యాప్ తెరిచి కార్డ్ లేదా ఖాతాకు బ్లాక్/ఫ్రీజ్ ఎంపిక కనుగొనండి—బటన్ పేరు బ్యాంకును బట్టి మారుతుంది.\n" +
                "3) SMS, UPI, ఇమెయిల్ ఆధారాలను స్క్రీన్‌షాట్ తీయండి; సందేశాలను తొలగించవద్దు.\n" +
                "4) సురక్షితమైన నెట్‌వర్క్‌లో ఉన్నప్పుడు cybercrime.gov.in లో ఫిర్యాదు చేసి, రసీదు IDలను భద్రపరచండి.\n" +
                "5) పరికరం హ్యాక్ అయి ఉండవచ్చనిపిస్తే, ముఖ్యమైన పాస్‌వర్డ్‌లను వేరే సురక్షిత పరికరం నుండి మార్చండి.\n" +
                "6) మీరు ఒంటరిగా ఎదుర్కోకుండా, నమ్మకమైన ఒక వ్యక్తికి చెప్పండి."
        "kn" -> "1) ತಕ್ಷಣ 1930 ಗೆ ಕರೆ ಮಾಡಿ. ಸಿದ್ಧವಾಗಿಡಿ: ಬ್ಯಾಂಕ್ ಹೆಸರು, ಅಂದಾಜು ಮೊತ್ತ, ಸಮಯ, ನಿಮ್ಮ ಹೆಸರು (ಪೂರ್ಣ PAN ಅನ್ನು ಬಾಯಿಮಾತಿನಲ್ಲಿ ಹೇಳುವ ಅಗತ್ಯವಿರಬಾರದು).\n" +
                "2) ನಿಮ್ಮ ಬ್ಯಾಂಕ್ ಆ್ಯಪ್ ತೆರೆದು ಕಾರ್ಡ್ ಅಥವಾ ಖಾತೆಯನ್ನು ಬ್ಲಾಕ್/ಫ್ರೀಜ್ ಮಾಡುವ ಆಯ್ಕೆ ಹುಡುಕಿ—ಬಟನ್ ಹೆಸರು ಬ್ಯಾಂಕಿನಿಂದ ಬ್ಯಾಂಕಿಗೆ ಬದಲಾಗುತ್ತದೆ.\n" +
                "3) SMS, UPI ಮತ್ತು ಇಮೇಲ್ ಸಾಕ್ಷ್ಯಗಳ ಸ್ಕ್ರೀನ್‌ಶಾಟ್ ತೆಗೆಯಿರಿ; ಸಂದೇಶಗಳನ್ನು ಅಳಿಸಬೇಡಿ.\n" +
                "4) ಸುರಕ್ಷಿತ ನೆಟ್‌ವರ್ಕ್‌ನಲ್ಲಿರುವಾಗ cybercrime.gov.in ನಲ್ಲಿ ದೂರು ದಾಖಲಿಸಿ, ಸ್ವೀಕೃತಿ ID ಗಳನ್ನು ಇಟ್ಟುಕೊಳ್ಳಿ.\n" +
                "5) ಸಾಧನಕ್ಕೆ ಧಕ್ಕೆಯಾಗಿರಬಹುದು ಎನಿಸಿದರೆ, ಇನ್ನೊಂದು ಸುರಕ್ಷಿತ ಸಾಧನದಿಂದ ಮುಖ್ಯ ಪಾಸ್‌ವರ್ಡ್‌ಗಳನ್ನು ಬದಲಿಸಿ.\n" +
                "6) ನೀವು ಒಬ್ಬರೇ ನಿಭಾಯಿಸಬೇಕಾಗದಂತೆ ನಂಬಿಕಸ್ಥ ಒಬ್ಬರಿಗೆ ತಿಳಿಸಿ."
        "ml" -> "1) ഉടൻ 1930-ൽ വിളിക്കുക. ഇവ തയ്യാറാക്കി വെക്കുക: ബാങ്കിന്റെ പേര്, ഏകദേശ തുക, സമയം, നിങ്ങളുടെ പേര് (മുഴുവൻ PAN വാക്കാൽ പറയേണ്ടതില്ല).\n" +
                "2) ബാങ്ക് ആപ്പ് തുറന്ന് കാർഡോ അക്കൗണ്ടോ ബ്ലോക്ക്/ഫ്രീസ് ചെയ്യാനുള്ള ഓപ്ഷൻ കണ്ടെത്തുക—ബട്ടണിന്റെ പേര് ബാങ്ക് അനുസരിച്ച് മാറാം.\n" +
                "3) SMS, UPI, ഇമെയിൽ തെളിവുകളുടെ സ്ക്രീൻഷോട്ട് എടുക്കുക; സന്ദേശങ്ങൾ ഡിലീറ്റ് ചെയ്യരുത്.\n" +
                "4) സുരക്ഷിതമായ നെറ്റ്‌വർക്കിൽ എത്തുമ്പോൾ cybercrime.gov.in-ൽ റിപ്പോർട്ട് ഫയൽ ചെയ്ത് അക്നോളജ്മെന്റ് ID-കൾ സൂക്ഷിക്കുക.\n" +
                "5) ഉപകരണം അപകടത്തിലായിരിക്കാമെങ്കിൽ, മറ്റൊരു സുരക്ഷിത ഉപകരണത്തിൽ നിന്ന് പ്രധാന പാസ്‌വേഡുകൾ മാറ്റുക.\n" +
                "6) വിശ്വസ്തനായ ഒരാളോട് പറയുക, അങ്ങനെ നിങ്ങൾ ഒറ്റയ്ക്ക് കൈകാര്യം ചെയ്യേണ്ടിവരില്ല."
        else ->
            "1) Call 1930 immediately. Have ready: bank name, approximate amount, time, your name (you should not need to share full PAN verbally).\n" +
                "2) Open your bank app and find block/freeze for card or account—the exact button name varies by bank.\n" +
                "3) Screenshot SMS, UPI, and email evidence; do not delete messages.\n" +
                "4) When on a safe network, file a report at cybercrime.gov.in and keep acknowledgement IDs.\n" +
                "5) If the device may be compromised, change critical passwords from another clean device.\n" +
                "6) Tell one trusted person so you are not handling it alone."
    }

    fun crisisNavigatorScriptPoliceTitle(): String = when (languageCode) {
        "ta" -> "காவல் நிலையம் / FIR"
        "hi" -> "थाना / FIR"
        "te" -> "పోలీస్ స్టేషన్ / FIR"
        "kn" -> "ಪೊಲೀಸ್ ಠಾಣೆ / FIR"
        "ml" -> "പോലീസ് സ്റ്റേഷൻ / FIR"
        else -> "Police station / FIR"
    }

    fun crisisNavigatorScriptPoliceBody(): String = when (languageCode) {
        "ta" ->
            "1) அமைதியாக இருங்கள். அதிகாரியின் பெயர், பதவி, நிலையம் கேட்க உரிமை உள்ளது.\n" +
                "2) குற்றப் புகார் (FIR) உரிமை — மறுக்கப்பட்டால் மூத்த அதிகாரியிடம் கேள்வி; எழுதப்பட்ட மறுப்பு கேட்கலாம்.\n" +
                "3) வெற்று காகிதங்களில் கையொப்பம் இட வேண்டாம்; நகல் கேட்கவும்.\n" +
                "4) சாட்சிகளின் தொடர்பு குறித்துக் கொள்ளுங்கள்.\n" +
                "5) இலவச சட்ட உதவி: NALSA 15100 அல்லது மாநில சட்ட உதவி வசதிகள்.\n" +
                "6) உயிருக்கு அச்சுறுத்தல் இருந்தால் உள்ளூர் அவசர எண்ணை அழைக்கவும்."
        "hi" ->
            "1) शांत रहें। अधिकारी का नाम, पद, थाना पूछ सकते हैं।\n" +
                "2) FIR का अधिकार है—मना हो तो वरिष्ठ अधिकारी से बात करें; लिखित अस्वीकार माँग सकते हैं।\n" +
                "3) खाली कागज़ पर दस्तखत न करें; कॉपी माँगें।\n" +
                "4) गवाहों के संपर्क नोट करें।\n" +
                "5) मुफ़्त कानूनी मदद: NALSA 15100 या राज्य लीगल सेवा।\n" +
                "6) जान का ख़तरा हो तो स्थानीय आपात नंबर पर कॉल करें।"
        "te" -> "1) ప్రశాంతంగా ఉండండి. అధికారి పేరు, హోదా, పోలీస్ స్టేషన్ అడగవచ్చు.\n" +
                "2) తీవ్రమైన గుర్తించదగిన నేరాలకు సాధారణంగా FIR నమోదు చేయాలి; నిరాకరిస్తే, సీనియర్ అధికారికి తెలియజేసి, నిరాకరణను రాతపూర్వకంగా అడగండి.\n" +
                "3) ఖాళీ కాగితాలపై సంతకం చేయవద్దు; మీరు సంతకం చేసిన వాటి కాపీలు అడగండి.\n" +
                "4) సురక్షితమైతే, సాక్షుల సంప్రదింపు వివరాలు రాసుకోండి.\n" +
                "5) ఉచిత న్యాయ సహాయం: NALSA 15100 లేదా మీ రాష్ట్ర న్యాయ సేవల సంస్థ.\n" +
                "6) ప్రాణానికి తక్షణ ప్రమాదం ఉంటే, మీ స్థానిక అత్యవసర నంబర్‌కు కాల్ చేయండి."
        "kn" -> "1) ಶಾಂತವಾಗಿರಿ. ಅಧಿಕಾರಿಯ ಹೆಸರು, ಹುದ್ದೆ ಮತ್ತು ಪೊಲೀಸ್ ಠಾಣೆಯನ್ನು ನೀವು ಕೇಳಬಹುದು.\n" +
                "2) ಗಂಭೀರ ಸಂಜ್ಞೇಯ ಅಪರಾಧಗಳಿಗೆ ಸಾಮಾನ್ಯವಾಗಿ FIR ದಾಖಲಾಗಬೇಕು; ನಿರಾಕರಿಸಿದರೆ ಹಿರಿಯ ಅಧಿಕಾರಿಯ ಬಳಿ ಹೋಗಿ, ನಿರಾಕರಣೆಯ ಲಿಖಿತ ದಾಖಲೆ ಕೇಳುವುದನ್ನು ಪರಿಗಣಿಸಿ.\n" +
                "3) ಖಾಲಿ ಕಾಗದಗಳಿಗೆ ಸಹಿ ಮಾಡಬೇಡಿ; ನೀವು ಸಹಿ ಮಾಡುವುದರ ಪ್ರತಿಗಳನ್ನು ಕೇಳಿ.\n" +
                "4) ಸುರಕ್ಷಿತವಾಗಿದ್ದರೆ ಸಾಕ್ಷಿಗಳ ಸಂಪರ್ಕ ವಿವರಗಳನ್ನು ಬರೆದಿಡಿ.\n" +
                "5) ಉಚಿತ ಕಾನೂನು ನೆರವು: NALSA 15100 ಅಥವಾ ನಿಮ್ಮ ರಾಜ್ಯ ಕಾನೂನು ಸೇವಾ ಪ್ರಾಧಿಕಾರ.\n" +
                "6) ಜೀವಕ್ಕೆ ತಕ್ಷಣದ ಅಪಾಯವಿದ್ದರೆ, ನಿಮ್ಮ ಸ್ಥಳೀಯ ತುರ್ತು ಸಂಖ್ಯೆಗೆ ಕರೆ ಮಾಡಿ."
        "ml" -> "1) ശാന്തരായിരിക്കുക. ഉദ്യോഗസ്ഥന്റെ പേര്, പദവി, പോലീസ് സ്റ്റേഷൻ എന്നിവ ചോദിക്കാം.\n" +
                "2) ഗുരുതരമായ കോഗ്നിസബിൾ കുറ്റങ്ങൾക്ക് സാധാരണയായി FIR രജിസ്റ്റർ ചെയ്യണം; നിരസിച്ചാൽ മുതിർന്ന ഉദ്യോഗസ്ഥനെ സമീപിക്കുക, നിരസിച്ചതിന്റെ രേഖാമൂലമുള്ള രേഖ ചോദിക്കുന്നത് പരിഗണിക്കുക.\n" +
                "3) ശൂന്യമായ പേപ്പറുകളിൽ ഒപ്പിടരുത്; ഒപ്പിടുന്നവയുടെ പകർപ്പുകൾ ചോദിക്കുക.\n" +
                "4) സുരക്ഷിതമെങ്കിൽ സാക്ഷികളുടെ ബന്ധപ്പെടാനുള്ള വിവരങ്ങൾ കുറിച്ചെടുക്കുക.\n" +
                "5) സൗജന്യ നിയമ സഹായം: NALSA 15100 അല്ലെങ്കിൽ നിങ്ങളുടെ സംസ്ഥാന ലീഗൽ സർവീസസ് അതോറിറ്റി.\n" +
                "6) ജീവന് ഉടനടി അപകടമുണ്ടെങ്കിൽ, പ്രാദേശിക അടിയന്തര നമ്പർ ഉപയോഗിക്കുക."
        else ->
            "1) Stay calm. You may ask for the officer’s name, rank, and police station.\n" +
                "2) Serious cognizable offences generally merit an FIR; if refused, escalate to a senior officer and consider asking for a written refusal record.\n" +
                "3) Avoid signing blank papers; ask for copies of what you sign.\n" +
                "4) Note witness contact details if safe to do so.\n" +
                "5) Free legal aid: NALSA 15100 or your state legal services authority.\n" +
                "6) If there is immediate danger to life, use your local emergency number."
    }

    fun crisisNavigatorScriptMedicalTitle(): String = when (languageCode) {
        "ta" -> "மருத்துவமனை / காப்பீடு"
        "hi" -> "अस्पताल / बीमा"
        "te" -> "ఆసుపత్రి / బీమా"
        "kn" -> "ಆಸ್ಪತ್ರೆ / ವಿಮೆ"
        "ml" -> "ആശുപത്രി / ഇൻഷുറൻസ്"
        else -> "Hospital / insurance"
    }

    fun crisisNavigatorScriptMedicalBody(): String = when (languageCode) {
        "ta" ->
            "1) உயிருக்கு அபாயம்: உடனே 112/108 அல்லது உங்கள் பகுதி அவசர எண்.\n" +
                "2) அடையாளம், காப்பீட்டு விவரங்கள், மருந்து ஒவ்வாமை பட்டியல் தயாராக வைக்கவும்.\n" +
                "3) பில் உருப்படிவாக கேட்கும் உரிமை; மருத்துவர் பெயர் குறித்துக் கொள்ளுங்கள்.\n" +
                "4) PM-JAY / அரசு திட்ட விசாரணை: 14555.\n" +
                "5) மன அழுத்தம் கடுமையாக இருந்தால் KIRAN 18005990019 அல்லது iCALL போன்ற வரிகளைப் பயன்படுத்தவும்."
        "hi" ->
            "1) जान का ख़तरा: तुरंत 112/108 या स्थानीय आपात नंबर।\n" +
                "2) पहचान, बीमा विवरण, एलर्जी की सूची तैयार रखें।\n" +
                "3) आइटमाइज़्ड बिल माँग सकते हैं; डॉक्टर का नाम नोट करें।\n" +
                "4) PM-JAY / सरकारी योजना जानकारी: 14555।\n" +
                "5) गंभीर मानसिक संकट में KIRAN 18005990019 या iCALL जैसी लाइनें देखें।"
        "te" -> "1) ప్రాణాపాయ అత్యవసరం: వెంటనే 112/108 లేదా మీ స్థానిక అత్యవసర నంబర్‌కు కాల్ చేయండి.\n" +
                "2) వీలైతే ID, బీమా వివరాలు, అలర్జీ జాబితా సిద్ధంగా ఉంచుకోండి.\n" +
                "3) వివరమైన బిల్లు అడగవచ్చు; చికిత్స చేసే డాక్టర్ పేరు రాసుకోండి.\n" +
                "4) ప్రభుత్వ ఆరోగ్య పథకాల ప్రశ్నలు (ఉదా. PM-JAY): 14555.\n" +
                "5) తీవ్రమైన మానసిక ఆరోగ్య సంక్షోభం: KIRAN 18005990019 లేదా iCALL సంప్రదించండి (కింద ధృవీకరించిన లింక్‌లు చూడండి)."
        "kn" -> "1) ಜೀವಕ್ಕೆ ಅಪಾಯವಿರುವ ತುರ್ತು: ತಕ್ಷಣ 112/108 ಅಥವಾ ನಿಮ್ಮ ಸ್ಥಳೀಯ ತುರ್ತು ಸಂಖ್ಯೆಗೆ ಕರೆ ಮಾಡಿ.\n" +
                "2) ಸಾಧ್ಯವಾದರೆ ID, ವಿಮಾ ವಿವರಗಳು ಮತ್ತು ಅಲರ್ಜಿ ಪಟ್ಟಿಯನ್ನು ಸಿದ್ಧವಾಗಿಡಿ.\n" +
                "3) ನೀವು ವಿವರವಾದ ಬಿಲ್ ಕೇಳಬಹುದು; ಚಿಕಿತ್ಸೆ ನೀಡುವ ವೈದ್ಯರ ಹೆಸರನ್ನು ಬರೆದಿಡಿ.\n" +
                "4) ಸರ್ಕಾರಿ ಆರೋಗ್ಯ ಯೋಜನೆಯ ಪ್ರಶ್ನೆಗಳು (ಉದಾ. PM-JAY): 14555.\n" +
                "5) ತೀವ್ರ ಮಾನಸಿಕ ಆರೋಗ್ಯ ಸಂಕಷ್ಟ: KIRAN 18005990019 ಅಥವಾ iCALL ಅನ್ನು ಪರಿಗಣಿಸಿ (ಕೆಳಗಿನ ಪರಿಶೀಲಿತ ಲಿಂಕ್‌ಗಳನ್ನು ನೋಡಿ)."
        "ml" -> "1) ജീവന് ഭീഷണിയുള്ള അടിയന്തരാവസ്ഥ: ഉടൻ 112/108 അല്ലെങ്കിൽ പ്രാദേശിക അടിയന്തര നമ്പറിൽ വിളിക്കുക.\n" +
                "2) കഴിയുമെങ്കിൽ ID, ഇൻഷുറൻസ് വിവരങ്ങൾ, അലർജി ലിസ്റ്റ് എന്നിവ തയ്യാറാക്കി വെക്കുക.\n" +
                "3) വിശദമായ ബിൽ ചോദിക്കാം; ചികിത്സിക്കുന്ന ഡോക്ടറുടെ പേര് കുറിച്ചെടുക്കുക.\n" +
                "4) സർക്കാർ ആരോഗ്യ പദ്ധതി സംശയങ്ങൾ (ഉദാ. PM-JAY): 14555.\n" +
                "5) ഗുരുതരമായ മാനസികാരോഗ്യ പ്രതിസന്ധി: KIRAN 18005990019 അല്ലെങ്കിൽ iCALL പരിഗണിക്കുക (താഴെയുള്ള പരിശോധിച്ച ലിങ്കുകൾ കാണുക)."
        else ->
            "1) Life-threatening emergency: call 112/108 or your local emergency number immediately.\n" +
                "2) Keep ID, insurance details, and allergy list ready if you can.\n" +
                "3) You can ask for an itemized bill; note the treating doctor’s name.\n" +
                "4) Government health scheme queries (e.g. PM-JAY): 14555.\n" +
                "5) Severe mental health crisis: consider KIRAN 18005990019 or iCALL (see verified links below)."
    }

    fun crisisNavigatorExpertsTitle(): String = when (languageCode) {
        "ta" -> "சரிபார்க்கப்பட்ட அமைப்புகள் (வணிகமில்லா)"
        "hi" -> "सत्यापित संस्थाएँ (गैर-व्यावसायिक सूचना)"
        "te" -> "ధృవీకరించిన సంస్థలు (సమాచారం కోసం, వాణిజ్యేతర)"
        "kn" -> "ಪರಿಶೀಲಿತ ಸಂಸ್ಥೆಗಳು (ಮಾಹಿತಿಗಾಗಿ, ವಾಣಿಜ್ಯೇತರ)"
        "ml" -> "പരിശോധിച്ച സംഘടനകൾ (വിവരത്തിനായി, വാണിജ്യേതരം)"
        else -> "Verified organisations (informational, non-commercial)"
    }

    fun crisisNavigatorExpertsIntro(): String = when (languageCode) {
        "ta" -> "Tamixa இவற்றை உறுதிப்படுத்தாது; இணைப்புகள் மாறலாம். அதிகாரப்பூர்வ தளத்தில் சரிபார்க்கவும்."
        "hi" -> "Tamixa इन्हें प्रमाणित नहीं करता; लिंक बदल सकते हैं—आधिकारिक साइट देखें।"
        "te" -> "Tamixa ఈ సంస్థలను సమర్థించదు; లింక్‌లు మారవచ్చు—వారి అధికారిక సైట్లలో సరిచూసుకోండి."
        "kn" -> "Tamixa ಈ ಗುಂಪುಗಳನ್ನು ಅನುಮೋದಿಸುವುದಿಲ್ಲ; ಲಿಂಕ್‌ಗಳು ಬದಲಾಗಬಹುದು—ಅವರ ಅಧಿಕೃತ ಸೈಟ್‌ಗಳಲ್ಲಿ ಪರಿಶೀಲಿಸಿ."
        "ml" -> "Tamixa ഈ സംഘടനകളെ ശുപാർശ ചെയ്യുന്നില്ല; ലിങ്കുകൾ മാറാം—അവരുടെ ഔദ്യോഗിക സൈറ്റുകളിൽ പരിശോധിക്കുക."
        else -> "Tamixa does not endorse these groups; links may change—verify on their official sites."
    }

    fun crisisNavigatorOpenHelplines(): String = when (languageCode) {
        "ta" -> "முழு ஹெல்ப்லைன் பட்டியல் & பாதுகாப்பு குறிப்பேடு"
        "hi" -> "पूरी हेल्पलाइन सूची और सुरक्षा नोटबुक"
        "te" -> "పూర్తి హెల్ప్‌లైన్ జాబితా & భద్రతా నోట్‌బుక్"
        "kn" -> "ಪೂರ್ಣ ಸಹಾಯವಾಣಿ ಪಟ್ಟಿ & ಸುರಕ್ಷತಾ ನೋಟ್‌ಬುಕ್"
        "ml" -> "മുഴുവൻ ഹെൽപ്‌ലൈൻ ലിസ്റ്റും സുരക്ഷാ നോട്ട്ബുക്കും"
        else -> "Full helpline list & safety notebook"
    }

    fun crisisNavigatorListenAloud(): String = when (languageCode) {
        "ta" -> "படிகளை உரத்தொலியில் கேள்"
        "hi" -> "कदम ज़ोर से सुनें"
        "te" -> "దశలను గట్టిగా వినండి"
        "kn" -> "ಹಂತಗಳನ್ನು ಜೋರಾಗಿ ಕೇಳಿ"
        "ml" -> "ഘട്ടങ്ങൾ ഉറക്കെ കേൾക്കുക"
        else -> "Listen to steps aloud"
    }

    fun crisisNavigatorStopSpeaking(): String = when (languageCode) {
        "ta" -> "நிறுத்து"
        "hi" -> "रोकें"
        "te" -> "ఆపండి"
        "kn" -> "ನಿಲ್ಲಿಸಿ"
        "ml" -> "നിർത്തുക"
        else -> "Stop"
    }

    fun crisisNavigatorEntryFromHelp(): String = when (languageCode) {
        "ta" -> "அவசர வழிகாட்டி (படிநிலைகள்)"
        "hi" -> "संकट वर्कफ़्लो (चेकलिस्ट)"
        "te" -> "అత్యవసర దశలు (ఒక్కొక్కటిగా)"
        "kn" -> "ತುರ್ತು ಕ್ರಮಗಳು (ಹಂತ ಹಂತವಾಗಿ)"
        "ml" -> "അടിയന്തര നടപടിക്രമം (ഘട്ടം ഘട്ടമായി)"
        else -> "Emergency workflow (step-by-step)"
    }

    /** Non-profit / public-interest signposts; URLs are informational. */
    fun crisisNavigatorExpertResources(): List<CrisisHelpline> {
        val cyTitle = when (languageCode) {
            "ta" -> "Cyber Saathi — சைபர் விழிப்புணர்வு"
            "hi" -> "Cyber Saathi — साइबर जागरूकता"
            "te" -> "Cyber Saathi — సైబర్ భద్రతా అవగాహన"
            "kn" -> "Cyber Saathi — ಸೈಬರ್ ಸುರಕ್ಷತಾ ಜಾಗೃತಿ"
            "ml" -> "Cyber Saathi — സൈബർ സുരക്ഷാ ബോധവൽക്കരണം"
            else -> "Cyber Saathi — cyber safety awareness"
        }
        val cySub = when (languageCode) {
            "ta" -> "சட்டம் மற்றும் ஆன்லைன் பாதுகாப்பு குறித்த கல்வி வளங்கள்"
            "hi" -> "कानून और ऑनलाइन सुरक्षा पर शैक्षिक संसाधन"
            "te" -> "చట్టం, ఆన్‌లైన్ భద్రతపై విద్యా వనరులు"
            "kn" -> "ಕಾನೂನು ಮತ್ತು ಆನ್‌ಲೈನ್ ಸುರಕ್ಷತೆಯ ಕುರಿತು ಶೈಕ್ಷಣಿಕ ಸಂಪನ್ಮೂಲಗಳು"
            "ml" -> "നിയമത്തെയും ഓൺലൈൻ സുരക്ഷയെയും കുറിച്ചുള്ള പഠന വിഭവങ്ങൾ"
            else -> "Educational resources on law and online safety"
        }
        val icTitle = when (languageCode) {
            "ta" -> "iCALL (TISS) — மன நல ஆலோசனை"
            "hi" -> "iCALL (TISS) — मानसिक स्वास्थ्य परामर्श"
            "te" -> "iCALL (TISS) — మానసిక-సామాజిక హెల్ప్‌లైన్"
            "kn" -> "iCALL (TISS) — ಮನೋಸಾಮಾಜಿಕ ಸಹಾಯವಾಣಿ"
            "ml" -> "iCALL (TISS) — മാനസിക-സാമൂഹിക ഹെൽപ്‌ലൈൻ"
            else -> "iCALL (TISS) — psychosocial helpline"
        }
        val icSub = when (languageCode) {
            "ta" -> "தொலைபேசி/மின்னஞ்சல் ஆலோசனை (நேர வரையறைகள் தளத்தில்)"
            "hi" -> "फ़ोन/ईमेल काउंसलिंग (समय साइट पर)"
            "te" -> "ఫోన్/ఇమెయిల్ కౌన్సెలింగ్ (సమయాల కోసం సైట్ చూడండి)"
            "kn" -> "ಫೋನ್/ಇಮೇಲ್ ಆಪ್ತಸಮಾಲೋಚನೆ (ಸಮಯಕ್ಕಾಗಿ ಸೈಟ್ ನೋಡಿ)"
            "ml" -> "ഫോൺ/ഇമെയിൽ കൗൺസലിംഗ് (സമയം സൈറ്റിൽ കാണുക)"
            else -> "Phone/email counselling (see site for hours)"
        }
        val naTitle = when (languageCode) {
            "ta" -> "NALSA — இலவச சட்ட உதவி"
            "hi" -> "NALSA — मुफ़्त कानूनी सहायता"
            "te" -> "NALSA — ఉచిత న్యాయ సహాయం"
            "kn" -> "NALSA — ಉಚಿತ ಕಾನೂನು ನೆರವು"
            "ml" -> "NALSA — സൗജന്യ നിയമ സഹായം"
            else -> "NALSA — free legal aid"
        }
        val naSub = when (languageCode) {
            "ta" -> "வழக்கறிஞர் செலவு தாங்க முடியாதவர்களுக்கு"
            "hi" -> "जिनके पास वकील का खर्च न हो"
            "te" -> "లాయర్ ఖర్చు భరించలేకపోతే"
            "kn" -> "ನಿಮಗೆ ವಕೀಲರ ವೆಚ್ಚ ಭರಿಸಲು ಸಾಧ್ಯವಾಗದಿದ್ದರೆ"
            "ml" -> "വക്കീലിനെ വെക്കാൻ കഴിവില്ലെങ്കിൽ"
            else -> "If you cannot afford a lawyer"
        }
        return listOf(
            CrisisHelpline(
                title = cyTitle,
                subtitle = cySub,
                websiteUrl = "https://www.cybersaathi.org/",
            ),
            CrisisHelpline(
                title = icTitle,
                subtitle = icSub,
                websiteUrl = "https://icallhelpline.org/",
                phoneNumbers = listOf("9152987821"),
            ),
            CrisisHelpline(
                title = naTitle,
                subtitle = naSub,
                websiteUrl = "https://nalsa.gov.in",
                phoneNumbers = listOf("15100"),
            ),
        )
    }

    fun crisisHelpSosChip(): String = when (languageCode) {
        "ta" -> "உதவி வேண்டுமா?"
        "hi" -> "मदद चाहिए?"
        "te" -> "నిజమైన సహాయం కావాలా?"
        "kn" -> "ನಿಜವಾದ ಸಹಾಯ ಬೇಕೇ?"
        "ml" -> "യഥാർത്ഥ സഹായം വേണോ?"
        else -> "Need real help?"
    }

    fun crisisHelpLibraryBannerTitle(): String = when (languageCode) {
        "ta" -> "உண்மையான நெருக்கடியா?"
        "hi" -> "असली संकट?"
        "te" -> "నిజ జీవిత సంక్షోభమా?"
        "kn" -> "ನಿಜ ಜೀವನದ ತುರ್ತು ಪರಿಸ್ಥಿತಿಯೇ?"
        "ml" -> "യഥാർത്ഥ ജീവിതത്തിലെ പ്രതിസന്ധി?"
        else -> "Real-world crisis?"
    }

    fun crisisHelpLibraryBannerSubtitle(): String = when (languageCode) {
        "ta" -> "சரிபார்க்கப்பட்ட எண்கள், 1930 சரிபார்ப்பு, உங்கள் குறிப்பேடு."
        "hi" -> "सत्यापित नंबर, 1930 चेकलिस्ट, आपकी नोटबुक।"
        "te" -> "ధృవీకరించిన హెల్ప్‌లైన్‌లు, 1930 చెక్‌లిస్ట్, మీ భద్రతా నోట్‌బుక్."
        "kn" -> "ಪರಿಶೀಲಿತ ಸಹಾಯವಾಣಿಗಳು, 1930 ಪರಿಶೀಲನಾ ಪಟ್ಟಿ, ನಿಮ್ಮ ಸುರಕ್ಷತಾ ನೋಟ್‌ಬುಕ್."
        "ml" -> "പരിശോധിച്ച ഹെൽപ്‌ലൈനുകൾ, 1930 ചെക്ക്‌ലിസ്റ്റ്, നിങ്ങളുടെ സുരക്ഷാ നോട്ട്ബുക്ക്."
        else -> "Verified helplines, 1930 checklist, your safety notebook."
    }

    fun crisisHelpOpenDirectory(): String = when (languageCode) {
        "ta" -> "உதவிக்கு திற"
        "hi" -> "मदद खोलें"
        "te" -> "సహాయం పొందండి"
        "kn" -> "ಸಹಾಯ ಪಡೆಯಿರಿ"
        "ml" -> "സഹായം നേടുക"
        else -> "Get help"
    }

    fun crisisHelpSettingsTitle(): String = when (languageCode) {
        "ta" -> "அவசர உதவிக்கு"
        "hi" -> "संकट सहायता"
        "te" -> "సంక్షోభ సహాయం"
        "kn" -> "ತುರ್ತು ಸಹಾಯ"
        "ml" -> "അടിയന്തര സഹായം"
        else -> "Crisis help"
    }

    fun crisisHelpSettingsSubtitle(): String = when (languageCode) {
        "ta" -> "அரசு எண்கள், சைபர் படிகள், சாதனத்தில் பாதுகாப்பு குறிப்பேடு."
        "hi" -> "सरकारी नंबर, साइबर कदम, डिवाइस नोटबुक।"
        "te" -> "ప్రభుత్వ హెల్ప్‌లైన్‌లు, సైబర్ దశలు, పరికరంలోనే భద్రతా నోట్స్."
        "kn" -> "ಸರ್ಕಾರಿ ಸಹಾಯವಾಣಿಗಳು, ಸೈಬರ್ ಹಂತಗಳು, ಸಾಧನದಲ್ಲೇ ಸುರಕ್ಷತಾ ಟಿಪ್ಪಣಿಗಳು."
        "ml" -> "സർക്കാർ ഹെൽപ്‌ലൈനുകൾ, സൈബർ ഘട്ടങ്ങൾ, ഉപകരണത്തിലെ സുരക്ഷാ കുറിപ്പുകൾ."
        else -> "Government helplines, cyber steps, on-device safety notes."
    }

    /** First-hour checklist after suspected digital theft (UPI / card / OTP). Not legal advice. */
    fun crisisHelpCyberFirstHourSteps(): String = when (languageCode) {
        "ta" ->
            "1) உங்கள் தொலைபேசியில் தேசிய சைபர் ஹெல்ப்லைன் 1930-ஐ அழைக்கவும் (எண்ணை தொடர்புகளில் சேமிக்கவும்).\n" +
                "2) SMS இணைப்புகளிலிருந்து அல்ல—அட்டை அல்லது பாஸ்புக்கில் உள்ள வங்கியின் அச்சிடப்பட்ட மோசடி / வாடிக்கையாளர் பராமரிப்பு எண்ணை அழைக்கவும்.\n" +
                "3) UPI ஐடிகள், தொகைகள், நேரங்களின் திரைப்பிடிப்புகள்; பரிவர்த்தனை குறிப்புகளை குறித்துக் கொள்ளவும்.\n" +
                "4) சாதனம் சமரசமாகியிருக்கலாம் என்று நினைத்தால் சுத்தமான சாதனத்தில் முக்கிய கடவுச்சொற்களை மாற்றவும்.\n" +
                "5) cybercrime.gov.in-ல் புகார் செய்யவும்; ஒப்புகை ஐடிகளை வைத்திருக்கவும்.\n" +
                "6) நம்பகமான குடும்ப உறுப்பினரிடம் சொல்லுங்கள்—நாணம் மீட்பை தாமதப்படுத்தும்."
        "hi" ->
            "1) अपने फ़ोन से राष्ट्रीय साइबर हेल्पलाइन 1930 पर कॉल करें (नंबर संपर्कों में सेव करें)।\n" +
                "2) SMS लिंक से नहीं—कार्ड या पासबुक पर छपे बैंक के धोखाधड़ी / कस्टमर केयर नंबर पर कॉल करें।\n" +
                "3) UPI ID, राशि, समय के स्क्रीनशॉट; लेन-देन रेफ़रेंस नोट करें।\n" +
                "4) अगर डिवाइस से समझौता लगे तो साफ़ डिवाइस से अहम पासवर्ड बदलें।\n" +
                "5) जब हो सके cybercrime.gov.in पर रिपोर्ट करें; पावती ID रखें।\n" +
                "6) भरोसेमंद परिवारजन को बताएँ—शर्म रिकवरी में देरी करती है।"
        "te" -> "1) మీ ఫోన్ నుండి జాతీయ సైబర్ హెల్ప్‌లైన్ 1930 కి కాల్ చేయండి (కాంటాక్ట్స్‌లో సేవ్ చేసుకోండి).\n" +
                "2) కార్డ్ లేదా పాస్‌బుక్‌పై ముద్రించిన మీ బ్యాంక్ మోసం / కస్టమర్-కేర్ నంబర్‌కు కాల్ చేయండి—SMS లింక్‌ల నుండి కాదు.\n" +
                "3) UPI IDలు, మొత్తాలు, సమయాలను స్క్రీన్‌షాట్ తీయండి; లావాదేవీ రిఫరెన్స్‌లు రాసుకోండి.\n" +
                "4) పరికరం హ్యాక్ అయిందని అనుమానం ఉంటే, ముఖ్యమైన పాస్‌వర్డ్‌లను సురక్షిత పరికరం నుండి మార్చండి.\n" +
                "5) వీలైనప్పుడు cybercrime.gov.in లో ఫిర్యాదు చేయండి; రసీదు IDలను భద్రపరచండి.\n" +
                "6) నమ్మకమైన కుటుంబ సభ్యులకు చెప్పండి—సిగ్గుపడితే కోలుకోవడం ఆలస్యమవుతుంది."
        "kn" -> "1) ನಿಮ್ಮ ಫೋನ್‌ನಿಂದ ರಾಷ್ಟ್ರೀಯ ಸೈಬರ್ ಸಹಾಯವಾಣಿ 1930 ಗೆ ಕರೆ ಮಾಡಿ (ಅದನ್ನು ಸಂಪರ್ಕಗಳಲ್ಲಿ ಉಳಿಸಿ).\n" +
                "2) ಕಾರ್ಡ್ ಅಥವಾ ಪಾಸ್‌ಬುಕ್‌ನಲ್ಲಿ ಮುದ್ರಿತವಾದ ನಿಮ್ಮ ಬ್ಯಾಂಕಿನ ವಂಚನೆ / ಗ್ರಾಹಕ ಸೇವಾ ಸಂಖ್ಯೆಗೆ ಕರೆ ಮಾಡಿ—SMS ಲಿಂಕ್‌ಗಳಿಂದ ಅಲ್ಲ.\n" +
                "3) UPI ID ಗಳು, ಮೊತ್ತಗಳು, ಸಮಯಗಳ ಸ್ಕ್ರೀನ್‌ಶಾಟ್ ತೆಗೆಯಿರಿ; ವಹಿವಾಟು ಉಲ್ಲೇಖಗಳನ್ನು ಬರೆದಿಡಿ.\n" +
                "4) ಸಾಧನಕ್ಕೆ ಧಕ್ಕೆಯಾಗಿದೆ ಎಂಬ ಶಂಕೆ ಇದ್ದರೆ, ಸುರಕ್ಷಿತ ಸಾಧನದಿಂದ ಮುಖ್ಯ ಪಾಸ್‌ವರ್ಡ್‌ಗಳನ್ನು ಬದಲಿಸಿ.\n" +
                "5) ಸಾಧ್ಯವಾದಾಗ cybercrime.gov.in ನಲ್ಲಿ ದೂರು ದಾಖಲಿಸಿ; ಸ್ವೀಕೃತಿ ID ಗಳನ್ನು ಇಟ್ಟುಕೊಳ್ಳಿ.\n" +
                "6) ನಂಬಿಕಸ್ಥ ಕುಟುಂಬದ ಸದಸ್ಯರಿಗೆ ತಿಳಿಸಿ—ಸಂಕೋಚದಿಂದ ಪರಿಹಾರ ತಡವಾಗುತ್ತದೆ."
        "ml" -> "1) നിങ്ങളുടെ ഫോണിൽ നിന്ന് ദേശീയ സൈബർ ഹെൽപ്‌ലൈൻ 1930-ൽ വിളിക്കുക (കോൺടാക്റ്റുകളിൽ സേവ് ചെയ്യുക).\n" +
                "2) കാർഡിലോ പാസ്ബുക്കിലോ അച്ചടിച്ചിട്ടുള്ള ബാങ്കിന്റെ തട്ടിപ്പ് / കസ്റ്റമർ കെയർ നമ്പറിൽ വിളിക്കുക—SMS ലിങ്കുകളിൽ നിന്നല്ല.\n" +
                "3) UPI ID-കൾ, തുകകൾ, സമയങ്ങൾ എന്നിവയുടെ സ്ക്രീൻഷോട്ട് എടുക്കുക; ഇടപാട് റഫറൻസുകൾ കുറിച്ചെടുക്കുക.\n" +
                "4) ഉപകരണം അപകടത്തിലാണെന്ന് സംശയമുണ്ടെങ്കിൽ സുരക്ഷിതമായ ഉപകരണത്തിൽ നിന്ന് പ്രധാന പാസ്‌വേഡുകൾ മാറ്റുക.\n" +
                "5) കഴിയുമ്പോൾ cybercrime.gov.in-ൽ റിപ്പോർട്ട് ഫയൽ ചെയ്യുക; അക്നോളജ്മെന്റ് ID-കൾ സൂക്ഷിക്കുക.\n" +
                "6) വിശ്വസ്തനായ ഒരു കുടുംബാംഗത്തോട് പറയുക—നാണക്കേട് വീണ്ടെടുപ്പ് വൈകിപ്പിക്കും."
        else ->
            "1) Call national cyber helpline 1930 from your phone (save it in contacts).\n" +
                "2) Call your bank’s printed fraud / customer-care number from the card or passbook—not from SMS links.\n" +
                "3) Screenshot UPI IDs, amounts, times; note transaction references.\n" +
                "4) Change critical passwords from a clean device if you suspect device compromise.\n" +
                "5) File cybercrime.gov.in report when you can; keep acknowledgement IDs.\n" +
                "6) Tell a trusted family member—shame delays recovery."
    }

    /** Localized helpline directory (URLs and phone digits are India-oriented; verify on official sites). */
    fun crisisHelpDirectorySections(): List<CrisisHelplineSection> = when (languageCode) {
        "ta" -> listOf(
            CrisisHelplineSection(
                sectionTitle = "நிதி & வங்கி",
                lines = listOf(
                    CrisisHelpline(
                        title = "RBI ஓம்புட்ஸ்மேன் (CMS)",
                        subtitle = "வங்கி தவறான நடத்தை, அங்கீகரிக்கப்படாத கட்டணங்கள்",
                        websiteUrl = "https://cms.rbi.org.in",
                        phoneNumbers = listOf("14448"),
                    ),
                    CrisisHelpline(
                        title = "தேசிய நுகர்வோர் ஹெல்ப்லைன் (INGRAM)",
                        subtitle = "தயாரிப்பு / சேவை புகார்கள்",
                        websiteUrl = "https://consumerhelpline.gov.in",
                        phoneNumbers = listOf("1800114000"),
                        smsNumber = "8130009809",
                    ),
                ),
            ),
            CrisisHelplineSection(
                sectionTitle = "டிஜிட்டல் & சைபர் குற்றம்",
                lines = listOf(
                    CrisisHelpline(
                        title = "தேசிய சைபர் குற்றப் புகார்",
                        subtitle = "UPI / வங்கி / சமூக ஊடக மோசடி புகார்",
                        websiteUrl = "https://cybercrime.gov.in",
                        phoneNumbers = listOf("1930"),
                        note = "பல வங்கிகள் மோசடிக்குப் பிறகு விரைவாக 1930 அழைக்கச் சொல்கின்றன (\"தங்க நேரம்\")—உங்கள் வங்கி வழிகாட்டுதலையும் பின்பற்றவும்.",
                    ),
                ),
            ),
            CrisisHelplineSection(
                sectionTitle = "சட்ட உதவி",
                lines = listOf(
                    CrisisHelpline(
                        title = "NALSA — இலவச சட்ட உதவி",
                        subtitle = "வழக்கறிஞர் செலவு தாங்க முடியாதவர்களுக்கு",
                        websiteUrl = "https://nalsa.gov.in",
                        phoneNumbers = listOf("15100"),
                    ),
                ),
            ),
            CrisisHelplineSection(
                sectionTitle = "உடல்நலம் & மன நலம்",
                lines = listOf(
                    CrisisHelpline(
                        title = "தேசிய உடல்நல ஆணையம் (Ayushman / PM-JAY விசாரணை)",
                        subtitle = "அரசு உடல்நல திட்டத் தகவல்",
                        websiteUrl = "https://pmjay.gov.in",
                        phoneNumbers = listOf("14555"),
                    ),
                    CrisisHelpline(
                        title = "KIRAN மன நல ஹெல்ப்லைன்",
                        subtitle = "24×7 தொலை-மன நல ஆதரவு (இந்தியா)",
                        websiteUrl = null,
                        phoneNumbers = listOf("18005990019"),
                    ),
                ),
            ),
        )
        "hi" -> listOf(
            CrisisHelplineSection(
                sectionTitle = "वित्त और बैंकिंग",
                lines = listOf(
                    CrisisHelpline(
                        title = "RBI ओम्बड्समैन (CMS)",
                        subtitle = "बैंक की गलत व्यवस्था, अनधिकृत शुल्क",
                        websiteUrl = "https://cms.rbi.org.in",
                        phoneNumbers = listOf("14448"),
                    ),
                    CrisisHelpline(
                        title = "राष्ट्रीय उपभोक्ता हेल्पलाइन (INGRAM)",
                        subtitle = "उत्पाद / सेवा शिकायतें",
                        websiteUrl = "https://consumerhelpline.gov.in",
                        phoneNumbers = listOf("1800114000"),
                        smsNumber = "8130009809",
                    ),
                ),
            ),
            CrisisHelplineSection(
                sectionTitle = "डिजिटल और साइबर अपराध",
                lines = listOf(
                    CrisisHelpline(
                        title = "राष्ट्रीय साइबर अपराध रिपोर्टिंग",
                        subtitle = "UPI / बैंक / सोशल मीडिया धोखाधड़ी रिपोर्ट",
                        websiteUrl = "https://cybercrime.gov.in",
                        phoneNumbers = listOf("1930"),
                        note = "कई बैंक धोखाधड़ी के तुरंत बाद 1930 पर कॉल करने की सलाह देते हैं (\"गोल्डन आवर\")—अपने बैंक के निर्देश भी मानें।",
                    ),
                ),
            ),
            CrisisHelplineSection(
                sectionTitle = "कानूनी सहायता",
                lines = listOf(
                    CrisisHelpline(
                        title = "NALSA — मुफ़्त कानूनी सहायता",
                        subtitle = "जिनके पास वकील का खर्च न हो",
                        websiteUrl = "https://nalsa.gov.in",
                        phoneNumbers = listOf("15100"),
                    ),
                ),
            ),
            CrisisHelplineSection(
                sectionTitle = "स्वास्थ्य और मानसिक कल्याण",
                lines = listOf(
                    CrisisHelpline(
                        title = "राष्ट्रीय स्वास्थ्य प्राधिकरण (Ayushman / PM-JAY प्रश्न)",
                        subtitle = "सरकारी स्वास्थ्य योजना की जानकारी",
                        websiteUrl = "https://pmjay.gov.in",
                        phoneNumbers = listOf("14555"),
                    ),
                    CrisisHelpline(
                        title = "KIRAN मानसिक स्वास्थ्य हेल्पलाइन",
                        subtitle = "24×7 टेली-मानसिक स्वास्थ्य सहायता (भारत)",
                        websiteUrl = null,
                        phoneNumbers = listOf("18005990019"),
                    ),
                ),
            ),
        )
        "te" -> listOf(
            CrisisHelplineSection(
                sectionTitle = "ఆర్థిక & బ్యాంకింగ్",
                lines = listOf(
                    CrisisHelpline(
                        title = "RBI అంబుడ్స్‌మన్ (CMS)",
                        subtitle = "బ్యాంక్ తప్పుడు ప్రవర్తన, అనధికార ఛార్జీలు",
                        websiteUrl = "https://cms.rbi.org.in",
                        phoneNumbers = listOf("14448"),
                    ),
                    CrisisHelpline(
                        title = "జాతీయ వినియోగదారుల హెల్ప్‌లైన్ (INGRAM)",
                        subtitle = "ఉత్పత్తి / సేవ ఫిర్యాదులు",
                        websiteUrl = "https://consumerhelpline.gov.in",
                        phoneNumbers = listOf("1800114000"),
                        smsNumber = "8130009809",
                    ),
                ),
            ),
            CrisisHelplineSection(
                sectionTitle = "డిజిటల్ & సైబర్ నేరం",
                lines = listOf(
                    CrisisHelpline(
                        title = "జాతీయ సైబర్ నేరాల ఫిర్యాదు",
                        subtitle = "UPI / బ్యాంక్ / సోషల్ మీడియా మోసాల ఫిర్యాదు",
                        websiteUrl = "https://cybercrime.gov.in",
                        phoneNumbers = listOf("1930"),
                        note = "మోసం జరిగిన వెంటనే (\"గోల్డెన్ అవర్\") డబ్బు ప్రవాహాన్ని ఆపడానికి 1930 కి త్వరగా కాల్ చేయమని చాలా బ్యాంకులు సూచిస్తాయి—మీ బ్యాంక్ సూచనలనూ పాటించండి.",
                    ),
                ),
            ),
            CrisisHelplineSection(
                sectionTitle = "న్యాయ సహాయం",
                lines = listOf(
                    CrisisHelpline(
                        title = "NALSA — ఉచిత న్యాయ సహాయం",
                        subtitle = "లాయర్ ఖర్చు భరించలేకపోతే",
                        websiteUrl = "https://nalsa.gov.in",
                        phoneNumbers = listOf("15100"),
                    ),
                ),
            ),
            CrisisHelplineSection(
                sectionTitle = "ఆరోగ్యం & మానసిక శ్రేయస్సు",
                lines = listOf(
                    CrisisHelpline(
                        title = "జాతీయ ఆరోగ్య సంస్థ (Ayushman / PM-JAY ప్రశ్నలు)",
                        subtitle = "ప్రభుత్వ ఆరోగ్య పథకాల సమాచారం",
                        websiteUrl = "https://pmjay.gov.in",
                        phoneNumbers = listOf("14555"),
                    ),
                    CrisisHelpline(
                        title = "KIRAN మానసిక ఆరోగ్య హెల్ప్‌లైన్",
                        subtitle = "24×7 టెలి-మానసిక ఆరోగ్య సహాయం (భారతదేశం)",
                        websiteUrl = null,
                        phoneNumbers = listOf("18005990019"),
                    ),
                ),
            ),
        )
        "kn" -> listOf(
            CrisisHelplineSection(
                sectionTitle = "ಹಣಕಾಸು & ಬ್ಯಾಂಕಿಂಗ್",
                lines = listOf(
                    CrisisHelpline(
                        title = "RBI ಒಂಬುಡ್ಸ್‌ಮನ್ (CMS)",
                        subtitle = "ಬ್ಯಾಂಕಿನ ಅನುಚಿತ ವರ್ತನೆ, ಅನಧಿಕೃತ ಶುಲ್ಕಗಳು",
                        websiteUrl = "https://cms.rbi.org.in",
                        phoneNumbers = listOf("14448"),
                    ),
                    CrisisHelpline(
                        title = "ರಾಷ್ಟ್ರೀಯ ಗ್ರಾಹಕ ಸಹಾಯವಾಣಿ (INGRAM)",
                        subtitle = "ಉತ್ಪನ್ನ / ಸೇವೆಯ ಕುಂದುಕೊರತೆಗಳು",
                        websiteUrl = "https://consumerhelpline.gov.in",
                        phoneNumbers = listOf("1800114000"),
                        smsNumber = "8130009809",
                    ),
                ),
            ),
            CrisisHelplineSection(
                sectionTitle = "ಡಿಜಿಟಲ್ & ಸೈಬರ್ ಅಪರಾಧ",
                lines = listOf(
                    CrisisHelpline(
                        title = "ರಾಷ್ಟ್ರೀಯ ಸೈಬರ್ ಅಪರಾಧ ವರದಿ",
                        subtitle = "UPI / ಬ್ಯಾಂಕ್ / ಸಾಮಾಜಿಕ ಮಾಧ್ಯಮ ವಂಚನೆ ವರದಿ",
                        websiteUrl = "https://cybercrime.gov.in",
                        phoneNumbers = listOf("1930"),
                        note = "ವಂಚನೆಯ ನಂತರ ಹಣದ ವರ್ಗಾವಣೆ ತಡೆಹಿಡಿಯಲು ತಕ್ಷಣ (\"ಸುವರ್ಣ ಗಂಟೆ\") 1930 ಗೆ ಕರೆ ಮಾಡಲು ಅನೇಕ ಬ್ಯಾಂಕುಗಳು ಸಲಹೆ ನೀಡುತ್ತವೆ—ನಿಮ್ಮ ಬ್ಯಾಂಕಿನ ಮಾರ್ಗದರ್ಶನವನ್ನೂ ಅನುಸರಿಸಿ.",
                    ),
                ),
            ),
            CrisisHelplineSection(
                sectionTitle = "ಕಾನೂನು ನೆರವು",
                lines = listOf(
                    CrisisHelpline(
                        title = "NALSA — ಉಚಿತ ಕಾನೂನು ನೆರವು",
                        subtitle = "ನಿಮಗೆ ವಕೀಲರ ವೆಚ್ಚ ಭರಿಸಲು ಸಾಧ್ಯವಾಗದಿದ್ದರೆ",
                        websiteUrl = "https://nalsa.gov.in",
                        phoneNumbers = listOf("15100"),
                    ),
                ),
            ),
            CrisisHelplineSection(
                sectionTitle = "ಆರೋಗ್ಯ & ಮಾನಸಿಕ ಯೋಗಕ್ಷೇಮ",
                lines = listOf(
                    CrisisHelpline(
                        title = "ರಾಷ್ಟ್ರೀಯ ಆರೋಗ್ಯ ಪ್ರಾಧಿಕಾರ (ಆಯುಷ್ಮಾನ್ / PM-JAY ಪ್ರಶ್ನೆಗಳು)",
                        subtitle = "ಸರ್ಕಾರಿ ಆರೋಗ್ಯ ಯೋಜನೆಯ ಮಾಹಿತಿ",
                        websiteUrl = "https://pmjay.gov.in",
                        phoneNumbers = listOf("14555"),
                    ),
                    CrisisHelpline(
                        title = "KIRAN ಮಾನಸಿಕ ಆರೋಗ್ಯ ಸಹಾಯವಾಣಿ",
                        subtitle = "24×7 ಟೆಲಿ-ಮಾನಸಿಕ ಆರೋಗ್ಯ ಬೆಂಬಲ (ಭಾರತ)",
                        websiteUrl = null,
                        phoneNumbers = listOf("18005990019"),
                    ),
                ),
            ),
        )
        "ml" -> listOf(
            CrisisHelplineSection(
                sectionTitle = "സാമ്പത്തികവും ബാങ്കിംഗും",
                lines = listOf(
                    CrisisHelpline(
                        title = "RBI ഓംബുഡ്സ്മാൻ (CMS)",
                        subtitle = "ബാങ്കിന്റെ മോശം പെരുമാറ്റം, അനധികൃത ചാർജുകൾ",
                        websiteUrl = "https://cms.rbi.org.in",
                        phoneNumbers = listOf("14448"),
                    ),
                    CrisisHelpline(
                        title = "ദേശീയ ഉപഭോക്തൃ ഹെൽപ്‌ലൈൻ (INGRAM)",
                        subtitle = "ഉൽപ്പന്ന / സേവന പരാതികൾ",
                        websiteUrl = "https://consumerhelpline.gov.in",
                        phoneNumbers = listOf("1800114000"),
                        smsNumber = "8130009809",
                    ),
                ),
            ),
            CrisisHelplineSection(
                sectionTitle = "ഡിജിറ്റൽ, സൈബർ കുറ്റകൃത്യങ്ങൾ",
                lines = listOf(
                    CrisisHelpline(
                        title = "ദേശീയ സൈബർ ക്രൈം റിപ്പോർട്ടിംഗ്",
                        subtitle = "UPI / ബാങ്ക് / സോഷ്യൽ മീഡിയ തട്ടിപ്പ് റിപ്പോർട്ട് ചെയ്യൽ",
                        websiteUrl = "https://cybercrime.gov.in",
                        phoneNumbers = listOf("1930"),
                        note = "തട്ടിപ്പിനു ശേഷം പണമൊഴുക്ക് തടയാൻ വേഗം 1930-ൽ വിളിക്കാൻ (\"golden hour\") പല ബാങ്കുകളും ഉപദേശിക്കുന്നു—നിങ്ങളുടെ ബാങ്കിന്റെ നിർദ്ദേശങ്ങളും പാലിക്കുക.",
                    ),
                ),
            ),
            CrisisHelplineSection(
                sectionTitle = "നിയമ സഹായം",
                lines = listOf(
                    CrisisHelpline(
                        title = "NALSA — സൗജന്യ നിയമ സഹായം",
                        subtitle = "വക്കീലിനെ വെക്കാൻ കഴിവില്ലെങ്കിൽ",
                        websiteUrl = "https://nalsa.gov.in",
                        phoneNumbers = listOf("15100"),
                    ),
                ),
            ),
            CrisisHelplineSection(
                sectionTitle = "ആരോഗ്യവും മാനസിക സുഖവും",
                lines = listOf(
                    CrisisHelpline(
                        title = "ദേശീയ ആരോഗ്യ അതോറിറ്റി (Ayushman / PM-JAY സംശയങ്ങൾ)",
                        subtitle = "സർക്കാർ ആരോഗ്യ പദ്ധതി വിവരങ്ങൾ",
                        websiteUrl = "https://pmjay.gov.in",
                        phoneNumbers = listOf("14555"),
                    ),
                    CrisisHelpline(
                        title = "KIRAN മാനസികാരോഗ്യ ഹെൽപ്‌ലൈൻ",
                        subtitle = "24×7 ടെലി-മാനസികാരോഗ്യ പിന്തുണ (ഇന്ത്യ)",
                        websiteUrl = null,
                        phoneNumbers = listOf("18005990019"),
                    ),
                ),
            ),
        )
        else -> listOf(
            CrisisHelplineSection(
                sectionTitle = "Financial & banking",
                lines = listOf(
                    CrisisHelpline(
                        title = "RBI Ombudsman (CMS)",
                        subtitle = "Bank misbehaviour, unauthorised charges",
                        websiteUrl = "https://cms.rbi.org.in",
                        phoneNumbers = listOf("14448"),
                    ),
                    CrisisHelpline(
                        title = "National Consumer Helpline (INGRAM)",
                        subtitle = "Product / service grievances",
                        websiteUrl = "https://consumerhelpline.gov.in",
                        phoneNumbers = listOf("1800114000"),
                        smsNumber = "8130009809",
                    ),
                ),
            ),
            CrisisHelplineSection(
                sectionTitle = "Digital & cyber crime",
                lines = listOf(
                    CrisisHelpline(
                        title = "National Cyber Crime Reporting",
                        subtitle = "UPI / bank / social media fraud reporting",
                        websiteUrl = "https://cybercrime.gov.in",
                        phoneNumbers = listOf("1930"),
                        note = "Many banks advise calling 1930 quickly after fraud (\"golden hour\") to seek freeze of flows—follow your bank’s guidance too.",
                    ),
                ),
            ),
            CrisisHelplineSection(
                sectionTitle = "Legal aid",
                lines = listOf(
                    CrisisHelpline(
                        title = "NALSA — Free legal aid",
                        subtitle = "If you cannot afford a lawyer",
                        websiteUrl = "https://nalsa.gov.in",
                        phoneNumbers = listOf("15100"),
                    ),
                ),
            ),
            CrisisHelplineSection(
                sectionTitle = "Health & mental well-being",
                lines = listOf(
                    CrisisHelpline(
                        title = "National Health Authority (Ayushman / PM-JAY queries)",
                        subtitle = "Government health scheme information",
                        websiteUrl = "https://pmjay.gov.in",
                        phoneNumbers = listOf("14555"),
                    ),
                    CrisisHelpline(
                        title = "KIRAN mental health helpline",
                        subtitle = "24×7 tele-mental health support (India)",
                        websiteUrl = null,
                        phoneNumbers = listOf("18005990019"),
                    ),
                ),
            ),
        )
    }

    /** Shown under catalog load errors on Library (connection / server). */
    fun libraryCatalogUnavailableHint(): String = when (languageCode) {
        "ta" -> "இணைப்பைச் சரிபார்த்து மீண்டும் முயலவும். கதைகள் உங்கள் பயன்பாட்டு மொழியில் ஏற்றப்படுகின்றன."
        "hi" -> "कनेक्शन जाँचें और फिर कोशिश करें। कहानियाँ आपकी ऐप भाषा में लोड होती हैं।"
        "te" -> "మీ కనెక్షన్ చూసి మళ్ళీ ప్రయత్నించండి నొక్కండి. కథలు మీరు ఎంచుకున్న యాప్ భాషలో లోడ్ అవుతాయి (ta, en, hi, te, kn, ml)."
        "kn" -> "ನಿಮ್ಮ ಸಂಪರ್ಕ ಪರಿಶೀಲಿಸಿ ಮತ್ತು ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ ಟ್ಯಾಪ್ ಮಾಡಿ. ಕಥೆಗಳು ನೀವು ಆಯ್ಕೆಮಾಡಿದ ಆ್ಯಪ್ ಭಾಷೆಯಲ್ಲಿ ಲೋಡ್ ಆಗುತ್ತವೆ (ta, en, hi, te, kn, ml)."
        "ml" -> "കണക്ഷൻ പരിശോധിച്ച് Retry തൊടുക. തിരഞ്ഞെടുത്ത ആപ്പ് ഭാഷയിൽ കഥകൾ ലോഡ് ചെയ്യും (ta, en, hi, te, kn, ml)."
        else -> "Check your connection and tap Retry. Stories load in your selected app language (ta, en, hi, te, kn, ml)."
    }

    /** Practice hub: segment exists in graph but audio URL missing (admin must generate segment audio). */
    fun interactiveSegmentAudioMissing(): String = when (languageCode) {
        "ta" -> "இந்த காட்சிக்கு ஆடியோ இன்னும் இல்லை. பின்னர் முயலவும் அல்லது வேறு கதையைத் தேர்ந்தெடுக்கவும்."
        "hi" -> "इस हिस्से के लिए ऑडियो अभी तैयार नहीं है—बाद में कोशिश करें या दूसरी कहानी चुनें।"
        "te" -> "ఈ భాగానికి ఇంకా ఆడియో లేదు. తర్వాత మళ్ళీ ప్రయత్నించండి లేదా వేరే కథ ఎంచుకోండి—మేము ఇంకా ప్రతి దారినీ జోడిస్తున్నాము."
        "kn" -> "ಈ ಭಾಗಕ್ಕೆ ಇನ್ನೂ ಆಡಿಯೋ ಇಲ್ಲ. ನಂತರ ಪ್ರಯತ್ನಿಸಿ ಅಥವಾ ಬೇರೆ ಕಥೆ ಆಯ್ಕೆಮಾಡಿ—ನಾವು ಇನ್ನೂ ಪ್ರತಿಯೊಂದು ದಾರಿಯನ್ನೂ ಜೋಡಿಸುತ್ತಿದ್ದೇವೆ."
        "ml" -> "ഈ ഭാഗത്തിന് ഇതുവരെ ഓഡിയോ ഇല്ല. പിന്നീട് വീണ്ടും ശ്രമിക്കൂ അല്ലെങ്കിൽ മറ്റൊരു കഥ തിരഞ്ഞെടുക്കൂ—എല്ലാ ശാഖകളും ഞങ്ങൾ ഒരുക്കിക്കൊണ്ടിരിക്കുന്നു."
        else -> "This part has no audio yet. Try again later or pick another story—we’re still wiring every branch."
    }

    /** Interactive mode: current segment id missing from parsed graph. */
    fun interactiveStorySegmentUnavailable(): String = when (languageCode) {
        "ta" -> "இந்த கதையின் ஊடாடும் பாதை தற்போது கிடைக்கவில்லை. முகப்புக்குத் திரும்பி மீண்டும் திறக்கவும்."
        "hi" -> "इंटरैक्टिव रास्ता अभी उपलब्ध नहीं है—होम पर जाकर दोबारा खोलें।"
        "te" -> "ఈ ఇంటరాక్టివ్ దారి ప్రస్తుతం అందుబాటులో లేదు. వెనక్కి వెళ్ళి కథను మళ్ళీ తెరవండి."
        "kn" -> "ಈ ಸಂವಾದಾತ್ಮಕ ದಾರಿ ಈಗ ಲಭ್ಯವಿಲ್ಲ. ಹಿಂದೆ ಹೋಗಿ ಕಥೆಯನ್ನು ಮತ್ತೆ ತೆರೆಯಿರಿ."
        "ml" -> "ഈ ഇന്ററാക്ടീവ് വഴി ഇപ്പോൾ ലഭ്യമല്ല. തിരികെ പോയി കഥ വീണ്ടും തുറക്കൂ."
        else -> "This interactive path isn’t available right now. Go back and open the story again."
    }

    /** Small chip on poster tiles in the fun lane. */
    fun storyFunCornerBadge(): String = when (languageCode) {
        "ta" -> "சிரிப்பு"
        "hi" -> "मज़ा"
        "te" -> "సరదాకి మాత్రమే"
        "kn" -> "ಸುಮ್ಮನೆ ಮೋಜಿಗಾಗಿ"
        "ml" -> "വെറുതെ രസത്തിന്"
        else -> "Just for fun"
    }

    /** Library poster: branching Edu / simulator tales (Learn · Simulator or interactive graph). */
    fun libraryInteractivePosterBadge(): String = when (languageCode) {
        "ta" -> "நீங்கள் தேர்வு"
        "hi" -> "आप चुनें"
        "te" -> "నువ్వే ఎంచుకో"
        "kn" -> "ನೀನೇ ಆಯ್ಕೆ ಮಾಡು"
        "ml" -> "നീ തിരഞ്ഞെടുക്കൂ"
        else -> "You choose"
    }

    /** Home dashboard: featured library listens (every tale is built for growth). */
    fun dashboardSpotlightTitle(): String = when (languageCode) {
        "ta" -> "கேட்போம், கற்போம்!"
        "hi" -> "सुनकर बढ़ें"
        "te" -> "ప్రతి వినడంతో ఎదగండి"
        "kn" -> "ಪ್ರತಿ ಕೇಳುವಿಕೆಯಲ್ಲೂ ಬೆಳೆಯಿರಿ"
        "ml" -> "ഓരോ കേൾവിയിലും വളരാം"
        else -> "Grow with every listen"
    }

    fun dashboardSpotlightSubtitle(): String = when (languageCode) {
        "ta" -> "ஒவ்வொரு கதையிலும் கற்றல், வாழ்க்கை, திறமை, உணர்வு, ஆர்வம் — எதை வேண்டுமானாலும் தேர்ந்தெடுங்கள்!"
        "hi" -> "हर कहानी में भाषा, भावना, जिज्ञासा—किसी भी कवर को टैप कर शुरू करें।"
        "te" -> "ప్రతి Tamixa కథలో మంచి మనసు, పదసంపద, కుతూహలం అల్లి ఉంటాయి—మొదలుపెట్టడానికి ఏ కవర్‌నైనా నొక్కండి."
        "kn" -> "ಪ್ರತಿ Tamixa ಕಥೆಯಲ್ಲೂ ಮನಸ್ಸು, ಶಬ್ದ ಸಂಪತ್ತು ಮತ್ತು ಕುತೂಹಲ ಬೆರೆತಿದೆ—ಆರಂಭಿಸಲು ಯಾವುದೇ ಮುಖಪುಟವನ್ನು ಟ್ಯಾಪ್ ಮಾಡಿ."
        "ml" -> "സ്നേഹവും വാക്കുകളും ജിജ്ഞാസയും ഓരോ Tamixa കഥയിലും നെയ്തിരിക്കുന്നു—തുടങ്ങാൻ ഏതെങ്കിലും കവർ തൊടൂ."
        else -> "Heart, vocabulary, and curiosity are woven into every Tamixa tale—tap any cover to start."
    }

    /** Home: explains Library hubs (Browse, Fun, Learn · Simulator). */
    fun dashboardLibraryMapTitle(): String = when (languageCode) {
        "ta" -> "நூலக வரைபடம்"
        "hi" -> "लाइब्रेरी मैप"
        "te" -> "మీ లైబ్రరీ పటం"
        "kn" -> "ನಿಮ್ಮ ಲೈಬ್ರರಿ ನಕ್ಷೆ"
        "ml" -> "നിങ്ങളുടെ ലൈബ്രറി ഭൂപടം"
        else -> "Your Library map"
    }

    fun dashboardLibraryMapSubtitle(): String = when (languageCode) {
        "ta" -> "இன்று தேவையானது எது? — சிரிப்பு, கற்றல், அல்லது தேர்வுகளுடன் பயிற்சி."
        "hi" -> "आज क्या चाहिए?—मज़ा, सीख या चुनाव वाला अभ्यास।"
        "te" -> "ఈరోజు దారి ఎంచుకోండి—సరదా కథలు, జీవన నైపుణ్యాలు, లేదా ఎంపికలతో సాధన."
        "kn" -> "ಇಂದಿನ ದಾರಿ ಆರಿಸಿ—ಮೋಜಿನ ಕಥೆಗಳು, ಜೀವನ ಕೌಶಲ್ಯಗಳು, ಅಥವಾ ಆಯ್ಕೆಗಳೊಂದಿಗೆ ಅಭ್ಯಾಸ."
        "ml" -> "ഇന്നത്തെ വഴി തിരഞ്ഞെടുക്കൂ—രസകരമായ കേൾവി, ജീവിത നൈപുണ്യങ്ങൾ, അല്ലെങ്കിൽ തിരഞ്ഞെടുപ്പുകളോടെ പരിശീലനം."
        else -> "Pick the lane for today—fun listens, life skills, or practice with choices."
    }

    fun dashboardLibraryBrowseBlurb(): String = when (languageCode) {
        "ta" -> "முழு பட்டியல்; நூலகத்தில் வடிகட்டிகளைத் தட்டவும்."
        "hi" -> "पूरी सूची—लाइब्रेरी में फ़िल्टर टैप करें।"
        "te" -> "పూర్తి జాబితా—లైబ్రరీలో ఫిల్టర్లు వాడండి."
        "kn" -> "ಪೂರ್ಣ ಸಂಗ್ರಹ—ಲೈಬ್ರರಿಯೊಳಗಿನ ಫಿಲ್ಟರ್‌ಗಳನ್ನು ಬಳಸಿ."
        "ml" -> "മുഴുവൻ ശേഖരം—ലൈബ്രറിയിലെ ഫിൽട്ടറുകൾ ഉപയോഗിക്കുക."
        else -> "Full catalog—use filters inside Library."
    }

    fun dashboardLibraryFunLaneTitle(): String = when (languageCode) {
        "ta" -> "மகிழ்ச்சி முனை" // Magizhchi Munai	Happiness Point
        "kn" -> "ಸಂತೋಷದ ತಾಣ" // Santhoshada Thaana	Happiness Place/Spot
        "ml" -> "സന്തോഷ് കോർണർ" // Santhosh Corner	Happiness Corner
        "te" -> "సంతోష నిలయం" // Santhosha Nilayam	Abode of Happiness
        "hi" -> "खुशियों का कोना" // 	Khushiyon Ka Kona	Corner of Happiness
        else -> "Fun corner"
    }

    fun dashboardLibraryFunLaneBlurb(): String = when (languageCode) {
        "ta" -> "மென்மையான சிரிப்பைத் தரும் கதைகள்."
        "hi" -> "हल्की, मज़ेदार कहानियाँ।"
        "te" -> "హాయిగా వినే కథలు—సరదా కోసమే."
        "kn" -> "ಹಗುರವಾದ ಕಥೆಗಳು—ಸುಮ್ಮನೆ ಮೋಜಿಗಾಗಿ."
        "ml" -> "ലഘുവായ കേൾവികൾ—വെറുതെ രസത്തിനുള്ള കഥകൾ."
        else -> "Lighthearted listens—stories just for fun."
    }

    fun dashboardLibraryLearnLaneBlurb(): String = when (languageCode) {
        "ta" -> "உயர்க் கல்வி, மின்னணு பாதுகாப்பு, முழு கற்றல் வரிசை."
        "hi" -> "जीवन कौशल, डिजिटल सुरक्षा, पूरी लर्न सूची।"
        "te" -> "జీవన నైపుణ్యాలు, డిజిటల్ భద్రత, పూర్తి Learn జాబితా."
        "kn" -> "ಜೀವನ ಕೌಶಲ್ಯಗಳು, ಡಿಜಿಟಲ್ ಸುರಕ್ಷತೆ ಮತ್ತು ಪೂರ್ಣ Learn ಸಂಗ್ರಹ."
        "ml" -> "ജീവിത നൈപുണ്യങ്ങൾ, ഡിജിറ്റൽ സുരക്ഷ, മുഴുവൻ പഠന ശേഖരവും."
        else -> "Life skills, digital safety, and the full Learn catalog."
    }

    fun dashboardLibraryPracticeLaneTitle(): String = when (languageCode) {
        "ta" -> "பயிற்சி (Learn · Simulator)"
        "hi" -> "अभ्यास (Learn · Simulator)"
        "te" -> "సాధన (Learn · Simulator)"
        "kn" -> "ಅಭ್ಯಾಸ (Learn · Simulator)"
        "ml" -> "പരിശീലനം (പഠനം · സിമുലേറ്റർ)"
        else -> "Practice (Learn · Simulator)"
    }

    fun dashboardLibraryPracticeLaneBlurb(): String = when (languageCode) {
        "ta" -> "தேர்வுகளுடன் ஊடாடும் நூலகக் கதைகள் — தனி மையம்."
        "hi" -> "चुनाव वाली इंटरैक्टिव लाइब्रेरी कहानियाँ—अलग हब।"
        "te" -> "ఎంపికలతో ఇంటరాక్టివ్ లైబ్రరీ కథలు—వాటి స్వంత విభాగంలో."
        "kn" -> "ಆಯ್ಕೆಗಳಿರುವ ಸಂವಾದಾತ್ಮಕ ಲೈಬ್ರರಿ ಕಥೆಗಳು—ಅವುಗಳದೇ ಆದ ವಿಭಾಗದಲ್ಲಿ."
        "ml" -> "തിരഞ്ഞെടുപ്പുകളുള്ള ഇന്ററാക്ടീവ് ലൈബ്രറി കഥകൾ—അവയുടെ സ്വന്തം ഇടത്തിൽ."
        else -> "Interactive library stories with choices—in their own hub."
    }

    fun openLibraryForMore(): String = when (languageCode) {
        "ta" -> "நூலகத்தில் மேலும்"
        "hi" -> "लाइब्रेरी में और"
        "te" -> "లైబ్రరీలో మరిన్ని"
        "kn" -> "ಲೈಬ್ರರಿಯಲ್ಲಿ ಇನ್ನಷ್ಟು"
        "ml" -> "ലൈബ്രറിയിൽ കൂടുതൽ"
        else -> "More in Library"
    }

    fun openFunCorner(): String = when (languageCode) {
        "ta" -> "மகிழ்ச்சி முனை" // Magizhchi Munai	Happiness Point
        "kn" -> "ಸಂತೋಷದ ತಾಣ" // Santhoshada Thaana	Happiness Place/Spot
        "ml" -> "സന്തോഷ് കോർണർ" // Santhosh Corner	Happiness Corner
        "te" -> "సంతోష నిలయం" // Santhosha Nilayam	Abode of Happiness
        "hi" -> "खुशियों का कोना" // 	Khushiyon Ka Kona	Corner of Happiness
        else -> "Open fun corner"
    }

    fun openLearnSafety(): String = when (languageCode) {
        "ta" -> "புதுமை செய்"  // Innovate / Do something new
        "kn" -> "ಹೊಸತು ಮಾಡು"  // Do something new
        "ml" -> "പുതുമ കണ്ടെത്തൂ"  // Find/Create novelty
        "te" -> "కొత్తగా చేయి"  // Do it in a new way
        "hi" -> "कुछ नया करो"  // Do something new
        else -> "Be Smart"
    }

    /** Dashboard spotlight: library Practice hub (Learn · Simulator). */
    fun openPracticeHub(): String = when (languageCode) {
        "ta" -> "பயிற்சி (மெய்நிகர் உலகம்)"
        "hi" -> "अभ्यास (सिम्युलेटर)"
        "te" -> "సాధన (సిమ్యులేటర్)"
        "kn" -> "ಅಭ್ಯಾಸ (ಸಿಮ್ಯುಲೇಟರ್)"
        "ml" -> "പരിശീലനം (സിമുലേറ്റർ)"
        else -> "Practice (simulator)"
    }

    /** Player: the story could not be loaded (removed, or not published right now, e.g. new audio awaiting review). */
    fun storyNotAvailable(): String = when (languageCode) {
        "ta" -> "இந்தக் கதை இப்போது கிடைக்கவில்லை. சிறிது நேரம் கழித்து மீண்டும் முயற்சிக்கவும்."
        "hi" -> "यह कहानी अभी उपलब्ध नहीं है। थोड़ी देर बाद फिर कोशिश करें।"
        "te" -> "ఈ కథ ప్రస్తుతం అందుబాటులో లేదు. దయచేసి తర్వాత మళ్ళీ ప్రయత్నించండి."
        "kn" -> "ಈ ಕಥೆ ಈಗ ಲಭ್ಯವಿಲ್ಲ. ದಯವಿಟ್ಟು ನಂತರ ಪ್ರಯತ್ನಿಸಿ."
        "ml" -> "ഈ കഥ ഇപ്പോൾ ലഭ്യമല്ല. ദയവായി പിന്നീട് വീണ്ടും ശ്രമിക്കുക."
        else -> "This story isn't available right now. Please try again later."
    }

    fun voiceAnswersSettingTitle(): String = when (languageCode) {
        "ta" -> "குரலில் பதில் சொல்லுதல்"
        "hi" -> "आवाज़ से जवाब"
        "te" -> "గొంతుతో ప్రశ్నలకు జవాబు చెప్పండి"
        "kn" -> "ಧ್ವನಿಯಿಂದ ಉತ್ತರಿಸಿ"
        "ml" -> "ശബ്ദത്തിലൂടെ ചോദ്യങ്ങൾക്ക് ഉത്തരം നൽകുക"
        else -> "Answer questions by voice"
    }

    fun voiceAnswersSettingSummary(): String = when (languageCode) {
        "ta" -> "கதையின் கேள்விகளுக்கு குழந்தைகள் 🎤 அழுத்தி பதில் சொல்லலாம். பதிவு உரையாக மாற்றப்பட்டு உடனே நீக்கப்படும்; சேமிக்கப்படாது."
        "hi" -> "बच्चे कहानी के सवालों का जवाब 🎤 दबाकर बोल सकते हैं। रिकॉर्डिंग टेक्स्ट में बदलकर तुरंत हटा दी जाती है; सहेजी नहीं जाती।"
        "te" -> "పిల్లలు 🎤 నొక్కి కథ ప్రశ్నలకు జవాబు చెప్పవచ్చు. రికార్డింగ్ పాఠ్యంగా మార్చబడి వెంటనే తొలగించబడుతుంది — ఎప్పుడూ సేవ్ చేయబడదు."
        "kn" -> "ಮಕ್ಕಳು 🎤 ಟ್ಯಾಪ್ ಮಾಡಿ ಕಥೆಯ ಪ್ರಶ್ನೆಗಳಿಗೆ ತಮ್ಮ ಉತ್ತರ ಹೇಳಬಹುದು. ರೆಕಾರ್ಡಿಂಗ್ ಅನ್ನು ಪಠ್ಯವಾಗಿ ಬದಲಿಸಿ ತಕ್ಷಣ ಅಳಿಸಲಾಗುತ್ತದೆ — ಎಂದಿಗೂ ಉಳಿಸುವುದಿಲ್ಲ."
        "ml" -> "കുട്ടികൾക്ക് 🎤 തൊട്ട് കഥാ ചോദ്യങ്ങൾക്ക് ഉത്തരം പറയാം. റെക്കോർഡിംഗ് വാചകമാക്കി ഉടൻ ഡിലീറ്റ് ചെയ്യും — ഒരിക്കലും സേവ് ചെയ്യില്ല."
        else -> "Children can tap 🎤 and say their answer to story questions. The recording is turned into text and deleted right away — never saved."
    }

    fun voiceAnswersConsentTitle(): String = when (languageCode) {
        "ta" -> "குரல் பதில்களை இயக்கவா?"
        "hi" -> "आवाज़ से जवाब चालू करें?"
        "te" -> "గొంతు జవాబులను ఆన్ చేయాలా?"
        "kn" -> "ಧ್ವನಿ ಉತ್ತರಗಳನ್ನು ಆನ್ ಮಾಡಬೇಕೆ?"
        "ml" -> "ശബ്ദ ഉത്തരങ്ങൾ ഓണാക്കണോ?"
        else -> "Turn on voice answers?"
    }

    fun voiceAnswersConsentMessage(): String = when (languageCode) {
        "ta" -> "உங்கள் குழந்தை 🎤 அழுத்தும்போது, அவர்களின் குரல் பதிவு எங்கள் பேச்சு-உரை சேவைக்கு (OpenAI) அனுப்பப்பட்டு உரையாக மாற்றப்படும். பதிவும் உரையும் சேமிக்கப்படாது. இதை எப்போது வேண்டுமானாலும் அமைப்புகளில் நிறுத்தலாம்."
        "hi" -> "जब आपका बच्चा 🎤 दबाएगा, उसकी आवाज़ की रिकॉर्डिंग टेक्स्ट में बदलने के लिए हमारी स्पीच सेवा (OpenAI) को भेजी जाएगी। रिकॉर्डिंग और टेक्स्ट सहेजे नहीं जाते। आप इसे कभी भी सेटिंग्स में बंद कर सकते हैं।"
        "te" -> "మీ పిల్లలు 🎤 నొక్కినప్పుడు, వారి రికార్డింగ్ పాఠ్యంగా మార్చడానికి మా స్పీచ్-టు-టెక్స్ట్ సేవకు (OpenAI) పంపబడుతుంది. రికార్డింగ్ గానీ పాఠ్యం గానీ సేవ్ చేయబడవు. సెట్టింగ్‌లలో ఎప్పుడైనా దీన్ని ఆఫ్ చేయవచ్చు."
        "kn" -> "ನಿಮ್ಮ ಮಗು 🎤 ಟ್ಯಾಪ್ ಮಾಡಿದಾಗ, ಅವರ ರೆಕಾರ್ಡಿಂಗ್ ಅನ್ನು ಪಠ್ಯವಾಗಿ ಬದಲಿಸಲು ನಮ್ಮ ಮಾತಿನಿಂದ-ಪಠ್ಯ ಸೇವೆಗೆ (OpenAI) ಕಳುಹಿಸಲಾಗುತ್ತದೆ. ರೆಕಾರ್ಡಿಂಗ್ ಆಗಲೀ ಪಠ್ಯವಾಗಲೀ ಉಳಿಸಲಾಗುವುದಿಲ್ಲ. ನೀವು ಯಾವಾಗ ಬೇಕಾದರೂ ಸೆಟ್ಟಿಂಗ್ಸ್‌ನಲ್ಲಿ ಇದನ್ನು ಆಫ್ ಮಾಡಬಹುದು."
        "ml" -> "നിങ്ങളുടെ കുട്ടി 🎤 തൊടുമ്പോൾ, റെക്കോർഡിംഗ് വാചകമാക്കാൻ ഞങ്ങളുടെ സ്പീച്ച്-ടു-ടെക്സ്റ്റ് സേവനത്തിലേക്ക് (OpenAI) അയയ്ക്കും. റെക്കോർഡിംഗോ വാചകമോ സേവ് ചെയ്യില്ല. ക്രമീകരണങ്ങളിൽ എപ്പോൾ വേണമെങ്കിലും ഇത് ഓഫാക്കാം."
        else -> "When your child taps 🎤, their recording is sent to our speech-to-text service (OpenAI) to turn it into text. Neither the recording nor the text is saved. You can turn this off in Settings at any time."
    }

    fun voiceAnswersConsentAgree(): String = when (languageCode) {
        "ta" -> "ஒப்புக்கொள்கிறேன்"
        "hi" -> "मैं सहमत हूँ"
        "te" -> "నేను అంగీకరిస్తున్నాను"
        "kn" -> "ನಾನು ಒಪ್ಪುತ್ತೇನೆ"
        "ml" -> "ഞാൻ സമ്മതിക്കുന്നു"
        else -> "I agree"
    }

    fun voiceAnswerTapToSpeak(): String = when (languageCode) {
        "ta" -> "சொல்லுங்கள்"
        "hi" -> "बोलकर बताओ"
        "te" -> "నీ జవాబు చెప్పు"
        "kn" -> "ನಿನ್ನ ಉತ್ತರ ಹೇಳು"
        "ml" -> "നിന്റെ ഉത്തരം പറയൂ"
        else -> "Say your answer"
    }

    fun voiceAnswerListening(): String = when (languageCode) {
        "ta" -> "கேட்கிறேன்…"
        "hi" -> "सुन रहा हूँ…"
        "te" -> "వింటోంది…"
        "kn" -> "ಕೇಳಿಸಿಕೊಳ್ಳುತ್ತಿದೆ…"
        "ml" -> "കേൾക്കുന്നു…"
        else -> "Listening…"
    }

    fun voiceAnswerThinking(): String = when (languageCode) {
        "ta" -> "புரிந்துகொள்கிறேன்…"
        "hi" -> "समझ रहा हूँ…"
        "te" -> "అర్థం చేసుకుంటోంది…"
        "kn" -> "ಅರ್ಥಮಾಡಿಕೊಳ್ಳುತ್ತಿದೆ…"
        "ml" -> "മനസ്സിലാക്കുന്നു…"
        else -> "Understanding…"
    }

    fun voiceAnswerHeard(text: String): String = when (languageCode) {
        "ta" -> "நீங்கள் சொன்னது: “$text”"
        "hi" -> "तुमने कहा: “$text”"
        "te" -> "నువ్వు చెప్పింది: “$text”"
        "kn" -> "ನೀನು ಹೇಳಿದ್ದು: “$text”"
        "ml" -> "നീ പറഞ്ഞത്: “$text”"
        else -> "You said: “$text”"
    }

    fun voiceAnswerTryAgain(): String = when (languageCode) {
        "ta" -> "புரியவில்லை — மீண்டும் சொல்லுங்கள் அல்லது தொடுங்கள்"
        "hi" -> "समझ नहीं आया — फिर से बोलो या छूकर चुनो"
        "te" -> "సరిగ్గా వినపడలేదు — మళ్ళీ చెప్పు లేదా ఒక జవాబు నొక్కు"
        "kn" -> "ಸರಿಯಾಗಿ ಕೇಳಿಸಲಿಲ್ಲ — ಮತ್ತೆ ಹೇಳು ಅಥವಾ ಒಂದು ಉತ್ತರ ಟ್ಯಾಪ್ ಮಾಡು"
        "ml" -> "ശരിക്കും കേട്ടില്ല — വീണ്ടും പറയൂ അല്ലെങ്കിൽ ഒരു ഉത്തരം തൊടൂ"
        else -> "Didn't catch that — say it again or tap an answer"
    }

    fun voiceAnswerPleaseTap(): String = when (languageCode) {
        "ta" -> "பதிலைத் தொட்டுத் தேர்ந்தெடுங்கள்"
        "hi" -> "जवाब को छूकर चुनो"
        "te" -> "ఎంచుకోవడానికి ఒక జవాబు నొక్కు"
        "kn" -> "ಆಯ್ಕೆ ಮಾಡಲು ಒಂದು ಉತ್ತರ ಟ್ಯಾಪ್ ಮಾಡು"
        "ml" -> "തിരഞ്ഞെടുക്കാൻ ഒരു ഉത്തരം തൊടൂ"
        else -> "Tap an answer to choose"
    }

    fun voiceAnswerMicDenied(): String = when (languageCode) {
        "ta" -> "மைக் அனுமதி இல்லை — பதிலைத் தொடுங்கள்"
        "hi" -> "माइक की अनुमति नहीं — जवाब छूकर चुनो"
        "te" -> "మైక్రోఫోన్‌కు అనుమతి లేదు — ఒక జవాబు నొక్కు"
        "kn" -> "ಮೈಕ್ರೋಫೋನ್‌ಗೆ ಅನುಮತಿ ಇಲ್ಲ — ಒಂದು ಉತ್ತರ ಟ್ಯಾಪ್ ಮಾಡು"
        "ml" -> "മൈക്രോഫോൺ അനുവദിച്ചിട്ടില്ല — ഒരു ഉത്തരം തൊടൂ"
        else -> "Microphone not allowed — tap an answer"
    }

    fun interactiveStoryChoose(): String = when (languageCode) {
        "ta" -> "அடுத்து என்ன செய்வது?"
        "hi" -> "आगे क्या करें?"
        "te" -> "తర్వాత ఏం జరుగుతుంది?"
        "kn" -> "ಮುಂದೆ ಏನಾಗುತ್ತದೆ?"
        "ml" -> "അടുത്തതായി എന്തു സംഭവിക്കും?"
        else -> "What happens next?"
    }

    fun familyMissionTitle(): String = when (languageCode) {
        "ta" -> "இன்றைய குடும்பப் பணி"
        "hi" -> "आज का परिवार मिशन"
        "te" -> "ఈరోజు కుటుంబ మిషన్"
        "kn" -> "ಇಂದಿನ ಕುಟುಂಬ ಮಿಷನ್"
        "ml" -> "ഇന്നത്തെ കുടുംബ ദൗത്യം"
        else -> "Today’s family mission"
    }

    /** Mission tone: optional challenge, not homework or a grade. */
    fun missionCardChallengeHint(): String = when (languageCode) {
        "ta" -> "ஒரு லேசான சவால்—பாடப்பணி அல்ல."
        "hi" -> "एक हल्की चुनौती है—यह होमवर्क नहीं है।"
        "te" -> "నిజ జీవితంలో ఒక చిన్న సవాలు—హోంవర్క్ కాదు."
        "kn" -> "ನಿಜ ಜೀವನದ ಒಂದು ಹಗುರ ಸವಾಲು—ಮನೆಗೆಲಸವಲ್ಲ."
        "ml" -> "ഒരു ചെറിയ യഥാർത്ഥ ജീവിത വെല്ലുവിളി—ഹോംവർക്ക് അല്ല."
        else -> "A light real-world challenge—not homework."
    }

    /** Guarded life-skill summary (interactive Edu stories only). */
    fun lifeSkillPracticeTitle(): String = when (languageCode) {
        "ta" -> "கதை தேர்வுகள் — பயிற்சி குறிப்புகள்"
        "hi" -> "कहानी विकल्प — अभ्यास संकेत"
        "te" -> "కథ ఎంపికలు — సాధన సూచనలు"
        "kn" -> "ಕಥೆಯ ಆಯ್ಕೆಗಳು — ಅಭ್ಯಾಸದ ಸುಳಿವುಗಳು"
        "ml" -> "കഥാ തിരഞ്ഞെടുപ്പുകൾ — പരിശീലന സൂചനകൾ"
        else -> "Story choices — practice signals"
    }

    fun lifeSkillPracticeDisclaimer(): String = when (languageCode) {
        "ta" -> "இவை மதிபெண்கள் அல்ல; குழந்தையின் கதை தேர்வுகளிலிருந்து தனிப்பட்ட சுருக்கமே."
        "hi" -> "ये अंक नहीं हैं—केवल कहानी विकल्पों से निजी संकेत।"
        "te" -> "మార్కులు లేదా గ్రేడ్‌లు కాదు—కథ ఎంపికల నుండి వచ్చే ప్రైవేట్ సూచనలు మాత్రమే."
        "kn" -> "ಅಂಕಗಳು ಅಥವಾ ಶ್ರೇಣಿಗಳಲ್ಲ—ಕಥೆಯ ಆಯ್ಕೆಗಳಿಂದ ಮಾತ್ರ ಬರುವ ಖಾಸಗಿ ಸುಳಿವುಗಳು."
        "ml" -> "സ്കോറുകളോ ഗ്രേഡുകളോ അല്ല—കഥാ തിരഞ്ഞെടുപ്പുകളിൽ നിന്നുള്ള സ്വകാര്യ സൂചനകൾ മാത്രം."
        else -> "Not scores or grades—private hints from story choices only."
    }

    fun lifeSkillPracticeChooseChild(): String = when (languageCode) {
        "ta" -> "குழந்தையைத் தேர்ந்தெடு"
        "hi" -> "बच्चा चुनें"
        "te" -> "పిల్లను ఎంచుకోండి"
        "kn" -> "ಮಗುವನ್ನು ಆಯ್ಕೆಮಾಡಿ"
        "ml" -> "കുട്ടിയെ തിരഞ്ഞെടുക്കുക"
        else -> "Choose child"
    }

    /** When only stories-linked child id is known (no name from profile yet). */
    fun lifeSkillPracticeUnnamedChild(): String = when (languageCode) {
        "ta" -> "குழந்தை சுயவிவரம்"
        "hi" -> "बच्चे की प्रोफ़ाइल"
        "te" -> "పిల్లల ప్రొఫైల్"
        "kn" -> "ಮಗುವಿನ ಪ್ರೊಫೈಲ್"
        "ml" -> "കുട്ടിയുടെ പ്രൊഫൈൽ"
        else -> "Child profile"
    }

    fun lifeSkillPillarWisdom(): String = when (languageCode) {
        "ta" -> "ஞானம் / டிஜிட்டல் நுண்ணறிவு"
        "hi" -> "बुद्धिमत्ता / डिजिटल समझ"
        "te" -> "వివేకం / డిజిటల్ విచక్షణ"
        "kn" -> "ವಿವೇಕ / ಡಿಜಿಟಲ್ ತಿಳುವಳಿಕೆ"
        "ml" -> "വിവേകം / ഡിജിറ്റൽ വിവേചനം"
        else -> "Wisdom / digital judgment"
    }

    fun lifeSkillPillarSocial(): String = when (languageCode) {
        "ta" -> "சமூகம்"
        "hi" -> "सामाजिक"
        "te" -> "సామాజికం"
        "kn" -> "ಸಾಮಾಜಿಕ"
        "ml" -> "സാമൂഹികം"
        else -> "Social"
    }

    fun lifeSkillPillarMoney(): String = when (languageCode) {
        "ta" -> "பணம் / நிதி பழக்கம்"
        "hi" -> "पैसा / वित्तीय आदतें"
        "te" -> "డబ్బు అలవాట్లు"
        "kn" -> "ಹಣದ ಅಭ್ಯಾಸಗಳು"
        "ml" -> "പണ ശീലങ്ങൾ"
        else -> "Money habits"
    }

    fun lifeSkillPillarBalance(): String = when (languageCode) {
        "ta" -> "சமநிலை / கவனம்"
        "hi" -> "संतुलन / ध्यान"
        "te" -> "సమతుల్యం / ఏకాగ్రత"
        "kn" -> "ಸಮತೋಲನ / ಏಕಾಗ್ರತೆ"
        "ml" -> "സമനില / ശ്രദ്ധ"
        else -> "Balance / focus"
    }

    fun openLinkedResource(): String = when (languageCode) {
        "ta" -> "இணைப்பைத் திற"
        "hi" -> "लिंक खोलें"
        "te" -> "లింక్ తెరవండి"
        "kn" -> "ಲಿಂಕ್ ತೆರೆಯಿರಿ"
        "ml" -> "ലിങ്ക് തുറക്കുക"
        else -> "Open link"
    }

    fun missionCardDone(): String = when (languageCode) {
        "ta" -> "முடிந்தது"
        "hi" -> "हो गया"
        "te" -> "పూర్తయింది"
        "kn" -> "ಮುಗಿಯಿತು"
        "ml" -> "കഴിഞ്ഞു"
        else -> "Done"
    }

    fun curatedTopicsLabel(): String = when (languageCode) {
        "ta" -> "தேர்ந்தெடுக்கப்பட்ட தலைப்புகள்"
        "hi" -> "चुने हुए विषय"
        "te" -> "ఎంపిక చేసిన అంశాలు"
        "kn" -> "ಆಯ್ದ ವಿಷಯಗಳು"
        "ml" -> "തിരഞ്ഞെടുത്ത വിഷയങ്ങൾ"
        else -> "Curated topics"
    }

    fun curatedTopicCustom(): String = when (languageCode) {
        "ta" -> "தனிப்பயன் தீம்"
        "hi" -> "अपनी थीम"
        "te" -> "మీ స్వంత థీమ్"
        "kn" -> "ನಿಮ್ಮದೇ ವಿಷಯ"
        "ml" -> "സ്വന്തം വിഷയം"
        else -> "Custom theme"
    }

    fun themeOverrideHint(): String = when (languageCode) {
        "ta" -> "தலைப்புக்கு கூடுதல் விவரம் (விரும்பினால்)"
        "hi" -> "विषय पर अतिरिक्त विवरण (वैकल्पिक)"
        "te" -> "అంశానికి అదనపు వివరాలు (ఐచ్ఛికం)"
        "kn" -> "ವಿಷಯಕ್ಕೆ ಹೆಚ್ಚುವರಿ ವಿವರ (ಐಚ್ಛಿಕ)"
        "ml" -> "വിഷയത്തെക്കുറിച്ച് കൂടുതൽ വിവരം (ഐച്ഛികം)"
        else -> "Extra detail for the topic (optional)"
    }

    fun forParentsSectionTitle(): String = when (languageCode) {
        "ta" -> "பெற்றோருக்கு"
        "hi" -> "अभिभावकों के लिए"
        "te" -> "తల్లిదండ్రుల కోసం"
        "kn" -> "ಪೋಷಕರಿಗಾಗಿ"
        "ml" -> "മാതാപിതാക്കൾക്ക്"
        else -> "For parents"
    }

    fun parentContentNoteLabel(): String = when (languageCode) {
        "ta" -> "உள்ளடக்கக் குறிப்பு"
        "hi" -> "सामग्री नोट"
        "te" -> "విషయ గమనిక"
        "kn" -> "ವಿಷಯದ ಸೂಚನೆ"
        "ml" -> "ഉള്ളടക്ക കുറിപ്പ്"
        else -> "Content note"
    }

    fun speakAlongLabel(): String = when (languageCode) {
        "ta" -> "ஒன்றாகப் பேசுங்கள்"
        "hi" -> "साथ में बोलें"
        "te" -> "కలిసి చెప్పండి"
        "kn" -> "ಜೊತೆಯಲ್ಲಿ ಹೇಳಿ"
        "ml" -> "കൂടെ പറയാം"
        else -> "Speak-along"
    }

    fun discussionPromptsLabel(): String = when (languageCode) {
        "ta" -> "உரையாடல் கேள்விகள்"
        "hi" -> "चर्चा के प्रश्न"
        "te" -> "చర్చించడానికి ప్రశ్నలు"
        "kn" -> "ಚರ್ಚೆಯ ಪ್ರಶ್ನೆಗಳು"
        "ml" -> "ചർച്ചയ്ക്കുള്ള ചോദ്യങ്ങൾ"
        else -> "Discussion prompts"
    }

    fun storyFromOurFamilyHint(): String = when (languageCode) {
        "ta" -> "உங்கள் குடும்பம் சம்பந்தமான கதையை சேர்க்கவும் (விரும்பினால்)"
        "hi" -> "कहानी में अपना विवरण जोड़ें (वैकल्पिक)"
        "te" -> "మీ కుటుంబాన్ని కథలో చేర్చండి (ఐచ్ఛికం)"
        "kn" -> "ನಿಮ್ಮ ಕುಟುಂಬವನ್ನು ಕಥೆಗೆ ಸೇರಿಸಿ (ಐಚ್ಛಿಕ)"
        "ml" -> "നിങ്ങളുടെ കുടുംബത്തെ കഥയിൽ ചേർക്കൂ (ഐച്ഛികം)"
        else -> "Add your family to the story (optional)"
    }

    fun storyFromOurFamilyPlaceholder(): String = when (languageCode) {
        "ta" -> "எ.கா. ஒரு வியாபாரத்தை கோயம்புத்தூரில் ஆரம்பிக்கவும்"
        "hi" -> "जैसे: एक कुत्ता मैक्स, कोयंबटूर में सेट करें"
        "te" -> "ఉదా. Max అనే కుక్కను చేర్చండి, లేదా కోయంబత్తూరులో జరిగేలా చేయండి"
        "kn" -> "ಉದಾ. Max ಎಂಬ ನಾಯಿಯನ್ನು ಸೇರಿಸಿ, ಅಥವಾ ಕಥೆಯನ್ನು ಮೈಸೂರಿನಲ್ಲಿ ನಡೆಸಿ"
        "ml" -> "ഉദാ. Max എന്ന നായയെ ചേർക്കുക, അല്ലെങ്കിൽ കഥ കോയമ്പത്തൂരിൽ നടക്കട്ടെ"
        else -> "e.g. Include a dog named Max, or set it in Coimbatore"
    }

    fun exploreStories(): String = when (languageCode) {
        "ta" -> "கதைகளை ஆராயுங்கள்"
        "hi" -> "कहानियाँ देखें"
        "te" -> "కథలను అన్వేషించండి"
        "kn" -> "ಕಥೆಗಳನ್ನು ಅನ್ವೇಷಿಸಿ"
        "ml" -> "കഥകൾ കണ്ടെത്തൂ"
        else -> "Explore Stories"
    }

    fun trending(): String = when (languageCode) {
        "ta" -> "இப்போ ஹிட்"  // Hot Now (casual)
        "kn" -> "ಈಗ ಹಿಟ್"  // Hot Now
        "ml" -> "ഇപ്പോൾ ഹിറ്റ്"  // Hot Now
        "te" -> "ఇప్పుడు హిట్"  // Hot Now
        "hi" -> "अभी हिट"  // Hot Now
        else -> "Hot Now"
    }

    fun popular(): String = when (languageCode) {
        "ta" -> "பிரபலமானவை"
        "hi" -> "लोकप्रिय"
        "te" -> "ప్రసిద్ధమైనవి"
        "kn" -> "ಜನಪ್ರಿಯ"
        "ml" -> "ജനപ്രിയം"
        else -> "Popular"
    }

    fun continueListening(): String = when (languageCode) {
        "ta" -> "தொடர்"  // Keep Going (casual)
        "kn" -> "ಮುಂದುವರಿಸು"  // Keep Going
        "ml" -> "തുടരുക"  // Keep Going
        "te" -> "కొనసాగించు"  // Keep Going
        "hi" -> "जारी रखो"  // Keep Going
        else -> "Keep Going"
    }

    fun playerCategoryDuration(category: String, minutes: Int): String = when (languageCode) {
        "ta" -> "வகை: $category | நேரம்: $minutes நிமி"
        "hi" -> "श्रेणी: $category | अवधि: $minutes मिनट"
        "te" -> "వర్గం: $category | వ్యవధి: $minutes నిమి"
        "kn" -> "ವರ್ಗ: $category | ಅವಧಿ: $minutes ನಿಮಿಷ"
        "ml" -> "വിഭാഗം: $category | ദൈർഘ്യം: $minutes മിനിറ്റ്"
        else -> "Category: $category | Duration: $minutes min"
    }

    fun playerAddToList(): String = when (languageCode) {
        "ta" -> "பட்டியலில் சேர்"
        "hi" -> "सूची में जोड़ें"
        "te" -> "జాబితాలో చేర్చండి"
        "kn" -> "ಪಟ್ಟಿಗೆ ಸೇರಿಸಿ"
        "ml" -> "ലിസ്റ്റിൽ ചേർക്കുക"
        else -> "Add to list"
    }

    /** Audio player quick action when story is already in favorites / list. */
    fun playerInList(): String = when (languageCode) {
        "ta" -> "பட்டியலில் உள்ளது"
        "hi" -> "सूची में है"
        "te" -> "మీ జాబితాలో ఉంది"
        "kn" -> "ನಿಮ್ಮ ಪಟ್ಟಿಯಲ್ಲಿದೆ"
        "ml" -> "നിങ്ങളുടെ ലിസ്റ്റിലുണ്ട്"
        else -> "In your list"
    }

    fun playerAddedToListSnackbar(): String = when (languageCode) {
        "ta" -> "பட்டியலில் சேர்க்கப்பட்டது"
        "hi" -> "सूची में जोड़ दिया गया"
        "te" -> "మీ జాబితాలో సేవ్ అయింది"
        "kn" -> "ನಿಮ್ಮ ಪಟ್ಟಿಗೆ ಉಳಿಸಲಾಗಿದೆ"
        "ml" -> "നിങ്ങളുടെ ലിസ്റ്റിൽ സേവ് ചെയ്തു"
        else -> "Saved to your list"
    }

    fun playerAlreadyInListSnackbar(): String = when (languageCode) {
        "ta" -> "இது ஏற்கனவே உங்கள் பட்டியலில் உள்ளது"
        "hi" -> "यह पहले से आपकी सूची में है"
        "te" -> "ఇప్పటికే మీ జాబితాలో ఉంది"
        "kn" -> "ಈಗಾಗಲೇ ನಿಮ್ಮ ಪಟ್ಟಿಯಲ್ಲಿದೆ"
        "ml" -> "ഇതിനകം നിങ്ങളുടെ ലിസ്റ്റിലുണ്ട്"
        else -> "Already in your list"
    }

    fun playerLike(): String = when (languageCode) {
        "ta" -> "விருப்பம்"
        "hi" -> "पसंद"
        "te" -> "ఇష్టం"
        "kn" -> "ಇಷ್ಟ"
        "ml" -> "ഇഷ്ടം"
        else -> "Like"
    }

    /** Short trust label on player hero art (generated / story illustration). */
    fun illustrationGeneratedArt(): String = when (languageCode) {
        "ta" -> "சித்திரம்"
        "hi" -> "चित्रण"
        "te" -> "చిత్రం"
        "kn" -> "ಚಿತ್ರ"
        "ml" -> "ചിത്രം"
        else -> "Illustration"
    }

    fun storyCoverContentDescription(storyTitle: String?, theme: String): String {
        val label = storyTitle?.takeIf { it.isNotBlank() } ?: theme
        return when (languageCode) {
            "ta" -> "கதை அட்டை: $label"
            "hi" -> "कहानी कवर: $label"
            "te" -> "కథ కవర్: $label"
            "kn" -> "ಕಥೆಯ ಮುಖಪುಟ: $label"
            "ml" -> "കഥയുടെ കവർ: $label"
            else -> "Story cover: $label"
        }
    }

    /** Settings: title for optional future story-art personalization consent. */
    fun storyArtPersonalizationSettingTitle(): String = when (languageCode) {
        "ta" -> "கதை கலை தனிப்பயனாக்கம்"
        "hi" -> "कहानी कला वैयक्तिकरण"
        "te" -> "కథ చిత్రాల వ్యక్తిగతీకరణ"
        "kn" -> "ಕಥೆಯ ಚಿತ್ರಗಳ ವೈಯಕ್ತೀಕರಣ"
        "ml" -> "കഥാചിത്രങ്ങളുടെ വ്യക്തിഗതമാക്കൽ"
        else -> "Story art personalization"
    }

    fun storyArtPersonalizationSettingSummary(): String = when (languageCode) {
        "ta" -> "எதிர்காலத்தில், உங்கள் ஒப்புதலுடன் கதைப் படங்கள் மேலும் தனிப்பயனாக அமையலாம். புகைப்படங்கள் சேமிப்பு கொள்கைக்கு உட்பட்டவை."
        "hi" -> "भविष्य में, आपकी सहमति से कहानी की तस्वीरें और अनुकूलित हो सकती हैं। फ़ोटो हमारी गोपनीयता नीति के अधीन हैं।"
        "te" -> "మీ సమ్మతితో, భవిష్యత్తులో కథ చిత్రాలను మరింత వ్యక్తిగతం చేయవచ్చు. ఫోటోలు మా గోప్యతా విధానాన్ని అనుసరిస్తాయి; మీరు ఎప్పుడైనా దీన్ని ఆఫ్ చేయవచ్చు."
        "kn" -> "ನಿಮ್ಮ ಒಪ್ಪಿಗೆಯೊಂದಿಗೆ, ಮುಂದೆ ನಾವು ಕಥೆಯ ಚಿತ್ರಗಳನ್ನು ಇನ್ನಷ್ಟು ವೈಯಕ್ತಿಕಗೊಳಿಸಬಹುದು. ಫೋಟೋಗಳು ನಮ್ಮ ಗೌಪ್ಯತಾ ನೀತಿಯನ್ನು ಅನುಸರಿಸುತ್ತವೆ; ನೀವು ಯಾವಾಗ ಬೇಕಾದರೂ ಇದನ್ನು ಆಫ್ ಮಾಡಬಹುದು."
        "ml" -> "നിങ്ങളുടെ സമ്മതത്തോടെ, ഭാവിയിൽ കഥാ ദൃശ്യങ്ങൾ കൂടുതൽ വ്യക്തിഗതമാക്കിയേക്കാം. ഫോട്ടോകൾ ഞങ്ങളുടെ സ്വകാര്യതാ നയം പാലിക്കുന്നു; എപ്പോൾ വേണമെങ്കിലും ഇത് ഓഫാക്കാം."
        else -> "With your consent, we may personalize story visuals further in the future. Photos follow our privacy policy; you can turn this off anytime."
    }

    fun storyArtPersonalizationPlayerNote(): String = when (languageCode) {
        "ta" -> "தனிப்பயன் கதைக் கலை முன்னுரிமைகள் இயக்கத்தில் உள்ளன."
        "hi" -> "वैयक्तिकृत कला वरीयताएँ चालू हैं।"
        "te" -> "వ్యక్తిగత కథ-చిత్ర ప్రాధాన్యతలు ఆన్‌లో ఉన్నాయి (సెట్టింగ్‌లు చూడండి)."
        "kn" -> "ವೈಯಕ್ತಿಕ ಕಥೆ-ಚಿತ್ರ ಆದ್ಯತೆಗಳು ಆನ್ ಆಗಿವೆ (ಸೆಟ್ಟಿಂಗ್ಸ್ ನೋಡಿ)."
        "ml" -> "വ്യക്തിഗത കഥാചിത്ര മുൻഗണനകൾ ഓണാണ് (ക്രമീകരണങ്ങൾ കാണുക)."
        else -> "Personalized story-art preferences are on (see Settings)."
    }

    fun playerStartReading(): String = when (languageCode) {
        "ta" -> "வாசிப்பைத் தொடங்கவும்"
        "hi" -> "पढ़ना शुरू करें"
        "te" -> "చదవడం మొదలుపెట్టండి"
        "kn" -> "ಓದಲು ಆರಂಭಿಸಿ"
        "ml" -> "വായിച്ചു തുടങ്ങൂ"
        else -> "Start reading"
    }

    fun playerShowLess(): String = when (languageCode) {
        "ta" -> "குறைவாகக் காட்டு"
        "hi" -> "कम दिखाएँ"
        "te" -> "తక్కువ చూపించు"
        "kn" -> "ಕಡಿಮೆ ತೋರಿಸಿ"
        "ml" -> "കുറച്ച് കാണിക്കുക"
        else -> "Show less"
    }

    /** Story player: synced read-along (streamed narration). */
    fun playerListenAlongTitle(): String = when (languageCode) {
        "ta" -> "கேட்டுக்கொண்டே வாசி"
        "hi" -> "सुनते हुए पढ़ें"
        "te" -> "వింటూ కలిసి చదవండి"
        "kn" -> "ಕೇಳಿ & ಜೊತೆಯಲ್ಲಿ ಓದಿ"
        "ml" -> "കേൾക്കൂ, കൂടെ വായിക്കൂ"
        else -> "Listen & read along"
    }

    /** Shown when playback uses on-device read-aloud (no server word timings). */
    fun playerDeviceReadAloudHint(): String = when (languageCode) {
        "ta" -> "சத்தமாக வாசியுங்கள் — உங்கள் உரை பதிவு செய்யப்படாது; முழுக் கதையையும் கீழே படிக்கலாம்."
        "hi" -> "डिवाइस रीड-अलाउड — टेक्स्ट आवाज़ से मेल नहीं खा सकता; नीचे पूरी कहानी पढ़ें।"
        "te" -> "పరికరం చదివి వినిపిస్తుంది — పాఠ్యం గొంతుతో పాటు కదలదు; పూర్తి కథ చదవడానికి కిందకు స్క్రోల్ చేయండి."
        "kn" -> "ಸಾಧನದ ಓದುವ ಧ್ವನಿ — ಪಠ್ಯ ಧ್ವನಿಯನ್ನು ಅನುಸರಿಸುವುದಿಲ್ಲ; ಪೂರ್ಣ ಕಥೆ ಓದಲು ಕೆಳಗೆ ಸ್ಕ್ರೋಲ್ ಮಾಡಿ."
        "ml" -> "ഉപകരണം ഉറക്കെ വായിക്കുന്നു — വാചകം ശബ്ദത്തിനൊപ്പം നീങ്ങില്ല; മുഴുവൻ കഥ വായിക്കാൻ താഴേക്ക് സ്ക്രോൾ ചെയ്യുക."
        else -> "Device read-aloud — text won’t track the voice; scroll to read the full story below."
    }

    fun playerVoiceAndPlayMode(): String = when (languageCode) {
        "ta" -> "குரல் மற்றும் பயன்முறை"
        "hi" -> "आवाज़ और मोड"
        "te" -> "వాయిస్ & ప్లే విధానం"
        "kn" -> "ಧ್ವನಿ & ಪ್ಲೇ ವಿಧಾನ"
        "ml" -> "ശബ്ദവും പ്ലേ മോഡും"
        else -> "Voice & play mode"
    }

    /** Overflow ⋮ on audio player hero (opens voice & related actions). */
    fun playerMoreActions(): String = when (languageCode) {
        "ta" -> "மேலும் செயல்களுக்கு"
        "hi" -> "और विकल्प"
        "te" -> "మరిన్ని చర్యలు"
        "kn" -> "ಇನ್ನಷ್ಟು ಕ್ರಿಯೆಗಳು"
        "ml" -> "കൂടുതൽ പ്രവർത്തനങ്ങൾ"
        else -> "More actions"
    }

    fun playerSkipSeconds(sec: Int): String = when (languageCode) {
        "ta" -> "${sec}s"
        "hi" -> "${sec}s"
        "te" -> "${sec}సె"
        "kn" -> "${sec}ಸೆ"
        "ml" -> "${sec}s"
        else -> "${sec}s"
    }

    /** Shown under Continue Listening on the home dashboard. */
    fun latestListeningSubtitle(): String = when (languageCode) {
        "ta" -> "சமீபத்தில் கேட்டக் கதைகள் — புதியவை முதலில்"
        "hi" -> "आपकी हाल की सुनी कहानियाँ — नई पहले"
        "te" -> "మీరు ఇటీవల విన్నవి — కొత్తవి ముందు"
        "kn" -> "ನೀವು ಇತ್ತೀಚೆಗೆ ಕೇಳಿದವು — ಹೊಸದು ಮೊದಲು"
        "ml" -> "നിങ്ങൾ ഒടുവിൽ കേട്ടവ — പുതിയത് ആദ്യം"
        else -> "Your latest listens — newest first"
    }

    /** Home dashboard listening snapshot (matches web stat window). */
    fun dashboardListeningWindow(days: Int): String = when (languageCode) {
        "ta" -> "கடைசி $days நாட்கள்"
        "hi" -> "पिछले $days दिन"
        "te" -> "గత $days రోజులు"
        "kn" -> "ಕಳೆದ $days ದಿನಗಳು"
        "ml" -> "കഴിഞ്ഞ $days ദിവസം"
        else -> "Last $days days"
    }

    /** Overflow menu on home header (search stays visible; other actions grouped). */
    fun dashboardMenu(): String = when (languageCode) {
        "ta" -> "மேலும்"
        "hi" -> "और विकल्प"
        "te" -> "మెనూ"
        "kn" -> "ಮೆನು"
        "ml" -> "മെനു"
        else -> "Menu"
    }

    /** Section title for generated / saved tales (friendlier than “all stories”). */
    fun dashboardYourStoriesTitle(): String = when (languageCode) {
        "ta" -> "உங்களின் கதைகள்"
        "hi" -> "आपकी कहानियाँ"
        "te" -> "మీ కథలు"
        "kn" -> "ನಿಮ್ಮ ಕಥೆಗಳು"
        "ml" -> "നിങ്ങളുടെ കഥകൾ"
        else -> "Your stories"
    }

    /** One line under “Your stories” — tap any card to play. */
    fun dashboardYourStoriesSubtitle(): String = when (languageCode) {
        "ta" -> "உருவாக்கிய மற்றும் சேமித்த கதைகள் — ஒரு அட்டையைத் தட்டி கேளுங்கள்."
        "hi" -> "बनाई और सहेजी कहानियाँ — चलाने के लिए किसी कार्ड पर टैप करें।"
        "te" -> "మీరు సృష్టించి సేవ్ చేసిన కథలు — వినడానికి కార్డ్ నొక్కండి."
        "kn" -> "ನೀವು ರಚಿಸಿ ಉಳಿಸಿದ ಕಥೆಗಳು — ಕೇಳಲು ಕಾರ್ಡ್ ಟ್ಯಾಪ್ ಮಾಡಿ."
        "ml" -> "നിങ്ങൾ ഉണ്ടാക്കി സേവ് ചെയ്ത കഥകൾ — കേൾക്കാൻ ഒരു കാർഡ് തൊടൂ."
        else -> "Stories you’ve created and saved — tap a card to listen."
    }

    fun playerShare(): String = when (languageCode) {
        "ta" -> "பகிர்"
        "hi" -> "शेयर करें"
        "te" -> "షేర్ చేయండి"
        "kn" -> "ಹಂಚಿಕೊಳ್ಳಿ"
        "ml" -> "പങ്കിടുക"
        else -> "Share"
    }

    fun playerSpeed(): String = when (languageCode) {
        "ta" -> "வேகம்"
        "hi" -> "गति"
        "te" -> "వేగం"
        "kn" -> "ವೇಗ"
        "ml" -> "വേഗത"
        else -> "Speed"
    }

    fun playerRelatedStories(): String = when (languageCode) {
        "ta" -> "தொடர்புடைய கதைகள்"
        "hi" -> "संबंधित कहानियाँ"
        "te" -> "సంబంధిత కథలు"
        "kn" -> "ಸಂಬಂಧಿತ ಕಥೆಗಳು"
        "ml" -> "ബന്ധപ്പെട്ട കഥകൾ"
        else -> "Related Stories"
    }

    fun noStoriesYet(): String = when (languageCode) {
        "ta" -> "இன்னும் கதைகள் இல்லை"
        "hi" -> "अभी तक कोई कहानी नहीं"
        "te" -> "ఇంకా కథలు లేవు"
        "kn" -> "ಇನ್ನೂ ಕಥೆಗಳಿಲ್ಲ"
        "ml" -> "ഇതുവരെ കഥകളില്ല"
        else -> "No stories yet"
    }

    fun storyOfTheDay(): String = when (languageCode) {
        "ta" -> "இன்றைய கதை"
        "hi" -> "आज की कहानी"
        "te" -> "ఈరోజు కథ"
        "kn" -> "ಇಂದಿನ ಕಥೆ"
        "ml" -> "ഇന്നത്തെ കഥ"
        else -> "Story of the day"
    }

    fun listeningStreak(days: Int): String = when (languageCode) {
        "ta" -> "$days நாள் தொடர்!"
        "hi" -> "$days दिन की सुनने की लकीर!"
        "te" -> "$days రోజుల వినే వరుస!"
        "kn" -> "$days ದಿನಗಳ ಕೇಳುವ ಸರಣಿ!"
        "ml" -> "$days ദിവസം തുടർച്ചയായി കേട്ടു!"
        else -> "$days day listening streak!"
    }

    fun buildYourStreak(): String = when (languageCode) {
        "ta" -> "தினமும் கேளுங்கள் \uD83D\uDD25 தொடரை உருவாக்குங்கள்!"
        "hi" -> "रोज़ सुनकर सुनने की लकीर बनाएं"
        "te" -> "మీ వినే వరుస పెంచుకోవడానికి రోజూ వినండి"
        "kn" -> "ನಿಮ್ಮ ಕೇಳುವ ಸರಣಿ ಬೆಳೆಸಲು ಪ್ರತಿದಿನ ಕೇಳಿ"
        "ml" -> "ദിവസവും കേട്ട് നിങ്ങളുടെ കേൾവി തുടർച്ച വളർത്തൂ"
        else -> "Listen daily to build your listening streak"
    }

    fun noFavoritesYet(): String = when (languageCode) {
        "ta" -> "விருப்பங்கள் இல்லை"
        "hi" -> "अभी कोई पसंदीदा नहीं"
        "te" -> "ఇంకా ఇష్టమైనవి లేవు"
        "kn" -> "ಇನ್ನೂ ಮೆಚ್ಚಿನವುಗಳಿಲ್ಲ"
        "ml" -> "ഇതുവരെ പ്രിയപ്പെട്ടവയില്ല"
        else -> "No favorites yet"
    }

    fun noFavoritesHint(): String = when (languageCode) {
        "ta" -> "கதைகளில் இதயத்தை தட்டுங்கள்"
        "hi" -> "कहानियों पर दिल दबाएं"
        "te" -> "ఇక్కడ చేర్చడానికి కథలపై హార్ట్ నొక్కండి"
        "kn" -> "ಇಲ್ಲಿ ಸೇರಿಸಲು ಕಥೆಗಳಲ್ಲಿನ ಹೃದಯವನ್ನು ಟ್ಯಾಪ್ ಮಾಡಿ"
        "ml" -> "കഥകൾ ഇവിടെ ചേർക്കാൻ ഹൃദയം തൊടൂ"
        else -> "Tap the heart on stories to add them here"
    }

    fun noListeningHistoryYet(): String = when (languageCode) {
        "ta" -> "இன்னும் 'நீங்கள் கேட்ட கதைகள்' இல்லை"
        "hi" -> "अभी सुनने का इतिहास नहीं"
        "te" -> "ఇంకా వినిన చరిత్ర లేదు"
        "kn" -> "ಇನ್ನೂ ಕೇಳಿದ ಇತಿಹಾಸವಿಲ್ಲ"
        "ml" -> "ഇതുവരെ കേൾവി ചരിത്രമില്ല"
        else -> "No listening history yet"
    }

    fun noListeningHistoryHint(): String = when (languageCode) {
        "ta" -> "கதைகளை இயக்கவும், உங்கள் முன்னேற்றம் இங்கே காண்பிக்கப்படும்"
        "hi" -> "कहानियाँ बजाएं, आपकी प्रगति यहाँ दिखेगी"
        "te" -> "కథలు ప్లే చేయండి, మీ పురోగతి ఇక్కడ కనిపిస్తుంది"
        "kn" -> "ಕಥೆಗಳನ್ನು ಪ್ಲೇ ಮಾಡಿ, ನಿಮ್ಮ ಪ್ರಗತಿ ಇಲ್ಲಿ ಕಾಣಿಸುತ್ತದೆ"
        "ml" -> "കഥകൾ പ്ലേ ചെയ്യൂ, നിങ്ങളുടെ പുരോഗതി ഇവിടെ കാണാം"
        else -> "Play stories and your progress will show here"
    }

    fun continueFrom(min: Int, sec: Int): String = when (languageCode) {
        "ta" -> "தொடர் ${min}நிமி ${sec}வி"
        "hi" -> "जारी रखें ${min}मि ${sec}से"
        "te" -> "${min}ని ${sec}సె నుండి కొనసాగించండి"
        "kn" -> "${min}ನಿ ${sec}ಸೆ ಇಂದ ಮುಂದುವರಿಸಿ"
        "ml" -> "${min}m ${sec}s മുതൽ തുടരുക"
        else -> "Continue from ${min}m ${sec}s"
    }

    fun noSearchResults(): String = when (languageCode) {
        "ta" -> "முடிவுகள் இல்லை"
        "hi" -> "कोई परिणाम नहीं"
        "te" -> "ఫలితాలు ఏవీ దొరకలేదు"
        "kn" -> "ಯಾವುದೇ ಫಲಿತಾಂಶ ಸಿಗಲಿಲ್ಲ"
        "ml" -> "ഫലങ്ങളൊന്നും കണ്ടെത്തിയില്ല"
        else -> "No results found"
    }

    fun noSearchResultsHint(): String = when (languageCode) {
        "ta" -> "வேறு சொற்களை முயற்சிக்கவும்"
        "hi" -> "दूसरे शब्द आज़माएं"
        "te" -> "వేరే పదాలు ప్రయత్నించండి"
        "kn" -> "ಬೇರೆ ಪದಗಳನ್ನು ಪ್ರಯತ್ನಿಸಿ"
        "ml" -> "മറ്റ് വാക്കുകൾ ശ്രമിക്കൂ"
        else -> "Try different keywords"
    }

    /** Before the user has typed enough characters for search (see NavHost / repository). */
    fun searchMinCharactersHint(): String = when (languageCode) {
        "ta" -> "கதைகளைத் தேட இரண்டு எழுத்துகள் அல்லது அதற்கு மேல் தட்டச்சு செய்யவும்"
        "hi" -> "कहानियाँ खोजने के लिए कम से दो अक्षर टाइप करें"
        "te" -> "కథలు వెతకడానికి కనీసం 2 అక్షరాలు టైప్ చేయండి"
        "kn" -> "ಕಥೆಗಳನ್ನು ಹುಡುಕಲು ಕನಿಷ್ಠ 2 ಅಕ್ಷರಗಳನ್ನು ಟೈಪ್ ಮಾಡಿ"
        "ml" -> "കഥകൾ തിരയാൻ കുറഞ്ഞത് 2 അക്ഷരങ്ങൾ ടൈപ്പ് ചെയ്യുക"
        else -> "Type at least 2 characters to search stories"
    }

    /** Shown under [searchMinCharactersHint] on the search screen. */
    fun searchWhatYouCanFindHint(): String = when (languageCode) {
        "ta" -> "தலைப்பு, தீம் அல்லது விசைச்சொல்லாக தேடலாம்"
        "hi" -> "नाम, थीम या कीवर्ड से खोजें"
        "te" -> "పేరు, థీమ్ లేదా కీవర్డ్‌తో వెతకవచ్చు"
        "kn" -> "ಶೀರ್ಷಿಕೆ, ವಿಷಯ ಅಥವಾ ಕೀವರ್ಡ್ ಮೂಲಕ ಹುಡುಕಬಹುದು"
        "ml" -> "പേര്, വിഷയം, അല്ലെങ്കിൽ വാക്ക് കൊണ്ട് തിരയാം"
        else -> "You can search by title, theme, or keyword"
    }

    /** TalkBack when a full-screen error state is shown. */
    fun accessibilityErrorState(): String = when (languageCode) {
        "ta" -> "பிழை"
        "hi" -> "त्रुटि"
        "te" -> "లోపం"
        "kn" -> "ದೋಷ"
        "ml" -> "പിശക്"
        else -> "Error"
    }

    fun upgradeToCreateMore(): String = when (languageCode) {
        "ta" -> "மேலும் கதைகள் உருவாக்க சந்தா மேம்படுத்துங்கள்"
        "hi" -> "और कहानियाँ बनाने के लिए अपग्रेड करें"
        "te" -> "మరిన్ని కథలు సృష్టించడానికి అప్‌గ్రేడ్ చేయండి"
        "kn" -> "ಇನ್ನಷ್ಟು ಕಥೆಗಳನ್ನು ರಚಿಸಲು ಅಪ್‌ಗ್ರೇಡ್ ಮಾಡಿ"
        "ml" -> "കൂടുതൽ കഥകൾ ഉണ്ടാക്കാൻ അപ്ഗ്രേഡ് ചെയ്യുക"
        else -> "Upgrade to create more stories"
    }

    fun storiesLeftThisMonth(remaining: Int): String = when (languageCode) {
        "ta" -> "இந்த மாதம் $remaining கதைகள் மீதம்"
        "hi" -> "इस महीने $remaining कहानियाँ बचीं"
        "te" -> "ఈ నెల ఇంకా $remaining కథలు మిగిలి ఉన్నాయి"
        "kn" -> "ಈ ತಿಂಗಳು $remaining ಕಥೆಗಳು ಉಳಿದಿವೆ"
        "ml" -> "ഈ മാസം $remaining കഥകൾ ബാക്കി"
        else -> "$remaining stories left this month"
    }

    fun tapNewStoryToCreate(): String = when (languageCode) {
        "ta" -> "முதல் சாகசத்தை உருவாக்க \"புதிய கதை\" தட்டுங்கள்"
        "hi" -> "अपना पहला रोमांच बनाने के लिए \"नई कहानी\" पर टैप करें"
        "te" -> "మీ మొదటి సాహసాన్ని సృష్టించడానికి \"కొత్త కథ\" నొక్కండి!"
        "kn" -> "ನಿಮ್ಮ ಮೊದಲ ಸಾಹಸ ರಚಿಸಲು \"ಹೊಸ ಕಥೆ\" ಟ್ಯಾಪ್ ಮಾಡಿ!"
        "ml" -> "നിങ്ങളുടെ ആദ്യ സാഹസികത ഉണ്ടാക്കാൻ \"പുതിയ കഥ\" തൊടൂ!"
        else -> "Tap \"New Story\" to create your first adventure!"
    }

    fun browseLibraryForStories(): String = when (languageCode) {
        "ta" -> "கதைகளைப் பார்க்க நூலகத்தைப் பார்வையிடுங்கள்"
        "hi" -> "कहानियाँ देखने के लिए लाइब्रेरी में जाएं"
        "te" -> "కథల కోసం లైబ్రరీ చూడండి"
        "kn" -> "ಕಥೆಗಳಿಗಾಗಿ ಲೈಬ್ರರಿ ನೋಡಿ"
        "ml" -> "കഥകൾക്കായി ലൈബ്രറി നോക്കൂ"
        else -> "Browse the Library for stories"
    }

    fun noStoriesInCategory(): String = when (languageCode) {
        "ta" -> "இந்த வகையில் கதைகள் இல்லை"
        "hi" -> "इस श्रेणी में कोई कहानी नहीं"
        "te" -> "ఈ వర్గంలో కథలు లేవు"
        "kn" -> "ಈ ವರ್ಗದಲ್ಲಿ ಕಥೆಗಳಿಲ್ಲ"
        "ml" -> "ഈ വിഭാഗത്തിൽ കഥകളില്ല"
        else -> "No stories in this category"
    }

    fun tryAnotherCategory(): String = when (languageCode) {
        "ta" -> "வேறு வகையைத் தேர்ந்தெடுக்கவும் அல்லது அனைத்தையும் பாருங்கள்"
        "hi" -> "दूसरी श्रेणी चुनें या सभी देखें"
        "te" -> "వేరే వర్గం ప్రయత్నించండి లేదా అన్నీ ఎంచుకోండి"
        "kn" -> "ಬೇರೆ ವರ್ಗ ಪ್ರಯತ್ನಿಸಿ ಅಥವಾ ಎಲ್ಲವೂ ಆಯ್ಕೆಮಾಡಿ"
        "ml" -> "മറ്റൊരു വിഭാഗം ശ്രമിക്കൂ അല്ലെങ്കിൽ എല്ലാം തിരഞ്ഞെടുക്കൂ"
        else -> "Try another category or select All"
    }

    // Story generation form: the parent gives a short idea (the backend takes at most 200 characters) and the AI
    // writes the full story from it.
    fun sendStoryInTextFormat(): String = when (languageCode) {
        "ta" -> "உங்கள் குழந்தைக்கு ஒரு புதிய கதை"
        "hi" -> "आपके बच्चे के लिए एक नई कहानी"
        "te" -> "మీ పిల్లల కోసం ఒక కొత్త కథ"
        "kn" -> "ನಿಮ್ಮ ಮಗುವಿಗಾಗಿ ಹೊಸ ಕಥೆ"
        "ml" -> "നിങ്ങളുടെ കുട്ടിക്ക് ഒരു പുതിയ കഥ"
        else -> "A new story for your child"
    }

    fun sendStoryHint(): String = when (languageCode) {
        "ta" -> "கதைக்கான சிறிய யோசனையைச் சொல்லுங்கள், தீம் தேர்ந்தெடுங்கள் — AI முழுக் கதையையும் எழுதி ஆடியோவாக மாற்றும்."
        "hi" -> "कहानी का छोटा-सा विचार बताएं और थीम चुनें — AI पूरी कहानी लिखकर उसे ऑडियो बना देगा।"
        "te" -> "ఒక చిన్న కథ ఆలోచన ఇచ్చి థీమ్ ఎంచుకోండి — AI పూర్తి కథ రాసి దాన్ని ఆడియోగా మారుస్తుంది."
        "kn" -> "ಚಿಕ್ಕ ಕಥೆಯ ಕಲ್ಪನೆ ಕೊಡಿ ಮತ್ತು ವಿಷಯ ಆಯ್ಕೆಮಾಡಿ — AI ಪೂರ್ಣ ಕಥೆ ಬರೆದು ಅದನ್ನು ಆಡಿಯೋ ಆಗಿ ಮಾಡುತ್ತದೆ."
        "ml" -> "ഒരു ചെറിയ കഥാ ആശയം നൽകി വിഷയം തിരഞ്ഞെടുക്കൂ — AI മുഴുവൻ കഥ എഴുതി ഓഡിയോ ആക്കും."
        else -> "Give a short story idea and pick a theme — AI writes the full story and turns it into audio."
    }

    fun yourStoryText(): String = when (languageCode) {
        "ta" -> "கதைக்கான யோசனை (விரும்பினால்)"
        "hi" -> "कहानी का विचार (वैकल्पिक)"
        "te" -> "కథ ఆలోచన (ఐచ్ఛికం)"
        "kn" -> "ಕಥೆಯ ಕಲ್ಪನೆ (ಐಚ್ಛಿಕ)"
        "ml" -> "കഥാ ആശയം (ഐച്ഛികം)"
        else -> "Story idea (optional)"
    }

    fun storyTextPlaceholder(): String = when (languageCode) {
        "ta" -> "எ.கா. காட்டில் நண்பனைத் தேடும் ஒரு சிறிய முயல்"
        "hi" -> "जैसे: जंगल में दोस्त ढूँढता एक छोटा खरगोश"
        "te" -> "ఉదా. అడవిలో స్నేహితుడి కోసం వెతుకుతున్న చిన్న కుందేలు"
        "kn" -> "ಉದಾ. ಕಾಡಿನಲ್ಲಿ ಸ್ನೇಹಿತನನ್ನು ಹುಡುಕುತ್ತಿರುವ ಪುಟ್ಟ ಮೊಲ"
        "ml" -> "ഉദാ. കാട്ടിൽ ഒരു കൂട്ടുകാരനെ തേടുന്ന കുഞ്ഞു മുയൽ"
        else -> "e.g. a little rabbit looking for a friend in the forest"
    }

    /** Characters used of the story-idea limit, shown under the field. */
    fun storyIdeaCharacterCount(used: Int, max: Int): String = "$used / $max"

    fun categories(): String = when (languageCode) {
        "ta" -> "வகைகள்"
        "hi" -> "श्रेणियाँ"
        "te" -> "వర్గాలు"
        "kn" -> "ವರ್ಗಗಳು"
        "ml" -> "വിഭാഗങ്ങൾ"
        else -> "Categories"
    }

    fun search(): String = when (languageCode) {
        "ta" -> "தேடு"
        "hi" -> "खोजें"
        "te" -> "వెతకండి"
        "kn" -> "ಹುಡುಕಿ"
        "ml" -> "തിരയുക"
        else -> "Search"
    }

    fun clear(): String = when (languageCode) {
        "ta" -> "அழி"
        "hi" -> "साफ़ करें"
        "te" -> "తుడిచివేయండి"
        "kn" -> "ತೆರವುಗೊಳಿಸಿ"
        "ml" -> "മായ്ക്കുക"
        else -> "Clear"
    }

    fun searchStories(): String = when (languageCode) {
        "ta" -> "கதைகளைத் தேடு"
        "hi" -> "कहानियाँ खोजें"
        "te" -> "కథలు వెతకండి"
        "kn" -> "ಕಥೆಗಳನ್ನು ಹುಡುಕಿ"
        "ml" -> "കഥകൾ തിരയുക"
        else -> "Search stories"
    }

    fun searchingStories(): String = when (languageCode) {
        "ta" -> "கதைகளைத் தேடுகிறது..."
        "hi" -> "कहानियाँ खोज रहे हैं..."
        "te" -> "కథలు వెతుకుతోంది..."
        "kn" -> "ಕಥೆಗಳನ್ನು ಹುಡುಕಲಾಗುತ್ತಿದೆ..."
        "ml" -> "കഥകൾ തിരയുന്നു..."
        else -> "Searching stories..."
    }

    fun discoverStories(): String = when (languageCode) {
        "ta" -> "கதைகளைக் கண்டறியுங்கள்"
        "hi" -> "कहानियाँ खोजें"
        "te" -> "కథలను కనుగొనండి"
        "kn" -> "ಕಥೆಗಳನ್ನು ಅನ್ವೇಷಿಸಿ"
        "ml" -> "കഥകൾ കണ്ടെത്തൂ"
        else -> "Discover stories"
    }

    fun storyFound(): String = when (languageCode) {
        "ta" -> "கதை கிடைத்தது"
        "hi" -> "कहानी मिली"
        "te" -> "కథ దొరికింది"
        "kn" -> "ಕಥೆ ಸಿಕ್ಕಿದೆ"
        "ml" -> "കഥ കണ്ടെത്തി"
        else -> "story found"
    }

    fun storiesFound(): String = when (languageCode) {
        "ta" -> "கதைகள் கிடைத்தன"
        "hi" -> "कहानियाँ मिलीं"
        "te" -> "కథలు దొరికాయి"
        "kn" -> "ಕಥೆಗಳು ಸಿಕ್ಕಿವೆ"
        "ml" -> "കഥകൾ കണ്ടെത്തി"
        else -> "stories found"
    }

    fun tryDifferentSearch(): String = when (languageCode) {
        "ta" -> "வேறு சொல்லைத் தேட முயற்சிக்கவும்"
        "hi" -> "कोई और शब्द खोजें"
        "te" -> "వేరేలా వెతికి చూడండి"
        "kn" -> "ಬೇರೆ ಹುಡುಕಾಟ ಪ್ರಯತ್ನಿಸಿ"
        "ml" -> "മറ്റൊരു രീതിയിൽ തിരയൂ"
        else -> "Try a different search"
    }

    fun tapToAddFavorites(): String = when (languageCode) {
        "ta" -> "கதைகளை இயக்கி இதயத்தில் தட்டுங்கள்"
        "hi" -> "कहानियाँ सुनकर दिल पर टैप करें"
        "te" -> "కథలు ప్లే చేసి, ఇష్టమైనవాటిలో చేర్చడానికి హార్ట్ నొక్కండి"
        "kn" -> "ಕಥೆಗಳನ್ನು ಪ್ಲೇ ಮಾಡಿ ಮತ್ತು ಮೆಚ್ಚಿನವುಗಳಿಗೆ ಸೇರಿಸಲು ಹೃದಯ ಟ್ಯಾಪ್ ಮಾಡಿ"
        "ml" -> "കഥകൾ പ്ലേ ചെയ്ത് പ്രിയപ്പെട്ടവയിൽ ചേർക്കാൻ ഹൃദയം തൊടൂ"
        else -> "Play stories and tap the heart to add to favorites"
    }

    fun removeFromFavorites(): String = when (languageCode) {
        "ta" -> "பிடித்தவைகளிலிருந்து நீக்கு"
        "hi" -> "पसंदीदा से हटाएं"
        "te" -> "ఇష్టమైనవాటి నుండి తీసివేయండి"
        "kn" -> "ಮೆಚ್ಚಿನವುಗಳಿಂದ ತೆಗೆದುಹಾಕಿ"
        "ml" -> "പ്രിയപ്പെട്ടവയിൽ നിന്ന് നീക്കുക"
        else -> "Remove from favorites"
    }

    fun favorites(): String = when (languageCode) {
        "ta" -> "பிடித்தவை"
        "hi" -> "पसंदीदा"
        "te" -> "ఇష్టమైనవి"
        "kn" -> "ಮೆಚ್ಚಿನವು"
        "ml" -> "പ്രിയപ്പെട്ടവ"
        else -> "Favorites"
    }

    fun home(): String = when (languageCode) {
        "ta" -> "முகப்பு"
        "hi" -> "होम"
        "te" -> "హోమ్"
        "kn" -> "ಮುಖಪುಟ"
        "ml" -> "ഹോം"
        else -> "Home"
    }

    fun profile(): String = when (languageCode) {
        "ta" -> "நான்"  // Me (casual)
        "kn" -> "ನಾನು"  // Me
        "ml" -> "ഞാൻ"  // Me
        "te" -> "నేను"  // Me
        "hi" -> "मैं"  // Me
        else -> "Me"
    }

    fun nickname(): String = when (languageCode) {
        "ta" -> "புனைப்பெயர்"
        "hi" -> "उपनाम"
        "te" -> "ముద్దుపేరు"
        "kn" -> "ಅಡ್ಡಹೆಸರು"
        "ml" -> "വിളിപ്പേര്"
        else -> "Nickname"
    }

    fun nicknameHint(): String = when (languageCode) {
        "ta" -> "உங்கள் பெயர் அல்லது புனைப்பெயர் (மொபைல் எண்ணுக்கு பதிலாக காட்டப்படும்)"
        "hi" -> "आपका नाम या उपनाम (मोबाइल नंबर के बजाय दिखाया जाएगा)"
        "te" -> "మీ పేరు లేదా ముద్దుపేరు (మొబైల్ నంబర్‌కు బదులుగా చూపబడుతుంది)"
        "kn" -> "ನಿಮ್ಮ ಹೆಸರು ಅಥವಾ ಅಡ್ಡಹೆಸರು (ಮೊಬೈಲ್ ಸಂಖ್ಯೆಯ ಬದಲು ತೋರಿಸಲಾಗುತ್ತದೆ)"
        "ml" -> "നിങ്ങളുടെ പേര് അല്ലെങ്കിൽ വിളിപ്പേര് (മൊബൈൽ നമ്പറിനു പകരം കാണിക്കും)"
        else -> "Your name or nickname (shown instead of mobile number)"
    }

    fun personalDetails(): String = when (languageCode) {
        "ta" -> "தனிப்பட்ட விவரங்கள்"
        "hi" -> "व्यक्तिगत विवरण"
        "te" -> "వ్యక్తిగత వివరాలు"
        "kn" -> "ವೈಯಕ್ತಿಕ ವಿವರಗಳು"
        "ml" -> "വ്യക്തിഗത വിവരങ്ങൾ"
        else -> "Personal details"
    }

    fun edit(): String = when (languageCode) {
        "ta" -> "திருத்து"
        "hi" -> "संपादित करें"
        "te" -> "మార్చండి"
        "kn" -> "ತಿದ್ದಿ"
        "ml" -> "എഡിറ്റ് ചെയ്യുക"
        else -> "Edit"
    }

    fun notSet(): String = when (languageCode) {
        "ta" -> "அமைக்கப்படவில்லை"
        "hi" -> "सेट नहीं"
        "te" -> "సెట్ చేయలేదు"
        "kn" -> "ಹೊಂದಿಸಿಲ್ಲ"
        "ml" -> "സജ്ജമാക്കിയിട്ടില്ല"
        else -> "Not set"
    }

    fun profileUpdated(): String = when (languageCode) {
        "ta" -> "சுயவிவரம் புதுப்பிக்கப்பட்டது"
        "hi" -> "प्रोफ़ाइल अपडेट हो गई"
        "te" -> "ప్రొఫైల్ అప్‌డేట్ అయింది"
        "kn" -> "ಪ್ರೊಫೈಲ್ ನವೀಕರಿಸಲಾಗಿದೆ"
        "ml" -> "പ്രൊഫൈൽ പുതുക്കി"
        else -> "Profile updated"
    }

    fun quickActions(): String = when (languageCode) {
        "ta" -> "விரைவு செயல்கள்"
        "hi" -> "त्वरित क्रियाएँ"
        "te" -> "త్వరిత చర్యలు"
        "kn" -> "ತ್ವರಿತ ಕ್ರಿಯೆಗಳು"
        "ml" -> "പെട്ടെന്നുള്ള പ്രവർത്തനങ്ങൾ"
        else -> "Quick Actions"
    }

    fun settingsAndMore(): String = when (languageCode) {
        "ta" -> "அமைப்புகள் மற்றும் மேலும்"
        "hi" -> "सेटिंग्स और अधिक"
        "te" -> "సెట్టింగ్‌లు & మరిన్ని"
        "kn" -> "ಸೆಟ್ಟಿಂಗ್ಸ್ & ಇನ್ನಷ್ಟು"
        "ml" -> "ക്രമീകരണങ്ങളും മറ്റും"
        else -> "Settings & More"
    }

    fun save(): String = when (languageCode) {
        "ta" -> "சேமி"
        "hi" -> "सहेजें"
        "te" -> "సేవ్ చేయండి"
        "kn" -> "ಉಳಿಸಿ"
        "ml" -> "സേവ് ചെയ്യുക"
        else -> "Save"
    }

    fun library(): String = when (languageCode) {
        "ta" -> "கதைகள்"  // Stories (casual)
        "kn" -> "ಕಥೆಗಳು"  // Stories
        "ml" -> "കഥകൾ"  // Stories
        "te" -> "కథలు"  // Stories
        "hi" -> "कहानियाँ"  // Stories
        else -> "Stories"
    }

    fun storyLibrary(): String = when (languageCode) {
        "ta" -> "கதை நூலகம்"
        "hi" -> "कहानी लाइब्रेरी"
        "te" -> "కథల లైబ్రరీ"
        "kn" -> "ಕಥಾ ಲೈಬ್ರರಿ"
        "ml" -> "കഥാ ലൈബ്രറി"
        else -> "Story Library"
    }

    fun myVoices(): String = when (languageCode) {
        "ta" -> "என் குரல்கள்"
        "hi" -> "मेरी आवाज़ें"
        "te" -> "నా వాయిస్‌లు"
        "kn" -> "ನನ್ನ ಧ್ವನಿಗಳು"
        "ml" -> "എന്റെ ശബ്ദങ്ങൾ"
        else -> "My Voices"
    }

    fun myAvatars(): String = when (languageCode) {
        "ta" -> "என் அவதாரங்கள்"
        "hi" -> "मेरे अवतार"
        "te" -> "నా అవతార్‌లు"
        "kn" -> "ನನ್ನ ಅವತಾರಗಳು"
        "ml" -> "എന്റെ അവതാറുകൾ"
        else -> "My Avatars"
    }

    fun listeningHistory(): String = when (languageCode) {
        "ta" -> "நீங்கள் கேட்டக் கதைகள்"
        "hi" -> "सुनने का इतिहास"
        "te" -> "వినిన చరిత్ర"
        "kn" -> "ಕೇಳಿದ ಇತಿಹಾಸ"
        "ml" -> "കേൾവി ചരിത്രം"
        else -> "Listening History"
    }

    fun achievements(): String = when (languageCode) {
        "ta" -> "லட்சியங்கள்"
        "hi" -> "उपलब्धियाँ"
        "te" -> "లక్ష్యాలు"
        "kn" -> "ಗುರಿಗಳು"
        "ml" -> "ലക്ഷ്യങ്ങൾ"
        else -> "Goals"
    }

    fun achievementsSubtitle(): String = when (languageCode) {
        "ta" -> "கதைகளைக் கேட்டு பதக்கங்களைப் பெறுங்கள்"
        "hi" -> "कहानियाँ सुनकर बैज कमाएँ"
        "te" -> "బ్యాడ్జ్‌లు పొందడానికి కథలు వినండి"
        "kn" -> "ಬ್ಯಾಡ್ಜ್‌ಗಳನ್ನು ಗಳಿಸಲು ಕಥೆಗಳನ್ನು ಕೇಳಿ"
        "ml" -> "ബാഡ്ജുകൾ നേടാൻ കഥകൾ കേൾക്കൂ"
        else -> "Listen to stories to earn badges"
    }

    fun premiumSubscription(): String = when (languageCode) {
        "ta" -> "பிரீமியம் சந்தா"
        "hi" -> "प्रीमियम सदस्यता"
        "te" -> "ప్రీమియం సబ్‌స్క్రిప్షన్"
        "kn" -> "ಪ್ರೀಮಿಯಂ ಚಂದಾದಾರಿಕೆ"
        "ml" -> "പ്രീമിയം സബ്സ്ക്രിപ്ഷൻ"
        else -> "Premium Subscription"
    }

    fun create(): String = when (languageCode) {
        "ta" -> "உருவாக்கு"
        "hi" -> "बनाएं"
        "te" -> "సృష్టించండి"
        "kn" -> "ರಚಿಸಿ"
        "ml" -> "ഉണ്ടാക്കുക"
        else -> "Create"
    }

    fun onboardingVoiceHeadline(): String = when (languageCode) {
        "ta" -> "உங்கள் குடும்ப குரலில் கதைகள் கேட்க விரும்புகிறீர்களா?"
        "hi" -> "क्या आप अपनी पारिवारिक आवाज़ में कहानियाँ चाहते हैं?"
        "te" -> "మీ కుటుంబ గొంతులో కథలు కావాలా?"
        "kn" -> "ನಿಮ್ಮ ಕುಟುಂಬದ ಧ್ವನಿಯಲ್ಲಿ ಕಥೆಗಳು ಬೇಕೇ?"
        "ml" -> "കുടുംബത്തിന്റെ ശബ്ദത്തിൽ കഥകൾ വേണോ?"
        else -> "Want stories in your family voice?"
    }

    fun onboardingVoiceSubline(): String = when (languageCode) {
        "ta" -> "குறுகிய மாதிரி — பின்னர் கதைகள் உங்கள் தொனியில்; விருப்பமாக அவதார் வீடியோவும்."
        "hi" -> "छोटा सैंपल — फिर कहानियाँ आपकी आवाज़ में; चाहें तो अवतार वीडियो भी।"
        "te" -> "ఒక చిన్న నమూనా — తర్వాత మీ స్వరంలో కథలు, ప్లేయర్‌లో ఐచ్ఛిక అవతార్ వీడియోతో."
        "kn" -> "ಒಂದು ಚಿಕ್ಕ ಮಾದರಿ — ನಂತರ ನಿಮ್ಮ ಧ್ವನಿಯಲ್ಲಿ ಕಥೆಗಳು, ಪ್ಲೇಯರ್‌ನಲ್ಲಿ ಐಚ್ಛಿಕ ಅವತಾರ ವೀಡಿಯೊದೊಂದಿಗೆ."
        "ml" -> "ഒരു ചെറിയ സാമ്പിൾ മാത്രം — പിന്നെ നിങ്ങളുടെ സ്വരത്തിൽ കഥകൾ, പ്ലെയറിൽ ഐച്ഛിക അവതാർ വീഡിയോയോടെ."
        else -> "One short sample — then stories in your tone, with optional avatar video in the player."
    }

    fun onboardingVoicePrivacyNote(): String = when (languageCode) {
        "ta" -> "உங்கள் குடும்பத்திற்கு — நீங்கள் கட்டுப்படுத்தலாம்"
        "hi" -> "सिर्फ आपके परिवार के लिए — आप नियंत्रित करते हैं"
        "te" -> "మీ కుటుంబం కోసం — నియంత్రణ మీ చేతిలోనే"
        "kn" -> "ನಿಮ್ಮ ಕುಟುಂಬಕ್ಕಾಗಿ — ನಿಯಂತ್ರಣ ನಿಮ್ಮ ಕೈಯಲ್ಲೇ"
        "ml" -> "നിങ്ങളുടെ കുടുംബത്തിനായി — നിയന്ത്രണം നിങ്ങളുടെ കൈയിൽ"
        else -> "For your family — you stay in control"
    }

    /** Onboarding step 3: primary CTA to continue to avatar/voice setup (not "Record voice"). */
    fun onboardingAddMyVoice(): String = when (languageCode) {
        "ta" -> "என் குரலைச் சேர்ப்பேன்"
        "hi" -> "मैं अपनी आवाज़ जोड़ूंगा"
        "te" -> "నా గొంతు చేర్చండి"
        "kn" -> "ನನ್ನ ಧ್ವನಿ ಸೇರಿಸಿ"
        "ml" -> "എന്റെ ശബ്ദം ചേർക്കുക"
        else -> "Add my voice"
    }

    fun onboardingAvatarHeadline(): String = when (languageCode) {
        "ta" -> "கதை யாரிடம் சொல்ல வேண்டும்?"
        "hi" -> "कहानी कौन सुनाए?"
        "te" -> "కథ ఎవరు చెప్పాలి?"
        "kn" -> "ಕಥೆಯನ್ನು ಯಾರು ಹೇಳಬೇಕು?"
        "ml" -> "ആര് കഥ പറയണം?"
        else -> "Who should tell the story?"
    }

    fun onboardingAvatarSubline(): String = when (languageCode) {
        "ta" -> "புகைப்படம் — 'என் குரல் + அவதார்' பயன்முறையில் சிறு வீடியோ கதைசொல்லி."
        "hi" -> "फोटो — 'मेरी आवाज़ + अवतार' मोड में छोटा वीडियो स्टोरीटेलर।"
        "te" -> "ఫోటో చేర్చండి — నా వాయిస్ + అవతార్ మోడ్‌లో, పిల్లలు స్నేహపూర్వక వీడియో కథకుడిని చూస్తారు."
        "kn" -> "ಫೋಟೋ ಸೇರಿಸಿ — ನನ್ನ ಧ್ವನಿ + ಅವತಾರ ವಿಧಾನದಲ್ಲಿ ಮಕ್ಕಳು ಸ್ನೇಹಪರ ವೀಡಿಯೊ ಕಥೆಗಾರನನ್ನು ನೋಡುತ್ತಾರೆ."
        "ml" -> "ഒരു ഫോട്ടോ ചേർക്കൂ — എന്റെ ശബ്ദം + അവതാർ മോഡിൽ കുട്ടികൾക്ക് സൗഹൃദമുള്ള ഒരു വീഡിയോ കഥാകാരനെ കാണാം."
        else -> "Add a photo — with My voice + avatar mode, kids see a friendly video storyteller."
    }

    /** Voice invitation card label (below hero image) — describes the value, not the CTA */
    fun onboardingVoiceCardLabel(): String = when (languageCode) {
        "ta" -> "உங்கள் குரலில் கதைகள்"
        "hi" -> "आपकी आवाज़ में कहानियाँ"
        "te" -> "మీ గొంతులో కథలు"
        "kn" -> "ನಿಮ್ಮ ಧ್ವನಿಯಲ್ಲಿ ಕಥೆಗಳು"
        "ml" -> "നിങ്ങളുടെ ശബ്ദത്തിൽ കഥകൾ"
        else -> "Stories in your voice"
    }

    /** Avatar invitation card label (below hero image) — describes the value, not the CTA */
    fun onboardingAvatarCardLabel(): String = when (languageCode) {
        "ta" -> "உங்கள் கதைசொல்லி"
        "hi" -> "आपका कहानी सुनाने वाला"
        "te" -> "మీ స్వంత కథకుడు"
        "kn" -> "ನಿಮ್ಮ ಸ್ವಂತ ಕಥೆಗಾರ"
        "ml" -> "നിങ്ങളുടെ സ്വന്തം കഥാകാരൻ"
        else -> "Your personal storyteller"
    }

    fun recordVoice(): String = when (languageCode) {
        "ta" -> "குரலை பதிவு செய்"
        "hi" -> "आवाज़ रिकॉर्ड करें"
        "te" -> "గొంతు రికార్డ్ చేయండి"
        "kn" -> "ಧ್ವನಿ ರೆಕಾರ್ಡ್ ಮಾಡಿ"
        "ml" -> "ശബ്ദം റെക്കോർഡ് ചെയ്യുക"
        else -> "Record Voice"
    }

    fun uploadPhoto(): String = when (languageCode) {
        "ta" -> "புகைப்படம் பதிவேற்று"
        "hi" -> "फोटो अपलोड करें"
        "te" -> "ఫోటో అప్‌లోడ్ చేయండి"
        "kn" -> "ಫೋಟೋ ಅಪ್‌ಲೋಡ್ ಮಾಡಿ"
        "ml" -> "ഫോട്ടോ അപ്‌ലോഡ് ചെയ്യുക"
        else -> "Upload Photo"
    }

    fun onboardingDemoHeadline(): String = when (languageCode) {
        "ta" -> "உங்கள் முதல் கதையைத் தொடங்குங்கள்"
        "hi" -> "अपनी पहली कहानी शुरू करें"
        "te" -> "మీ మొదటి కథ మొదలుపెడదాం"
        "kn" -> "ನಿಮ್ಮ ಮೊದಲ ಕಥೆ ಆರಂಭಿಸೋಣ"
        "ml" -> "നമുക്ക് നിന്റെ ആദ്യ കഥ തുടങ്ങാം"
        else -> "Let's start your first story"
    }

    fun onboardingDemoSubline(): String = when (languageCode) {
        "ta" -> "இயக்கு — முழு பிளேயரில் ஒலிக்கும் வரிகள் ஒளிரும்; இங்கே சிறு டெமோ மட்டும்."
        "hi" -> "प्ले दबाएँ — असली प्लेयर में पंक्तियाँ आवाज़ के साथ चमकती हैं; यहाँ छोटा डेमो है।"
        "te" -> "ప్లే నొక్కండి — పూర్తి ప్లేయర్ గొంతుతో పాటు వాక్యాలను హైలైట్ చేస్తుంది; ఇది కేవలం చిన్న ప్రివ్యూ."
        "kn" -> "ಪ್ಲೇ ಟ್ಯಾಪ್ ಮಾಡಿ — ಪೂರ್ಣ ಪ್ಲೇಯರ್ ಧ್ವನಿಯೊಂದಿಗೆ ಸಾಲುಗಳನ್ನು ಹೈಲೈಟ್ ಮಾಡುತ್ತದೆ; ಇದು ಕೇವಲ ಪುಟ್ಟ ಮುನ್ನೋಟ."
        "ml" -> "പ്ലേ തൊടൂ — മുഴുവൻ പ്ലെയറിൽ ശബ്ദത്തിനൊപ്പം വരികൾ തെളിയും; ഇത് ഒരു ചെറിയ പ്രിവ്യൂ മാത്രം."
        else -> "Tap play — the full player highlights lines with the voice; this is just a tiny preview."
    }

    fun onboardingDemoListenAlongHint(): String = when (languageCode) {
        "ta" -> "முழு பிளேயரில்: ஒலி + உரை ஒருங்கே"
        "hi" -> "पूरे प्लेयर में: आवाज़ + टेक्स्ट साथ"
        "te" -> "పూర్తి ప్లేయర్: గొంతు + పాఠ్యం కలిసి కదులుతాయి"
        "kn" -> "ಪೂರ್ಣ ಪ್ಲೇಯರ್: ಧ್ವನಿ + ಪಠ್ಯ ಜೊತೆಜೊತೆಯಾಗಿ"
        "ml" -> "മുഴുവൻ പ്ലെയർ: ശബ്ദവും വാചകവും ഒരുമിച്ച് നീങ്ങും"
        else -> "Full player: voice + text stay in sync"
    }

    /** One-line teaser inside the onboarding demo story card (above play). */
    fun onboardingDemoCardTeaser(): String = when (languageCode) {
        "ta" -> "ஒரு அமைதியான கிராமத்தில், ஒரு ஆர்வமுள்ள நரி வாழ்ந்தது…"
        "hi" -> "एक शांत गाँव में एक जिज्ञासु लोमड़ी रहती थी…"
        "te" -> "ఒక ప్రశాంతమైన గ్రామంలో, ఒక కుతూహలమైన నక్క ఉండేది…"
        "kn" -> "ಒಂದು ಶಾಂತ ಹಳ್ಳಿಯಲ್ಲಿ ಕುತೂಹಲಿ ನರಿಯೊಂದು ವಾಸವಾಗಿತ್ತು…"
        "ml" -> "ശാന്തമായ ഒരു ഗ്രാമത്തിൽ, ജിജ്ഞാസയുള്ള ഒരു കുറുക്കൻ ജീവിച്ചിരുന്നു…"
        else -> "In a quiet village, there lived a curious fox…"
    }

    fun onboardingDemoBenefitHear(): String = when (languageCode) {
        "ta" -> "ஸ்ட்ரீம் கதைகளில் உரை ஒலியுடன் ஒத்திசைகிறது"
        "hi" -> "स्ट्रीम कहानियों में टेक्स्ट आवाज़ के साथ चलता है"
        "te" -> "స్ట్రీమ్ చేసే కథల్లో తెరపై పాఠ్యం కథనంతో పాటే ఉంటుంది"
        "kn" -> "ಸ್ಟ್ರೀಮ್ ಮಾಡಿದ ಕಥೆಗಳಲ್ಲಿ ಪರದೆಯ ಪಠ್ಯ ನಿರೂಪಣೆಯೊಂದಿಗೆ ಹೊಂದಿಕೊಂಡಿರುತ್ತದೆ"
        "ml" -> "സ്ട്രീം ചെയ്യുന്ന കഥകളിൽ സ്ക്രീനിലെ വാചകം കഥ പറച്ചിലിനൊപ്പം നീങ്ങും"
        else -> "Streamed stories keep on-screen text aligned with narration"
    }

    fun onboardingDemoBenefitControl(): String = when (languageCode) {
        "ta" -> "இடைநிறுத்தம், மீண்டும் — உங்கள் நேரத்தில்"
        "hi" -> "रोकें, फिर से चलाएँ — आपकी गति पर"
        "te" -> "ఆపండి & మళ్ళీ వినండి — లయ మీదే"
        "kn" -> "ವಿರಾಮ & ಮರುಪ್ಲೇ — ಲಯ ನಿಮ್ಮದು"
        "ml" -> "നിർത്താം, വീണ്ടും കേൾക്കാം — താളം നിങ്ങൾ തീരുമാനിക്കൂ"
        else -> "Pause & replay — you set the rhythm"
    }

    fun onboardingDemoBenefitYoung(): String = when (languageCode) {
        "ta" -> "சிறுவர்களுக்கு ஏற்ற மென்மையான கதைசொல்லல்"
        "hi" -> "छोटे बच्चों के लिए कोमल, साफ़ कहानी"
        "te" -> "చిన్న శ్రోతల కోసం నెమ్మదైన వేగం"
        "kn" -> "ಪುಟ್ಟ ಕೇಳುಗರಿಗಾಗಿ ಮೃದುವಾದ ವೇಗ"
        "ml" -> "കുഞ്ഞു ശ്രോതാക്കൾക്കായി മൃദുവായ വേഗത"
        else -> "Gentle pacing made for little listeners"
    }

    fun onboardingDemoBenefitInteractive(): String = when (languageCode) {
        "ta" -> "கற்றல் நூலகத்தில் — தேர்வுகள், பின்னர் குடும்ப பணிகள்"
        "hi" -> "लर्न लाइब्रेरी में — विकल्प, फिर परिवार के छोटे मिशन"
        "te" -> "Learn లో — ఎంపికలు, తర్వాత కలిసి చేసే ఐచ్ఛిక కుటుంబ మిషన్లు"
        "kn" -> "Learn ನಲ್ಲಿ — ಆಯ್ಕೆಗಳು, ನಂತರ ಒಟ್ಟಿಗೆ ಮಾಡುವ ಐಚ್ಛಿಕ ಕುಟುಂಬ ಮಿಷನ್‌ಗಳು"
        "ml" -> "പഠനത്തിൽ — തിരഞ്ഞെടുപ്പുകൾ, പിന്നെ ഒരുമിച്ച് ഐച്ഛിക കുടുംബ ദൗത്യങ്ങൾ"
        else -> "In Learn — choices, then optional family missions together"
    }

    fun onboardingDemoPillFun(): String = when (languageCode) {
        "ta" -> "வேடிக்கை கதைகள்"
        "hi" -> "मज़ेदार कहानियाँ"
        "te" -> "సరదా కథలు"
        "kn" -> "ಮೋಜಿನ ಕಥೆಗಳು"
        "ml" -> "രസകരമായ കഥകൾ"
        else -> "Fun stories"
    }

    fun onboardingDemoPillLearn(): String = when (languageCode) {
        "ta" -> "கற்றல் · பாதுகாப்பு"
        "hi" -> "सीखें · सुरक्षा"
        "te" -> "నేర్చుకోండి · భద్రత"
        "kn" -> "ಕಲಿಕೆ · ಸುರಕ್ಷತೆ"
        "ml" -> "പഠനം · സുരക്ഷ"
        else -> "Learn · Safety"
    }

    // --- Onboarding Interactive Preview (Step 3) ---

    fun onboardingInteractiveHeadline(): String = when (languageCode) {
        "ta" -> "தேர்வுகள் கதையை வடிவமைக்கின்றன"
        "hi" -> "विकल्प कहानी को आकार देते हैं"
        "te" -> "ఎంపికలతో కథ మారుతుంది"
        "kn" -> "ಆಯ್ಕೆಗಳು ಕಥೆಯನ್ನು ರೂಪಿಸುತ್ತವೆ"
        "ml" -> "തിരഞ്ഞെടുപ്പുകൾ കഥയെ മാറ്റുന്നു"
        else -> "Choices shape the story"
    }

    fun onboardingInteractiveSubline(): String = when (languageCode) {
        "ta" -> "சில கதைகள் கிளைகளாகப் பிரியும் — உங்கள் குழந்தை முடிவெடுக்கிறது, கதை மாறுகிறது. கற்றல் நூலகத்தில் கிடைக்கும்."
        "hi" -> "कुछ कहानियाँ शाखाओं में बँटती हैं — आपका बच्चा चुनता है, कहानी बदलती है। लर्न लाइब्रेरी में उपलब्ध।"
        "te" -> "కొన్ని కథలు కొమ్మలుగా విడిపోతాయి — మీ పిల్లలు నిర్ణయిస్తారు, కథ మారుతుంది. Learn లైబ్రరీలో అందుబాటులో ఉంది."
        "kn" -> "ಕೆಲವು ಕಥೆಗಳು ಕವಲೊಡೆಯುತ್ತವೆ — ನಿಮ್ಮ ಮಗು ನಿರ್ಧರಿಸುತ್ತದೆ, ಕಥೆ ಬದಲಾಗುತ್ತದೆ. Learn ಲೈಬ್ರರಿಯಲ್ಲಿ ಲಭ್ಯ."
        "ml" -> "ചില കഥകൾ വഴിപിരിയും — കുട്ടി തീരുമാനിക്കും, കഥ മാറും. പഠന ലൈബ്രറിയിൽ ലഭ്യമാണ്."
        else -> "Some stories branch — your child decides, the story changes. Available in Learn library."
    }

    fun onboardingInteractiveCardTeaser(): String = when (languageCode) {
        "ta" -> "அடுத்து என்ன நடக்கும்?"
        "hi" -> "आगे क्या होगा?"
        "te" -> "తర్వాత ఏం జరుగుతుంది?"
        "kn" -> "ಮುಂದೆ ಏನಾಗುತ್ತದೆ?"
        "ml" -> "അടുത്തതായി എന്തു സംഭവിക്കും?"
        else -> "What happens next?"
    }

    fun onboardingInteractivePillLearn(): String = when (languageCode) {
        "ta" -> "கற்றல் · பாதுகாப்பு"
        "hi" -> "सीखें · सुरक्षा"
        "te" -> "నేర్చుకోండి · భద్రత"
        "kn" -> "ಕಲಿಕೆ · ಸುರಕ್ಷತೆ"
        "ml" -> "പഠനം · സുരക്ഷ"
        else -> "Learn · Safety"
    }

    fun onboardingInteractivePillInteractive(): String = when (languageCode) {
        "ta" -> "ஊடாடும் கதை"
        "hi" -> "इंटरैक्टिव कहानी"
        "te" -> "ఇంటరాక్టివ్"
        "kn" -> "ಸಂವಾದಾತ್ಮಕ"
        "ml" -> "ഇന്ററാക്ടീവ്"
        else -> "Interactive"
    }

    fun onboardingInteractiveChoiceA(): String = when (languageCode) {
        "ta" -> "காட்டை ஆராயுங்கள்"
        "hi" -> "जंगल का अन्वेषण करें"
        "te" -> "అడవిని చుట్టి రా"
        "kn" -> "ಕಾಡನ್ನು ಅನ್ವೇಷಿಸು"
        "ml" -> "കാട് ചുറ്റിനടന്ന് കാണാം"
        else -> "Explore the forest"
    }

    fun onboardingInteractiveChoiceB(): String = when (languageCode) {
        "ta" -> "கிராமத்திற்கு திரும்புங்கள்"
        "hi" -> "गाँव लौटें"
        "te" -> "గ్రామానికి తిరిగి వెళ్ళు"
        "kn" -> "ಹಳ್ಳಿಗೆ ಹಿಂತಿರುಗು"
        "ml" -> "ഗ്രാമത്തിലേക്ക് മടങ്ങാം"
        else -> "Return to village"
    }

    fun onboardingInteractiveTapHint(): String = when (languageCode) {
        "ta" -> "தேர்வுகளைத் தட்டி பாருங்கள்!"
        "hi" -> "विकल्पों को टैप करके देखें!"
        "te" -> "కథ ఎలా మారుతుందో చూడటానికి ఎంపికలు నొక్కు!"
        "kn" -> "ಕವಲು ದಾರಿಗಳನ್ನು ನೋಡಲು ಆಯ್ಕೆಗಳನ್ನು ಟ್ಯಾಪ್ ಮಾಡಿ!"
        "ml" -> "വഴിപിരിയൽ കാണാൻ തിരഞ്ഞെടുപ്പുകൾ തൊടൂ!"
        else -> "Tap choices to see branching!"
    }

    fun onboardingInteractiveBenefitChoices(): String = when (languageCode) {
        "ta" -> "முடிவு புள்ளிகளில் உண்மையான தேர்வுகள்"
        "hi" -> "निर्णय बिंदुओं पर असली विकल्प"
        "te" -> "నిర్ణయ సమయాల్లో నిజమైన ఎంపికలు"
        "kn" -> "ನಿರ್ಧಾರದ ಕ್ಷಣಗಳಲ್ಲಿ ನಿಜವಾದ ಆಯ್ಕೆಗಳು"
        "ml" -> "തീരുമാന നിമിഷങ്ങളിൽ യഥാർത്ഥ തിരഞ്ഞെടുപ്പുകൾ"
        else -> "Real choices at decision points"
    }

    fun onboardingInteractiveBenefitBranching(): String = when (languageCode) {
        "ta" -> "கதை பாதைகள் தேர்வுகளின் அடிப்படையில் மாறும்"
        "hi" -> "कहानी पथ चुनावों के आधार पर बदलते हैं"
        "te" -> "ఎంపికలను బట్టి కథ దారి మారుతుంది"
        "kn" -> "ಆಯ್ಕೆಗಳಿಗೆ ತಕ್ಕಂತೆ ಕಥೆಯ ದಾರಿ ಬದಲಾಗುತ್ತದೆ"
        "ml" -> "തിരഞ്ഞെടുപ്പുകൾ അനുസരിച്ച് കഥയുടെ വഴി മാറും"
        else -> "Story paths change based on choices"
    }

    fun onboardingInteractiveBenefitLearning(): String = when (languageCode) {
        "ta" -> "வாழ்க்கைத் திறன்களை பயிற்சி செய்யுங்கள் — மதிப்பெண்கள் இல்லை"
        "hi" -> "जीवन कौशल का अभ्यास करें — स्कोर नहीं"
        "te" -> "జీవన నైపుణ్యాలు సాధన చేయండి — మార్కులు లేవు, నేర్చుకోవడమే"
        "kn" -> "ಜೀವನ ಕೌಶಲ್ಯಗಳ ಅಭ್ಯಾಸ — ಅಂಕಗಳಿಲ್ಲ, ಕೇವಲ ಕಲಿಕೆ"
        "ml" -> "ജീവിത നൈപുണ്യങ്ങൾ പരിശീലിക്കാം — സ്കോറില്ല, പഠനം മാത്രം"
        else -> "Practice life skills — no scores, just learning"
    }

    fun onboardingVoiceBenefitKeepsake(): String = when (languageCode) {
        "ta" -> "பாட்டி / அப்பாவின் தொனி ஒவ்வொரு அத்தியாயத்திலும்"
        "hi" -> "दादी या पापा की आवाज़ हर अध्याय में"
        "te" -> "ప్రతి అధ్యాయంలో తాతయ్య-అమ్మమ్మ లేదా అమ్మానాన్నల స్వరం ఉంటుంది"
        "kn" -> "ಪ್ರತಿ ಅಧ್ಯಾಯದಲ್ಲೂ ಅಜ್ಜ-ಅಜ್ಜಿ ಅಥವಾ ಪೋಷಕರ ಧ್ವನಿಯನ್ನು ಉಳಿಸಿಕೊಳ್ಳುತ್ತದೆ"
        "ml" -> "ഓരോ അധ്യായത്തിലും മുത്തശ്ശന്റെയോ മുത്തശ്ശിയുടെയോ അച്ഛനമ്മമാരുടെയോ സ്വരം"
        else -> "Keeps a grandparent or parent’s tone in every chapter"
    }

    fun onboardingVoiceBenefitQuick(): String = when (languageCode) {
        "ta" -> "குறுகிய மாதிரி — நாங்கள் தொழில்நுட்பத்தை கவனிக்கிறோம்"
        "hi" -> "छोटा सैंपल — तकनीक हम संभालते हैं"
        "te" -> "ఒక చిన్న నమూనా — సాంకేతిక పనులు మేము చూసుకుంటాం"
        "kn" -> "ಒಂದು ಚಿಕ್ಕ ಮಾದರಿ — ತಾಂತ್ರಿಕ ಕೆಲಸ ನಮ್ಮದು"
        "ml" -> "ഒരു ചെറിയ സാമ്പിൾ മാത്രം — സാങ്കേതിക കാര്യങ്ങൾ ഞങ്ങൾ നോക്കിക്കൊള്ളാം"
        else -> "One short sample — we handle the techy bits"
    }

    fun onboardingVoiceBenefitRoutine(): String = when (languageCode) {
        "ta" -> "படுக்கை நேர வழக்கத்துடன் நன்கு பொருந்தும்"
        "hi" -> "सोने से पहले की दिनचर्या से मेल खाता है"
        "te" -> "హాయైన నిద్ర సమయ అలవాట్లలో చక్కగా కలిసిపోతుంది"
        "kn" -> "ಆರಾಮದಾಯಕ ಮಲಗುವ ಸಮಯದ ದಿನಚರಿಗೆ ಸುಲಭವಾಗಿ ಹೊಂದಿಕೊಳ್ಳುತ್ತದೆ"
        "ml" -> "സുഖകരമായ ഉറക്കസമയ ശീലങ്ങളിൽ എളുപ്പം ചേരും"
        else -> "Slides into cozy bedtime routines"
    }

    fun onboardingAvatarBenefitFace(): String = when (languageCode) {
        "ta" -> "அறிமுக முகம் கதைசொல்லிக்கு — குழந்தைகள் மகிழ்வர்"
        "hi" -> "जाना-पहचाना चेहरा कहानी सुनाने वाले के रूप में"
        "te" -> "కథకుడిగా పరిచయమైన ముఖం — పిల్లల ముఖాలు వెలిగిపోతాయి"
        "kn" -> "ಪರಿಚಿತ ಮುಖವೇ ಕಥೆಗಾರ — ಮಕ್ಕಳ ಮುಖ ಅರಳುತ್ತದೆ"
        "ml" -> "പരിചിതമായ മുഖം കഥ പറയുമ്പോൾ — കുട്ടികളുടെ മുഖം തിളങ്ങും"
        else -> "A familiar face as the storyteller — kids light up"
    }

    fun onboardingAvatarBenefitTrust(): String = when (languageCode) {
        "ta" -> "குழந்தைகளுக்கு வேடிக்கை — பெற்றோருக்கு நம்பிக்கை"
        "hi" -> "बच्चों के लिए मज़ा — माता-पिता के लिए भरोसा"
        "te" -> "పిల్లలకు సరదాగా, మీకు భరోసాగా"
        "kn" -> "ಮಕ್ಕಳಿಗೆ ಆಟವಾಡುವಂತೆ, ನಿಮಗೆ ನೆಮ್ಮದಿ"
        "ml" -> "കുട്ടികൾക്ക് രസകരം, നിങ്ങൾക്ക് ആശ്വാസം"
        else -> "Playful for kids, reassuring for you"
    }

    fun onboardingAvatarBenefitOptional(): String = when (languageCode) {
        "ta" -> "விருப்பமே — தவிர்த்து கேட்டுக்கொள்ளலாம்"
        "hi" -> "पूरी तरह वैकल्पिक — कभी भी छोड़ सकते हैं"
        "te" -> "పూర్తిగా ఐచ్ఛికం — ఎప్పుడైనా దాటవేసి వింటూ ఉండండి"
        "kn" -> "ಸಂಪೂರ್ಣ ಐಚ್ಛಿಕ — ಯಾವಾಗ ಬೇಕಾದರೂ ಬಿಟ್ಟು ಕೇಳುತ್ತಲೇ ಇರಿ"
        "ml" -> "പൂർണ്ണമായും ഐച്ഛികം — എപ്പോൾ വേണമെങ്കിലും ഒഴിവാക്കി കേൾക്കൽ തുടരാം"
        else -> "Totally optional — skip and keep listening anytime"
    }

    /** Short section title above value bullets (step 1–5 onboarding). */
    fun onboardingStripTitle(step: Int): String = when (step) {
        1 -> when (languageCode) {
            "ta" -> "உங்கள் குடும்பத்திற்கு ஏற்றது"
            "hi" -> "आपके परिवार के लिए बना"
            "te" -> "మీ కుటుంబం కోసం తయారైంది"
            "kn" -> "ನಿಮ್ಮ ಕುಟುಂಬಕ್ಕಾಗಿ ರೂಪಿಸಲಾಗಿದೆ"
            "ml" -> "നിങ്ങളുടെ കുടുംബത്തിനായി ഒരുക്കിയത്"
            else -> "Built for your family"
        }
        2 -> when (languageCode) {
            "ta" -> "இந்த சிறு டெமோவில்"
            "hi" -> "इस छोटे डेमो में"
            "te" -> "ఈ చిన్న డెమోలో"
            "kn" -> "ಈ ಪುಟ್ಟ ಡೆಮೊದಲ್ಲಿ"
            "ml" -> "ഈ ചെറിയ ഡെമോയിൽ"
            else -> "In this mini demo"
        }
        3 -> when (languageCode) {
            "ta" -> "ஊடாடும் கதைகள்"
            "hi" -> "इंटरैक्टिव कहानियाँ"
            "te" -> "ఇంటరాక్టివ్ కథలు"
            "kn" -> "ಸಂವಾದಾತ್ಮಕ ಕಥೆಗಳು"
            "ml" -> "ഇന്ററാക്ടീവ് കഥകൾ"
            else -> "Interactive stories"
        }
        4 -> when (languageCode) {
            "ta" -> "குடும்பத்தின் குரல்"
            "hi" -> "परिवार की आवाज़"
            "te" -> "కుటుంబ గొంతును జోడించండి"
            "kn" -> "ಕುಟುಂಬದ ಧ್ವನಿಯನ್ನು ಸೇರಿಸಿ"
            "ml" -> "കുടുംബ ശബ്ദം ചേർക്കാം"
            else -> "Layer in family voice"
        }
        5 -> when (languageCode) {
            "ta" -> "விருப்பமான முகம்"
            "hi" -> "वैकल्पिक चेहरा"
            "te" -> "ఐచ్ఛిక కథకుడి ముఖం"
            "kn" -> "ಐಚ್ಛಿಕ ಕಥೆಗಾರನ ಮುಖ"
            "ml" -> "ഐച്ഛിക കഥാകാര മുഖം"
            else -> "Optional storyteller face"
        }
        else -> when (languageCode) {
            "ta" -> "சிறப்பம்சங்கள்"
            "hi" -> "खास बातें"
            "te" -> "ముఖ్యాంశాలు"
            "kn" -> "ಮುಖ್ಯಾಂಶಗಳು"
            "ml" -> "പ്രത്യേകതകൾ"
            else -> "Highlights"
        }
    }

    fun preparingDemo(): String = when (languageCode) {
        "ta" -> "உதாரணம் தயாரிக்கிறது..."
        "hi" -> "डेमो तैयार हो रहा है..."
        "te" -> "డెమో సిద్ధం అవుతోంది..."
        "kn" -> "ಡೆಮೊ ಸಿದ್ಧವಾಗುತ್ತಿದೆ..."
        "ml" -> "ഡെമോ തയ്യാറാക്കുന്നു..."
        else -> "Preparing demo..."
    }

    fun parent(): String = when (languageCode) {
        "ta" -> "பெற்றோர்"
        "hi" -> "अभिभावक"
        "te" -> "తల్లిదండ్రులు"
        "kn" -> "ಪೋಷಕರು"
        "ml" -> "രക്ഷിതാവ്"
        else -> "Parent"
    }

    fun comingSoon(): String = when (languageCode) {
        "ta" -> "விரைவில்"
        "hi" -> "जल्द आ रहा है"
        "te" -> "త్వరలో వస్తుంది"
        "kn" -> "ಶೀಘ್ರದಲ್ಲೇ ಬರಲಿದೆ"
        "ml" -> "ഉടൻ വരുന്നു"
        else -> "Coming soon"
    }

    fun success(): String = when (languageCode) {
        "ta" -> "வெற்றி!"
        "hi" -> "सफलता!"
        "te" -> "విజయం!"
        "kn" -> "ಯಶಸ್ವಿಯಾಯಿತು!"
        "ml" -> "വിജയം!"
        else -> "Success!"
    }

    fun notPremiumMember(): String = when (languageCode) {
        "ta" -> "நீங்கள் பிரீமியம் உறுப்பினர் அல்ல!"
        "hi" -> "आप प्रीमियम सदस्य नहीं हैं!"
        "te" -> "మీరు ప్రీమియం సభ్యులు కాదు!"
        "kn" -> "ನೀವು ಪ್ರೀಮಿಯಂ ಸದಸ್ಯರಲ್ಲ!"
        "ml" -> "നിങ്ങൾ പ്രീമിയം അംഗമല്ല!"
        else -> "You're not a premium member!"
    }

    fun proceed(): String = when (languageCode) {
        "ta" -> "தொடர்"
        "hi" -> "आगे बढ़ें"
        "te" -> "కొనసాగండి"
        "kn" -> "ಮುಂದುವರಿಯಿರಿ"
        "ml" -> "തുടരുക"
        else -> "Proceed"
    }

    fun option(): String = when (languageCode) {
        "ta" -> "விருப்பம்"
        "hi" -> "विकल्प"
        "te" -> "ఎంపిక"
        "kn" -> "ಆಯ್ಕೆ"
        "ml" -> "ഓപ്ഷൻ"
        else -> "Option"
    }

    fun oneTime(): String = when (languageCode) {
        "ta" -> "ஒரே முறை"
        "hi" -> "एक बार"
        "te" -> "ఒకసారి"
        "kn" -> "ಒಂದು ಬಾರಿ"
        "ml" -> "ഒറ്റത്തവണ"
        else -> "One-time"
    }

    fun unlimitedBedtimeStories(): String = when (languageCode) {
        "ta" -> "வரம்பற்ற வரதட்சணை கதைகள்"
        "hi" -> "असीमित बिस्तर की कहानियाँ"
        "te" -> "అపరిమిత నిద్ర కథలు"
        "kn" -> "ಅನಿಯಮಿತ ಮಲಗುವ ಸಮಯದ ಕಥೆಗಳು"
        "ml" -> "പരിധിയില്ലാത്ത ഉറക്കക്കഥകൾ"
        else -> "Unlimited Bedtime Stories"
    }

    fun createStoriesPromotedBy(): String = when (languageCode) {
        "ta" -> "தனித்துவமான கதைகளை உருவாக்கி டிரினர்பே மூலம் ஊக்குவிக்கப்படுங்கள்"
        "hi" -> "अद्वितीय कहानियाँ बनाएं और त्रिनरपे द्वारा प्रचारित हो जाएं"
        "te" -> "ప్రత్యేకమైన కథలు సృష్టించండి, Trinerpay ద్వారా ప్రమోట్ అవ్వండి"
        "kn" -> "ವಿಶಿಷ್ಟ ಕಥೆಗಳನ್ನು ರಚಿಸಿ ಮತ್ತು Trinerpay ಮೂಲಕ ಪ್ರಚಾರ ಪಡೆಯಿರಿ"
        "ml" -> "പുതുമയുള്ള കഥകൾ ഉണ്ടാക്കൂ, Trinerpay വഴി പ്രൊമോട്ട് ചെയ്യപ്പെടൂ"
        else -> "Create unique stories and get promoted by Trinerpay"
    }

    // Error messages (used by AppMessageNotifier)
    fun sessionExpired(): String = when (languageCode) {
        "ta" -> "அமர்வு முடிந்துவிட்டது. மீண்டும் உள்நுழையுங்கள்."
        "hi" -> "सत्र समाप्त। कृपया फिर लॉगिन करें।"
        "te" -> "సెషన్ గడువు ముగిసింది. దయచేసి మళ్ళీ లాగిన్ అవ్వండి."
        "kn" -> "ಸೆಷನ್ ಮುಗಿದಿದೆ. ದಯವಿಟ್ಟು ಮತ್ತೆ ಲಾಗಿನ್ ಮಾಡಿ."
        "ml" -> "സെഷൻ കാലഹരണപ്പെട്ടു. ദയവായി വീണ്ടും ലോഗിൻ ചെയ്യുക."
        else -> "Session expired. Please log in again."
    }

    fun rateLimitExceeded(): String = when (languageCode) {
        "ta" -> "பல கோரிக்கைகள். சிறிது நேரம் கழித்து முயற்சிக்கவும்."
        "hi" -> "बहुत सारे अनुरोध। कृपया कुछ देर बाद कोशिश करें।"
        "te" -> "చాలా ఎక్కువ అభ్యర్థనలు. దయచేసి కాసేపటి తర్వాత మళ్ళీ ప్రయత్నించండి."
        "kn" -> "ತುಂಬಾ ವಿನಂತಿಗಳು. ದಯವಿಟ್ಟು ಸ್ವಲ್ಪ ಹೊತ್ತಿನ ನಂತರ ಪ್ರಯತ್ನಿಸಿ."
        "ml" -> "അഭ്യർത്ഥനകൾ വളരെ കൂടുതലാണ്. ഒരു നിമിഷം കഴിഞ്ഞ് വീണ്ടും ശ്രമിക്കുക."
        else -> "Too many requests. Please try again in a moment."
    }

    fun noPermission(): String = when (languageCode) {
        "ta" -> "உங்களுக்கு அனுமதி இல்லை."
        "hi" -> "आपको अनुमति नहीं है।"
        "te" -> "దీనికి మీకు అనుమతి లేదు."
        "kn" -> "ಇದಕ್ಕೆ ನಿಮಗೆ ಅನುಮತಿ ಇಲ್ಲ."
        "ml" -> "ഇതിന് നിങ്ങൾക്ക് അനുമതിയില്ല."
        else -> "You don't have permission for this."
    }

    fun notFound(): String = when (languageCode) {
        "ta" -> "கண்டுபிடிக்கப்படவில்லை."
        "hi" -> "नहीं मिला।"
        "te" -> "కనుగొనబడలేదు."
        "kn" -> "ಸಿಗಲಿಲ್ಲ."
        "ml" -> "കണ്ടെത്തിയില്ല."
        else -> "Not found."
    }

    fun serverError(): String = when (languageCode) {
        "ta" -> "சர்வர் பிழை. பிறகு முயற்சிக்கவும்."
        "hi" -> "सर्वर त्रुटि। बाद में कोशिश करें।"
        "te" -> "సర్వర్ లోపం. దయచేసి తర్వాత మళ్ళీ ప్రయత్నించండి."
        "kn" -> "ಸರ್ವರ್ ದೋಷ. ದಯವಿಟ್ಟು ನಂತರ ಪ್ರಯತ್ನಿಸಿ."
        "ml" -> "സെർവർ പിശക്. ദയവായി പിന്നീട് വീണ്ടും ശ്രമിക്കുക."
        else -> "Server error. Please try again later."
    }

    fun requestTimedOut(): String = when (languageCode) {
        "ta" -> "கோரிக்கை நேரம் முடிந்தது. மீண்டும் முயற்சிக்கவும்."
        "hi" -> "अनुरोध का समय समाप्त हो गया। कृपया पुनः प्रयास करें।"
        "te" -> "అభ్యర్థన సమయం ముగిసింది. దయచేసి మళ్ళీ ప్రయత్నించండి."
        "kn" -> "ವಿನಂತಿಯ ಸಮಯ ಮೀರಿದೆ. ದಯವಿಟ್ಟು ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ."
        "ml" -> "അഭ്യർത്ഥനയുടെ സമയം കഴിഞ്ഞു. ദയവായി വീണ്ടും ശ്രമിക്കുക."
        else -> "Request timed out. Please try again."
    }

    fun noInternet(): String = when (languageCode) {
        "ta" -> "இணைய இணைப்பு இல்லை. உங்கள் வலையமைப்பை சரிபார்க்கவும்."
        "hi" -> "इंटरनेट कनेक्शन नहीं। अपना नेटवर्क जांचें।"
        "te" -> "ఇంటర్నెట్ కనెక్షన్ లేదు. మీ నెట్‌వర్క్ చూడండి."
        "kn" -> "ಇಂಟರ್ನೆಟ್ ಸಂಪರ್ಕವಿಲ್ಲ. ನಿಮ್ಮ ನೆಟ್‌ವರ್ಕ್ ಪರಿಶೀಲಿಸಿ."
        "ml" -> "ഇന്റർനെറ്റ് കണക്ഷനില്ല. നിങ്ങളുടെ നെറ്റ്‌വർക്ക് പരിശോധിക്കുക."
        else -> "No internet connection. Check your network."
    }

    /** Same intent as [noInternet]; used by shared API error mapping. */
    fun noInternetConnection(): String = when (languageCode) {
        "ta" -> "இணைய இணைப்பு இல்லை. உங்கள் இணைப்பை சரிபார்க்கவும்."
        "hi" -> "इंटरनेट कनेक्शन नहीं है। कृपया अपना कनेक्शन जांचें।"
        "te" -> "ఇంటర్నెట్ కనెక్షన్ లేదు. దయచేసి మీ కనెక్షన్ చూడండి."
        "kn" -> "ಇಂಟರ್ನೆಟ್ ಸಂಪರ್ಕವಿಲ್ಲ. ದಯವಿಟ್ಟು ನಿಮ್ಮ ಸಂಪರ್ಕ ಪರಿಶೀಲಿಸಿ."
        "ml" -> "ഇന്റർനെറ്റ് കണക്ഷനില്ല. ദയവായി കണക്ഷൻ പരിശോധിക്കുക."
        else -> "No internet connection. Please check your connection."
    }

    fun connectionProblem(): String = when (languageCode) {
        "ta" -> "இணைப்பு சிக்கல். உங்கள் வலையமைப்பை சரிபார்க்கவும்."
        "hi" -> "कनेक्शन समस्या। अपना नेटवर्क जांचें।"
        "te" -> "కనెక్షన్ సమస్య. దయచేసి మీ నెట్‌వర్క్ చూడండి."
        "kn" -> "ಸಂಪರ್ಕದಲ್ಲಿ ತೊಂದರೆ. ದಯವಿಟ್ಟು ನಿಮ್ಮ ನೆಟ್‌ವರ್ಕ್ ಪರಿಶೀಲಿಸಿ."
        "ml" -> "കണക്ഷൻ പ്രശ്നം. ദയവായി നെറ്റ്‌വർക്ക് പരിശോധിക്കുക."
        else -> "Connection problem. Please check your network."
    }

    /** Shown when API/server is unreachable (e.g. connection refused, server down). */
    fun serverUnavailable(): String = when (languageCode) {
        "ta" -> "சர்வர் கிடைக்கவில்லை. பிறகு முயற்சிக்கவும்."
        "hi" -> "सर्वर उपलब्ध नहीं है। बाद में कोशिश करें।"
        "te" -> "సర్వర్ అందుబాటులో లేదు. దయచేసి తర్వాత మళ్ళీ ప్రయత్నించండి."
        "kn" -> "ಸರ್ವರ್ ಲಭ್ಯವಿಲ್ಲ. ದಯವಿಟ್ಟು ನಂತರ ಪ್ರಯತ್ನಿಸಿ."
        "ml" -> "സെർവർ ലഭ്യമല്ല. ദയവായി പിന്നീട് വീണ്ടും ശ്രമിക്കുക."
        else -> "Server is unavailable. Please try again later."
    }

    fun somethingWentWrong(): String = when (languageCode) {
        "ta" -> "ஏதோ தவறியது. மீண்டும் முயற்சிக்கவும்."
        "hi" -> "कुछ गलत हो गया। फिर कोशिश करें।"
        "te" -> "ఏదో పొరపాటు జరిగింది. దయచేసి మళ్ళీ ప్రయత్నించండి."
        "kn" -> "ಏನೋ ತಪ್ಪಾಗಿದೆ. ದಯವಿಟ್ಟು ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ."
        "ml" -> "എന്തോ പിഴച്ചു. ദയവായി വീണ്ടും ശ്രമിക്കുക."
        else -> "Something went wrong. Please try again."
    }

    /** Fallback when moderation rejects content and the API returns no message body. */
    fun storyContentNotAllowed(): String = when (languageCode) {
        "ta" -> "இந்த உள்ளடக்கத்தை உருவாக்க முடியவில்லை. வேறு தீம் அல்லது வார்த்தைகளை முயற்சிக்கவும்."
        "hi" -> "यह सामग्री नहीं बनाई जा सकी। कोई दूसरा विषय या शब्द आज़माएँ।"
        "te" -> "ఆ విషయాన్ని సృష్టించలేకపోయాము. వేరే థీమ్ లేదా పదాలు ప్రయత్నించండి."
        "kn" -> "ಆ ವಿಷಯವನ್ನು ರಚಿಸಲು ನಮಗೆ ಆಗಲಿಲ್ಲ. ಬೇರೆ ವಿಷಯ ಅಥವಾ ಪದಗಳನ್ನು ಪ್ರಯತ್ನಿಸಿ."
        "ml" -> "ആ ഉള്ളടക്കം ഉണ്ടാക്കാൻ കഴിഞ്ഞില്ല. മറ്റൊരു വിഷയമോ വാക്കുകളോ ശ്രമിക്കുക."
        else -> "We couldn’t create that content. Try a different theme or wording."
    }

    /** When the optional structured-output guardrails sidecar is unavailable (HTTP 503). */
    fun storyValidationTemporarilyUnavailable(): String = when (languageCode) {
        "ta" -> "சரிபார்ப்பு சேவை தற்காலிகமாக கிடைக்கவில்லை. சிறிது நேரம் கழித்து முயற்சிக்கவும்."
        "hi" -> "सत्यापन सेवा अस्थायी रूप से उपलब्ध नहीं है। कृपया थोड़ी देर बाद पुनः प्रयास करें।"
        "te" -> "ఆ కథను ప్రస్తుతం ధృవీకరించలేకపోయాము. దయచేసి కాసేపటి తర్వాత మళ్ళీ ప్రయత్నించండి."
        "kn" -> "ಈಗ ಆ ಕಥೆಯನ್ನು ಪರಿಶೀಲಿಸಲು ನಮಗೆ ಆಗಲಿಲ್ಲ. ದಯವಿಟ್ಟು ಸ್ವಲ್ಪ ಹೊತ್ತಿನ ನಂತರ ಪ್ರಯತ್ನಿಸಿ."
        "ml" -> "ആ കഥ ഇപ്പോൾ പരിശോധിക്കാൻ കഴിഞ്ഞില്ല. ഒരു നിമിഷം കഴിഞ്ഞ് വീണ്ടും ശ്രമിക്കുക."
        else -> "We couldn’t verify that story right now. Please try again in a moment."
    }

    /** POST /stories/generate — UNKNOWN_GENERATION_TOPIC. */
    fun storyGenerateUnknownTopic(): String = when (languageCode) {
        "ta" -> "அந்த தலைப்பு தற்போது கிடைக்கவில்லை. வேறு தலைப்பைத் தேர்ந்தெடுக்கவும் அல்லது ஒரு தீமை உள்ளிடவும்."
        "hi" -> "वह विषय अभी उपलब्ध नहीं है। दूसरा विषय चुनें या अपना विषय लिखें।"
        "te" -> "ఆ ఎంపిక చేసిన అంశం అందుబాటులో లేదు. వేరే అంశం ఎంచుకోండి లేదా థీమ్ నమోదు చేయండి."
        "kn" -> "ಆ ಆಯ್ದ ವಿಷಯ ಲಭ್ಯವಿಲ್ಲ. ಬೇರೆ ವಿಷಯ ಆಯ್ಕೆಮಾಡಿ ಅಥವಾ ನಿಮ್ಮದೇ ವಿಷಯ ನಮೂದಿಸಿ."
        "ml" -> "ആ വിഷയം ലഭ്യമല്ല. മറ്റൊരു വിഷയം തിരഞ്ഞെടുക്കുക അല്ലെങ്കിൽ ഒരു വിഷയം നൽകുക."
        else -> "That curated topic isn’t available. Pick another topic or enter a theme."
    }

    /** POST /stories/generate — THEME_OR_TOPIC_REQUIRED. */
    fun storyGenerateThemeOrTopicRequired(): String = when (languageCode) {
        "ta" -> "ஒரு தலைப்பைத் தேர்ந்தெடுக்கவும் அல்லது தீமை உள்ளிடவும்."
        "hi" -> "कोई विषय चुनें या विषय दर्ज करें।"
        "te" -> "ఎంపిక చేసిన అంశాన్ని ఎంచుకోండి లేదా థీమ్ నమోదు చేయండి."
        "kn" -> "ಆಯ್ದ ವಿಷಯವನ್ನು ಆರಿಸಿ ಅಥವಾ ನಿಮ್ಮದೇ ವಿಷಯ ನಮೂದಿಸಿ."
        "ml" -> "തിരഞ്ഞെടുത്ത വിഷയങ്ങളിൽ ഒന്ന് എടുക്കുക അല്ലെങ്കിൽ ഒരു വിഷയം നൽകുക."
        else -> "Choose a curated topic or enter a theme."
    }

    /** POST /stories/generate — GENERATION_LANGUAGE_NOT_SUPPORTED. */
    fun storyGenerateTamilOnly(): String = when (languageCode) {
        "ta" -> "தற்போது கதை உருவாக்கம் தமிழில் மட்டுமே."
        "hi" -> "अभी कहानी जनरेशन केवल तमिल में उपलब्ध है।"
        "te" -> "కథ సృష్టి ప్రస్తుతానికి తమిళంలో మాత్రమే అందుబాటులో ఉంది."
        "kn" -> "ಸದ್ಯಕ್ಕೆ ಕಥೆ ರಚನೆ ತಮಿಳಿನಲ್ಲಿ ಮಾತ್ರ ಲಭ್ಯವಿದೆ."
        "ml" -> "കഥ ഉണ്ടാക്കൽ ഇപ്പോൾ തമിഴിൽ മാത്രമേ ലഭ്യമുള്ളൂ."
        else -> "Story generation is available in Tamil only for now."
    }

    fun noMoralAvailable(): String = when (languageCode) {
        "ta" -> "நீதி கிடைக்கவில்லை."
        "hi" -> "सबक उपलब्ध नहीं।"
        "te" -> "నీతి అందుబాటులో లేదు."
        "kn" -> "ನೀತಿ ಲಭ್ಯವಿಲ್ಲ."
        "ml" -> "ഗുണപാഠം ലഭ്യമല്ല."
        else -> "No moral available."
    }

    fun moralDialogIntro(): String = when (languageCode) {
        "ta" -> "இந்த கதையின் நீதி:"
        "hi" -> "इस कहानी का सबक:"
        "te" -> "ఈ కథ నేర్పేది ఇదే:"
        "kn" -> "ಈ ಕಥೆ ಕಲಿಸುವುದು ಇದು:"
        "ml" -> "ഈ കഥ പഠിപ്പിക്കുന്നത് ഇതാണ്:"
        else -> "Here’s what this story teaches:"
    }

    fun talkAboutIt(): String = when (languageCode) {
        "ta" -> "இதைப் பற்றி பேசுங்கள்"
        "hi" -> "इस बारे में बात करें"
        "te" -> "దీని గురించి మాట్లాడుకుందాం"
        "kn" -> "ಇದರ ಬಗ್ಗೆ ಮಾತನಾಡಿ"
        "ml" -> "ഇതിനെക്കുറിച്ച് സംസാരിക്കാം"
        else -> "Talk about it"
    }

    fun discussionPromptWhatLearned(): String = when (languageCode) {
        "ta" -> "இந்த கதையிலிருந்து நீங்கள் என்ன கற்றுக்கொண்டீர்கள்?"
        "hi" -> "इस कहानी से आपने क्या सीखा?"
        "te" -> "ఈ కథ నుండి నువ్వు ఏం నేర్చుకున్నావు?"
        "kn" -> "ಈ ಕಥೆಯಿಂದ ನೀನು ಏನು ಕಲಿತೆ?"
        "ml" -> "ഈ കഥയിൽ നിന്ന് നീ എന്ത് പഠിച്ചു?"
        else -> "What did you learn from this story?"
    }

    fun discussionPromptFavoritePart(): String = when (languageCode) {
        "ta" -> "உங்களுக்கு பிடித்த பகுதி எது?"
        "hi" -> "आपको सबसे अच्छा कौन सा हिस्सा लगा?"
        "te" -> "నీకు ఏ భాగం బాగా నచ్చింది?"
        "kn" -> "ನಿನಗೆ ಯಾವ ಭಾಗ ತುಂಬಾ ಇಷ್ಟವಾಯಿತು?"
        "ml" -> "നിനക്ക് ഏറ്റവും ഇഷ്ടപ്പെട്ട ഭാഗം ഏതാണ്?"
        else -> "What was your favorite part?"
    }

    fun voiceRecordingComingSoonIos(): String = when (languageCode) {
        "ta" -> "iOS-இல் குரல் பதிவு விரைவில் வரும். இதுவரை அட்ராய்டில் உங்கள் குரலைப் பதிவு செய்யுங்கள்."
        "hi" -> "iOS पर वॉयस रिकॉर्डिंग जल्द आ रही है। तब तक Android पर अपनी आवाज़ रिकॉर्ड करें।"
        "te" -> "iOS లో వాయిస్ రికార్డింగ్ త్వరలో వస్తుంది. అప్పటివరకు మీ గొంతు రికార్డ్ చేయడానికి Android పరికరం వాడండి."
        "kn" -> "iOS ನಲ್ಲಿ ಧ್ವನಿ ರೆಕಾರ್ಡಿಂಗ್ ಶೀಘ್ರದಲ್ಲೇ ಬರಲಿದೆ. ಅಲ್ಲಿಯವರೆಗೆ ನಿಮ್ಮ ಧ್ವನಿ ರೆಕಾರ್ಡ್ ಮಾಡಲು Android ಸಾಧನ ಬಳಸಿ."
        "ml" -> "iOS-ൽ ശബ്ദ റെക്കോർഡിംഗ് ഉടൻ വരുന്നു. അതുവരെ ശബ്ദം റെക്കോർഡ് ചെയ്യാൻ ഒരു Android ഉപകരണം ഉപയോഗിക്കുക."
        else -> "Voice recording is coming soon on iOS. Use an Android device to record your voice until then."
    }

    fun selectChild(): String = when (languageCode) {
        "ta" -> "குழந்தையைத் தேர்ந்தெடு"
        "hi" -> "बच्चा चुनें"
        "te" -> "పిల్లను ఎంచుకోండి"
        "kn" -> "ಮಗುವನ್ನು ಆಯ್ಕೆಮಾಡಿ"
        "ml" -> "കുട്ടിയെ തിരഞ്ഞെടുക്കുക"
        else -> "Select child"
    }

    fun selected(): String = when (languageCode) {
        "ta" -> "தேர்ந்தெடுக்கப்பட்டது"
        "hi" -> "चयनित"
        "te" -> "ఎంచుకున్నది"
        "kn" -> "ಆಯ್ಕೆಮಾಡಲಾಗಿದೆ"
        "ml" -> "തിരഞ്ഞെടുത്തു"
        else -> "Selected"
    }

    fun select(): String = when (languageCode) {
        "ta" -> "தேர்ந்தெடு"
        "hi" -> "चुनें"
        "te" -> "ఎంచుకోండి"
        "kn" -> "ಆಯ್ಕೆಮಾಡಿ"
        "ml" -> "തിരഞ്ഞെടുക്കുക"
        else -> "Select"
    }

    fun included(): String = when (languageCode) {
        "ta" -> "சேர்க்கப்பட்டது"
        "hi" -> "शामिल"
        "te" -> "చేర్చబడింది"
        "kn" -> "ಸೇರಿದೆ"
        "ml" -> "ഉൾപ്പെടുന്നു"
        else -> "Included"
    }

    fun chooseYourPlan(): String = when (languageCode) {
        "ta" -> "உங்கள் திட்டத்தைத் தேர்ந்தெடு"
        "hi" -> "अपनी योजना चुनें"
        "te" -> "మీ ప్లాన్ ఎంచుకోండి"
        "kn" -> "ನಿಮ್ಮ ಯೋಜನೆ ಆಯ್ಕೆಮಾಡಿ"
        "ml" -> "നിങ്ങളുടെ പ്ലാൻ തിരഞ്ഞെടുക്കുക"
        else -> "Choose your plan"
    }

    fun codeSentTo(email: String): String = when (languageCode) {
        "ta" -> "குறியீடு அனுப்பப்பட்டது: $email"
        "hi" -> "कोड भेजा गया: $email"
        "te" -> "$email కి కోడ్ పంపబడింది"
        "kn" -> "$email ಗೆ ಕೋಡ್ ಕಳುಹಿಸಲಾಗಿದೆ"
        "ml" -> "$email-ലേക്ക് കോഡ് അയച്ചു"
        else -> "Code sent to $email"
    }

    fun enterPhoneNumber(): String = when (languageCode) {
        "ta" -> "மொபைல் எண் உள்ளிடவும்"
        "hi" -> "फ़ोन नंबर दर्ज करें"
        "te" -> "ఫోన్ నంబర్ నమోదు చేయండి"
        "kn" -> "ಫೋನ್ ಸಂಖ್ಯೆ ನಮೂದಿಸಿ"
        "ml" -> "ഫോൺ നമ്പർ നൽകുക"
        else -> "Enter phone number"
    }

    fun myRecordings(): String = when (languageCode) {
        "ta" -> "என் பதிவுகள்"
        "hi" -> "मेरी रिकॉर्डिंग"
        "te" -> "నా రికార్డింగ్‌లు"
        "kn" -> "ನನ್ನ ರೆಕಾರ್ಡಿಂಗ್‌ಗಳು"
        "ml" -> "എന്റെ റെക്കോർഡിംഗുകൾ"
        else -> "My recordings"
    }

    fun noRecordingsYet(): String = when (languageCode) {
        "ta" -> "இன்னும் பதிவுகள் இல்லை"
        "hi" -> "अभी तक कोई रिकॉर्डिंग नहीं"
        "te" -> "ఇంకా రికార్డింగ్‌లు లేవు"
        "kn" -> "ಇನ್ನೂ ರೆಕಾರ್ಡಿಂಗ್‌ಗಳಿಲ್ಲ"
        "ml" -> "ഇതുവരെ റെക്കോർഡിംഗുകളില്ല"
        else -> "No recordings yet"
    }

    fun tapMicToRecordFirst(): String = when (languageCode) {
        "ta" -> "உங்கள் குரலைப் பதிவு செய்ய மைக்கைத் தட்டுங்கள்"
        "hi" -> "अपनी आवाज़ रिकॉर्ड करने के लिए माइक पर टैप करें"
        "te" -> "మీ గొంతు రికార్డ్ చేయడానికి మైక్ నొక్కండి"
        "kn" -> "ನಿಮ್ಮ ಧ್ವನಿ ರೆಕಾರ್ಡ್ ಮಾಡಲು ಮೈಕ್ ಟ್ಯಾಪ್ ಮಾಡಿ"
        "ml" -> "ശബ്ദം റെക്കോർഡ് ചെയ്യാൻ മൈക്ക് തൊടൂ"
        else -> "Tap the mic to record your voice"
    }

    fun previewRecording(): String = when (languageCode) {
        "ta" -> "உங்கள் பதிவைக் கேளுங்கள்"
        "hi" -> "अपनी रिकॉर्डिंग सुनें"
        "te" -> "మీ రికార్డింగ్‌ను ప్రివ్యూ చేయండి"
        "kn" -> "ನಿಮ್ಮ ರೆಕಾರ್ಡಿಂಗ್ ಕೇಳಿ ನೋಡಿ"
        "ml" -> "നിങ്ങളുടെ റെക്കോർഡിംഗ് കേട്ടുനോക്കൂ"
        else -> "Preview your recording"
    }

    fun recordAgain(): String = when (languageCode) {
        "ta" -> "மீண்டும் பதிவு செய்"
        "hi" -> "फिर से रिकॉर्ड करें"
        "te" -> "మళ్ళీ రికార్డ్ చేయండి"
        "kn" -> "ಮತ್ತೆ ರೆಕಾರ್ಡ್ ಮಾಡಿ"
        "ml" -> "വീണ്ടും റെക്കോർഡ് ചെയ്യുക"
        else -> "Record again"
    }

    fun micPermissionRequired(): String = when (languageCode) {
        "ta" -> "உங்கள் குரலைப் பதிவு செய்ய மைக்ரோஃபோன் அனுமதி தேவை."
        "hi" -> "अपनी आवाज़ रिकॉर्ड करने के लिए माइक्रोफ़ोन की अनुमति चाहिए।"
        "te" -> "మీ గొంతు రికార్డ్ చేయడానికి మైక్రోఫోన్ అనుమతి అవసరం."
        "kn" -> "ನಿಮ್ಮ ಧ್ವನಿ ರೆಕಾರ್ಡ್ ಮಾಡಲು ಮೈಕ್ರೋಫೋನ್ ಅನುಮತಿ ಬೇಕು."
        "ml" -> "ശബ്ദം റെക്കോർഡ് ചെയ്യാൻ മൈക്രോഫോൺ അനുമതി ആവശ്യമാണ്."
        else -> "Microphone access is needed to record your voice."
    }

    fun micPermissionSettingsHint(): String = when (languageCode) {
        "ta" -> "மைக்ரோஃபோன் அனுமதி முடக்கப்பட்டுள்ளது. அமைப்புகள் → ஆப்ஸ் → Tamixa → அனுமதிகள் → மைக்ரோஃபோன் → அனுமதி என்பதில் இயக்கவும்."
        "hi" -> "माइक्रोफ़ोन की अनुमति बंद है। सेटिंग्स → ऐप्स → Tamixa → अनुमतियां → माइक्रोफ़ोन → अनुमति दें में इसे चालू करें।"
        "te" -> "మైక్రోఫోన్ అనుమతి ఆఫ్‌లో ఉంది. సెట్టింగ్‌లు → యాప్‌లు → Tamixa → అనుమతులు → మైక్రోఫోన్ → అనుమతించు లో దాన్ని ఆన్ చేయండి."
        "kn" -> "ಮೈಕ್ರೋಫೋನ್ ಅನುಮತಿ ಆಫ್ ಆಗಿದೆ. Settings → Apps → Tamixa → Permissions → Microphone → Allow ನಲ್ಲಿ ಅದನ್ನು ಆನ್ ಮಾಡಿ."
        "ml" -> "മൈക്രോഫോൺ അനുമതി ഓഫാണ്. Settings → Apps → Tamixa → Permissions → Microphone → Allow എന്നതിൽ ഓണാക്കുക."
        else -> "Microphone access is turned off. Enable it in Settings → Apps → Tamixa → Permissions → Microphone → Allow."
    }

    fun openSettings(): String = when (languageCode) {
        "ta" -> "அமைப்புகளைத் திற"
        "hi" -> "सेटिंग्स खोलें"
        "te" -> "సెట్టింగ్‌లు తెరవండి"
        "kn" -> "ಸೆಟ್ಟಿಂಗ್ಸ್ ತೆರೆಯಿರಿ"
        "ml" -> "ക്രമീകരണങ്ങൾ തുറക്കുക"
        else -> "Open settings"
    }

    fun recordingStartFailed(): String = when (languageCode) {
        "ta" -> "பதிவைத் தொடங்க முடியவில்லை. மைக்ரோஃபோனைச் சரிபார்த்து மீண்டும் முயலவும்."
        "hi" -> "रिकॉर्डिंग शुरू नहीं हो सकी। माइक्रोफ़ोन जांचें और फिर से कोशिश करें।"
        "te" -> "రికార్డింగ్ మొదలుపెట్టలేకపోయాము. మైక్రోఫోన్ చూసి మళ్ళీ ప్రయత్నించండి."
        "kn" -> "ರೆಕಾರ್ಡಿಂಗ್ ಆರಂಭಿಸಲು ಆಗಲಿಲ್ಲ. ಮೈಕ್ರೋಫೋನ್ ಪರಿಶೀಲಿಸಿ ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ."
        "ml" -> "റെക്കോർഡിംഗ് തുടങ്ങാൻ കഴിഞ്ഞില്ല. മൈക്രോഫോൺ പരിശോധിച്ച് വീണ്ടും ശ്രമിക്കുക."
        else -> "Couldn't start recording. Check the microphone and try again."
    }

    fun recordingSeconds(seconds: Int): String = when (languageCode) {
        "ta" -> "பதிவு செய்கிறது… ${seconds} வி"
        "hi" -> "रिकॉर्ड हो रहा है… ${seconds} से"
        "te" -> "రికార్డ్ అవుతోంది… ${seconds}సె"
        "kn" -> "ರೆಕಾರ್ಡ್ ಆಗುತ್ತಿದೆ… ${seconds}ಸೆ"
        "ml" -> "റെക്കോർഡ് ചെയ്യുന്നു… ${seconds}s"
        else -> "Recording… ${seconds}s"
    }

    /** Voice-clone recording: elapsed time while still short of the minimum length. */
    fun recordingKeepGoing(seconds: Int, minimumSeconds: Int): String = when (languageCode) {
        "ta" -> "பதிவு செய்கிறது… ${seconds} / ${minimumSeconds} வி — தொடர்ந்து பேசுங்கள்"
        "hi" -> "रिकॉर्ड हो रहा है… ${seconds} / ${minimumSeconds} से — बोलते रहें"
        "te" -> "రికార్డ్ అవుతోంది… ${seconds} / ${minimumSeconds}సె — మాట్లాడుతూ ఉండండి"
        "kn" -> "ರೆಕಾರ್ಡ್ ಆಗುತ್ತಿದೆ… ${seconds} / ${minimumSeconds}ಸೆ — ಮಾತನಾಡುತ್ತಲೇ ಇರಿ"
        "ml" -> "റെക്കോർഡ് ചെയ്യുന്നു… ${seconds} / ${minimumSeconds}s — സംസാരിച്ചുകൊണ്ടിരിക്കൂ"
        else -> "Recording… ${seconds} / ${minimumSeconds}s — keep talking"
    }

    /** Voice-clone recording: elapsed time once the minimum length is reached. */
    fun recordingLongEnough(seconds: Int): String = when (languageCode) {
        "ta" -> "பதிவு செய்கிறது… ${seconds} வி — போதுமானது, எப்போது வேண்டுமானாலும் நிறுத்தலாம்"
        "hi" -> "रिकॉर्ड हो रहा है… ${seconds} से — काफ़ी है, अब कभी भी रोक सकते हैं"
        "te" -> "రికార్డ్ అవుతోంది… ${seconds}సె — సరిపడా అయింది, ఎప్పుడైనా ఆపవచ్చు"
        "kn" -> "ರೆಕಾರ್ಡ್ ಆಗುತ್ತಿದೆ… ${seconds}ಸೆ — ಸಾಕಷ್ಟು ಆಯಿತು, ಯಾವಾಗ ಬೇಕಾದರೂ ನಿಲ್ಲಿಸಿ"
        "ml" -> "റെക്കോർഡ് ചെയ്യുന്നു… ${seconds}s — ആവശ്യത്തിനായി, എപ്പോൾ വേണമെങ്കിലും നിർത്താം"
        else -> "Recording… ${seconds}s — long enough, stop any time"
    }

    /** Voice-clone recording stopped before the minimum length; it can't be saved. */
    fun voiceCloneTips(): String = when (languageCode) {
        "ta" -> "சிறந்த குரலுக்கு: அமைதியான அறையில், போனை வாயிலிருந்து சுமார் 20 செ.மீ. தூரத்தில் வைத்து, கீழே உள்ள கதையை குழந்தைக்குப் படிப்பது போல மெதுவாகப் படியுங்கள்."
        "hi" -> "सबसे अच्छी आवाज़ के लिए: शांत कमरे में, फ़ोन को मुँह से लगभग 20 सेमी दूर रखकर, नीचे दी गई कहानी ऐसे धीरे-धीरे पढ़ें जैसे बच्चे को सुना रहे हों।"
        "ml" -> "മികച്ച ശബ്ദത്തിന്: ശാന്തമായ മുറിയിൽ, ഫോൺ വായിൽ നിന്ന് ഏകദേശം 20 സെ.മീ. അകലെ പിടിച്ച്, താഴെയുള്ള കഥ കുട്ടിക്ക് വായിച്ചുകൊടുക്കുന്നതുപോലെ പതുക്കെ വായിക്കുക."
        "te" -> "మంచి వాయిస్ కోసం: నిశ్శబ్దమైన గదిలో, ఫోన్‌ను నోటి నుండి సుమారు 20 సెం.మీ. దూరంలో ఉంచి, కింద ఉన్న కథను పిల్లలకు చదివి వినిపిస్తున్నట్లుగా నెమ్మదిగా చదవండి."
        "kn" -> "ಉತ್ತಮ ಧ್ವನಿಗಾಗಿ: ಶಾಂತ ಕೋಣೆಯಲ್ಲಿ, ಫೋನನ್ನು ಬಾಯಿಂದ ಸುಮಾರು 20 ಸೆಂ.ಮೀ. ದೂರದಲ್ಲಿ ಹಿಡಿದು, ಕೆಳಗಿನ ಕಥೆಯನ್ನು ಮಗುವಿಗೆ ಓದಿ ಹೇಳುವಂತೆ ನಿಧಾನವಾಗಿ ಓದಿ."
        else -> "For the best voice: find a quiet room, hold the phone about 20 cm from your mouth, and read the story below slowly, as if to your child."
    }

    /**
     * Passage read aloud when recording the voice for cloning (~60–75 s at a bedtime pace). A story read in the app
     * language gives the clone the voice and style it will narrate in; varied sentences, questions and dialogue
     * give it more of the parent's expression than casual talk.
     */
    fun voiceCloneReadingScript(): String = when (languageCode) {
        "ta" -> "ஒரு காலத்தில், மலைகளுக்கு அருகில் இருந்த ஒரு சின்ன கிராமத்தில், மீரா என்ற ஆர்வமுள்ள சிறுமி வாழ்ந்து வந்தாள். ஒவ்வொரு மாலையும், அவள் ஜன்னல் அருகே அமர்ந்து, வானம் ஆரஞ்சு, இளஞ்சிவப்பு, பிறகு அடர் நீலமாக மாறுவதைப் பார்ப்பாள். “பாட்டி, காலையில் நட்சத்திரங்கள் எங்கே போகின்றன?” என்று கேட்டாள். பாட்டி புன்னகையுடன், “அவை எங்கும் போவதில்லை, கண்ணே. பிரகாசமான சூரிய ஒளிக்குப் பின்னால் ஓய்வெடுக்கின்றன” என்றார். அன்று இரவு, மீரா ஒரு ஆசை வைத்தாள் — ஒரே ஒரு முறையாவது நட்சத்திரங்களைப் பார்க்கப் போக வேண்டும் என்று. திடீரென்று, மெல்லிய காற்று திரைச்சீலையை அசைத்தது. ஒளிரும் ஒரு சின்னப் பறவை ஜன்னலில் வந்து அமர்ந்தது. “என்னுடன் வா,” என்று அது மெதுவாகச் சொன்னது. இருவரும் தூங்கும் வீடுகள், அமைதியான ஆறுகள், உயரமான தென்னை மரங்கள் மீது பறந்தனர். நட்சத்திரங்கள் மின்னிச் சிரித்தன, நிலா கை அசைத்து வணக்கம் சொன்னது. மீரா கண் விழித்தபோது, தன் கதகதப்பான படுக்கையில் இருந்தாள். அது கனவா? இருக்கலாம். ஆனால் அவள் கையில், ஒரு சின்ன, மின்னும் இறகு இருந்தது. இனிய இரவு, நன்றாகத் தூங்கு, நட்சத்திரங்களைக் கனவு காண்."
        "hi" -> "एक समय की बात है, पहाड़ों के पास एक छोटे से गाँव में मीरा नाम की एक जिज्ञासु लड़की रहती थी। हर शाम वह खिड़की के पास बैठकर आसमान को नारंगी, गुलाबी और फिर गहरा नीला होते देखती थी। “दादी, सुबह तारे कहाँ चले जाते हैं?” उसने पूछा। दादी मुस्कुराईं और बोलीं, “वे कहीं नहीं जाते, बेटा। वे बस सूरज की तेज़ रोशनी के पीछे आराम करते हैं।” उस रात मीरा ने एक इच्छा माँगी — बस एक बार तारों से मिलने की। अचानक, हल्की हवा ने पर्दे हिलाए, और एक छोटी-सी चमकती चिड़िया खिड़की पर आ बैठी। “मेरे साथ चलो,” उसने धीरे से कहा। दोनों सोते हुए घरों, शांत नदियों और ऊँचे नारियल के पेड़ों के ऊपर उड़ चले। तारे चमके और हँसे, और चाँद ने हाथ हिलाकर नमस्ते कहा। जब मीरा की आँख खुली, वह अपने गरम बिस्तर में थी। क्या वह सपना था? शायद। लेकिन उसकी हथेली में एक छोटा-सा, चमकता हुआ पंख था। शुभ रात्रि, आराम से सो जाओ, और तारों के सपने देखो।"
        "ml" -> "പണ്ട് പണ്ട്, മലകൾക്കരികിലെ ഒരു ചെറിയ ഗ്രാമത്തിൽ മീര എന്ന് പേരുള്ള ഒരു കൗതുകക്കാരിയായ പെൺകുട്ടി താമസിച്ചിരുന്നു. എല്ലാ വൈകുന്നേരവും അവൾ ജനലരികിലിരുന്ന് ആകാശം ഓറഞ്ചും പിങ്കും പിന്നെ കടും നീലയും ആകുന്നത് നോക്കിയിരിക്കും. “മുത്തശ്ശീ, രാവിലെ നക്ഷത്രങ്ങൾ എവിടെ പോകുന്നു?” അവൾ ചോദിച്ചു. മുത്തശ്ശി ചിരിച്ചുകൊണ്ട് പറഞ്ഞു, “അവ എങ്ങും പോകുന്നില്ല മോളേ. തിളക്കമുള്ള സൂര്യപ്രകാശത്തിന് പിന്നിൽ വിശ്രമിക്കുകയാണ്.” അന്ന് രാത്രി മീര ഒരു ആഗ്രഹം പറഞ്ഞു — ഒരിക്കലെങ്കിലും നക്ഷത്രങ്ങളെ കാണാൻ പോകണം. പെട്ടെന്ന്, ഒരു ഇളംകാറ്റ് കർട്ടനുകൾ ഇളക്കി, തിളങ്ങുന്ന ഒരു കുഞ്ഞുപക്ഷി ജനലിൽ വന്നിരുന്നു. “എന്റെ കൂടെ വരൂ,” അത് പതിയെ പറഞ്ഞു. ഉറങ്ങുന്ന വീടുകൾക്കും ശാന്തമായ പുഴകൾക്കും ഉയരമുള്ള തെങ്ങുകൾക്കും മുകളിലൂടെ അവർ പറന്നു. നക്ഷത്രങ്ങൾ മിന്നി ചിരിച്ചു, ചന്ദ്രൻ കൈവീശി ഹലോ പറഞ്ഞു. മീര ഉണർന്നപ്പോൾ, അവൾ തന്റെ ചൂടുള്ള കിടക്കയിലായിരുന്നു. അതൊരു സ്വപ്നമായിരുന്നോ? ആയിരിക്കാം. പക്ഷേ അവളുടെ കയ്യിൽ ഒരു ചെറിയ, തിളങ്ങുന്ന തൂവൽ ഉണ്ടായിരുന്നു. ശുഭരാത്രി, സുഖമായി ഉറങ്ങൂ, നക്ഷത്രങ്ങളെ സ്വപ്നം കാണൂ."
        "te" -> "అనగనగా, కొండల దగ్గర ఒక చిన్న గ్రామంలో మీరా అనే ఆసక్తిగల అమ్మాయి ఉండేది. ప్రతి సాయంత్రం ఆమె కిటికీ దగ్గర కూర్చుని, ఆకాశం నారింజ, గులాబీ, తర్వాత ముదురు నీలంగా మారడం చూసేది. “అమ్మమ్మా, ఉదయం నక్షత్రాలు ఎక్కడికి వెళ్తాయి?” అని అడిగింది. అమ్మమ్మ నవ్వుతూ, “అవి ఎక్కడికీ వెళ్ళవు తల్లీ. ప్రకాశవంతమైన సూర్యకాంతి వెనుక విశ్రాంతి తీసుకుంటాయి” అంది. ఆ రాత్రి మీరా ఒక కోరిక కోరుకుంది — ఒక్కసారైనా నక్షత్రాలను చూడటానికి వెళ్ళాలని. అకస్మాత్తుగా, చల్లని గాలి తెరలను కదిలించింది, మెరిసే ఒక చిన్న పక్షి కిటికీ మీద వచ్చి వాలింది. “నాతో రా,” అని అది మెల్లగా చెప్పింది. ఇద్దరూ నిద్రపోతున్న ఇళ్ళు, ప్రశాంతమైన నదులు, ఎత్తైన కొబ్బరి చెట్ల మీదుగా ఎగిరారు. నక్షత్రాలు మెరిసి నవ్వాయి, చందమామ చేయి ఊపి హలో చెప్పాడు. మీరా మేల్కొన్నప్పుడు, తన వెచ్చని పడకలో ఉంది. అది కలా? కావచ్చు. కానీ ఆమె చేతిలో ఒక చిన్న, మెరిసే ఈక ఉంది. శుభరాత్రి, హాయిగా నిద్రపో, నక్షత్రాల కలలు కను."
        "kn" -> "ಒಂದಾನೊಂದು ಕಾಲದಲ್ಲಿ, ಬೆಟ್ಟಗಳ ಬಳಿಯ ಒಂದು ಪುಟ್ಟ ಹಳ್ಳಿಯಲ್ಲಿ ಮೀರಾ ಎಂಬ ಕುತೂಹಲದ ಹುಡುಗಿ ವಾಸಿಸುತ್ತಿದ್ದಳು. ಪ್ರತಿ ಸಂಜೆ ಅವಳು ಕಿಟಕಿಯ ಬಳಿ ಕುಳಿತು, ಆಕಾಶ ಕಿತ್ತಳೆ, ಗುಲಾಬಿ, ನಂತರ ಗಾಢ ನೀಲಿಯಾಗುವುದನ್ನು ನೋಡುತ್ತಿದ್ದಳು. “ಅಜ್ಜಿ, ಬೆಳಿಗ್ಗೆ ನಕ್ಷತ್ರಗಳು ಎಲ್ಲಿಗೆ ಹೋಗುತ್ತವೆ?” ಎಂದು ಕೇಳಿದಳು. ಅಜ್ಜಿ ನಗುತ್ತಾ, “ಅವು ಎಲ್ಲಿಗೂ ಹೋಗುವುದಿಲ್ಲ ಮಗು. ಪ್ರಕಾಶಮಾನವಾದ ಸೂರ್ಯನ ಬೆಳಕಿನ ಹಿಂದೆ ವಿಶ್ರಾಂತಿ ಪಡೆಯುತ್ತವೆ” ಎಂದರು. ಆ ರಾತ್ರಿ ಮೀರಾ ಒಂದು ಆಸೆ ಪಟ್ಟಳು — ಒಮ್ಮೆಯಾದರೂ ನಕ್ಷತ್ರಗಳನ್ನು ನೋಡಲು ಹೋಗಬೇಕು ಎಂದು. ಇದ್ದಕ್ಕಿದ್ದಂತೆ, ಮೆಲುಗಾಳಿ ಪರದೆಗಳನ್ನು ಅಲುಗಾಡಿಸಿತು, ಹೊಳೆಯುವ ಒಂದು ಪುಟ್ಟ ಹಕ್ಕಿ ಕಿಟಕಿಯ ಮೇಲೆ ಬಂದು ಕುಳಿತಿತು. “ನನ್ನ ಜೊತೆ ಬಾ,” ಎಂದು ಅದು ಮೆಲ್ಲಗೆ ಹೇಳಿತು. ಇಬ್ಬರೂ ಮಲಗಿರುವ ಮನೆಗಳು, ಶಾಂತವಾದ ನದಿಗಳು, ಎತ್ತರದ ತೆಂಗಿನ ಮರಗಳ ಮೇಲೆ ಹಾರಿದರು. ನಕ್ಷತ್ರಗಳು ಮಿನುಗಿ ನಕ್ಕವು, ಚಂದ್ರ ಕೈ ಬೀಸಿ ನಮಸ್ಕಾರ ಹೇಳಿದ. ಮೀರಾ ಎಚ್ಚರವಾದಾಗ, ತನ್ನ ಬೆಚ್ಚಗಿನ ಹಾಸಿಗೆಯಲ್ಲಿದ್ದಳು. ಅದು ಕನಸೇ? ಇರಬಹುದು. ಆದರೆ ಅವಳ ಕೈಯಲ್ಲಿ ಒಂದು ಪುಟ್ಟ, ಹೊಳೆಯುವ ಗರಿ ಇತ್ತು. ಶುಭ ರಾತ್ರಿ, ಚೆನ್ನಾಗಿ ನಿದ್ದೆ ಮಾಡು, ನಕ್ಷತ್ರಗಳ ಕನಸು ಕಾಣು."
        else -> "Once upon a time, in a little village by the hills, there lived a curious girl named Meera. Every evening, she sat by the window and watched the sky turn orange, pink, and finally deep blue. “Grandma, where do the stars go in the morning?” she asked. Grandma smiled and said, “They never leave, my dear. They are simply resting behind the bright sunlight.” That night, Meera made a wish — to visit the stars, just once. Suddenly, a soft wind lifted the curtains, and a tiny glowing bird landed on the windowsill. “Come with me,” it whispered. Together they flew over sleeping houses, quiet rivers, and tall coconut trees. The stars sparkled and laughed, and the moon waved hello. When Meera woke up, she was back in her warm bed. Was it a dream? Maybe. But in her hand, she found a small, shining feather. Good night, sleep tight, and dream of the stars."
    }

    fun recordingStoppedAtLimit(maximumSeconds: Int): String = when (languageCode) {
        "ta" -> "அதிகபட்ச நேரம் (${maximumSeconds / 60} நிமிடங்கள்) முடிந்ததால் பதிவு நிறுத்தப்பட்டது."
        "hi" -> "अधिकतम समय (${maximumSeconds / 60} मिनट) पूरा होने पर रिकॉर्डिंग रोक दी गई।"
        "te" -> "${maximumSeconds / 60}-నిమిషాల పరిమితి వద్ద రికార్డింగ్ ఆగిపోయింది."
        "kn" -> "${maximumSeconds / 60} ನಿಮಿಷದ ಮಿತಿಯಲ್ಲಿ ರೆಕಾರ್ಡಿಂಗ್ ನಿಂತಿತು."
        "ml" -> "${maximumSeconds / 60} മിനിറ്റ് പരിധിയിൽ റെക്കോർഡിംഗ് നിർത്തി."
        else -> "Recording stopped at the ${maximumSeconds / 60}-minute limit."
    }

    fun recordingTooShort(minimumSeconds: Int): String = when (languageCode) {
        "ta" -> "பதிவு மிகவும் குறுகியது. உங்கள் குரல் உங்களைப் போலவே ஒலிக்க குறைந்தது $minimumSeconds வினாடிகள் பதிவு செய்யுங்கள்."
        "hi" -> "रिकॉर्डिंग बहुत छोटी है। आवाज़ आप जैसी सुनाई दे, इसके लिए कम से कम $minimumSeconds सेकंड रिकॉर्ड करें।"
        "te" -> "చాలా చిన్నది. గొంతు మీలా వినిపించడానికి కనీసం $minimumSeconds సెకన్లు రికార్డ్ చేయండి."
        "kn" -> "ತುಂಬಾ ಚಿಕ್ಕದಾಗಿದೆ. ಧ್ವನಿ ನಿಮ್ಮಂತೆಯೇ ಕೇಳಿಸಲು ಕನಿಷ್ಠ $minimumSeconds ಸೆಕೆಂಡುಗಳು ರೆಕಾರ್ಡ್ ಮಾಡಿ."
        "ml" -> "വളരെ ചെറുതാണ്. ശബ്ദം നിങ്ങളെപ്പോലെ തോന്നാൻ കുറഞ്ഞത് $minimumSeconds സെക്കൻഡ് റെക്കോർഡ് ചെയ്യുക."
        else -> "Too short. Record at least $minimumSeconds seconds so the voice sounds like you."
    }

    fun playSavedRecording(): String = when (languageCode) {
        "ta" -> "சேமித்த பதிவை இயக்கு"
        "hi" -> "सहेजी गई रिकॉर्डिंग चलाएं"
        "te" -> "సేవ్ చేసిన రికార్డింగ్ ప్లే చేయండి"
        "kn" -> "ಉಳಿಸಿದ ರೆಕಾರ್ಡಿಂಗ್ ಪ್ಲೇ ಮಾಡಿ"
        "ml" -> "സേവ് ചെയ്ത റെക്കോർഡിംഗ് പ്ലേ ചെയ്യുക"
        else -> "Play saved recording"
    }

    fun deleteSavedPhoto(): String = when (languageCode) {
        "ta" -> "சேமித்த படத்தை நீக்கு"
        "hi" -> "सहेजी गई फोटो हटाएं"
        "te" -> "సేవ్ చేసిన ఫోటో తొలగించండి"
        "kn" -> "ಉಳಿಸಿದ ಫೋಟೋ ಅಳಿಸಿ"
        "ml" -> "സേവ് ചെയ്ത ഫോട്ടോ ഡിലീറ്റ് ചെയ്യുക"
        else -> "Delete saved photo"
    }

    fun profileSavedOffline(): String = when (languageCode) {
        "ta" -> "சேமிக்கப்பட்டது. இணைய இணைப்பு வந்ததும் புதுப்பிக்கப்படும்."
        "hi" -> "सहेजा गया। इंटरनेट मिलने पर अपडेट हो जाएगा।"
        "te" -> "సేవ్ అయింది. మీరు మళ్ళీ ఆన్‌లైన్‌కి వచ్చినప్పుడు అప్‌డేట్ పూర్తి చేస్తాము."
        "kn" -> "ಉಳಿಸಲಾಗಿದೆ. ನೀವು ಮತ್ತೆ ಆನ್‌ಲೈನ್ ಬಂದಾಗ ನವೀಕರಣ ಪೂರ್ಣಗೊಳಿಸುತ್ತೇವೆ."
        "ml" -> "സേവ് ചെയ്തു. നിങ്ങൾ വീണ്ടും ഓൺലൈനിൽ വരുമ്പോൾ ഞങ്ങൾ അപ്ഡേറ്റ് പൂർത്തിയാക്കും."
        else -> "Saved. We'll finish updating it when you're back online."
    }

    fun mediaSaved(): String = when (languageCode) {
        "ta" -> "சேமிக்கப்பட்டது"
        "hi" -> "सहेजा गया"
        "te" -> "సేవ్ అయింది"
        "kn" -> "ಉಳಿಸಲಾಗಿದೆ"
        "ml" -> "സേവ് ചെയ്തു"
        else -> "Saved"
    }

    fun mediaNotSavedYet(): String = when (languageCode) {
        "ta" -> "இன்னும் சேமிக்கப்படவில்லை"
        "hi" -> "अभी सहेजा नहीं गया"
        "te" -> "ఇంకా సేవ్ కాలేదు"
        "kn" -> "ಇನ್ನೂ ಉಳಿಸಿಲ್ಲ"
        "ml" -> "ഇതുവരെ സേവ് ചെയ്തിട്ടില്ല"
        else -> "Not saved yet"
    }

    fun mediaSaving(): String = when (languageCode) {
        "ta" -> "சேமிக்கிறது…"
        "hi" -> "सहेजा जा रहा है…"
        "te" -> "సేవ్ అవుతోంది…"
        "kn" -> "ಉಳಿಸಲಾಗುತ್ತಿದೆ…"
        "ml" -> "സേവ് ചെയ്യുന്നു…"
        else -> "Saving…"
    }

    fun deleteRecordingTitle(): String = when (languageCode) {
        "ta" -> "இந்த பதிவை நிச்சயமாக நீக்க வேண்டுமா?"
        "hi" -> "क्या आप वाकई यह रिकॉर्डिंग हटाना चाहते हैं?"
        "te" -> "ఈ రికార్డింగ్‌ను ఖచ్చితంగా తొలగించాలా?"
        "kn" -> "ಈ ರೆಕಾರ್ಡಿಂಗ್ ಅನ್ನು ಖಚಿತವಾಗಿ ಅಳಿಸಬೇಕೆ?"
        "ml" -> "ഈ റെക്കോർഡിംഗ് ഡിലീറ്റ് ചെയ്യണമെന്ന് ഉറപ്പാണോ?"
        else -> "Are you sure you want to delete this recording?"
    }

    fun deleteRecordingMessage(): String = when (languageCode) {
        "ta" -> "இதை மீட்டெடுக்க முடியாது."
        "hi" -> "इसे वापस नहीं लाया जा सकता।"
        "te" -> "దీన్ని వెనక్కి తీసుకోలేరు."
        "kn" -> "ಇದನ್ನು ಹಿಂಪಡೆಯಲು ಸಾಧ್ಯವಿಲ್ಲ."
        "ml" -> "ഇത് പിന്നീട് തിരികെ കൊണ്ടുവരാൻ കഴിയില്ല."
        else -> "This can't be undone."
    }

    fun yes(): String = when (languageCode) {
        "ta" -> "ஆம்"
        "hi" -> "हाँ"
        "te" -> "అవును"
        "kn" -> "ಹೌದು"
        "ml" -> "അതെ"
        else -> "Yes"
    }

    fun no(): String = when (languageCode) {
        "ta" -> "இல்லை"
        "hi" -> "नहीं"
        "te" -> "కాదు"
        "kn" -> "ಇಲ್ಲ"
        "ml" -> "ഇല്ല"
        else -> "No"
    }

    fun voiceConsentTitle(): String = when (languageCode) {
        "ta" -> "உங்கள் குரலைப் பயன்படுத்த அனுமதி"
        "hi" -> "आपकी आवाज़ के उपयोग की अनुमति"
        "te" -> "మీ గొంతును వాడటానికి మాకు అనుమతి ఇవ్వండి"
        "kn" -> "ನಿಮ್ಮ ಧ್ವನಿ ಬಳಸಲು ನಮಗೆ ಅನುಮತಿ ನೀಡಿ"
        "ml" -> "നിങ്ങളുടെ ശബ്ദം ഉപയോഗിക്കാൻ ഞങ്ങളെ അനുവദിക്കുക"
        else -> "Allow us to use your voice"
    }

    fun voiceConsentMessage(): String = when (languageCode) {
        "ta" -> "உங்கள் பதிவு பாதுகாப்பாகச் சேமிக்கப்பட்டு, உங்கள் குழந்தைக்குக் கதைகளைச் சொல்ல உங்கள் குரலின் நகல் உருவாக்கப் பயன்படும். இது உங்கள் சொந்தக் குரல் மட்டுமே என்பதை உறுதிப்படுத்துங்கள். எப்போது வேண்டுமானாலும் குரலை நீக்கலாம்."
        "hi" -> "आपकी रिकॉर्डिंग सुरक्षित रूप से संग्रहीत की जाएगी और आपके बच्चे को कहानियाँ सुनाने के लिए आपकी आवाज़ की प्रति बनाने में उपयोग होगी। पुष्टि करें कि यह केवल आपकी अपनी आवाज़ है। आप कभी भी आवाज़ हटा सकते हैं।"
        "te" -> "మీ రికార్డింగ్ సురక్షితంగా భద్రపరచబడి, మీ పిల్లలకు కథలు చెప్పే మీ గొంతు నకలును తయారుచేయడానికి వాడబడుతుంది. ఇది మీ స్వంత గొంతు అని దయచేసి నిర్ధారించండి. మీరు ఎప్పుడైనా దీన్ని తొలగించవచ్చు."
        "kn" -> "ನಿಮ್ಮ ರೆಕಾರ್ಡಿಂಗ್ ಸುರಕ್ಷಿತವಾಗಿ ಸಂಗ್ರಹವಾಗುತ್ತದೆ ಮತ್ತು ನಿಮ್ಮ ಮಗುವಿಗೆ ಕಥೆ ಹೇಳುವ ನಿಮ್ಮ ಧ್ವನಿಯ ಪ್ರತಿಯನ್ನು ರಚಿಸಲು ಬಳಸಲಾಗುತ್ತದೆ. ಇದು ನಿಮ್ಮದೇ ಧ್ವನಿ ಎಂದು ದಯವಿಟ್ಟು ಖಚಿತಪಡಿಸಿ. ನೀವು ಯಾವಾಗ ಬೇಕಾದರೂ ಅದನ್ನು ಅಳಿಸಬಹುದು."
        "ml" -> "നിങ്ങളുടെ റെക്കോർഡിംഗ് സുരക്ഷിതമായി സൂക്ഷിക്കുകയും, നിങ്ങളുടെ കുട്ടിക്ക് കഥ പറയുന്ന നിങ്ങളുടെ ശബ്ദത്തിന്റെ ഒരു പകർപ്പ് ഉണ്ടാക്കാൻ ഉപയോഗിക്കുകയും ചെയ്യും. ഇത് നിങ്ങളുടെ സ്വന്തം ശബ്ദമാണെന്ന് ഉറപ്പാക്കുക. എപ്പോൾ വേണമെങ്കിലും ഡിലീറ്റ് ചെയ്യാം."
        else -> "Your recording is stored securely and used to create a copy of your voice that narrates stories for your child. Please confirm this is your own voice. You can delete it anytime."
    }

    fun voiceConsentAgree(): String = when (languageCode) {
        "ta" -> "ஒப்புக்கொள்கிறேன்"
        "hi" -> "मैं सहमत हूँ"
        "te" -> "నేను అంగీకరిస్తున్నాను"
        "kn" -> "ನಾನು ಒಪ್ಪುತ್ತೇನೆ"
        "ml" -> "ഞാൻ സമ്മതിക്കുന്നു"
        else -> "I agree"
    }

    fun recordingDeleted(): String = when (languageCode) {
        "ta" -> "பதிவு நீக்கப்பட்டது"
        "hi" -> "रिकॉर्डिंग हटा दी गई"
        "te" -> "రికార్డింగ్ తొలగించబడింది"
        "kn" -> "ರೆಕಾರ್ಡಿಂಗ್ ಅಳಿಸಲಾಗಿದೆ"
        "ml" -> "റെക്കോർഡിംഗ് ഡിലീറ്റ് ചെയ്തു"
        else -> "Recording deleted"
    }

    /** A recording stays on the phone because the account already has the maximum number of voices. */
    fun voiceLimitReachedKeepOnPhone(): String = when (languageCode) {
        "ta" -> "அதிகபட்ச குரல்கள் சேமிக்கப்பட்டுள்ளன. புதிய பதிவைச் சேமிக்க ஒரு குரலை நீக்கவும்; அதுவரை இது தொலைபேசியில் மட்டும் இருக்கும்."
        "hi" -> "अधिकतम आवाज़ें सेव हो चुकी हैं। नई रिकॉर्डिंग सेव करने के लिए एक आवाज़ हटाएँ; तब तक यह सिर्फ़ फ़ोन पर रहेगी।"
        "te" -> "మీరు గరిష్ఠ సంఖ్యలో వాయిస్‌లు చేర్చారు. ఈ రికార్డింగ్ బ్యాకప్ చేయడానికి ఒకటి తొలగించండి; అప్పటివరకు ఇది మీ ఫోన్‌లోనే ఉంటుంది."
        "kn" -> "ನೀವು ಗರಿಷ್ಠ ಸಂಖ್ಯೆಯ ಧ್ವನಿಗಳನ್ನು ತಲುಪಿದ್ದೀರಿ. ಈ ರೆಕಾರ್ಡಿಂಗ್ ಬ್ಯಾಕಪ್ ಮಾಡಲು ಒಂದನ್ನು ಅಳಿಸಿ; ಅಲ್ಲಿಯವರೆಗೆ ಅದು ನಿಮ್ಮ ಫೋನ್‌ನಲ್ಲೇ ಇರುತ್ತದೆ."
        "ml" -> "പരമാവധി ശബ്ദങ്ങളുടെ എണ്ണം എത്തി. ഈ റെക്കോർഡിംഗ് ബാക്കപ്പ് ചെയ്യാൻ ഒന്ന് ഡിലീറ്റ് ചെയ്യുക; അതുവരെ ഇത് നിങ്ങളുടെ ഫോണിൽ തന്നെ ഇരിക്കും."
        else -> "You've reached the maximum number of voices. Delete one to back up this recording; until then it stays on your phone."
    }

    fun voiceLimitReached(): String = when (languageCode) {
        "ta" -> "அதிகபட்ச குரல்கள் சேமிக்கப்பட்டுள்ளன. புதியதைச் சேர்க்க ஒரு குரலை நீக்கவும்."
        "hi" -> "अधिकतम आवाज़ें सेव हो चुकी हैं। नई जोड़ने के लिए एक आवाज़ हटाएँ।"
        "te" -> "మీరు గరిష్ఠ సంఖ్యలో వాయిస్‌లు చేర్చారు. కొత్తది చేర్చడానికి ఒకటి తొలగించండి."
        "kn" -> "ನೀವು ಗರಿಷ್ಠ ಸಂಖ್ಯೆಯ ಧ್ವನಿಗಳನ್ನು ತಲುಪಿದ್ದೀರಿ. ಹೊಸದನ್ನು ಸೇರಿಸಲು ಒಂದನ್ನು ಅಳಿಸಿ."
        "ml" -> "പരമാവധി ശബ്ദങ്ങളുടെ എണ്ണം എത്തി. പുതിയത് ചേർക്കാൻ ഒന്ന് ഡിലീറ്റ് ചെയ്യുക."
        else -> "You've reached the maximum number of voices. Delete one to add a new one."
    }

    fun voiceDeleted(): String = when (languageCode) {
        "ta" -> "குரல் நீக்கப்பட்டது"
        "hi" -> "आवाज़ हटा दी गई"
        "te" -> "వాయిస్ తొలగించబడింది"
        "kn" -> "ಧ್ವನಿ ಅಳಿಸಲಾಗಿದೆ"
        "ml" -> "ശബ്ദം ഡിലീറ്റ് ചെയ്തു"
        else -> "Voice deleted"
    }

    fun voiceInUseCannotDelete(): String = when (languageCode) {
        "ta" -> "இந்த குரல் ஒரு கதையில் பயன்படுத்தப்படுவதால் நீக்க முடியாது."
        "hi" -> "यह आवाज़ एक कहानी में इस्तेमाल हो रही है, इसलिए हटाई नहीं जा सकती।"
        "te" -> "ఈ వాయిస్ ఒక కథలో వాడబడుతోంది, కాబట్టి తొలగించలేము."
        "kn" -> "ಈ ಧ್ವನಿಯನ್ನು ಒಂದು ಕಥೆ ಬಳಸುತ್ತಿದೆ, ಆದ್ದರಿಂದ ಅಳಿಸಲು ಸಾಧ್ಯವಿಲ್ಲ."
        "ml" -> "ഈ ശബ്ദം ഒരു കഥയിൽ ഉപയോഗിക്കുന്നതിനാൽ ഡിലീറ്റ് ചെയ്യാൻ കഴിയില്ല."
        else -> "This voice is used by a story and can't be deleted."
    }

    fun deleteVoice(): String = when (languageCode) {
        "ta" -> "குரலை நீக்கு"
        "hi" -> "आवाज़ हटाएँ"
        "te" -> "వాయిస్ తొలగించండి"
        "kn" -> "ಧ್ವನಿ ಅಳಿಸಿ"
        "ml" -> "ശബ്ദം ഡിലീറ്റ് ചെയ്യുക"
        else -> "Delete voice"
    }

    fun savedRecordingNumber(number: Int): String = when (languageCode) {
        "ta" -> "பதிவு $number"
        "hi" -> "रिकॉर्डिंग $number"
        "te" -> "రికార్డింగ్ $number"
        "kn" -> "ರೆಕಾರ್ಡಿಂಗ್ $number"
        "ml" -> "റെക്കോർഡിംഗ് $number"
        else -> "Recording $number"
    }

    fun deleteSavedRecording(): String = when (languageCode) {
        "ta" -> "சேமித்த பதிவை நீக்கு"
        "hi" -> "सहेजी गई रिकॉर्डिंग हटाएं"
        "te" -> "సేవ్ చేసిన రికార్డింగ్ తొలగించండి"
        "kn" -> "ಉಳಿಸಿದ ರೆಕಾರ್ಡಿಂಗ್ ಅಳಿಸಿ"
        "ml" -> "സേവ് ചെയ്ത റെക്കോർഡിംഗ് ഡിലീറ്റ് ചെയ്യുക"
        else -> "Delete saved recording"
    }

    fun stopPlayback(): String = when (languageCode) {
        "ta" -> "இயக்கத்தை நிறுத்து"
        "hi" -> "प्लेबैक रोकें"
        "te" -> "ప్లేబ్యాక్ ఆపండి"
        "kn" -> "ಪ್ಲೇ ನಿಲ್ಲಿಸಿ"
        "ml" -> "പ്ലേ നിർത്തുക"
        else -> "Stop playback"
    }

    fun generateFirstStoryPrompt(): String = when (languageCode) {
        "ta" -> "முதல் AI கதையை உருவாக்கி சாகசத்தைத் தொடங்குங்கள்!"
        "hi" -> "अपनी पहली AI कहानी बनाएं और रोमांच शुरू करें!"
        "te" -> "నీ మొదటి AI కథను సృష్టించి సాహసం మొదలుపెట్టు!"
        "kn" -> "ನಿಮ್ಮ ಮೊದಲ AI ಕಥೆ ರಚಿಸಿ ಸಾಹಸ ಆರಂಭಿಸಿ!"
        "ml" -> "നിന്റെ ആദ്യ AI കഥ ഉണ്ടാക്കി ഒരു സാഹസികയാത്ര തുടങ്ങൂ!"
        else -> "Generate your first AI story and start an adventure!"
    }

    fun child(): String = when (languageCode) {
        "ta" -> "குழந்தை"
        "hi" -> "बच्चा"
        "te" -> "పిల్ల"
        "kn" -> "ಮಗು"
        "ml" -> "കുട്ടി"
        else -> "Child"
    }

    // --- Onboarding ---

    fun onboardingHookHeadline(): String = when (languageCode) {
        "ta" -> "நீங்கள் விரும்பும் குரலில் கதைகள்"
        "hi" -> "जिन आवाजों से प्यार करते हैं, उनमें कहानियाँ"
        "te" -> "మీరు ప్రేమించే గొంతులు చెప్పే కథలు"
        "kn" -> "ನೀವು ಪ್ರೀತಿಸುವ ಧ್ವನಿಗಳಲ್ಲಿ ಕಥೆಗಳು"
        "ml" -> "നിങ്ങൾ സ്നേഹിക്കുന്ന ശബ്ദങ്ങൾ പറയുന്ന കഥകൾ"
        else -> "Stories told by the voices you love"
    }

    fun onboardingHookSubline(): String = when (languageCode) {
        "ta" -> "வேடிக்கை, கற்றல் மற்றும் பாதுகாப்பு கதைகள் — ஒரே இடத்தில். ஸ்ட்ரீம் கதைகளில் உரை ஒலியுடன் ஒளிரும்; விருப்பமாக உங்கள் குரல் + அவதார் வீடியோ."
        "hi" -> "मज़ेदार, सीखने और सुरक्षा वाली कहानियाँ — एक जगह। स्ट्रीम पर टेक्स्ट आवाज़ के साथ हाइलाइट; वैकल्पिक रूप से आपकी आवाज़ + अवतार वीडियो।"
        "te" -> "సరదా, నేర్చుకోవడం, భద్రత కథలు ఒకే చోట. స్ట్రీమ్ చేసే కథలు గొంతుతో పాటు పాఠ్యాన్ని హైలైట్ చేస్తాయి — మీరు సిద్ధమైనప్పుడు మీ గొంతు, ఐచ్ఛిక అవతార్ వీడియో చేర్చండి."
        "kn" -> "ಮೋಜು, ಕಲಿಕೆ ಮತ್ತು ಸುರಕ್ಷತೆಯ ಕಥೆಗಳು ಒಂದೇ ಕಡೆ. ಸ್ಟ್ರೀಮ್ ಮಾಡಿದ ಕಥೆಗಳು ಧ್ವನಿಯೊಂದಿಗೆ ಪಠ್ಯವನ್ನು ಹೈಲೈಟ್ ಮಾಡುತ್ತವೆ — ನೀವು ಸಿದ್ಧರಾದಾಗ ನಿಮ್ಮ ಧ್ವನಿ ಮತ್ತು ಐಚ್ಛಿಕ ಅವತಾರ ವೀಡಿಯೊ ಸೇರಿಸಿ."
        "ml" -> "രസവും പഠനവും സുരക്ഷയും ഉള്ള കഥകൾ ഒരിടത്ത്. സ്ട്രീം ചെയ്യുന്ന കഥകളിൽ ശബ്ദത്തിനൊപ്പം വാചകം തെളിയും — തയ്യാറാകുമ്പോൾ നിങ്ങളുടെ ശബ്ദവും ഐച്ഛിക അവതാർ വീഡിയോയും ചേർക്കാം."
        else -> "Fun, learning, and safety tales in one place. Streamed stories highlight text with the voice — add your voice and optional avatar video when you’re ready."
    }

    /** Hook screen: value bullets (store-style clarity, Tamixa-specific copy). */
    fun onboardingHookBenefitVoice(): String = when (languageCode) {
        "ta" -> "அறிமுக குரல்களில் — ரோபோ குரல் அல்ல"
        "hi" -> "जानी-पहचानी आवाज़ें — रोबोटिक नहीं"
        "te" -> "ఆత్మీయమైన, పరిచయమైన గొంతులు — రోబోటిక్ కథకులు కాదు"
        "kn" -> "ಆತ್ಮೀಯ, ಪರಿಚಿತ ಧ್ವನಿಗಳು — ಯಂತ್ರದಂತಹ ನಿರೂಪಕರಲ್ಲ"
        "ml" -> "സ്നേഹമുള്ള, പരിചിതമായ ശബ്ദങ്ങൾ — യന്ത്ര ശബ്ദമല്ല"
        else -> "Warm, familiar voices — not robotic narrators"
    }

    fun onboardingHookBenefitPersonal(): String = when (languageCode) {
        "ta" -> "உங்கள் குழந்தைக்கே ஏற்ற கதைகள் மற்றும் தீம்கள்"
        "hi" -> "आपके बच्चे के हिसाब से कहानियाँ और थीम"
        "te" -> "మీ పిల్లల కోసం రూపొందించిన కథలు, థీమ్‌లు"
        "kn" -> "ನಿಮ್ಮ ಮಗುವಿಗೆ ತಕ್ಕಂತೆ ರೂಪಿಸಿದ ಕಥೆಗಳು ಮತ್ತು ವಿಷಯಗಳು"
        "ml" -> "നിങ്ങളുടെ കുട്ടിക്കായി ഒരുക്കിയ കഥകളും വിഷയങ്ങളും"
        else -> "Stories and themes shaped around your child"
    }

    fun onboardingHookBenefitCalm(): String = when (languageCode) {
        "ta" -> "அமைதியான நேரத்திற்கு — பாதுகாப்பான, மென்மையான"
        "hi" -> "शांत समय के लिए — सुरक्षित, कोमल अनुभव"
        "te" -> "విశ్రాంతి సమయం కోసం — సురక్షితమైన, మృదువైన వినడం"
        "kn" -> "ವಿಶ್ರಾಂತಿಯ ಸಮಯಕ್ಕಾಗಿ — ಸುರಕ್ಷಿತ, ಮೃದುವಾದ ಕೇಳುವಿಕೆ"
        "ml" -> "വിശ്രമ സമയത്തിനായി — സുരക്ഷിതവും മൃദുവുമായ കേൾവി"
        else -> "Made for wind-down time — safe, gentle listening"
    }

    /** Hook: Learn library + optional interactive practice (parent-facing, no grades). */
    fun onboardingHookBenefitLearn(): String = when (languageCode) {
        "ta" -> "கற்றல் நூலகம் — தேர்வுகளுடன் பயிற்சி அறிகுறிகள் (மதிப்பெண்கள் அல்ல)"
        "hi" -> "लर्न लाइब्रेरी — चुनावों के साथ हल्के सिग्नल (नंबर नहीं)"
        "te" -> "Learn లైబ్రరీ — ఎంపికల నుండి మృదువైన సాధన సూచనలు, మార్కులు కాదు"
        "kn" -> "Learn ಲೈಬ್ರರಿ — ಆಯ್ಕೆಗಳಿಂದ ಮೃದುವಾದ ಅಭ್ಯಾಸ ಸುಳಿವುಗಳು, ಅಂಕಗಳಲ್ಲ"
        "ml" -> "പഠന ലൈബ്രറി — തിരഞ്ഞെടുപ്പുകളിൽ നിന്നുള്ള മൃദുവായ സൂചനകൾ, സ്കോറുകളല്ല"
        else -> "Learn library — gentle practice signals from choices, not scores"
    }

    /** Short chip: Be Smart lane (empowering, casual learning & safety). */
    fun onboardingHookPillLearnSafety(): String = when (languageCode) {
        "ta" -> "புதுமை செய்"  // Innovate / Do something new
        "kn" -> "ಹೊಸತು ಮಾಡು"  // Do something new
        "ml" -> "പുതുമ കണ്ടെത്തൂ"  // Find/Create novelty
        "te" -> "కొత్తగా చేయి"  // Do it in a new way
        "hi" -> "कुछ नया करो"  // Do something new
        else -> "Be Smart"
    }

    /** Ribbon under onboarding progress — positions Tamixa as edu / learn-lane stories. */
    fun onboardingEduStoryBadgeLabel(): String = when (languageCode) {
        "ta" -> "புதுமை கதைகள்"  // Innovative stories
        "kn" -> "ಹೊಸ ಕಥೆಗಳು"  // New stories
        "ml" -> "പുതുമ കഥകൾ"  // Novel stories
        "te" -> "కొత్త కథలు"  // New stories
        "hi" -> "नई कहानियाँ"  // New stories
        else -> "Smart stories"
    }

    fun onboardingProgressShort(step: Int, totalSteps: Int): String = when (languageCode) {
        "ta" -> "படி $step / $totalSteps"
        "hi" -> "चरण $step / $totalSteps"
        "te" -> "దశ $step / $totalSteps"
        "kn" -> "ಹಂತ $step / $totalSteps"
        "ml" -> "ഘട്ടം $step / $totalSteps"
        else -> "Step $step of $totalSteps"
    }

    fun startStoryMagic(): String = when (languageCode) {
        "ta" -> "கதை மந்திரத்தைத் தொடங்குங்கள்"
        "hi" -> "कहानी जादू शुरू करें"
        "te" -> "కథల మాయ మొదలుపెట్టండి"
        "kn" -> "ಕಥೆಯ ಮ್ಯಾಜಿಕ್ ಆರಂಭಿಸಿ"
        "ml" -> "കഥാ മാജിക് തുടങ്ങൂ"
        else -> "Start Story Magic"
    }

    fun skip(): String = when (languageCode) {
        "ta" -> "தவிர்க்க"
        "hi" -> "छोड़ें"
        "te" -> "దాటవేయండి"
        "kn" -> "ಬಿಟ್ಟುಬಿಡಿ"
        "ml" -> "ഒഴിവാക്കുക"
        else -> "Skip"
    }

    fun whatStoriesDoYouLike(): String = when (languageCode) {
        "ta" -> "எந்த வகை கதைகள் பிடிக்கும்?"
        "hi" -> "आपको किस तरह की कहानियाँ पसंद हैं?"
        "te" -> "నీకు ఎలాంటి కథలు ఇష్టం?"
        "kn" -> "ನಿನಗೆ ಯಾವ ರೀತಿಯ ಕಥೆಗಳು ಇಷ್ಟ?"
        "ml" -> "നിനക്ക് ഏതുതരം കഥകളാണ് ഇഷ്ടം?"
        else -> "What kind of stories do you like?"
    }

    fun select2to3Themes(): String = when (languageCode) {
        "ta" -> "2–3 தேர்வு செய்யுங்கள்"
        "hi" -> "2–3 चुनें"
        "te" -> "2–3 ఎంచుకో"
        "kn" -> "2–3 ಆಯ್ಕೆಮಾಡಿ"
        "ml" -> "2–3 എണ്ണം തിരഞ്ഞെടുക്കൂ"
        else -> "Select 2–3"
    }

    fun themeAnimals(): String = when (languageCode) {
        "ta" -> "விலங்குகள்"
        "hi" -> "जानवर"
        "te" -> "జంతువులు"
        "kn" -> "ಪ್ರಾಣಿಗಳು"
        "ml" -> "മൃഗങ്ങൾ"
        else -> "Animals"
    }

    fun themeAdventure(): String = when (languageCode) {
        "ta" -> "சாகசம்"
        "hi" -> "रोमांच"
        "te" -> "సాహసం"
        "kn" -> "ಸಾಹಸ"
        "ml" -> "സാഹസികത"
        else -> "Adventure"
    }

    fun themeFriendship(): String = when (languageCode) {
        "ta" -> "நட்பு"
        "hi" -> "दोस्ती"
        "te" -> "స్నేహం"
        "kn" -> "ಸ್ನೇಹ"
        "ml" -> "സൗഹൃദം"
        else -> "Friendship"
    }

    fun themeVillageLife(): String = when (languageCode) {
        "ta" -> "கிராம வாழ்க்கை"
        "hi" -> "गाँव जीवन"
        "te" -> "గ్రామ జీవితం"
        "kn" -> "ಹಳ್ಳಿಯ ಜೀವನ"
        "ml" -> "ഗ്രാമജീവിതം"
        else -> "Village Life"
    }

    fun themeFunny(): String = when (languageCode) {
        "ta" -> "சிரிப்பான கதைகள்"
        "hi" -> "मजेदार कहानियाँ"
        "te" -> "నవ్వించే కథలు"
        "kn" -> "ತಮಾಷೆಯ ಕಥೆಗಳು"
        "ml" -> "തമാശക്കഥകൾ"
        else -> "Funny Stories"
    }

    fun continueLabel(): String = when (languageCode) {
        "ta" -> "தொடர்"
        "hi" -> "जारी रखें"
        "te" -> "కొనసాగించండి"
        "kn" -> "ಮುಂದುವರಿಸಿ"
        "ml" -> "തുടരുക"
        else -> "Continue"
    }

    fun remindMeAtBedtime(): String = when (languageCode) {
        "ta" -> "படுக்கை நேரத்தில் நினைவூட்டு"
        "hi" -> "सोते समय याद दिलाएं"
        "te" -> "నిద్ర సమయంలో గుర్తు చేయండి"
        "kn" -> "ಮಲಗುವ ಸಮಯದಲ್ಲಿ ನೆನಪಿಸಿ"
        "ml" -> "ഉറക്കസമയത്ത് ഓർമ്മിപ്പിക്കുക"
        else -> "Remind me at bedtime"
    }

    fun enableReminder(): String = when (languageCode) {
        "ta" -> "நினைவூட்டினை இயக்கு"
        "hi" -> "अलार्म चालू करें"
        "te" -> "రిమైండర్ ఆన్ చేయండి"
        "kn" -> "ಜ್ಞಾಪನೆ ಆನ್ ಮಾಡಿ"
        "ml" -> "ഓർമ്മപ്പെടുത്തൽ ഓണാക്കുക"
        else -> "Enable reminder"
    }

    fun saveProgressRecordVoiceUploadAvatar(): String = when (languageCode) {
        "ta" -> "முன்னேற்றத்தை சேமிக்கவும் • குரலைப் பதிவு செய்யவும் • அவதாரம் பதிவேற்றவும்"
        "hi" -> "प्रगति सहेजें • आवाज़ रिकॉर्ड करें • अवतार अपलोड करें"
        "te" -> "పురోగతి సేవ్ చేయండి • గొంతు రికార్డ్ చేయండి • అవతార్ అప్‌లోడ్ చేయండి"
        "kn" -> "ಪ್ರಗತಿ ಉಳಿಸಿ • ಧ್ವನಿ ರೆಕಾರ್ಡ್ ಮಾಡಿ • ಅವತಾರ ಅಪ್‌ಲೋಡ್ ಮಾಡಿ"
        "ml" -> "പുരോഗതി സേവ് ചെയ്യുക • ശബ്ദം റെക്കോർഡ് ചെയ്യുക • അവതാർ അപ്‌ലോഡ് ചെയ്യുക"
        else -> "Save progress • Record voice • Upload avatar"
    }

    fun yourHomeScreen(): String = when (languageCode) {
        "ta" -> "உங்கள் முகப்பு திரை"
        "hi" -> "आपका होम स्क्रीन"
        "te" -> "మీ హోమ్ స్క్రీన్"
        "kn" -> "ನಿಮ್ಮ ಮುಖಪುಟ"
        "ml" -> "നിങ്ങളുടെ ഹോം സ്ക്രീൻ"
        else -> "Your home screen"
    }

    // --- Short Content (Fun & Learn) ---

    fun funAndLearn(): String = when (languageCode) {
        "ta" -> "வேடிக்கை மற்றும் கற்றல்"
        "hi" -> "मज़ा और सीखना"
        "te" -> "సరదా & నేర్చుకో"
        "kn" -> "ಮೋಜು & ಕಲಿಕೆ"
        "ml" -> "രസവും പഠനവും"
        else -> "Fun & Learn"
    }

    fun thoughtForTheDay(): String = when (languageCode) {
        "ta" -> "இன்றைய சிந்தனை"
        "hi" -> "आज का विचार"
        "te" -> "ఈరోజు ఆలోచన"
        "kn" -> "ಇಂದಿನ ಚಿಂತನೆ"
        "ml" -> "ഇന്നത്തെ ചിന്ത"
        else -> "Thought for the Day"
    }

    fun riddle(): String = when (languageCode) {
        "ta" -> "விளையாட்டுப் புதிர்"
        "hi" -> "पहेली"
        "te" -> "పొడుపు కథ"
        "kn" -> "ಒಗಟು"
        "ml" -> "കടങ്കഥ"
        else -> "Riddle"
    }

    fun joke(): String = when (languageCode) {
        "ta" -> "நகைச்சுவை"
        "hi" -> "चुटकुला"
        "te" -> "జోక్"
        "kn" -> "ಹಾಸ್ಯ"
        "ml" -> "തമാശ"
        else -> "Joke"
    }

    fun tapToRevealAnswer(): String = when (languageCode) {
        "ta" -> "பதிலைக் காட்ட தட்டவும்"
        "hi" -> "जवाब देखने के लिए टैप करें"
        "te" -> "జవాబు చూడటానికి నొక్కు"
        "kn" -> "ಉತ್ತರ ನೋಡಲು ಟ್ಯಾಪ್ ಮಾಡು"
        "ml" -> "ഉത്തരം കാണാൻ തൊടൂ"
        else -> "Tap to reveal answer"
    }

    fun answer(): String = when (languageCode) {
        "ta" -> "பதில்"
        "hi" -> "जवाब"
        "te" -> "జవాబు"
        "kn" -> "ಉತ್ತರ"
        "ml" -> "ഉത്തരം"
        else -> "Answer"
    }

    fun seeMore(): String = when (languageCode) {
        "ta" -> "மேலும் பார்"
        "hi" -> "और देखें"
        "te" -> "మరిన్ని చూడండి"
        "kn" -> "ಇನ್ನಷ್ಟು ನೋಡಿ"
        "ml" -> "കൂടുതൽ കാണുക"
        else -> "See more"
    }

    fun noShortContentYet(): String = when (languageCode) {
        "ta" -> "இன்னும் உள்ளடக்கம் இல்லை"
        "hi" -> "अभी तक कोई सामग्री नहीं"
        "te" -> "ఇంకా ఏమీ లేదు"
        "kn" -> "ಇನ್ನೂ ಏನೂ ಇಲ್ಲ"
        "ml" -> "ഇതുവരെ ഉള്ളടക്കമില്ല"
        else -> "No content yet"
    }

    fun noShortContentHint(): String = when (languageCode) {
        "ta" -> "மேலே வேறு வகையைத் தேர்ந்தெடுக்கவும் அல்லது புதுப்பிக்க இழுக்கவும்"
        "hi" -> "ऊपर दूसरी श्रेणी चुनें या रीफ़्रेश करने के लिए खींचें"
        "te" -> "పైన వేరే వర్గం ప్రయత్నించండి, లేదా రిఫ్రెష్ చేయడానికి కిందకు లాగండి"
        "kn" -> "ಮೇಲಿನ ಬೇರೆ ವರ್ಗ ಪ್ರಯತ್ನಿಸಿ, ಅಥವಾ ರಿಫ್ರೆಶ್ ಮಾಡಲು ಕೆಳಗೆ ಎಳೆಯಿರಿ"
        "ml" -> "മുകളിൽ മറ്റൊരു വിഭാഗം ശ്രമിക്കൂ, അല്ലെങ്കിൽ പുതുക്കാൻ താഴേക്ക് വലിക്കൂ"
        else -> "Try another category above, or pull down to refresh"
    }

    /** Fallback label when API returns a new short-content type we do not map yet. */
    fun shortContentTypeOther(): String = when (languageCode) {
        "ta" -> "மேலும்"
        "hi" -> "अन्य"
        "te" -> "మరిన్ని"
        "kn" -> "ಇನ್ನಷ್ಟು"
        "ml" -> "കൂടുതൽ"
        else -> "More"
    }

    fun shortContentTypeLabel(type: String): String = when (type.uppercase()) {
        "RIDDLE" -> riddle()
        "JOKE" -> joke()
        "THOUGHT_FOR_THE_DAY" -> thoughtForTheDay()
        "PROVERB" -> when (languageCode) {
            "ta" -> "பழமொழி"
            "hi" -> "कहावत"
            "te" -> "సామెత"
            "kn" -> "ಗಾದೆ"
            "ml" -> "പഴഞ്ചൊല്ല്"
            else -> "Proverb"
        }
        "FUN_FACT" -> when (languageCode) {
            "ta" -> "சுவாரஸ்யமான உண்மை"
            "hi" -> "मज़ेदार तथ्य"
            "te" -> "సరదా నిజం"
            "kn" -> "ಮೋಜಿನ ಸಂಗತಿ"
            "ml" -> "രസകരമായ വസ്തുത"
            else -> "Fun Fact"
        }
        "TONGUE_TWISTER" -> when (languageCode) {
            "ta" -> "நாக்குழற்சி"
            "hi" -> "जीभ मुड़ना"
            "te" -> "నాలుక మెలిక"
            "kn" -> "ನಾಲಿಗೆ ತಿರುಚು"
            "ml" -> "നാക്കുളുക്കി"
            else -> "Tongue Twister"
        }
        "WORD_OF_THE_DAY" -> when (languageCode) {
            "ta" -> "இன்றைய வார்த்தை"
            "hi" -> "आज का शब्द"
            "te" -> "ఈరోజు పదం"
            "kn" -> "ಇಂದಿನ ಪದ"
            "ml" -> "ഇന്നത്തെ വാക്ക്"
            else -> "Word of the Day"
        }
        "BRAIN_TEASER" -> when (languageCode) {
            "ta" -> "மூளையிடுக்கி"
            "hi" -> "पहेली"
            "te" -> "మెదడుకు మేత"
            "kn" -> "ಮೆದುಳಿಗೆ ಕಸರತ್ತು"
            "ml" -> "ബുദ്ധിപരീക്ഷ"
            else -> "Brain Teaser"
        }
        "AFFIRMATION" -> when (languageCode) {
            "ta" -> "உறுதிமொழி"
            "hi" -> "पुष्टि"
            "te" -> "మంచి మాట"
            "kn" -> "ಸಕಾರಾತ್ಮಕ ಮಾತು"
            "ml" -> "നല്ല വാക്ക്"
            else -> "Affirmation"
        }
        "QUOTE" -> when (languageCode) {
            "ta" -> "மேற்கோள்"
            "hi" -> "उद्धरण"
            "te" -> "సూక్తి"
            "kn" -> "ನುಡಿಮುತ್ತು"
            "ml" -> "ഉദ്ധരണി"
            else -> "Quote"
        }
        "DID_YOU_KNOW" -> when (languageCode) {
            "ta" -> "தெரியுமா?"
            "hi" -> "क्या आप जानते हैं?"
            "te" -> "నీకు తెలుసా?"
            "kn" -> "ನಿನಗೆ ಗೊತ್ತೇ?"
            "ml" -> "നിനക്കറിയാമോ?"
            else -> "Did you know?"
        }
        "RHYME" -> when (languageCode) {
            "ta" -> "பாடல்"
            "hi" -> "कविता"
            "te" -> "పాట"
            "kn" -> "ಪದ್ಯ"
            "ml" -> "പാട്ട്"
            else -> "Rhyme"
        }
        "TRIVIA" -> when (languageCode) {
            "ta" -> "பொது அறிவு"
            "hi" -> "सामान्य ज्ञान"
            "te" -> "సరదా ప్రశ్నలు"
            "kn" -> "ರಸಪ್ರಶ್ನೆ"
            "ml" -> "പൊതുവിജ്ഞാനം"
            else -> "Trivia"
        }
        else -> when (languageCode) {
            "ta", "hi" -> shortContentTypeOther()
            "te" -> type.replace('_', ' ').split(' ')
                .joinToString(" ") { word ->
                    word.lowercase().replaceFirstChar { c -> c.titlecase() }
                }
            "kn" -> type.replace('_', ' ').split(' ')
                .joinToString(" ") { word ->
                    word.lowercase().replaceFirstChar { c -> c.titlecase() }
                }
            "ml" -> type.replace('_', ' ').split(' ')
                .joinToString(" ") { word ->
                    word.lowercase().replaceFirstChar { c -> c.titlecase() }
                }
            else -> type.replace('_', ' ').split(' ')
                .joinToString(" ") { word ->
                    word.lowercase().replaceFirstChar { c -> c.titlecase() }
                }
        }
    }

    // --- Life readiness (family radar; synced soft counters per child) ---

    fun lifeReadinessScreenTitle(): String = when (languageCode) {
        "ta" -> "வாழ்க்கைத் தயார்நிலை"
        "hi" -> "जीवन तैयारी"
        "te" -> "జీవన సంసిద్ధత"
        "kn" -> "ಜೀವನ ಸಿದ್ಧತೆ"
        "ml" -> "ജീവിത തയ്യാറെടുപ്പ്"
        else -> "Life readiness"
    }

    fun lifeReadinessHeroEyebrow(): String = when (languageCode) {
        "ta" -> "குடும்பப் பார்வை"
        "hi" -> "परिवार के लिए"
        "te" -> "కుటుంబ దృశ్యం"
        "kn" -> "ಕುಟುಂಬ ನೋಟ"
        "ml" -> "കുടുംബ കാഴ്ച"
        else -> "Family view"
    }

    fun lifeReadinessSubtitle(): String = when (languageCode) {
        "ta" ->
            "ஐந்து மென்மையான பரிமாணங்கள் — பள்ளி மதிப்பெண்கள் அல்ல. கதை தேர்வுகளிலிருந்து உங்கள் கணக்கில் ஒத்திசைகிறது."
        "hi" ->
            "पाँच कोमल आयाम — स्कूल के अंक नहीं। कहानी विकल्पों से आपके खाते में समन्वयित।"
        "te" -> "ఐదు మృదువైన కోణాలు — స్కూల్ మార్కులు కాదు. మీ Tamixa ఖాతాలోని ఇంటరాక్టివ్ కథ ఎంపికల నుండి సింక్ అవుతాయి."
        "kn" -> "ಐದು ಮೃದುವಾದ ಆಯಾಮಗಳು — ಶಾಲೆಯ ಅಂಕಗಳಲ್ಲ. ನಿಮ್ಮ Tamixa ಖಾತೆಯಲ್ಲಿನ ಸಂವಾದಾತ್ಮಕ ಕಥೆಯ ಆಯ್ಕೆಗಳಿಂದ ಸಿಂಕ್ ಆಗಿವೆ."
        "ml" -> "അഞ്ച് മൃദുവായ മേഖലകൾ — സ്കൂൾ മാർക്കുകളല്ല. നിങ്ങളുടെ Tamixa അക്കൗണ്ടിലെ ഇന്ററാക്ടീവ് കഥാ തിരഞ്ഞെടുപ്പുകളിൽ നിന്ന് സമന്വയിപ്പിച്ചത്."
        else ->
            "Five gentle dimensions — not school marks. Synced from interactive story choices on your Tamixa account."
    }

    fun lifeReadinessLoading(): String = when (languageCode) {
        "ta" -> "ஏற்றுகிறது…"
        "hi" -> "लोड हो रहा है…"
        "te" -> "మీ సారాంశం లోడ్ అవుతోంది…"
        "kn" -> "ನಿಮ್ಮ ಸಾರಾಂಶ ಲೋಡ್ ಆಗುತ್ತಿದೆ…"
        "ml" -> "നിങ്ങളുടെ ചിത്രം ലോഡ് ചെയ്യുന്നു…"
        else -> "Loading your snapshot…"
    }

    fun lifeReadinessSectionHowFeels(): String = when (languageCode) {
        "ta" -> "இப்போதைய உணர்வு"
        "hi" -> "अभी कैसा लगता है"
        "te" -> "ప్రస్తుతం ఎలా అనిపిస్తోంది"
        "kn" -> "ಈಗ ಹೇಗೆ ಅನಿಸುತ್ತಿದೆ"
        "ml" -> "ഇപ്പോൾ കാര്യങ്ങൾ എങ്ങനെ"
        else -> "How things feel right now"
    }

    fun lifeReadinessSectionBadges(): String = when (languageCode) {
        "ta" -> "திறந்த பேட்ஜ்கள்"
        "hi" -> "अनलॉक बैज"
        "te" -> "మీ కుటుంబం పొందిన బ్యాడ్జ్‌లు"
        "kn" -> "ನಿಮ್ಮ ಕುಟುಂಬ ಪಡೆದ ಬ್ಯಾಡ್ಜ್‌ಗಳು"
        "ml" -> "നിങ്ങളുടെ കുടുംബം നേടിയ ബാഡ്ജുകൾ"
        else -> "Badges your family unlocked"
    }

    fun lifeReadinessSectionNext(): String = when (languageCode) {
        "ta" -> "அடுத்த கேட்பு யோசனை"
        "hi" -> "अगली सुनने की सलाह"
        "te" -> "తర్వాత వినడానికి సూచన"
        "kn" -> "ಮುಂದೆ ಕೇಳಲು ಸಲಹೆ"
        "ml" -> "അടുത്തതായി കേൾക്കാൻ നിർദ്ദേശം"
        else -> "Suggested next listen"
    }

    fun lifeReadinessPickStory(): String = when (languageCode) {
        "ta" -> "கதையைத் தேர்ந்தெடு"
        "hi" -> "कहानी चुनें"
        "te" -> "ఒక కథ ఎంచుకోండి"
        "kn" -> "ಒಂದು ಕಥೆ ಆರಿಸಿ"
        "ml" -> "ഒരു കഥ തിരഞ്ഞെടുക്കൂ"
        else -> "Pick a story"
    }

    fun lifeReadinessOpenPracticeHub(): String = when (languageCode) {
        "ta" -> "பயிற்சி மையத்தைத் திற"
        "hi" -> "अभ्यास हब खोलें"
        "te" -> "సాధన విభాగం తెరవండి"
        "kn" -> "ಅಭ್ಯಾಸ ವಿಭಾಗ ತೆರೆಯಿರಿ"
        "ml" -> "പരിശീലന ഇടം തുറക്കുക"
        else -> "Open practice hub"
    }

    fun lifeReadinessEmptyTitle(): String = when (languageCode) {
        "ta" -> "குறுகிய பயிற்சிக் கதையுடன் தொடங்கவும்"
        "hi" -> "एक छोटी अभ्यास कहानी से शुरू करें"
        "te" -> "ఒక చిన్న సాధన కథతో మొదలుపెట్టండి"
        "kn" -> "ಒಂದು ಚಿಕ್ಕ ಅಭ್ಯಾಸ ಕಥೆಯಿಂದ ಆರಂಭಿಸಿ"
        "ml" -> "ഒരു ചെറിയ പരിശീലന കഥയിൽ തുടങ്ങൂ"
        else -> "Start with a short practice tale"
    }

    fun lifeReadinessEmptyBody(): String = when (languageCode) {
        "ta" ->
            "இன்டராக்டிவ் கற்றல் கதைகளை முடிக்கும்போது, இங்கே மென்மையான சுருக்கம் தோன்றும். குழந்தையைத் தேர்ந்தெடுத்து நூலகத்தில் பயிற்சி மையத்தை முயற்சிக்கவும்."
        "hi" ->
            "इंटरैक्टिव सीख वाली कहानियाँ पूरी करने पर यहाँ कोमल सार दिखेगा। बच्चा चुनकर लाइब्रेरी में अभ्यास हब आज़माएँ।"
        "te" -> "మీరు ఇంటరాక్టివ్ Learn కథలు పూర్తి చేసినప్పుడు, ఇక్కడ ఒక మృదువైన సారాంశం కనిపిస్తుంది. కింద ఒక పిల్లను ఎంచుకుని లైబ్రరీ సాధన విభాగం ప్రయత్నించండి."
        "kn" -> "ಸಂವಾದಾತ್ಮಕ Learn ಕಥೆಗಳನ್ನು ಮುಗಿಸಿದಾಗ, ಒಂದು ಮೃದುವಾದ ಸಾರಾಂಶ ಇಲ್ಲಿ ಕಾಣಿಸುತ್ತದೆ. ಕೆಳಗೆ ಮಗುವನ್ನು ಆಯ್ಕೆಮಾಡಿ ಲೈಬ್ರರಿಯ ಅಭ್ಯಾಸ ವಿಭಾಗವನ್ನು ಪ್ರಯತ್ನಿಸಿ."
        "ml" -> "ഇന്ററാക്ടീവ് പഠന കഥകൾ പൂർത്തിയാക്കുമ്പോൾ, ഒരു ലഘു സംഗ്രഹം ഇവിടെ കാണാം. താഴെ ഒരു കുട്ടിയെ തിരഞ്ഞെടുത്ത് ലൈബ്രറിയിലെ പരിശീലന ഇടം ശ്രമിക്കൂ."
        else ->
            "When you finish interactive Learn tales, a soft summary appears here. Choose a child below and try the library practice hub."
    }

    fun lifeReadinessPillLabel(): String = when (languageCode) {
        "ta" -> "வாழ்க்கைத் தயார்நிலை"
        "hi" -> "जीवन तैयारी"
        "te" -> "జీవన సంసిద్ధత"
        "kn" -> "ಜೀವನ ಸಿದ್ಧತೆ"
        "ml" -> "ജീവിത തയ്യാറെടുപ്പ്"
        else -> "Life readiness"
    }

    fun lifeReadinessMenuItem(): String = when (languageCode) {
        "ta" -> "வாழ்க்கைத் தயார்நிலை (விளக்கப்படம்)"
        "hi" -> "जीवन तैयारी (चार्ट)"
        "te" -> "జీవన సంసిద్ధత సారాంశం"
        "kn" -> "ಜೀವನ ಸಿದ್ಧತೆಯ ಸಾರಾಂಶ"
        "ml" -> "ജീവിത തയ്യാറെടുപ്പ് ചിത്രം"
        else -> "Life readiness snapshot"
    }

    fun lifeReadinessAxisTech(): String = when (languageCode) {
        "ta" -> "தொழில்நுட்பம்"
        "hi" -> "टेक"
        "te" -> "టెక్"
        "kn" -> "ತಂತ್ರಜ್ಞಾನ"
        "ml" -> "സാങ്കേതികവിദ്യ"
        else -> "Tech"
    }

    fun lifeReadinessAxisBusiness(): String = when (languageCode) {
        "ta" -> "வணிகம் / பணம்"
        "hi" -> "व्यवसाय / पैसा"
        "te" -> "వ్యాపారం"
        "kn" -> "ವ್ಯವಹಾರ"
        "ml" -> "ബിസിനസ്"
        else -> "Business"
    }

    fun lifeReadinessAxisLeadership(): String = when (languageCode) {
        "ta" -> "தலைமை"
        "hi" -> "नेतृत्व"
        "te" -> "నాయకత్వం"
        "kn" -> "ನಾಯಕತ್ವ"
        "ml" -> "നേതൃത്വം"
        else -> "Leadership"
    }

    fun lifeReadinessAxisEthics(): String = when (languageCode) {
        "ta" -> "நெறிமுறைகள்"
        "hi" -> "नैतिकता"
        "te" -> "నైతికత"
        "kn" -> "ನೈತಿಕತೆ"
        "ml" -> "ധാർമ്മികത"
        else -> "Ethics"
    }

    fun lifeReadinessAxisCommunication(): String = when (languageCode) {
        "ta" -> "தொடர்பு"
        "hi" -> "संवाद"
        "te" -> "సంభాషణ"
        "kn" -> "ಸಂವಹನ"
        "ml" -> "ആശയവിനിമയം"
        else -> "Communication"
    }

    fun lifeReadinessAxisNoteTech(): String = when (languageCode) {
        "ta" -> "பாதுகாப்பான டிஜிட்டல் பழக்கங்கள்"
        "hi" -> "सुरक्षित डिजिटल आदतें"
        "te" -> "సురక్షితమైన, తెలివైన టెక్నాలజీ అలవాట్లు"
        "kn" -> "ಸುರಕ್ಷಿತ, ಜಾಣ ತಂತ್ರಜ್ಞಾನ ಅಭ್ಯಾಸಗಳು"
        "ml" -> "സുരക്ഷിതവും ബുദ്ധിപരവുമായ സാങ്കേതിക ശീലങ്ങൾ"
        else -> "Safe, smart technology habits"
    }

    fun lifeReadinessAxisNoteBusiness(): String = when (languageCode) {
        "ta" -> "பண உணர்வு மற்றும் திட்டமிடல்"
        "hi" -> "पैसे की समझ और योजना"
        "te" -> "డబ్బు అవగాహన, ప్రణాళిక"
        "kn" -> "ಹಣದ ತಿಳುವಳಿಕೆ ಮತ್ತು ಯೋಜನೆ"
        "ml" -> "പണത്തെക്കുറിച്ചുള്ള ധാരണയും ആസൂത്രണവും"
        else -> "Money sense and planning"
    }

    fun lifeReadinessAxisNoteLeadership(): String = when (languageCode) {
        "ta" -> "மற்றவர்களுடன் வழிநடத்துதல்"
        "hi" -> "दूसरों के साथ नेतृत्व"
        "te" -> "ఇతరులకు దారి చూపడం, కలిసి పనిచేయడం"
        "kn" -> "ಇತರರಿಗೆ ದಾರಿ ತೋರುವುದು ಮತ್ತು ಜೊತೆಯಾಗಿ ಕೆಲಸ ಮಾಡುವುದು"
        "ml" -> "മറ്റുള്ളവരെ നയിക്കലും ഒപ്പം പ്രവർത്തിക്കലും"
        else -> "Guiding and working with others"
    }

    fun lifeReadinessAxisNoteEthics(): String = when (languageCode) {
        "ta" -> "நேர்மை மற்றும் யோசித்தல்"
        "hi" -> "ईमानदारी और सोच"
        "te" -> "నిజాయితీ, జాగ్రత్తగా ఆలోచించడం"
        "kn" -> "ಪ್ರಾಮಾಣಿಕತೆ ಮತ್ತು ಎಚ್ಚರಿಕೆಯ ಯೋಚನೆ"
        "ml" -> "സത്യസന്ധതയും ശ്രദ്ധയോടെയുള്ള ചിന്തയും"
        else -> "Honesty and careful thinking"
    }

    fun lifeReadinessAxisNoteCommunication(): String = when (languageCode) {
        "ta" -> "அமைதியான, தெளிவான பேச்சு"
        "hi" -> "शांत, स्पष्ट बातचीत"
        "te" -> "ప్రశాంతమైన, స్పష్టమైన మాట"
        "kn" -> "ಶಾಂತ, ಸ್ಪಷ್ಟ ಅಭಿವ್ಯಕ್ತಿ"
        "ml" -> "ശാന്തവും വ്യക്തവുമായ ആവിഷ്കാരം"
        else -> "Calm, clear expression"
    }

    fun lifeReadinessStatusLabel(tier: Int): String = when (languageCode) {
        "ta" -> when (tier) {
            0 -> "தொடக்கம்"
            1 -> "வளர்ச்சி"
            2 -> "நிலையானது"
            3 -> "நெகிழ்வு"
            4 -> "வலிமை"
            else -> "முழுமை"
        }
        "hi" -> when (tier) {
            0 -> "शुरुआत"
            1 -> "बढ़त"
            2 -> "स्थिर"
            3 -> "लचीला"
            4 -> "मज़बूत"
            else -> "शीर्ष"
        }
        "te" -> when (tier) {
            0 -> "మొదలుపెడుతోంది"
            1 -> "ఎదుగుతోంది"
            2 -> "స్థిరంగా పెరుగుతోంది"
            3 -> "దృఢంగా నిలుస్తోంది"
            4 -> "బలంగా ఉంది"
            else -> "నిపుణత"
        }
        "kn" -> when (tier) {
            0 -> "ಆರಂಭಿಸುತ್ತಿದೆ"
            1 -> "ಬೆಳೆಯುತ್ತಿದೆ"
            2 -> "ಸ್ಥಿರವಾಗಿ ಬೆಳೆಯುತ್ತಿದೆ"
            3 -> "ದೃಢವಾಗುತ್ತಿದೆ"
            4 -> "ಬಲಿಷ್ಠ"
            else -> "ನಿಪುಣ"
        }
        "ml" -> when (tier) {
            0 -> "തുടക്കം"
            1 -> "വളരുന്നു"
            2 -> "സ്ഥിരമായി മുന്നേറുന്നു"
            3 -> "ഉറച്ചുനിൽക്കുന്നു"
            4 -> "കരുത്തുള്ളത്"
            else -> "വിദഗ്ധൻ"
        }
        else -> when (tier) {
            0 -> "Starting out"
            1 -> "Growing"
            2 -> "Building steady"
            3 -> "Resilient"
            4 -> "Strong"
            else -> "Master"
        }
    }

    fun lifeReadinessBadgeTitle(badgeId: String): String = when (languageCode) {
        "ta" -> when (badgeId) {
            "scam-proof-senior" -> "மோசடி-எதிர் மூத்தோர்"
            "kirana-king" -> "கிராணா ராஜா"
            "team-captain" -> "குழு கேப்டன்"
            "truth-seeker" -> "உண்மை தேடுபவர்"
            "clear-voice" -> "தெளிவான குரல்"
            else -> badgeId
        }
        "hi" -> when (badgeId) {
            "scam-proof-senior" -> "घोटाला-सुरक्षित"
            "kirana-king" -> "किराना किंग"
            "team-captain" -> "टीम कप्तान"
            "truth-seeker" -> "सच के खोजी"
            "clear-voice" -> "स्पष्ट आवाज़"
            else -> badgeId
        }
        "te" -> when (badgeId) {
            "scam-proof-senior" -> "మోసాలకు చిక్కని పెద్ద"
            "kirana-king" -> "కిరాణా రాజు"
            "team-captain" -> "జట్టు కెప్టెన్"
            "truth-seeker" -> "నిజం వెతికేవారు"
            "clear-voice" -> "స్పష్టమైన గొంతు"
            else -> badgeId
        }
        "kn" -> when (badgeId) {
            "scam-proof-senior" -> "ವಂಚನೆ-ನಿರೋಧಕ ಹಿರಿಯ"
            "kirana-king" -> "ಕಿರಾಣಿ ರಾಜ"
            "team-captain" -> "ತಂಡದ ನಾಯಕ"
            "truth-seeker" -> "ಸತ್ಯಾನ್ವೇಷಕ"
            "clear-voice" -> "ಸ್ಪಷ್ಟ ಧ್ವನಿ"
            else -> badgeId
        }
        "ml" -> when (badgeId) {
            "scam-proof-senior" -> "തട്ടിപ്പ് തിരിച്ചറിയുന്ന മിടുക്കൻ"
            "kirana-king" -> "കിരാന രാജാവ്"
            "team-captain" -> "ടീം ക്യാപ്റ്റൻ"
            "truth-seeker" -> "സത്യാന്വേഷി"
            "clear-voice" -> "തെളിഞ്ഞ ശബ്ദം"
            else -> badgeId
        }
        else -> when (badgeId) {
            "scam-proof-senior" -> "Scam-Proof Senior"
            "kirana-king" -> "Kirana King"
            "team-captain" -> "Team Captain"
            "truth-seeker" -> "Truth Seeker"
            "clear-voice" -> "Clear Voice"
            else -> badgeId
        }
    }

    fun lifeReadinessBadgeLine(badgeId: String): String = when (languageCode) {
        "ta" -> when (badgeId) {
            "scam-proof-senior" -> "டிஜிட்டல் பாதுகாப்பில் கூர்மையான உணர்வு வளர்கிறது."
            "kirana-king" -> "மதிப்பு, சேமிப்பு, சிறு வணிக நுண்ணறிவு."
            "team-captain" -> "நியாயத்துடனும் தொடர்ச்சியுடனும் முன்வருதல்."
            "truth-seeker" -> "நேர்மையைத் தேர்வு செய்து சரிபார்க்கிறது."
            "clear-voice" -> "அமைதியாகவும் தெளிவாகவும் பேசவும் கேட்கவும்."
            else -> ""
        }
        "hi" -> when (badgeId) {
            "scam-proof-senior" -> "डिजिटल सुरक्षा में तेज़ समझ बन रही है।"
            "kirana-king" -> "कीमत, बचत और छोटे व्यवसाय की समझ।"
            "team-captain" -> "निष्पक्षता और जिम्मेदारी के साथ आगे आना।"
            "truth-seeker" -> "ईमानदारी चुनना और जाँच करना।"
            "clear-voice" -> "शांति और स्पष्टता से बोलना और सुनना।"
            else -> ""
        }
        "te" -> when (badgeId) {
            "scam-proof-senior" -> "మీ పిల్లలు డిజిటల్ భద్రత కోసం చురుకైన అవగాహన పెంచుకుంటున్నారు."
            "kirana-king" -> "విలువ, పొదుపు, చిన్న వ్యాపార తెలివిలో చక్కటి నేర్పు."
            "team-captain" -> "న్యాయంగా, చేసిన మాట నిలబెట్టుకుంటూ ముందుకొస్తున్నారు."
            "truth-seeker" -> "నిజాయితీని ఎంచుకుంటూ, పని చేసే ముందు వాస్తవాలు సరిచూస్తారు."
            "clear-voice" -> "ప్రశాంతంగా, స్పష్టంగా మాట్లాడటం, వినడం నేర్చుకుంటున్నారు."
            else -> ""
        }
        "kn" -> when (badgeId) {
            "scam-proof-senior" -> "ನಿಮ್ಮ ಮಗು ಡಿಜಿಟಲ್ ಸುರಕ್ಷತೆಗಾಗಿ ಚುರುಕಾದ ಒಳನೋಟ ಬೆಳೆಸಿಕೊಳ್ಳುತ್ತಿದೆ."
            "kirana-king" -> "ಮೌಲ್ಯ, ಉಳಿತಾಯ ಮತ್ತು ಸಣ್ಣ ವ್ಯಾಪಾರದ ಜಾಣ್ಮೆಯಲ್ಲಿ ಉತ್ತಮ ಗ್ರಹಿಕೆ."
            "team-captain" -> "ನ್ಯಾಯ ಮತ್ತು ಕೊನೆಯವರೆಗೆ ಮಾಡಿ ಮುಗಿಸುವುದರೊಂದಿಗೆ ಮುಂದೆ ಬರುತ್ತಿದೆ."
            "truth-seeker" -> "ಪ್ರಾಮಾಣಿಕತೆಯನ್ನು ಆರಿಸುತ್ತದೆ ಮತ್ತು ಕೆಲಸ ಮಾಡುವ ಮೊದಲು ಸತ್ಯ ಪರಿಶೀಲಿಸುತ್ತದೆ."
            "clear-voice" -> "ಶಾಂತವಾಗಿ, ಸ್ಪಷ್ಟವಾಗಿ ಮಾತನಾಡುವ ಮತ್ತು ಕೇಳಿಸಿಕೊಳ್ಳುವ ರೀತಿ ಬೆಳೆಯುತ್ತಿದೆ."
            else -> ""
        }
        "ml" -> when (badgeId) {
            "scam-proof-senior" -> "ഡിജിറ്റൽ സുരക്ഷയ്ക്കായി നിങ്ങളുടെ കുട്ടി മൂർച്ചയുള്ള ബോധം വളർത്തുന്നു."
            "kirana-king" -> "മൂല്യം, സമ്പാദ്യം, ചെറുകിട കച്ചവട ബുദ്ധി എന്നിവയിൽ നല്ല കഴിവ്."
            "team-captain" -> "നീതിയോടെ മുന്നോട്ടുവന്ന് കാര്യങ്ങൾ പൂർത്തിയാക്കുന്നു."
            "truth-seeker" -> "സത്യസന്ധത തിരഞ്ഞെടുക്കുന്നു, പ്രവർത്തിക്കുംമുമ്പ് വസ്തുതകൾ പരിശോധിക്കുന്നു."
            "clear-voice" -> "ശാന്തമായും വ്യക്തമായും സംസാരിക്കാനും കേൾക്കാനും വളരുന്നു."
            else -> ""
        }
        else -> when (badgeId) {
            "scam-proof-senior" -> "Your child is building sharp instincts for digital safety."
            "kirana-king" -> "Great nose for value, saving, and small-business smarts."
            "team-captain" -> "Stepping up with fairness and follow-through."
            "truth-seeker" -> "Chooses honesty and checks facts before acting."
            "clear-voice" -> "Growing calm, clear ways to speak up and listen."
            else -> ""
        }
    }

    fun lifeReadinessRecHeadline(axis: com.tamixa.domain.LifeReadinessAxisId): String = when (languageCode) {
        "ta" -> when (axis) {
            com.tamixa.domain.LifeReadinessAxisId.TECH ->
                "ஒன்றாக டிஜிட்டல் நியாயத்தை பயிற்சி செய்யுங்கள்"
            com.tamixa.domain.LifeReadinessAxisId.BUSINESS ->
                "பணக் கதைகளை ஒன்றாக கேளுங்கள்"
            com.tamixa.domain.LifeReadinessAxisId.LEADERSHIP ->
                "குழு மற்றும் நியாயம் பற்றிய கதைகள்"
            com.tamixa.domain.LifeReadinessAxisId.ETHICS ->
                "நேர்மை மற்றும் மெதுவான யோசனை கதைகள்"
            com.tamixa.domain.LifeReadinessAxisId.COMMUNICATION ->
                "அமைதியான உரையாடல் பயிற்சி"
        }
        "hi" -> when (axis) {
            com.tamixa.domain.LifeReadinessAxisId.TECH ->
                "साथ में डिजिटल समझ अभ्यास करें"
            com.tamixa.domain.LifeReadinessAxisId.BUSINESS ->
                "पैसे वाली कहानियाँ साथ सुनें"
            com.tamixa.domain.LifeReadinessAxisId.LEADERSHIP ->
                "टीमवर्क और निष्पक्षता की कहानियाँ"
            com.tamixa.domain.LifeReadinessAxisId.ETHICS ->
                "ईमानदारी और धीमी सोच वाली कहानियाँ"
            com.tamixa.domain.LifeReadinessAxisId.COMMUNICATION ->
                "शांत बातचीत का अभ्यास"
        }
        "te" -> when (axis) {
            com.tamixa.domain.LifeReadinessAxisId.TECH ->
                "కలిసి డిజిటల్ విచక్షణ పెంచుకోండి"
            com.tamixa.domain.LifeReadinessAxisId.BUSINESS ->
                "పక్కపక్కనే కూర్చుని డబ్బు కథలు సాధన చేయండి"
            com.tamixa.domain.LifeReadinessAxisId.LEADERSHIP ->
                "జట్టుకృషి, న్యాయం గురించి కథలు"
            com.tamixa.domain.LifeReadinessAxisId.ETHICS ->
                "నిజాయితీ, \"నెమ్మదిగా ఆలోచించడం\" కథలు"
            com.tamixa.domain.LifeReadinessAxisId.COMMUNICATION ->
                "ప్రశాంత సంభాషణ సాధన"
        }
        "kn" -> when (axis) {
            com.tamixa.domain.LifeReadinessAxisId.TECH ->
                "ಒಟ್ಟಿಗೆ ಡಿಜಿಟಲ್ ತಿಳುವಳಿಕೆಯತ್ತ ಗಮನ ಕೊಡಿ"
            com.tamixa.domain.LifeReadinessAxisId.BUSINESS ->
                "ಜೊತೆಯಾಗಿ ಹಣದ ಕಥೆಗಳನ್ನು ಅಭ್ಯಾಸ ಮಾಡಿ"
            com.tamixa.domain.LifeReadinessAxisId.LEADERSHIP ->
                "ತಂಡದ ಕೆಲಸ ಮತ್ತು ನ್ಯಾಯದ ಕುರಿತ ಕಥೆಗಳು"
            com.tamixa.domain.LifeReadinessAxisId.ETHICS ->
                "ಪ್ರಾಮಾಣಿಕತೆ ಮತ್ತು \"ನಿಧಾನವಾಗಿ ಯೋಚಿಸುವ\" ಕಥೆಗಳು"
            com.tamixa.domain.LifeReadinessAxisId.COMMUNICATION ->
                "ಶಾಂತ ಸಂಭಾಷಣೆಯ ಅಭ್ಯಾಸ"
        }
        "ml" -> when (axis) {
            com.tamixa.domain.LifeReadinessAxisId.TECH ->
                "ഒരുമിച്ച് ഡിജിറ്റൽ വിവേകം വളർത്താം"
            com.tamixa.domain.LifeReadinessAxisId.BUSINESS ->
                "പണക്കഥകൾ ഒരുമിച്ച് പരിശീലിക്കാം"
            com.tamixa.domain.LifeReadinessAxisId.LEADERSHIP ->
                "കൂട്ടായ്മയെയും നീതിയെയും കുറിച്ചുള്ള കഥകൾ"
            com.tamixa.domain.LifeReadinessAxisId.ETHICS ->
                "സത്യസന്ധതയും \"പതുക്കെ ചിന്തിക്കലും\" ഉള്ള കഥകൾ"
            com.tamixa.domain.LifeReadinessAxisId.COMMUNICATION ->
                "ശാന്തമായ സംഭാഷണ പരിശീലനം"
        }
        else -> when (axis) {
            com.tamixa.domain.LifeReadinessAxisId.TECH ->
                "Lean into digital judgment together"
            com.tamixa.domain.LifeReadinessAxisId.BUSINESS ->
                "Practice money stories side by side"
            com.tamixa.domain.LifeReadinessAxisId.LEADERSHIP ->
                "Stories about teamwork and fairness"
            com.tamixa.domain.LifeReadinessAxisId.ETHICS ->
                "Honesty and \"slow thinking\" tales"
            com.tamixa.domain.LifeReadinessAxisId.COMMUNICATION ->
                "Calm conversation practice"
        }
    }

    fun lifeReadinessRecMessage(axis: com.tamixa.domain.LifeReadinessAxisId): String = when (languageCode) {
        "ta" -> when (axis) {
            com.tamixa.domain.LifeReadinessAxisId.TECH ->
                "நூலகத்தில் Learn · Simulator அல்லது டிஜிட்டல் பாதுகாப்புக் கதைகளைத் தேர்ந்தெடுங்கள்."
            com.tamixa.domain.LifeReadinessAxisId.BUSINESS ->
                "சேமிப்பு அல்லது குடும்ப பட்ஜெட் பற்றிய கதைகளைத் தேடுங்கள்."
            com.tamixa.domain.LifeReadinessAxisId.LEADERSHIP ->
                "கருணையுடன் மோதலைத் தீர்க்கும் கதைகளைத் தேர்ந்தெடுங்கள்."
            com.tamixa.domain.LifeReadinessAxisId.ETHICS ->
                "உண்மை மற்றும் விளைவுகள் பற்றிய கதைகளை விரும்புங்கள்."
            com.tamixa.domain.LifeReadinessAxisId.COMMUNICATION ->
                "உணர்வுகளை எளிய சொற்களில் பகிர்ந்து கொள்ளுங்கள்."
        }
        "hi" -> when (axis) {
            com.tamixa.domain.LifeReadinessAxisId.TECH ->
                "लाइब्रेरी में Learn · Simulator या डिजिटल सुरक्षा कहानियाँ चुनें।"
            com.tamixa.domain.LifeReadinessAxisId.BUSINESS ->
                "बचत या परिवार बजट वाली कहानियाँ खोजें।"
            com.tamixa.domain.LifeReadinessAxisId.LEADERSHIP ->
                "दया से विवाद सुलझाने वाली कहानियाँ चुनें।"
            com.tamixa.domain.LifeReadinessAxisId.ETHICS ->
                "सच्चाई और परिणामों वाली कहानियाँ पसंद करें।"
            com.tamixa.domain.LifeReadinessAxisId.COMMUNICATION ->
                "भावनाओं को सरल शब्दों में साझा करें।"
        }
        "te" -> when (axis) {
            com.tamixa.domain.LifeReadinessAxisId.TECH ->
                "తర్వాత ఒక Learn · Simulator లేదా డిజిటల్ భద్రత కథ ఎంచుకోండి — ఎంపికలతో ఉండే చిన్న భాగాలు ఆన్‌లైన్ మోసాలను, మర్యాదైన హద్దులను గుర్తించడానికి సహాయపడతాయి."
            com.tamixa.domain.LifeReadinessAxisId.BUSINESS ->
                "పొదుపు, సంపాదన, లేదా కుటుంబ బడ్జెట్ గురించిన లైబ్రరీ కథలు చూడండి — ప్రతి సన్నివేశంలో మీరైతే ఏం చేస్తారో మాట్లాడుకోండి."
            com.tamixa.domain.LifeReadinessAxisId.LEADERSHIP ->
                "పాత్రలు గొడవలు పరిష్కరించే లేదా సహానుభూతితో నడిపించే సాహసాలు ఎంచుకోండి — ఆపి, తర్వాత వాళ్ళు ఏం చేస్తారో అడగండి."
            com.tamixa.domain.LifeReadinessAxisId.ETHICS ->
                "నిజం చెప్పడం, పరిశోధన, పర్యవసానాల గురించిన కథలకు ప్రాధాన్యం ఇవ్వండి — ఇంట్లో చిన్న నిజాయితీ విజయాలను సంబరంగా జరుపుకోండి."
            com.tamixa.domain.LifeReadinessAxisId.COMMUNICATION ->
                "సంభాషణ ప్రశ్నలు ఉన్న కథలు వాడండి; వంతులవారీగా భావాలను సులభమైన మాటల్లో చెప్పండి — ఎలాంటి ఒత్తిడీ లేదు."
        }
        "kn" -> when (axis) {
            com.tamixa.domain.LifeReadinessAxisId.TECH ->
                "ಮುಂದೆ ಒಂದು Learn · Simulator ಅಥವಾ ಡಿಜಿಟಲ್ ಸುರಕ್ಷತೆಯ ಕಥೆ ಆರಿಸಿ — ಆಯ್ಕೆಗಳಿರುವ ಚಿಕ್ಕ ಸಂಚಿಕೆಗಳು ಆನ್‌ಲೈನ್ ವಂಚನೆಗಳನ್ನು ಗುರುತಿಸಲು ಮತ್ತು ದಯೆಯ ಗಡಿಗಳನ್ನು ಕಲಿಯಲು ಸಹಾಯ ಮಾಡುತ್ತವೆ."
            com.tamixa.domain.LifeReadinessAxisId.BUSINESS ->
                "ಉಳಿತಾಯ, ಗಳಿಕೆ ಅಥವಾ ಕುಟುಂಬದ ಬಜೆಟ್ ಕುರಿತ ಲೈಬ್ರರಿ ಕಥೆಗಳನ್ನು ಹುಡುಕಿ — ಪ್ರತಿ ದೃಶ್ಯದಲ್ಲಿ ನೀವು ಏನು ಮಾಡುತ್ತೀರಿ ಎಂದು ಮಾತನಾಡಿ."
            com.tamixa.domain.LifeReadinessAxisId.LEADERSHIP ->
                "ಪಾತ್ರಗಳು ಜಗಳ ಬಗೆಹರಿಸುವ ಅಥವಾ ಸಹಾನುಭೂತಿಯಿಂದ ಮುನ್ನಡೆಸುವ ಸಾಹಸಗಳನ್ನು ಆರಿಸಿ — ವಿರಾಮ ಕೊಟ್ಟು ಅವರು ಮುಂದೆ ಏನು ಮಾಡಬಹುದು ಎಂದು ಕೇಳಿ."
            com.tamixa.domain.LifeReadinessAxisId.ETHICS ->
                "ಸತ್ಯ ಹೇಳುವುದು, ಸಂಶೋಧನೆ ಮತ್ತು ಪರಿಣಾಮಗಳ ಕುರಿತ ಕಥೆಗಳಿಗೆ ಆದ್ಯತೆ ನೀಡಿ — ಮನೆಯಲ್ಲಿ ಸಣ್ಣ ಪ್ರಾಮಾಣಿಕ ಗೆಲುವುಗಳನ್ನು ಸಂಭ್ರಮಿಸಿ."
            com.tamixa.domain.LifeReadinessAxisId.COMMUNICATION ->
                "ಸಂಭಾಷಣೆಯ ಪ್ರಶ್ನೆಗಳಿರುವ ಕಥೆಗಳನ್ನು ಬಳಸಿ; ಸರದಿಯಂತೆ ಭಾವನೆಗಳನ್ನು ಸರಳ ಪದಗಳಲ್ಲಿ ಹೆಸರಿಸಿ — ಪ್ರದರ್ಶನದ ಒತ್ತಡವಿಲ್ಲ."
        }
        "ml" -> when (axis) {
            com.tamixa.domain.LifeReadinessAxisId.TECH ->
                "അടുത്തതായി ഒരു പഠനം · സിമുലേറ്റർ അല്ലെങ്കിൽ ഡിജിറ്റൽ സുരക്ഷാ കഥ തിരഞ്ഞെടുക്കൂ — തിരഞ്ഞെടുപ്പുകളുള്ള ചെറിയ എപ്പിസോഡുകൾ ഓൺലൈൻ തട്ടിപ്പുകളും സൗമ്യമായ അതിരുകളും തിരിച്ചറിയാൻ സഹായിക്കും."
            com.tamixa.domain.LifeReadinessAxisId.BUSINESS ->
                "സമ്പാദ്യം, വരുമാനം, കുടുംബ ബജറ്റ് എന്നിവയെക്കുറിച്ചുള്ള ലൈബ്രറി കഥകൾ നോക്കൂ — ഓരോ രംഗത്തിലും നിങ്ങൾ എന്തു ചെയ്യുമെന്ന് സംസാരിക്കൂ."
            com.tamixa.domain.LifeReadinessAxisId.LEADERSHIP ->
                "കഥാപാത്രങ്ങൾ തർക്കം പരിഹരിക്കുകയോ സഹാനുഭൂതിയോടെ നയിക്കുകയോ ചെയ്യുന്ന സാഹസിക കഥകൾ തിരഞ്ഞെടുക്കൂ — നിർത്തി, അവർ അടുത്തതായി എന്തു ചെയ്യുമെന്ന് ചോദിക്കൂ."
            com.tamixa.domain.LifeReadinessAxisId.ETHICS ->
                "സത്യം പറയൽ, അന്വേഷണം, പ്രവൃത്തിയുടെ ഫലങ്ങൾ എന്നിവയെക്കുറിച്ചുള്ള കഥകൾ തിരഞ്ഞെടുക്കൂ — വീട്ടിലെ ചെറിയ സത്യസന്ധ വിജയങ്ങൾ ആഘോഷിക്കൂ."
            com.tamixa.domain.LifeReadinessAxisId.COMMUNICATION ->
                "സംഭാഷണ ചോദ്യങ്ങളുള്ള കഥകൾ ഉപയോഗിക്കൂ; ലളിതമായ വാക്കുകളിൽ വികാരങ്ങൾക്ക് പേരിടാൻ ഊഴമനുസരിച്ച് ശ്രമിക്കൂ — പ്രകടനത്തിന്റെ സമ്മർദ്ദമില്ലാതെ."
        }
        else -> when (axis) {
            com.tamixa.domain.LifeReadinessAxisId.TECH ->
                "Pick a Learn · Simulator or digital safety tale next — short episodes with choices help spot scams and kind boundaries online."
            com.tamixa.domain.LifeReadinessAxisId.BUSINESS ->
                "Look for library tales about saving, earning, or family budgets — chat about what you’d do in each scene."
            com.tamixa.domain.LifeReadinessAxisId.LEADERSHIP ->
                "Choose adventures where characters resolve conflict or lead with empathy — pause and ask what they’d try next."
            com.tamixa.domain.LifeReadinessAxisId.ETHICS ->
                "Favor stories about telling the truth, research, and consequences — celebrate small honest wins at home."
            com.tamixa.domain.LifeReadinessAxisId.COMMUNICATION ->
                "Use stories with dialogue prompts; take turns naming feelings in plain words — no pressure to perform."
        }
    }
}
