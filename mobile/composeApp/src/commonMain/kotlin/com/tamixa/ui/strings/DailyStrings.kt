package com.tamixa.ui.strings

import com.tamixa.domain.DailyCategories
import com.tamixa.domain.DailyAgeBand

/**
 * Fun & Learn → Today. Daily content exists in Tamil and English ([lang]). Labels are Tamil for Tamil content and
 * otherwise follow the app language.
 */
class DailyStrings(private val lang: String) {
    // Tamil content keeps Tamil labels; otherwise labels follow the app language.
    private fun t(ta: String, en: String, hi: String? = null, te: String? = null, kn: String? = null, ml: String? = null) =
        if (lang == "ta") ta else Strings.pick(en, ta, hi, te, kn, ml)

    fun tab() = t("இன்று", "Today", hi = "आज", te = "ఈరోజు", kn = "ಇಂದು", ml = "ഇന്ന്")
    fun title() = t("இன்றைய கண்டுபிடிப்பு", "Daily Discovery", hi = "रोज़ की खोज", te = "రోజువారీ ఆవిష్కరణ", kn = "ದಿನದ ಅನ್ವೇಷಣೆ", ml = "ദിവസ കണ്ടെത്തൽ")
    fun progress(done: Int, total: Int) = t("$total-இல் $done முடிந்தது", "$done of $total done", hi = "$total में से $done पूरे", te = "$total లో $done పూర్తయ్యాయి", kn = "$total ರಲ್ಲಿ $done ಮುಗಿದಿದೆ", ml = "$total ൽ $done കഴിഞ്ഞു")
    fun streak(days: Int) = t("$days நாள் தொடர்ச்சி 🔥", "$days-day streak 🔥", hi = "$days दिन की लड़ी 🔥", te = "$days రోజుల వరుస 🔥", kn = "$days ದಿನಗಳ ಸರಣಿ 🔥", ml = "$days ദിവസ തുടർച്ച 🔥")
    fun languageLabel() = t("மொழி", "Language", hi = "भाषा", te = "భాష", kn = "ಭಾಷೆ", ml = "ഭാഷ")
    fun ageLabel() = t("வயது", "Age", hi = "उम्र", te = "వయసు", kn = "ವಯಸ್ಸು", ml = "പ്രായം")
    fun age(band: DailyAgeBand) = when (band) {
        DailyAgeBand.TODDLER -> t("1–3 வயது", "Ages 1–3", hi = "उम्र 1–3", te = "వయసు 1–3", kn = "ವಯಸ್ಸು 1–3", ml = "പ്രായം 1–3")
        DailyAgeBand.EARLY -> t("4–7 வயது", "Ages 4–7", hi = "उम्र 4–7", te = "వయసు 4–7", kn = "ವಯಸ್ಸು 4–7", ml = "പ്രായം 4–7")
        DailyAgeBand.MIDDLE -> t("8–11 வயது", "Ages 8–11", hi = "उम्र 8–11", te = "వయసు 8–11", kn = "ವಯಸ್ಸು 8–11", ml = "പ്രായം 8–11")
        DailyAgeBand.TEEN -> t("12–15 வயது", "Ages 12–15", hi = "उम्र 12–15", te = "వయసు 12–15", kn = "ವಯಸ್ಸು 12–15", ml = "പ്രായം 12–15")
    }

