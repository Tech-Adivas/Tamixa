package com.tamixa.ui.strings

import com.tamixa.discovery.DiscoveryCategory

/**
 * "Do You Know?" labels; follow the app language. Never judging words (no "wrong", "failed", scores).
 * Non-English text is AI-drafted and needs native-speaker review before release.
 */
object DoYouKnowStrings {
    private fun t(en: String, ta: String? = null, hi: String? = null, te: String? = null, kn: String? = null, ml: String? = null) =
        Strings.pick(en, ta, hi, te, kn, ml)

    val lang: String get() = Strings.languageCode

    // Home banner
    fun doYouKnow() = t(
        "Do You Know?", ta = "உங்களுக்குத் தெரியுமா?", hi = "क्या आप जानते हैं?", te = "మీకు తెలుసా?",
        kn = "ನಿಮಗೆ ಗೊತ್ತೇ?", ml = "നിങ്ങൾക്കറിയാമോ?",
    )
    fun todaysDiscovery() = t(
        "Today's Discovery", ta = "இன்றைய கண்டுபிடிப்பு", hi = "आज की खोज", te = "ఈరోజు ఆవిష్కరణ",
        kn = "ಇಂದಿನ ಅನ್ವೇಷಣೆ", ml = "ഇന്നത്തെ കണ്ടെത്തൽ",
    )
    fun discover() = t("Discover", ta = "கண்டுபிடி", hi = "खोजो", te = "కనుక్కో", kn = "ಕಂಡುಹಿಡಿ", ml = "കണ്ടെത്താം")
    fun seeAgain() = t("See Again", ta = "மீண்டும் பார்", hi = "फिर से देखो", te = "మళ్ళీ చూడు", kn = "ಮತ್ತೆ ನೋಡು", ml = "വീണ്ടും കാണാം")
    fun volumeExplored(volume: Int) = t(
        "Volume $volume explored!", ta = "தொகுதி $volume முழுவதும் பார்த்தாயிற்று!", hi = "भाग $volume पूरा देख लिया!",
        te = "భాగం $volume పూర్తిగా చూశావు!", kn = "ಭಾಗ $volume ಪೂರ್ತಿ ನೋಡಿದೆ!", ml = "ഭാഗം $volume മുഴുവൻ കണ്ടു!",
    )
    fun volumeExploredBody() = t(
        "You've seen every discovery for now. New ones are on the way!",
        ta = "இப்போதைக்கு எல்லாக் கண்டுபிடிப்புகளையும் பார்த்துவிட்டாய். புதியவை விரைவில் வரும்!",
        hi = "अभी के लिए तुमने सारी खोजें देख लीं। नई खोजें जल्द आ रही हैं!",
        te = "ఇప్పటికి అన్ని ఆవిష్కరణలూ చూశావు. కొత్తవి త్వరలో వస్తున్నాయి!",
        kn = "ಸದ್ಯಕ್ಕೆ ಎಲ್ಲಾ ಅನ್ವೇಷಣೆಗಳನ್ನೂ ನೋಡಿದೆ. ಹೊಸವು ಬೇಗ ಬರಲಿವೆ!",
        ml = "ഇപ്പോഴത്തേക്ക് എല്ലാ കണ്ടെത്തലുകളും കണ്ടു. പുതിയവ ഉടൻ വരുന്നു!",
    )
    fun somethingSurprising() = t(
        "Something surprising is waiting…", ta = "ஒரு ஆச்சரியம் காத்திருக்கிறது…", hi = "कुछ मज़ेदार इंतज़ार कर रहा है…",
        te = "ఒక ఆశ్చర్యం ఎదురుచూస్తోంది…", kn = "ಒಂದು ಅಚ್ಚರಿ ಕಾಯುತ್ತಿದೆ…", ml = "ഒരു അത്ഭുതം കാത്തിരിക്കുന്നു…",
    )
    fun loadingDiscovery() = t(
        "Getting today's discovery…", ta = "இன்றைய கண்டுபிடிப்பு வருகிறது…", hi = "आज की खोज आ रही है…",
        te = "ఈరోజు ఆవిష్కరణ వస్తోంది…", kn = "ಇಂದಿನ ಅನ್ವೇಷಣೆ ಬರುತ್ತಿದೆ…", ml = "ഇന്നത്തെ കണ്ടെത്തൽ വരുന്നു…",
    )
    fun openDiscovery() = t(
        "Open today's discovery", ta = "இன்றைய கண்டுபிடிப்பைத் திற", hi = "आज की खोज खोलो",
        te = "ఈరోజు ఆవిష్కరణను తెరువు", kn = "ಇಂದಿನ ಅನ್ವೇಷಣೆ ತೆರೆ", ml = "ഇന്നത്തെ കണ്ടെത്തൽ തുറക്കൂ",
    )

