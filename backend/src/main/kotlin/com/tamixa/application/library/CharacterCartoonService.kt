package com.tamixa.application.library

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.tamixa.api.ApiVersion
import com.tamixa.application.port.ImageGenerationPort
import com.tamixa.application.port.ProxyStoragePort
import com.tamixa.application.port.StoryLibraryRepositoryPort
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Service
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap

/**
 * "Play as me" in "Play the story": turns any uploaded picture (a child, a parent, a pet, a drawing…) into a story
 * character in the story's cartoon style — the character's portrait and their thinking pose — so the child plays
 * the story as that cartoon. The character's own artwork (from Admin) is sent as a second reference, so the cartoon
 * gets the same art style and costume as the story's pictures. Works for every character story (point of view and
 * "Play the story").
 *
 * Privacy: the picture is only held in memory for the image provider calls and is never stored or logged; the
 * cartoons are returned to the app and not kept on the server either. Callers must check consent first.
 */
@Service
class CharacterCartoonService(
    private val repository: StoryLibraryRepositoryPort,
    private val imageGeneration: ImageGenerationPort,
    private val objectMapper: ObjectMapper,
    /** Reads the character's stored artwork back, to send it as the style / costume reference. */
    @Autowired(required = false) private val proxyStorage: ProxyStoragePort? = null,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /** Cartoons made per family per day (each is 2 provider calls). */
    private val dailyCounts = ConcurrentHashMap<String, Pair<LocalDate, Int>>()

    data class Cartoon(val portrait: ByteArray, val thinking: ByteArray?)

    class DailyLimitReached : RuntimeException("Daily limit for Play-as-me pictures reached")

    /**
     * Draws [characterId] of library story [storyId] to look like the person or thing in [picture].
     * @throws IllegalArgumentException unknown story / character
     * @throws DailyLimitReached more than [DAILY_LIMIT] cartoons today for [familyKey]
     * @return null when the image provider could not draw it (e.g. it refused the picture)
     */
    fun cartoonize(familyKey: String, storyId: Long, characterId: String, picture: ByteArray): Cartoon? {
        val story = repository.findById(storyId) ?: throw IllegalArgumentException("Story not found")
        val graph = story.interactiveGraphJson?.let { runCatching { objectMapper.readTree(it) }.getOrNull() }
            ?: throw IllegalArgumentException("Story has no interactive graph")
        val character = graph.path("characters").takeIf { it.isArray }
            ?.firstOrNull { it.path("id").asText("") == characterId && !it.path("companion").asBoolean(false) }
            ?: throw IllegalArgumentException("Unknown character")
        takeDailySlot(familyKey)

        val name = clean(character.path("name").asText(""))
        val about = clean(character.path("about").asText(""))
        val title = clean(story.title?.takeIf { it.isNotBlank() } ?: story.theme)
        val art = characterArt(character)
        log.info(
            "Play-as-me cartoon storyId={} character={} pictureBytes={} styleReference={}",
            storyId, characterId, picture.size, art != null,
        )

        val portrait = drawWithRetry(portraitPrompt(name, about, title, art != null), listOfNotNull(picture, art)) ?: run {
            log.warn("Play-as-me portrait failed storyId={} character={}", storyId, characterId)
            return null
        }
        // The thinking pose follows the new portrait too, so both look like the same cartoon.
        val thinking = drawWithRetry(thinkingPrompt(name, about, title), listOf(picture, portrait))
        if (thinking == null) log.warn("Play-as-me thinking pose failed storyId={} character={}", storyId, characterId)
        // JPEG for the phone: ~10x smaller than the model's PNG.
        return Cartoon(
            portrait = StoryImageCompression.toJpeg(portrait) ?: portrait,
            thinking = thinking?.let { StoryImageCompression.toJpeg(it) ?: it },
        )
    }

    private fun takeDailySlot(familyKey: String) {
        val today = LocalDate.now()
        val next = dailyCounts.compute(familyKey) { _, old ->
            if (old == null || old.first != today) today to 1 else today to old.second + 1
        }!!
        if (next.second > DAILY_LIMIT) throw DailyLimitReached()
    }

    /**
     * The character's own artwork: the front full-body picture (`poses.turn_0`), else the portrait, else the pop-up
     * picture; null when none is stored (then the prompt alone sets the style).
     */
    private fun characterArt(character: JsonNode): ByteArray? =
        listOf(
            character.path("poses").path("turn_0").asText(""),
            character.path("imageUrl").asText(""),
            character.path("popImageUrl").asText(""),
        ).firstNotNullOfOrNull { readStoredImage(it) }

    private fun readStoredImage(url: String): ByteArray? {
        val key = url.substringAfter("${ApiVersion.V1}/covers/", "").substringBefore('?').takeIf { it.isNotBlank() }
            ?: return null
        val bytes = runCatching { proxyStorage?.getObject(key) }
            .onFailure { log.warn("Play-as-me could not read character art key={}: {}", key, it.message) }
            .getOrNull() ?: return null
        return StoryImageCompression.toJpeg(bytes, maxSide = REFERENCE_MAX_SIDE) ?: bytes
    }

    private fun drawWithRetry(prompt: String, references: List<ByteArray>): ByteArray? {
        repeat(ATTEMPTS) { attempt ->
            imageGeneration.generateStoryScene(prompt, references)?.let { return it }
            if (attempt < ATTEMPTS - 1) Thread.sleep(RETRY_PAUSE_MS)
        }
        return null
    }

    private fun likeness(name: String, about: String) =
        "Turn whoever or whatever is in the first reference picture into the story character $name" +
            "${if (about.isNotBlank()) " ($about)" else ""}. Keep them clearly recognisable — face shape, skin tone, " +
            "hair, eyes, glasses, and for an animal or toy its colours and shape — but dressed and styled as this " +
            "character. If the picture shows several people, use the one in the middle. "

    /** With [hasArt] the second reference is the character's own artwork: copy its art style and costume. */
    private fun styleOf(hasArt: Boolean) = if (hasArt) {
        "The second reference picture is how this character looks in the story: draw in exactly that art style " +
            "(same rendering, line work, shading, colours and proportions) and give them that character's outfit, " +
            "accessories and hairstyle details, so they look like they truly belong in the story's pictures. Take only " +
            "the face and identity from the first picture, and only the style and costume from the second. "
    } else {
        "Consistent soft 3D animated storybook style, rich colours. "
    }

    private fun portraitPrompt(name: String, about: String, title: String, hasArt: Boolean) =
        "Children's picture-book character portrait for the Tamixa story app (ages 4-10, South Indian Tamil setting). " +
            likeness(name, about) + styleOf(hasArt) +
            "Head and shoulders, facing the viewer with a warm friendly smile, centred, plain soft gradient background " +
            "so it works as a round profile picture. " +
            "Gentle and kind; nothing scary or embarrassing. No text, letters or words. Square, no border. Story: $title."

    private fun thinkingPrompt(name: String, about: String, title: String) =
        "Children's picture-book character illustration for the Tamixa story app. " + likeness(name, about) +
            "The second reference picture is this same character's portrait: draw exactly the same cartoon character. " +
            "Pose: deep in thought, trying to decide what to do — one hand on the chin, eyes looking up and to the side, " +
            "a curious wondering expression, a small soft glow of ideas near the head. Upper body, centred, plain dark " +
            "navy-purple background with a soft light behind. Exactly the same art style as the portrait. No text, letters, words " +
            "or thought bubbles. Square, no border. Story: $title."

    private fun clean(text: String): String =
        text.replace(Regex("[^\\p{L}\\p{M}\\p{N}\\s.,?!'-]"), " ").replace(Regex("\\s+"), " ").trim()

    companion object {
        const val DAILY_LIMIT = 10
        private const val ATTEMPTS = 2
        private const val RETRY_PAUSE_MS = 15_000L
        private const val REFERENCE_MAX_SIDE = 768
    }
}