    fun category(code: String) = when (code) {
        DailyCategories.THIRUKKURAL -> t("இன்றைய திருக்குறள்", "Thirukkural of the Day", hi = "आज का थिरुक्कुरल", te = "ఈరోజు తిరుక్కురళ్", kn = "ಇಂದಿನ ತಿರುಕ್ಕುರಳ್", ml = "ഇന്നത്തെ തിരുക്കുറൾ")
        DailyCategories.PROVERB -> t("இன்றைய பழமொழி", "Proverb of the Day", hi = "आज की कहावत", te = "ఈరోజు సామెత", kn = "ಇಂದಿನ ಗಾದೆ", ml = "ഇന്നത്തെ പഴഞ്ചൊല്ല്")
        DailyCategories.RIDDLE -> t("இன்றைய விடுகதை", "Riddle of the Day", hi = "आज की पहेली", te = "ఈరోజు పొడుపు కథ", kn = "ಇಂದಿನ ಒಗಟು", ml = "ഇന്നത്തെ കടങ്കഥ")
        DailyCategories.TONGUE_TWISTER -> t("நா நெகிழ் பயிற்சி", "Tongue Twister", hi = "टंग ट्विस्टर", te = "నాలుక మెలిక", kn = "ನಾಲಿಗೆ ತಿರುಗಿಸುವ ಪದ", ml = "നാക്കുളുക്കി")
        DailyCategories.WORD_OF_THE_DAY -> t("இன்றைய புது வார்த்தை", "Word of the Day", hi = "आज का शब्द", te = "ఈరోజు పదం", kn = "ಇಂದಿನ ಪದ", ml = "ഇന്നത്തെ വാക്ക്")
        DailyCategories.AFFIRMATION -> t("சுய நம்பிக்கை வாசகம்", "Daily Affirmation", hi = "आज का अच्छा विचार", te = "ఈరోజు మంచి మాట", kn = "ದಿನದ ಒಳ್ಳೆಯ ಮಾತು", ml = "ഇന്നത്തെ നല്ല ചിന്ത")
        DailyCategories.BRAIN_TEASER -> t("மூளைக்கு வேலை", "Brain Teaser", hi = "दिमागी पहेली", te = "మెదడుకు మేత", kn = "ಬುದ್ಧಿ ಕಸರತ್ತು", ml = "ബുദ്ധിക്കളി")
        else -> code
    }

    /** Short form for the detail screen's top bar. */
    fun shortCategory(code: String) = when (code) {
        DailyCategories.THIRUKKURAL -> t("திருக்குறள்", "Thirukkural", hi = "थिरुक्कुरल", te = "తిరుక్కురళ్", kn = "ತಿರುಕ್ಕುರಳ್", ml = "തിരുക്കുറൾ")
        DailyCategories.PROVERB -> t("பழமொழி", "Proverb", hi = "कहावत", te = "సామెత", kn = "ಗಾದೆ", ml = "പഴഞ്ചൊല്ല്")
        DailyCategories.RIDDLE -> t("விடுகதை", "Riddle", hi = "पहेली", te = "పొడుపు కథ", kn = "ಒಗಟು", ml = "കടങ്കഥ")
        DailyCategories.TONGUE_TWISTER -> t("நா பயிற்சி", "Tongue Twister", hi = "टंग ट्विस्टर", te = "నాలుక మెలిక", kn = "ನಾಲಿಗೆ ತಿರುಗಿಸುವ ಪದ", ml = "നാക്കുളുക്കി")
        DailyCategories.BRAIN_TEASER -> t("மூளைக்கு வேலை", "Brain Teaser", hi = "दिमागी पहेली", te = "మెదడుకు మేత", kn = "ಬುದ್ಧಿ ಕಸರತ್ತು", ml = "ബുദ്ധിക്കളി")
        else -> category(code)
    }

    fun inEnglish() = t("ஆங்கிலத்தில்", "In English", hi = "अंग्रेज़ी में", te = "ఇంగ్లీషులో", kn = "ಇಂಗ್ಲಿಷ್‌ನಲ್ಲಿ", ml = "ഇംഗ്ലീഷിൽ")
    fun originalTamil() = t("தமிழ் மூலம்", "Original Tamil", hi = "मूल तमिल", te = "అసలు తమిళం", kn = "ಮೂಲ ತಮಿಳು", ml = "യഥാർത്ഥ തമിഴ്")
    fun typeAnswer() = t("உன் பதிலை இங்கே எழுது", "Type your answer here", hi = "अपना जवाब यहाँ लिखो", te = "నీ జవాబు ఇక్కడ రాయి", kn = "ನಿನ್ನ ಉತ್ತರವನ್ನು ಇಲ್ಲಿ ಬರೆ", ml = "നിന്റെ ഉത്തരം ഇവിടെ എഴുതൂ")
    fun notQuite() = t("சரியில்லை! குறிப்பைப் பார்த்து மீண்டும் முயற்சி செய்.", "Not quite! Check the hint and try again.", hi = "बस थोड़ा सा और! संकेत देखो और फिर से कोशिश करो।", te = "ఇంకొంచెం! సూచన చూసి మళ్ళీ ప్రయత్నించు.", kn = "ಇನ್ನೂ ಸ್ವಲ್ಪ! ಸುಳಿವು ನೋಡಿ ಮತ್ತೆ ಪ್ರಯತ್ನಿಸು.", ml = "ഏതാണ്ട് എത്തി! സൂചന നോക്കി വീണ്ടും ശ്രമിക്കൂ.")
    fun yourAnswer(answer: String) = t("உன் பதில்: $answer", "Your answer: $answer", hi = "तुम्हारा जवाब: $answer", te = "నీ జవాబు: $answer", kn = "ನಿನ್ನ ಉತ್ತರ: $answer", ml = "നിന്റെ ഉത്തരം: $answer")

