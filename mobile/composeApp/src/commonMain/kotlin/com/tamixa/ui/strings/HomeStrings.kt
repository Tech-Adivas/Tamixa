package com.tamixa.ui.strings

/**
 * Home (Pastel Sky redesign) labels. Tamil and English; other app languages fall back to English until translated.
 * Follows the app language ([Strings.languageCode]).
 */
object HomeStrings {
    private fun t(ta: String, en: String) = if (Strings.languageCode == "ta") ta else en

    fun readyForAdventure() = t("இன்றைய சாகசத்துக்கு தயாரா?", "Ready for today's adventure?")
    fun dayStreak() = t("நாள் தொடர்", "Day Streak")
    fun stars() = t("நட்சத்திரங்கள்", "Stars")
    fun thisWeek() = t("இந்த வாரம்", "This Week")
    fun keepLearning() = t("தினமும் கற்றுக்கொள்!", "Keep learning every day!")
    fun notifications() = t("அறிவிப்புகள்", "Notifications")
    fun openProfile() = t("என் சுயவிவரம்", "My profile")

    // Today's Discovery carousel
    fun todaysDiscovery() = t("இன்றைய கண்டுபிடிப்பு", "Today's Discovery")
    fun didYouKnowTitle() = t("உனக்குத் தெரியுமா?", "Did you know?")
    fun explore() = t("பார்ப்போம்", "Explore")
    fun createStoryTitle() = t("உன் கதையை உருவாக்கு", "Make your own story")
    fun createStoryBody() = t("உனக்கே உனக்கான ஒரு கதையை Tamixa சொல்லும்!", "Tamixa will tell a story made just for you!")
    fun create() = t("உருவாக்கு", "Create")
    fun riddleSlideTitle() = t("இன்றைய விடுகதை", "Riddle of the Day")
    fun riddleSlideBody() = t("இன்றைய விடுகதையை உன்னால் கண்டுபிடிக்க முடியுமா?", "Can you crack today's riddle?")
    fun play() = t("விளையாடு", "Play")

    /** Kid-safe facts for the "Did you know?" slide; one per day. */
    fun factAt(index: Int): String {
        val ta = listOf(
            "ஆக்டோபஸுக்கு மூன்று இதயங்கள் உண்டு!",
            "தேன் ஒருபோதும் கெட்டுப்போவதில்லை!",
            "நட்சத்திர மீனுக்கு மூளையே இல்லை!",
            "யானைகளால் குதிக்க முடியாது!",
            "வண்ணத்துப்பூச்சிகள் கால்களால் சுவைக்கின்றன!",
            "நத்தை மூன்று வருடம் தூங்கும்!",
            "நம் உடலின் வலிமையான தசை நாக்கு!",
        )
        val en = listOf(
            "Octopuses have three hearts!",
            "Honey never goes bad!",
            "Starfish have no brain!",
            "Elephants can't jump!",
            "Butterflies taste with their feet!",
            "A snail can sleep for three years!",
            "Your tongue is a super strong muscle!",
        )
        val list = if (Strings.languageCode == "ta") ta else en
        return list[((index % list.size) + list.size) % list.size]
    }

    // Thirukkural banner
    fun kuralOfTheDay() = t("இன்றைய திருக்குறள்", "Thirukkural of the Day")
    fun kuralNumber(n: Int) = t("குறள் $n", "Kural $n")
    fun read() = t("படி", "Read")
    fun kuralDone() = t("படித்தாயிற்று ✓", "Done ✓")

    // Sections
    fun curiosityCorner() = t("ஆர்வ மூலை", "Curiosity Corner")
    fun seeAll() = t("அனைத்தும்", "See all")
    fun exploreSection() = t("ஆராய்வோம்", "Explore")
    fun continueYourStory() = t("கதையைத் தொடரு", "Continue Your Story")
    fun viewAll() = t("அனைத்தும்", "View all")
    fun percentCompleted(percent: Int) = t("$percent% முடிந்தது", "$percent% completed")
    fun skillQuest() = t("திறன் தேடல்", "Skill Quest")
    fun allGames() = t("எல்லா விளையாட்டுகளும்", "All Games")

    // Explore Categories tiles
    fun riddles() = t("விடுகதைகள்", "Riddles")
    fun tongueTwisters() = t("நா நெகிழ்", "Tongue Twisters")
    fun didYouKnow() = t("தெரியுமா?", "Did You Know?")
    fun brainTeasers() = t("மூளைக்கு வேலை", "Brain Teasers")
    fun proverbs() = t("பழமொழிகள்", "Proverbs")
    fun thirukkural() = t("திருக்குறள்", "Thirukkural")

    // A–Z tiles
    fun series() = t("தொடர்கள்", "Series")
    fun pov() = t("பார்வை", "POV")
    fun activities() = t("செயல்பாடுகள்", "Activities")

    // Games
    fun tangram() = t("டேன்கிராம்", "Tangram")
    fun abacusSpeedMaths() = t("அபாகஸ் கணிதம்", "Abacus Speed Maths")

    // Daily Challenge
    fun dailyChallenge() = t("தினசரி சவால்", "Daily Challenge")
    fun dailyChallengeHint() = t("இன்றைய மூளைப் புதிரைத் தீர்க்க முடியுமா?", "Can you solve today's brain puzzle?")
    fun starsReward(stars: Int) = t("$stars நட்சத்திரங்கள்", "$stars Stars")
    fun startChallenge() = t("தொடங்கு", "Start Challenge")
}
