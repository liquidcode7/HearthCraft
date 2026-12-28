package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.GrievousWoundSpec
import com.liquidcode7.hearthcraft.data.model.Stage
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

private const val FULL_BAND    = 4
private const val PEN_SCALE    = 80f
const val WARD_CAP     = 3
const val GRIEVOUS_WOUNDS      = 5       // knocked down this many times, and they are out for the rest of the fight
// Toughness, dodge and presence all follow stat / (stat + this number), so they start near
// zero, keep growing, and can never reach 100%. A bigger number means a weaker effect.
private const val TOUGHNESS_SCALE = 60f    // 5 Might takes about 8% off a hit
private const val DODGE_SCALE     = 30f    // 5 Agility avoids about 1 hit in 7
// Without the Captain, the others lose heart. Strong enough that losing him usually loses the
// fight, and not so strong that it always does.
private const val LOST_HEART_DAMAGE = 0.7f  // the others hit this much as hard
private const val LOST_HEART_HURT   = 1.25f // and everything hurts them this much more
private const val PRESENCE_SCALE  = 22.7f  // the Captain's starting 4 Might lifts the others by 15%
private const val BASE_HEALTH     = 30f
private const val HEALTH_PER_VITALITY = 32f
private const val JITTER       = 0.10f
private const val CHARGE_SPREAD = 0.15f   // steadier than an ordinary hit's 30%, so the meals decide who's left standing more than luck does
private const val SHADOW_FLOOR = 0.55f   // used when shadow encounters are added (V2)
private const val SHADOW_RATE  = 0.0011f // per-tick stat drain per point of shadow severity (V2)

// The Light of the Eldar. The Keeper heals by giving of his own light, and it doesn't come back.
private const val LIGHT_PER_VITALITY = 170f    // a bit less than the whole band's health, because waiting to heal makes it go further
private const val LIGHT_FROM_FOOD    = 1f / 3f // how much of a Vitality meal reaches his light. More, and stew is his only good meal
const val RESCUES                    = 3       // fallen friends he can get up in a fight. They take none of his light
private const val RESCUE_HEALTH      = 0.1176f // the most health it gives, as a share of his starting light

// Keeper healing constants
private const val HURT_ENOUGH     = 0.5f   // he fights until someone is below this much of their health
private const val HOT_DURATION    = 8      // ticks per HoT application
private const val HOT_HEAL_MUL    = 0.15f  // healPerTick = keeper.will × HOT_HEAL_MUL
private const val TRIAGE_HP       = 0.25f  // triage fires when target hp < maxHp × TRIAGE_HP
private const val TRIAGE_MUL      = 2.0f   // triageHeal = keeper.will × TRIAGE_MUL
private const val TRIAGE_COOLDOWN = 2      // 1-tick minimum gap between triage uses (set to 2 → decrements before check)
private const val GROUP_HEAL_IV   = 5      // ticks between group heals
private const val GROUP_HEAL_MUL  = 1.5f   // groupHeal per member = keeper.will × GROUP_HEAL_MUL

// The Captain's healing: one small burst on whoever is worst off, on top of his fighting.
// Deliberately smaller and rarer than the Keeper's.
private const val CAPTAIN_HEAL_INTERVAL    = 12    // ticks between casts
private const val CAPTAIN_HEAL_MUL         = 1.0f  // heal = captain.will × this. Small, so it can't make up for the Keeper running out
private const val CAPTAIN_HEAL_FLASH_TICKS = 5     // ticks the heal badge stays visible after the instant burst

// Fate. Now and then someone does five times as much in one second, and then their luck is in for a while.
private const val FATE_K       = 0.001f // chance each second = fate × this. About 20 hits a fight between the four of them
private const val FATE_POWER   = 5f     // big enough to notice, rare enough that it adds little over a whole fight
private const val LUCK_SECONDS = 20     // how long another one is likelier
private const val LUCK_TIMES   = 8f     // how many times likelier. Nearly half of them lead to another
private const val LUCK_CAP     = 5      // in a row. After that their luck starts over, so nobody runs away with a fight

enum class Outcome { VICTORY, DEFEAT, STALEMATE }

data class MemberInput(
    val id: String,
    val role: String,           // "warden"|"fighter"|"keeper"|"captain"
    val might: Float,
    val agility: Float,
    val vitality: Float,
    val will: Float,
    val fate: Float,
    val baseHealth: Float = BASE_HEALTH, // health before Vitality adds to it
    val draughtPotency: Float = 0f,
    val recoveryBuffMult: Float = 1.0f, // post-recovery incoming heal multiplier; 1.0 = no buff
    val unfedVitality: Float = vitality, // before food. Most of the Keeper's light comes from this
    val grade: Grade? = null,           // how good their meal was. Null = hungry
    val warmth: Float = 0f,             // how much of the cold they keep out. 0 = none, 1 = all
    val otherStance: Boolean = false,   // fighting their other way
    val makesOpenings: Boolean = false, // the Fighter's third way: they hit softer, and everyone else hits harder
    val startHealth: Float = 1f,        // share of full health they go in with. Less than 1 after an earlier fight on the same trip
    val startMana: Float = 1f,          // the same for the Keeper's mana
    val startWounds: Int = 0,           // wounds from earlier in the trip
    val leaf: Leaf? = null,             // what they smoked before the fight
    val relicBonus: Float = 1f          // how many times harder a relic makes their weapon hit this enemy, or the Keeper's light
)