    fun open() = t("திற", "Open", hi = "खोलो", te = "తెరువు", kn = "ತೆರೆ", ml = "തുറക്കൂ")
    fun done() = t("முடிந்தது ✓", "Done ✓", hi = "हो गया ✓", te = "పూర్తయింది ✓", kn = "ಮುಗಿಯಿತು ✓", ml = "കഴിഞ്ഞു ✓")
    fun notDone() = t("இன்னும் இல்லை", "Not done yet", hi = "अभी बाकी है", te = "ఇంకా పూర్తి కాలేదు", kn = "ಇನ್ನೂ ಮುಗಿದಿಲ್ಲ", ml = "ഇനിയും ചെയ്തിട്ടില്ല")
    fun fromEarlierDay() = t("முந்தைய நாளிலிருந்து", "From an earlier day", hi = "पिछले दिन से", te = "ముందటి రోజు నుండి", kn = "ಹಿಂದಿನ ದಿನದಿಂದ", ml = "മുമ്പത്തെ ഒരു ദിവസത്തിൽ നിന്ന്")
    fun preparing() = t("இன்றைய உள்ளடக்கம் தயாராகிறது… சற்று நேரத்தில் மீண்டும் பார்.", "Today's discoveries are being prepared… check back in a little while.", hi = "आज की खोजें तैयार हो रही हैं… थोड़ी देर बाद फिर देखना।", te = "ఈరోజు ఆవిష్కరణలు సిద్ధమవుతున్నాయి… కొంచెం సేపటి తర్వాత మళ్ళీ చూడు.", kn = "ಇಂದಿನ ಅನ್ವೇಷಣೆಗಳು ತಯಾರಾಗುತ್ತಿವೆ… ಸ್ವಲ್ಪ ಹೊತ್ತಿನ ನಂತರ ಮತ್ತೆ ನೋಡು.", ml = "ഇന്നത്തെ കണ്ടെത്തലുകൾ തയ്യാറാകുന്നു… കുറച്ചു കഴിഞ്ഞ് വീണ്ടും നോക്കൂ.")
    fun loadFailed() = t("இன்றைய உள்ளடக்கத்தைக் கொண்டுவர முடியவில்லை.", "Couldn't load today's discoveries.", hi = "आज की खोजें लोड नहीं हो पाईं।", te = "ఈరోజు ఆవిష్కరణలు లోడ్ కాలేదు.", kn = "ಇಂದಿನ ಅನ್ವೇಷಣೆಗಳನ್ನು ತೆರೆಯಲು ಆಗಲಿಲ್ಲ.", ml = "ഇന്നത്തെ കണ്ടെത്തലുകൾ ലോഡ് ചെയ്യാൻ കഴിഞ്ഞില്ല.")
    fun retry() = t("மீண்டும் முயற்சி", "Try again", hi = "फिर से कोशिश करो", te = "మళ్ళీ ప్రయత్నించు", kn = "ಮತ್ತೆ ಪ್ರಯತ್ನಿಸು", ml = "വീണ്ടും ശ്രമിക്കൂ")
    fun back() = t("பின்செல்", "Back", hi = "वापस", te = "వెనక్కి", kn = "ಹಿಂದೆ", ml = "തിരികെ")
    fun loading() = t("ஏற்றுகிறது…", "Loading…", hi = "लोड हो रहा है…", te = "లోడ్ అవుతోంది…", kn = "ತೆರೆಯುತ್ತಿದೆ…", ml = "ലോഡ് ചെയ്യുന്നു…")

