package com.tamixa.api.config.openapi

import com.fasterxml.jackson.databind.JsonNode

/**
 * Finds changes in an OpenAPI document that would break an existing app (a "contract break").
 *
 * Breaking: an endpoint removed; a path/query parameter removed; a new required parameter or request field; a request
 * body newly required; a response field removed or its type changed; a response status (2xx) removed.
 * Not breaking (allowed): new endpoints, new optional parameters/fields, new response fields, docs/tags changes.
 */
object OpenApiCompatibility {

    private val METHODS = listOf("get", "post", "put", "patch", "delete")

    fun breakingChanges(baseline: JsonNode, current: JsonNode): List<String> {
        val problems = mutableListOf<String>()
        val basePaths = baseline.path("paths")
        val curPaths = current.path("paths")
        basePaths.fieldNames().forEach { path ->
            METHODS.forEach { method ->
                val baseOp = basePaths.path(path).path(method)
                if (baseOp.isMissingNode) return@forEach
                val where = "${method.uppercase()} $path"
                val curOp = curPaths.path(path).path(method)
                if (curOp.isMissingNode) {
                    problems += "$where: endpoint removed"
                    return@forEach
                }
                compareParameters(where, baseOp, curOp, problems)
                compareRequestBody(where, baseline, baseOp, current, curOp, problems)
                compareResponses(where, baseline, baseOp, current, curOp, problems)
            }
        }
        return problems
    }

    private fun compareParameters(where: String, baseOp: JsonNode, curOp: JsonNode, problems: MutableList<String>) {
        fun params(op: JsonNode) = op.path("parameters").associateBy { "${it.path("in").asText()}:${it.path("name").asText()}" }
        val base = params(baseOp)
        val cur = params(curOp)
        base.keys.filter { it !in cur }.forEach { problems += "$where: parameter '$it' removed" }
        cur.filter { (k, p) -> p.path("required").asBoolean(false) && (base[k]?.path("required")?.asBoolean(false) != true) }
            .keys.forEach { problems += "$where: parameter '$it' is now required" }
    }

    private fun compareRequestBody(
        where: String, baseline: JsonNode, baseOp: JsonNode, current: JsonNode, curOp: JsonNode, problems: MutableList<String>,
    ) {
        val baseBody = baseOp.path("requestBody")
        val curBody = curOp.path("requestBody")
        if (curBody.path("required").asBoolean(false) && !baseBody.path("required").asBoolean(false)) {
            problems += "$where: request body is now required"
        }
        if (baseBody.isMissingNode || curBody.isMissingNode) return
        baseBody.path("content").fieldNames().forEach { mediaType ->
            val curSchemaNode = curBody.path("content").path(mediaType).path("schema")
            if (curSchemaNode.isMissingNode) {
                problems += "$where: request content type '$mediaType' no longer accepted"
                return@forEach
            }
            val baseSchema = resolve(baseline, baseBody.path("content").path(mediaType).path("schema"))
            val curSchema = resolve(current, curSchemaNode)
            val baseRequired = baseSchema.path("required").map { it.asText() }.toSet()
            curSchema.path("required").map { it.asText() }.filter { it !in baseRequired }
                .forEach { problems += "$where: request field '$it' is now required" }
        }
    }

    private fun compareResponses(
        where: String, baseline: JsonNode, baseOp: JsonNode, current: JsonNode, curOp: JsonNode, problems: MutableList<String>,
    ) {
        baseOp.path("responses").fieldNames().forEach { code ->
            if (!code.startsWith("2")) return@forEach
            val curResp = curOp.path("responses").path(code)
            if (curResp.isMissingNode) {
                problems += "$where: response $code removed"
                return@forEach
            }
            baseOp.path("responses").path(code).path("content").fields().forEach { (mediaType, media) ->
                val curSchema = curResp.path("content").path(mediaType).path("schema")
                if (curSchema.isMissingNode) {
                    problems += "$where: response $code '$mediaType' removed"
                    return@forEach
                }
                compareSchema("$where -> $code", baseline, media.path("schema"), current, curSchema, "", problems, mutableSetOf())
            }
        }
    }

    /** Every field the old response had must still be there with the same type (checked recursively). */
    private fun compareSchema(
        where: String, baseline: JsonNode, baseRaw: JsonNode, current: JsonNode, curRaw: JsonNode,
        field: String, problems: MutableList<String>, seen: MutableSet<String>,
    ) {
        val refKey = baseRaw.path("\$ref").asText("") + "|" + curRaw.path("\$ref").asText("")
        if (refKey != "|" && !seen.add(refKey)) return // recursive types: compare once
        val base = resolve(baseline, baseRaw)
        val cur = resolve(current, curRaw)
        val label = field.ifEmpty { "(body)" }
        val baseType = base.path("type").asText("")
        val curType = cur.path("type").asText("")
        if (baseType.isNotEmpty() && curType.isNotEmpty() && baseType != curType) {
            problems += "$where: field '$label' type changed $baseType -> $curType"
            return
        }
        if (baseType == "array") {
            compareSchema(where, baseline, base.path("items"), current, cur.path("items"), "$field[]", problems, seen)
            return
        }
        base.path("properties").fields().forEach { (name, prop) ->
            val path = if (field.isEmpty()) name else "$field.$name"
            val curProp = cur.path("properties").path(name)
            if (curProp.isMissingNode) {
                problems += "$where: response field '$path' removed"
            } else {
                compareSchema(where, baseline, prop, current, curProp, path, problems, seen)
            }
        }
    }

    /** Follows a "#/components/schemas/X" reference. */
    private fun resolve(doc: JsonNode, schema: JsonNode): JsonNode {
        val ref = schema.path("\$ref").asText("")
        if (!ref.startsWith("#/components/schemas/")) return schema
        return doc.path("components").path("schemas").path(ref.removePrefix("#/components/schemas/"))
    }
}
