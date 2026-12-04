package com.tamixa.api.admin

import com.fasterxml.jackson.databind.ObjectMapper
import com.tamixa.api.ApiVersion
import com.tamixa.application.storylibrary.InteractiveActivityValidator
import com.tamixa.infrastructure.persistence.ActivityTemplateEntity
import com.tamixa.infrastructure.persistence.ActivityTemplateJpaRepository
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/**
 * Admin Activity Library: save an activity (game type, settings, Tamixa's lines) as a template and reuse it in any
 * story. Templates are plain data; the story editor copies one into a scene, where it is edited and checked as usual.
 */
@RestController
@Validated
@RequestMapping("${ApiVersion.V1}/admin/activity-templates")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','CONTENT_MANAGER')")
class ActivityTemplateAdminController(
    private val templates: ActivityTemplateJpaRepository,
    private val objectMapper: ObjectMapper,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @GetMapping
    fun list(@RequestParam(required = false) type: String?): List<ActivityTemplateResponse> =
        (type?.trim()?.takeIf { it.isNotEmpty() }?.let { templates.findAllByActivityTypeOrderByUpdatedAtDesc(it) }
            ?: templates.findAllByOrderByUpdatedAtDesc()).map { it.toResponse() }

    @PostMapping
    fun create(@Valid @RequestBody body: ActivityTemplateRequest): ResponseEntity<Any> {
        val type = body.activityType.trim()
        if (type !in InteractiveActivityValidator.KNOWN_TYPES) {
            return ResponseEntity.badRequest().body(mapOf("message" to "Unknown activity type \"$type\""))
        }
        // Templates are small structured data; refuse anything that isn't (e.g. pasted pictures).
        if (objectMapper.writeValueAsString(body.configuration).length > MAX_CONFIGURATION_CHARS) {
            return ResponseEntity.badRequest().body(mapOf("message" to "Template is too large"))
        }
        val saved = templates.save(
            ActivityTemplateEntity(
                name = body.name.trim(),
                activityType = type,
                language = body.language?.trim()?.take(10)?.ifEmpty { null },
                configuration = body.configuration,
                createdBy = SecurityContextHolder.getContext().authentication?.name,
            )
        )
        log.info("Activity template saved id={} type={}", saved.id, type)
        return ResponseEntity.status(HttpStatus.CREATED).body(saved.toResponse())
    }

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Unit> {
        if (!templates.existsById(id)) return ResponseEntity.notFound().build()
        templates.deleteById(id)
        log.info("Activity template deleted id={}", id)
        return ResponseEntity.noContent().build()
    }

    private fun ActivityTemplateEntity.toResponse() =
        ActivityTemplateResponse(id, name, activityType, language, configuration, updatedAt.toString())

    private companion object {
        const val MAX_CONFIGURATION_CHARS = 60_000
    }
}

data class ActivityTemplateRequest(
    @field:NotBlank @field:Size(max = 200) val name: String,
    @field:NotBlank @field:Size(max = 60) val activityType: String,
    @field:Size(max = 10) val language: String? = null,
    val configuration: Map<String, Any?> = emptyMap(),
)

data class ActivityTemplateResponse(
    val id: Long,
    val name: String,
    val activityType: String,
    val language: String?,
    val configuration: Map<String, Any?>,
    val updatedAt: String,
)