    fun listen() = t("கேள்", "Listen", hi = "सुनो", te = "విను", kn = "ಕೇಳು", ml = "കേൾക്കൂ")
    fun listenCouplet() = t("குறளைக் கேள்", "Listen to the kural", hi = "कुरल सुनो", te = "కురళ్ విను", kn = "ಕುರಳ್ ಕೇಳು", ml = "കുറൾ കേൾക്കൂ")
    fun listenExplanation() = t("விளக்கத்தைக் கேள்", "Listen to the explanation", hi = "व्याख्या सुनो", te = "వివరణ విను", kn = "ವಿವರಣೆ ಕೇಳು", ml = "വിശദീകരണം കേൾക്കൂ")
    fun stop() = t("நிறுத்து", "Stop", hi = "रोको", te = "ఆపు", kn = "ನಿಲ್ಲಿಸು", ml = "നിർത്തൂ")
    fun audioPreparing() = t("குரல் தயாராகிறது…", "Preparing the voice…", hi = "आवाज़ तैयार हो रही है…", te = "గొంతు సిద్ధమవుతోంది…", kn = "ಧ್ವನಿ ತಯಾರಾಗುತ್ತಿದೆ…", ml = "ശബ്ദം തയ്യാറാക്കുന്നു…")
    fun audioFailed() = t("இப்போது ஒலிக்க முடியவில்லை.", "Can't play the audio right now.", hi = "अभी ऑडियो नहीं चल पा रहा।", te = "ఇప్పుడు ఆడియో ప్లే చేయలేకపోతున్నాం.", kn = "ಈಗ ಆಡಿಯೋ ಹಾಕಲು ಆಗುತ್ತಿಲ್ಲ.", ml = "ഇപ്പോൾ ഓഡിയോ പ്ലേ ചെയ്യാൻ കഴിയുന്നില്ല.")

    fun kuralNumber(n: Int) = t("குறள் $n", "Kural $n", hi = "कुरल $n", te = "కురళ్ $n", kn = "ಕುರಳ್ $n", ml = "കുറൾ $n")
    fun chapter(n: Int, name: String) = t("அதிகாரம் $n · $name", "Chapter $n · $name", hi = "अध्याय $n · $name", te = "అధ్యాయం $n · $name", kn = "ಅಧ್ಯಾಯ $n · $name", ml = "അധ്യായം $n · $name")
    fun meaning() = t("பொருள்", "Meaning", hi = "अर्थ", te = "అర్థం", kn = "ಅರ್ಥ", ml = "അർത്ഥം")
    fun explanation() = t("விளக்கம்", "Explanation", hi = "व्याख्या", te = "వివరణ", kn = "ವಿವರಣೆ", ml = "വിശദീകരണം")
    fun forYourAge() = t("உன் வயதுக்கு", "For your age", hi = "तुम्हारी उम्र के लिए", te = "నీ వయసుకు", kn = "ನಿನ್ನ ವಯಸ್ಸಿಗೆ", ml = "നിന്റെ പ്രായത്തിന്")
    fun moral() = t("நீதி", "Moral", hi = "सीख", te = "నీతి", kn = "ನೀತಿ", ml = "ഗുണപാഠം")
    fun example() = t("எடுத்துக்காட்டு", "Example", hi = "उदाहरण", te = "ఉదాహరణ", kn = "ಉದಾಹರಣೆ", ml = "ഉദാഹരണം")
    fun activity() = t("இன்றைய சிறு செயல்", "Today's small activity", hi = "आज की छोटी गतिविधि", te = "ఈరోజు చిన్న కార్యకలాపం", kn = "ಇಂದಿನ ಪುಟ್ಟ ಚಟುವಟಿಕೆ", ml = "ഇന്നത്തെ ചെറിയ പ്രവർത്തനം")
    fun didActivity() = t("செய்து முடித்தேன்!", "I did it!", hi = "मैंने कर लिया!", te = "నేను చేశాను!", kn = "ನಾನು ಮಾಡಿದೆ!", ml = "ഞാൻ ചെയ്തു!")
    fun wellDone() = t("அருமை! இன்றைய குறளைக் கற்றுக்கொண்டாய்!", "Wonderful! You learned today's kural!", hi = "वाह! तुमने आज का कुरल सीख लिया!", te = "అద్భుతం! ఈరోజు కురళ్ నేర్చుకున్నావు!", kn = "ಅದ್ಭುತ! ನೀನು ಇಂದಿನ ಕುರಳ್ ಕಲಿತೆ!", ml = "അടിപൊളി! നീ ഇന്നത്തെ കുറൾ പഠിച്ചു!")
    fun kuralNote() = t(
        "குறளின் மூலப் பாடம் இரண்டு தனித்தனி மூலங்களுடன் ஒப்பிட்டுச் சரிபார்க்கப்பட்டது. ஆங்கில மொழிபெயர்ப்பும் விளக்கங்களும் AI மூலம் எழுதப்பட்டவை.",
        "The kural's original text is checked against two independent sources. The English translation and explanations are written by AI.",
        hi = "कुरल के मूल पाठ को दो अलग-अलग स्रोतों से जाँचा जाता है। अंग्रेज़ी अनुवाद और व्याख्याएँ AI द्वारा लिखी गई हैं।",
        te = "కురళ్ అసలు పాఠం రెండు స్వతంత్ర మూలాలతో సరిచూడబడింది. ఇంగ్లీష్ అనువాదం, వివరణలు AI రాసింది.",
        kn = "ಕುರಳ್‌ನ ಮೂಲ ಪಠ್ಯವನ್ನು ಎರಡು ಸ್ವತಂತ್ರ ಮೂಲಗಳೊಂದಿಗೆ ಹೋಲಿಸಿ ಪರಿಶೀಲಿಸಲಾಗಿದೆ. ಇಂಗ್ಲಿಷ್ ಅನುವಾದ ಮತ್ತು ವಿವರಣೆಗಳನ್ನು AI ಬರೆದಿದೆ.",
        ml = "കുറളിന്റെ മൂലപാഠം രണ്ട് സ്വതന്ത്ര സ്രോതസ്സുകളുമായി ഒത്തുനോക്കിയതാണ്. ഇംഗ്ലീഷ് പരിഭാഷയും വിശദീകരണങ്ങളും AI എഴുതിയതാണ്.",
    )

