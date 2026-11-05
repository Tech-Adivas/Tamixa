package com.tamixa.ui.strings

/** Rhymes library copy (same language switch as [Strings]). Rhyme titles / lyrics come from the server. */
object RhymeStrings {
    private val lang: String get() = Strings.languageCode

    private fun t(ta: String, ka: String, ml: String, te: String, hi: String, en: String): String = when (lang) {
        "ta" -> ta
        "ka" -> ka
        "ml" -> ml
        "te" -> te
        "hi" -> hi
        else -> en
    }

    fun title(): String = Strings.categoryRhymes()

    fun intro(): String = t(
        "ஒரு பாடலைத் தேர்ந்தெடுத்து கேள்!", "ಒಂದು ಪದ್ಯ ಆರಿಸಿ ಕೇಳು!", "ഒരു പാട്ട് തിരഞ്ഞെടുത്ത് കേൾക്കൂ!",
        "ఒక పద్యం ఎంచుకుని విను!", "एक कविता चुनो और सुनो!", "Pick a rhyme and listen!",
    )

    fun searchHint(): String = t("பாடலைத் தேடு", "ಪದ್ಯ ಹುಡುಕು", "പാട്ട് തിരയൂ", "పద్యం వెతుకు", "कविता खोजो", "Search rhymes")
    fun all(): String = t("எல்லாம்", "ಎಲ್ಲಾ", "എല്ലാം", "అన్నీ", "सभी", "All")
    fun empty(): String = t("பாடல்கள் இல்லை", "ಪದ್ಯಗಳಿಲ್ಲ", "പാട്ടുകളില്ല", "పద్యాలు లేవు", "कोई कविता नहीं", "No rhymes found")
    fun loadFailed(): String = t(
        "பாடல்களை ஏற்ற முடியவில்லை", "ಪದ್ಯಗಳನ್ನು ತರಲು ಆಗಲಿಲ್ಲ", "പാട്ടുകൾ ലോഡ് ചെയ്യാനായില്ല",
        "పద్యాలు లోడ్ కాలేదు", "कविताएँ लोड नहीं हुईं", "Couldn't load rhymes",
    )
    fun retry(): String = t("மீண்டும் முயல்", "ಮತ್ತೆ ಪ್ರಯತ್ನಿಸು", "വീണ്ടും ശ്രമിക്കൂ", "మళ్లీ ప్రయత్నించు", "फिर कोशिश करो", "Try again")

    fun category(key: String): String = when (key) {
        "bedtime" -> t("தூக்கம்", "ನಿದ್ದೆ", "ഉറക്കം", "నిద్ర", "सोने का समय", "Bedtime")
        "animals" -> t("விலங்குகள்", "ಪ್ರಾಣಿಗಳು", "മൃഗങ്ങൾ", "జంతువులు", "जानवर", "Animals")
        "counting" -> t("எண்ணுதல்", "ಎಣಿಕೆ", "എണ്ണൽ", "లెక్కలు", "गिनती", "Counting")
        "play" -> t("விளையாட்டு", "ಆಟ", "കളി", "ఆట", "खेल", "Play")
        "food" -> t("உணவு", "ಆಹಾರ", "ഭക്ഷണം", "ఆహారం", "खाना", "Food")
        "classic" -> t("பழமையானவை", "ಹಳೆಯವು", "പഴയവ", "పాతవి", "पुरानी", "Classics")
        else -> key.replace('-', ' ').replaceFirstChar { it.uppercase() }
    }

    fun ages(min: Int, max: Int): String = t(
        "வயது $min–$max", "ವಯಸ್ಸು $min–$max", "പ്രായം $min–$max", "వయస్సు $min–$max", "उम्र $min–$max", "Ages $min–$max",
    )