    // Discovery screen
    fun tellMe() = t("Tell Me!", ta = "சொல்லு!", hi = "मुझे बताओ!", te = "నాకు చెప్పు!", kn = "ನನಗೆ ಹೇಳು!", ml = "എന്നോട് പറയൂ!")
    fun whatDoYouThink() = t(
        "What do you think?", ta = "நீ என்ன நினைக்கிறாய்?", hi = "तुम्हें क्या लगता है?", te = "నువ్వు ఏమనుకుంటున్నావు?",
        kn = "ನಿನಗೆ ಏನು ಅನ್ನಿಸುತ್ತದೆ?", ml = "നിനക്ക് എന്ത് തോന്നുന്നു?",
    )
    fun revealIt() = t("Show me!", ta = "காட்டு!", hi = "दिखाओ!", te = "చూపించు!", kn = "ತೋರಿಸು!", ml = "കാണിക്കൂ!")
    fun next() = t("Next", ta = "அடுத்து", hi = "आगे", te = "తర్వాత", kn = "ಮುಂದೆ", ml = "അടുത്തത്")
    fun yesItIs(answer: String) = t(
        "Yes — $answer!", ta = "ஆமாம் — $answer!", hi = "हाँ — $answer!", te = "అవును — $answer!", kn = "ಹೌದು — $answer!", ml = "അതെ — $answer!",
    )
    fun goodGuess(answer: String) = t(
        "Good guess! It's $answer.", ta = "நல்ல யூகம்! அது $answer.", hi = "अच्छा अंदाज़ा! यह $answer है।",
        te = "మంచి ఊహ! అది $answer.", kn = "ಒಳ್ಳೆಯ ಊಹೆ! ಅದು $answer.", ml = "നല്ല ഊഹം! അത് $answer ആണ്.",
    )
    fun youFoundIt() = t(
        "You found it!", ta = "கண்டுபிடித்துவிட்டாய்!", hi = "तुमने ढूँढ लिया!", te = "కనిపెట్టేశావు!", kn = "ಕಂಡುಹಿಡಿದೆ!", ml = "നീ കണ്ടെത്തി!",
    )
    fun lookHere(answer: String) = t(
        "Look — it's $answer!", ta = "பார் — அது $answer!", hi = "देखो — यह $answer है!", te = "చూడు — అది $answer!",
        kn = "ನೋಡು — ಅದು $answer!", ml = "നോക്കൂ — അത് $answer ആണ്!",
    )
    fun whyTitle() = t("Why?", ta = "ஏன்?", hi = "क्यों?", te = "ఎందుకు?", kn = "ಏಕೆ?", ml = "എന്തുകൊണ്ട്?")
    fun exploreMore() = t(
        "Explore More", ta = "மேலும் ஆராய்", hi = "और जानो", te = "ఇంకా తెలుసుకో", kn = "ಇನ್ನಷ್ಟು ತಿಳಿ", ml = "കൂടുതൽ അറിയാം",
    )
    fun tryIt() = t("Try It", ta = "செய்து பார்", hi = "करके देखो", te = "చేసి చూడు", kn = "ಮಾಡಿ ನೋಡು", ml = "ചെയ്തുനോക്കാം")
    fun savedToDiscoveries() = t(
        "Saved to My Discoveries", ta = "என் கண்டுபிடிப்புகளில் சேமிக்கப்பட்டது", hi = "मेरी खोजें में सहेजा गया",
        te = "నా ఆవిష్కరణల్లో దాచబడింది", kn = "ನನ್ನ ಅನ್ವೇಷಣೆಗಳಲ್ಲಿ ಉಳಿಸಲಾಗಿದೆ", ml = "എന്റെ കണ്ടെത്തലുകളിൽ സൂക്ഷിച്ചു",
    )
    fun done() = t("Done", ta = "முடிந்தது", hi = "हो गया", te = "అయిపోయింది", kn = "ಮುಗಿಯಿತು", ml = "കഴിഞ്ഞു")
    fun scientistsThink() = t(
        "Scientists are still finding out", ta = "விஞ்ஞானிகள் இன்னும் கண்டறிந்து வருகிறார்கள்", hi = "वैज्ञानिक अभी भी पता लगा रहे हैं",
        te = "శాస్త్రవేత్తలు ఇంకా కనుగొంటున్నారు", kn = "ವಿಜ್ಞಾನಿಗಳು ಇನ್ನೂ ಕಂಡುಹಿಡಿಯುತ್ತಿದ್ದಾರೆ", ml = "ശാസ്ത്രജ്ഞർ ഇപ്പോഴും കണ്ടെത്തിക്കൊണ്ടിരിക്കുന്നു",
    )
    fun asOf(date: String) = t(
        "Fact checked as of $date", ta = "$date நிலவரப்படி சரிபார்க்கப்பட்டது", hi = "$date तक जाँचा गया तथ्य",
        te = "$date నాటికి తనిఖీ చేసిన విషయం", kn = "$date ರ ವರೆಗೆ ಪರಿಶೀಲಿಸಿದ ಸಂಗತಿ", ml = "$date വരെ പരിശോധിച്ച വിവരം",
    )
    fun adultHelpNeeded() = t(
        "This activity needs a grown-up to help.", ta = "இந்தச் செயலுக்கு ஒரு பெரியவரின் உதவி தேவை.",
        hi = "इस गतिविधि में किसी बड़े की मदद चाहिए।", te = "ఈ పనికి పెద్దవారి సహాయం కావాలి.",
        kn = "ಈ ಚಟುವಟಿಕೆಗೆ ದೊಡ್ಡವರ ಸಹಾಯ ಬೇಕು.", ml = "ഈ പ്രവർത്തനത്തിന് മുതിർന്നവരുടെ സഹായം വേണം.",
    )
    fun askGrownUpFirst() = t(
        "Ask a grown-up to join you!", ta = "ஒரு பெரியவரை உன்னுடன் சேரச் சொல்!", hi = "किसी बड़े को साथ बुलाओ!",
        te = "పెద్దవారిని నీతో రమ్మని అడుగు!", kn = "ದೊಡ್ಡವರನ್ನು ಜೊತೆಗೆ ಕರೆ!", ml = "ഒരു മുതിർന്നയാളെ കൂടെ വിളിക്കൂ!",
    )
    fun letsGo() = t("Let's Go", ta = "போகலாம்", hi = "चलो चलें", te = "వెళ్దాం", kn = "ಹೋಗೋಣ", ml = "പോകാം")
    fun notNow() = t("Not now", ta = "இப்போது வேண்டாம்", hi = "अभी नहीं", te = "ఇప్పుడు వద్దు", kn = "ಈಗ ಬೇಡ", ml = "ഇപ്പോൾ വേണ്ട")
    fun illustrationOf(title: String) = t(
        "Picture of $title", ta = "$title படம்", hi = "$title का चित्र", te = "$title చిత్రం", kn = "$title ಚಿತ್ರ", ml = "$title ചിത്രം",
    )

