package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.engine.Comfort

// The only band the redesign keeps. Its fights can be typed without the band name.
private const val HOME_BAND = "greycloaks"
private const val DEFAULT_FIGHTS = 1000
private const val DEFAULT_GRID_FIGHTS = 200   // about 7 points either way, enough to tell good plans from bad
private const val DEFAULT_TOP = 15

private val SETUP_OPTIONS = setOf(
    "level", "luck", "food", "warmth", "relic", "gear", "add-in", "potency", "hope", "bad-blood", "wound-poison", "pipe", "skills", "missing", "fighter", "health", "drain", "hit", "hit-every", "armor", "growth", "breaks-at", "cold", "poison", "poison-spreads", "blood", "charge", "charge-at", "charge-every", "seconds", "fights", "seed"
)
private val GRID_OPTIONS = SETUP_OPTIONS - "food" + setOf("grade", "top")

val HELP = """
    HearthCraft fight simulator. Runs the game's own fight engine on the game's own data.

      list                 Every fight and dish, with the names to type
      fight NAME           Run one fight many times and print the win rate
      grid NAME            Try every food plan and print the best and worst
      serve                Open the simulator as a web page

    For fight and grid:
      --level 5            The band's level (normally the fight's own level)
      --luck 7             Their levels rolled the way one playthrough's might be. Another number is another
                           playthrough. Normally they're exactly average
      --fighter melee      The melee Fighter (normally ranged)
      --warmth fine        Everyone has Warmth of this quality. For some of them:
                           --warmth keeper=fine,captain=pristine
      --relic warden=barrow_blade_warden,fighter=barrow_bow,keeper=barrow_runes,captain=barrow_blade
                           Who carries a relic
      --gear warden=mountain:superb,fighter=wood:fine
                           Who wears both pieces of a set
      --add-in keeper=dark_honey,captain=marrow_bone
                           What's in their meals from the spice shelf
      --potency 80         Everyone drank a draught against armor. 80 gets through all of it. For some of them:
                           --potency fighter=80,warden=80
      --hope 0.67          Everyone drank a draught that holds back this share of the dread, or only some of them
      --bad-blood warden=0.4
                           Who drank the bad blood draught, and how much of their health starts poisoned
      --wound-poison 0.05  How much more of it each blow poisons, for whoever drank it. The game's draught is 0.7 and 0.05
      --skills fighter=harder_hits+bleeding
                           The skills they've chosen, whatever their level
      --pipe keeper=last_light,fighter=hope
                           What's in their pipes: ${Comfort.entries.joinToString { it.name.lowercase() }}
      --missing captain    Who stays home, separated by commas
      --fights 1000        How many fights to run
      --seed 1             Same seed, same results
      --health, --drain, --hit, --hit-every, --armor
                           Try different enemy numbers
      --growth 10          How much harder it hits each minute, in percent
      --breaks-at 40       The percent of health a Fend off enemy gives up at
      --cold 35            How much the cold slows anyone without Warmth, in percent
      --poison 25          How much poison each blow that lands leaves in them
      --blood 40           How much health it gets back for each point a blow takes
      --poison-spreads 0.5 How much more of it there is each second until it's healed, in percent
      --charge 300         One hit on everyone at once, this big
      --charge-at 40       When the charge comes, in seconds
      --charge-every 180   And how long until each one after it
      --seconds 900        How long the fight can last. Players see it at three times speed

    For fight:
      --food warden=spiced_mutton_roast:fine,fighter=buttered_trout:pristine
                           Quality is crude, common, fine, superb or pristine. Anyone left out goes hungry.

    For grid:
      --grade fine         How well they're cooked
      --top 15             How many plans to print

    For serve:
      --port 8770
""".trimIndent()

/** Turns "NAME --level 5" into a name and a set of options. */
class Options(args: List<String>) {
    val name: String? = args.firstOrNull()?.takeIf { !it.startsWith("--") }
    private val values: Map<String, String> = (if (name == null) args else args.drop(1)).chunked(2).associate { pair ->
        val option = pair.first()
        if (!option.startsWith("--")) throw BadSetup("I don't understand \"$option\".")
        if (args.count { it == option } > 1) throw BadSetup("$option is there twice.")
        if (pair.size < 2 || pair[1].startsWith("--")) throw BadSetup("$option needs a value after it.")
        option.removePrefix("--") to pair[1]
    }

    fun allowOnly(known: Set<String>) {
        val unknown = values.keys.firstOrNull { it !in known } ?: return
        throw BadSetup("--$unknown isn't an option here. Try: ${known.joinToString { "--$it" }}.")
    }

    fun text(option: String): String? = values[option]
    fun int(option: String): Int? = values[option]?.let { it.toIntOrNull() ?: throw BadSetup("--$option needs a whole number, not \"$it\".") }
    fun float(option: String): Float? = values[option]?.let { it.toFloatOrNull() ?: throw BadSetup("--$option needs a number, not \"$it\".") }
    fun list(option: String): List<String> = values[option]?.split(",").orEmpty()
}

fun runCli(data: GameData, args: List<String>): String {
    val options = Options(args.drop(1))
    return when (val command = args.firstOrNull()) {
        null, "help", "--help" -> HELP
        "list" -> listText(data)
        "fight" -> {
            options.allowOnly(SETUP_OPTIONS)
            val setup = readSetup(data, options)
            val seed = options.int("seed") ?: 1
            val summary = runMany(prepare(data, setup), options.int("fights") ?: DEFAULT_FIGHTS, seed.toLong())
            fightText(data, setup, summary, seed)
        }
        "grid" -> {
            options.allowOnly(GRID_OPTIONS)
            val setup = readSetup(data, options)
            val grade = readGrade(options.text("grade") ?: "fine")
            val seed = options.int("seed") ?: 1
            val fights = options.int("fights") ?: DEFAULT_GRID_FIGHTS
            val top = options.int("top") ?: DEFAULT_TOP
            if (top < 1) throw BadSetup("--top has to be at least 1.")
            val plans = planGrid(data, setup, grade, fights, seed.toLong())
            gridText(data, setup, plans, grade, top, seed)
        }
        else -> throw BadSetup("I don't know \"$command\". Try list, fight, grid or serve.")
    }
}

