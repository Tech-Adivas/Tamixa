package com.tamixa.game.memory

import kotlin.math.ceil

/**
 * One picture on a card face. [glyph] is a colour emoji drawn on an illustrated tile (same approach as
 * [com.tamixa.ui.components.TamixaMascot], so no raster assets are needed). [key] is stable and unique
 * within a theme; swapping a glyph for a drawn asset later only touches the card face renderer.
 */
data class MemoryPicture(val key: String, val glyph: String)

/**
 * Picture collections per level theme. Glyphs are limited to widely supported emoji (no variation
 * selectors or ZWJ sequences) so they render the same on Android and iOS. Later themes deliberately
 * contain look-alike pictures (moon phases, dog / poodle, red / green apple) to raise the difficulty.
 */
enum class MemoryTheme(glyphs: String) {
    BabyAnimals("🐣 🐥 🐶 🐱 🐰 🐻 🐼 🐨 🐷"),
    Fruits("🍎 🍌 🍇 🍓 🍊 🍉 🍍 🍒 🥝 🍑 🍐"),
    ColorfulToys("🧸 🎈 🎲 🧩 ⚽ 🏀 🎨 🎯 🛴 🎁 🚂 🎠 🏐"),
    FarmAnimals("🐄 🐖 🐑 🐐 🐓 🐎 🦆 🐕 🐈 🐇 🦃 🐂"),
    SeaAnimals("🐠 🐟 🐡 🐬 🐳 🐙 🦀 🦞 🦐 🦑 🐢 🦈 🐚"),
    Vehicles("🚗 🚕 🚌 🚓 🚑 🚒 🚜 🚲 🚀 🚂 🚁 🚤 🚢 🛵 🚛 🚚"),
    Nature("🌳 🌲 🌴 🌵 🌻 🌷 🌹 🍄 🍁 🍀 🌈 🌸 🌼 🌾"),
    ShapesAndColors("🔴 🔵 🔶 🔷 🔺 🔻 ⭐ 💛 💚 💙 💜 🧡 ⚫ ⚪"),
    Space("🚀 🌍 🌙 ⭐ 🛸 👽 🌟 🌕 🌑 🔭 🌠 🌌 🌞 🌛 🌎"),
    Dinosaurs("🦕 🦖 🥚 🐣 🌋 🦴 🐊 🦎 🐢 🌿 🌴 🐉 🐲 🍃"),
    Insects("🐝 🐞 🦋 🐛 🐜 🦗 🦟 🐌 🦂 🍯 🌼 🌺 🍂 🍃 🌸"),
    MusicalInstruments("🎹 🎸 🎺 🎻 🥁 🎷 🎤 🎧 🎵 🎶 🔔 📯 🎼 📻"),
    Food("🍕 🍔 🍟 🌭 🍩 🍪 🎂 🍰 🧁 🍦 🍿 🥞 🥨 🍞 🧀 🥕 🌽 🍫 🍭"),
    UnderwaterWorld("🐠 🐟 🐡 🐬 🐳 🐋 🐙 🦀 🦞 🦐 🦑 🐢 🦈 🐚 🌊 ⚓ 🧜"),
    MagicalCreatures("🦄 🐉 🐲 🧚 🧞 🧜 🧙 🧝 👻 🔮 🌈 ✨ 👑 🏰 💎 🌟 🎃 🍄 🧿"),
    MixedAnimals("🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🐔 🐧 🦉 🦒 🦓 🐘 🦛 🦘 🦔"),
    MixedObjects("⏰ 📚 🎒 👟 🧢 👓 🔑 🔦 💡 🧲 📷 ⌚ 🎁 🧦 🧤 🛁 🧽 🧺 🔨 🧹 📦 🔔"),
    AdvancedMixed("🐶 🐕 🐱 🐈 🐭 🐁 🐰 🐇 🐮 🐄 🐷 🐖 🐵 🐒 🐔 🐓 🐸 🐢 🦎 🐊 🍎 🍏 🍊 🍋"),
    UltimateChallenge("🍎 🍏 🍅 🍒 🍓 🌕 🌖 🌗 🌘 🌑 🌒 🌓 🌔 🔴 🔶 🔷 🐶 🐕 🐩 🐱 🐈 ⭐ 🌟 💫 ✨"),
    ;

    val pictures: List<MemoryPicture> = glyphs.split(' ').filter { it.isNotBlank() }
        .mapIndexed { i, g -> MemoryPicture(key = "${name.lowercase()}-$i", glyph = g) }

    /** Picture shown on the level tile. */
    val icon: MemoryPicture get() = pictures.first()
}

