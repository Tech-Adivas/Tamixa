package com.tamixa.application.storylibrary

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper

/**
 * Publish check for the activities (games) of an interactive story graph. Mirrors the app's activity registry
 * (mobile `ui/edu/activity`) and Admin's `activity-registry.ts`, so a published story never contains an activity the
 * app would skip. Story-agnostic: it only looks at each activity's `type` and settings.
 */
object InteractiveActivityValidator {

    /** Activity types the app can play. */
    val KNOWN_TYPES = setOf(
        "fill_form", "hidden_object", "drag_and_drop", "path_building", "maze", "color_matching", "shape_matching",
        "jigsaw_puzzle", "memory_game", "object_matching", "counting", "logic_puzzle", "choice",
        "catalogue_search", "floor_plan", "calendar_date",
    )
    private val BOARD_TYPES = setOf("drag_and_drop", "path_building", "shape_matching", "logic_puzzle", "object_matching")
    private val mapper = ObjectMapper()
    private val HEX = Regex("^#?([0-9a-fA-F]{6}|[0-9a-fA-F]{8})$")

    /** Problems of every activity in [graphJson] ("sceneId: problem"); empty when all can be played. */
    fun problems(graphJson: String?): List<String> {
        if (graphJson.isNullOrBlank()) return emptyList()
        val segments = runCatching { mapper.readTree(graphJson) }.getOrNull()?.path("segments") ?: return emptyList()
        if (!segments.isObject) return emptyList()
        val out = mutableListOf<String>()
        segments.fields().forEach { (sceneId, scene) ->
            val activityId = scene.path("activitySegmentId").asText("").trim()
            if (activityId.isEmpty() || scene.path("kind").asText("").isNotBlank()) return@forEach
            val seg = segments.get(activityId)
            if (seg == null) { out += "$sceneId: its activity segment $activityId is missing"; return@forEach }
            if (seg.path("text").asText("").isBlank()) out += "$sceneId: Tamixa's introduction of the activity is empty"
            val activity = seg.path("activity")
            val type = activity.path("type").asText("fill_form").ifBlank { "fill_form" }
            if (type !in KNOWN_TYPES) { out += "$sceneId: unknown activity type \"$type\""; return@forEach }
            activityProblems(type, activity).forEach { out += "$sceneId ($type): $it" }
        }
        return out
    }