    fun transliteration() = t("ஆங்கில எழுத்துகளில்", "In English letters", hi = "अंग्रेज़ी अक्षरों में", te = "ఇంగ్లీష్ అక్షరాలలో", kn = "ಇಂಗ್ಲಿಷ್ ಅಕ್ಷರಗಳಲ್ಲಿ", ml = "ഇംഗ്ലീഷ് അക്ഷരങ്ങളിൽ")
    fun englishEquivalent() = t("இணையான ஆங்கிலப் பழமொழி", "Similar English proverb", hi = "मिलती-जुलती अंग्रेज़ी कहावत", te = "ఇలాంటి ఇంగ్లీష్ సామెత", kn = "ಇದೇ ರೀತಿಯ ಇಂಗ್ಲಿಷ್ ಗಾದೆ", ml = "സമാനമായ ഇംഗ്ലീഷ് പഴഞ്ചൊല്ല്")
    fun literal() = t("சொல்லுக்குச் சொல்", "Word for word", hi = "शब्द-दर-शब्द", te = "పదం పదంగా", kn = "ಪದಕ್ಕೆ ಪದ", ml = "വാക്കിന് വാക്ക്")
    fun culturalContext() = t("பண்பாட்டுப் பின்னணி", "Cultural background", hi = "सांस्कृतिक पृष्ठभूमि", te = "సాంస్కృతిక నేపథ్యం", kn = "ಸಾಂಸ್ಕೃತಿಕ ಹಿನ್ನೆಲೆ", ml = "സാംസ്കാരിക പശ്ചാത്തലം")
    fun glossary() = t("சொல் விளக்கம்", "Word help", hi = "शब्दों की मदद", te = "పదాల సహాయం", kn = "ಪದ ಸಹಾಯ", ml = "വാക്ക് സഹായം")
    fun quiz() = t("சிறு வினா", "Quick question", hi = "छोटा सा सवाल", te = "చిన్న ప్రశ్న", kn = "ಒಂದು ಪುಟ್ಟ ಪ್ರಶ್ನೆ", ml = "ഒരു ചെറിയ ചോദ്യം")
    fun check() = t("சரிபார்", "Check", hi = "जाँचो", te = "సరిచూడు", kn = "ಪರಿಶೀಲಿಸು", ml = "നോക്കൂ")
    fun correct() = t("சரியான பதில்! அருமை! ⭐", "That's right! Well done! ⭐", hi = "बिल्कुल सही! शाबाश! ⭐", te = "సరిగ్గా చెప్పావు! భలే! ⭐", kn = "ಸರಿಯಾಗಿದೆ! ಭೇಷ್! ⭐", ml = "ശരിയാണ്! നന്നായി ചെയ്തു! ⭐")
    fun tryAgain() = t("பரவாயில்லை! இன்னொரு முறை யோசித்துப் பார்.", "That's okay! Think once more and try again.", hi = "कोई बात नहीं! एक बार और सोचो और फिर से कोशिश करो।", te = "పర్వాలేదు! ఇంకోసారి ఆలోచించి మళ్ళీ ప్రయత్నించు.", kn = "ಪರವಾಗಿಲ್ಲ! ಇನ್ನೊಮ್ಮೆ ಯೋಚಿಸಿ ಮತ್ತೆ ಪ್ರಯತ್ನಿಸು.", ml = "സാരമില്ല! ഒന്നുകൂടി ആലോചിച്ച് വീണ്ടും ശ്രമിക്കൂ.")
    fun answerWas(answer: String) = t("சரியான பதில்: $answer", "The answer is: $answer", hi = "जवाब है: $answer", te = "జవాబు: $answer", kn = "ಉತ್ತರ: $answer", ml = "ഉത്തരം: $answer")
    fun showAnswer() = t("பதிலைக் காட்டு", "Show the answer", hi = "जवाब दिखाओ", te = "జవాబు చూపించు", kn = "ಉತ್ತರ ತೋರಿಸು", ml = "ഉത്തരം കാണിക്കൂ")
    fun proverbNote(source: String) = t(
        "பழமொழி: $source. விளக்கங்கள் AI மூலம் எழுதப்பட்டவை.",
        "Proverb from $source. The explanations are written by AI.",
        hi = "$source से कहावत। व्याख्याएँ AI द्वारा लिखी गई हैं।",
        te = "$source నుండి సామెత. వివరణలు AI రాసింది.",
        kn = "ಗಾದೆಯ ಮೂಲ: $source. ವಿವರಣೆಗಳನ್ನು AI ಬರೆದಿದೆ.",
        ml = "$source - ൽ നിന്നുള്ള പഴഞ്ചൊല്ല്. വിശദീകരണങ്ങൾ AI എഴുതിയതാണ്.",
    )

