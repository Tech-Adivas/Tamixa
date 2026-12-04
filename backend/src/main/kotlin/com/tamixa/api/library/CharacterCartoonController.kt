package com.tamixa.api.library

import com.tamixa.api.ApiVersion
import com.tamixa.application.consent.ConsentService
import com.tamixa.application.library.CharacterCartoonService
import org.slf4j.LoggerFactory
import org.springframework.http.CacheControl
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.util.Base64

/**
 * "Play as me" (Play the story): POST a picture, get the story character drawn to look like it.
 *
 * - 400 PLAY_AS_ME_CONSENT_REQUIRED until the parent agreed (POST /consent with [PLAY_AS_ME_CONSENT], or send
 *   `consent=true` with the upload after the in-app consent screen).
 * - 400 for a missing / too large / non-image picture or an unknown story or character.
 * - 429 after [CharacterCartoonService.DAILY_LIMIT] pictures a day; 422 when the image provider couldn't draw it.
 * - 200 `{ portrait, thinking }` as `data:image/...;base64` strings. Nothing is stored on the server: not the
 *   picture, not the cartoons.
 */
@RestController
@RequestMapping("${ApiVersion.V1}/play-the-story")
@PreAuthorize("hasRole('PARENT')")
class CharacterCartoonController(
    private val cartoonService: CharacterCartoonService,
    private val consentService: ConsentService,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @PostMapping("/stories/{storyId}/characters/{characterId}/cartoon")
    fun cartoon(
        @PathVariable storyId: Long,
        @PathVariable characterId: String,
        @RequestParam("picture") picture: MultipartFile,
        @RequestParam(value = "consent", required = false, defaultValue = "false") consent: Boolean,
    ): ResponseEntity<Any> {
        val email = SecurityContextHolder.getContext().authentication?.name
            ?: return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()
        if (consent) {
            consentService.record(email, PLAY_AS_ME_CONSENT, 1)
        } else if (!consentService.hasConsent(email, PLAY_AS_ME_CONSENT)) {
            return error(HttpStatus.BAD_REQUEST, "PLAY_AS_ME_CONSENT_REQUIRED", "A parent needs to agree before a picture is used")
        }
        if (characterId.length > MAX_ID_CHARS || !characterId.matches(Regex("[A-Za-z0-9_-]+"))) {
            return error(HttpStatus.BAD_REQUEST, "INVALID_CHARACTER", "Unknown character")
        }
        if (picture.isEmpty || picture.size > MAX_PICTURE_BYTES) {
            return error(HttpStatus.BAD_REQUEST, "INVALID_PICTURE", "Please choose a picture smaller than 8 MB")
        }
        val bytes = picture.bytes
        if (!isImage(bytes)) {
            return error(HttpStatus.BAD_REQUEST, "INVALID_PICTURE", "Please choose a photo or picture (JPEG, PNG, WEBP or HEIC)")
        }
        return try {
            val cartoon = cartoonService.cartoonize(familyKey = email.lowercase(), storyId, characterId, bytes)
                ?: return error(HttpStatus.UNPROCESSABLE_ENTITY, "CARTOON_FAILED", "We couldn't draw this picture. Try another one.")
            ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(mapOf("portrait" to dataUrl(cartoon.portrait), "thinking" to cartoon.thinking?.let(::dataUrl)))
        } catch (e: IllegalArgumentException) {
            error(HttpStatus.BAD_REQUEST, "INVALID_STORY", e.message ?: "Invalid story")
        } catch (e: CharacterCartoonService.DailyLimitReached) {
            error(HttpStatus.TOO_MANY_REQUESTS, "DAILY_LIMIT", "That's enough new pictures for today. Try again tomorrow!")
        } catch (e: Exception) {
            log.error("Play-as-me cartoon failed storyId={} character={}: {}", storyId, characterId, e.message, e)
            error(HttpStatus.INTERNAL_SERVER_ERROR, "CARTOON_FAILED", "Something went wrong. Please try again.")
        }
    }

    private fun error(status: HttpStatus, code: String, message: String): ResponseEntity<Any> =
        ResponseEntity.status(status).body(mapOf("code" to code, "message" to message))

    private fun dataUrl(bytes: ByteArray): String {
        val mime = if (bytes.size > 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) "image/jpeg" else "image/png"
        return "data:$mime;base64," + Base64.getEncoder().encodeToString(bytes)
    }

    /** JPEG, PNG, WEBP or HEIC/HEIF, by the file's first bytes (not the client's content type). */
    private fun isImage(b: ByteArray): Boolean {
        if (b.size < 12) return false
        val jpeg = b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte()
        val png = b[0] == 0x89.toByte() && b[1] == 0x50.toByte() && b[2] == 0x4E.toByte() && b[3] == 0x47.toByte()
        val webp = String(b, 0, 4, Charsets.US_ASCII) == "RIFF" && String(b, 8, 4, Charsets.US_ASCII) == "WEBP"
        val heic = String(b, 4, 4, Charsets.US_ASCII) == "ftyp" && String(b, 8, 4, Charsets.US_ASCII).lowercase() in HEIC_BRANDS
        return jpeg || png || webp || heic
    }

    companion object {
        /** Consent type (existing consent records) for sending a picture to the image AI for "Play as me". */
        const val PLAY_AS_ME_CONSENT = "play_as_me_picture"
        private const val MAX_PICTURE_BYTES = 8L * 1024 * 1024
        private const val MAX_ID_CHARS = 64
        private val HEIC_BRANDS = setOf("heic", "heix", "mif1", "msf1", "heif")
    }
}