    private fun activityProblems(type: String, a: JsonNode): List<String> {
        val c = a.path("config")
        val image = a.path("imageUrl").asText("").trim()
        return when (type) {
            "fill_form" -> {
                val cards = a.path("cards").map { it.path("id").asText("") }.toSet()
                val fields = a.path("fields")
                buildList {
                    if (fields.size() == 0) add("the form has no boxes")
                    fields.forEach { f ->
                        if (f.path("label").asText("").isBlank()) add("a form box has no label")
                        if (f.path("answer").asText("") !in cards) add("form box ${f.path("id").asText("?")} has no right card")
                    }
                }
            }
            in BOARD_TYPES -> {
                val pieces = c.path("pieces").map { it.path("id").asText("") }
                val ids = pieces.toSet()
                val slots = c.path("slots").toList()
                val open = slots.filter { it.path("given").asText("").isBlank() }
                buildList {
                    if (pieces.isEmpty()) add("no pieces")
                    if (open.isEmpty()) add("no empty places to fill")
                    if (ids.size != pieces.size) add("two pieces share an id")
                    slots.forEach { s ->
                        val given = s.path("given").asText("")
                        if (given.isNotBlank() && given !in ids) add("place ${s.path("id").asText("?")}: given piece doesn't exist")
                        if (given.isBlank() && s.path("accepts").none { it.asText("") in ids }) add("place ${s.path("id").asText("?")}: no right piece")
                    }
                    if (!c.path("reusablePieces").asBoolean(false) && open.size > pieces.size) add("more places than pieces")
                }
            }
            "hidden_object" -> buildList {
                val targets = c.path("targets")
                if (targets.size() == 0) add("no hidden targets")
                val scene = c.path("scene")
                if (scene.isObject) {
                    // Searched inside a story environment: every target is one of the scene's props.
                    if (scene.path("layers").size() == 0) add("the scene has no painted layers")
                    val props = scene.path("props").map { it.path("id").asText("") }.toSet()
                    targets.forEach { t ->
                        val id = t.path("id").asText("")
                        if (id !in props) add("target ${id.ifBlank { "?" }} has no prop with that id in the scene")
                    }
                    return@buildList
                }
                if (image.isEmpty()) add("needs the picture to search")
                targets.forEach { t ->
                    val x = t.path("x").asDouble(-1.0); val y = t.path("y").asDouble(-1.0); val r = t.path("r").asDouble(0.08)
                    if (x !in 0.0..1.0 || y !in 0.0..1.0 || r !in 0.01..0.5) add("target ${t.path("id").asText("?")} is outside the picture")
                }
            }
            "maze" -> mazeProblems(c.path("rows").map { it.asText("") })
            "color_matching" -> buildList {
                val target = c.path("targetColor").asText("")
                val palette = c.path("palette").map { it.asText("").uppercase().removePrefix("#") }
                if (!HEX.matches(target)) add("the right colour is not a colour")
                if (palette.count { HEX.matches(it) } < 2) add("the palette needs at least 2 colours")
                if (HEX.matches(target) && target.uppercase().removePrefix("#") !in palette) add("the palette doesn't contain the right colour")
                if (c.path("items").size() == 0) add("nothing to colour")
            }
            "jigsaw_puzzle" -> buildList {
                if (image.isEmpty()) add("needs the picture to cut into tiles")
                val rows = c.path("rows").asInt(3); val cols = c.path("cols").asInt(3)
                if (rows !in 2..5 || cols !in 2..5) add("rows and columns must be 2 to 5")
            }
            "memory_game" -> buildList {
                val pairs = c.path("pairs").toList()
                if (pairs.size !in 2..8) add("use 2 to 8 pairs")
                if (pairs.map { it.path("id").asText("") }.toSet().size != pairs.size) add("two pairs share an id")
            }
            "choice" -> buildList {
                val options = c.path("options").toList()
                if (options.size < 2) add("needs at least 2 answers")
                if (options.none { it.path("correct").asBoolean(false) }) add("no answer is marked right")
            }
            "catalogue_search" -> buildList {
                val records = c.path("records").toList()
                if (records.size < 2) add("needs at least 2 catalogue records")
                if (records.none { it.path("correct").asBoolean(false) }) add("no book is marked right")
                if (records.any { it.path("title").asText("").isBlank() }) add("a catalogue record has no title")
            }
            "floor_plan" -> buildList {
                val zones = c.path("zones").toList()
                if (zones.size < 2) add("needs at least 2 areas")
                if (zones.none { it.path("id").asText("") == c.path("answerId").asText("") }) add("the right area is not one of the areas")
                if (zones.any { z ->
                        z.path("w").asDouble(0.0) <= 0 || z.path("h").asDouble(0.0) <= 0 ||
                            z.path("x").asDouble(-1.0) !in 0.0..1.0 || z.path("y").asDouble(-1.0) !in 0.0..1.0
                    }
                ) add("an area is outside the plan")
            }
            "calendar_date" -> buildList {
                val year = c.path("year").asInt(0)
                val month = c.path("month").asInt(0)
                val day = c.path("answerDay").asInt(0)
                if (year !in 1900..2100 || month !in 1..12) add("year/month are not a real month")
                else if (day !in 1..java.time.YearMonth.of(year, month).lengthOfMonth()) add("the right day is not in the month")
            }
            "counting" -> buildList {
                val count = c.path("count").asInt(0)
                if (count !in 1..20) add("count must be 1 to 20")
                if (c.path("emoji").asText("").isBlank()) add("needs an emoji to count")
                val options = c.path("options").map { it.asInt() }
                if (options.isNotEmpty() && count !in options) add("the numbers to choose from don't include the answer")
            }
            else -> emptyList()
        }
    }

    /** Rectangle, one S and one G, only # . S G, and the goal reachable from the start. */
    fun mazeProblems(rows: List<String>): List<String> {
        val out = mutableListOf<String>()
        if (rows.size < 3 || rows.first().length < 3 || rows.any { it.length != rows.first().length }) out += "maze rows must form a rectangle of at least 3×3"
        val all = rows.joinToString("")
        if (all.count { it == 'S' } != 1) out += "maze needs exactly one start S"
        if (all.count { it == 'G' } != 1) out += "maze needs exactly one goal G"
        if (all.any { it !in "#.SG" }) out += "maze may only use # . S G"
        if (out.isNotEmpty()) return out
        fun find(ch: Char) = rows.withIndex().first { ch in it.value }.let { it.index to it.value.indexOf(ch) }
        val goal = find('G')
        val seen = hashSetOf(find('S'))
        val queue = ArrayDeque(seen)
        while (queue.isNotEmpty()) {
            val (r, col) = queue.removeFirst()
            if (r to col == goal) return out
            for ((dr, dc) in listOf(0 to 1, 1 to 0, 0 to -1, -1 to 0)) {
                val n = (r + dr) to (col + dc)
                if (rows.getOrNull(n.first)?.getOrNull(n.second)?.let { it != '#' } == true && seen.add(n)) queue.addLast(n)
            }
        }
        return listOf("the maze goal can't be reached from the start")
    }
}