data class EncounterResult(
    val outcome: Outcome,
    val woundsByMember: Map<String, Int>,
    val rescuesUsed: Int,
    val wardGuardsUsed: Int,
    val resolveRemainingFraction: Float,  // 0.0 = killed, 1.0 = untouched
    val endedAtSec: Int,                  // game-time tick when fight concluded
    val grievousWoundTypes: Map<String, List<String>> = emptyMap(), // memberId → resolved wound type ids
    val damageByMember: Map<String, Float> = emptyMap(), // total damage dealt to boss per member
    val healingByMember: Map<String, Float> = emptyMap(), // total healing output per member (keeper)
    val keeperHealTicks: Int = 0,  // ticks keeper spent on a healing action
    val keeperDpsTicks: Int = 0,   // ticks keeper spent on DPS
    val memberMaxHp: Map<String, Float> = emptyMap(), // memberId → maxHp (static; used by replay UI)
    val snapshots: List<TickSnapshot> = emptyList(),  // per-tick state for in-progress replay
    val darkHours: Int = 0,                      // how often it was nearly lost
    val inspired: List<String> = emptyList(),    // which inspirations answered, in order
    val physFractionByMember: Map<String, Float> = emptyMap(), // memberId → post-mitigation physical fraction of damage output (static per fight; complement is the magical fraction)
    val presenceDamage: Float = 0f, // how much of the others' damage came from the Captain standing with them
    val captainDownSec: Int = 0,    // how long the others fought on without him
    val fateDamage: Float = 0f,     // how much of the damage came from Fate
    val fateHits: Int = 0,          // how often it struck, healing included
    val fateBestRun: Int = 0,       // the most anyone had in a row
    val healthLeft: Map<String, Float> = emptyMap(), // share of full health each ended with. 0 = down
    val manaLeft: Float = 0f,       // share of full mana the Keeper ended with
    val damageLostToCold: Float = 0f,
    val healingLostToCold: Float = 0f,
    val damageLostToSteel: Float = 0f,  // what plain weapons would have done to the living
    val damageFromStance: Map<String, Float> = emptyMap(), // how much more each of them hit for than in their usual stance. Less than 0 when it cost them
    val damageFromOpenings: Float = 0f  // how much the others did because of the Fighter's openings
)

/**
 * The rules being tried in Barrow-downs Test. The ordinary fights keep the old ones until they've been balanced for these.
 * [woundCost] is how much weaker each wound makes someone's blows and healing.
 */
data class FightRules(val woundCost: Float = 0f, val hasSoonerDarkHours: Boolean = false, val lightningLikelier: Float = 1f)

/** What someone's stats are worth before a fight, for showing the player. [avoids] and [softens] are shares of 1. */
data class Strengths(val health: Float, val damage: Float, val avoids: Float, val softens: Float)

object EncounterEngine {

    fun strengthsOf(m: MemberInput) =
        Strengths(health = morale(m), damage = rawDps(m), avoids = dodgeChance(m), softens = share(m.might, TOUGHNESS_SCALE))

