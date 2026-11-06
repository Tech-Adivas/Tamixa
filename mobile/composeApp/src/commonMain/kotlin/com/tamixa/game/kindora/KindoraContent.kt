package com.tamixa.game.kindora

import com.tamixa.game.kindora.KindoraLevels.BLUE
import com.tamixa.game.kindora.KindoraLevels.CORAL
import com.tamixa.game.kindora.KindoraLevels.GREEN
import com.tamixa.game.kindora.KindoraLevels.GREY
import com.tamixa.game.kindora.KindoraLevels.PURPLE
import com.tamixa.game.kindora.KindoraLevels.TEAL
import com.tamixa.game.kindora.KindoraLevels.YELLOW

/**
 * Levels 2–20. Every level has four age versions; sizes grow with age AND across the campaign, so later levels
 * ask for more items, steps and reasoning than earlier ones.
 */
internal object KindoraContent {

    // ================================================================================== L2 The Messy Bedroom Rescue

    private data class Home(val id: String, val label: String, val emoji: String)

    private val toyBox = Home("toybox", "Toy box", "🧰")
    private val shelf = Home("shelf", "Bookshelf", "📚")
    private val basket = Home("basket", "Laundry basket", "🧺")
    private val wardrobe = Home("wardrobe", "Wardrobe", "🚪")
    private val desk = Home("desk", "Desk drawer", "🗄️")
    private val shoeRack = Home("shoes", "Shoe rack", "👟")
    private val schoolBag = Home("bag", "School bag", "🎒")
    private val homes = listOf(toyBox, shelf, basket, wardrobe, desk, shoeRack, schoolBag)

    private data class Thing(val id: String, val label: String, val emoji: String, val home: Home, val reason: String)

    private val bedroomThings = listOf(
        Thing("teddy", "Teddy bear", "🧸", toyBox, "Toys live in the toy box so the floor stays clear."),
        Thing("book", "Storybook", "📖", shelf, "Books stand on the bookshelf, where they stay flat and easy to find."),
        Thing("socks", "Dirty socks", "🧦", basket, "Dirty clothes go in the laundry basket so they get washed."),
        Thing("shirt", "Clean folded T-shirt", "👕", wardrobe, "Clean clothes go in the wardrobe; only dirty ones go in the laundry."),
        Thing("crayons", "Crayons", "🖍️", desk, "Crayons and pens belong in the desk drawer, ready for drawing time."),
        Thing("trainers", "Trainers", "👟", shoeRack, "Shoes go on the shoe rack so nobody trips over them."),
        Thing("car", "Toy car", "🚗", toyBox, "A toy car is a toy — it goes in the toy box."),
        Thing("homework", "Finished homework", "📝", schoolBag, "Finished homework goes straight into the school bag so it isn't forgotten tomorrow."),
        Thing("library", "Library book (due tomorrow)", "📕", schoolBag, "It's a book, but it must go back to the library tomorrow — so it goes in the school bag."),
    )

    private val bedroomSpots = listOf(0.15f to 0.30f, 0.78f to 0.55f, 0.45f to 0.82f, 0.85f to 0.22f, 0.28f to 0.62f, 0.62f to 0.35f, 0.12f to 0.85f, 0.55f to 0.58f, 0.88f to 0.82f, 0.38f to 0.18f, 0.7f to 0.75f, 0.22f to 0.45f)

    private fun options(thing: Thing, count: Int, salt: Int): List<FindOption> {
        val others = homes.filter { it != thing.home }.sortedBy { (it.id.hashCode() + salt * 31) and 0xFF }.take(count - 1)
        val all = (others + thing.home).sortedBy { (it.label.hashCode() xor salt) and 0xFF }
        return all.map { h ->
            if (h == thing.home) FindOption("${h.label}", h.emoji, true, "Yes! ${thing.reason}")
            else FindOption("${h.label}", h.emoji, false, "Hmm, the ${h.label.lowercase()} isn't the right home for the ${thing.label.lowercase()}. Think: what is it, and what will we do with it next?")
        }
    }

    fun messyBedroom(age: KindoraAge): FindSpec {
        val count = age.pick(3, 5, 7, 9)
        val optionCount = age.pick(2, 3, 4, 5)
        val hiddenFrom = age.pick(99, 3, 1, 0)
        val decoys = listOf(
            FindSpot("lamp", "Desk lamp", "💡", 0f, 0f, decoyNote = "The lamp is on the desk — that's exactly where it belongs."),
            FindSpot("plant", "Plant", "🪴", 0f, 0f, decoyNote = "The plant is happy on the windowsill. Nothing to tidy here!"),
            FindSpot("clock", "Clock", "⏰", 0f, 0f, decoyNote = "The clock is on the wall where it belongs."),
        ).take(age.pick(0, 1, 2, 3))
        val things = bedroomThings.take(count).mapIndexed { i, t ->
            val (x, y) = bedroomSpots[i]
            FindSpot(t.id, t.label, t.emoji, x, y, hidden = i >= hiddenFrom, options = options(t, optionCount, i))
        }
        val placedDecoys = decoys.mapIndexed { i, d -> val (x, y) = bedroomSpots[count + i]; d.copy(x = x, y = y) }
        return FindSpec(
            scene = FindScene.BEDROOM,
            spots = things + placedDecoys,
            question = "Where does it belong?",
            hints = listOf(
                "Some things are hiding — tap the faint, small shapes around the room.",
                "Ask: is it clean or dirty? A toy, a book, clothes or something for school?",
                "Things we need tomorrow for school go in the school bag.",
            ),
            decoyIsMistake = false,
        )
    }

    // ================================================================================== L3 The School Supply Mission

    private fun opt(id: String, label: String, emoji: String, cost: Int, covers: String?, wasteful: String? = null, note: String = "") =
        BudgetOption(id, label, emoji, cost, covers, wasteful = wasteful, note = note)

    fun schoolSupplies(age: KindoraAge): BudgetSpec {
        val bag = BudgetNeed("bag", "School bag", "🎒")
        val pencils = BudgetNeed("pencils", "Pencils", "✏️")
        val notebook = BudgetNeed("notebook", "Notebook", "📓")
        val eraser = BudgetNeed("eraser", "Eraser", "🧽")
        val crayons = BudgetNeed("crayons", "Crayons", "🖍️")
        val bottle = BudgetNeed("bottle", "Water bottle", "🚰")
        val ruler = BudgetNeed("ruler", "Ruler", "📏")
        val lunch = BudgetNeed("lunch", "Lunch box", "🍱")
        val geometry = BudgetNeed("geometry", "Geometry set", "📐")
        val calculator = BudgetNeed("calc", "Calculator", "🧮")

        val bagOld = opt("bagOld", "Last year's bag (still strong)", "🎒", 0, "bag", note = "Still strong and clean — reusing it costs nothing.")
        val bagNew = opt("bagNew", "Brand-new bag", "🛍️", 12, "bag", note = "Shiny, but the old bag still works.")
        val pencilsNew = opt("pencilsNew", "Pack of pencils", "✏️", 3, "pencils")
        val pencilsGlitter = opt("pencilsGlitter", "Glitter pencils with toppers", "✨", 8, "pencils", wasteful = "Glitter pencils cost much more but write exactly the same. Choose the plain pack.")
        val notebookOld = opt("notebookOld", "Last year's notebook (40 empty pages)", "📓", 0, "notebook", note = "Plenty of empty pages left — let's use them.")
        val notebookNew = opt("notebookNew", "New notebook", "📒", 3, "notebook")
        val eraserOne = opt("eraser", "One eraser", "🧽", 1, "eraser")
        val eraserSet = opt("eraserSet", "Set of 6 scented erasers", "🍓", 6, "eraser", wasteful = "You only need one eraser. Six is more than we need — that's wasteful.")
        val crayonsOld = opt("crayonsOld", "Crayons from the box at home", "🖍️", 0, "crayons", note = "We already have crayons at home!")
        val crayonsNew = opt("crayonsNew", "New box of crayons", "🖍️", 4, "crayons")
        val bottleSteel = opt("bottleSteel", "Your refillable steel bottle", "🚰", 0, "bottle", note = "Refill it every day — no rubbish!")
        val bottlePlastic = opt("bottlePlastic", "Pack of 12 plastic water bottles", "🧴", 5, "bottle", wasteful = "Single-use plastic bottles become rubbish after one drink. A refillable bottle is better for the planet.")
        val rulerOld = opt("rulerOld", "Your sister's old ruler", "📏", 0, "ruler", note = "A ruler doesn't wear out — this one is perfect.")
        val rulerNew = opt("rulerNew", "New ruler", "📏", 2, "ruler")
        val lunchOld = opt("lunchOld", "Lunch box from the kitchen", "🍱", 0, "lunch")
        val lunchNew = opt("lunchNew", "New cartoon lunch box", "🍱", 6, "lunch")
        val geoBorrow = opt("geoBorrow", "Cousin's old geometry set", "📐", 0, "geometry", note = "Borrowing something you need only for a while saves money and resources.")
        val geoNew = opt("geoNew", "New geometry set", "📐", 6, "geometry")
        val calcShare = opt("calcShare", "Use the class's shared calculators", "🧮", 0, "calc", note = "The school lends calculators in maths class — no need to buy one.")
        val calcNew = opt("calcNew", "New calculator", "🧮", 10, "calc")
        val toy = opt("toy", "Fidget toy", "🪀", 4, null, wasteful = "A fidget toy is fun, but it isn't on our school list. Let's only buy what we need.")
        val stickers = opt("stickers", "Sticker album", "🌟", 5, null, wasteful = "Stickers aren't on the school list — save the money.")

        return when (age) {
            KindoraAge.TODDLER -> BudgetSpec("coins", 6, "Budget", listOf(bag, crayons, bottle),
                listOf(bagOld, bagNew, crayonsNew, bottleSteel, toy),
                listOf("Look for things we already have — they cost 0 coins!", "Tap the old bag, crayons and your bottle, then press Check."), switchMode = false)
            KindoraAge.EXPLORER -> BudgetSpec("coins", 10, "Budget", listOf(bag, pencils, notebook, eraser, crayons),
                listOf(bagOld, bagNew, pencilsNew, pencilsGlitter, notebookNew, eraserOne, crayonsOld, crayonsNew),
                listOf("We need five things. Can any of them come from home for free?", "The fancy pencils do the same job as the plain ones for more coins."), switchMode = false)
            KindoraAge.INVENTOR -> BudgetSpec("coins", 6, "Budget", listOf(bag, pencils, notebook, eraser, bottle, ruler, lunch),
                listOf(bagOld, bagNew, pencilsNew, pencilsGlitter, notebookOld, notebookNew, eraserOne, eraserSet, bottleSteel, bottlePlastic, rulerOld, rulerNew, lunchOld, lunchNew, toy),
                listOf("Only 6 coins for 7 things — most must be reused.", "Single-use and 'more than we need' choices are wasteful, even when they're cheap.", "Only pencils and an eraser really need buying."), switchMode = false)
            KindoraAge.CREATOR -> BudgetSpec("coins", 5, "Budget", listOf(bag, pencils, notebook, eraser, bottle, ruler, lunch, geometry, calculator),
                listOf(bagOld, bagNew, pencilsNew, pencilsGlitter, notebookOld, notebookNew, eraserOne, eraserSet, bottleSteel, bottlePlastic, rulerOld, rulerNew, lunchOld, lunchNew, geoBorrow, geoNew, calcShare, calcNew, toy, stickers),
                listOf("Nine needs, five coins: reuse, borrow or share wherever you can.", "Something you need only sometimes — like a calculator — can be shared or borrowed.", "Avoid single-use and 'more than we need' choices."), switchMode = false)
        }
    }

