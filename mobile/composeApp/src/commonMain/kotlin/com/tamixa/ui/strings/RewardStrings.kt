package com.tamixa.ui.strings

/** Shared Tamixa reward wording for every game. [lang] lets a game keep one language per session (Word Detective). */
object RewardStrings {
    private fun t(lang: String, ta: String, ka: String, ml: String, te: String, hi: String, en: String): String = when (lang) {
        "ta" -> ta
        "kn" -> ka
        "ml" -> ml
        "te" -> te
        "hi" -> hi
        else -> en
    }

    fun saving(lang: String) = t(lang, "பரிசுகளைச் சேமிக்கிறது…", "ಬಹುಮಾನಗಳನ್ನು ಉಳಿಸಲಾಗುತ್ತಿದೆ…", "സമ്മാനങ്ങൾ സേവ് ചെയ്യുന്നു…", "బహుమతులు సేవ్ అవుతున్నాయి…", "इनाम सहेजे जा रहे हैं…", "Saving your rewards…")
    fun pending(lang: String) = t(
        lang,
        "உன் பரிசுகள் பாதுகாப்பாக உள்ளன; இணையம் வந்ததும் சேர்க்கப்படும்.",
        "ನಿನ್ನ ಬಹುಮಾನಗಳು ಸುರಕ್ಷಿತ; ಇಂಟರ್ನೆಟ್ ಬಂದಾಗ ಸೇರಿಸಲಾಗುವುದು.",
        "നിന്റെ സമ്മാനങ്ങൾ സുരക്ഷിതം; ഇന്റർനെറ്റ് വന്നാൽ ചേർക്കും.",
        "నీ బహుమతులు భద్రంగా ఉన్నాయి; ఇంటర్నెట్ రాగానే జోడిస్తాం.",
        "तुम्हारे इनाम सुरक्षित हैं; इंटरनेट आते ही जुड़ जाएँगे।",
        "Your rewards are safe and will be added when you're back online.",
    )
    fun notCounted(lang: String) = t(lang, "இந்த முறை பரிசு இல்லை.", "ಈ ಬಾರಿ ಬಹುಮಾನವಿಲ್ಲ.", "ഇത്തവണ സമ്മാനമില്ല.", "ఈసారి బహుమతి లేదు.", "इस बार कोई इनाम नहीं।", "No rewards for this one.")
    fun earned(lang: String) = t(lang, "நீ பெற்றது", "ನೀನು ಗಳಿಸಿದ್ದು", "നീ നേടിയത്", "నువ్వు సంపాదించినవి", "तुमने कमाया", "You earned")
    fun alreadyEarned(lang: String) = t(
        lang,
        "இந்த நிலைக்கான நட்சத்திரங்கள் ஏற்கனவே உன்னிடம் உள்ளன. இன்னும் சிறப்பாகச் செய்து புதியவை பெறு!",
        "ಈ ಹಂತದ ನಕ್ಷತ್ರಗಳು ಈಗಾಗಲೇ ನಿನ್ನ ಬಳಿ ಇವೆ. ಇನ್ನೂ ಚೆನ್ನಾಗಿ ಆಡಿ ಹೊಸವು ಗಳಿಸು!",
        "ഈ ലെവലിന്റെ നക്ഷത്രങ്ങൾ നിന്റെ കയ്യിലുണ്ട്. കൂടുതൽ നന്നായി കളിച്ച് പുതിയവ നേടൂ!",
        "ఈ స్థాయి నక్షత్రాలు ఇప్పటికే నీ దగ్గర ఉన్నాయి. ఇంకా బాగా ఆడి కొత్తవి సంపాదించు!",
        "इस स्तर के सितारे तुम्हारे पास पहले से हैं। और अच्छा खेलकर नए पाओ!",
        "You already have this level's stars. Play even better to earn more!",
    )

    /** Server achievement titles are English; known ones are shown in the session language. */
    fun achievement(type: String, fallbackTitle: String, lang: String): String = when (type) {
        "FIRST_GAME_WIN" -> t(lang, "முதல் வெற்றி", "ಮೊದಲ ಗೆಲುವು", "ആദ്യ വിജയം", "మొదటి గెలుపు", "पहली जीत", "First win")
        "STAR_COLLECTOR_10" -> t(lang, "நட்சத்திரச் சேகரிப்பாளர்", "ನಕ್ಷತ್ರ ಸಂಗ್ರಾಹಕ", "നക്ഷത്ര ശേഖരകൻ", "నక్షత్రాల సేకర్త", "सितारा संग्राहक", "Star collector")
        "STAR_COLLECTOR_50" -> t(lang, "நட்சத்திர வேட்டையர்", "ನಕ್ಷತ್ರ ಬೇಟೆಗಾರ", "നക്ഷത്ര വേട്ടക്കാരൻ", "నక్షత్ర వేటగాడు", "सितारा शिकारी", "Star hunter")
        "STAR_COLLECTOR_150" -> t(lang, "சூப்பர் நட்சத்திரம்", "ಸೂಪರ್ ಸ್ಟಾರ್", "സൂപ്പർ സ്റ്റാർ", "సూపర్ స్టార్", "सुपरस्टार", "Superstar")
        "LEVELS_25" -> t(lang, "நிலை ஏறுபவர்", "ಹಂತ ಏರುವವನು", "ലെവൽ കയറ്റക്കാരൻ", "స్థాయి అధిరోహకుడు", "स्तर पर्वतारोही", "Level climber")
        "LEVELS_100" -> t(lang, "நிலை சாம்பியன்", "ಹಂತ ಚಾಂಪಿಯನ್", "ലെവൽ ചാമ്പ്യൻ", "స్థాయి ఛాంపియన్", "स्तर चैंपियन", "Level champion")
        "ALL_GAMES" -> t(lang, "விளையாட்டு ஆய்வாளர்", "ಆಟದ ಅನ್ವೇಷಕ", "കളി പര്യവേക്ഷകൻ", "ఆటల అన్వేషకుడు", "खेल खोजी", "Game explorer")
        else -> fallbackTitle
    }
}