    fun voice(): String = t("குரல்", "ಧ್ವನಿ", "ശബ്ദം", "స్వరం", "आवाज़", "Voice")
    fun narrator(): String = t("டமிக்ஸா குரல்", "ಟ್ಯಾಮಿಕ್ಸಾ ಧ್ವನಿ", "ടമിക്സ ശബ്ദം", "టామిక్సా స్వరం", "टैमिक्सा की आवाज़", "Tamixa narrator")
    fun myVoice(n: Int, total: Int): String = if (total <= 1) Strings.myVoiceLabel() else "${Strings.myVoiceLabel()} $n"

    /** Honest label: cloned voices read rhymes aloud rhythmically; they do not sing. */
    fun spokenNote(): String = t(
        "இந்தப் பாடல் தாளத்துடன் வாசிக்கப்படும் (பாடப்படாது).",
        "ಈ ಪದ್ಯವನ್ನು ತಾಳಬದ್ಧವಾಗಿ ಓದಲಾಗುತ್ತದೆ (ಹಾಡುವುದಿಲ್ಲ).",
        "ഈ പാട്ട് താളത്തിൽ വായിക്കും (പാടില്ല).",
        "ఈ పద్యం లయబద్ధంగా చదవబడుతుంది (పాడబడదు).",
        "यह कविता लय में पढ़ी जाएगी (गाई नहीं जाएगी)।",
        "Read aloud in rhythm (spoken, not sung).",
    )

    fun preparing(): String = t(
        "குரலைத் தயார் செய்கிறோம்…", "ಧ್ವನಿ ಸಿದ್ಧಪಡಿಸುತ್ತಿದ್ದೇವೆ…", "ശബ്ദം തയ്യാറാക്കുന്നു…",
        "స్వరం సిద్ధం చేస్తున్నాం…", "आवाज़ तैयार कर रहे हैं…", "Getting the voice ready…",
    )
    fun narrationFailed(): String = t(
        "இப்போது கேட்க முடியவில்லை. மீண்டும் முயலவும்.", "ಈಗ ಕೇಳಲು ಆಗುತ್ತಿಲ್ಲ. ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ.",
        "ഇപ്പോൾ കേൾക്കാനാവുന്നില്ല. വീണ്ടും ശ്രമിക്കൂ.", "ఇప్పుడు వినలేకపోతున్నాం. మళ్లీ ప్రయత్నించండి.",
        "अभी सुन नहीं सकते। फिर कोशिश करें।", "Couldn't play this right now. Please try again.",
    )
    fun upgradeNeeded(): String = t(
        "உங்கள் குரலுக்கு பிரீமியம் திட்டம் தேவை", "ನಿಮ್ಮ ಧ್ವನಿಗೆ ಪ್ರೀಮಿಯಂ ಯೋಜನೆ ಬೇಕು", "നിങ്ങളുടെ ശബ്ദത്തിന് പ്രീമിയം പ്ലാൻ വേണം",
        "మీ స్వరానికి ప్రీమియం ప్లాన్ అవసరం", "आपकी आवाज़ के लिए प्रीमियम प्लान चाहिए", "Your voice needs a premium plan",
    )

    fun play(): String = t("கேள்", "ಕೇಳು", "കേൾക്കൂ", "విను", "सुनो", "Play")
    fun pause(): String = t("நிறுத்து", "ನಿಲ್ಲಿಸು", "നിർത്തൂ", "ఆపు", "रोको", "Pause")
    fun replay(): String = t("மீண்டும்", "ಮತ್ತೆ", "വീണ്ടും", "మళ్లీ", "फिर से", "Replay")
    fun repeat(): String = t("திரும்பத் திரும்ப", "ಪುನರಾವರ್ತನೆ", "ആവർത്തിക്കൂ", "పునరావృతం", "दोहराओ", "Repeat")
    fun speed(): String = t("வேகம்", "ವೇಗ", "വേഗം", "వేగం", "गति", "Speed")
    fun lyrics(): String = t("வரிகள்", "ಸಾಹಿತ್ಯ", "വരികൾ", "పదాలు", "बोल", "Words")
    fun source(): String = t("மூலம்", "ಮೂಲ", "ഉറവിടം", "మూలం", "स्रोत", "Source")
}
