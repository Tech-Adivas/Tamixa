package com.tamixa.ui.strings

/** Settings → Appearance (theme picker). Tamil and English; other languages fall back to English. */
object AppearanceStrings {
    private fun t(ta: String, en: String, hi: String? = null, te: String? = null, kn: String? = null, ml: String? = null) =
        Strings.pick(en, ta, hi, te, kn, ml)

    fun appearance() = t("தோற்றம்", "Appearance", hi = "रूप-रंग", te = "రూపం", kn = "ನೋಟ", ml = "രൂപഭാവം")
    fun theme() = t("தீம்", "Theme", hi = "थीम", te = "థీమ్", kn = "ಥೀಮ್", ml = "തീം")
    fun modern() = t("நவீனம்", "Modern", hi = "आधुनिक", te = "ఆధునికం", kn = "ಆಧುನಿಕ", ml = "ആധുനികം")
    fun modernHint() = t("வண்ண வானம்", "Pastel sky", hi = "हल्का आसमानी", te = "లేత ఆకాశం", kn = "ತಿಳಿ ಬಣ್ಣದ ಆಕಾಶ", ml = "പാസ്റ്റൽ ആകാശം")
    fun ancient() = t("பாரம்பரியம்", "Ancient", hi = "प्राचीन", te = "ప్రాచీనం", kn = "ಪ್ರಾಚೀನ", ml = "പുരാതനം")
    fun ancientHint() = t("தமிழ் மரபு", "Tamil heritage", hi = "तमिल विरासत", te = "తమిళ వారసత్వం", kn = "ತಮಿಳು ಪರಂಪರೆ", ml = "തമിഴ് പൈതൃകം")
    fun twilight() = t("அந்தி", "Twilight", hi = "संध्या", te = "సంధ్య", kn = "ಸಂಜೆ", ml = "സന്ധ്യ")
    fun twilightHint() = t("திறந்த உலகம்", "Open world", hi = "खुली दुनिया", te = "ఓపెన్ వరల్డ్", kn = "ತೆರೆದ ಜಗತ್ತು", ml = "തുറന്ന ലോകം")
    fun selected() = t("தேர்ந்தெடுக்கப்பட்டது", "Selected", hi = "चुना गया", te = "ఎంచుకోబడింది", kn = "ಆಯ್ಕೆ ಮಾಡಲಾಗಿದೆ", ml = "തിരഞ്ഞെടുത്തു")
}
