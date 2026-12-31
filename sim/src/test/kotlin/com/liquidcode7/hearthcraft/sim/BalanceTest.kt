package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.SkillColor
import com.liquidcode7.hearthcraft.engine.EncounterEngine
import com.liquidcode7.hearthcraft.engine.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

// Neighboring qualities can be a point apart near 100%. This many fights keeps luck
// from putting them in the wrong order.
private const val FIGHTS = 3000
private const val COMPANIES = 20
private const val ARRIVING = 10         // about the level they are when they first get to the Lone-lands
private const val FOCUS_DRAUGHT = 40f     // the same as in draughts.json
private const val BAD_BLOOD = 0.7f         // both from draughts.json
private const val WOUND_POISON = 0.05f

/** Better food and better draughts have to help, using the real fights and dishes. */
class BalanceTest {
    // A dish suited to each person's job. Good everywhere but a Hold, which wants stew.
    private val dishFor = mapOf(
        "warden" to "spiced_mutton_roast", "fighter" to "buttered_trout",
        "keeper" to "mushroom_supper", "captain" to "mushroom_supper"
    )

    private fun winRate(fightId: String, level: Int, grade: Grade, potency: Float = 0f, changes: EnemyChanges = EnemyChanges(),
                        dishes: Map<String, String> = dishFor): Float {
        val setup = FightSetup(fightId, level, dishes.mapValues { Meal(it.value, grade) }, potency = dishes.mapValues { potency }, changes = changes)
        return runMany(prepare(realData, setup), FIGHTS, seed = 0).winPct
    }

    private fun assertNeverDrops(what: String, rates: List<Float>) =
        assertTrue("$what should never lower the win rate: $rates", rates.zipWithNext().all { (worse, better) -> better >= worse })

    @Test
    fun `better cooking helps against the neekerbreekers`() =
        assertNeverDrops("Better cooking", Grade.entries.map { winRate("greycloaks_neekerbreekers", 1, it, dishes = dishFor.mapValues { "spiced_mutton_roast" }) })

    @Test
    fun `better cooking helps against the wolves`() =
        assertNeverDrops("Better cooking", Grade.entries.map { winRate("greycloaks_wolves", 3, it) })

    @Test
    fun `better cooking helps against the wolf-master`() =
        assertNeverDrops("Better cooking", Grade.entries.map { winRate("greycloaks_wolf_master", 7, it) })

    @Test
    fun `a stronger draught helps against armor`() {
        // No fight the player can reach has much armor yet, so put some on the wolf-master.
        val armored = EnemyChanges(physMitPct = 50f)
        val rates = listOf(0f, 45f, 65f).map { winRate("greycloaks_wolf_master", 7, Grade.PRISTINE, it, armored) }
        assertNeverDrops("A stronger draught", rates)
        assertTrue("it should matter: $rates", rates.last() > rates.first() + 5f)
    }

    private val warmForAll = dishFor.mapValues { Grade.FINE }

    @Test
    fun `the barrow is nearly always lost without Warmth, and better Warmth helps`() {
        fun rate(meals: Grade, warmth: Map<String, Grade>): Float {
            val food = dishFor.keys.zip(fightsHard.toList()).associate { (role, dish) -> role to Meal(dish, meals) }
            return runMany(prepare(realData, FightSetup("greycloaks_barrow_wight", 8, food, warmth)), FIGHTS, seed = 0).winPct
        }
        assertTrue("no Warmth", rate(Grade.FINE, emptyMap()) < 5f)
        assertTrue("fine cooking doesn't make up for it", rate(Grade.PRISTINE, emptyMap()) < 20f)
        assertTrue("half the band warm", rate(Grade.FINE, warmForAll.filterKeys { it in listOf("fighter", "captain") }) in 10f..45f)
        assertNeverDrops("Better Warmth", Grade.entries.map { grade -> rate(Grade.FINE, dishFor.mapValues { grade }) })
    }

