package com.tamixa.ui.strings

import com.tamixa.domain.DailyCategories
import com.tamixa.domain.DailyAgeBand

/**
 * Fun & Learn → Today. Daily content exists in Tamil and English, so these labels follow the Today screen's own
 * Tamil / English switch ([lang] = "ta" or "en"), not the app language.
 */
class DailyStrings(private val lang: String) {
    private fun t(ta: String, en: String) = if (lang == "ta") ta else en

    fun tab() = t("இன்று", "Today")
    fun title() = t("இன்றைய கண்டுபிடிப்பு", "Daily Discovery")
    fun progress(done: Int, total: Int) = t("$total-இல் $done முடிந்தது", "$done of $total done")
    fun streak(days: Int) = t("$days நாள் தொடர்ச்சி 🔥", "$days-day streak 🔥")
    fun languageLabel() = t("மொழி", "Language")
    fun ageLabel() = t("வயது", "Age")
    fun age(band: DailyAgeBand) = when (band) {
        DailyAgeBand.TODDLER -> t("1–3 வயது", "Ages 1–3")
        DailyAgeBand.EARLY -> t("4–7 வயது", "Ages 4–7")
        DailyAgeBand.MIDDLE -> t("8–11 வயது", "Ages 8–11")
        DailyAgeBand.TEEN -> t("12–15 வயது", "Ages 12–15")
    }

    fun category(code: String) = when (code) {
        DailyCategories.THIRUKKURAL -> t("இன்றைய திருக்குறள்", "Thirukkural of the Day")
        DailyCategories.PROVERB -> t("இன்றைய பழமொழி", "Proverb of the Day")
        DailyCategories.RIDDLE -> t("இன்றைய விடுகதை", "Riddle of the Day")
        DailyCategories.TONGUE_TWISTER -> t("நா நெகிழ் பயிற்சி", "Tongue Twister")
        DailyCategories.WORD_OF_THE_DAY -> t("இன்றைய புது வார்த்தை", "Word of the Day")
        DailyCategories.AFFIRMATION -> t("சுய நம்பிக்கை வாசகம்", "Daily Affirmation")
        DailyCategories.BRAIN_TEASER -> t("மூளைக்கு வேலை", "Brain Teaser")
        else -> code
    }

    /** Short form for the detail screen's top bar. */
    fun shortCategory(code: String) = when (code) {
        DailyCategories.THIRUKKURAL -> t("திருக்குறள்", "Thirukkural")
        DailyCategories.PROVERB -> t("பழமொழி", "Proverb")
        DailyCategories.RIDDLE -> t("விடுகதை", "Riddle")
        DailyCategories.TONGUE_TWISTER -> t("நா பயிற்சி", "Tongue Twister")
        DailyCategories.BRAIN_TEASER -> t("மூளைக்கு வேலை", "Brain Teaser")
        else -> category(code)
    }

    fun inEnglish() = t("ஆங்கிலத்தில்", "In English")
    fun originalTamil() = t("தமிழ் மூலம்", "Original Tamil")
    fun typeAnswer() = t("உன் பதிலை இங்கே எழுது", "Type your answer here")
    fun notQuite() = t("சரியில்லை! குறிப்பைப் பார்த்து மீண்டும் முயற்சி செய்.", "Not quite! Check the hint and try again.")
    fun yourAnswer(answer: String) = t("உன் பதில்: $answer", "Your answer: $answer")

    fun open() = t("திற", "Open")
    fun done() = t("முடிந்தது ✓", "Done ✓")
    fun notDone() = t("இன்னும் இல்லை", "Not done yet")
    fun fromEarlierDay() = t("முந்தைய நாளிலிருந்து", "From an earlier day")
    fun preparing() = t("இன்றைய உள்ளடக்கம் தயாராகிறது… சற்று நேரத்தில் மீண்டும் பார்.", "Today's discoveries are being prepared… check back in a little while.")
    fun loadFailed() = t("இன்றைய உள்ளடக்கத்தைக் கொண்டுவர முடியவில்லை.", "Couldn't load today's discoveries.")
    fun retry() = t("மீண்டும் முயற்சி", "Try again")
    fun back() = t("பின்செல்", "Back")
    fun loading() = t("ஏற்றுகிறது…", "Loading…")

    fun listen() = t("கேள்", "Listen")
    fun listenCouplet() = t("குறளைக் கேள்", "Listen to the kural")
    fun listenExplanation() = t("விளக்கத்தைக் கேள்", "Listen to the explanation")
    fun stop() = t("நிறுத்து", "Stop")
    fun audioPreparing() = t("குரல் தயாராகிறது…", "Preparing the voice…")
    fun audioFailed() = t("இப்போது ஒலிக்க முடியவில்லை.", "Can't play the audio right now.")