    // ================================================================================== L4 The Recycling Factory

    private val collect = SeqStep("collect", "Collect the bottles from recycling bins", "🚛", "First, the bottles are collected from homes and recycling bins.")
    private val sortStep = SeqStep("sort", "Sort them by type of plastic", "🔀", "At the factory, bottles are sorted so each kind of plastic is recycled separately.")
    private val wash = SeqStep("wash", "Wash off labels and dirt", "🫧", "Labels, caps and dirt are washed off — clean plastic makes better new things.")
    private val shred = SeqStep("shred", "Shred into tiny flakes", "✂️", "Machines chop the clean bottles into tiny flakes.")
    private val melt = SeqStep("melt", "Melt the flakes into pellets", "🔥", "The flakes are melted and shaped into small pellets.")
    private val make = SeqStep("make", "Make new things", "🧥", "The pellets become new bottles, fleece jackets or carpets!")
    private val use = SeqStep("use", "Use them — and recycle again", "🛒", "People use the new things and recycle them again: the loop goes round and round!")

    fun recyclingFactory(age: KindoraAge): SequenceSpec {
        val river = SeqStep("river", "Throw the bottles in the river", "🌊", "Bottles in rivers harm fish and wildlife. That's never part of recycling!")
        val burn = SeqStep("burn", "Burn the bottles", "🔥", "Burning plastic makes harmful smoke. It isn't recycling — the plastic is lost.")
        val bury = SeqStep("bury", "Bury them in a landfill", "🕳️", "Buried bottles take hundreds of years to break down — recycling uses them again instead.")
        return when (age) {
            KindoraAge.TODDLER -> SequenceSpec(listOf(collect.copy(label = "Collect the bottles"), wash.copy(label = "Wash them clean"), make.copy(label = "Make new things")), emptyList(),
                listOf("First we pick the bottles up, then we clean them, then we make something new."))
            KindoraAge.EXPLORER -> SequenceSpec(listOf(collect, sortStep, wash, make), emptyList(),
                listOf("Bottles have to reach the factory before anything else happens.", "Sorting and cleaning come before making new things."))
            KindoraAge.INVENTOR -> SequenceSpec(listOf(collect, sortStep, wash, shred, melt, make), listOf(river),
                listOf("Think like a bottle: picked up → sorted → cleaned → chopped → melted → made new.", "One card is not a recycling step at all."))
            KindoraAge.CREATOR -> SequenceSpec(listOf(collect, sortStep, wash, shred, melt, make, use), listOf(river, burn, bury),
                listOf("Recycling keeps the material in use; anything that destroys or wastes it isn't a step.", "Cleaning happens before shredding; melting happens after.", "The journey ends where it starts: people use the new things and recycle again."))
        }
    }

    // ================================================================================== L5 The Thirsty Garden

    private data class Plant(val id: String, val label: String, val emoji: String, val min: Int, val max: Int, val low: String, val high: String)

    private val plants = listOf(
        Plant("cactus", "Cactus", "🌵", 1, 2, "Even a cactus needs a little water to stay alive.", "Too much water! Cactus roots rot in soggy soil — they come from dry deserts."),
        Plant("sunflower", "Sunflower", "🌻", 3, 5, "The sunflower is drooping — it needs more water to grow tall.", "That's too much for the sunflower; its roots need some air in the soil."),
        Plant("fern", "Fern", "🌿", 5, 6, "Ferns love damp soil like the forest floor. Give it more!", "Even a fern can drown. Its soil should be damp, not flooded."),
        Plant("tomato", "Tomato plant", "🍅", 4, 5, "Tomatoes need steady water to make juicy fruit.", "Too much water can split the tomatoes and rot the roots."),
        Plant("lavender", "Lavender", "🪻", 1, 2, "Lavender is tough, but it still needs a sip.", "Lavender likes dry soil — too much water makes it sick."),
    )

    fun thirstyGarden(age: KindoraAge): SimSpec {
        val chosen = plants.filter { it.id in age.pick(setOf("cactus", "sunflower"), setOf("cactus", "sunflower", "fern"), setOf("cactus", "sunflower", "fern", "tomato"), setOf("cactus", "sunflower", "fern", "tomato", "lavender")) }
        val hot = age == KindoraAge.INVENTOR || age == KindoraAge.CREATOR
        val controls = chosen.map { SimControl(it.id, it.label, it.emoji, 0, 9, 0, "cups") }
        val meters = chosen.map {
            SimMeter(it.id, "${it.label} soil", it.emoji, if (hot) -1 else 0, mapOf(it.id to 1), it.min, it.max, 9, it.low, it.high)
        }.toMutableList()
        if (age == KindoraAge.CREATOR) {
            meters += SimMeter("barrel", "Rain barrel", "🛢️", 22, chosen.associate { it.id to -1 }, 0, 22, 22,
                "The rain barrel is empty — we've used more water than we collected. Give each plant only what it needs.", "")
        }
        return SimSpec(
            controls, meters,
            hints = listOfNotNull(
                "Each plant needs a different amount: desert plants need little, forest plants need lots.",
                if (hot) "It's a hot, sunny day: the sun dries every pot by 1 cup, so give each plant one extra." else null,
                if (age == KindoraAge.CREATOR) "Our rain barrel holds 22 cups — give each plant the smallest amount that keeps it healthy." else null,
            ),
            checkLabel = "Check the garden",
        )
    }

    // ================================================================================== L6 Pip's Ocean Rescue

    fun oceanRescue(age: KindoraAge): SortSpec {
        val twoBins = age == KindoraAge.CREATOR
        fun rubbish(id: String, label: String, emoji: String, recyclable: Boolean, why: String) =
            SortToken(id, label, emoji, if (!twoBins) "boat" else if (recyclable) "recycle" else "rubbish",
                if (!twoBins) why else if (recyclable) "$why It can be recycled, so it goes in the recycle crate." else "$why It can't be recycled at home, so it goes in the rubbish sack.")
        val trash = listOf(
            rubbish("bag", "Plastic bag", "🛍️", false, "Turtles can mistake floating bags for jellyfish and swallow them."),
            rubbish("bottle", "Plastic bottle", "🧴", true, "Plastic bottles break into tiny pieces that fish eat."),
            rubbish("can", "Drink can", "🥫", true, "Cans have sharp edges that can hurt sea animals."),
            rubbish("straw", "Plastic straw", "🥤", false, "Straws are small and easily swallowed by birds and turtles."),
            rubbish("net", "Lost fishing net", "🕸️", false, "Lost 'ghost' nets keep trapping fish and turtles for years."),
            rubbish("flipflop", "Old flip-flop", "🩴", false, "Rubber and plastic shoes wash up on beaches and harm wildlife."),
            rubbish("wrapper", "Sweet wrapper", "🍬", false, "Wrappers break into tiny bits of plastic in the sea."),
            rubbish("rope", "Tangled rope", "🪢", false, "Rope can wrap around seals and dolphins."),
        ).take(age.pick(2, 4, 6, 8))
        val life = listOf(
            SortToken("fish", "Fish", "🐟", null, "That's a fish — it lives here! Only rubbish goes in the boat."),
            SortToken("turtle", "Sea turtle", "🐢", null, "The turtle is at home in the sea. Let it swim free!"),
            SortToken("crab", "Crab", "🦀", null, "Crabs live on the seabed — leave it be."),
            SortToken("jelly", "Jellyfish", "🪼", null, "Careful! That's a real jellyfish, not a plastic bag. It's alive, so it stays."),
            SortToken("seaweed", "Seaweed", "🌿", null, "Seaweed is a sea plant that gives food and shelter to sea animals. It belongs in the sea."),
        ).take(age.pick(1, 3, 4, 5))
        val tokens = (trash + life).sortedBy { (it.id.hashCode() * 17) and 0xFF }
        val bins = if (twoBins) listOf(SortBin("recycle", "Recycle crate", "♻️", BLUE), SortBin("rubbish", "Rubbish sack", "🗑️", GREY))
        else listOf(SortBin("boat", "Pip's boat", "🚤", BLUE))
        return SortSpec(tokens, bins, listOfNotNull(
            "Ask: is it alive, or does it grow in the sea? Then it stays. Only things people made and dropped go in the boat.",
            if (age >= KindoraAge.INVENTOR) "Look closely — some sea creatures look a bit like rubbish!" else null,
            if (twoBins) "Bottles and cans can be recycled; bags, straws, nets and wrappers can't be recycled at home." else null,
        ))
    }

