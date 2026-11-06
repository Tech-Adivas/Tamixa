package com.tamixa.game.kindora

/** One level's playable content for one age group. */
sealed interface KindoraPuzzle {
    data class Sort(val spec: SortSpec, val scene: SortScene) : KindoraPuzzle
    /** Matching uses the sort rules (each thing to its one partner) with its own two-column board. */
    data class Match(val spec: SortSpec) : KindoraPuzzle
    data class Find(val spec: FindSpec) : KindoraPuzzle
    data class Budget(val spec: BudgetSpec) : KindoraPuzzle
    data class Sequence(val spec: SequenceSpec) : KindoraPuzzle
    data class Sim(val spec: SimSpec) : KindoraPuzzle
    data class Choice(val spec: ChoiceSpec) : KindoraPuzzle
    data class Route(val spec: RouteSpec) : KindoraPuzzle
    data class Path(val spec: PathSpec) : KindoraPuzzle
    data class Place(val spec: PlaceSpec) : KindoraPuzzle
    data class Multi(val stages: List<Pair<String, KindoraPuzzle>>) : KindoraPuzzle
}

/** Which environment the sorting engine is drawn in (same engine, different scenario). */
enum class SortScene { PARK, OCEAN }

/** Picks the value for an age group. */
internal fun <T> KindoraAge.pick(toddler: T, explorer: T, inventor: T, creator: T): T = when (this) {
    KindoraAge.TODDLER -> toddler
    KindoraAge.EXPLORER -> explorer
    KindoraAge.INVENTOR -> inventor
    KindoraAge.CREATOR -> creator
}

/**
 * Level content per age group. Age changes the real configuration (how many things, choices, steps, limits);
 * and within every age the levels grow harder from Level 1 to Level 20 (more items, distractors and steps,
 * tighter limits, more reasoning).
 */
object KindoraLevels {
    fun puzzle(level: Int, age: KindoraAge): KindoraPuzzle = when (level) {
        1 -> KindoraPuzzle.Sort(cleanPark(age), SortScene.PARK)
        2 -> KindoraPuzzle.Find(KindoraContent.messyBedroom(age))
        3 -> KindoraPuzzle.Budget(KindoraContent.schoolSupplies(age))
        4 -> KindoraPuzzle.Sequence(KindoraContent.recyclingFactory(age))
        5 -> KindoraPuzzle.Sim(KindoraContent.thirstyGarden(age))
        6 -> KindoraPuzzle.Sort(KindoraContent.oceanRescue(age), SortScene.OCEAN)
        7 -> KindoraPuzzle.Choice(KindoraContent.kindnessCafe(age))
        8 -> KindoraPuzzle.Place(KindoraContent.habitatBuilder(age))
        9 -> KindoraPuzzle.Find(KindoraContent.waterSaver(age))
        10 -> KindoraPuzzle.Choice(KindoraContent.lostAndFound(age))
        11 -> KindoraPuzzle.Route(KindoraContent.safeStreet(age))
        12 -> KindoraPuzzle.Match(KindoraContent.foodRescue(age))
        13 -> KindoraPuzzle.Budget(KindoraContent.energyExplorer(age))
        14 -> KindoraPuzzle.Match(KindoraContent.weatherRescue(age))
        15 -> KindoraPuzzle.Path(KindoraContent.communityGarden(age))
        16 -> KindoraPuzzle.Choice(KindoraContent.wildlifeDetective(age))
        17 -> KindoraPuzzle.Place(KindoraContent.futureCity(age))
        18 -> KindoraPuzzle.Choice(KindoraContent.natureMystery(age))
        19 -> KindoraPuzzle.Sim(KindoraContent.planetBalance(age))
        else -> KindoraPuzzle.Multi(KindoraContent.worldOfTomorrow(age))
    }

    fun isBuilt(level: Int): Boolean = level in 1..KindoraCatalog.LEVEL_COUNT

    // ------------------------------------------------------------------------------------------- Level 1

    internal const val BLUE = 0xFF3B82F6
    internal const val YELLOW = 0xFFF59E0B
    internal const val TEAL = 0xFF14B8A6
    internal const val GREEN = 0xFF22C55E
    internal const val GREY = 0xFF64748B
    internal const val CORAL = 0xFFF87171
    internal const val PURPLE = 0xFF8B5CF6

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

/** Starts, steps and inspects any Kindora puzzle (the screens use only this). */
object KindoraGame {
    fun initial(p: KindoraPuzzle): KindoraState = when (p) {
        is KindoraPuzzle.Sort -> SortState()
        is KindoraPuzzle.Match -> SortState()
        is KindoraPuzzle.Find -> FindState()
        is KindoraPuzzle.Budget -> BudgetEngine.initial(p.spec)
        is KindoraPuzzle.Sequence -> SequenceState()
        is KindoraPuzzle.Sim -> SimEngine.initial(p.spec)
        is KindoraPuzzle.Choice -> ChoiceEngine.initial(p.spec)
        is KindoraPuzzle.Route -> RouteEngine.initial(p.spec)
        is KindoraPuzzle.Path -> PathState()
        is KindoraPuzzle.Place -> PlaceState()
        is KindoraPuzzle.Multi -> MultiState(0, initial(p.stages.first().second))
    }