    /** What everyone ate, in the order Warden, Fighter, Keeper, Captain. Everyone has Warmth, which only matters in the barrow. */
    private fun winRate(fight: String, vararg dishes: String): Float {
        val data = findFight(realData, "greycloaks_$fight")
        val food = dishFor.keys.zip(dishes.toList()).associate { (role, dish) -> role to Meal(dish, Grade.FINE) }
        return runMany(prepare(realData, FightSetup(data.id, data.recLevel, food, warmth = warmForAll)), FIGHTS, seed = 0).winPct
    }

    private val fightsHard = arrayOf("boar_with_apples", "buttered_trout", "mushroom_supper", "boar_with_apples")
    private val aMix = arrayOf("boar_with_apples", "buttered_trout", "spiced_mutton_roast", "mushroom_supper")
    private val stewForAll = Array(4) { "spiced_mutton_roast" }

    @Test
    fun `being short-handed never helps, and going without the Captain is nearly always the end`() {
        fun rate(level: Int, missing: String?, grade: Grade = Grade.FINE): Float {
            val food = dishFor.keys.filter { it != missing }.associateWith { Meal("spiced_mutton_roast", grade) }
            val setup = FightSetup("greycloaks_neekerbreekers", level, food, missing = setOfNotNull(missing))
            return runMany(prepare(realData, setup), FIGHTS, seed = 0).winPct
        }
        val everyone = rate(level = 1, missing = null)
        for (role in dishFor.keys - "fighter") assertTrue("without the $role", rate(level = 1, missing = role) < everyone - 5f)
        // This fight is about lasting, so the Fighter is hardly missed. Wes is fine with that, and with the 45% below (26 December 2026).
        assertTrue("without the fighter", rate(level = 1, missing = "fighter") < everyone)
        assertTrue("hopeless at first", rate(level = 1, missing = "captain") < 4f)
        assertTrue("never a safe bet, even at the very best", rate(level = 10, missing = "captain", Grade.PRISTINE) in 1f..50f)
    }

    @Test
    fun `losing the Captain partway through usually loses the fight`() {
        // The Wolf-Master is kinder about a short fall, and Wes is fine with that (25 December 2026). So are 33% for the Wolves, 35% for the Barrow-wight (26 December), and 51% for the Wolf-Master (27 December).
        for ((id, most) in mapOf("wolves" to 34f, "wolf_master" to 51f, "barrow_wight" to 37f)) {
            val fight = findFight(realData, "greycloaks_$id")
            val food = dishFor.mapValues { Meal(it.value, Grade.FINE) }
            val ready = prepare(realData, FightSetup(fight.id, fight.recLevel, food, warmth = warmForAll))
            val lostHim = (1L..FIGHTS).map { EncounterEngine.resolve(ready.stage, ready.party, it, recordTicks = false) }
                .filter { it.captainDownSec > 20 }
            val won = 100f * lostHim.count { it.outcome == Outcome.VICTORY } / lostHim.size
            assertTrue("$id was still won $won% of ${lostHim.size}", won in 1f..most)
        }
    }

    @Test
    fun `each type of fight wants a different meal plan`() {
        // The design's targets with Fine food: the right plan wins about 70%, a wrong one under 25%.
        // The barrow is a whole trip, so TripTest checks it. The old wight is parked and nobody can reach him.
        fun check(fight: String, plan: Array<String>, expected: ClosedFloatingPointRange<Float>) =
            winRate(fight, *plan).let { assertTrue("$fight won $it, expected $expected", it in expected) }
        // The first fight is only bugs, so the right meals nearly always win it. The wrong ones still usually lose (Wes, 26 December 2026).
        check("neekerbreekers", stewForAll, 90f..100f)   // 91% is fine (Wes, 27 December 2026)
        check("neekerbreekers", fightsHard, 10f..48f)   // 21% since flat food. It was 39%
        check("wolves", aMix, 65f..89f)         // 88.6% is fine (Wes, 26 December 2026)
        check("wolves", stewForAll, 0f..29f)    // about 28% is fine (Wes, 26 December 2026)
    }