    // ================================================================================== L7 The Kindness Café

    fun kindnessCafe(age: KindoraAge): ChoiceSpec {
        val toddler = age == KindoraAge.TODDLER
        val spill = ChoiceScene(
            "spill", "Oops, a spill!", "🧃", "A boy knocks over his juice and his face goes red. What do you do?",
            options = listOfNotNull(
                ChoiceOption("Laugh — it looked funny", false, "Laughing can make someone feel embarrassed. How would you feel if it were you?"),
                ChoiceOption("Say “It's okay, accidents happen!” and help wipe it up", true, "His face relaxes. Kind words make mistakes feel smaller.", next = if (toddler) "cookie" else "menu"),
                if (!toddler) ChoiceOption("Bring him a fresh juice and a napkin", true, "He smiles: “Thank you!” Noticing what someone needs is kind.", next = "counter") else null,
                if (age >= KindoraAge.INVENTOR) ChoiceOption("Walk away so he isn't embarrassed", false, "Walking away can make someone feel alone. A little help is kinder.") else null,
            ),
            hint = "Imagine you spilled your juice. What would you want someone to do?",
        )
        val menu = ChoiceScene(
            "menu", "Tiny letters", "👵", "An older lady squints at the menu. The letters are too small for her to read.",
            options = listOfNotNull(
                ChoiceOption("Read the menu to her, slowly and clearly", true, "“How kind!” she says, and picks a mango lassi.", next = "cookie"),
                ChoiceOption("Tell her to hurry up", false, "Rushing people makes them feel stressed. Patience is a kind of kindness."),
                if (age >= KindoraAge.INVENTOR) ChoiceOption("Point at the most expensive cake", false, "Help her choose what she would like — not what costs the most.") else null,
            ),
        )
        val counter = ChoiceScene(
            "counter", "Too high!", "♿", "A girl in a wheelchair can't reach the high counter to order.",
            options = listOfNotNull(
                ChoiceOption("Take her order at her table and bring it over", true, "She grins. Everyone should be able to enjoy the café.", next = "cookie"),
                ChoiceOption("Tell her to ask somebody else", false, "She asked you because you're nearby. Helping makes the café welcoming for everyone."),
                if (age >= KindoraAge.INVENTOR) ChoiceOption("Move the chairs so she has a clear path to a low table", true, "Now she can get around easily. Thinking ahead is kind too!", next = "cookie") else null,
            ),
        )
        val cookie = ChoiceScene(
            "cookie", "The last cookie", "🍪", "Two friends both want the last cookie and start to argue.",
            options = listOfNotNull(
                ChoiceOption("Suggest they break it in half and share", true, "They each get half and laugh together. Sharing is fair!", next = if (age >= KindoraAge.INVENTOR) "newkid" else null),
                ChoiceOption("Give it to whoever shouts loudest", false, "Being loud doesn't make something fair. How could both friends be happy?"),
                if (!toddler) ChoiceOption("Eat it yourself so they stop arguing", false, "Then neither friend gets any — and the argument isn't solved.") else null,
            ),
            hint = "Is there a way both friends can have some?",
        )
        val newKid = ChoiceScene(
            "newkid", "Someone new", "🧒", "A new girl who speaks a different language sits all alone.",
            options = listOfNotNull(
                ChoiceOption("Smile, wave and invite her to sit with you", true, "She smiles back. A small invitation can mean a lot when you're new.", next = if (age == KindoraAge.CREATOR) "grumpy" else null),
                ChoiceOption("Wait for her to come and talk to you", false, "It's hard to join in when you're new and don't know the language. You can make the first move."),
                if (age == KindoraAge.CREATOR) ChoiceOption("Speak very loudly so she understands", false, "Loud words don't help someone understand a new language — smiles, gestures and patience do.") else null,
                ChoiceOption("Laugh at how she speaks", false, "Laughing at someone's language can really hurt. Everyone learns at their own pace."),
            ),
        )
        val grumpy = ChoiceScene(
            "grumpy", "A grumpy customer", "😠", "A man is cross because his order is late. He starts to raise his voice.",
            options = listOf(
                ChoiceOption("Be grumpy back", false, "Being grumpy back usually makes things worse. Staying calm helps everyone calm down."),
                ChoiceOption("Say “It's not my fault” and walk off", false, "Even if it isn't your fault, a calm, kind reply helps more."),
                ChoiceOption("Stay calm, say sorry for the wait, tell him it's nearly ready and offer water", true, "He takes a breath and thanks you. Calm kindness can change someone's whole day."),
                ChoiceOption("Hide in the kitchen", false, "Hiding leaves him waiting and upset. A calm word can help."),
            ),
        )
        val scenes = when (age) {
            KindoraAge.TODDLER -> listOf(spill, cookie)
            KindoraAge.EXPLORER -> listOf(spill, menu, counter, cookie)
            KindoraAge.INVENTOR -> listOf(spill, menu, counter, cookie, newKid)
            KindoraAge.CREATOR -> listOf(spill, menu, counter, cookie, newKid, grumpy)
        }
        return ChoiceSpec(scenes, listOf("Think about how each choice would make the other person feel.", "Kind choices help, include and are fair to everyone."))
    }

    // ================================================================================== L8 The Animal Habitat Builder

    private val leafPile = PlaceItem("leaves", "Leaf pile", "🍂", setOf("hedgehog-shelter"), note = "Hedgehogs sleep and hibernate under piles of leaves.")
    private val logPile = PlaceItem("logs", "Log pile", "🪵", setOf("hedgehog-shelter", "frog-shelter"), note = "Logs give shelter to hedgehogs and frogs — and homes to the insects they eat.")
    private val beetles = PlaceItem("beetles", "Beetles & worms", "🪲", setOf("hedgehog-food"), note = "Hedgehogs eat beetles, worms and caterpillars.")
    private val dish = PlaceItem("dish", "Shallow water dish", "🥣", setOf("hedgehog-water"), note = "A shallow dish of fresh water is safe for hedgehogs to drink from.")
    private val milk = PlaceItem("milk", "Saucer of milk", "🥛", emptySet(), harmful = "Milk makes hedgehogs ill — they can't digest it. Fresh water is what they need.")
    private val bread = PlaceItem("bread", "Bread", "🍞", emptySet(), harmful = "Bread fills animals up without the goodness they need. Choose their natural food.")
    private val pond = PlaceItem("pond", "Small pond", "💧", setOf("frog-water", "pond"), note = "Frogs lay their eggs in ponds, and tadpoles grow there.")
    private val rocks = PlaceItem("rocks", "Rocks & stones", "🪨", setOf("frog-shelter"), note = "Frogs hide under cool, damp rocks.")
    private val insects = PlaceItem("insects", "Flies & insects", "🦟", setOf("frog-food"), note = "Frogs catch flies and other insects.")
    private val chemicals = PlaceItem("chem", "Garden chemicals", "🧪", emptySet(), harmful = "Chemicals wash into ponds and harm frogs, which breathe partly through their skin.")
    private val flowers = PlaceItem("flowers", "Wildflowers", "🌸", setOf("bee-food"), note = "Bees drink nectar and collect pollen from flowers.")
    private val beeHotel = PlaceItem("hotel", "Bee hotel", "🏠", setOf("bee-shelter"), note = "Solitary bees lay their eggs in the hollow tubes of a bee hotel.")
    private val pebbles = PlaceItem("pebbles", "Water with pebbles", "🫧", setOf("bee-water"), note = "Bees land on pebbles to drink without falling in.")
    private val pesticide = PlaceItem("spray", "Bug spray", "🧴", emptySet(), harmful = "Bug sprays (pesticides) can kill bees as well as pests.")

    private fun need(tag: String, label: String, msg: String) = PlaceRule.Need(tag, 1, label, msg)

