package com.tamixa.api.config.openapi

import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.PathItem
import io.swagger.v3.oas.models.tags.Tag
import org.springdoc.core.customizers.OpenApiCustomizer
import org.springdoc.core.models.GroupedOpenApi
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile

/**
 * Swagger groups (the "Select a definition" dropdown). Every group is a filtered view of the same single API; no
 * endpoint, URL, request or response is changed. Classification lives in [ApiAudienceRegistry].
 *
 *  - all          every endpoint (what /v3/api-docs showed before groups)
 *  - shared       APIs any app may use
 *  - android      shared + Android-specific; endpoints the Android app calls are also listed under "Used by Android app"
 *  - web          shared + Web-specific; endpoints the Web app calls are also listed under "Used by Web app"
 *  - admin        admin dashboard APIs
 *  - unclassified not decided yet
 *  - dev          developer tools (dev profile only)
 *
 * Swagger UI lists the groups alphabetically by group id.
 */
@Configuration
class OpenApiGroupsConfig {

    @Bean
    fun allApisGroup(): GroupedOpenApi = group("all", "All APIs") { _, _ -> true }

    @Bean
    fun sharedApisGroup(): GroupedOpenApi = group("shared", "Shared (Android + Web)") { method, path ->
        ApiAudienceRegistry.audienceOf(method, path) == ApiAudience.SHARED
    }

    @Bean
    fun androidApisGroup(): GroupedOpenApi = group(
        ANDROID_GROUP, "Android",
        usageTag = USED_BY_ANDROID_TAG to ApiAudienceRegistry::usedByAndroid,
    ) { method, path ->
        ApiAudienceRegistry.audienceOf(method, path) in setOf(ApiAudience.SHARED, ApiAudience.ANDROID)
    }

    @Bean
    fun webApisGroup(): GroupedOpenApi = group(
        "web", "Web",
        usageTag = USED_BY_WEB_TAG to ApiAudienceRegistry::usedByWeb,
    ) { method, path ->
        ApiAudienceRegistry.audienceOf(method, path) in setOf(ApiAudience.SHARED, ApiAudience.WEB)
    }

    @Bean
    fun adminApisGroup(): GroupedOpenApi = group("admin", "Admin") { method, path ->
        ApiAudienceRegistry.audienceOf(method, path) == ApiAudience.ADMIN
    }

    @Bean
    fun unclassifiedApisGroup(): GroupedOpenApi = group("unclassified", "Unclassified (to decide)") { method, path ->
        ApiAudienceRegistry.audienceOf(method, path) == ApiAudience.UNCLASSIFIED
    }

    /** Dev tools only exist in the dev profile, so their group does too. */
    @Bean
    @Profile("dev")
    fun devApisGroup(): GroupedOpenApi = group("dev", "Dev tools") { method, path ->
        ApiAudienceRegistry.audienceOf(method, path) == ApiAudience.DEV
    }

    private fun group(
        name: String,
        displayName: String,
        usageTag: Pair<String, (String, String) -> Boolean>? = null,
        keep: (method: String, path: String) -> Boolean,
    ): GroupedOpenApi = GroupedOpenApi.builder()
        .group(name)
        .displayName(displayName)
        .pathsToMatch("/**")
        .addOpenApiCustomizer(keepOnly(keep))
        .addOpenApiCustomizer(readableTags())
        .apply { if (usageTag != null) addOpenApiCustomizer(markUsage(usageTag.first, usageTag.second)) }
        .build()

    /** Removes every operation the group does not include (and paths left empty). */
    private fun keepOnly(keep: (String, String) -> Boolean) = OpenApiCustomizer { openApi: OpenAPI ->
        val paths = openApi.paths ?: return@OpenApiCustomizer
        paths.entries.removeIf { (path, item) ->
            item.readOperationsMap().keys.toList().forEach { method ->
                if (!keep(method.name, path)) item.operation(method, null)
            }
            item.readOperations().isEmpty()
        }
    }

    /** "story-controller" -> "Story" so the sections read as features, not class names. */
    private fun readableTags() = OpenApiCustomizer { openApi: OpenAPI ->
        openApi.paths?.values?.forEach { item ->
            item.readOperations().forEach { op -> op.tags = op.tags?.map(::readableTag) }
        }
        openApi.tags = openApi.tags?.map { Tag().name(readableTag(it.name)).description(it.description) }
    }

    /** Also lists the operations a client calls today under one extra section, e.g. "Used by Android app". */
    private fun markUsage(tag: String, used: (String, String) -> Boolean) = OpenApiCustomizer { openApi: OpenAPI ->
        openApi.paths?.forEach { (path, item: PathItem) ->
            item.readOperationsMap().forEach { (method, op) ->
                if (used(method.name, path)) op.tags = listOf(tag) + (op.tags ?: emptyList())
            }
        }
        openApi.tags = listOf(Tag().name(tag).description("Endpoints this app calls today")) + (openApi.tags ?: emptyList())
    }

    companion object {
        const val ANDROID_GROUP = "android"
        const val USED_BY_ANDROID_TAG = "★ Used by Android app"
        const val USED_BY_WEB_TAG = "★ Used by Web app"

        internal fun readableTag(raw: String): String =
            if (!raw.endsWith("-controller")) raw
            else raw.removeSuffix("-controller").split('-').joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
    }
}