    /** A spread of ways to spend the points they have at [level]: two or three in one color, and the rest in another. */
    private fun companies(level: Int): List<Map<String, Set<String>>> {
        val points = realData.skills.pointsAt(level)
        val random = Random(1)
        return List(COMPANIES) { i ->
            dishFor.keys.associateWith { role ->
                val (most, next) = realData.skills.of(role)!!.colors.shuffled(random)
                fun side(color: SkillColor) = listOf(color.first) + if (random.nextBoolean()) color.left else color.right
                val inFirst = 2 + i % 2
                (side(most).take(inFirst) + side(next).take(points - inFirst)).map { it.id }.toSet()
            }
        }
    }

    private fun skilledWinRate(fight: String, vararg dishes: String): Float = skilledWinRate(fight, Grade.FINE, dishes.toList())

    private fun skilledWinRate(fight: String, grade: Grade, dishes: List<String>, level: Int = findFight(realData, "greycloaks_$fight").recLevel, armor: Float? = null, potency: Map<String, Float> = emptyMap(), extra: String? = null): Float {
        val food = dishFor.keys.zip(dishes).associate { (role, dish) -> role to Meal(dish, grade) }
        return companies(level).map { skills ->
            val setup = FightSetup("greycloaks_$fight", level, food, skills = skills, potency = potency, changes = EnemyChanges(physMitPct = armor),
                addIns = if (extra == null) emptyMap() else food.mapValues { extra })
            runMany(prepare(realData, setup), FIGHTS / COMPANIES, seed = 0).winPct
        }.average().toFloat()
    }

    private val forLight = listOf("grouse_and_burdock", "hare_and_bilberries", "hazelnut_dumplings", "hazelnut_dumplings")

    /** Against the goblins, with the focus draught for the Fighter or for nobody. */
    private fun goblins(grade: Grade, dishes: List<String>, hasDraught: Boolean, armor: Float? = null): Float =
        skilledWinRate("goblins", grade, dishes, ARRIVING, armor, if (hasDraught) mapOf("fighter" to FOCUS_DRAUGHT) else emptyMap())

    @Test
    fun `the goblins on the Road are hard for a typical company, and the draught and better food both help`() {
        // Wes, 28 December 2026: "pretty hard without armor pen", and then harder still, for companies whose skills were picked with care. These are guides.
        val fromBree = listOf("spiced_mutton_roast", "buttered_trout", "mushroom_supper", "mushroom_supper")
        val grades = listOf(Grade.COMMON, Grade.FINE, Grade.SUPERB, Grade.PRISTINE)
        val without = grades.map { goblins(it, forLight, hasDraught = false) }
        val with = grades.map { goblins(it, forLight, hasDraught = true) }
        assertNeverDrops("Better cooking", without)
        assertNeverDrops("Better cooking with the draught", with)
        assertTrue("without it $without", without[1] < 25f && without.last() in 20f..50f)
        assertTrue("with it $with, without $without", with[1] > without[1] + 8f && with[1] in 15f..40f && with.last() > 45f)
        val arriving = goblins(Grade.PRISTINE, fromBree, hasDraught = true)
        assertTrue("with the best of Bree $arriving", arriving in 12f..40f)
    }

    @Test
    fun `a focus draught for everyone with steel helps more than one for the Fighter`() {
        val forAll = listOf("fighter", "warden", "captain").associateWith { FOCUS_DRAUGHT }
        val everyone = skilledWinRate("goblins", Grade.FINE, forLight, ARRIVING, null, forAll)
        val fighter = goblins(Grade.FINE, forLight, hasDraught = true)
        assertTrue("everyone $everyone, only the Fighter $fighter", everyone > fighter + 8f && everyone < 95f)
    }