    fun habitatBuilder(age: KindoraAge): PlaceSpec {
        val hedgehog = listOf(
            need("hedgehog-shelter", "🦔 Shelter", "The hedgehog still needs somewhere to sleep — try a leaf pile or a log pile."),
            need("hedgehog-food", "🦔 Food", "What does a hedgehog eat? Add its natural food."),
        )
        val hedgehogWater = need("hedgehog-water", "🦔 Water", "The hedgehog needs safe water to drink.")
        val frog = listOf(
            need("frog-water", "🐸 Pond", "Frogs need a pond to lay eggs and keep their skin moist."),
            need("frog-shelter", "🐸 Hiding place", "Frogs need a cool, damp place to hide."),
            need("frog-food", "🐸 Food", "Frogs need insects to eat."),
            PlaceRule.Next("pond", "frog-shelter", "🐸 Hiding place next to the pond", "Frogs hop between water and shelter — put rocks or logs right beside the pond."),
        )
        val bee = listOf(
            need("bee-food", "🐝 Flowers", "Bees need flowers for nectar and pollen."),
            need("bee-shelter", "🐝 Nest", "Bees need somewhere to nest, like a bee hotel."),
            need("bee-water", "🐝 Water", "Bees need a drink too — with pebbles so they don't fall in."),
            PlaceRule.Next("bee-shelter", "bee-food", "🐝 Nest beside the flowers", "Bees save energy with short trips — put the bee hotel next to the flowers."),
        )
        return when (age) {
            KindoraAge.TODDLER -> PlaceSpec(3, 2, listOf(leafPile, beetles, milk), hedgehog, listOf("A hedgehog needs a bed and some food."))
            KindoraAge.EXPLORER -> PlaceSpec(3, 2, listOf(leafPile, logPile, beetles, dish, milk, bread), hedgehog + hedgehogWater,
                listOf("Every animal needs food, water and shelter.", "Hedgehogs can't drink milk — what's safer?"))
            KindoraAge.INVENTOR -> PlaceSpec(3, 3, listOf(leafPile, logPile, beetles, dish, pond, rocks, insects, milk, chemicals), hedgehog + hedgehogWater + frog,
                listOf("Build for two animals: a hedgehog and a frog. Each needs food, water and shelter.", "The frog's hiding place has to be right next to its pond."))
            KindoraAge.CREATOR -> PlaceSpec(4, 3, listOf(leafPile, logPile, beetles, dish, pond, rocks, insects, flowers, beeHotel, pebbles, milk, bread, chemicals, pesticide),
                hedgehog + hedgehogWater + frog + bee,
                listOf("Three animals, twelve squares: plan where each habitat goes before placing.", "One log pile can shelter two kinds of animal.", "Nests and shelters work best right next to food or water."))
        }
    }

    // ================================================================================== L9 The Water Saver Challenge

    private data class Leak(val id: String, val label: String, val emoji: String, val fix: String, val fixWhy: String, val wrong: List<Pair<String, String>>)

    private val leaks = listOf(
        Leak("brush", "Tap running while brushing teeth", "🪥", "Turn the tap off while brushing", "Turning the tap off while you brush can save several litres every time.",
            listOf("Brush faster" to "The tap would still pour clean water down the drain.", "Leave it — rain will fill the tank" to "Rain doesn't come on demand. Water we waste today is water we don't have tomorrow.", "Use hot water instead" to "Hot or cold, running water is still wasted.")),
        Leak("drip", "Dripping tap", "🚰", "Ask a grown-up to fix the leak", "A tap that drips once a second can waste more than 11,000 litres a year.",
            listOf("It's only a drip — ignore it" to "Drips add up to thousands of litres a year!", "Turn it on full so it stops dripping" to "That wastes even more water.", "Put a bucket under it forever" to "A bucket catches some water, but the leak keeps going until it's fixed.")),
        Leak("bath", "Bath overflowing", "🛁", "Turn off the bath tap", "Shutting the tap stops the overflow straight away.",
            listOf("Open the window" to "That doesn't stop the water.", "Fill it even more for bubbles" to "That only wastes more water.", "Mop the floor first" to "Stop the water first — then clean up.")),
        Leak("hose", "Hose left running on the driveway", "🚗", "Wash the car with a bucket and sponge", "A bucket uses only a few litres; a running hose can waste hundreds.",
            listOf("Spray the driveway clean too" to "Spraying the driveway wastes clean drinking water — a broom works.", "Leave it running for next time" to "A running hose wastes water every minute.", "Wash the car twice" to "Twice uses twice the water!")),
        Leak("sprinkler", "Sprinkler on at hot midday", "☀️", "Water early in the morning or evening", "In the cool of morning or evening less water evaporates, so plants get more of it.",
            listOf("Water more because it's hot" to "At midday much of the water evaporates before reaching the roots.", "Water the pavement too" to "Pavements don't need water!", "Leave it on all day" to "Plants only need a good drink, not a flood.")),
        Leak("machine", "Washing machine with just two socks", "🧦", "Wait for a full load", "Washing full loads uses far less water per piece of clothing.",
            listOf("Wash them now on the longest cycle" to "That uses a whole machine of water for two socks.", "Wash each sock separately" to "Even more water wasted!", "Add more soap" to "More soap doesn't save water — and needs more rinsing.")),
        Leak("toilet", "Toilet that keeps running", "🚽", "Tell a grown-up so it gets repaired", "A running toilet can waste a lot of water every day until it's fixed.",
            listOf("Flush it again and again" to "Flushing doesn't fix the leak — it wastes more.", "Close the bathroom door" to "Closing the door doesn't stop the water.", "It's fine, toilets always run" to "A toilet should go quiet after it fills — running means a leak.")),
        Leak("shower", "Very long shower", "🚿", "Take a shorter shower", "Every minute less in the shower saves several litres of water.",
            listOf("Sing one more song" to "Fun, but the water keeps running!", "Turn the water hotter" to "Hotter water still runs down the drain — and uses energy too.", "Leave the water on while getting dressed" to "Turn it off as soon as you're done.")),
    )

    private val houseSpots = listOf(0.18f to 0.22f, 0.62f to 0.22f, 0.85f to 0.3f, 0.3f to 0.5f, 0.72f to 0.55f, 0.15f to 0.78f, 0.48f to 0.8f, 0.85f to 0.78f, 0.4f to 0.25f, 0.55f to 0.5f, 0.28f to 0.68f, 0.68f to 0.82f)

    fun waterSaver(age: KindoraAge): FindSpec {
        val n = age.pick(2, 4, 6, 8)
        val optionCount = age.pick(2, 3, 3, 4)
        val problems = leaks.take(n).mapIndexed { i, l ->
            val wrongs = l.wrong.take(optionCount - 1).map { (t, why) -> FindOption(t, "❌", false, why) }
            val opts = (wrongs + FindOption(l.fix, "✅", true, l.fixWhy)).sortedBy { (it.label.hashCode() + i) and 0xFF }
            FindSpot(l.id, l.label, l.emoji, 0f, 0f, options = opts)
        }
        val decoys = listOf(
            FindSpot("barrel", "Rain barrel", "🛢️", 0f, 0f, decoyNote = "The rain barrel collects rainwater for the garden — that's water saving, not wasting!"),
            FindSpot("closed", "Turned-off tap", "🚿", 0f, 0f, decoyNote = "This tap is properly turned off. Nothing wasted here."),
            FindSpot("can", "Watering can", "🪴", 0f, 0f, decoyNote = "A watering can gives plants just what they need."),
            FindSpot("dishwasher", "Full dishwasher", "🍽️", 0f, 0f, decoyNote = "A full dishwasher uses water well."),
        ).take(age.pick(1, 2, 3, 4))
        val all = (problems + decoys).mapIndexed { i, s -> val (x, y) = houseSpots[(i * 5) % houseSpots.size]; s.copy(x = x, y = y) }
        return FindSpec(FindScene.HOUSE, all, "How should we fix it?",
            hints = listOf("Look for water that is running, dripping or overflowing.", "Not everything with water is a problem — some things save water!", "Tap a problem, then choose the fix that stops the waste."),
            decoyIsMistake = age >= KindoraAge.INVENTOR)
    }

    // ================================================================================== L10 The Lost-and-Found Adventure

    private fun owners(vararg names: String) = names.toList()

    private fun lost(id: String, title: String, emoji: String, prompt: String, clues: List<String>, names: List<String>, owner: String, why: String) =
        ChoiceScene(id, title, emoji, prompt, clues,
            options = names.map { n -> if (n == owner) ChoiceOption(n, true, why) else ChoiceOption(n, false, "Look at the clues again — does anything point to $n?") })

    fun lostAndFound(age: KindoraAge): ChoiceSpec {
        val all = listOf(
            lost("cap", "Red football cap", "🧢", "Who owns this red football cap?",
                listOf("Arun's football team wears red caps.", "Meera doesn't play football."), owners("Arun", "Meera", "Kavin", "Lila", "Sam"), "Arun", "Arun! His team wears red caps."),
            lost("dino", "Dinosaur book", "📗", "Who borrowed this book about dinosaurs?",
                listOf("Meera loves dinosaurs and visited the library on Monday.", "Kavin only reads comics."), owners("Meera", "Kavin", "Arun", "Lila", "Sam"), "Meera", "Meera — she loves dinosaurs and went to the library."),
            lost("bow", "Violin bow", "🎻", "Whose violin bow is this?",
                listOf("Kavin has violin lessons every Friday.", "Lila plays the drums.", "Today is Friday."), owners("Lila", "Kavin", "Sam", "Arun", "Meera"), "Kavin", "Kavin — it's Friday, his violin day."),
            lost("bottle", "Star bottle", "🍼", "Whose blue bottle with star stickers is this?",
                listOf("Lila puts star stickers on everything she owns.", "Sam's bottle is green.", "Arun's bottle has no stickers."), owners("Sam", "Arun", "Lila", "Meera", "Kavin"), "Lila", "Lila — stars on everything she owns!"),
            lost("boot", "Small football boot", "👟", "Whose size-3 football boot is this?",
                listOf("Arun and Sam both play football.", "Arun wears size 5.", "Sam wears size 3."), owners("Arun", "Sam", "Meera", "Kavin", "Lila"), "Sam", "Sam — both play football, but only Sam wears size 3."),
            lost("jumper", "Paint-splashed jumper", "🧥", "Whose jumper has blue paint on the sleeve?",
                listOf("In art class Lila and Kavin were painting.", "Kavin painted a green tree.", "Lila painted a blue sky.", "Meera wasn't in art class."), owners("Kavin", "Meera", "Lila", "Sam", "Arun"), "Lila", "Lila — she painted the blue sky."),
        )
        val (count, optionCount, clueCount) = when (age) {
            KindoraAge.TODDLER -> Triple(2, 2, 1)
            KindoraAge.EXPLORER -> Triple(3, 3, 2)
            KindoraAge.INVENTOR -> Triple(4, 4, 3)
            KindoraAge.CREATOR -> Triple(6, 5, 4)
        }
        val chosen = all.take(count).mapIndexed { i, sc ->
            val correct = sc.options.first { it.correct }
            val wrong = sc.options.filter { !it.correct }.take(optionCount - 1)
            val opts = (wrong + correct).sortedBy { (it.text.hashCode() + i * 13) and 0xFF }
            sc.copy(clues = sc.clues.take(clueCount), options = opts, next = null)
        }
        val linked = chosen.mapIndexed { i, sc -> sc.copy(next = chosen.getOrNull(i + 1)?.id) }
        return ChoiceSpec(linked, listOf("Read every clue. Cross out anyone a clue rules out.", "When two people could fit, look for the clue that tells them apart."))
    }

