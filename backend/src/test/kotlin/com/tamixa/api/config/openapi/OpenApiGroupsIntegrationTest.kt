package com.tamixa.api.config.openapi

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.tamixa.IntegrationTestBase
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.TestPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get

/**
 * Swagger groups are views of the same API: together they cover every endpoint exactly once (by audience), the Android
 * and Web groups include all Shared endpoints, and every endpoint named in [ApiAudienceRegistry] really exists.
 */
// Token revocation (Redis) is not set up in the test profile; without this the app context does not start.
@TestPropertySource(properties = ["app.jwt.revocation.enabled=false"])
@WithMockUser(username = "admin@test.com", roles = ["ADMIN"])
class OpenApiGroupsIntegrationTest : IntegrationTestBase() {

    @Autowired
    private lateinit var mockMvc: MockMvc

    private val json = ObjectMapper()

    private fun spec(group: String?): JsonNode {
        val url = if (group == null) "/v3/api-docs" else "/v3/api-docs/$group"
        val res = mockMvc.perform(get(url)).andReturn().response
        assertThat(res.status).describedAs("GET $url").isEqualTo(200)
        return json.readTree(res.getContentAsString(Charsets.UTF_8))
    }

    private fun operations(doc: JsonNode): Set<String> = buildSet {
        doc.path("paths").fields().forEach { (path, item) ->
            listOf("get", "post", "put", "patch", "delete").forEach { m -> if (item.has(m)) add("${m.uppercase()} $path") }
        }
    }

    private fun taggedWith(doc: JsonNode, tag: String): Set<String> = buildSet {
        doc.path("paths").fields().forEach { (path, item) ->
            listOf("get", "post", "put", "patch", "delete").forEach { m ->
                if (item.path(m).path("tags").any { it.asText() == tag }) add("${m.uppercase()} $path")
            }
        }
    }

    @Test
    fun `the all group matches the default api docs`() {
        assertThat(operations(spec("all"))).isEqualTo(operations(spec(null)))
    }

    @Test
    fun `every endpoint is in exactly one audience group`() {
        val all = operations(spec("all"))
        val shared = operations(spec("shared"))
        val admin = operations(spec("admin"))
        val unclassified = operations(spec("unclassified"))
        // Dev endpoints are not loaded in the test profile; anything else must be in a group.
        val dev = all.filter { it.contains(" /api/v1/dev/") || it.contains(" /api/v1/debug/") }.toSet()

        assertThat(shared + admin + unclassified + dev).isEqualTo(all)
        assertThat(shared.intersect(admin)).isEmpty()
        assertThat(shared.intersect(unclassified)).isEmpty()
        assertThat(admin.intersect(unclassified)).isEmpty()
        assertThat(admin).allMatch { it.contains(" /api/v1/admin/") || it.contains(" /api/v1/library/stories/") }
    }

    @Test
    fun `android and web groups contain every shared endpoint`() {
        val shared = operations(spec("shared"))
        assertThat(operations(spec("android"))).containsAll(shared)
        assertThat(operations(spec("web"))).containsAll(shared)
    }

    @Test
    fun `used-by markers point at real endpoints in the group`() {
        val android = spec("android")
        val usedByAndroid = taggedWith(android, OpenApiGroupsConfig.USED_BY_ANDROID_TAG)
        assertThat(usedByAndroid).isNotEmpty
        assertThat(operations(android)).containsAll(usedByAndroid)

        val web = spec("web")
        assertThat(taggedWith(web, OpenApiGroupsConfig.USED_BY_WEB_TAG)).isNotEmpty
    }

    @Test
    fun `every endpoint named in the registry exists`() {
        val all = operations(spec("all"))
        assertThat(ApiAudienceRegistry.listedEndpoints() - all)
            .describedAs("registry entries with no matching endpoint (typo, or the endpoint was removed)")
            .isEmpty()
    }

    @Test
    fun `swagger try-it-out does not double the api prefix`() {
        val servers = spec("android").path("servers").map { it.path("url").asText() }
        assertThat(servers).noneMatch { it.endsWith("/api/v1") }
    }

    @Test
    fun `dev group exists only in the dev profile`() {
        assertThat(mockMvc.perform(get("/v3/api-docs/dev")).andReturn().response.status).isNotEqualTo(200)
    }
}