    /** Set [recordTicks] to false when nobody will watch the replay. The fight is the same, just much quicker to run. */
    fun resolve(
        stage: Stage,
        members: List<MemberInput>,
        seed: Long = System.nanoTime(),
        grievousWoundSpecs: List<GrievousWoundSpec> = emptyList(),
        recordTicks: Boolean = true,
        newStrength: Boolean = false,    // moved by beauty, so every inspiration is likelier (BEAUTY_CHANCE)
        rules: FightRules = FightRules()
    ): EncounterResult {
        val rng = Random(seed)
        val physMit = stage.physMitPct / 100f
        // Draught is party-wide (docs/combat-model.md: "one draught choice per encounter, applied to all party members").
        // Everyone is given the same value, so reading first() is safe.
        val draughtPotency = members.firstOrNull()?.draughtPotency ?: 0f
        val effArmor = physMit * (1f - min(1f, draughtPotency / PEN_SCALE))

        // Physical/magical output split, per member — static for the whole fight since
        // effArmor and stats don't change mid-encounter. Complement of this value is the
        // magical fraction. Consumed by the live-combat-visibility UI to color DPS bars.
        val physFractionByMember: Map<String, Float> = members.associate { m ->
            val physFrac = physicalFraction(m)
            val physTerm = physFrac * (1f - effArmor) * steelBites(m, stage)
            val magicTerm = 1f - physFrac
            val total = physTerm + magicTerm
            m.id to (if (total > 0f) physTerm / total else 1f)
        }

        // Member state — MS is intentionally defined inside resolve()
        data class MS(
            val input: MemberInput,
            var hp: Float = morale(input) * input.startHealth,
            val maxHp: Float = morale(input),
            var wounds: Int = input.startWounds,
            var grievous: Boolean = false,
            var damage: Float = 0f,         // done so far
            var fromStance: Float = 0f,     // how much of it their stance added, or took away
            var healing: Float = 0f,
            var luckyFor: Int = 0,          // seconds that another strike of Fate is likelier
            var inARow: Int = 0,
            var hadSecondWind: Boolean = false,
            val recoveryBuffMult: Float = input.recoveryBuffMult
        )

        // Local helpers that operate on the inner MS class
        fun wouldDown(m: MS, damage: Float): Boolean =
            m.hp - damage <= 0f

        fun applyDamage(m: MS, damage: Float, invulnerable: Boolean = false) {
            if (damage > 0f && m.hp > 0f) {
                m.hp -= damage
                if (invulnerable && m.hp < 1f) {
                    m.hp = 1f
                } else if (m.hp <= 0f) {
                    m.wounds++
                    if (m.wounds >= GRIEVOUS_WOUNDS && !m.grievous) {
                        m.grievous = true
                    }
                } else if (m.input.leaf == Leaf.SECOND_WIND && !m.hadSecondWind && m.hp < LeafEffect.WIND_BELOW * m.maxHp) {
                    m.hadSecondWind = true
                    m.hp += LeafEffect.WIND_GIVES * m.maxHp
                }
            }
        }

        /** Heals up to full, and returns how much that was. */
        fun applyHeal(m: MS, amount: Float): Float {
            val given = min(m.maxHp - m.hp, amount)
            m.hp += given
            return given
        }

        val party = members.map { MS(it) }.toMutableList()
        fun isUp(m: MS): Boolean = !m.grievous && m.hp > 0f
        // Asked for many times a second, so every possible answer is made once.
        val whoCanStand = Array(1 shl party.size) { up -> party.filterIndexed { i, _ -> up shr i and 1 == 1 } }
        val standing = {
            var up = 0
            for (i in party.indices) if (isUp(party[i])) up = up or (1 shl i)
            whoCanStand[up]
        }
        val active    = { party.filter { !it.grievous } }

        var boss = stage.resolve.toFloat()
        val holding = stage.objective == FightType.HOLD
        // It's beaten at this much health: nothing left, unless it's the kind that gives up early.
        val beatenAt = if (stage.objective == FightType.FEND_OFF) stage.resolve * stage.breaksAtPct / 100f else 0f

        // What can't be beaten doesn't lose health. The damage still counts on the meters.
        fun hurt(damage: Float) { if (!holding) boss -= damage }
        fun beaten() = !holding && boss <= beatenAt
        fun healthLeft(): Float = if (holding) 1f else max(0f, boss / stage.resolve)

        var rescues = 0
        var rescuesLeft = RESCUES
        var wardGuards = 0
        var takenByWarden = 0f      // while he holds the line for everyone
        var presenceDamage = 0f
        var captainDownSec = 0

        // Per-member combat accumulators — surfaced on EncounterResult for the recap UI.
        var keeperHealTicksCount = 0
        var keeperDpsTicksCount  = 0
        val snapshots = mutableListOf<TickSnapshot>()
        var nextSpike = (stage.spikeIntervalSec * rng.nextDouble(0.5, 1.5)).toFloat()
        var nextSiphon = if (stage.siphonIntervalSec > 0)
            (stage.siphonIntervalSec * rng.nextDouble(0.5, 1.5)).toFloat() else Float.MAX_VALUE
        val warden = party.find { it.input.role == "warden" }
        val keeper = party.find { it.input.role == "keeper" }
        val fighter = party.find { it.input.role == "fighter" }
        val captain = party.find { it.input.role == "captain" }

        // What the others' damage is multiplied by. The moment he falls they lose heart, and they
        // never had it if he stayed home.
        var now = 0
        fun captainStands() = captain != null && isUp(captain)
        var captainDownFor = 0      // since he last fell
        fun presence(m: MS): Float = when {
            captainStands() -> 1f + presenceBonus(captain!!.input)
            captain != null && m.input.leaf == Leaf.COURAGE && captainDownFor <= LeafEffect.COURAGE_SEC -> 1f
            else -> LOST_HEART_DAMAGE
        }
        fun hurtMore(): Float = if (captainStands()) 1f else LOST_HEART_HURT

        /** How much harder the others hit while the Fighter is on their feet making openings. */
        fun openings(): Float = if (standing().any { it.input.makesOpenings }) OtherStance.OPENINGS_LIFT else 1f

        // Cold slows whatever someone does, whether that's fighting or healing. So does each wound.
        fun warmEnough(m: MS): Float = 1f - stage.cold / 100f * (1f - m.input.warmth)
        fun woundsFelt(m: MS): Int = if (m.input.leaf == Leaf.SHRUG_IT_OFF) 0 else m.wounds
        fun vigor(m: MS): Float = warmEnough(m) * (1f - rules.woundCost * min(woundsFelt(m), GRIEVOUS_WOUNDS - 1))
        var damageLostToCold = 0f
        var healingLostToCold = 0f
        var damageLostToSteel = 0f
        var damageFromOpenings = 0f
        fun countStance(m: MS, done: Float) { m.fromStance += done - done / stanceHits(m.input) }
        fun lostToCold(m: MS, done: Float): Float = done / warmEnough(m) - done

        fun hope(): Float = 1f + LeafEffect.HOPE_EACH * standing().count { it.input.leaf == Leaf.HOPE }

        val secondsLeft = IntArray(Inspiration.entries.size)     // of each inspiration under way
        fun during(what: Inspiration) = secondsLeft[what.ordinal] > 0

        val lightAtStart = keeper?.input?.let {
            LIGHT_PER_VITALITY * (it.unfedVitality + LIGHT_FROM_FOOD * (it.vitality - it.unfedVitality))
        } ?: 0f
        var hadLastLight = false
        var light = lightAtStart * (keeper?.input?.startMana ?: 1f)

        val healsBelow = when {
            keeper == null || !keeper.input.otherStance -> HURT_ENOUGH
            keeper.input.leaf == Leaf.STEADY_HANDS -> LeafEffect.KEEPER_HEALS_BELOW
            else -> OtherStance.KEEPER_HEALS_BELOW
        }
        fun needsHealing(m: MS): Boolean = m.hp < healsBelow * m.maxHp

        /** The Keeper heals someone, and it takes that much of his light. Someone well rested gets more from the same light, and so does a lucky heal. */
        fun giveLight(m: MS, amount: Float, fate: Float): Float {
            val free = during(Inspiration.LAURELIN)
            val more = m.recoveryBuffMult * fate
            val healed = applyHeal(m, (if (free) amount else min(amount, light)) * more)
            if (!free) light -= healed / more
            if (light <= 0f && keeper!!.input.leaf == Leaf.LAST_LIGHT && !hadLastLight) {
                hadLastLight = true
                light = lightAtStart * LeafEffect.LIGHT_GIVES
            }
            healingLostToCold += lostToCold(keeper!!, healed)
            return healed
        }

        /** One hit on [target]. They might dodge it, or the Warden might take it for them. */
        fun strike(target: MS, roll: Float) {
            if (during(Inspiration.BARUK_KHAZAD) && warden != null) {
                val hit = softened(roll, warden.input)
                takenByWarden += hit
                applyDamage(warden, hit, invulnerable = true)
                return
            }
            if (rng.nextFloat() < dodgeChance(target.input)) return
            val hit = softened(roll, target.input)
            val wardenSteps = target === keeper && warden != null && !warden.input.otherStance && isUp(warden) && wardGuards < WARD_CAP && wouldDown(target, hit)
            if (wardenSteps) {
                applyDamage(warden!!, softened(roll, warden.input))
                wardGuards++
            } else {
                applyDamage(target, hit)
            }
        }

        // Keeper HoT state — two independent slots
        data class HoT(val targetId: String, var ticksLeft: Int, val healPerTick: Float)
        var hot1: HoT? = null
        var hot2: HoT? = null
        var triageCooldown = 0
        var groupHealTimer = GROUP_HEAL_IV

        // Captain burst-heal state — fully independent of Keeper's two HoT slots (can
        // coincide on the same target; that's fine, same as Keeper's own two slots
        // already being independent of each other). captainHealFlashTargetId/Ticks are
        // purely cosmetic — they keep the last burst's target visible in hotTargets for
        // a few ticks after an instant cast.
        var captainHealCooldown = CAPTAIN_HEAL_INTERVAL
        var captainHealFlashTargetId: String? = null
        var captainHealFlashTicks = 0

        fun tally(acc: MutableMap<String, Float>, m: MS, amount: Float) { acc[m.input.id] = (acc[m.input.id] ?: 0f) + amount }
        fun damageBy() = party.associate { it.input.id to it.damage }
        fun healingBy() = party.associate { it.input.id to it.healing }

        // Fate
        var fated = emptySet<String>()              // whoever it strikes for this second
        val fateDealt = mutableMapOf<String, Float>()   // and what they did with it
        val fateHealed = mutableMapOf<String, Float>()
        var fateDamage = 0f
        var fateHits = 0
        var fateBestRun = 0

        fun fateOf(m: MS): Float = if (fated.isNotEmpty() && m.input.id in fated) FATE_POWER else 1f

        fun rollForFate(m: MS): Boolean {
            val isLucky = m.luckyFor > 0
            if (rng.nextFloat() >= m.input.fate * FATE_K * (if (isLucky) LUCK_TIMES else 1f)) {
                if (isLucky) m.luckyFor--
                return false
            }
            m.inARow = if (isLucky) m.inARow + 1 else 1
            m.luckyFor = if (m.inARow >= LUCK_CAP) 0 else LUCK_SECONDS
            return true
        }

        fun strikesOfFate(): Set<String> {
            var struck = emptySet<String>()
            for (m in party) if (!m.grievous && rollForFate(m)) struck = struck + m.input.id
            return struck
        }

        /** Keeps count of what Fate did, for the player to see. */
        fun countFate(m: MS, damage: Float = 0f, healing: Float = 0f) {
            if (fated.isEmpty() || m.input.id !in fated || damage + healing <= 0f) return
            if (m.input.id !in fateDealt && m.input.id !in fateHealed) {
                fateHits++
                fateBestRun = maxOf(fateBestRun, m.inARow)
            }
            fateDamage += damage
            if (damage > 0f) tally(fateDealt, m, damage)
            if (healing > 0f) tally(fateHealed, m, healing)
        }

        /** Someone can be struck by Fate with nobody to hit or heal, and that isn't worth showing. */
        fun fateHitsNow(): List<FateHit> = fated.mapNotNull { id ->
            val dealt = fateDealt[id]
            val amount = dealt ?: fateHealed[id] ?: return@mapNotNull null
            FateHit(id, amount, isHealing = dealt == null, inARow = party.first { it.input.id == id }.inARow)
        }

        // Dark Hours and inspirations
        val inspired = mutableListOf<Inspiration>()
        val answered = mutableSetOf<String>()       // each person has one inspiration in them
        var stuckBefore = emptySet<String>()        // whoever was already past help, so each fall counts once
        var darkHours = 0
        var darkHourShown = 0
        var kindledFor = 0
        var secondsOffHold = 0
        var lightningRolled = false
        var critical = 0f

        var keeperHealingThisTick = false  // set once the Keeper has acted

        fun canGiveLight() = light > 0f || during(Inspiration.LAURELIN)
        fun canRescue() = keeper != null && isUp(keeper) &&
            (during(Inspiration.LAURELIN) || rescuesLeft > 0)

        /** Someone answers a Dark Hour. */
        fun inspire(m: MS) {
            val what = when (m.input.role) {
                "warden"  -> Inspiration.BARUK_KHAZAD
                "captain" -> Inspiration.RED_DAWN
                "keeper"  -> Inspiration.LAURELIN
                else      -> Inspiration.BLACK_ARROW
            }
            answered.add(m.input.id)
            inspired.add(what)
            secondsLeft[what.ordinal] = what.seconds
            kindledFor = KINDLED_SECONDS
            when (what) {
                Inspiration.LIGHTNING -> {}    // never answers a Dark Hour
                Inspiration.RED_DAWN -> {
                    standing().forEach { m.healing += applyHeal(it, DAWN_HEAL * it.maxHp) }
                    // Fewer wounds can put someone who was out for good back within the Keeper's reach.
                    party.forEach { it.wounds = max(0, it.wounds - DAWN_WOUNDS); it.grievous = it.grievous && it.wounds >= GRIEVOUS_WOUNDS }
                }
                Inspiration.BARUK_KHAZAD -> { m.hp = m.maxHp; takenByWarden = 0f }
                // They keep their wounds, so one more fall puts them out again.
                Inspiration.LAURELIN -> party.filter { !isUp(it) }.forEach {
                    it.grievous = false
                    it.hp = LAURELIN_HEALTH * it.maxHp
                    m.healing += it.hp
                }
                Inspiration.BLACK_ARROW -> if (holding) secondsOffHold = (stage.durationSec * ARROW_CLOCK).roundToInt() else {
                    hurt(stage.resolve * ARROW_DAMAGE)
                    m.damage += stage.resolve * ARROW_DAMAGE
                }
            }
        }

        val inspiredBy = if (newStrength) BEAUTY_CHANCE else 0f

        fun rollFor(chance: Float) {
            val ready = standing().filter { it.input.id !in answered }
            if (ready.isNotEmpty() && rng.nextFloat() < chance + inspiredBy) inspire(ready.random(rng))
        }

        /** Near the end the Keeper gets one chance to go for the kill, whether or not things are going well. */
        fun checkForLightning() {
            if (lightningRolled || holding || boss - beatenAt > (stage.resolve - beatenAt) * NEARLY_BEATEN) return
            if (keeper == null || !isUp(keeper) || during(Inspiration.LAURELIN)) return
            lightningRolled = true
            val likelier = if (keeper.input.otherStance) OtherStance.KEEPER_LIGHTNING else 1f
            if (rng.nextFloat() >= inspirationChance(standing().map { it.input.grade }) * rules.lightningLikelier * likelier * hope() + inspiredBy) return
            inspired.add(Inspiration.LIGHTNING)
            secondsLeft[Inspiration.LIGHTNING.ordinal] = Inspiration.LIGHTNING.seconds
        }

        var isDark = false

        /** It's dark once nobody can be got back up and two are down or close to it, and it lasts until fewer than two are. */
        fun checkForSoonerDarkHour() {
            fun inTrouble(below: Float) = party.count { it.grievous || it.hp < below * it.maxHp } >= 2
            if (isDark) {
                isDark = inTrouble(DARK_UNTIL)
            } else if (standing().isNotEmpty() && !canRescue() && inTrouble(SECOND_IN_TROUBLE)) {
                isDark = true
                darkHours++
                darkHourShown = DARK_HOUR_SHOWN
                rollFor(inspirationChance(standing().map { it.input.grade }) * SOONER_ANSWERS * hope())
            }
        }

        /** The fight is nearly lost when someone can't be got back up and a second person is down or close to it. */
        fun checkForDarkHour() {
            if (rules.hasSoonerDarkHours) {
                checkForSoonerDarkHour()
                return
            }
            if (party.all(::isUp)) {        // nearly always, and looking closer every second is slow
                stuckBefore = emptySet()
                return
            }
            val stuck = party.filter { it.grievous || (it.hp <= 0f && !canRescue()) }.map { it.input.id }.toSet()
            stuckBefore = stuckBefore intersect stuck       // someone brought back counts again if they fall
            val inTrouble = party.count { it.grievous || it.hp < SECOND_IN_TROUBLE * it.maxHp }
            if ((stuck - stuckBefore).isEmpty() || inTrouble < 2 || standing().isEmpty()) return
            stuckBefore = stuck
            darkHours++
            darkHourShown = DARK_HOUR_SHOWN
            rollFor(inspirationChance(standing().map { it.input.grade }) * hope())
        }

        // Builds a TickSnapshot from current mutable state — used at every snapshot site
        // below so new fields only ever need to be threaded through once.
        fun buildSnapshot(t: Int, bossVal: Float): TickSnapshot = TickSnapshot(
            tick = t,
            bossResolve = maxOf(0f, bossVal),
            memberHp = party.associate { it.input.id to maxOf(0f, it.hp) },
            cumDamage = damageBy(),
            cumHeal = healingBy(),
            wounds = party.filter { it.wounds > 0 }.associate { it.input.id to it.wounds },
            light = if (lightAtStart > 0f) light / lightAtStart else 0f,
            fateHits = fateHitsNow(),
            fateDamage = fateDamage,
            hotTargets = setOfNotNull(hot1?.targetId, hot2?.targetId, if (captainHealFlashTicks > 0) captainHealFlashTargetId else null),
            keeperHealing = keeperHealingThisTick,
            darkHour = isDark || darkHourShown > 0,
            inspired = Inspiration.entries.filter(::during).map { it.id }.toSet(),
            critical = critical,
            rescuesLeft = rescuesLeft,
            shieldsLeft = WARD_CAP - wardGuards
        )

        fun recordTick(t: Int, bossVal: Float) {
            if (recordTicks) snapshots.add(buildSnapshot(t, bossVal))
        }

        // Builds an EncounterResult from current mutable state — used at every return site
        // below so new fields only ever need to be threaded through once.
        fun buildResult(outcome: Outcome, endedAtSec: Int, resolveRemainingFraction: Float): EncounterResult = EncounterResult(
            outcome = outcome,
            woundsByMember = party.associate { it.input.id to it.wounds },
            rescuesUsed = rescues, wardGuardsUsed = wardGuards,
            resolveRemainingFraction = resolveRemainingFraction, endedAtSec = endedAtSec,
            grievousWoundTypes = buildGrievousWoundMap(party.filter { it.grievous }.map { it.input.id }, grievousWoundSpecs, rng),
            damageByMember = damageBy(),
            healingByMember = healingBy(),
            keeperHealTicks = keeperHealTicksCount,
            keeperDpsTicks = keeperDpsTicksCount,
            memberMaxHp = party.associate { it.input.id to it.maxHp },
            snapshots = snapshots,
            darkHours = darkHours,
            inspired = inspired.map { it.id },
            physFractionByMember = physFractionByMember,
            presenceDamage = presenceDamage,
            captainDownSec = captainDownSec,
            fateDamage = fateDamage,
            fateHits = fateHits,
            fateBestRun = fateBestRun,
            damageLostToCold = damageLostToCold, healingLostToCold = healingLostToCold, damageLostToSteel = damageLostToSteel,
            damageFromStance = party.associate { it.input.id to it.fromStance }, damageFromOpenings = damageFromOpenings,
            healthLeft = party.associate { it.input.id to if (it.grievous) 0f else max(0f, it.hp / it.maxHp) },
            manaLeft = if (lightAtStart > 0f) max(0f, light / lightAtStart) else 0f
        )

        for (t in 1..stage.durationSec) {
            now = t
            keeperHealingThisTick = false
            critical = 0f
            fateDealt.clear()
            fateHealed.clear()
            fated = strikesOfFate()
            if (darkHourShown > 0) darkHourShown--
            val heldTheLine = secondsLeft[Inspiration.BARUK_KHAZAD.ordinal] == 1
            for (i in secondsLeft.indices) if (secondsLeft[i] > 0) secondsLeft[i]--
            if (heldTheLine && warden != null) {
                val back = takenByWarden * STRIKE_BACK * (1f - effArmor) * steelBites(warden.input, stage) * max(1f, warden.input.relicBonus)
                hurt(back)
                warden.damage += back
            }
            if (kindledFor > 0 && --kindledFor == 0) rollFor(KINDLED_CHANCE)

            // ── Keeper HoT ticks ──────────────────────────────────────────────────
            if (keeper != null && !keeper.grievous && keeper.hp > 0) {
                val healMult = vigor(keeper)
                for (hot in listOfNotNull(hot1, hot2)) {
                    val target = party.find { it.input.id == hot.targetId }
                    if (target != null && !target.grievous && target.hp > 0) {
                        val delivered = giveLight(target, hot.healPerTick * healMult, fateOf(keeper))
                        countFate(keeper, healing = delivered)
                        keeper.healing += delivered
                    }
                    hot.ticksLeft--
                }
                if (hot1?.ticksLeft == 0) hot1 = null
                if (hot2?.ticksLeft == 0) hot2 = null
            }

            // ── Captain burst heal (instant, fixed-cooldown proc that targets the current
            // lowest-HP standing member; free — does not cost Captain's DPS action this
            // tick). A single visible chunk rather than a multi-tick HoT — see constants
            // comment above. captainHealFlashTicks just keeps the target visible in the
            // UI badge for a few ticks after the instant cast. ─────────────────────────
            if (captainHealFlashTicks > 0) captainHealFlashTicks--
            if (captain != null && !captain.grievous && captain.hp > 0) {
                captainHealCooldown--
                if (captainHealCooldown <= 0) {
                    val target = standing().minByOrNull { it.hp / it.maxHp }
                    if (target != null) {
                        val delivered = applyHeal(target, captain.input.will * CAPTAIN_HEAL_MUL * fateOf(captain) * vigor(captain) * target.recoveryBuffMult)
                        countFate(captain, healing = delivered)
                        healingLostToCold += lostToCold(captain, delivered)
                        captain.healing += delivered
                        captainHealFlashTargetId = target.input.id
                        captainHealFlashTicks = CAPTAIN_HEAL_FLASH_TICKS
                    }
                    captainHealCooldown = CAPTAIN_HEAL_INTERVAL
                }
            }

            // ── DPS against boss (non-keeper) ────────────────────────────────────
            val jMul = 1f + rng.nextFloat() * 2 * JITTER - JITTER
            val dawnDpsMult = if (during(Inspiration.RED_DAWN)) DAWN_DAMAGE else 1f
            if (captain != null && !isUp(captain)) {
                captainDownSec++
                captainDownFor++
            } else captainDownFor = 0
            val lifted = openings()
            var nonKeeperDps = 0f
            for (m in standing()) {
                if (m === keeper) continue
                val lift = if (m === captain) 1f else presence(m)
                val mult = fateOf(m) * dawnDpsMult * lift * vigor(m) * if (m.input.makesOpenings) 1f else lifted
                val raw = rawDps(m.input).toFloat() * mult * jMul
                val physFrac = physicalFraction(m.input)
                val steel = raw * physFrac * m.input.relicBonus * (1f - effArmor)
                val dmg = steel * steelBites(m.input, stage) + raw * (1f - physFrac)
                damageLostToSteel += steel * (1f - steelBites(m.input, stage))
                damageLostToCold += lostToCold(m, dmg)
                nonKeeperDps += dmg
                countStance(m, dmg)
                if (!m.input.makesOpenings) damageFromOpenings += dmg - dmg / lifted
                if (lift > 1f) presenceDamage += dmg - dmg / lift
                m.damage += dmg
                countFate(m, damage = dmg)
            }
            hurt(nonKeeperDps)
            if (beaten()) {
                recordTick(t, boss)
                return buildResult(Outcome.VICTORY, t, healthLeft())
            }

            // ── Drain ─────────────────────────────────────────────────────────
            // Each member always soaks drain/4. Losing a member never increases
            // pressure on survivors — the cascade was removed by design.
            val growth = 1f + stage.growthPctPerMin / 100f * (t / 60f)
            val drainPerMember = stage.drain * growth * hurtMore() / FULL_BAND
            for (m in standing()) {
                applyDamage(m, drainPerMember, invulnerable = (during(Inspiration.BARUK_KHAZAD) && m === warden))
            }
            // TODO(v2): shadow drain tick — apply SHADOW_RATE drain to Will/Fate toward SHADOW_FLOOR per stage.shadow severity

            // ── Siphon ────────────────────────────────────────────────────────
            // Blood-speaker drains a random member (siphonDamage) and independently
            // refills boss resolve (siphonRefill). Decoupled so party damage and
            // resolve refill can be tuned separately.
            if (t >= nextSiphon && stage.siphonIntervalSec > 0) {
                val standingList = standing()
                if (standingList.isNotEmpty()) {
                    if (stage.siphonDamage > 0f) {
                        val target = standingList.random(rng)
                        val siphonRoll = stage.siphonDamage * rng.nextFloat(0.8f, 1.2f)
                        applyDamage(target, siphonRoll, invulnerable = (during(Inspiration.BARUK_KHAZAD) && target === warden))
                    }
                    if (stage.siphonRefill > 0f) {
                        val refillRoll = stage.siphonRefill * rng.nextFloat(0.8f, 1.2f)
                        boss = min(stage.resolve.toFloat(), boss + refillRoll)
                    }
                }
                nextSiphon = t + (stage.siphonIntervalSec * rng.nextDouble(0.5, 1.5)).toFloat()
            }

            // ── Charge ────────────────────────────────────────────────────────
            if (stage.charge > 0f && t == stage.chargeAtSec) {
                val chargeRoll = stage.charge * hurtMore() * rng.nextFloat(1f - CHARGE_SPREAD, 1f + CHARGE_SPREAD)
                standing().forEach { strike(it, chargeRoll) }
            }

            // ── Spike ─────────────────────────────────────────────────────────
            if (t >= nextSpike) {
                val spikeRoll = stage.spike * growth * hurtMore() * rng.nextFloat(0.7f, 1.3f)
                val target = if (during(Inspiration.BARUK_KHAZAD)) warden else standing().randomOrNull(rng)
                if (target != null) strike(target, spikeRoll)
                nextSpike = t + (stage.spikeIntervalSec * rng.nextDouble(0.5, 1.5)).toFloat()
            }

            // ── Keeper rescue ─────────────────────────────────────────────────
            if (canRescue() && keeper != null) {
                val downed = active().filter { it.hp <= 0 && it.input.id != keeper.input.id }
                if (downed.isNotEmpty()) {
                    val rescued = downed.find { it === captain } ?: downed.first()   // everyone is lost without him
                    rescued.hp = min(lightAtStart * RESCUE_HEALTH, 40f + keeper.input.will * 4f) * rescued.recoveryBuffMult
                    if (!during(Inspiration.LAURELIN)) rescuesLeft--
                    rescues++
                }
            }

            checkForDarkHour()
            checkForLightning()
            if (beaten()) {
                recordTick(t, boss)
                return buildResult(Outcome.VICTORY, t, healthLeft())
            }

            // In a Hold, Black Arrow brings the end closer instead of hurting anything.
            if (holding && secondsOffHold > 0 && t >= stage.durationSec - secondsOffHold && standing().isNotEmpty()) {
                recordTick(t, boss)
                return buildResult(Outcome.VICTORY, t, healthLeft())
            }

            // ── Keeper action ─────────────────────────────────────────────────────
            if (keeper != null && !keeper.grievous && keeper.hp > 0) {
                val healPerTick = keeper.input.will * HOT_HEAL_MUL
                val healMult = vigor(keeper)
                if (triageCooldown > 0) triageCooldown--
                groupHealTimer--

                val actionTaken: Boolean
                when {
                    groupHealTimer <= 0 && canGiveLight() && standing().any(::needsHealing) -> {
                        val groupHeal = keeper.input.will * GROUP_HEAL_MUL * healMult
                        var totalGroupHeal = 0f
                        standing().forEach { m ->
                            totalGroupHeal += giveLight(m, groupHeal, fateOf(keeper))
                        }
                        keeper.healing += totalGroupHeal
                        countFate(keeper, healing = totalGroupHeal)
                        groupHealTimer = GROUP_HEAL_IV
                        actionTaken = true
                        keeperHealTicksCount++
                    }
                    else -> {
                        val triageTarget = standing()
                            .filter { it.input.id != keeper.input.id }
                            .firstOrNull { it.hp < TRIAGE_HP * it.maxHp }
                        if (triageTarget != null && triageCooldown == 0 && canGiveLight()) {
                            val delivered = giveLight(triageTarget, keeper.input.will * TRIAGE_MUL * healMult, fateOf(keeper))
                            countFate(keeper, healing = delivered)
                            keeper.healing += delivered
                            triageCooldown = TRIAGE_COOLDOWN
                            actionTaken = true
                            keeperHealTicksCount++
                        } else {
                            if (canGiveLight() && (hot1 == null || hot2 == null)) {
                                val covered = setOfNotNull(hot1?.targetId, hot2?.targetId)
                                val hotTarget = standing()
                                    .filter { it.input.id !in covered && needsHealing(it) }
                                    .minByOrNull { it.hp / it.maxHp }
                                if (hotTarget != null) {
                                    val h = HoT(hotTarget.input.id, HOT_DURATION, healPerTick)
                                    if (hot1 == null) hot1 = h else hot2 = h
                                }
                            }
                            actionTaken = false
                        }
                    }
                }
                keeperHealingThisTick = actionTaken
                // Keeper DPS only when no consuming action taken. Keeper is pure magical
                // (physicalFraction == 0), so this is unconditionally unmitigated by armor —
                // written directly rather than routed through physicalFraction since the
                // role is fixed here.
                if (!actionTaken) {
                    val lift = presence(keeper)
                    val isCritical = during(Inspiration.LIGHTNING) && rng.nextFloat() < CRIT_CHANCE
                    val strike = if (isCritical) CRIT_DAMAGE * rng.nextFloat(1f - CRIT_SPREAD, 1f + CRIT_SPREAD) else 1f
                    val keeperDmg = rawDps(keeper.input) * healMult * fateOf(keeper) * dawnDpsMult * jMul * lift * strike * keeper.input.relicBonus * openings()
                    if (lift > 1f) presenceDamage += keeperDmg - keeperDmg / lift
                    if (isCritical) critical = keeperDmg
                    hurt(keeperDmg)
                    keeper.damage += keeperDmg
                    countStance(keeper, keeperDmg)
                    damageFromOpenings += keeperDmg - keeperDmg / openings()
                    countFate(keeper, damage = keeperDmg)
                    damageLostToCold += lostToCold(keeper, keeperDmg)
                    keeperDpsTicksCount++
                }
            }

            // Victory check after keeper DPS
            if (beaten()) {
                recordTick(t, boss)
                return buildResult(Outcome.VICTORY, t, healthLeft())
            }

            // ── Tick snapshot for in-progress replay ─────────────────────────
            recordTick(t, boss)

            // ── Check defeat ──────────────────────────────────────────────────
            if (standing().isEmpty()) {
                return buildResult(Outcome.DEFEAT, t, healthLeft())
            }
        }

        // Time ran out with someone still standing. That's how a Hold is won, and nothing else is.
        return buildResult(if (holding) Outcome.VICTORY else Outcome.STALEMATE, stage.durationSec, healthLeft())
    }

