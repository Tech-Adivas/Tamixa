package com.tamixa.api.config.openapi

import com.fasterxml.jackson.databind.ObjectMapper
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Proves the contract checker catches each kind of breaking change and allows additive ones. */
class OpenApiCompatibilityTest {

    private val json = ObjectMapper()

    private val baseline = json.readTree(
        """
        {"paths":{"/api/v1/stories/{id}":{"get":{
            "parameters":[{"in":"path","name":"id","required":true},{"in":"query","name":"language","required":false}],
            "responses":{"200":{"content":{"application/json":{"schema":{"${'$'}ref":"#/components/schemas/Story"}}}}}}},
          "/api/v1/stories/generate":{"post":{
            "requestBody":{"required":true,"content":{"application/json":{"schema":{"${'$'}ref":"#/components/schemas/GenerateRequest"}}}},
            "responses":{"200":{"content":{"application/json":{"schema":{"${'$'}ref":"#/components/schemas/Story"}}}}}}}},
         "components":{"schemas":{
            "Story":{"type":"object","properties":{"id":{"type":"integer"},"title":{"type":"string"},
                     "pages":{"type":"array","items":{"${'$'}ref":"#/components/schemas/Page"}}}},
            "Page":{"type":"object","properties":{"text":{"type":"string"}}},
            "GenerateRequest":{"type":"object","required":["theme"],"properties":{"theme":{"type":"string"},"age":{"type":"integer"}}}}}}
        """,
    )

    private fun changed(edit: String.() -> String) = json.readTree(json.writeValueAsString(baseline).edit())

    @Test
    fun `identical document has no breaking changes`() {
        assertThat(OpenApiCompatibility.breakingChanges(baseline, baseline)).isEmpty()
    }

    @Test
    fun `additive changes are allowed`() {
        val current = changed {
            replace("\"title\":{\"type\":\"string\"}", "\"title\":{\"type\":\"string\"},\"subtitle\":{\"type\":\"string\"}")
                .replace("\"/api/v1/stories/generate\"", "\"/api/v1/stories/new-endpoint\":{\"get\":{}},\"/api/v1/stories/generate\"")
        }
        assertThat(OpenApiCompatibility.breakingChanges(baseline, current)).isEmpty()
    }

    @Test
    fun `removed endpoint is breaking`() {
        val current = changed { replace("\"/api/v1/stories/{id}\"", "\"/api/v1/stories/{storyId}/detail\"") }
        assertThat(OpenApiCompatibility.breakingChanges(baseline, current)).anyMatch { "endpoint removed" in it }
    }

    @Test
    fun `removed or retyped response field is breaking, also inside arrays`() {
        val removed = changed { replace("\"title\":{\"type\":\"string\"},", "") }
        assertThat(OpenApiCompatibility.breakingChanges(baseline, removed)).anyMatch { "'title' removed" in it }

        val retyped = changed { replace("\"id\":{\"type\":\"integer\"}", "\"id\":{\"type\":\"string\"}") }
        assertThat(OpenApiCompatibility.breakingChanges(baseline, retyped)).anyMatch { "'id' type changed" in it }

        val nested = changed { replace("\"text\":{\"type\":\"string\"}", "\"body\":{\"type\":\"string\"}") }
        assertThat(OpenApiCompatibility.breakingChanges(baseline, nested)).anyMatch { "'pages[].text' removed" in it }
    }

    @Test
    fun `new required request field or parameter is breaking`() {
        val field = changed { replace("\"required\":[\"theme\"]", "\"required\":[\"theme\",\"age\"]") }
        assertThat(OpenApiCompatibility.breakingChanges(baseline, field)).anyMatch { "'age' is now required" in it }

        val param = changed { replace("\"name\":\"language\",\"required\":false", "\"name\":\"language\",\"required\":true") }
        assertThat(OpenApiCompatibility.breakingChanges(baseline, param)).anyMatch { "'query:language' is now required" in it }

        val removedParam = changed { replace(",{\"in\":\"query\",\"name\":\"language\",\"required\":false}", "") }
        assertThat(OpenApiCompatibility.breakingChanges(baseline, removedParam)).anyMatch { "'query:language' removed" in it }
    }
}
