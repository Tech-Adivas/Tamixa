package com.tamixa.infrastructure.gemini

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.tamixa.application.port.CoverVideoGenerationPort
import com.tamixa.application.port.SceneClipGenerationPort
import com.tamixa.infrastructure.config.AppProperties
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Component
import org.springframework.web.client.RestTemplate
import java.awt.Color
import java.awt.Graphics2D
import java.awt.Image
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.URI
import java.util.Base64
import javax.imageio.ImageIO

/**
 * Google **Veo** image-to-video (`predictLongRunning` + poll + download), for two uses:
 * - [CoverVideoGenerationPort]: animated covers — only while `app.cover-animation.veo.enabled=true`;
 * - [SceneClipGenerationPort]: moving scene pictures — only while `app.scene-clips.enabled=true`.
 * The bean exists when either switch is on; each use checks its own switch, so turning on scene clips never starts
 * paid cover videos.
 *
 * Two API surfaces (`app.cover-animation.veo.api-url-style`):
 * - `google-ai`: `generativelanguage.googleapis.com/v1beta/models/{model}:predictLongRunning`, poll the operation,
 *   download the video URI;
 * - `vertex`: `{region}-aiplatform.googleapis.com/v1/publishers/google/models/{model}:predictLongRunning`, poll with
 *   `:fetchPredictOperation`; the video comes back inline (base64).
 * The API key is always sent as the `x-goog-api-key` header, never in the URL (URLs end up in error logs).
 *
 * @see [Google video generation docs](https://ai.google.dev/gemini-api/docs/video)
 */