    // ── Wound type rolling ────────────────────────────────────────────────────

    // Rolls which wound types apply when a member reaches the grievous threshold.
    // Guaranteed types always apply; chance types are rolled independently.
    // Safety net: if all chance rolls miss and specs is non-empty, the first spec
    // is used as a fallback so the result is never empty.
    internal fun rollWoundTypes(specs: List<GrievousWoundSpec>, rng: Random): List<String> {
        val result = mutableListOf<String>()
        for (spec in specs) {
            if (spec.guaranteed || rng.nextFloat() < spec.chance) {
                result += spec.woundType
            }
        }
        if (result.isEmpty() && specs.isNotEmpty()) result += specs.first().woundType
        return result
    }

    // Builds the per-member wound-type map from the list of grievous member ids.
    // All grievous members share the same encounter-level specs (one roll per member).
    private fun buildGrievousWoundMap(
        grievousIds: List<String>,
        specs: List<GrievousWoundSpec>,
        rng: Random
    ): Map<String, List<String>> {
        if (specs.isEmpty()) return emptyMap()
        return grievousIds.associateWith { rollWoundTypes(specs, rng) }
    }

    // ── Top-level helpers (no MS dependency) ─────────────────────────────────

    private fun morale(m: MemberInput): Float = ((m.baseHealth + m.vitality * HEALTH_PER_VITALITY) * (if (m.otherStance && m.role == "fighter") steadied(m, OtherStance.FIGHTER_HEALTH, LeafEffect.FIGHTER_HEALTH) else 1f)).roundToInt().toFloat()