    /** A saved state only resumes if it belongs to this kind of puzzle. */
    fun fits(p: KindoraPuzzle, s: KindoraState): Boolean = when (p) {
        is KindoraPuzzle.Sort, is KindoraPuzzle.Match -> s is SortState
        is KindoraPuzzle.Find -> s is FindState
        is KindoraPuzzle.Budget -> s is BudgetState
        is KindoraPuzzle.Sequence -> s is SequenceState
        is KindoraPuzzle.Sim -> s is SimState
        is KindoraPuzzle.Choice -> s is ChoiceState && p.spec.scenes.any { it.id == s.current }
        is KindoraPuzzle.Route -> s is RouteState
        is KindoraPuzzle.Path -> s is PathState
        is KindoraPuzzle.Place -> s is PlaceState
        is KindoraPuzzle.Multi -> s is MultiState && s.stage in p.stages.indices && fits(p.stages[s.stage].second, s.inner)
    }

    fun progress(p: KindoraPuzzle, s: KindoraState): Float = when (p) {
        is KindoraPuzzle.Sort -> SortEngine.progress(p.spec, s as SortState)
        is KindoraPuzzle.Match -> SortEngine.progress(p.spec, s as SortState)
        is KindoraPuzzle.Find -> FindEngine.progress(p.spec, s as FindState)
        is KindoraPuzzle.Budget -> BudgetEngine.progress(p.spec, s as BudgetState)
        is KindoraPuzzle.Sequence -> SequenceEngine.progress(p.spec, s as SequenceState)
        is KindoraPuzzle.Sim -> SimEngine.progress(p.spec, s as SimState)
        is KindoraPuzzle.Choice -> ChoiceEngine.progress(p.spec, s as ChoiceState)
        is KindoraPuzzle.Route -> RouteEngine.progress(p.spec, s as RouteState)
        is KindoraPuzzle.Path -> PathEngine.progress(p.spec, s as PathState)
        is KindoraPuzzle.Place -> PlaceEngine.progress(p.spec, s as PlaceState)
        is KindoraPuzzle.Multi -> (s as MultiState).let { m -> (m.stage + progress(p.stages[m.stage].second, m.inner)) / p.stages.size }
    }

    fun hint(p: KindoraPuzzle, s: KindoraState): Pair<KindoraState, String> = when (p) {
        is KindoraPuzzle.Sort -> SortEngine.hint(p.spec, s as SortState)
        is KindoraPuzzle.Match -> SortEngine.hint(p.spec, s as SortState)
        is KindoraPuzzle.Find -> FindEngine.hint(p.spec, s as FindState)
        is KindoraPuzzle.Budget -> BudgetEngine.hint(p.spec, s as BudgetState)
        is KindoraPuzzle.Sequence -> SequenceEngine.hint(p.spec, s as SequenceState)
        is KindoraPuzzle.Sim -> SimEngine.hint(p.spec, s as SimState)
        is KindoraPuzzle.Choice -> ChoiceEngine.hint(p.spec, s as ChoiceState)
        is KindoraPuzzle.Route -> RouteEngine.hint(p.spec, s as RouteState)
        is KindoraPuzzle.Path -> PathEngine.hint(p.spec, s as PathState)
        is KindoraPuzzle.Place -> PlaceEngine.hint(p.spec, s as PlaceState)
        is KindoraPuzzle.Multi -> (s as MultiState).let { m ->
            val (inner, text) = hint(p.stages[m.stage].second, m.inner)
            m.copy(inner = inner) to text
        }
    }

    /**
     * For a multi-stage level: wraps the result of an action in the current stage. A solved stage moves on to
     * the next one; only the last stage solves the level.
     */
    fun advanceMulti(p: KindoraPuzzle.Multi, m: MultiState, inner: KindoraState, feedback: KindoraFeedback): Pair<MultiState, KindoraFeedback> {
        if (feedback !is KindoraFeedback.Solved) return m.copy(inner = inner) to feedback
        if (m.stage >= p.stages.lastIndex) return m.copy(inner = inner) to feedback
        val next = m.stage + 1
        val earlier = MultiState(m.stage, inner, m.earlier).score
        return MultiState(next, initial(p.stages[next].second), earlier) to
            KindoraFeedback.Correct("${feedback.message} Stage ${m.stage + 1} done! Next: ${p.stages[next].first}.")
    }
}