    /** Against the Rhudaur Men, with these skills or with everyone's, and the bad blood draught for these. */
    private fun rhudaur(grade: Grade = Grade.FINE, dishes: List<String> = forLight, built: Map<String, Set<String>>? = null, drinkers: List<String> = emptyList()): Float {
        val fight = findFight(realData, "greycloaks_rhudaur_men")
        val food = dishFor.keys.zip(dishes).associate { (role, dish) -> role to Meal(dish, grade) }
        val tries = if (built != null) listOf(built) else companies(fight.recLevel)
        return tries.map { skills ->
            val setup = FightSetup(fight.id, fight.recLevel, food, skills = skills, badBlood = drinkers.associateWith { BAD_BLOOD }, woundPoison = WOUND_POISON)
            runMany(prepare(realData, setup), FIGHTS / tries.size, seed = 0).winPct
        }.average().toFloat()
    }

    @Test
    fun `everyone should drink bad blood against the Rhudaur Men, and two going without takes a great company`() {
        // Wes, 29 December 2026: with two people not drinking, it should take the best skills and food, or extra levels.
        val agile = listOf("hare_and_bilberries", "hare_and_bilberries", "hazelnut_dumplings", "hazelnut_dumplings")
        val everyone = dishFor.keys.toList()
        val grades = listOf(Grade.FINE, Grade.SUPERB, Grade.PRISTINE).map { rhudaur(it, agile, drinkers = everyone) }
        assertNeverDrops("Better cooking", grades)
        assertTrue("average skills, all of them drink $grades", grades.first() in 40f..75f)
        val built = mapOf(
            "warden" to setOf("rally", "wary", "blunted", "over_here", "hardy", "braced", "unmoved"),
            "fighter" to setOf("harder_hits", "bleeding", "deep_wounds", "finish_it", "tougher", "back_up", "back_strong"),
            "keeper" to setOf("harder_hits", "lucky", "lucky_twice", "rekindled", "heartened", "dazzled", "laid_bare"),
            "captain" to setOf("harder_hits", "lucky", "lucky_twice", "passes_it_on", "better_heals", "shielded", "steady")
        )
        fun without(skipping: Int, grade: Grade): Float = everyone.flatMap { a -> everyone.map { b -> setOf(a, b) } }.distinct().filter { it.size == skipping }
            .map { rhudaur(grade, agile, built, drinkers = everyone - it) }.average().toFloat()
        val all = rhudaur(dishes = agile, built = built, drinkers = everyone)
        val oneWithout = without(1, Grade.FINE)
        val twoWithout = without(2, Grade.FINE)
        val twoWithoutBestFood = without(2, Grade.PRISTINE)
        val wins = "all drink $all, one without $oneWithout, two without $twoWithout, two without and Pristine food $twoWithoutBestFood"
        assertTrue(wins, all > oneWithout && oneWithout > twoWithout + 10f)
        assertTrue(wins, twoWithout < 35f && twoWithoutBestFood in 30f..65f)
        val nobody = rhudaur(Grade.PRISTINE, agile, built)
        assertTrue("nobody drinks $nobody", nobody < 5f)
    }

    @Test
    fun `all offense needs bad blood against the Rhudaur Men, but it isn't a sure win`() {
        // Wes crushed them this way (29 December 2026). It won about 96 before every blow left more poison.
        val offense = mapOf(
            "warden" to setOf("harder_hits", "fresh", "payback", "grows_angry", "hardy", "braced", "unmoved"),
            "fighter" to setOf("harder_hits", "bleeding", "deep_wounds", "finish_it", "opening", "wide_open", "inspired"),
            "keeper" to setOf("harder_hits", "bright", "both_hands", "rekindled", "better_heals", "deep_well", "just_in_time"),
            "captain" to setOf("harder_hits", "grim", "in_step", "passes_it_on", "better_heals", "steps_up", "two_at_once")
        )
        val agile = listOf("hare_and_bilberries", "hare_and_bilberries", "hazelnut_dumplings", "hazelnut_dumplings")
        val without = rhudaur(dishes = agile, built = offense)
        assertTrue("no draught $without", without < 5f)
        val all = rhudaur(dishes = agile, built = offense, drinkers = dishFor.keys.toList())
        assertTrue("all of them drink $all", all in 60f..88f)
    }