    /** What a stance costs, or the smaller cost for someone with steady hands. */
    private fun steadied(m: MemberInput, usual: Float, steady: Float) = if (m.leaf == Leaf.STEADY_HANDS) steady else usual

    private fun share(stat: Float, scale: Float) = stat / (stat + scale)

    internal fun dodgeChance(m: MemberInput): Float = share(m.agility, DODGE_SCALE)
    private fun softened(hit: Float, m: MemberInput): Float = hit * (1f - share(m.might, TOUGHNESS_SCALE)) * stanceTakes(m)

    private fun stanceTakes(m: MemberInput): Float = when {
        !m.otherStance -> 1f
        m.role == "captain" -> OtherStance.CAPTAIN_TAKES
        else -> 1f
    }

    /** How much of this person's weapon damage counts against the dead. Armor is separate, and still takes its share. */
    private fun steelBites(m: MemberInput, stage: Stage): Float = if (m.relicBonus > 1f) 1f else 1f - stage.steelLostPct / 100f
    private fun presenceBonus(captain: MemberInput): Float = share(captain.might, PRESENCE_SCALE)

    // Damage per point of the stat each role hits with. Aims for these totals over a fight,
    // with the Fighter at 100: Keeper 75 (after the time he spends healing), Captain 75, Warden 35.
    private const val WARDEN_COEF  = 1.3f
    private const val FIGHTER_COEF = 3.73f
    private const val KEEPER_COEF  = 2.84f
    private const val CAPTAIN_COEF = 2.0f   // counted for both Might and Will, so his damage is half and half