    // My Discoveries
    fun myDiscoveries() = t(
        "My Discoveries", ta = "என் கண்டுபிடிப்புகள்", hi = "मेरी खोजें", te = "నా ఆవిష్కరణలు", kn = "ನನ್ನ ಅನ್ವೇಷಣೆಗಳು", ml = "എന്റെ കണ്ടെത്തലുകൾ",
    )
    fun myDiscoveriesSubtitle() = t(
        "Things I've discovered", ta = "நான் கண்டுபிடித்தவை", hi = "जो मैंने खोजा", te = "నేను కనుగొన్నవి",
        kn = "ನಾನು ಕಂಡುಹಿಡಿದವು", ml = "ഞാൻ കണ്ടെത്തിയവ",
    )
    fun noDiscoveriesYet() = t(
        "Your discoveries will show up here. Open today's Do You Know? to start!",
        ta = "உன் கண்டுபிடிப்புகள் இங்கே தெரியும். தொடங்க இன்றைய \"உங்களுக்குத் தெரியுமா?\" திற!",
        hi = "तुम्हारी खोजें यहाँ दिखेंगी। शुरू करने के लिए आज का \"क्या आप जानते हैं?\" खोलो!",
        te = "నీ ఆవిష్కరణలు ఇక్కడ కనిపిస్తాయి. మొదలుపెట్టడానికి ఈరోజు \"మీకు తెలుసా?\" తెరువు!",
        kn = "ನಿನ್ನ ಅನ್ವೇಷಣೆಗಳು ಇಲ್ಲಿ ಕಾಣುತ್ತವೆ. ಶುರು ಮಾಡಲು ಇಂದಿನ \"ನಿಮಗೆ ಗೊತ್ತೇ?\" ತೆರೆ!",
        ml = "നിന്റെ കണ്ടെത്തലുകൾ ഇവിടെ കാണാം. തുടങ്ങാൻ ഇന്നത്തെ \"നിങ്ങൾക്കറിയാമോ?\" തുറക്കൂ!",
    )
    fun seen(date: String) = t(
        "Seen $date", ta = "$date அன்று பார்த்தது", hi = "$date को देखा", te = "$date న చూశావు", kn = "$date ರಂದು ನೋಡಿದ್ದು", ml = "$date ന് കണ്ടത്",
    )

