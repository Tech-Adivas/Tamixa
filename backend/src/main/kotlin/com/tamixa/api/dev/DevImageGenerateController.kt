package com.tamixa.api.dev

import com.tamixa.api.ApiVersion
import com.tamixa.application.port.ImageGenerationPort
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.ObjectProvider
import org.springframework.context.annotation.Profile
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Dev-only: draw one picture from a prompt with the configured image provider, for bundled app artwork
 * (e.g. Class 1 Tamil vowel word pictures). Not a product feature; the dev paths are denied outside the dev profile.
 *
 * POST /api/v1/dev/generate-image {"prompt": "..."} → image bytes (PNG/JPEG as the provider returns).
 * The prompt is sent as written (no story-cover wrapper).
 */
@RestController
@RequestMapping("${ApiVersion.V1}/dev")
@Profile("dev")
class DevImageGenerateController(
    private val imageGeneration: ObjectProvider<ImageGenerationPort>,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    data class GenerateImageRequest(val prompt: String? = null)

    @PostMapping("/generate-image")
    fun generate(@RequestBody request: GenerateImageRequest): ResponseEntity<Any> {
        val prompt = request.prompt?.trim().orEmpty()
        if (prompt.isEmpty() || prompt.length > MAX_PROMPT_CHARS) {
            return ResponseEntity.badRequest().body(mapOf("message" to "prompt is required (max $MAX_PROMPT_CHARS characters)"))
        }
        val port = imageGeneration.ifAvailable
            ?: return ResponseEntity.status(503).body(mapOf("message" to "No image provider is configured"))
        log.info("Dev image generation requested: promptChars={}", prompt.length)
        val bytes = try {
            port.generateStoryScene(prompt, emptyList())
        } catch (e: Exception) {
            log.warn("Dev image generation failed: {}", e.message)
            null
        } ?: return ResponseEntity.status(502).body(mapOf("message" to "Image provider returned no image"))
        val type = if (bytes.size > 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) MediaType.IMAGE_JPEG else MediaType.IMAGE_PNG
        return ResponseEntity.ok().contentType(type).body(bytes)
    }

    private companion object {
        const val MAX_PROMPT_CHARS = 2000
    }
}
