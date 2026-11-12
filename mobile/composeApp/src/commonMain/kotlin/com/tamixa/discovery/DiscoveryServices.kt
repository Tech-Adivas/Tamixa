package com.tamixa.discovery

import com.tamixa.analytics.AppAnalytics
import com.tamixa.application.port.PreferencesPort
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.domain.AgeBand
import com.tamixa.network.AuthApi
import com.tamixa.platform.speakPlainText
import com.tamixa.platform.stopPlainTextSpeech
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.ExperimentalResourceApi

/**
 * Development content provider (the "mock repository"): reads the bundled, clearly marked development library
 * `composeResources/files/discovery/volume1.json` and returns only published entries.
 * TODO(backend): replace with an API source returning reviewed, published discoveries (same JSON shape); register it
 *  in SharedModule. Throwing (offline) is fine — the repository keeps using its cached queue.
 */
class BundledDiscoveryContentSource(private val path: String = "files/discovery/volume1.json") : DiscoveryContentSource {
    @OptIn(ExperimentalResourceApi::class)
    override suspend fun publishedLibrary(): List<Discovery> {
        val text = Res.readBytes(path).decodeToString()
        val library = DiscoverySave.json.decodeFromString(DiscoveryLibrary.serializer(), text)
        return library.discoveries.filter { it.status == ContentStatus.Published }
    }
}

/**
 * The child on this device: the one the parent last picked (shared with the life-skills screen), else the first child
 * on the account. Age comes from the child's date of birth, else the parent's story age setting, else 7–10.
 */
class AccountDiscoveryProfileProvider(
    private val authApi: AuthApi,
    private val preferences: PreferencesPort,
) : DiscoveryProfileProvider {
    override suspend fun current(): DiscoveryProfile? {
        val children = authApi.getProfile()?.children ?: return null
        val preferredId = runCatching { preferences.getLifeSkillPreferredChildId() }.getOrNull()
        val child = children.firstOrNull { it.id == preferredId } ?: children.firstOrNull()
        val age = child?.dateOfBirth?.let(::ageFrom)
        val group = age?.let(AgeGroup::forAge) ?: when (AgeBand.fromKey(runCatching { preferences.getStoryAgeBand() }.getOrNull())) {
            AgeBand.AGES_5_6 -> AgeGroup.Age4to6
            else -> AgeGroup.Age7to10
        }
        return DiscoveryProfile(child?.let { "child-${it.id}" } ?: DoYouKnowRepository.DEVICE_PROFILE, group)
    }

    private fun ageFrom(dateOfBirth: String): Int? {
        val dob = runCatching { LocalDate.parse(dateOfBirth.take(10)) }.getOrNull() ?: return null
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        var years = today.year - dob.year
        if (today.monthNumber < dob.monthNumber || (today.monthNumber == dob.monthNumber && today.dayOfMonth < dob.dayOfMonth)) years--
        return years.takeIf { it in 0..18 }
    }
}

/**
 * "Tell Me!" narration. Uses the app's on-device TTS; prerecorded audio per discovery/locale can replace it later.
 * TODO(audio): word highlighting needs TTS range callbacks (not exposed by speakPlainText yet).
 */
interface NarrationService {
    fun play(text: Text, languageCode: String)
    fun replay(text: Text, languageCode: String) = play(text, languageCode)
    fun stop()
}

class TtsNarrationService : NarrationService {
    override fun play(text: Text, languageCode: String) = speakPlainText(text.resolve(languageCode), text.languageFor(languageCode))
    override fun stop() = stopPlainTextSpeech()
}

class AppDiscoveryAnalytics(private val analytics: AppAnalytics) : DiscoveryAnalytics {
    override fun track(event: String, discoveryId: String?, extra: String?) = analytics.trackDiscovery(event, discoveryId, extra)
}

/** Existing app destinations a discovery may link to (no duplicate educational pages). */
enum class ExploreLink(val key: String) {
    Tales("tales"), Rhymes("rhymes"), LearnWithTamixa("learn"), Activities("activities"), Games("games"), DailyToday("today");

    companion object {
        fun fromKey(key: String?): ExploreLink? = entries.firstOrNull { it.key == key }
    }
}