    // ================================================================================== L11 The Safe Street Mission

    fun safeStreet(age: KindoraAge): RouteSpec = when (age) {
        KindoraAge.TODDLER -> RouteSpec(listOf("S..T", "#=##", "T..G"), 0, listOf("Walk on the footpath to the white zebra stripes, then cross."))
        KindoraAge.EXPLORER -> RouteSpec(listOf("S..BB", ".B.TT", "##=##", "T...B", "BB..G"), 0,
            listOf("Never walk on the grey road. Find the zebra crossing.", "Cross at the stripes, then follow the footpath to the library."))
        KindoraAge.INVENTOR -> RouteSpec(listOf("S..B..", "BB.B.B", "##s###", "T....B", "####=#", "B....G"), 2,
            listOf("There are two roads: one with a traffic signal and one with a zebra crossing.", "At the signal, tap Wait until the walking light turns green."))
        KindoraAge.CREATOR -> RouteSpec(listOf("S...B..", "BB.....", "####s##", "......B", "..BBT.B", "#=###=#", "...B..G"), 2,
            listOf("Plan before you walk: one crossing leads to a dead end.", "Wait for green at the signal, and use the zebra crossing nearest the library."))
    }

    // ================================================================================== L12 The Food Rescue Kitchen

    private fun pair(id: String, label: String, emoji: String, target: String, why: String) = SortToken(id, label, emoji, target, why)

    fun foodRescue(age: KindoraAge): SortSpec {
        val pairs = listOf(
            pair("banana", "Very ripe bananas", "🍌", "bake", "Very ripe bananas are sweetest — perfect for banana bread or smoothies.") to SortBin("bake", "Bake banana bread", "🍞", YELLOW),
            pair("milk", "Open bottle of milk", "🥛", "fridge", "Milk spoils quickly when warm, so it must be kept in the fridge.") to SortBin("fridge", "Keep in the fridge", "❄️", BLUE),
            pair("spinach", "Wilting spinach", "🥬", "soup", "Soft spinach is still good to eat cooked — stir it into soup.") to SortBin("soup", "Cook into soup", "🍲", GREEN),
            pair("tins", "Extra tins we won't eat", "🥫", "foodbank", "Unopened tins we don't need can feed other families through a food bank.") to SortBin("foodbank", "Give to a food bank", "🤝", PURPLE),
            pair("peas", "Frozen peas", "🫛", "freezer", "Frozen food must stay frozen, so it goes back in the freezer.") to SortBin("freezer", "Keep in the freezer", "🧊", TEAL),
            pair("peels", "Carrot peels", "🥕", "compost", "Peels we can't eat can still become soil in the compost.") to SortBin("compost", "Compost", "🌱", GREEN),
            pair("bread", "Stale bread", "🥖", "toast", "Stale bread makes great toast or breadcrumbs.") to SortBin("toast", "Toast or breadcrumbs", "🥪", YELLOW),
            pair("rice", "Leftover cooked rice", "🍚", "cool", "Cooked rice should be cooled quickly, kept in the fridge and eaten within a day.") to SortBin("cool", "Cool fast, fridge, eat tomorrow", "⏱️", BLUE),
        ).take(age.pick(2, 4, 6, 8))
        val decoys = listOf(
            SortBin("bin", "Throw in the bin", "🗑️", CORAL),
            SortBin("counter", "Leave it on the counter", "🪟", GREY),
        ).take(age.pick(0, 0, 1, 2))
        val tokens = pairs.map { it.first }
        val bins = (pairs.map { it.second } + decoys).sortedBy { (it.id.hashCode() * 7) and 0xFF }
        return SortSpec(tokens, bins, listOf(
            "Ask: can we still eat it? If yes — store it right or cook it into something new.",
            "Fresh and frozen foods need the cold. Food we won't eat can go to people who need it.",
            "Throwing good food away is never the best choice.",
        ))
    }

    // ================================================================================== L13 The Energy Explorer

    fun energyExplorer(age: KindoraAge): BudgetSpec {
        val cold = BudgetNeed("cold", "Keep food cold", "🧊")
        val light = BudgetNeed("light", "Light for reading", "📖")
        val cool = BudgetNeed("cool", "Keep the room cool", "🌡️")
        val klass = BudgetNeed("class", "Online class", "💻")
        val fridge = BudgetOption("fridge", "Fridge", "🧊", 150, "cold", required = true, initiallyOn = true, note = "The fridge keeps food fresh and safe — it must stay on.")
        val hall = BudgetOption("hall", "Lights in the empty hall", "💡", 200, null, initiallyOn = true, wasteful = "Nobody is in the hall — those lights are wasting energy. Switch them off!")
        val led = BudgetOption("led", "LED reading lamp", "🔦", 10, "light", note = "LED bulbs give the same light for a fraction of the energy.")
        val oldLamp = BudgetOption("oldLamp", "Old-bulb reading lamp", "🕯️", 60, "light", initiallyOn = true, note = "An old bulb uses about six times more energy than an LED.")
        val tv = BudgetOption("tv", "TV showing to nobody", "📺", 120, null, initiallyOn = true, wasteful = "No one is watching the TV — switch it off.")
        val fan = BudgetOption("fan", "Ceiling fan", "🌀", 75, "cool", note = "A fan cools people for much less energy than an air conditioner.")
        val ac18 = BudgetOption("ac18", "Air conditioner at 18°C", "❄️", 1500, "cool", initiallyOn = true, wasteful = "18°C is colder than anyone needs and uses huge amounts of energy.")
        val ac24 = BudgetOption("ac24", "Air conditioner at 24°C", "🌬️", 900, "cool", note = "24°C is comfortable and uses less than 18°C — but still a lot.")
        val computer = BudgetOption("pc", "Computer for the online class", "💻", 200, "class", required = true, initiallyOn = true, note = "The class is happening now — the computer must stay on.")
        val chargers = BudgetOption("chargers", "Chargers with nothing attached", "🔌", 5, null, initiallyOn = true, wasteful = "Chargers plugged in with nothing charging still use a little energy. Unplug them!")
        val console = BudgetOption("console", "Game console on standby", "🎮", 15, null, initiallyOn = true, wasteful = "Standby still uses electricity. Switch it off at the plug.")
        return when (age) {
            KindoraAge.TODDLER -> BudgetSpec("watts", 200, "Energy target", listOf(cold, light), listOf(fridge, hall, led),
                listOf("Switch off the lights in the room where nobody is.", "Keep the fridge on and the reading lamp on."), switchMode = true)
            KindoraAge.EXPLORER -> BudgetSpec("watts", 300, "Energy target", listOf(cold, light, cool), listOf(fridge, hall, tv, led, fan),
                listOf("Things nobody is using are wasting energy.", "A fan can keep the room cool."), switchMode = true)
            KindoraAge.INVENTOR -> BudgetSpec("watts", 500, "Energy target", listOf(cold, light, cool, klass), listOf(fridge, hall, tv, led, fan, ac18, ac24, computer, chargers),
                listOf("Some things must stay on: food and the class.", "Compare the ways to cool the room — which uses least?", "Even small things like chargers count."), switchMode = true)
            KindoraAge.CREATOR -> BudgetSpec("watts", 450, "Energy target", listOf(cold, light, cool, klass), listOf(fridge, hall, tv, oldLamp, led, fan, ac18, ac24, computer, chargers, console),
                listOf("Keep what's needed, switch off what isn't, and swap for something that uses less.", "The old bulb and the LED give the same light.", "Add up the watts before you check."), switchMode = true)
        }
    }

    // ================================================================================== L14 The Weather Rescue