    // Riddle
    fun riddleThink() = t("யோசித்துப் பார்! பதில் என்ன?", "Have a think! What is it?", hi = "सोचो ज़रा! यह क्या है?", te = "కొంచెం ఆలోచించు! అది ఏమిటి?", kn = "ಸ್ವಲ್ಪ ಯೋಚಿಸು! ಅದು ಏನು?", ml = "ഒന്ന് ആലോചിക്കൂ! എന്താണത്?")
    fun hint() = t("குறிப்பு", "Hint", hi = "संकेत", te = "సూచన", kn = "ಸುಳಿವು", ml = "സൂചന")
    fun showHint() = t("💡 குறிப்பு", "💡 Give me a hint", hi = "💡 मुझे संकेत दो", te = "💡 నాకు సూచన ఇవ్వు", kn = "💡 ಸುಳಿವು ಕೊಡು", ml = "💡 ഒരു സൂചന തരൂ")
    fun answer() = t("பதில்", "Answer", hi = "जवाब", te = "జవాబు", kn = "ಉತ್ತರ", ml = "ഉത്തരം")
    fun whyAnswer() = t("ஏன் இந்தப் பதில்?", "Why this answer?", hi = "यह जवाब क्यों?", te = "ఈ జవాబు ఎందుకు?", kn = "ಈ ಉತ್ತರ ಯಾಕೆ?", ml = "എന്തുകൊണ്ട് ഈ ഉത്തരം?")
    fun riddleWellDone() = t("அருமை! நாளை இன்னொரு விடுகதை காத்திருக்கிறது!", "Great thinking! Another riddle is waiting tomorrow!", hi = "बहुत बढ़िया सोचा! कल एक और पहेली इंतज़ार कर रही है!", te = "భలే ఆలోచించావు! రేపు ఇంకో పొడుపు కథ ఎదురుచూస్తోంది!", kn = "ಚೆನ್ನಾಗಿ ಯೋಚಿಸಿದೆ! ನಾಳೆ ಇನ್ನೊಂದು ಒಗಟು ಕಾಯುತ್ತಿದೆ!", ml = "നല്ല ചിന്ത! നാളെ മറ്റൊരു കടങ്കഥ കാത്തിരിക്കുന്നു!")