/**
 * Star thresholds relative to the minimum possible moves (one move per pair).
 * 3 stars: moves ≤ pairs + ceil(pairs × [threeStarFactor]); 2 stars: ≤ pairs + ceil(pairs × [twoStarFactor]);
 * otherwise 1 star. Finishing a level always earns at least one star.
 */
data class MemoryStarRule(val threeStarFactor: Double, val twoStarFactor: Double) {
    fun threeStarMaxMoves(pairs: Int): Int = pairs + ceil(pairs * threeStarFactor).toInt()
    fun twoStarMaxMoves(pairs: Int): Int = pairs + ceil(pairs * twoStarFactor).toInt()

    fun stars(pairs: Int, moves: Int): Int = when {
        moves <= threeStarMaxMoves(pairs) -> 3
        moves <= twoStarMaxMoves(pairs) -> 2
        else -> 1
    }
}

/** Difficulty groups (colour on the level grid and star leniency). */
enum class MemoryStage(val levels: IntRange, val starRule: MemoryStarRule) {
    /** Very young players: generous thresholds. */
    Starter(1..3, MemoryStarRule(threeStarFactor = 1.0, twoStarFactor = 2.5)),
    Explorer(4..9, MemoryStarRule(threeStarFactor = 0.4, twoStarFactor = 1.2)),
    Champion(10..15, MemoryStarRule(threeStarFactor = 0.5, twoStarFactor = 1.4)),
    /** Big boards with short previews: a little more room again. */
    Master(16..20, MemoryStarRule(threeStarFactor = 0.6, twoStarFactor = 1.6)),
    ;

    companion object {
        fun of(level: Int): MemoryStage = entries.firstOrNull { level in it.levels } ?: Master
    }
}

/** One level. [rows] × [columns] is the logical board; the screen may reflow it to fit (see [MemoryBoardLayout]). */
data class MemoryLevel(
    val number: Int,
    val pairs: Int,
    val rows: Int,
    val columns: Int,
    val theme: MemoryTheme,
    val previewMs: Long,
) {
    val cardCount: Int get() = pairs * 2
    val stage: MemoryStage get() = MemoryStage.of(number)
    val starRule: MemoryStarRule get() = stage.starRule
}

/** The 20 levels, in order. */
object MemoryLevels {
    /** Preview time by level band: 5 s for the youngest down to 1.5 s for the last two levels. */
    fun previewMsFor(level: Int): Long = when (level) {
        in 1..3 -> 5_000L
        in 4..6 -> 4_000L
        in 7..9 -> 3_500L
        in 10..12 -> 3_000L
        in 13..15 -> 2_500L
        in 16..18 -> 2_000L
        else -> 1_500L
    }

    private fun lv(n: Int, pairs: Int, rows: Int, cols: Int, theme: MemoryTheme) =
        MemoryLevel(n, pairs, rows, cols, theme, previewMsFor(n))

    val all: List<MemoryLevel> = listOf(
        lv(1, 2, 2, 2, MemoryTheme.BabyAnimals),
        lv(2, 3, 2, 3, MemoryTheme.BabyAnimals),
        lv(3, 4, 2, 4, MemoryTheme.Fruits),
        lv(4, 5, 2, 5, MemoryTheme.ColorfulToys),
        lv(5, 6, 3, 4, MemoryTheme.FarmAnimals),
        lv(6, 7, 2, 7, MemoryTheme.SeaAnimals),
        lv(7, 8, 4, 4, MemoryTheme.Vehicles),
        lv(8, 9, 3, 6, MemoryTheme.Nature),
        lv(9, 10, 4, 5, MemoryTheme.ShapesAndColors),
        lv(10, 11, 2, 11, MemoryTheme.Space),
        lv(11, 12, 4, 6, MemoryTheme.Dinosaurs),
        lv(12, 13, 2, 13, MemoryTheme.Insects),
        lv(13, 14, 4, 7, MemoryTheme.MusicalInstruments),
        lv(14, 15, 5, 6, MemoryTheme.Food),
        lv(15, 16, 4, 8, MemoryTheme.UnderwaterWorld),
        lv(16, 17, 2, 17, MemoryTheme.MagicalCreatures),
        lv(17, 18, 6, 6, MemoryTheme.MixedAnimals),
        lv(18, 19, 2, 19, MemoryTheme.MixedObjects),
        lv(19, 20, 5, 8, MemoryTheme.AdvancedMixed),
        lv(20, 22, 4, 11, MemoryTheme.UltimateChallenge),
    )

    val count: Int get() = all.size

    fun byNumber(n: Int): MemoryLevel? = all.getOrNull(n - 1)
}