    fun weatherRescue(age: KindoraAge): SortSpec {
        val pairs = listOf(
            pair("rain", "Heavy rain", "🌧️", "umbrella", "In heavy rain, wear a raincoat, carry an umbrella and stay out of flood water.") to SortBin("umbrella", "Raincoat & umbrella; avoid flood water", "☔", BLUE),
            pair("heat", "Heatwave", "🥵", "water", "In a heatwave, drink plenty of water and stay in the shade.") to SortBin("water", "Drink water, stay in the shade", "💧", TEAL),
            pair("storm", "Thunderstorm", "⛈️", "indoors", "Lightning can strike tall things — go indoors, not under a tree.") to SortBin("indoors", "Go indoors, away from tall trees", "🏠", PURPLE),
            pair("cold", "Freezing cold", "🥶", "layers", "Warm layers, a hat and gloves keep body heat in.") to SortBin("layers", "Wear warm layers, hat & gloves", "🧣", CORAL),
            pair("wind", "Very strong wind", "💨", "tie", "Strong wind can throw loose things around — bring them inside or tie them down.") to SortBin("tie", "Bring in or tie down loose things", "🪢", GREY),
            pair("fog", "Thick fog", "🌫️", "bright", "In fog it's hard to see — walk slowly and wear something bright.") to SortBin("bright", "Walk slowly, wear bright clothes", "🦺", YELLOW),
            pair("uv", "Very strong sun (high UV)", "☀️", "sunscreen", "Strong UV burns skin — use sunscreen, a hat and sunglasses.") to SortBin("sunscreen", "Sunscreen, hat & sunglasses", "🧢", YELLOW),
            pair("cyclone", "Cyclone warning", "🌀", "kit", "In a cyclone warning, follow official advice and get the emergency kit ready.") to SortBin("kit", "Follow official advice; ready the emergency kit", "🎒", GREEN),
        ).take(age.pick(2, 4, 6, 8))
        val decoys = listOf(
            SortBin("swim", "Go swimming in the sea", "🏊", CORAL),
            SortBin("kite", "Fly a kite in a field", "🪁", GREY),
        ).take(age.pick(0, 0, 1, 2))
        return SortSpec(pairs.map { it.first }, (pairs.map { it.second } + decoys).sortedBy { (it.id.hashCode() * 11) and 0xFF }, listOf(
            "For each weather, ask: what could hurt us, and what keeps us safe?",
            "Lightning, flood water and strong wind are dangerous outdoors.",
            "Some actions are fun on a calm day but dangerous in bad weather.",
        ))
    }

    // ================================================================================== L15 The Community Garden

    fun communityGarden(age: KindoraAge): PathSpec = when (age) {
        KindoraAge.TODDLER -> PathSpec(listOf("T..B", "....", "...."), null, listOf("Tap the squares between the tank and the bed to build a channel."))
        KindoraAge.EXPLORER -> PathSpec(listOf("T...B", ".R...", "...R.", "B...."), null,
            listOf("Two beds: build one channel to each.", "Go around the rocks."))
        KindoraAge.INVENTOR -> PathSpec(listOf("..T...", "R.R.R.", "......", ".R..R.", "B...B."), 8,
            listOf("Only 8 channel pieces! Plan the shortest paths.", "Two channels can share the first pieces near the tank."))
        KindoraAge.CREATOR -> PathSpec(listOf("B.....B", ".R.R.R.", "...T...", "R.R.R.R", ".......", "...B..."), 11,
            listOf("Three beds, 11 pieces: count before you build.", "Go straight up through the gaps between the rocks, and straight down to the bottom bed."))
    }

    /** Known solutions (used by tests to prove each garden can be watered within its piece limit). */
    internal val gardenSolutions: Map<KindoraAge, Set<Int>> = mapOf(
        KindoraAge.TODDLER to setOf(1, 2),
        KindoraAge.EXPLORER to setOf(1, 2, 3, 5, 10),
        KindoraAge.INVENTOR to setOf(3, 9, 15, 21, 27, 20, 26, 25),
        KindoraAge.CREATOR to setOf(16, 9, 2, 1, 18, 11, 4, 5, 24, 31),
    )

    /** Known valid layouts for the construction levels (used by tests to prove every goal list can be met). */
    internal val placeSolutions: Map<Int, Map<KindoraAge, Map<Int, String>>> = mapOf(
        8 to mapOf(
            KindoraAge.TODDLER to mapOf(0 to "leaves", 1 to "beetles"),
            KindoraAge.EXPLORER to mapOf(0 to "leaves", 1 to "beetles", 2 to "dish"),
            KindoraAge.INVENTOR to mapOf(0 to "leaves", 1 to "beetles", 2 to "dish", 4 to "pond", 5 to "rocks", 7 to "insects"),
            KindoraAge.CREATOR to mapOf(0 to "leaves", 1 to "beetles", 2 to "dish", 4 to "pond", 5 to "logs", 6 to "insects", 8 to "flowers", 9 to "hotel", 10 to "pebbles"),
        ),
        17 to mapOf(
            KindoraAge.TODDLER to mapOf(0 to "house", 1 to "house", 2 to "park", 3 to "solar"),
            KindoraAge.EXPLORER to mapOf(0 to "house", 1 to "house", 3 to "flats", 4 to "park", 6 to "bus", 8 to "solar"),
            KindoraAge.INVENTOR to mapOf(0 to "house", 1 to "house", 2 to "school", 3 to "bus", 4 to "flats", 5 to "park", 7 to "solar", 11 to "wind"),
            KindoraAge.CREATOR to mapOf(0 to "house", 1 to "house", 2 to "school", 3 to "bus", 4 to "flats", 5 to "park", 6 to "bike", 7 to "hospital", 8 to "house", 9 to "recycle", 10 to "solar", 15 to "wind"),
        ),
    )

    // ================================================================================== L16 The Wildlife Detective

    private val animals = listOf("Owl", "Duck", "Hedgehog", "Squirrel", "Bat", "Rabbit", "Fox")

    private fun clueScene(id: String, title: String, emoji: String, clues: List<String>, answer: String, why: String) =
        ChoiceScene(id, title, emoji, "Which animal left these clues?", clues, options = animals.map { a ->
            if (a == answer) ChoiceOption(a, true, why) else ChoiceOption(a, false, "Check the clues — does a ${a.lowercase()} fit all of them?")
        })

    fun wildlifeDetective(age: KindoraAge): ChoiceSpec {
        val all = listOf(
            clueScene("owl", "Night calls", "🌙", listOf("“Hoo-hoo” calls at night.", "Grey pellets with tiny bones under a tall tree.", "Soft feathers on the ground."), "Owl", "An owl! Owls hunt at night and cough up pellets of fur and bones."),
            clueScene("duck", "Pond prints", "🦶", listOf("Webbed footprints in the mud by the pond.", "A quacking sound in the morning."), "Duck", "A duck! Webbed feet are made for paddling."),
            clueScene("hedgehog", "Night snuffles", "🌿", listOf("Snuffling in the bushes after dark.", "Slugs and beetles disappearing.", "A small trail through the leaves, no feathers or fur."), "Hedgehog", "A hedgehog! They snuffle about at night eating slugs and beetles."),
            clueScene("squirrel", "Chewed cones", "🌲", listOf("Pine cones nibbled down to the core.", "Seen racing up trees in the daytime.", "A bushy tail."), "Squirrel", "A squirrel! Squirrels are busy by day and nibble cones for their seeds."),
            clueScene("bat", "Dusk flier", "🌆", listOf("Flutters in zig-zags at dusk, catching insects.", "Hangs upside down to sleep in the day.", "Makes squeaks too high for most people to hear."), "Bat", "A bat! Bats hunt insects at night using echoes of their high squeaks."),
            clueScene("rabbit", "Garden nibbler", "🥬", listOf("Small round droppings in the grass.", "Lettuce nibbled at the edges.", "Holes dug into a grassy bank."), "Rabbit", "A rabbit! Rabbits graze on plants and dig burrows."),
            clueScene("fox", "Bin raider", "🗑️", listOf("Footprints like a small dog's, with four toes.", "Seen at night with a bushy red tail.", "A knocked-over rubbish bin."), "Fox", "A fox! Foxes look for food at night, even in towns."),
        )
        val (count, optionCount, clueCount) = when (age) {
            KindoraAge.TODDLER -> Triple(2, 2, 2)
            KindoraAge.EXPLORER -> Triple(3, 3, 2)
            KindoraAge.INVENTOR -> Triple(5, 4, 3)
            KindoraAge.CREATOR -> Triple(7, 5, 3)
        }
        val chosen = all.take(count).mapIndexed { i, sc ->
            val correct = sc.options.first { it.correct }
            // Older detectives get the look-alike animals as choices (owl vs bat, fox vs hedgehog...).
            val wrong = sc.options.filter { !it.correct }.sortedBy { (it.text.hashCode() xor (i * 977)) and 0xFF }.take(optionCount - 1)
            sc.copy(clues = sc.clues.take(clueCount), options = (wrong + correct).sortedBy { (it.text.hashCode() + i * 31) and 0xFF })
        }
        return ChoiceSpec(chosen.mapIndexed { i, sc -> sc.copy(next = chosen.getOrNull(i + 1)?.id) },
            listOf("Is the clue from the day or the night? That rules some animals out.", "Footprints, food and sounds together point to one animal."))
    }

    // ================================================================================== L17 The Future City Builder