    internal fun rawDps(m: MemberInput): Float = usualDps(m) * stanceHits(m)

    /** How many times as hard their stance makes them hit. */
    private fun stanceHits(m: MemberInput): Float = when {
        m.makesOpenings -> steadied(m, OtherStance.OPENINGS_HITS, LeafEffect.OPENINGS_HITS)
        !m.otherStance -> 1f
        m.role == "warden" -> OtherStance.WARDEN_HITS
        m.role == "fighter" -> OtherStance.FIGHTER_HITS
        m.role == "keeper" -> OtherStance.KEEPER_HITS
        else -> steadied(m, OtherStance.CAPTAIN_HITS, LeafEffect.CAPTAIN_HITS)
    }

    private fun usualDps(m: MemberInput): Float = when (m.role) {
        "warden"  -> m.might * WARDEN_COEF
        // Each Fighter only hits with their own stat, which is always their higher one.
        "fighter" -> max(m.might, m.agility) * FIGHTER_COEF
        "keeper"  -> m.will * KEEPER_COEF
        "captain" -> (m.might + m.will) * CAPTAIN_COEF
        else      -> 0f
    }

    // Fraction of a member's raw damage that is physical (armor-mitigated) vs. magical
    // (bypasses armor). See master-design.md §6.9. Warden/Fighter are pure physical,
    // Keeper is pure magical, Captain splits proportionally between the might-driven and
    // will-driven terms of their own rawDps formula.
    internal fun physicalFraction(m: MemberInput): Float = when (m.role) {
        "warden", "fighter" -> 1f
        "keeper" -> 0f
        "captain" -> {
            val total = m.might + m.will
            if (total > 0f) m.might / total else 1f
        }
        else -> 1f
    }

    private fun Random.nextFloat(lo: Float, hi: Float): Float =
        lo + nextFloat() * (hi - lo)

    // Computes the incoming heal multiplier for a member who has a pending recovery buff.
    // grade × buffStep(tier) added on top of the 1.0 base.
    fun recoveryBuffMultiplier(grade: Int, tier: Int): Float {
        val step = when (tier) {
            1    -> 0.05f
            2    -> 0.07f
            3    -> 0.10f
            4    -> 0.14f
            else -> 0.05f
        }
        return 1.0f + grade * step
    }
}
