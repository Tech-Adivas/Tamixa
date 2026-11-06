package com.tamixa.game.kindora

/**
 * Kindora: Bot's Better World — the fixed campaign: five worlds of four levels (20 levels, 60 stars max).
 * Every level keeps its original name and educational story; gameplay content per age lives in [KindoraLevels].
 */

/** The 14 gameplay mechanics of the shared engine; each level uses one as its primary mechanic. */
enum class KindoraMechanic(val label: String) {
    SORTING("Sorting"),
    EXPLORATION("Interactive exploration"),
    RESOURCE_MANAGEMENT("Resource management"),
    SEQUENCE_ORDERING("Sequence ordering"),
    SIMULATION("Environmental simulation"),
    DRAG_AND_DROP("Drag and drop"),
    BRANCHING_CHOICES("Branching choices"),
    HABITAT_CONSTRUCTION("Habitat construction"),
    TAP_TO_SELECT("Tap to select"),
    DEDUCTION("Deduction"),
    ROUTE_PLANNING("Route planning"),
    MATCHING("Matching"),
    PATH_BUILDING("Path building"),
    MULTI_STEP("Multi-step puzzle"),
}

/** Age groups; each changes the actual puzzle configuration (see [KindoraLevels]). */
enum class KindoraAge(val key: String, val label: String, val modeName: String) {
    TODDLER("1-3", "Ages 1–3", "Discovery Mode"),
    EXPLORER("4-7", "Ages 4–7", "Little Explorer"),
    INVENTOR("8-11", "Ages 8–11", "Young Inventor"),
    CREATOR("12-15", "Ages 12–15", "World Creator");

    companion object {
        fun fromKey(key: String?): KindoraAge? = entries.firstOrNull { it.key == key }
    }
}

data class KindoraWorld(
    val number: Int,
    val title: String,
    val intro: String,
    val emoji: String,
    /** Cosmetic Pip earns when the world is completed. */
    val cosmeticName: String,
    val summary: String,
)

data class KindoraLevel(
    val number: Int,
    val title: String,
    val emoji: String,
    val mechanic: KindoraMechanic,
    val story: String,
    val pipLine: String,
    val objective: String,
    val challenge: String,
    val takeaway: String,
    val startLabel: String = "LET'S HELP!",
) {
    val world: Int get() = (number - 1) / KindoraCatalog.LEVELS_PER_WORLD + 1
    val indexInWorld: Int get() = (number - 1) % KindoraCatalog.LEVELS_PER_WORLD
}

object KindoraCatalog {
    const val WORLD_COUNT = 5
    const val LEVELS_PER_WORLD = 4
    const val LEVEL_COUNT = WORLD_COUNT * LEVELS_PER_WORLD
    const val MAX_STARS_PER_LEVEL = 3
    const val MAX_STARS = LEVEL_COUNT * MAX_STARS_PER_LEVEL

    val worlds: List<KindoraWorld> = listOf(
        KindoraWorld(
            1, "Everyday Helpers",
            "Parks, bedrooms and classrooms: small helpful habits start right at home.", "🏡",
            "Helper Cap", "You learned that sorting waste, tidying up and reusing things make every day better.",
        ),
        KindoraWorld(
            2, "Nature Protectors",
            "Gardens, oceans and wild places need friends who understand them.", "🌊",
            "Leaf Scarf", "You learned how plants, sea life and animals depend on the care we give them.",
        ),
        KindoraWorld(
            3, "Responsible Living",
            "Homes, streets and kitchens: smart choices keep people safe and save resources.", "🏘️",
            "Safety Badge", "You learned to save water, return what is lost, stay safe on the road and waste less food.",
        ),
        KindoraWorld(
            4, "Smart Communities",
            "Weather stations, shared gardens and clever energy help whole neighbourhoods.", "🌦️",
            "Explorer Goggles", "You learned how communities save energy, prepare for weather, grow food and protect wildlife together.",
        ),
        KindoraWorld(
            5, "Future World Creators",
            "Design the cities and choices that keep our planet in balance tomorrow.", "🚀",
            "Star Cape", "You learned to plan cities, solve nature mysteries and balance people's needs with the planet's.",
        ),
    )