fun readSetup(data: GameData, options: Options): FightSetup {
    val name = options.name ?: throw BadSetup("Say which fight, like: fight wolves. \"list\" shows them all.")
    val fight = data.fights.find { it.id == name || it.id == "${HOME_BAND}_$name" }
        ?: throw BadSetup("There's no fight called \"$name\". \"list\" shows them all.")
    val meals = options.list("food").map(::readMeal)
    val fedTwice = meals.groupBy { it.first }.entries.firstOrNull { it.value.size > 1 }
    if (fedTwice != null) throw BadSetup("The ${fedTwice.key} has two dishes. It's one each.")
    val missing = options.list("missing").toSet()
    return FightSetup(
        fightId = fight.id,
        level = options.int("level") ?: fight.recLevel,
        luck = options.int("luck")?.toLong(),
        food = meals.toMap(),
        warmth = readWarmth(options.list("warmth"), rolesIn(data, fight.bandId) - missing),
        relics = options.list("relic").associate(::readRelic),
        gear = options.list("gear").associate(::readMeal),
        addIns = options.list("add-in").associate(::readAddIn),
        potency = readStrengths(options.list("potency"), rolesIn(data, fight.bandId) - missing),
        hope = readStrengths(options.list("hope"), rolesIn(data, fight.bandId) - missing),
        badBlood = readStrengths(options.list("bad-blood"), rolesIn(data, fight.bandId) - missing),
        woundPoison = options.float("wound-poison") ?: 0f,
        pipes = options.list("pipe").associate { readChoice(it, "Pipes look like keeper=last_light", Comfort.entries) },
        skills = options.list("skills").associate(::readSkills),
        missing = missing,
        fighterBuild = options.text("fighter") ?: "ranged",
        changes = EnemyChanges(
            resolve = options.int("health"),
            drain = options.float("drain"),
            spike = options.float("hit"),
            spikeIntervalSec = options.int("hit-every"),
            physMitPct = options.float("armor"),
            growthPctPerMin = options.float("growth"),
            breaksAtPct = options.float("breaks-at"),
            durationSec = options.int("seconds"),
            cold = options.int("cold"),
            poison = options.float("poison"),
            poisonSpreadsPct = options.float("poison-spreads"),
            takesBlood = options.float("blood"),
            charge = options.float("charge"),
            chargeAtSec = options.int("charge-at"),
            chargeEverySec = options.int("charge-every")
        )
    )
}

/** "keeper=last_light" */
private fun <T : Enum<T>> readChoice(text: String, example: String, choices: List<T>): Pair<String, T> {
    val choice = choices.find { it.name.lowercase() == text.substringAfter("=", missingDelimiterValue = "") }
        ?: throw BadSetup("$example, not \"$text\". There's: ${choices.joinToString { it.name.lowercase() }}.")
    return text.substringBefore("=") to choice
}

/** "fighter=harder_hits+bleeding" */
private fun readSkills(text: String): Pair<String, Set<String>> {
    val chosen = text.substringAfter("=", missingDelimiterValue = "").split("+").filter { it.isNotEmpty() }.toSet()
    if (chosen.isEmpty()) throw BadSetup("Skills look like fighter=harder_hits+bleeding, not \"$text\".")
    return text.substringBefore("=") to chosen
}

private fun readMeal(text: String): Pair<String, Meal> {
    val role = text.substringBefore("=")
    val meal = text.substringAfter("=", missingDelimiterValue = "")
    if (meal.isEmpty()) throw BadSetup("Food looks like warden=spiced_mutton_roast:fine, not \"$text\".")
    return role to Meal(meal.substringBefore(":"), readGrade(meal.substringAfter(":", missingDelimiterValue = "fine")))
}

private fun readRelic(text: String): Pair<String, String> {
    if ("=" !in text) throw BadSetup("A relic looks like captain=barrow_blade, not \"$text\".")
    return text.substringBefore("=") to text.substringAfter("=")
}

private fun readAddIn(text: String): Pair<String, String> {
    if ("=" !in text) throw BadSetup("An add-in looks like keeper=dark_honey, not \"$text\".")
    return text.substringBefore("=") to text.substringAfter("=")
}

/** Either one quality for everyone going, or a quality for each person named. */
private fun readWarmth(parts: List<String>, going: List<String>): Map<String, Grade> {
    val everyone = parts.singleOrNull()?.takeIf { "=" !in it }
    if (everyone != null) return going.associateWith { readGrade(everyone) }
    return parts.associate { it.substringBefore("=") to readGrade(it.substringAfter("=")) }
}

/** Either one strength for everyone going, or a strength for each person named. */
private fun readStrengths(parts: List<String>, going: List<String>): Map<String, Float> {
    fun strength(text: String) = text.toFloatOrNull() ?: throw BadSetup("\"$text\" isn't a number.")
    val everyone = parts.singleOrNull()?.takeIf { "=" !in it }
    if (everyone != null) return going.associateWith { strength(everyone) }
    return parts.associate { it.substringBefore("=") to strength(it.substringAfter("=")) }
}

private fun readGrade(text: String): Grade =
    Grade.entries.find { it.name.equals(text, ignoreCase = true) }
        ?: throw BadSetup("\"$text\" isn't a quality. Use ${Grade.entries.joinToString { it.name.lowercase() }}.")