    // Remember?
    fun remember() = t("Remember?", ta = "நினைவிருக்கிறதா?", hi = "याद है?", te = "గుర్తుందా?", kn = "ನೆನಪಿದೆಯಾ?", ml = "ഓർമ്മയുണ്ടോ?")
    fun thatsIt() = t("That's it!", ta = "அதேதான்!", hi = "बिल्कुल सही!", te = "అదే!", kn = "ಅದೇ!", ml = "അതുതന്നെ!")
    fun almost(answer: String) = t(
        "Almost! It's $answer.", ta = "கிட்டத்தட்ட! அது $answer.", hi = "लगभग! यह $answer है।", te = "దాదాపు! అది $answer.",
        kn = "ಹೆಚ್ಚುಕಡಿಮೆ! ಅದು $answer.", ml = "ഏകദേശം! അത് $answer ആണ്.",
    )

    fun category(c: DiscoveryCategory) = when (c) {
        DiscoveryCategory.Animals -> t("Animals", ta = "விலங்குகள்", hi = "जानवर", te = "జంతువులు", kn = "ಪ್ರಾಣಿಗಳು", ml = "മൃഗങ്ങൾ")
        DiscoveryCategory.India -> t("India", ta = "இந்தியா", hi = "भारत", te = "భారతదేశం", kn = "ಭಾರತ", ml = "ഇന്ത്യ")
        DiscoveryCategory.Space -> t("Space", ta = "விண்வெளி", hi = "अंतरिक्ष", te = "అంతరిక్షం", kn = "ಬಾಹ್ಯಾಕಾಶ", ml = "ബഹിരാകാശം")
        DiscoveryCategory.Body -> t("Human Body", ta = "மனித உடல்", hi = "मानव शरीर", te = "మానవ శరీరం", kn = "ಮಾನವ ದೇಹ", ml = "മനുഷ്യശരീരം")
        DiscoveryCategory.Nature -> t("Nature", ta = "இயற்கை", hi = "प्रकृति", te = "ప్రకృతి", kn = "ಪ್ರಕೃತಿ", ml = "പ്രകൃതി")
        DiscoveryCategory.Science -> t("Science", ta = "அறிவியல்", hi = "विज्ञान", te = "విజ్ఞానం", kn = "ವಿಜ್ಞಾನ", ml = "ശാസ്ത്രം")
        DiscoveryCategory.Dinosaurs -> t("Dinosaurs", ta = "டைனோசர்கள்", hi = "डायनासोर", te = "డైనోసార్లు", kn = "ಡೈನೋಸಾರ್‌ಗಳು", ml = "ദിനോസറുകൾ")
        DiscoveryCategory.Inventions -> t("Inventions", ta = "கண்டுபிடிப்புகள்", hi = "आविष्कार", te = "ఆవిష్కరణలు", kn = "ಆವಿಷ್ಕಾರಗಳು", ml = "കണ്ടുപിടിത്തങ്ങൾ")
        DiscoveryCategory.Art -> t("Art", ta = "கலை", hi = "कला", te = "కళ", kn = "ಕಲೆ", ml = "കല")
        DiscoveryCategory.Earth -> t("Earth", ta = "பூமி", hi = "पृथ्वी", te = "భూమి", kn = "ಭೂಮಿ", ml = "ഭൂമി")
    }
}