    @Test
    fun `a well-built company with Fine food beats the spiders about three times in four, and the goblins a bit over half the time`() {
        // The target Wes agreed to on 28 December 2026. The goblins dropped to about 55 when inspiration skills only helped with the first one, and Wes is fine with that (29 December). These are the strongest skills the simulator found, with Agility food in front.
        fun wins(fight: String, grade: Grade, skills: Map<String, Set<String>>, potency: Map<String, Float> = emptyMap()): Float {
            val food = dishFor.keys.zip(listOf("hare_and_bilberries", "hare_and_bilberries", "hazelnut_dumplings", "hazelnut_dumplings")).associate { (role, dish) -> role to Meal(dish, grade) }
            return runMany(prepare(realData, FightSetup(fight, findFight(realData, fight).recLevel, food, skills = skills, potency = potency)), FIGHTS, seed = 0).winPct
        }
        val forGoblins = mapOf(
            "warden" to setOf("rally", "wary", "blunted", "hardy", "braced"),
            "fighter" to setOf("harder_hits", "bleeding", "deep_wounds", "opening", "slowed"),
            "keeper" to setOf("heartened", "lasting", "inspired", "harder_hits", "bright"),
            "captain" to setOf("lifted", "avenged", "inspiring", "better_heals", "shielded")
        )
        val forSpiders = mapOf(
            "warden" to setOf("harder_hits", "lucky", "lucky_twice", "grows_angry", "hardy", "guard_all"),
            "fighter" to setOf("harder_hits", "bleeding", "deep_wounds", "finish_it", "tougher", "back_up"),
            "keeper" to setOf("harder_hits", "lucky", "lucky_twice", "rekindled", "better_heals", "deep_well"),
            "captain" to setOf("better_heals", "steps_up", "two_at_once", "calm", "harder_hits", "lucky")
        )
        val draughts = listOf("fighter", "warden", "captain").associateWith { FOCUS_DRAUGHT }
        val goblins = listOf(Grade.COMMON, Grade.FINE, Grade.SUPERB).map { wins("greycloaks_goblins", it, forGoblins, draughts) }
        val spiders = listOf(Grade.COMMON, Grade.FINE, Grade.SUPERB).map { wins("greycloaks_spiders", it, forSpiders) }
        for ((rates, target) in listOf(goblins to 45f..68f, spiders to 65f..88f)) assertTrue("goblins $goblins, spiders $spiders", rates[1] in target && rates[0] < rates[1] - 10f && rates[2] > rates[1])
    }

    /** Against the spiders at Fine, with these skills for Aldric or with everyone's. */
    private fun spiders(dishes: List<String> = forLight, grade: Grade = Grade.FINE, aldric: Set<String>? = null): Float {
        val fight = findFight(realData, "greycloaks_spiders")
        val food = dishFor.keys.zip(dishes).associate { (role, dish) -> role to Meal(dish, grade) }
        return companies(fight.recLevel).map { skills ->
            val setup = FightSetup(fight.id, fight.recLevel, food, skills = if (aldric == null) skills else skills + ("captain" to aldric))
            runMany(prepare(realData, setup), FIGHTS / COMPANIES, seed = 0).winPct
        }.average().toFloat()
    }

    @Test
    fun `against the spiders, better cooking helps and so does dodging`() {
        val grades = listOf(Grade.FINE, Grade.SUPERB, Grade.PRISTINE).map { spiders(grade = it) }
        assertNeverDrops("Better cooking", grades)
        assertTrue("typical choices $grades", grades.first() in 5f..25f)
        for (dish in listOf("grouse_and_burdock", "venison_with_sloes")) {
            val lazy = spiders(List(4) { dish })
            assertTrue("$dish for everyone won $lazy", lazy < 20f)
        }
        val dodging = spiders(listOf("hare_and_bilberries", "hare_and_bilberries", "hazelnut_dumplings", "hazelnut_dumplings"))
        assertTrue("a dodged bite leaves no poison: $dodging", dodging > grades.first() + 5f)
    }