    fun futureCity(age: KindoraAge): PlaceSpec {
        val house = PlaceItem("house", "Homes", "🏠", setOf("home"))
        val flats = PlaceItem("flats", "Flats", "🏢", setOf("home"), note = "Flats house many families on a small piece of land.")
        val park = PlaceItem("park", "Park", "🌳", setOf("park"), note = "Parks give clean air, shade and places to play.")
        val solar = PlaceItem("solar", "Solar panels", "☀️", setOf("clean"), note = "Solar panels make electricity from sunlight, with no smoke.")
        val wind = PlaceItem("wind", "Wind turbine", "🌬️", setOf("clean", "noisy"), note = "Wind turbines make clean electricity but hum and whoosh.")
        val coal = PlaceItem("coal", "Coal power plant", "🏭", emptySet(), harmful = "Coal power plants pollute the air and heat up the planet. Choose clean energy instead.")
        val bus = PlaceItem("bus", "Bus stop", "🚌", setOf("transport"), note = "One bus can carry the people of 40 cars.")
        val bike = PlaceItem("bike", "Bike lanes", "🚲", setOf("transport"), note = "Bikes are quiet, clean and healthy.")
        val metro = PlaceItem("metro", "Metro station", "🚇", setOf("transport"))
        val school = PlaceItem("school", "School", "🏫", setOf("school"))
        val hospital = PlaceItem("hospital", "Hospital", "🏥", setOf("hospital"))
        val recycling = PlaceItem("recycle", "Recycling centre", "♻️", setOf("recycling"))
        val carPark = PlaceItem("carpark", "Big car park", "🅿️", setOf("cars"), note = "Car parks take up lots of space.")
        val highway = PlaceItem("highway", "Six-lane highway", "🛣️", emptySet(), harmful = "A huge highway would cut the neighbourhood in two and bring noise and fumes.")
        fun needN(tag: String, n: Int, label: String, msg: String) = PlaceRule.Need(tag, n, label, msg)
        val homesNearPark = PlaceRule.Next("home", "park", "🏠 Homes next to a park", "Families should have a park right next door — move a park beside some homes.")
        return when (age) {
            KindoraAge.TODDLER -> PlaceSpec(3, 2, listOf(house, park, solar, coal), listOf(
                needN("home", 2, "🏠 2 homes", "Our city needs homes for two families."),
                needN("park", 1, "🌳 A park", "Every city needs a park!"),
                needN("clean", 1, "☀️ Clean energy", "How will the city get electricity without smoke?"),
            ), listOf("Place two homes, a park and the sun panels."))
            KindoraAge.EXPLORER -> PlaceSpec(3, 3, listOf(house, flats, park, solar, coal, bus, bike), listOf(
                needN("home", 3, "🏠 3 homes", "We need homes for at least three families."),
                needN("park", 1, "🌳 A park", "Add a park for clean air and play."),
                needN("clean", 1, "☀️ Clean energy", "Add clean energy."),
                needN("transport", 1, "🚌 A way to travel", "How will people get around without lots of cars?"),
                homesNearPark,
            ), listOf("Every goal is in the checklist.", "Put a park next to the homes."))
            KindoraAge.INVENTOR -> PlaceSpec(4, 3, listOf(house, flats, park, solar, wind, coal, bus, bike, school, carPark), listOf(
                needN("home", 3, "🏠 3 homes", "We need homes for at least three families."),
                needN("park", 1, "🌳 A park", "Add a park."),
                needN("clean", 2, "☀️ 2 clean energy", "The city needs two clean energy sources."),
                needN("transport", 1, "🚌 Transport", "Add a bus stop or bike lanes."),
                needN("school", 1, "🏫 A school", "Children need a school."),
                homesNearPark,
                PlaceRule.Next("school", "home", "🏫 School near homes", "Children should be able to walk to school — put it next to homes."),
                PlaceRule.Apart("noisy", "home", "🌬️ Turbines away from homes", "Wind turbines hum — keep them away from homes."),
            ), listOf("Plan the noisy things away from homes.", "Homes, a park and the school work best as neighbours."))
            KindoraAge.CREATOR -> PlaceSpec(4, 4, listOf(house, flats, park, solar, wind, coal, bus, bike, metro, school, hospital, recycling, carPark, highway), listOf(
                needN("home", 4, "🏠 4 homes", "We need homes for at least four families."),
                needN("park", 1, "🌳 A park", "Add a park."),
                needN("clean", 2, "☀️ 2 clean energy", "The city needs two clean energy sources."),
                needN("transport", 2, "🚌 2 transport", "Add two kinds of clean transport."),
                needN("school", 1, "🏫 School", "Add a school."),
                needN("hospital", 1, "🏥 Hospital", "Everyone needs a hospital nearby."),
                needN("recycling", 1, "♻️ Recycling", "Where will the city's recycling go?"),
                PlaceRule.AtMost("cars", 1, "🅿️ At most one car park", "Too many car parks waste space a city needs for homes and parks."),
                homesNearPark,
                PlaceRule.Next("school", "home", "🏫 School near homes", "Put the school next to homes."),
                PlaceRule.Next("transport", "school", "🚌 Transport at the school", "Children should reach school by bus or bike — put transport next to it."),
                PlaceRule.Apart("noisy", "home", "🌬️ Turbines away from homes", "Keep wind turbines away from homes."),
                PlaceRule.Apart("noisy", "school", "🌬️ Turbines away from school", "Keep wind turbines away from the school."),
            ), listOf("Sixteen squares, thirteen goals: sketch a plan first.", "Put the noisy turbines in a corner.", "Group homes, school, park and transport together."))
        }
    }

    // ================================================================================== L18 The Great Nature Mystery

    fun natureMystery(age: KindoraAge): ChoiceSpec {
        val observe = ChoiceScene("observe", "Step 1: Observe", "👀", "The frogs have gone from the pond. What should we do first?",
            options = listOfNotNull(
                ChoiceOption("Look closely at the pond and write down what we see", true, "Yes! Scientists start by observing carefully."),
                ChoiceOption("Decide a monster took them", false, "We need evidence, not guesses with nothing behind them."),
                if (age >= KindoraAge.EXPLORER) ChoiceOption("Buy new frogs and put them in", false, "New frogs would leave too — first we must find out what went wrong.") else null,
            ), next = "explain")
        val explain = ChoiceScene("explain", "Step 2: Explain", "🔎", "What could explain it?",
            clues = listOf("The water is cloudy with soapy bubbles.", "A drain from the car-washing area flows into the pond.", "The plants around the pond look healthy."),
            options = listOfNotNull(
                ChoiceOption("Soapy water from the drain is polluting the pond", true, "Good thinking! That idea fits all the clues."),
                ChoiceOption("The frogs went on holiday", false, "Funny — but it doesn't match the clues about the water."),
                if (age >= KindoraAge.INVENTOR) ChoiceOption("The plants are poisonous", false, "The clues say the plants look healthy — look at the water instead.") else null,
            ), next = "test")
        val test = ChoiceScene("test", "Step 3: Test", "🧪", "How can we check if our idea is right?",
            options = listOfNotNull(
                ChoiceOption("Test water near the drain and far from it, and compare", true, "Comparing two places is a fair test!"),
                ChoiceOption("Ask one friend what they think", false, "An opinion isn't a test. We need evidence from the pond."),
                if (age == KindoraAge.CREATOR) ChoiceOption("Pour in more soap to see what happens", false, "That would harm the pond even more. A test must not cause damage.") else null,
            ), next = "result")
        val result = ChoiceScene("result", "Step 4: Results", "📊", "The water near the drain is much dirtier than the water far away. What does that tell us?",
            options = listOf(
                ChoiceOption("The drain is the likely cause", true, "Yes — the evidence supports our idea."),
                ChoiceOption("Nothing at all", false, "A big difference between the two places is important evidence."),
                ChoiceOption("The test was a waste of time", false, "The test gave us real evidence — that's never a waste."),
            ), next = "act")
        val act = ChoiceScene("act", "Act", "🌱", "What should we do now?",
            options = listOfNotNull(
                ChoiceOption("Ask people to wash cars on the grass or at a car wash, and plant reeds to clean the water", true, "Brilliant! Stopping the pollution and helping the pond heal brings frogs back."),
                ChoiceOption("Fill the pond with sand", false, "Then no animal could live there at all."),
                if (age >= KindoraAge.EXPLORER) ChoiceOption("Put up a sign saying “No frogs”", false, "A sign doesn't stop the soapy water.") else null,
            ), next = if (age == KindoraAge.CREATOR) "monitor" else null)
        val monitor = ChoiceScene("monitor", "Step 6: Check it worked", "📅", "How will we know our plan worked?",
            options = listOf(
                ChoiceOption("Test the water and count the frogs every month", true, "Scientists keep checking. When the frogs return, we'll know!"),
                ChoiceOption("Assume it worked", false, "Without checking, we can't be sure."),
                ChoiceOption("Never visit the pond again", false, "We'd never find out if the frogs came back."),
            ))
        val scenes = when (age) {
            KindoraAge.TODDLER -> listOf(observe.copy(next = "act"), act.copy(title = "Step 2: Act"))
            KindoraAge.EXPLORER -> listOf(observe, explain.copy(next = "act"), act.copy(title = "Step 3: Act"))
            KindoraAge.INVENTOR -> listOf(observe, explain, test.copy(next = "act"), act.copy(title = "Step 4: Act"))
            KindoraAge.CREATOR -> listOf(observe, explain, test, result, act.copy(title = "Step 5: Act"), monitor)
        }
        return ChoiceSpec(scenes, listOf("Scientists observe first, then explain, then test, then act.", "A good explanation fits every clue."))
    }

    // ================================================================================== L19 The Planet Balance Challenge