@Component
@ConditionalOnExpression("\${app.cover-animation.veo.enabled:false} or \${app.scene-clips.enabled:false}")
class VeoLiteCoverVideoClient(
    private val restTemplate: RestTemplate,
    private val objectMapper: ObjectMapper,
    private val appProperties: AppProperties,
) : CoverVideoGenerationPort, SceneClipGenerationPort {

    private val log = LoggerFactory.getLogger(javaClass)

    private val cfg get() = appProperties.coverAnimation.veo

    private val vertex get() = GeminiUrlBuilder.ApiUrlStyle.parse(cfg.apiUrlStyle) == GeminiUrlBuilder.ApiUrlStyle.VERTEX_PUBLISHERS

    override fun generateVideoFromImage(imageBytes: ByteArray, motionPrompt: String): ByteArray? {
        if (!cfg.enabled) {
            log.debug("Veo cover video skipped: app.cover-animation.veo.enabled=false")
            return null
        }
        return generate(imageBytes, motionPrompt, cfg.durationSeconds, fitWholePicture = false, use = "cover video")
    }

    override fun generateSceneClip(imageBytes: ByteArray, motionPrompt: String): ByteArray? {
        if (!appProperties.sceneClips.enabled) {
            log.debug("Veo scene clip skipped: app.scene-clips.enabled=false")
            return null
        }
        return generate(imageBytes, motionPrompt, appProperties.sceneClips.durationSeconds, fitWholePicture = true, use = "scene clip")
    }

    private fun generate(imageBytes: ByteArray, motionPrompt: String, duration: String, fitWholePicture: Boolean, use: String): ByteArray? {
        val apiKey = appProperties.llm.gemini.apiKey.trim()
        if (apiKey.isEmpty()) {
            log.warn("Veo {} skipped: GEMINI_API_KEY is blank", use)
            return null
        }
        if (imageBytes.isEmpty()) {
            log.warn("Veo {} skipped: empty image", use)
            return null
        }
        return try {
            runVeoJob(apiKey, imageBytes, motionPrompt, normalizeDuration(duration), fitWholePicture)
        } catch (e: Exception) {
            log.warn("Veo {} failed: {}", use, e.message)
            null
        }
    }

    private fun runVeoJob(apiKey: String, imageBytes: ByteArray, motionPrompt: String, duration: String, fitWholePicture: Boolean): ByteArray? {
        val (frameBytes, mimeType) = prepareFrame(imageBytes, fitWholePicture)
        val base = cfg.baseUrl.trimEnd('/')
        val model = cfg.model.trim().removePrefix("models/")
        val prompt = motionPrompt.trim().take(PROMPT_MAX_CHARS)
        val frame = Base64.getEncoder().encodeToString(frameBytes)

        val image: Map<String, Any> = if (vertex) {
            mapOf("bytesBase64Encoded" to frame, "mimeType" to mimeType)
        } else {
            mapOf("inlineData" to mapOf("mimeType" to mimeType, "data" to frame))
        }
        val parameters: Map<String, Any> = buildMap {
            put("aspectRatio", cfg.aspectRatio.trim().ifBlank { "16:9" })
            put("resolution", cfg.resolution.trim().ifBlank { "720p" })
            put("personGeneration", normalizePersonGeneration(cfg.personGeneration))
            if (vertex) {
                put("durationSeconds", duration.toInt())
                put("sampleCount", 1)
                // Narration is the soundtrack; generated audio would only add cost.
                put("generateAudio", false)
            } else {
                put("durationSeconds", duration)
            }
        }
        val json = objectMapper.writeValueAsString(
            mapOf("instances" to listOf(mapOf("prompt" to prompt, "image" to image)), "parameters" to parameters),
        )
        val headers = HttpHeaders().apply {
            set("x-goog-api-key", apiKey)
            contentType = MediaType.APPLICATION_JSON
        }
        val startUrl = if (vertex) {
            "$base/v1/${vertexModelPath(base, model)}:predictLongRunning"
        } else {
            "$base/v1beta/models/$model:predictLongRunning"
        }
        val startResponse: ResponseEntity<String> = try {
            restTemplate.exchange(startUrl, HttpMethod.POST, HttpEntity(json, headers), String::class.java)
        } catch (e: Exception) {
            log.error("Veo predictLongRunning HTTP error (model={}): {}", model, e.message)
            return null
        }
        val startBody = startResponse.body ?: run {
            log.warn("Veo predictLongRunning returned empty body")
            return null
        }
        val startTree = objectMapper.readTree(startBody)
        if (startTree.has("error")) {
            log.warn("Veo predictLongRunning API error: {}", startTree.path("error").toString().take(500))
            return null
        }
        val operationName = startTree.path("name").textValue()?.trim()
        if (operationName.isNullOrEmpty()) {
            log.warn("Veo predictLongRunning missing operation name: {}", startBody.take(400))
            return null
        }
        log.info("Veo job started model={} duration={}s style={}", model, duration, if (vertex) "vertex" else "google-ai")
        val deadline = System.currentTimeMillis() + cfg.maxWaitSec.coerceIn(30, 900) * 1000L
        val intervalMs = cfg.pollIntervalSec.coerceIn(3, 60) * 1000L
        var lastBody: String? = null
        while (System.currentTimeMillis() < deadline) {
            Thread.sleep(intervalMs)
            val statusResponse = try {
                poll(base, model, operationName, headers)
            } catch (e: Exception) {
                log.warn("Veo operation poll failed: {}", e.message)
                continue
            }
            lastBody = statusResponse
            if (statusResponse.isNullOrEmpty()) continue
            val node = objectMapper.readTree(statusResponse)
            if (node.path("error").isObject) {
                log.warn("Veo operation error: {}", node.path("error").toString().take(500))
                return null
            }
            if (!node.path("done").asBoolean(false)) continue
            inlineVideo(node)?.let { bytes ->
                log.info("Veo video received inline {} bytes", bytes.size)
                return bytes
            }
            val videoUri = extractVideoDownloadUri(node)
            if (videoUri.isNullOrBlank()) {
                // Vertex reports safety-filtered results here instead of an error.
                log.warn("Veo done but no video in response: {}", summarizeDone(node))
                return null
            }
            return downloadVideo(apiKey, videoUri)
        }
        log.warn("Veo operation timed out after {}s; last={}", cfg.maxWaitSec, lastBody?.take(300))
        return null
    }

    private fun poll(base: String, model: String, operationName: String, headers: HttpHeaders): String? {
        if (!vertex) {
            val pollUrl = if (operationName.startsWith("http")) operationName else "$base/$operationName"
            return restTemplate.exchange(URI.create(pollUrl), HttpMethod.GET, HttpEntity<Any>(null, headers), String::class.java).body
        }
        // projects/{p}/locations/{l}/publishers/google/models/{m}/operations/{id} → the model path it belongs to.
        val modelPath = operationName.substringBefore("/operations/", "").takeIf { it.isNotBlank() }
            ?: vertexModelPath(base, model)
        val body = objectMapper.writeValueAsString(mapOf("operationName" to operationName))
        return restTemplate.exchange(
            "$base/v1/$modelPath:fetchPredictOperation",
            HttpMethod.POST,
            HttpEntity(body, headers),
            String::class.java,
        ).body
    }

    /**
     * `projects/{p}/locations/{l}/publishers/google/models/{m}` when a project is configured (Veo needs it), else the
     * project-less publisher path. The region comes from config or the `{region}-aiplatform` host of [base].
     */
    internal fun vertexModelPath(base: String, model: String): String {
        val project = cfg.project.trim()
        if (project.isEmpty()) return "publishers/google/models/$model"
        val location = cfg.location.trim().ifBlank {
            URI.create(base).host.orEmpty().substringBefore("-aiplatform", "").ifBlank { "us-central1" }
        }
        return "projects/$project/locations/$location/publishers/google/models/$model"
    }

    /** Vertex returns `response.videos[0].bytesBase64Encoded` when no storage bucket is given. */
    private fun inlineVideo(doneNode: JsonNode): ByteArray? {
        val videos = doneNode.path("response").path("videos")
        if (!videos.isArray || videos.size() == 0) return null
        val b64 = videos[0].path("bytesBase64Encoded").textValue()?.takeIf { it.isNotBlank() } ?: return null
        return Base64.getDecoder().decode(b64)
    }

    private fun summarizeDone(doneNode: JsonNode): String {
        val response = doneNode.path("response")
        val filtered = response.path("raiMediaFilteredCount").asInt(0)
        val reasons = response.path("raiMediaFilteredReasons").toString()
        return if (filtered > 0) "filtered=$filtered reasons=${reasons.take(300)}" else doneNode.toString().take(600)
    }

    private fun downloadVideo(apiKey: String, videoUri: String): ByteArray? {
        val headers = HttpHeaders().apply { set("x-goog-api-key", apiKey) }
        return try {
            val entity = HttpEntity<Any>(null, headers)
            val uri = URI.create(videoUri)
            val bytes = restTemplate.exchange(uri, HttpMethod.GET, entity, ByteArray::class.java).body
            if (bytes == null || bytes.isEmpty()) {
                log.warn("Veo video download empty")
                null
            } else {
                log.info("Veo video downloaded {} bytes", bytes.size)
                bytes
            }
        } catch (e: Exception) {
            log.error("Veo video download failed: {}", e.message)
            null
        }
    }

    private fun extractVideoDownloadUri(doneNode: JsonNode): String? {
        val response = doneNode.path("response")
        val samples = response.path("generateVideoResponse").path("generatedSamples")
        if (samples.isArray && samples.size() > 0) {
            val uri = samples[0].path("video").path("uri").textValue()?.trim()
            if (!uri.isNullOrEmpty()) return uri
        }
        // Alternate shapes (defensive)
        val alt = response.path("generatedVideos")
        if (alt.isArray && alt.size() > 0) {
            val uri = alt[0].path("video").path("uri").textValue()?.trim()
            if (!uri.isNullOrEmpty()) return uri
        }
        return null
    }

    private fun normalizeDuration(raw: String): String {
        val s = raw.trim()
        return when (s) {
            "4", "6", "8" -> s
            else -> {
                log.debug("Veo durationSeconds {} invalid; using 4", raw)
                "4"
            }
        }
    }

    private fun normalizePersonGeneration(raw: String): String {
        val s = raw.trim().lowercase()
        // Image-to-video: Google documents allow_adult for this path
        return when (s) {
            "allow_adult", "allow_all" -> "allow_adult"
            else -> "allow_adult"
        }
    }

    /**
     * The 1280x720 first frame. Covers are cropped to fill it. With [fitWholePicture] the whole picture sits in the
     * middle (full height) over a soft blurred copy of itself, so a square player that crops the 16:9 clip to a square
     * shows exactly the original picture.
     */
    private fun prepareFrame(imageBytes: ByteArray, fitWholePicture: Boolean): Pair<ByteArray, String> {
        val mime = detectMimeType(imageBytes)
        return try {
            val original = ImageIO.read(ByteArrayInputStream(imageBytes))
            if (original == null) {
                log.debug("ImageIO could not read frame; sending original bytes as {}", mime)
                return imageBytes to mime
            }
            val frame = if (fitWholePicture) fitOverBlur(original, TARGET_W, TARGET_H) else scaleAndCropTo16x9(original, TARGET_W, TARGET_H)
            val out = ByteArrayOutputStream()
            ImageIO.write(frame, "png", out)
            out.toByteArray() to "image/png"
        } catch (e: Exception) {
            log.warn("Frame resize failed ({}); using original bytes", e.message)
            imageBytes to mime
        }
    }

    private fun detectMimeType(bytes: ByteArray): String {
        if (bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()) {
            return "image/jpeg"
        }
        if (bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
        ) {
            return "image/png"
        }
        return "image/png"
    }

    private fun fitOverBlur(src: BufferedImage, targetW: Int, targetH: Int): BufferedImage {
        val out = BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB)
        // Blur: shrink the filling copy to a few dozen pixels, then stretch it back up smoothly.
        val tiny = scaleAndCropTo16x9(src, BLUR_W, BLUR_W * targetH / targetW)
        val sw = src.width.coerceAtLeast(1)
        val sh = src.height.coerceAtLeast(1)
        val scale = minOf(targetW.toDouble() / sw, targetH.toDouble() / sh)
        val fw = (sw * scale).toInt().coerceAtLeast(1)
        val fh = (sh * scale).toInt().coerceAtLeast(1)
        val g: Graphics2D = out.createGraphics()
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            g.drawImage(tiny, 0, 0, targetW, targetH, null)
            g.color = Color(0, 0, 0, 70)
            g.fillRect(0, 0, targetW, targetH)
            g.drawImage(src.getScaledInstance(fw, fh, Image.SCALE_SMOOTH), (targetW - fw) / 2, (targetH - fh) / 2, null)
        } finally {
            g.dispose()
        }
        return out
    }

    private fun scaleAndCropTo16x9(src: BufferedImage, targetW: Int, targetH: Int): BufferedImage {
        val sw = src.width.coerceAtLeast(1)
        val sh = src.height.coerceAtLeast(1)
        val scale = maxOf(targetW.toDouble() / sw, targetH.toDouble() / sh)
        val nw = (sw * scale).toInt().coerceAtLeast(1)
        val nh = (sh * scale).toInt().coerceAtLeast(1)
        val scaled = BufferedImage(nw, nh, BufferedImage.TYPE_INT_RGB)
        val g1: Graphics2D = scaled.createGraphics()
        try {
            g1.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            g1.drawImage(src.getScaledInstance(nw, nh, Image.SCALE_SMOOTH), 0, 0, null)
        } finally {
            g1.dispose()
        }
        val x = (nw - targetW) / 2
        val y = (nh - targetH) / 2
        val out = BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB)
        val g2: Graphics2D = out.createGraphics()
        try {
            g2.drawImage(scaled, 0, 0, targetW, targetH, x, y, x + targetW, y + targetH, null)
        } finally {
            g2.dispose()
        }
        return out
    }

    private companion object {
        const val TARGET_W = 1280
        const val TARGET_H = 720
        const val BLUR_W = 32
        const val PROMPT_MAX_CHARS = 1500
    }
}