    @Test
    fun `against the spiders, a Captain who heals is worth more than one who hits`() {
        val healer = spiders(aldric = setOf("better_heals", "steps_up", "two_at_once", "calm", "harder_hits", "grim"))
        val hitter = spiders(aldric = setOf("harder_hits", "grim", "in_step", "lifted", "avenged", "inspiring"))
        assertTrue("healing $healer, hitting $hitter", healer > hitter + 10f)
    }

    @Test
    fun `against armor, the Keeper and the Captain need feeding for their Light`() {
        val forLasting = listOf("grouse_and_burdock", "hare_and_bilberries", "grouse_and_burdock", "grouse_and_burdock")
        val lost = goblins(Grade.FINE, forLight, hasDraught = true) - goblins(Grade.FINE, forLasting, hasDraught = true)
        assertTrue("it only cost them $lost", lost > 10f)
        val armored = goblins(Grade.FINE, forLight, hasDraught = false)
        val bare = goblins(Grade.FINE, forLight, hasDraught = false, armor = 0f)
        assertTrue("the armor is what makes it hard: $armored with it, $bare without", bare > armored + 50f)
    }

    @Test
    fun `the wolf-master leaves room for more than one good meal plan, but not for a lazy one`() {
        // For a company with its skills, which he's made for (Wes, 28 December 2026). These are guides. A lazy plan can win up to about 50%.
        val stew = "spiced_mutton_roast"
        val might = "boar_with_apples"
        val agility = "buttered_trout"
        val will = "mushroom_supper"
        fun wins(vararg dishes: String, extra: String? = null) = skilledWinRate("wolf_master", Grade.FINE, dishes.toList(), extra = extra)
        // He hits 10% harder since extras went in the pot (Wes, 30 December 2026), so these are lower than they were.
        val best = wins(stew, agility, will, will)
        val mixes = listOf(best, wins(stew, agility, will, might), wins(stew, agility, stew, will))
        val lazy = listOf(wins(*stewForAll), wins(stew, stew, stew, will))
        // A Warden on Might gets by. He used to need stew.
        val warden = wins(*fightsHard)
        val withExtras = wins(stew, agility, will, will, extra = "honey_marrow")
        val rates = "good mixes $mixes, lazy $lazy, Warden without stew $warden, with honey and marrow $withExtras"
        assertTrue(rates, mixes.all { it in 40f..70f })
        assertTrue(rates, lazy.all { it < best - 13f })
        assertTrue(rates, warden < best - 5f)
        assertTrue(rates, withExtras in 80f..97f)
    }

    @Test
    fun `inspirations turn some fights, but don't stand in for food`() {
        for (id in listOf("neekerbreekers", "wolves", "wolf_master", "barrow_wight")) {
            val fight = findFight(realData, "greycloaks_$id")
            val hungry = runMany(prepare(realData, FightSetup(fight.id, fight.recLevel)), FIGHTS, seed = 0)
            // The first fight is the gentlest, and about 9% there is fine (Wes, 26 December 2026).
            assertTrue("$id won ${hungry.winPct}% with no food", hungry.winPct < if (id == "neekerbreekers") 11f else 5f)
            val fed = runMany(prepare(realData, FightSetup(fight.id, fight.recLevel, dishFor.mapValues { Meal(it.value) }, warmForAll)), FIGHTS, seed = 0)
            // The Wolf-Master is 17%. It was over 20% while Cael's lightning counted, and that's gone.
            assertTrue("$id was answered in ${fed.answeredPct}%", fed.answeredPct in 15f..70f)
        }
    }