    fun planetBalance(age: KindoraAge): SimSpec {
        val farms = SimControl("farms", "Farms", "🌾", 0, 5, 1, "")
        val forests = SimControl("forests", "Forests", "🌳", 0, 5, 1, "")
        val clean = SimControl("clean", "Solar & wind", "☀️", 0, 5, 0, "")
        val coal = SimControl("coal", "Coal power", "🏭", 0, 5, 3, "")
        val factories = SimControl("factories", "Factories", "⚙️", 0, 5, 1, "")
        fun m(id: String, label: String, emoji: String, base: Int, fx: Map<String, Int>, min: Int, max: Int, scale: Int, low: String, high: String) =
            SimMeter(id, label, emoji, base, fx, min, max, scale, low, high)
        return when (age) {
            KindoraAge.TODDLER -> SimSpec(listOf(farms, forests), listOf(
                m("food", "Food", "🍎", 0, mapOf("farms" to 2), 4, 8, 10, "People are hungry — add farms.", "That's more food than we need; farms take land from nature."),
                m("nature", "Nature", "🦋", 0, mapOf("forests" to 2), 4, 8, 10, "Animals need more forests.", "So many forests there's little room left for anything else."),
            ), listOf("Add farms for food and forests for animals."), "Check the planet")
            KindoraAge.EXPLORER -> SimSpec(listOf(farms, forests), listOf(
                m("food", "Food", "🍎", 0, mapOf("farms" to 2), 6, 8, 10, "People need more food — add a farm.", "Too many farms — they use land animals need."),
                m("nature", "Nature", "🦋", 2, mapOf("forests" to 2, "farms" to -1), 4, 8, 12, "Farms took the animals' land — add forests.", "Lovely forests! But leave some room for food."),
            ), listOf("Farms make food but take land from nature.", "Plant forests to make room for wildlife again."), "Check the planet")
            KindoraAge.INVENTOR -> SimSpec(listOf(farms, forests, clean, coal), listOf(
                m("food", "Food", "🍎", 0, mapOf("farms" to 2), 6, 8, 10, "People need more food.", "Too many farms."),
                m("nature", "Nature", "🦋", 2, mapOf("forests" to 2, "farms" to -1), 4, 8, 12, "Nature needs more forests.", "Leave room for farms and energy too."),
                m("energy", "Energy", "⚡", 0, mapOf("clean" to 2, "coal" to 3), 6, 8, 15, "People need more energy.", "More energy than needed — wasteful."),
                m("air", "Clean air", "💨", 6, mapOf("forests" to 1, "coal" to -3), 6, 12, 12, "The air is smoky. Coal burns and pollutes — swap it for solar and wind.", "Super clean air!"),
            ), listOf("Coal makes energy but dirties the air.", "Solar and wind make energy with clean air.", "Forests clean the air too."), "Check the planet")
            KindoraAge.CREATOR -> SimSpec(listOf(farms, forests, clean, coal, factories), listOf(
                m("food", "Food", "🍎", 0, mapOf("farms" to 2), 6, 8, 10, "People need more food.", "Too many farms."),
                m("nature", "Nature", "🦋", 2, mapOf("forests" to 2, "farms" to -1, "factories" to -1), 4, 8, 12, "Farms and factories took the wild land — add forests.", "Leave room for people's needs too."),
                m("energy", "Spare energy", "⚡", 0, mapOf("clean" to 2, "coal" to 3, "factories" to -1), 5, 8, 15, "Factories use energy — make more, cleanly.", "More energy than needed — wasteful."),
                m("air", "Clean air", "💨", 6, mapOf("forests" to 1, "coal" to -3, "factories" to -1), 5, 12, 12, "The air is smoky — fewer coal plants and factories, more forests.", "Super clean air!"),
                m("jobs", "Jobs", "👷", 0, mapOf("farms" to 1, "factories" to 2, "clean" to 1), 8, 12, 15, "People need jobs — factories, farms and clean energy all create them.", "More jobs than people!"),
                m("land", "Free land", "🗺️", 14, mapOf("farms" to -1, "forests" to -1, "factories" to -1, "clean" to -1, "coal" to -1), 0, 14, 14, "We've used more land than the planet has. Something must give.", ""),
            ), listOf("Every choice helps one meter and costs another — look for the trade-offs.", "Clean energy gives jobs and power without smoke.", "Land is limited: count it before you add more."), "Check the planet")
        }
    }

    // ================================================================================== L20 Pip's World of Tomorrow

    fun worldOfTomorrow(age: KindoraAge): List<Pair<String, KindoraPuzzle>> {
        fun festivalToken(id: String, label: String, emoji: String, target: String, why: String) = SortToken(id, label, emoji, target, why)
        val simple = age == KindoraAge.TODDLER
        val festival = listOf(
            festivalToken("flyer", "Paper flyer", "📄", if (simple) "recycle" else "paper", "A flyer is paper — recycle it with paper."),
            festivalToken("crust", "Pizza crusts", "🍕", "compost", "Leftover food goes to the compost."),
            festivalToken("bottle", "Water bottle", "🧴", if (simple) "recycle" else "plastic", "A plastic bottle is recycled with plastics."),
            festivalToken("can", "Drink can", "🥫", if (simple) "recycle" else "plastic", "Cans are recycled with plastic and metal."),
            festivalToken("corn", "Corn cob", "🌽", "compost", "A corn cob is food waste — compost it."),
            festivalToken("box", "Cardboard box", "📦", if (simple) "recycle" else "paper", "Cardboard is recycled with paper."),
            festivalToken("glass", "Glass bottle", "🍾", if (age >= KindoraAge.INVENTOR) "glass" else "plastic", if (age >= KindoraAge.INVENTOR) "Glass has its own bin." else "Glass goes with the bottles here."),
            festivalToken("battery", "Torch battery", "🔋", "special", "Batteries go to the special drop-off — never a normal bin."),
            festivalToken("leaves", "Party leaf plates", "🍃", "compost", "Plates made of leaves are natural, so they can be composted."),
        ).take(age.pick(3, 5, 7, 9))
        val bins = buildList {
            if (simple) add(SortBin("recycle", "Recycling", "♻️", BLUE)) else { add(SortBin("plastic", "Plastic & metal", "🥫", BLUE)); add(SortBin("paper", "Paper & card", "📄", YELLOW)) }
            add(SortBin("compost", "Compost", "🌱", GREEN))
            if (age >= KindoraAge.INVENTOR) add(SortBin("glass", "Glass", "🍾", TEAL))
            if (age == KindoraAge.CREATOR) add(SortBin("special", "Battery drop-off", "⚠️", CORAL))
        }
        val sort = KindoraPuzzle.Sort(SortSpec(festival, bins, listOf("Sort by what it's made of, just like in the park.")), SortScene.PARK)

        val plant = SequenceSpec(
            steps = listOf(
                SeqStep("dig", "Dig a hole", "🕳️", "First, dig a hole as deep as the roots."),
                SeqStep("place", "Place the young tree in it", "🌱", "Stand the tree straight in the hole."),
                SeqStep("fill", "Fill the hole with soil", "🪏", "Fill in the soil and press it gently around the roots."),
                SeqStep("water", "Water it well", "💧", "A good drink helps the roots settle in."),
                SeqStep("mulch", "Spread mulch around it", "🍂", "Mulch keeps the soil damp and cool — the tree is planted!"),
            ).take(age.pick(3, 3, 4, 5)),
            distractors = listOf(SeqStep("concrete", "Cover the soil with concrete", "🧱", "Concrete would stop water and air reaching the roots.")).take(if (age == KindoraAge.CREATOR) 1 else 0),
            hints = listOf("You can't put a tree in before there's a hole for it."),
        )
        val council = ChoiceSpec(
            listOf(
                ChoiceScene("project", "The town's big choice", "🏛️", "The town has money for one project. Which helps people AND the planet most?",
                    options = listOfNotNull(
                        ChoiceOption("Solar panels on the school roof", true, "Clean energy for years — and the children learn how it works!", next = if (age >= KindoraAge.EXPLORER) "river" else null),
                        ChoiceOption("A giant car park", false, "More cars means more traffic and fumes."),
                        if (!simple) ChoiceOption("A bigger rubbish dump", false, "Better to make less rubbish than to store more.") else null,
                    )),
                ChoiceScene("river", "The factory's offer", "🏭", "A factory offers money if it can pour its waste into the river. What should the town say?",
                    options = listOf(
                        ChoiceOption("Yes — the money is useful", false, "The river's fish and the town's water would be harmed for years."),
                        ChoiceOption("No — and help the factory find a way to recycle its waste", true, "A healthy river and a cleaner factory — everyone wins!", next = if (age >= KindoraAge.INVENTOR) "club" else null),
                        ChoiceOption("Only on weekends", false, "Pollution on weekends still pollutes."),
                    )),
                ChoiceScene("club", "Children want to help", "🙋", "Children ask how they can help their town every week.",
                    options = listOf(
                        ChoiceOption("Start a weekly clean-up and kindness club", true, "Small helpful actions every week add up to a better world!", next = if (age == KindoraAge.CREATOR) "promise" else null),
                        ChoiceOption("Wait until they're grown up", false, "You can help right now, at any age."),
                        ChoiceOption("Leave it to Pip", false, "Pip can't do it alone — it takes all of us!"),
                    )),
                ChoiceScene("promise", "Pip's promise", "✨", "What is the most important thing Pip has learned?",
                    options = listOf(
                        ChoiceOption("Every helpful choice, big or small, adds up", true, "Yes! Together, our choices build the world of tomorrow."),
                        ChoiceOption("Only big inventions matter", false, "Big ideas help, but small daily choices matter just as much."),
                        ChoiceOption("It's too late to change anything", false, "It's never too late. Every choice from today counts."),
                    )),
            ).take(age.pick(1, 2, 3, 4)),
            listOf("Choose what helps people and the planet together."),
        )
        return when (age) {
            KindoraAge.TODDLER -> listOf("Sort the festival rubbish" to sort, "Make the big choice" to KindoraPuzzle.Choice(council))
            else -> listOf("Sort the festival rubbish" to sort, "Plant a tree for tomorrow" to KindoraPuzzle.Sequence(plant), "Make the big choices" to KindoraPuzzle.Choice(council))
        }
    }
}
