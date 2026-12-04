package com.tamixa.api.config.openapi

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.databind.node.ObjectNode
import com.tamixa.IntegrationTestBase
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.TestPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import java.io.File

/**
 * Protects the APIs the Android app depends on. The live "android" Swagger group (Shared + Android) is compared with
 * the saved snapshot docs/api/openapi-android.json; the test fails if an endpoint, parameter or response field Android
 * relies on was removed or changed (see [OpenApiCompatibility]). Adding endpoints or optional fields is fine.
 *
 * Intentional, agreed change: re-create the snapshot with
 *   UPDATE_API_CONTRACT=true ./gradlew :backend:test -Ptamixa.backendOnly=true --tests "*AndroidApiContractTest"
 * and commit docs/api/openapi-android.json in the same pull request, so the change is visible in review.
 */
// Token revocation (Redis) is not set up in the test profile; without this the app context does not start.
@TestPropertySource(properties = ["app.jwt.revocation.enabled=false"])
@WithMockUser(username = "admin@test.com", roles = ["ADMIN"])
class AndroidApiContractTest : IntegrationTestBase() {

    @Autowired
    private lateinit var mockMvc: MockMvc

    private val json = ObjectMapper()
        .enable(SerializationFeature.INDENT_OUTPUT)
        .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)

    private val snapshot: File = File(repoRoot(), "docs/api/openapi-android.json")

    @Test
    fun `android api contract is not broken`() {
        val live = liveAndroidSpec()

        if (System.getenv("UPDATE_API_CONTRACT") == "true") {
            snapshot.parentFile.mkdirs()
            snapshot.writeText(json.writeValueAsString(sorted(live)) + "\n")
            println("Android API snapshot written: ${snapshot.absolutePath}")
            return
        }

        assertThat(snapshot)
            .describedAs("Missing ${snapshot.path}. Create it with UPDATE_API_CONTRACT=true (see class comment).")
            .exists()
        val baseline = json.readTree(snapshot)
        val problems = OpenApiCompatibility.breakingChanges(baseline, live)
        assertThat(problems)
            .describedAs(
                "These changes would break the Android app. Keep the old contract (add, don't change), or agree the " +
                    "change with the Android developer and update docs/api/openapi-android.json.",
            )
            .isEmpty()
    }

    private fun liveAndroidSpec(): JsonNode {
        val res = mockMvc.perform(get("/v3/api-docs/${OpenApiGroupsConfig.ANDROID_GROUP}")).andReturn().response
        assertThat(res.status).isEqualTo(200)
        return (json.readTree(res.getContentAsString(Charsets.UTF_8)) as ObjectNode).apply {
            remove("servers") // depends on the host the docs were requested from
        }
    }

    /** Re-reads through a Map so keys are written in a stable order (clean git diffs). */
    private fun sorted(node: JsonNode): Any = json.treeToValue(node, Any::class.java)

    private fun repoRoot(): File {
        var dir: File? = File("").absoluteFile
        while (dir != null && !File(dir, "settings.gradle.kts").exists()) dir = dir.parentFile
        return dir ?: error("Repository root (settings.gradle.kts) not found")
    }
}