    fun kuralNumber(n: Int) = t("குறள் $n", "Kural $n")
    fun chapter(n: Int, name: String) = t("அதிகாரம் $n · $name", "Chapter $n · $name")
    fun meaning() = t("பொருள்", "Meaning")
    fun explanation() = t("விளக்கம்", "Explanation")
    fun forYourAge() = t("உன் வயதுக்கு", "For your age")
    fun moral() = t("நீதி", "Moral")
    fun example() = t("எடுத்துக்காட்டு", "Example")
    fun activity() = t("இன்றைய சிறு செயல்", "Today's small activity")
    fun didActivity() = t("செய்து முடித்தேன்!", "I did it!")
    fun wellDone() = t("அருமை! இன்றைய குறளைக் கற்றுக்கொண்டாய்!", "Wonderful! You learned today's kural!")
    fun kuralNote() = t(
        "குறளின் மூலப் பாடம் இரண்டு தனித்தனி மூலங்களுடன் ஒப்பிட்டுச் சரிபார்க்கப்பட்டது. ஆங்கில மொழிபெயர்ப்பும் விளக்கங்களும் AI மூலம் எழுதப்பட்டவை.",
        "The kural's original text is checked against two independent sources. The English translation and explanations are written by AI.",
    )

    fun transliteration() = t("ஆங்கில எழுத்துகளில்", "In English letters")
    fun englishEquivalent() = t("இணையான ஆங்கிலப் பழமொழி", "Similar English proverb")
    fun literal() = t("சொல்லுக்குச் சொல்", "Word for word")
    fun culturalContext() = t("பண்பாட்டுப் பின்னணி", "Cultural background")
    fun glossary() = t("சொல் விளக்கம்", "Word help")
    fun quiz() = t("சிறு வினா", "Quick question")
    fun check() = t("சரிபார்", "Check")
    fun correct() = t("சரியான பதில்! அருமை! ⭐", "That's right! Well done! ⭐")
    fun tryAgain() = t("பரவாயில்லை! இன்னொரு முறை யோசித்துப் பார்.", "That's okay! Think once more and try again.")
    fun answerWas(answer: String) = t("சரியான பதில்: $answer", "The answer is: $answer")
    fun showAnswer() = t("பதிலைக் காட்டு", "Show the answer")
    fun proverbNote(source: String) = t(
        "பழமொழி: $source. விளக்கங்கள் AI மூலம் எழுதப்பட்டவை.",
        "Proverb from $source. The explanations are written by AI.",
    )

    // Riddle
    fun riddleThink() = t("யோசித்துப் பார்! பதில் என்ன?", "Have a think! What is it?")
    fun hint() = t("குறிப்பு", "Hint")
    fun showHint() = t("💡 குறிப்பு", "💡 Give me a hint")
    fun answer() = t("பதில்", "Answer")
    fun whyAnswer() = t("ஏன் இந்தப் பதில்?", "Why this answer?")
    fun riddleWellDone() = t("அருமை! நாளை இன்னொரு விடுகதை காத்திருக்கிறது!", "Great thinking! Another riddle is waiting tomorrow!")

    // Brain teaser
    fun howToSolve() = t("எப்படித் தீர்ப்பது", "How to solve it")

    // Tongue twister
    fun pronunciation() = t("எப்படிச் சொல்வது", "How to say it")
    fun practice() = t("பயிற்சி", "Practice")
    fun practiceSteps() = t("🐢 மெதுவாக → 🚶 சாதாரணமாக → 🚀 வேகமாக", "🐢 Slowly → 🚶 Normally → 🚀 Fast")
    fun saidIt() = t("3 முறை சொன்னேன்!", "I said it 3 times!")
    fun twisterWellDone() = t("சூப்பர்! உன் நாக்கு இப்போது ஒரு சாம்பியன்!", "Super! Your tongue is a champion now!")

    fun aiNote() = t("இது AI மூலம் எழுதப்பட்டு, குழந்தைகளுக்கான பாதுகாப்பு விதிகளால் சரிபார்க்கப்பட்டது.", "Written by AI and checked against our child-safety rules.")

    fun favorite() = t("பிடித்தது", "Favourite")
    fun favorited() = t("பிடித்தவையில் சேர்ந்தது ♥", "Saved to favourites ♥")
}