    // Brain teaser
    fun howToSolve() = t("எப்படித் தீர்ப்பது", "How to solve it", hi = "इसे कैसे सुलझाएँ", te = "ఎలా పరిష్కరించాలి", kn = "ಇದನ್ನು ಹೇಗೆ ಬಿಡಿಸುವುದು", ml = "എങ്ങനെ പരിഹരിക്കാം")

    // Tongue twister
    fun pronunciation() = t("எப்படிச் சொல்வது", "How to say it", hi = "इसे कैसे बोलें", te = "ఎలా పలకాలి", kn = "ಇದನ್ನು ಹೇಗೆ ಹೇಳುವುದು", ml = "എങ്ങനെ പറയാം")
    fun practice() = t("பயிற்சி", "Practice", hi = "अभ्यास", te = "సాధన", kn = "ಅಭ್ಯಾಸ", ml = "പരിശീലിക്കൂ")
    fun practiceSteps() = t("🐢 மெதுவாக → 🚶 சாதாரணமாக → 🚀 வேகமாக", "🐢 Slowly → 🚶 Normally → 🚀 Fast", hi = "🐢 धीरे → 🚶 सामान्य → 🚀 तेज़", te = "🐢 నెమ్మదిగా → 🚶 మామూలుగా → 🚀 వేగంగా", kn = "🐢 ನಿಧಾನವಾಗಿ → 🚶 ಸಾಮಾನ್ಯವಾಗಿ → 🚀 ವೇಗವಾಗಿ", ml = "🐢 പതുക്കെ → 🚶 സാധാരണ → 🚀 വേഗത്തിൽ")
    fun saidIt() = t("3 முறை சொன்னேன்!", "I said it 3 times!", hi = "मैंने 3 बार बोल दिया!", te = "నేను 3 సార్లు చెప్పాను!", kn = "ನಾನು 3 ಸಲ ಹೇಳಿದೆ!", ml = "ഞാൻ 3 തവണ പറഞ്ഞു!")
    fun twisterWellDone() = t("சூப்பர்! உன் நாக்கு இப்போது ஒரு சாம்பியன்!", "Super! Your tongue is a champion now!", hi = "सुपर! तुम्हारी जीभ अब चैंपियन है!", te = "సూపర్! నీ నాలుక ఇప్పుడు ఛాంపియన్!", kn = "ಸೂಪರ್! ನಿನ್ನ ನಾಲಿಗೆ ಈಗ ಚಾಂಪಿಯನ್!", ml = "സൂപ്പർ! നിന്റെ നാക്ക് ഇപ്പോൾ ഒരു ചാമ്പ്യനാണ്!")

    fun aiNote() = t("இது AI மூலம் எழுதப்பட்டு, குழந்தைகளுக்கான பாதுகாப்பு விதிகளால் சரிபார்க்கப்பட்டது.", "Written by AI and checked against our child-safety rules.", hi = "AI द्वारा लिखा गया और हमारे बाल-सुरक्षा नियमों से जाँचा गया।", te = "AI రాసింది, మా పిల్లల భద్రతా నియమాలతో సరిచూడబడింది.", kn = "AI ಬರೆದಿದೆ ಮತ್ತು ನಮ್ಮ ಮಕ್ಕಳ ಸುರಕ್ಷತಾ ನಿಯಮಗಳ ಪ್ರಕಾರ ಪರಿಶೀಲಿಸಲಾಗಿದೆ.", ml = "AI എഴുതിയതും ഞങ്ങളുടെ കുട്ടികളുടെ സുരക്ഷാ നിയമങ്ങൾ പ്രകാരം പരിശോധിച്ചതും.")

    fun favorite() = t("பிடித்தது", "Favourite", hi = "पसंदीदा", te = "ఇష్టమైనది", kn = "ಮೆಚ್ಚಿನದು", ml = "പ്രിയപ്പെട്ടത്")
    fun favorited() = t("பிடித்தவையில் சேர்ந்தது ♥", "Saved to favourites ♥", hi = "पसंदीदा में सहेजा गया ♥", te = "ఇష్టమైనవాటిలో దాచబడింది ♥", kn = "ಮೆಚ್ಚಿನವುಗಳಲ್ಲಿ ಉಳಿಸಲಾಗಿದೆ ♥", ml = "പ്രിയപ്പെട്ടവയിൽ സേവ് ചെയ്തു ♥")
}
