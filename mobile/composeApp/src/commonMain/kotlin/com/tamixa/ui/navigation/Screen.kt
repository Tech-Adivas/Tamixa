package com.tamixa.ui.navigation

import com.tamixa.util.TamixaConstants

sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object OnboardingHook : Screen("onboarding/hook")
    data object OnboardingDemo : Screen("onboarding/demo")
    data object OnboardingInteractivePreview : Screen("onboarding/interactive-preview")
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object LanguageSelection : Screen("language")
    data object Dashboard : Screen("dashboard")
    data object Profile : Screen("profile")
    /**
     * Stories tab. [HUB_CATEGORIES] (default) shows the three categories — கதைகள் ([HUB_BROWSE] and its Fun / Be Smart
     * filters), கதையோடு விளையாடு ([HUB_SIMULATOR]) and தொடர் கதைகள் ([HUB_SERIES]); the other hubs open one category.
     */
    data object Library : Screen("library?hub={hub}") {
        /** Category picker shown when the Stories tab opens. */
        const val HUB_CATEGORIES = "categories"
        const val HUB_BROWSE = "browse"
        /** தொடர் கதைகள் (episode-based series); UI only for now, no stories are assigned yet. */
        const val HUB_SERIES = "series"
        const val HUB_FUN = "fun"
        /** Opens the Learn & digital safety lane (legacy alias: was previously mapped to fun corner). */
        const val HUB_LEARN = "learn"
        /** Explicit Edu/safety deep link (same initial tab as [HUB_LEARN]). */
        const val HUB_LEARN_SAFETY = "learn_safety"
        /** Interactive practice: Learn · Simulator metadata and/or stories with an interactive graph. */
        const val HUB_SIMULATOR = "simulator"
        /** Tamixa உடன் கற்போம்: short interactive stories where Tamixa teaches one small skill. */
        const val HUB_LEARN_WITH_TAMIXA = "tamixa"
        /** முடிவெடு: become a character, decide by tapping the picture. */
        const val HUB_PLAY_THE_STORY = "play_story"
        /** மாற்றி யோசி: one event told by several characters (Rashomon), no choices. */
        const val HUB_RASHOMON = "rashomon"
        /** திரையாட்டம்: its own கதைக்களம் category. */
        const val HUB_THIRAIYATTAM = "thiraiyattam"
        const val HUB_KATHAI_KELU = "kathai_kelu"
        fun withHub(hub: String = HUB_CATEGORIES): String = "library?hub=$hub"
    }
    data object StorySelection : Screen("stories")
    data object StoryGeneration : Screen("stories/generate")
    /** Make your own story (title, character, kind), opened from the Tamixa face (2026-11-30). */
    data object CreateStory : Screen("stories/create")
    /** Tamixa studio hub from the Tamixa face: voices, avatars, make a story, stories you made (2026-11-30). */
    data object CreatorHub : Screen("studio")
    /** Stories tab: every story as a Pinterest-style poster wall (2026-11-30). */
    data object StoriesExplore : Screen("stories/explore")
    data object StudioVoices : Screen("studio/voices")
    data object StudioAvatars : Screen("studio/avatars")
    data object StudioStories : Screen("studio/stories")
    data object AudioPlayer : Screen("audio/{storyId}") {
        /**
         * [character]: point-of-view stories — the character id the child chose on [StoryIntro]. [asMe]: "Play the
         * story" — the child plays as their own cartoon of [character] ("Play as me").
         */
        fun withId(storyId: Long, storySource: String = TamixaConstants.STORY_SOURCE_GENERATED, character: String? = null, asMe: Boolean = false) =
            "audio/$storyId?storySource=$storySource" + (character?.takeIf { it.isNotBlank() }?.let { "&character=$it" } ?: "") +
                (if (asMe) "&me=true" else "")
    }
    /** Point-of-view interactive story: summary + characters; the child picks who to play as, then [AudioPlayer]. */
    data object StoryIntro : Screen("story-intro/{storyId}") {
        fun withId(storyId: Long) = "story-intro/$storyId"
    }
    data object VoiceUpload : Screen("voice")
    data object AvatarUpload : Screen("avatar")
    /** Hub for voice + avatar; single bottom tab "My voice & Avatar". */
    data object MyVoiceAndAvatar : Screen("my-voice-avatar")
    data object Subscription : Screen("subscription")
    data object Settings : Screen("settings")
    /**
     * Verified helplines, cyber first-hour steps, on-device safety vault (no server sync).
     * Query [FROM_ARG]: [FROM_LIB_SIM], [FROM_SETTINGS], [FROM_PLAYER], or [FROM_UNKNOWN] (analytics only, no PII).
     */
    data object CrisisHelp : Screen("crisis-help?from={from}") {
        const val FROM_ARG = "from"
        const val FROM_UNKNOWN = "unknown"
        const val FROM_LIB_SIM = "lib_sim"
        const val FROM_SETTINGS = "settings"
        const val FROM_PLAYER = "player"
        fun route(from: String = FROM_UNKNOWN): String = "crisis-help?from=$from"
    }
    /**
     * Offline-first emergency workflow (money/cyber, police, medical checklists + NGO signposts).
     * No query args; all copy is bundled in the app.
     */
    data object CrisisNavigator : Screen("crisis-navigator")
    /** Family readiness radar + story suggestions (synced life-skill counters per child). */
    data object LifeReadiness : Screen("life-readiness")
    /** Alias for [StorySelection]; navigates to the same browse/generate experience (legacy deep links). */
    data object Categories : Screen("categories")
    data object Favorites : Screen("favorites")
    data object Search : Screen("search")
    data object ListeningHistory : Screen("listening-history")
    data object Achievements : Screen("achievements")
    data object OnboardingVoiceInvitation : Screen("onboarding/voice-invitation")
    data object OnboardingAvatarInvitation : Screen("onboarding/avatar-invitation")
    data object ShortContent : Screen("short-content")
    /** Categories → Rhymes: rhyme library. */
    data object RhymesLibrary : Screen("rhymes")
    /** Rhymes → Rhymes Catcher: every published rhyme as a singing game. */
    data object RhymeCatcher : Screen("rhyme-catcher")
    /** One Rhymes Catcher session for an existing rhyme ID. */
    data object RhymeCatcherSession : Screen("rhyme-catcher/{rhymeId}") {
        fun withId(rhymeId: Long) = "rhyme-catcher/$rhymeId"
    }
    /** One rhyme: lyrics + narration player. */
    data object RhymePlayer : Screen("rhymes/{rhymeId}") {
        fun withId(rhymeId: Long) = "rhymes/$rhymeId"
    }
    /** Fun & Learn → Today → one daily item (Thirukkural, proverb, …). */
    data object DailyItem : Screen("daily/{itemId}") {
        fun withId(itemId: Long) = "daily/$itemId"
    }
    /** Fun & Learn → Games → Memory Match: 20-level grid. */
    data object MemoryMatchLevels : Screen("puzzle/memory")
    /** One Memory Match level; [level] is 1-based. */
    data object MemoryMatchGame : Screen("puzzle/memory/{level}") {
        fun withLevel(level: Int) = "puzzle/memory/$level"
    }
    /** Puzzle → Word Detective home (language, mode, world, level, album, progress). */
    data object WordDetective : Screen("puzzle/word-detective")
    /** One Word Detective puzzle. */
    data object WordDetectiveGame : Screen("puzzle/word-detective/{lang}/{mode}/{category}/{level}") {
        fun with(lang: String, mode: String, category: String, level: Int) = "puzzle/word-detective/$lang/$mode/$category/$level"
    }
    /** Abacus Speed Maths: home, lessons, levels, modes, play, progress, daily challenge, settings. */
    /** Home → Explore Educational Games → See all: every Tamixa game. */
    data object AllGames : Screen("puzzle/all")
    /** Tamixa Open World (Godot game) — coming-soon screen until the game is embedded. */
    data object OpenWorld : Screen("open-world")
    /** Home "கற்போம்": school lessons, pick a class (1–5). */
    data object SchoolClasses : Screen("school/classes")
    /** One class's subjects. */
    data object SchoolClass : Screen("school/class/{grade}") {
        fun withGrade(grade: Int) = "school/class/$grade"
    }
    /** A class's Tamil topics (Class 1: உயிரெழுத்துகள்). */
    data object SchoolTamilTopics : Screen("school/class/{grade}/tamil") {
        fun withGrade(grade: Int) = "school/class/$grade/tamil"
    }
    /** A class's English topics (Class 1: Alphabet Learning). */
    data object SchoolEnglishTopics : Screen("school/class/{grade}/english") {
        fun withGrade(grade: Int) = "school/class/$grade/english"
    }
    /** English alphabet: letter (A a) + five picture words, Previous / Next. */
    data object SchoolEnglishLetters : Screen("school/english/alphabet/letters")
    /** English: Speak & Complete ("A for …", the child says the word). */
    data object SchoolEnglishSpeak : Screen("school/english/alphabet/speak")
    /** English: match letters and pictures — the level list (A B … Y Z + revision). */
    data object SchoolEnglishMatching : Screen("school/english/alphabet/match")
    /** One English matching level. */
    data object SchoolEnglishMatchingLevel : Screen("school/english/alphabet/match/{level}") {
        fun withLevel(level: Int) = "school/english/alphabet/match/$level"
    }
    /** English: Look and Say — a picture scene with tappable word labels. */
    data object SchoolEnglishLookAndSay : Screen("school/english/look-and-say")
    /** English Topic 2: handwriting practice — capital and small letters. */
    data object SchoolEnglishTracingLetters : Screen("school/english/alphabet/write")
    /** One English letter's handwriting lesson; index into [com.tamixa.school.EnglishTracingLessons.LETTERS]. */
    data object SchoolEnglishTracingLetter : Screen("school/english/alphabet/write/{letter}") {
        fun withLetter(letter: String) = "school/english/alphabet/write/${com.tamixa.school.EnglishTracingLessons.LETTERS.indexOf(letter).coerceAtLeast(0)}"
    }
    /** Tamil vowels: letter + five picture words, Previous / Next. */
    data object SchoolTamilVowels : Screen("school/tamil/uyir-eluthukkal")
    /** Topic 2: match vowels to pictures — the level list. */
    data object SchoolVowelMatching : Screen("school/tamil/uyir-eluthukkal/match")
    /** Topic 3: handwriting practice — the letter list. */
    data object SchoolTracingLetters : Screen("school/tamil/uyir-eluthukkal/write")
    /** Topic 4: find the missing vowel in a word. */
    data object SchoolMissingVowel : Screen("school/tamil/uyir-eluthukkal/missing-vowel")
    /** One letter's handwriting lesson (Watch → Trace → Write). */
    data object SchoolTracingLetter : Screen("school/tamil/uyir-eluthukkal/write/{letter}") {
        fun withLetter(letter: String) = "school/tamil/uyir-eluthukkal/write/${com.tamixa.school.TamilTracingLessons.LETTERS.indexOf(letter).coerceAtLeast(0)}"
    }
    /** One matching level (1–7). */
    data object SchoolVowelMatchingLevel : Screen("school/tamil/uyir-eluthukkal/match/{level}") {
        fun withLevel(level: Int) = "school/tamil/uyir-eluthukkal/match/$level"
    }
    data object AbacusHome : Screen("puzzle/abacus")
    data object AbacusHowTo : Screen("puzzle/abacus/how-to-play")
    data object AbacusLearn : Screen("puzzle/abacus/learn")
    data object AbacusTutorial : Screen("puzzle/abacus/tutorial/{topic}/{next}") {
        /** [next] = the level to open after the lesson, or 0. */
        fun with(topic: String, next: Int = 0) = "puzzle/abacus/tutorial/$topic/$next"
    }
    data object AbacusLevels : Screen("puzzle/abacus/levels")
    data object AbacusModes : Screen("puzzle/abacus/modes")
    data object AbacusPlay : Screen("puzzle/abacus/play/{mode}/{arg}") {
        fun with(mode: String, arg: String) = "puzzle/abacus/play/$mode/$arg"
    }
    data object AbacusProgress : Screen("puzzle/abacus/progress")
    data object AbacusDaily : Screen("puzzle/abacus/daily")
    data object AbacusSettings : Screen("puzzle/abacus/settings")

    // ---------- Home → Do You Know? (daily discovery banner) ----------
    data object DoYouKnow : Screen("do-you-know/{discoveryId}") {
        fun with(discoveryId: String) = "do-you-know/$discoveryId"
    }
    data object MyDiscoveries : Screen("my-discoveries")

    // ---------- General Knowledge → World (globe + continent quiz) ----------
    data object WorldGlobe : Screen("gk/world")
    /** One continent's quiz; [continent] is a [com.tamixa.world.Continent.id]. */
    data object WorldQuiz : Screen("gk/world/{continent}") {
        fun with(continent: String) = "gk/world/$continent"
    }

    // ---------- Notes tab: typed notes + whiteboard ----------
    data object Notes : Screen("notes")
    /** My Family hub, opened from the Home "Family Circle" object. */
    data object MyFamily : Screen("my-family")
    /** Home கதைக்களம்: choose மாற்றி யோசி (Rashomon stories) or கதையோடு விளையாடு. */
    data object StoryArena : Screen("story-arena")
    /** Family Circle: the private family graph (people, relationships worked out by the server). */
    data object NotesList : Screen("notes/write")
    /** One note; id 0 = a new note. */
    data object NoteEditor : Screen("notes/write/{id}") {
        fun with(id: Long) = "notes/write/$id"
    }
    data object Drawings : Screen("notes/draw")
    /** The whiteboard; id 0 = a new drawing. */
    data object Whiteboard : Screen("notes/draw/{id}") {
        fun with(id: Long) = "notes/draw/$id"
    }

    // ---------- Explore → Activities (crafts) ----------
    data object ActivitiesHome : Screen("explore/activities")
    data object ActivitiesCategory : Screen("explore/activity-category/{category}") {
        fun with(category: String) = "explore/activity-category/$category"
    }
    /** Grown-up controls (photo sharing, Maker Tips, photo deletion). */
    data object ActivitiesSettings : Screen("explore/activity-settings")
    data object ActivityDetails : Screen("explore/activities/{activityId}") {
        fun with(activityId: String) = "explore/activities/$activityId"
    }
    data object ActivityMaterials : Screen("explore/activities/{activityId}/materials") {
        fun with(activityId: String) = "explore/activities/$activityId/materials"
    }
    data object ActivityTutorial : Screen("explore/activities/{activityId}/tutorial") {
        fun with(activityId: String) = "explore/activities/$activityId/tutorial"
    }
    data object ActivityComplete : Screen("explore/activities/{activityId}/complete/{creationId}") {
        fun with(activityId: String, creationId: String) = "explore/activities/$activityId/complete/$creationId"
    }
    data object ActivityPhoto : Screen("explore/activities/{activityId}/photo/{creationId}") {
        fun with(activityId: String, creationId: String) = "explore/activities/$activityId/photo/$creationId"
    }
    data object ActivityNoticing : Screen("explore/activities/{activityId}/noticing/{creationId}") {
        fun with(activityId: String, creationId: String) = "explore/activities/$activityId/noticing/$creationId"
    }
    data object MyCreations : Screen("my-creations")
    data object CreationDetails : Screen("my-creations/{creationId}") {
        fun with(creationId: String) = "my-creations/$creationId"
    }

    /** Puzzle → Tangram level grid. */
    data object TangramLevels : Screen("puzzle/tangram")
    /** One Tangram level; [level] is 1-based. */
    data object TangramGame : Screen("puzzle/tangram/{level}") {
        fun withLevel(level: Int) = "puzzle/tangram/$level"
    }
    data object ReadingLevel : Screen("reading-level/{childId}") {
        fun withId(childId: Long) = "reading-level/$childId"
    }
    data object Streak : Screen("streak/{childId}") {
        fun withId(childId: Long) = "streak/$childId"
    }
    data object Vocabulary : Screen("vocabulary/{childId}") {
        fun withId(childId: Long) = "vocabulary/$childId"
    }
    data object Classroom : Screen("classroom/{childId}") {
        fun withId(childId: Long) = "classroom/$childId"
    }
    data object Quiz : Screen("quiz/{storyId}/{childId}") {
        fun withIds(storyId: Long, childId: Long) = "quiz/$storyId/$childId"
    }
}