    @Test
    fun `over a fight the Keeper and Captain do about 75 to the Fighter's 100, and the Warden 35`() {
        for (build in listOf("ranged", "melee")) {
            // Hits soft enough that nobody goes down, so this measures damage and nothing else.
            val setup = FightSetup("greycloaks_wolves", level = 1, fighterBuild = build, changes = EnemyChanges(drain = 1f, spike = 5f))
            val damage = runMany(prepare(realData, setup), 200, seed = 0).members.associate { it.role to it.avgDamage }
            fun share(role: String) = 100f * damage.getValue(role) / damage.getValue("fighter")
            assertEquals(75f, share("keeper"), 3f)
            assertEquals(75f, share("captain"), 3f)
            assertEquals(35f, share("warden"), 3f)
        }
    }

    // ── The Trollshaws ──

    private val shawsDish = mapOf('m' to "goose_and_crab_apples", 'a' to "pigeon_and_elderberries", 'v' to "goat_and_chestnut_stew", 'w' to "perch_in_sorrel_broth")
    // The trolls' band has to be hurt badly by dawn, so the Captain can't be spared to only last.
    private val bestPlan = mapOf("bridge_troll" to "vavw", "wargs" to "vavw", "goblin_bands" to "vavw", "troll_band" to "vaww", "old_troll" to "vavw")
    private fun shaws(fight: String, plan: String, grade: Grade = Grade.FINE, hasDraught: Boolean = false, skills: Map<String, Set<String>> = wellBuilt(fight)): Float {
        val food = dishFor.keys.zip(plan.toList()).associate { (role, dish) -> role to Meal(shawsDish.getValue(dish), grade) }
        val data = findFight(realData, "greycloaks_$fight")
        val setup = FightSetup(data.id, data.recLevel, food, skills = skills, potency = dishFor.keys.associateWith { if (hasDraught) FOCUS_DRAUGHT else 0f })
        return runMany(prepare(realData, setup), FIGHTS / 2, seed = 0).winPct
    }

    /** Skills picked with care, as many as they have at that level. */
    private fun wellBuilt(fight: String): Map<String, Set<String>> {
        val points = realData.skills.pointsAt(findFight(realData, "greycloaks_$fight").recLevel)
        return mapOf(
            "warden" to listOf("rally", "wary", "blunted", "over_here", "hardy", "braced", "unmoved", "like_stone", "harder_hits", "lucky", "lucky_twice"),
            "fighter" to listOf("opening", "wide_open", "inspired", "take_heart", "harder_hits", "lucky", "lucky_twice", "finish_it", "tougher", "back_up", "back_strong"),
            "keeper" to listOf("better_heals", "deep_well", "just_in_time", "heartened", "dazzled", "laid_bare", "light_for_all", "harder_hits", "lucky", "lucky_twice", "rekindled"),
            "captain" to listOf("better_heals", "shielded", "steady", "calm", "harder_hits", "grim", "in_step", "lifted", "passes_it_on", "avenged", "inspiring")
        ).mapValues { it.value.take(points).toSet() }
    }

    @Test
    fun `in the Trollshaws good skills and the right meals usually win, and the wrong meals usually don't`() {
        val rates = bestPlan.mapValues { (fight, best) -> listOf(best, "aaaa").map { shaws(fight, it, hasDraught = fight == "goblin_bands") } }
        println("The Trollshaws, Fine food, good skills (the best plan, a bad one): $rates")
        for ((fight, won) in rates) {
            assertTrue("$fight $won", won.first() in 50f..90f)
            assertTrue("$fight $won", won.last() < 35f && won.last() < won.first() - 20f)
        }
    }

    @Test
    fun `better cooking helps in every Trollshaws fight, and even the best is never a sure thing`() {
        for ((fight, best) in bestPlan) {
            val rates = Grade.entries.map { shaws(fight, best, it, hasDraught = true) }
            println("$fight by quality: $rates")
            assertNeverDrops("Better cooking against $fight", rates)
            assertTrue("$fight $rates", rates.first() < 45f && rates.last() in 80f..100f)
        }
    }

    @Test
    fun `the iron band makes the focus draught matter again`() {
        val (without, with) = listOf(false, true).map { shaws("goblin_bands", "vavw", hasDraught = it) }
        assertTrue("$without without, $with with", with > without + 20f)
    }
}
