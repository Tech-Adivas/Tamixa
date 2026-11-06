package com.tamixa.game.kindora

/** One level's playable content for one age group. */
sealed interface KindoraPuzzle {
    data class Sort(val spec: SortSpec, val scene: SortScene) : KindoraPuzzle

    /** The level's gameplay is not built yet (shown honestly as "coming soon", never as playable). */
    data object NotBuilt : KindoraPuzzle
}

/** Which environment the sorting engine is drawn in (same engine, different scenario). */
enum class SortScene { PARK, OCEAN }

/**
 * Level content per age group. Age changes the real configuration: number of items and bins, how alike the
 * choices are, and how much reasoning the explanations ask for.
 */
object KindoraLevels {
    fun puzzle(level: Int, age: KindoraAge): KindoraPuzzle = when (level) {
        1 -> KindoraPuzzle.Sort(cleanPark(age), SortScene.PARK)
        else -> KindoraPuzzle.NotBuilt
    }

    fun isBuilt(level: Int): Boolean = puzzle(level, KindoraAge.EXPLORER) !is KindoraPuzzle.NotBuilt

    // ------------------------------------------------------------------------------------------- Level 1

    private const val BLUE = 0xFF3B82F6
    private const val YELLOW = 0xFFF59E0B
    private const val TEAL = 0xFF14B8A6
    private const val GREEN = 0xFF22C55E
    private const val GREY = 0xFF64748B
    private const val CORAL = 0xFFF87171

    private fun bottle(target: String) = SortToken("bottle", "Plastic bottle", "🧴", target,
        "A plastic bottle is made of plastic, so it goes with the plastics to be recycled.")
    private fun newspaper(target: String) = SortToken("newspaper", "Newspaper", "📰", target,
        "Newspaper is paper. Paper is made from trees and can be recycled into new paper.")
    private val banana = SortToken("banana", "Banana peel", "🍌", "compost",
        "A banana peel is food waste. Food scraps rot and turn into rich soil in the compost.")
    private val apple = SortToken("apple", "Apple core", "🍎", "compost",
        "An apple core is food waste — it belongs in the compost, where it becomes soil.")

    fun cleanPark(age: KindoraAge): SortSpec = when (age) {
        KindoraAge.TODDLER -> SortSpec(
            tokens = listOf(bottle("recycle"), newspaper("recycle"), banana),
            bins = listOf(
                SortBin("recycle", "Recycling", "♻️", BLUE),
                SortBin("compost", "Compost", "🌱", GREEN),
            ),
            hints = listOf(
                "Is it food? Food goes in the green compost bin. Everything else goes in the blue recycling bin.",
            ),
        )
        KindoraAge.EXPLORER -> SortSpec(
            tokens = listOf(
                bottle("plastic"),
                newspaper("paper"),
                banana,
                SortToken("box", "Cardboard box", "📦", "paper", "Cardboard is a thick kind of paper, so it is recycled with paper."),
                SortToken("yogurt", "Yogurt pot", "🥛", "plastic", "A rinsed yogurt pot is plastic, so it goes with the plastics."),
                apple,
            ),
            bins = listOf(
                SortBin("plastic", "Plastic", "🧴", BLUE),
                SortBin("paper", "Paper", "📄", YELLOW),
                SortBin("compost", "Food scraps", "🌱", GREEN),
            ),
            hints = listOf(
                "Ask yourself: what is it made of — plastic, paper, or is it food?",
                "Cardboard is a kind of paper. Food scraps can turn back into soil.",
            ),
        )
        KindoraAge.INVENTOR -> SortSpec(
            tokens = listOf(
                bottle("plasticmetal"),
                SortToken("can", "Juice can", "🥫", "plasticmetal", "A can is made of metal. Metal and plastic share a bin here and are separated later at the factory."),
                newspaper("paper"),
                SortToken("cereal", "Cereal box", "📦", "paper", "A cereal box is thin cardboard — that is paper, so it goes with paper and card."),
                SortToken("jar", "Glass jar", "🫙", "glass", "Glass is recycled separately: it can be melted and made into new jars again and again."),
                banana,
                apple,
                SortToken("eggs", "Egg shells", "🥚", "compost", "Egg shells come from food and break down in compost, adding minerals to the soil."),
            ),
            bins = listOf(
                SortBin("plasticmetal", "Plastic & metal", "🥫", BLUE),
                SortBin("paper", "Paper & card", "📄", YELLOW),
                SortBin("glass", "Glass", "🫙", TEAL),
                SortBin("compost", "Compost", "🌱", GREEN),
            ),
            hints = listOf(
                "Sort by material: plastic or metal, paper or card, glass, or food.",
                "Things that once were food can rot into soil. Glass has its own bin because it melts into new glass.",
            ),
        )
        KindoraAge.CREATOR -> SortSpec(
            tokens = listOf(
                bottle("plasticmetal"),
                SortToken("can", "Juice can", "🥫", "plasticmetal", "Cans are metal; metal is collected with plastic here and separated with magnets and sorters at the factory."),
                newspaper("paper"),
                SortToken("cereal", "Cereal box", "📦", "paper", "A clean cereal box is cardboard, which is recycled with paper."),
                SortToken("jar", "Glass jar", "🫙", "glass", "Glass is collected on its own so it doesn't break into the paper and spoil it."),
                banana,
                SortToken("eggs", "Egg shells", "🥚", "compost", "Egg shells are food waste; they break down in compost."),
                SortToken("crisps", "Crisp packet", "🍿", "rubbish", "Most crisp packets are made of mixed plastic and foil layers that can't be recycled at home, so they go in the rubbish bin."),
                SortToken("battery", "Old battery", "🔋", "special", "Batteries must never go in a normal bin — they can leak chemicals or start fires. They go to a special battery drop-off."),
                SortToken("toy", "Broken plastic toy", "🧸", "rubbish", "A toy made of mixed materials can't be recycled in the home bins, so it goes in the rubbish bin."),
            ),
            bins = listOf(
                SortBin("plasticmetal", "Plastic & metal", "🥫", BLUE),
                SortBin("paper", "Paper & card", "📄", YELLOW),
                SortBin("glass", "Glass", "🫙", TEAL),
                SortBin("compost", "Compost", "🌱", GREEN),
                SortBin("rubbish", "Rubbish", "🗑️", GREY),
                SortBin("special", "Battery drop-off", "⚠️", CORAL),
            ),
            hints = listOf(
                "First ask: can it be recycled at all? Things made of mixed layers usually can't.",
                "Anything that could be dangerous, like batteries, needs a special drop-off — never a normal bin.",
                "For the rest, sort by material: plastic or metal, paper, glass, or food.",
            ),
        )
    }
}