    val levels: List<KindoraLevel> = listOf(
        // ---------------------------------------------------------------- World 1 — Everyday Helpers
        KindoraLevel(
            1, "Pip's First Clean Park", "🌳", KindoraMechanic.SORTING,
            story = "Pip arrives at a beautiful park but discovers plastic bottles, paper and food waste scattered around.",
            pipLine = "Can you help me make our park beautiful again?",
            objective = "Sort the waste into the correct recycling bins.",
            challenge = "Drag each piece of litter into the bin where it belongs.",
            takeaway = "Sorting waste lets it be recycled or composted instead of piling up as rubbish.",
        ),
        KindoraLevel(
            2, "The Messy Bedroom Rescue", "🛏️", KindoraMechanic.EXPLORATION,
            story = "Pip's friend Mira can't find anything in her bedroom. Toys, clothes and books are hiding everywhere!",
            pipLine = "Let's search the room and put each thing back in its home!",
            objective = "Find the hidden things and put them where they belong.",
            challenge = "Tap around the room to discover each item, then choose its home.",
            takeaway = "When everything has a home, it is easy to find and nothing gets lost or broken.",
        ),
        KindoraLevel(
            3, "The School Supply Mission", "🎒", KindoraMechanic.RESOURCE_MANAGEMENT,
            story = "A new school term is starting. Pip has a small budget to get everything ready for class.",
            pipLine = "We need the right supplies without wasting money — reuse what we can!",
            objective = "Get every needed supply while staying within the budget.",
            challenge = "Reuse old things that still work and buy only what is really needed.",
            takeaway = "Reusing what still works saves money and resources; buy only what you need.",
        ),
        KindoraLevel(
            4, "The Recycling Factory", "🏭", KindoraMechanic.SEQUENCE_ORDERING,
            story = "The recycling factory's machines got mixed up! Bottles are piling up and nothing new is being made.",
            pipLine = "Let's put the recycling steps back in the right order!",
            objective = "Arrange the recycling steps in the correct order.",
            challenge = "Put each step of the recycling journey in its place.",
            takeaway = "Recycling is a journey: collect, sort, clean, melt or pulp, and make something new.",
        ),
        // ---------------------------------------------------------------- World 2 — Nature Protectors
        KindoraLevel(
            5, "The Thirsty Garden", "🌻", KindoraMechanic.SIMULATION,
            story = "The sun has been shining for days and the garden's plants are drooping. Each plant needs a different amount of water.",
            pipLine = "Too little water makes plants thirsty, too much drowns their roots. Let's get it just right!",
            objective = "Give every plant the right amount of water.",
            challenge = "Water the plants and watch their moisture meters.",
            takeaway = "Different plants need different amounts of water; watering wisely saves water and keeps plants healthy.",
        ),
        KindoraLevel(
            6, "Pip's Ocean Rescue", "🐠", KindoraMechanic.DRAG_AND_DROP,
            story = "Pip dives into the bay and finds rubbish floating between the fish, turtles and coral.",
            pipLine = "Let's pull out the rubbish but leave the sea creatures safe at home!",
            objective = "Rescue the ocean by removing only the rubbish.",
            challenge = "Drag the rubbish into Pip's boat. Sea life stays in the sea.",
            takeaway = "Rubbish harms sea animals; keeping it out of the ocean protects the creatures that live there.",
        ),
        KindoraLevel(
            7, "The Kindness Café", "☕", KindoraMechanic.BRANCHING_CHOICES,
            story = "Pip is helping at the neighbourhood café today. Customers arrive with all kinds of feelings and needs.",
            pipLine = "Every customer is different. Let's choose the kindest way to help each one!",
            objective = "Choose kind and helpful responses for each customer.",
            challenge = "Each choice changes what happens next at the café.",
            takeaway = "Kindness means noticing how others feel and choosing words and actions that help.",
        ),
        KindoraLevel(
            8, "The Animal Habitat Builder", "🦔", KindoraMechanic.HABITAT_CONSTRUCTION,
            story = "Some animals near the city have lost their homes. Pip wants to build habitats that give them everything they need.",
            pipLine = "Every animal needs food, water and shelter. Let's build them a home!",
            objective = "Build a habitat that meets each animal's needs.",
            challenge = "Place the right habitat pieces for each animal.",
            takeaway = "A habitat gives an animal food, water, shelter and space; without them it cannot survive.",
        ),
        // ---------------------------------------------------------------- World 3 — Responsible Living
        KindoraLevel(
            9, "The Water Saver Challenge", "🚰", KindoraMechanic.TAP_TO_SELECT,
            story = "The water tank at Pip's house is running low. Somewhere, water is being wasted!",
            pipLine = "Let's find every place where water is being wasted and fix it!",
            objective = "Find and fix all the water-wasting problems in the house.",
            challenge = "Tap each problem you spot and choose how to fix it.",
            takeaway = "Small fixes like closing taps and repairing leaks save a lot of water every day.",
        ),
        KindoraLevel(
            10, "The Lost-and-Found Adventure", "🧸", KindoraMechanic.DEDUCTION,
            story = "Lots of things were left behind at the school fair. Pip wants to return each one to its owner.",
            pipLine = "Let's be detectives and use the clues to find who owns each thing!",
            objective = "Use clues to return each lost item to its owner.",
            challenge = "Read the clues carefully and work out the right owner.",
            takeaway = "Returning what isn't yours is honest, and careful thinking with clues helps solve problems.",
        ),
        KindoraLevel(
            11, "The Safe Street Mission", "🚸", KindoraMechanic.ROUTE_PLANNING,
            story = "Pip needs to walk to the library, but the streets are busy with cars and bikes.",
            pipLine = "Let's plan the safest route — using crossings and footpaths!",
            objective = "Plan a safe walking route to the library.",
            challenge = "Choose each step of the route; use footpaths and safe crossings.",
            takeaway = "Use footpaths, cross at zebra crossings or signals, and look both ways to stay safe.",
        ),
        KindoraLevel(
            12, "The Food Rescue Kitchen", "🥕", KindoraMechanic.MATCHING,
            story = "The community kitchen has extra food that might go to waste. Pip wants to rescue every bit of it.",
            pipLine = "Let's match each food with the best way to keep it fresh or use it up!",
            objective = "Match each food with the right way to save it.",
            challenge = "Connect every food to where it should be stored or how it can be used.",
            takeaway = "Storing food correctly and using leftovers creatively keeps good food out of the bin.",
        ),
        // ---------------------------------------------------------------- World 4 — Smart Communities
        KindoraLevel(
            13, "The Energy Explorer", "💡", KindoraMechanic.RESOURCE_MANAGEMENT,
            story = "The community centre is using too much electricity. Pip wants to cut the energy use without spoiling the fun.",
            pipLine = "Let's keep what people need and switch off what's wasting energy!",
            objective = "Bring the energy use under the target while keeping the important things on.",
            challenge = "Switch devices on or off and watch the energy meter.",
            takeaway = "Switching off what nobody is using saves energy, money and the planet's resources.",
        ),
        KindoraLevel(
            14, "The Weather Rescue", "⛈️", KindoraMechanic.MATCHING,
            story = "The town's weather station has sent out warnings, and people need to get ready for all kinds of weather.",
            pipLine = "Let's match each weather with the right way to stay safe!",
            objective = "Match each weather with the best way to prepare.",
            challenge = "Connect every weather warning to the right action.",
            takeaway = "Knowing what each weather brings helps us prepare and keep everyone safe.",
        ),
        KindoraLevel(
            15, "The Community Garden", "🥬", KindoraMechanic.PATH_BUILDING,
            story = "Neighbours planted a shared garden, but the water tank is far from the vegetable beds.",
            pipLine = "Let's build a water channel from the tank to every bed!",
            objective = "Build a connected water path from the tank to the garden beds.",
            challenge = "Lay channel pieces so water can flow to each bed.",
            takeaway = "Planning how water travels lets a whole community share and save it.",
        ),
        KindoraLevel(
            16, "The Wildlife Detective", "🦉", KindoraMechanic.DEDUCTION,
            story = "Something visits the forest edge every night. Footprints, feathers and sounds are the only clues.",
            pipLine = "Let's study the clues and find out which animals are visiting!",
            objective = "Identify each visiting animal from the clues.",
            challenge = "Compare tracks, sounds and habits to name each animal.",
            takeaway = "Scientists learn about wild animals by observing clues without disturbing them.",
        ),
        // ---------------------------------------------------------------- World 5 — Future World Creators
        KindoraLevel(
            17, "The Future City Builder", "🏙️", KindoraMechanic.HABITAT_CONSTRUCTION,
            story = "A new city is being planned, and Pip has been asked to help design it for people and nature.",
            pipLine = "Let's build a city with clean energy, green spaces and easy ways to travel!",
            objective = "Design a city block that meets every goal.",
            challenge = "Place buildings, parks and energy sources to meet the city's goals.",
            takeaway = "Good city design gives people homes, clean energy, green spaces and easy travel together.",
        ),
        KindoraLevel(
            18, "The Great Nature Mystery", "🔍", KindoraMechanic.MULTI_STEP,
            story = "The frogs at the pond have disappeared. Pip and the children set out to solve the mystery step by step.",
            pipLine = "Real scientists observe, think of an idea, test it and then act. Let's do the same!",
            objective = "Solve the mystery step by step: observe, explain, test and act.",
            challenge = "Each step builds on the one before.",
            takeaway = "Scientists solve mysteries by observing, making a guess, testing it and then acting on what they learn.",
        ),
        KindoraLevel(
            19, "The Planet Balance Challenge", "🌍", KindoraMechanic.SIMULATION,
            story = "Pip's model planet needs food, energy and nature in balance. Too much of one thing hurts the others.",
            pipLine = "Let's find a balance where people have what they need and nature stays healthy!",
            objective = "Balance the planet so every meter is in the healthy zone.",
            challenge = "Adjust farms, forests and energy and watch the planet change.",
            takeaway = "A healthy planet needs balance: people's needs met while forests, air and water stay healthy.",
        ),
        KindoraLevel(
            20, "Pip's World of Tomorrow", "✨", KindoraMechanic.MULTI_STEP,
            story = "Everything Pip has learned comes together. Today, Pip and you plan a better tomorrow for the whole world.",
            pipLine = "This is our biggest mission yet — let's use everything we've learned!",
            objective = "Complete every step of the World of Tomorrow plan.",
            challenge = "Sort, plan and choose wisely across the whole mission.",
            takeaway = "Every helpful choice — big or small — adds up to a better world for everyone.",
            startLabel = "LET'S BUILD TOMORROW!",
        ),
    )

    fun level(number: Int): KindoraLevel = levels[(number - 1).coerceIn(0, LEVEL_COUNT - 1)]
    fun world(number: Int): KindoraWorld = worlds[(number - 1).coerceIn(0, WORLD_COUNT - 1)]
    fun levelsOf(world: Int): List<KindoraLevel> = levels.filter { it.world == world }
}
