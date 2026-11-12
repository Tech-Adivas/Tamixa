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
        /** கதையாக மாறு: become a character, decide by tapping the picture. */
        const val HUB_PLAY_THE_STORY = "play_story"
        fun withHub(hub: String = HUB_CATEGORIES): String = "library?hub=$hub"
    }
    data object StorySelection : Screen("stories")
    data object StoryGeneration : Screen("stories/generate")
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
