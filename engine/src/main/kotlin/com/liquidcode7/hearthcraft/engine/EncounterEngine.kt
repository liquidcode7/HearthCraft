package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.GrievousWoundSpec
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.data.model.Wave
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

private const val FULL_BAND    = 4
private const val PEN_SCALE    = 80f
const val WARD_CAP     = 3
const val GRIEVOUS_WOUNDS      = 5       // knocked down this many times, and they are out for the rest of the fight
private const val WOUND_COST   = 0.05f   // how much weaker each wound makes someone, until they've rested at home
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
private const val SPIKE_SPREAD  = 0.3f
private const val HUGE_SPREAD   = 0.15f   // the same for a huge blow, so whether someone was hurt decides it
private const val WELL_ENOUGH   = 0.9f    // of their health. Fed, and at least this well, nobody falls to one huge blow
private const val LEFT_STANDING = 0.05f   // of their health, for someone it would have dropped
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
private const val MOST_START_POISON = 0.8f      // share of the health they have. So nobody falls before the fight starts
private const val HEALING_HANDS = 3f            // how many times more poison his heals clear than the Keeper's. Less, and he can't keep up with it
private const val CAPTAIN_HEAL_FLASH_TICKS = 5     // ticks the heal badge stays visible after the instant burst

// Blows. Each one is worth the seconds since their last, so striking faster is lighter blows and not more damage.
// The first ones are spread out, so they don't all land together.
private class Rhythm(val every: Int, val first: Int)
private val RHYTHMS = mapOf("warden" to Rhythm(6, 2), "captain" to Rhythm(6, 4), "keeper" to Rhythm(6, 6), "fighter" to Rhythm(4, 4))

// Fate. Now and then someone's heal is five times as strong or their next blow is a lucky one, and then their luck is in for a while.
private const val FATE_K       = 0.001f // chance each second = fate × this. About 20 hits a fight between the four of them
private const val FATE_POWER   = 5f     // for a heal. Big enough to notice, rare enough that it adds little over a whole fight
private const val LUCKY_BLOW_SECONDS = 4f // how many more seconds' worth a lucky blow does, so it's twice as hard for the Fighter
private const val LUCK_SECONDS = 20     // how long another one is likelier
private const val LUCK_TIMES   = 8f     // how many times likelier. Nearly half of them lead to another
private const val LUCK_CAP     = 5      // in a row. After that their luck starts over, so nobody runs away with a fight

// Dread covers some of everyone's health. Their Will, the Captain's, a draught and a friend's courage each hold back a share of it.
private const val DREAD_SCALE     = 60f   // Will holds back will / (will + this). They have about 10 to 60 when they first meet it
private const val CAPTAIN_COURAGE = 0.4f  // the Captain's Will counts this much as much for everyone. Small, so it doesn't all rest on him
const val FROZEN_AT               = 0.4f  // of their health. A prepared company starts far below it, and blows push them past it now and then
private const val MOST_DREAD      = 0.95f // of anyone's health
private const val SHAKEN_FOR      = 60    // seconds until someone freed can freeze again. That's twenty to the player
private const val GUEST_DRAW      = 0.2f  // the share of blows each of them draws away from a guest. All four leave one in five

private const val START_SECONDS = 60 * FIGHT_SPEED    // a strong start lasts the first minute the player watches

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
    val hope: Float = 0f,               // how much of the dread a draught holds back, the same way
    val warmth: Float = 0f,             // how much of the cold they keep out. 0 = none, 1 = all
    val healthTimes: Float = 1f,        // the next four are from an extra in their meal. 1 = no difference
    val startDamage: Float = 1f,        // how many times harder they hit at the start
    val firstBlow: Float = 1f,          // how much of the first blow gets through
    val steadyDamage: Float = 1f,       // how much of the damage that wears them down gets through
    val hasBadBlood: Boolean = false,   // whether an enemy that feeds on them is hurt by it
    val startPoison: Float = 0f,        // share of their full health that's poisoned as they go in
    val woundPoison: Float = 0f,        // share of their full health that each blow poisons, whoever strikes it
    val skills: Map<SkillEffect, Float> = emptyMap(),   // what their skills do, and by how much
    val fromMeal: Map<SkillEffect, Float> = emptyMap(), // what two extras in their meal do, which a skill can do too
    val startHealth: Float = 1f,        // share of full health they go in with. Less than 1 after an earlier fight on the same trip
    val startWounds: Int = 0,           // wounds from earlier in the trip
    val comfort: Comfort? = null,       // from what they smoked before the fight
    val armorHealth: Float = 1f,        // how many times more health their armor gives them
    val cloakSteady: Float = 1f,        // how much of what wears them down gets through their cloak
    val relicBonus: Float = 1f          // how many times harder a relic makes their weapon hit this enemy, or the Keeper's light
) {
    /** How much of this they have, from a skill and from their meal, or 0 without either. */
    fun skill(effect: SkillEffect): Float {
        val own = skills[effect] ?: 0f
        val meal = fromMeal[effect] ?: return own
        // Nobody gets up twice, so there's nothing to add.
        return if (effect == SkillEffect.GETS_UP) max(own, meal) else own + meal
    }

    /** How much of what [effect] did was the meal's doing. */
    fun mealShare(effect: SkillEffect): Float {
        val meal = fromMeal[effect] ?: return 0f
        val own = skills[effect] ?: 0f
        return if (effect == SkillEffect.GETS_UP) (if (meal > own) 1f else 0f) else meal / (meal + own)
    }
}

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
    val fellToPoison: Map<String, Int> = emptyMap(),    // how often it brought each of them down
    val poisonCleared: Map<String, Float> = emptyMap(), // how much each of them healed away
    val bloodTaken: Float = 0f,         // health the enemy got back by feeding on them
    val badBloodDamage: Float = 0f,     // what feeding on bad blood cost it instead
    val frozenFor: Map<String, Int> = emptyMap(),       // seconds each of them couldn't act for dread
    val guestFell: Boolean = false,     // which loses the fight, however many of them still stand
    val guestLeft: Float? = null,       // share of the guest's health at the end. Null without one
    val damageLostToSteel: Float = 0f,  // what plain weapons would have done to the living
    // What each person's skills did, for the ones that can be counted: damage added, damage kept off, or times it happened.
    val fromSkills: Map<String, Map<SkillEffect, Float>> = emptyMap(),
    val fromMeals: Map<String, Map<SkillEffect, Float>> = emptyMap()    // the same, for two extras in a meal
)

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
    ): EncounterResult {
        val rng = Random(seed)
        // Bands that come in turn. The one that came first is the one they're fighting.
        class Band(val wave: Wave) { var health = wave.resolve.toFloat(); var nextSpike = 0f }
        val bands = stage.waves.map { Band(it) }
        var front: Band? = null     // null without any, or while there's nobody to fight

        // A draught only helps the steel of whoever drank it.
        fun armorAgainst(m: MemberInput, physMit: Float = (front?.wave?.physMitPct ?: stage.physMitPct) / 100f): Float = physMit * (1f - min(1f, m.draughtPotency / PEN_SCALE))

        // Physical/magical output split, per member — static for the whole fight since
        // the armor and stats don't change mid-encounter. Complement of this value is the
        // magical fraction. Consumed by the live-combat-visibility UI to color DPS bars.
        val physFractionByMember: Map<String, Float> = members.associate { m ->
            val physFrac = physicalFraction(m)
            val usualArmor = if (bands.isEmpty()) stage.physMitPct else bands.sumOf { (it.wave.physMitPct * it.wave.resolve).toDouble() }.toFloat() / stage.resolve
            val physTerm = physFrac * (1f - armorAgainst(m, usualArmor / 100f)) * steelBites(m, stage)
            val magicTerm = 1f - physFrac
            val total = physTerm + magicTerm
            m.id to (if (total > 0f) physTerm / total else 1f)
        }

        // Member state — MS is intentionally defined inside resolve()
        data class MS(
            val input: MemberInput,
            var hp: Float = morale(input) * input.startHealth,
            val fullHp: Float = morale(input),
            var maxHp: Float = fullHp,          // the most they can have, which is less under dread
            var wounds: Int = input.startWounds,
            var poison: Float = min(maxHp / input.healthTimes * input.startPoison, hp * MOST_START_POISON),
            var poisonFalls: Int = 0,
            var poisonCleared: Float = 0f,      // from anyone, by them
            var grievous: Boolean = false,
            var isUntouched: Boolean = true,    // no blow has landed on them yet
            var damage: Float = 0f,         // done so far
            var nextBlowIn: Int = RHYTHMS[input.role]?.first ?: 1,
            var luckWaits: Boolean = false,     // for their next blow
            var luckyLeft: Int = if (input.comfort == Comfort.LUCKY_START) ComfortEffect.LUCKY_BLOWS else 0,
            var luckFollows: Boolean = false,   // the blow after a lucky one, with the skill for it
            var hasDodged: Boolean = false,     // and not struck since
            var shaken: Float = 0f,             // the dread that blows have left on them, on top of what's always there
            var isFrozen: Boolean = false,      // by dread, so they can't do anything
            var braveUntil: Int = 0,            // and can't be again until then
            var frozenFor: Int = 0,             // seconds so far
            var hasRisen: Boolean = false,      // on their own, which they can do once
            var upFor: Int = 0,                 // seconds on their feet without falling
            var downFor: Int = 0,
            val fromSkills: MutableMap<SkillEffect, Float> = mutableMapOf(),
            var healing: Float = 0f,
            var luckyFor: Int = 0,          // seconds that another strike of Fate is likelier
            var inARow: Int = 0,
            var hadSecondWind: Boolean = false,
            var wasHit: Boolean = false,        // and hasn't struck since
            var hitsTaken: Int = 0,             // blows that landed on them
            var hasHealed: Boolean = false,     // the same
            var healedUntil: Int = 0,           // while a heal makes them hit harder
            var safeUntil: Int = 0,             // while nothing can hurt them
            var shieldedBy: MS? = null,         // whose heal takes the edge off the next blow
            val recoveryBuffMult: Float = input.recoveryBuffMult
        )

        /** The health they have before they fall, which is less with poison in them. */
        fun spare(m: MS): Float = m.hp - m.poison

        /** How much poison a blow would leave in them, from the enemy or from their own bad blood. What helps with slow damage helps with this, and what softens a blow doesn't. A meal that makes them healthier doesn't make their blood any worse. */
        fun poisonFor(m: MS): Float = (stage.poison + m.maxHp / m.input.healthTimes * m.input.woundPoison) * m.input.steadyDamage * m.input.cloakSteady

        /** Whether a blow this hard would bring them down. */
        fun wouldDown(m: MS, damage: Float): Boolean =
            spare(m) - damage - poisonFor(m) <= 0f

        /** Remembers what a skill did, for the report. */
        fun countSkill(m: MS, effect: SkillEffect, amount: Float) {
            if (amount > 0f) m.fromSkills[effect] = (m.fromSkills[effect] ?: 0f) + amount
        }

        /** Everyone's part of what was counted, leaving out whoever has none. */
        fun List<MS>.sharesOf(share: (MS, SkillEffect) -> Float): Map<String, Map<SkillEffect, Float>> =
            associate { m -> m.input.id to m.fromSkills.mapValues { (effect, amount) -> amount * share(m, effect) }.filterValues { it > 0f } }.filterValues { it.isNotEmpty() }

        fun fall(m: MS) {
            m.hp = min(m.hp, 0f)
            m.poison = 0f
            m.wounds++
            if (m.wounds >= GRIEVOUS_WOUNDS) m.grievous = true
        }

        /** Heals up to full, and returns how much that was. Any poison is cleared first, and that's part of the healing [by] someone. [onPoison] is how many times more it does to that. */
        fun applyHeal(m: MS, amount: Float, by: MS = m, onPoison: Float = 1f): Float {
            val cleared = min(m.poison, max(0f, amount * onPoison))     // a heal can be a hair below 0, when the mana has just run out
            m.poison -= cleared
            by.poisonCleared += cleared
            val given = min(m.maxHp - m.hp, amount - cleared / onPoison)
            m.hp += given
            return cleared + given
        }

        fun addPoison(m: MS, amount: Float) {
            if (amount <= 0f || m.hp <= 0f) return
            m.poison += amount
            if (spare(m) > 0f) return
            m.poisonFalls++
            fall(m)
            m.hp = 0f
        }

        fun applyDamage(m: MS, damage: Float, invulnerable: Boolean = false) {
            if (damage > 0f && m.hp > 0f) {
                m.hp -= damage
                if (invulnerable && m.hp < 1f) {
                    m.hp = 1f
                } else if (spare(m) <= 0f) {
                    if (m.hp > 0f) { m.poisonFalls++; m.hp = 0f }     // the blow alone wouldn't have done it
                    fall(m)
                } else if (m.input.comfort == Comfort.SECOND_WIND && !m.hadSecondWind && m.hp < ComfortEffect.WIND_BELOW * m.maxHp) {
                    m.hadSecondWind = true
                    applyHeal(m, ComfortEffect.WIND_GIVES * m.maxHp)
                }
            }
        }

        val party = members.map { MS(it) }.toMutableList()
        fun isUp(m: MS): Boolean = !m.grievous && m.hp > 0f
        fun canAct(m: MS): Boolean = isUp(m) && !m.isFrozen
        // Asked for many times a second, so every possible answer is made once.
        val whoCanStand = Array(1 shl party.size) { up -> party.filterIndexed { i, _ -> up shr i and 1 == 1 } }
        val standing = {
            var up = 0
            for (i in party.indices) if (isUp(party[i])) up = up or (1 shl i)
            whoCanStand[up]
        }
        val active    = { party.filter { !it.grievous } }

        var now = 0
        var boss = stage.resolve.toFloat()
        val holding = stage.objective == FightType.HOLD
        var bloodTaken = 0f
        var badBloodDamage = 0f
        // It's beaten at this much health: nothing left, unless it's the kind that gives up early.
        val beatenAt = if (stage.objective == FightType.FEND_OFF) stage.resolve * stage.breaksAtPct / 100f else 0f

        // What can't be beaten doesn't lose health. The damage still counts on the meters.
        fun hurt(damage: Float) {
            if (holding) return
            if (bands.isEmpty()) { boss -= damage; return }
            // What's left over from finishing one band goes to the next, if it's here.
            var left = damage
            for (band in bands) if (left > 0f && band.health > 0f && band.wave.arrivesAtSec <= now) {
                val taken = min(band.health, left)
                band.health -= taken
                left -= taken
            }
            boss = bands.map { it.health }.sum()
        }
        fun beaten() = !holding && boss <= beatenAt
        fun isNearlyBeaten() = !holding && boss - beatenAt < SkillRules.NEAR_END * (stage.resolve - beatenAt)
        fun healthLeft(): Float = if (holding) 1f else max(0f, boss / stage.resolve)

        var rescues = 0
        var wardGuards = 0
        var takenByWarden = 0f      // while he holds the line for everyone
        var presenceDamage = 0f
        var captainDownSec = 0

        // Per-member combat accumulators — surfaced on EncounterResult for the recap UI.
        var keeperHealTicksCount = 0
        var keeperDpsTicksCount  = 0
        val snapshots = mutableListOf<TickSnapshot>()
        var nextSpike = (stage.spikeIntervalSec * rng.nextDouble(0.5, 1.5)).toFloat()
        val warden = party.find { it.input.role == "warden" }
        val keeper = party.find { it.input.role == "keeper" }
        val fighter = party.find { it.input.role == "fighter" }
        val captain = party.find { it.input.role == "captain" }

        // What the others' damage is multiplied by. The moment he falls they lose heart, and they
        // never had it if he stayed home.
        fun captainStands() = captain != null && isUp(captain)
        fun presence(m: MS): Float = when {
            captainStands() -> 1f + presenceBonus(captain!!.input)
            else -> LOST_HEART_DAMAGE
        }
        fun hurtMore(): Float = if (captainStands()) 1f else LOST_HEART_HURT

        /** Whoever stands with the most of a skill that works on the whole enemy, or on everyone. Two of them don't add up. */
        val whoHas = SkillEffect.entries.map { effect -> party.filter { it.input.skill(effect) > 0f }.sortedByDescending { it.input.skill(effect) } }
        fun strongest(effect: SkillEffect): MS? = whoHas[effect.ordinal].firstOrNull(::isUp)

        val guest = stage.guest
        var guestHp = guest?.health ?: 0f

        /** The share of the dread that gets past the Captain, while he can hold it back, and a friend's courage. A guest's fades as they're hurt. */
        fun dreadLetThrough(): Float {
            val held = stage.dreadHeldPct / 100f * (if (guest == null) 1f else max(0f, guestHp / guest.health))
            val led = if (captain != null && canAct(captain)) CAPTAIN_COURAGE * share(captain.input.will, DREAD_SCALE) else 0f
            return (1f - held) * (1f - led)
        }

        /** Covers as much of their health as the dread can now. Whoever it covers too much of freezes until it fades or someone frees them. */
        fun feelDread() {
            if (stage.dread <= 0) return
            val through = dreadLetThrough()
            for (m in party) {
                m.shaken *= max(0f, 1f - stage.dreadFades * m.input.will / DREAD_SCALE)
                val covered = min(MOST_DREAD, (stage.dread + m.shaken) / 100f * through * (1f - m.input.hope) * (1f - share(m.input.will, DREAD_SCALE)))
                m.maxHp = m.fullHp * (1f - covered)
                m.hp = min(m.hp, m.maxHp)
                m.isFrozen = isUp(m) && now > m.braveUntil && covered > FROZEN_AT
                if (m.isFrozen) m.frozenFor++
            }
        }

        // When each of these last happened, and how long it lasts from there
        var ralliedUntil = 0
        var fallRalliedUntil = 0
        var healingShinesUntil = 0
        var isBlunted = false       // the enemy's next blow
        var willBeBlunted = false   // the one after this second's
        var hasStruck = false       // the enemy, this second
        var fallsSoFar = members.sumOf { it.startWounds }

        val rescuesAtStart = RESCUES + (keeper?.input?.skill(SkillEffect.MORE_RESCUES) ?: 0f).roundToInt()
        var rescuesLeft = rescuesAtStart
        var passedBy: MS? = null    // whose luck is waiting for the next friends to strike
        var passesLeft = 0          // and for how many of them

        fun startTimes(m: MS, second: Int): Float = if (second <= START_SECONDS) m.input.startDamage else 1f

        // Cold slows whatever someone does, whether that's fighting or healing. So does each wound.
        fun warmEnough(m: MS): Float = 1f - stage.cold / 100f * (1f - m.input.warmth)
        fun woundCost(m: MS): Float = WOUND_COST * (if (m.input.comfort == Comfort.SHRUG_IT_OFF) ComfortEffect.WOUNDS_FELT else 1f)
        var firstFallAt: Int? = null
        fun courage(m: MS): Float {
            val since = firstFallAt ?: return 1f
            return if (m.input.comfort == Comfort.COURAGE && now - since < ComfortEffect.COURAGE_SEC) ComfortEffect.COURAGE_GIVES else 1f
        }
        fun vigor(m: MS): Float = warmEnough(m) * (1f - woundCost(m) * min(m.wounds, GRIEVOUS_WOUNDS - 1)) * courage(m)
        var damageLostToCold = 0f
        var healingLostToCold = 0f
        var damageLostToSteel = 0f
        fun lostToCold(m: MS, done: Float): Float = done / warmEnough(m) - done

        fun hope(): Float = 1f + ComfortEffect.HOPE_EACH * standing().count { it.input.comfort == Comfort.HOPE }

        val secondsLeft = IntArray(Inspiration.entries.size)     // of each inspiration under way
        fun during(what: Inspiration) = secondsLeft[what.ordinal] > 0

        val lightAtStart = keeper?.input?.let {
            LIGHT_PER_VITALITY * (1f + it.skill(SkillEffect.MORE_MANA)) * (it.unfedVitality + LIGHT_FROM_FOOD * (it.vitality - it.unfedVitality))
        } ?: 0f
        var hadLastLight = false
        var light = lightAtStart

        fun needsHealing(m: MS): Boolean = spare(m) < HURT_ENOUGH * m.maxHp

        /** How much stronger a heal is with their skills. */
        fun healTimes(from: MS, to: MS): Float =
            (1f + from.input.skill(SkillEffect.HEALS_STRONGER)) *
                (if (spare(to) < SkillRules.NEARLY_DOWN * to.maxHp) 1f + from.input.skill(SkillEffect.HEALS_THE_WORST) else 1f) *
                (if (light <= 0f) 1f + from.input.skill(SkillEffect.HEALS_WITHOUT_MANA) else 1f)

        /** What else a heal does. [wasNearlyDown] and [wasDry] are from before it. */
        fun afterHeal(from: MS, to: MS, healed: Float, wasNearlyDown: Boolean, wasDry: Boolean) {
            if (healed <= 0f || from.input.skills.isEmpty()) return
            fun share(effect: SkillEffect) = countSkill(from, effect, healed - healed / (1f + from.input.skill(effect)))
            share(SkillEffect.HEALS_STRONGER)
            if (wasNearlyDown) share(SkillEffect.HEALS_THE_WORST)
            if (wasDry) share(SkillEffect.HEALS_WITHOUT_MANA)
            from.hasHealed = true
            if (from.input.skill(SkillEffect.HEALED_ARE_SHIELDED) > 0f) to.shieldedBy = from
            if (from.input.skill(SkillEffect.HEALED_HIT_HARDER) > 0f)
                to.healedUntil = now + (SkillRules.A_WHILE * (1f + from.input.skill(SkillEffect.HEALED_FOR_LONGER))).roundToInt()
            if (from === keeper) healingShinesUntil = now + SkillRules.A_WHILE
            val shared = from.input.skill(SkillEffect.HEALS_SHARED)
            if (shared > 0f) countSkill(from, SkillEffect.HEALS_SHARED, standing().filter { it !== to }.map { applyHeal(it, healed * shared, by = from) }.sum())
        }

        /** The Keeper heals someone, and it takes that much of his light. Someone well rested gets more from the same light, and so does a lucky heal. */
        fun giveLight(m: MS, amount: Float, fate: Float): Float {
            val free = during(Inspiration.LAURELIN)
            val wasNearlyDown = spare(m) < SkillRules.NEARLY_DOWN * m.maxHp
            val more = m.recoveryBuffMult * fate * healTimes(keeper!!, m)
            val healed = applyHeal(m, (if (free) amount else min(amount, light)) * more, by = keeper)
            if (!free) light -= healed / more
            if (light <= 0f && keeper.input.comfort == Comfort.LAST_LIGHT && !hadLastLight) {
                hadLastLight = true
                light = lightAtStart * ComfortEffect.LIGHT_GIVES
            }
            healingLostToCold += lostToCold(keeper, healed)
            afterHeal(keeper, m, healed, wasNearlyDown, wasDry = false)
            return healed
        }

        /** [taken] is what got through. */
        fun countLess(m: MS, taken: Float) = countSkill(m, SkillEffect.TAKES_LESS, taken / takes(m.input) - taken)

        /** What takes the edge off a blow besides their own stats, and whose skill it is. */
        class Softer(val from: MS, val effect: SkillEffect)
        fun softening(target: MS?): List<Softer> = buildList {
            fun add(from: MS?, effect: SkillEffect) { if (from != null && from.input.skill(effect) > 0f) add(Softer(from, effect)) }
            add(target, SkillEffect.BLOWS_HURT_LESS)     // null for the guest, who has no skills
            add(target?.shieldedBy, SkillEffect.HEALED_ARE_SHIELDED)
            strongest(SkillEffect.SHELTERS)?.let { if (it !== target) add(it, SkillEffect.SHELTERS) }
            add(strongest(SkillEffect.ENEMY_HITS_SOFTER), SkillEffect.ENEMY_HITS_SOFTER)
            if (now <= healingShinesUntil) add(strongest(SkillEffect.HEALING_DAZZLES), SkillEffect.HEALING_DAZZLES)
            if (isBlunted) add(warden, SkillEffect.BLUNTS)
        }

        /** An enemy that lives on blood gets some of its health back from what a blow took, or loses it if the blood was bad. */
        fun feedOn(target: MS, taken: Float) {
            if (taken <= 0f || stage.takesBlood <= 0f || holding) return
            if (target.input.hasBadBlood) {
                val lost = min(boss, taken * stage.badBloodCosts)
                boss -= lost
                badBloodDamage += lost
            } else {
                val gained = min(stage.resolve - boss, taken * stage.takesBlood)
                boss += gained
                bloodTaken += gained
            }
        }

        /** A blow lands on them, less whatever softens it. */
        fun land(target: MS, hit: Float, softer: List<Softer>) {
            countLess(target, hit)
            for (it in softer) { val share = it.from.input.skill(it.effect); countSkill(it.from, it.effect, hit / (1f - share) - hit) }
            target.shieldedBy = null
            val before = target.hp
            applyDamage(target, hit)
            feedOn(target, before - max(0f, target.hp))
            addPoison(target, poisonFor(target))
            target.wasHit = true
            target.hitsTaken++
            target.shaken += stage.dreadPerBlow
            if (target.input.skill(SkillEffect.BLUNTS) > 0f) willBeBlunted = true
            if (target.input.skill(SkillEffect.RALLIES) > 0f) ralliedUntil = now + SkillRules.A_WHILE
        }

        val moreGuards = (warden?.input?.skill(SkillEffect.MORE_GUARDS) ?: 0f).roundToInt()
        val guards = WARD_CAP + moreGuards
        val guardsForFriends = if ((warden?.input?.skill(SkillEffect.GUARDS_ANYONE) ?: 0f) > 0f) SkillRules.FRIENDS_GUARDED + moreGuards else 0
        var friendsGuarded = 0

        /** One hit on [target]. They might dodge it, or the Warden might take it for them. */
        fun strike(target: MS, roll: Float, isHuge: Boolean = false) {
            if (during(Inspiration.BARUK_KHAZAD) && warden != null) {
                val hit = softened(roll, warden.input)
                takenByWarden += hit
                val before = warden.hp
                applyDamage(warden, hit, invulnerable = true)
                feedOn(warden, before - warden.hp)
                return
            }
            val isDodged = rng.nextFloat() < dodgeChance(target.input)
            if (roll <= 0f) return                  // some fights have no blows
            if (isDodged) {
                target.hasDodged = true
                if (target.input.skill(SkillEffect.DODGES) > 0f) countSkill(target, SkillEffect.DODGES, 1f)
                return
            }
            hasStruck = true
            if (now <= target.safeUntil) {
                countSkill(keeper!!, SkillEffect.RISEN_ARE_SAFE, 1f)
                return
            }
            fun onto(m: MS, softer: List<Softer>): Float {
                val hit = softer.fold(softened(roll, m.input)) { hit, it -> hit * (1f - it.from.input.skill(it.effect)) }
                val isWell = isHuge && m.input.grade != null && spare(m) >= WELL_ENOUGH * m.maxHp
                return if (isWell) min(hit, spare(m) - LEFT_STANDING * m.maxHp) else hit
            }
            val softer = softening(target)
            val hit = onto(target, softer) * (if (target.isUntouched) target.input.firstBlow else 1f)
            target.isUntouched = false
            if (warden != null && target !== warden && canAct(warden) && wouldDown(target, hit)) {
                val his = softening(warden)
                val onHim = onto(warden, his)
                // Shields are for the Keeper. Guarding the others is counted apart, and never costs him his own life.
                val isShield = target === keeper && wardGuards < guards
                if (isShield || (target !== keeper && friendsGuarded < guardsForFriends && !wouldDown(warden, onHim))) {
                    if (isShield) wardGuards++ else friendsGuarded++
                    land(warden, onHim, his)
                    if (!isShield) countSkill(warden, SkillEffect.GUARDS_ANYONE, 1f)
                    if (wardGuards > WARD_CAP || friendsGuarded > SkillRules.FRIENDS_GUARDED) countSkill(warden, SkillEffect.MORE_GUARDS, 1f)
                    if (isUp(warden)) countSkill(warden, SkillEffect.GUARDING_HEALS, applyHeal(warden, warden.maxHp * warden.input.skill(SkillEffect.GUARDING_HEALS)))
                    return
                }
            }
            land(target, hit, softer)
        }

        /** Who a blow meant for [target] really goes to. */
        fun drawnTo(target: MS, roll: Float): MS {
            val draw = warden?.input?.skill(SkillEffect.DRAWS_BLOWS) ?: 0f
            if (draw <= 0f || roll <= 0f || target === warden || !canAct(warden!!) || wouldDown(warden, softened(roll, warden.input)) || rng.nextFloat() >= draw) return target
            countSkill(warden, SkillEffect.DRAWS_BLOWS, 1f)
            return warden
        }

        /** A blow meant for the guest. They count as a friend, so whatever protects a friend protects them too. True if it got through and felled them. */
        fun strikeGuest(roll: Float): Boolean {
            if (during(Inspiration.BARUK_KHAZAD) && warden != null) { strike(warden, roll); return false }
            hasStruck = true
            val softer = softening(null)
            val hit = softer.fold(roll) { hit, it -> hit * (1f - it.from.input.skill(it.effect)) }
            if (warden != null && canAct(warden)) {
                val his = softening(warden)
                val onHim = his.fold(softened(roll, warden.input)) { hit, it -> hit * (1f - it.from.input.skill(it.effect)) }
                val draw = warden.input.skill(SkillEffect.DRAWS_BLOWS)
                if (draw > 0f && !wouldDown(warden, onHim) && rng.nextFloat() < draw) {
                    countSkill(warden, SkillEffect.DRAWS_BLOWS, 1f)
                    strike(warden, roll)
                    return false
                }
                if (hit >= guestHp && friendsGuarded < guardsForFriends && !wouldDown(warden, onHim)) {
                    friendsGuarded++
                    land(warden, onHim, his)
                    countSkill(warden, SkillEffect.GUARDS_ANYONE, 1f)
                    if (friendsGuarded > SkillRules.FRIENDS_GUARDED) countSkill(warden, SkillEffect.MORE_GUARDS, 1f)
                    countSkill(warden, SkillEffect.GUARDING_HEALS, applyHeal(warden, warden.maxHp * warden.input.skill(SkillEffect.GUARDING_HEALS)))
                    return false
                }
            }
            for (it in softer) { val share = it.from.input.skill(it.effect); countSkill(it.from, it.effect, hit / (1f - share) - hit) }
            guestHp = max(0f, guestHp - hit)
            return guestHp <= 0f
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
        val captainHealsEvery = (CAPTAIN_HEAL_INTERVAL / (1f + (captain?.input?.skill(SkillEffect.HEALS_OFTEN) ?: 0f))).roundToInt()
        var captainHealCooldown = captainHealsEvery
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
            if (rng.nextFloat() >= m.input.fate * FATE_K * (1f + m.input.skill(SkillEffect.LUCKIER)) * (if (isLucky) LUCK_TIMES else 1f)) {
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
            if (damage + healing <= 0f) return
            if (m.input.id !in fateDealt && m.input.id !in fateHealed) {
                fateHits++
                fateBestRun = maxOf(fateBestRun, m.inARow)
            }
            fateDamage += damage
            if (damage > 0f) tally(fateDealt, m, damage)
            if (healing > 0f) tally(fateHealed, m, healing)
        }

        fun countLuckyHeal(m: MS, healing: Float) { if (m.input.id in fated) countFate(m, healing = healing) }

        fun fateHitsNow(): List<FateHit> = (fateDealt.keys + fateHealed.keys).map { id ->
            val dealt = fateDealt[id]
            FateHit(id, dealt ?: fateHealed.getValue(id), isHealing = dealt == null, inARow = party.first { it.input.id == id }.inARow)
        }

        // Blows
        class Bleed(val from: MS, val skill: SkillEffect, val perSecond: Float, var secondsLeft: Int)
        val bleeds = mutableListOf<Bleed>()
        var opened = emptySet<String>()             // the friends who can strike at an opening
        var jitter = 1f                             // this second's. Nobody hits exactly as hard each time

        fun leaveBleeding(m: MS, damage: Float) {
            if (!stage.canBleed) return
            fun add(skill: SkillEffect, share: Float) {
                if (share > 0f) bleeds.add(Bleed(m, skill, damage * share / SkillRules.BLEED_SECONDS, SkillRules.BLEED_SECONDS))
            }
            add(SkillEffect.BLEEDING, m.input.skill(SkillEffect.BLEEDING))
            add(SkillEffect.BLEEDING_GROWS, m.input.skill(SkillEffect.BLEEDING_GROWS) * min(1f, m.upFor.toFloat() / SkillRules.BLEED_FULL_AFTER))
        }

        /** It goes on even if whoever did it has fallen. */
        fun bleedOn() {
            for (bleed in bleeds) {
                hurt(bleed.perSecond)
                bleed.from.damage += bleed.perSecond
                countSkill(bleed.from, bleed.skill, bleed.perSecond)
                bleed.secondsLeft--
            }
            bleeds.removeAll { it.secondsLeft == 0 }
        }

        /** How many times harder this blow is because of an opening. That uses it up, for them or for everyone. */
        fun takeOpening(m: MS): Float {
            if (m.input.id !in opened || fighter == null) return 1f
            opened = if (fighter.input.skill(SkillEffect.OPENING_FOR_ALL) > 0f) opened - m.input.id else emptySet()
            return 1f + fighter.input.skill(SkillEffect.OPENING)
        }

        /** What makes a blow harder besides luck and openings, and whose skill it is. */
        class Harder(val from: MS, val effect: SkillEffect, val amount: Float)
        fun hardening(m: MS): List<Harder> = buildList {
            /** [share] is for a skill that builds up: how much of it they have so far. */
            fun add(from: MS?, effect: SkillEffect, share: Float = 1f) { if (from != null && from.input.skill(effect) * share > 0f) add(Harder(from, effect, from.input.skill(effect) * share)) }
            add(m, SkillEffect.HITS_HARDER)
            if (m.hp > m.maxHp / 2) add(m, SkillEffect.HARDER_WHILE_WELL)
            if (m.wasHit) add(m, SkillEffect.ANSWERS_HIT)
            if (m.hasDodged) add(m, SkillEffect.ANSWERS_DODGE)
            if (light > lightAtStart / 2) add(m, SkillEffect.HARDER_WITH_MANA)
            if (firstFallAt != null) add(m, SkillEffect.HARDER_ONCE_FALLEN)
            if (m.hasHealed) add(m, SkillEffect.HARDER_AFTER_HEAL)
            if (isNearlyBeaten()) add(m, SkillEffect.HARDER_NEAR_END)
            add(m, SkillEffect.HARDER_EACH_HIT, min(m.hitsTaken, SkillRules.HITS_COUNTED).toFloat())
            if (now <= ralliedUntil) add(warden, SkillEffect.RALLIES)
            if (now <= m.healedUntil) add(keeper, SkillEffect.HEALED_HIT_HARDER)
            if (now <= fallRalliedUntil) add(captain, SkillEffect.FALL_RALLIES)
            strongest(SkillEffect.LIFTS)?.let { if (it !== m) add(it, SkillEffect.LIFTS) }
            strongest(SkillEffect.LIFTS_GROW)?.let { add(it, SkillEffect.LIFTS_GROW, min(1f, it.upFor.toFloat() / SkillRules.LIFT_FULL_AFTER)) }
            add(strongest(SkillEffect.ENEMY_TAKES_MORE), SkillEffect.ENEMY_TAKES_MORE)
            if (now <= healingShinesUntil) add(strongest(SkillEffect.HEALING_WEAKENS), SkillEffect.HEALING_WEAKENS)
        }

        /** What a blow gives back to them, or to the others. Luck that was passed to them doesn't count as theirs. */
        fun afterBlow(m: MS, isLucky: Boolean) {
            if (m.input.skills.isEmpty() && m.input.fromMeal.isEmpty()) return
            countSkill(m, SkillEffect.BLOWS_HEAL, applyHeal(m, m.maxHp * m.input.skill(SkillEffect.BLOWS_HEAL)))
            if (m === keeper) {
                val given = min(lightAtStart - light, lightAtStart * m.input.skill(SkillEffect.BLOWS_GIVE_MANA))
                light += given
                countSkill(m, SkillEffect.BLOWS_GIVE_MANA, given)
            }
            if (!isLucky) return
            val passes = m.input.skill(SkillEffect.LUCK_PASSES)
            if (passes > 0f) { passedBy = m; passesLeft = passes.roundToInt() }
            val forAll = m.input.skill(SkillEffect.LUCK_HEALS_ALL)
            if (forAll > 0f) countSkill(m, SkillEffect.LUCK_HEALS_ALL, standing().map { applyHeal(it, it.maxHp * forAll, by = m) }.sum())
        }

        /** One more second for someone who's fighting. Strikes if it's time to. */
        fun fightOn(m: MS) {
            if (m.isFrozen || (bands.isNotEmpty() && front == null)) return
            if (--m.nextBlowIn > 0) return
            val every = RHYTHMS[m.input.role]?.every ?: 1
            m.nextBlowIn = every

            val isSure = m.luckWaits || m.luckyLeft > 0
            val passer = passedBy?.takeIf { it !== m && passesLeft > 0 }
            if (passer != null) passesLeft--
            val isLucky = isSure || m.luckFollows || passer != null
            val isPassed = passer != null && !isSure && !m.luckFollows
            val lucky = if (isLucky) 1f + LUCKY_BLOW_SECONDS / every else 1f
            val isFollowing = m.luckFollows && !isSure
            m.luckFollows = isSure && m.input.skill(SkillEffect.LUCK_FOLLOWS) > 0f
            m.luckWaits = false
            if (m.luckyLeft > 0) m.luckyLeft--

            val opening = takeOpening(m)
            val harder = hardening(m)
            val times = harder.fold(1f) { all, it -> all * (1f + it.amount) }
            m.hasDodged = false
            m.wasHit = false
            m.hasHealed = false

            val lift = if (m === captain) 1f else presence(m)
            val dawn = if (during(Inspiration.RED_DAWN)) DAWN_DAMAGE else 1f
            val raw = rawDps(m.input) * every * jitter * lift * dawn * vigor(m) * startTimes(m, now) * lucky * opening * times
            // Armor and the dead only take from steel. A relic lifts the weapon, or the Keeper's light.
            val steel = raw * physicalFraction(m.input) * m.input.relicBonus * (1f - armorAgainst(m.input))
            val light = raw * (1f - physicalFraction(m.input)) * (if (m === keeper) m.input.relicBonus else 1f) * (1f + stage.lightHurtsPct / 100f)
            val done = steel * steelBites(m.input, stage) + light

            hurt(done)
            m.damage += done
            if (isLucky) {
                countFate(m, damage = done)
                if (m.input.skill(SkillEffect.LUCKIER) > 0f) countSkill(m, SkillEffect.LUCKIER, 1f)
            }
            damageLostToSteel += steel * (1f - steelBites(m.input, stage))
            damageLostToCold += lostToCold(m, done)
            if (lift > 1f) presenceDamage += done - done / lift
            for (it in harder) countSkill(it.from, it.effect, done - done / (1f + it.amount))
            if (isFollowing) countSkill(m, SkillEffect.LUCK_FOLLOWS, done - done / lucky)
            if (isPassed) countSkill(passer!!, SkillEffect.LUCK_PASSES, done - done / lucky)
            if (opening > 1f) countSkill(fighter!!, SkillEffect.OPENING, done - done / opening)

            leaveBleeding(m, done)
            if (isLucky && m.input.skill(SkillEffect.OPENING) > 0f) opened = party.filter { it !== m }.map { it.input.id }.toSet()
            afterBlow(m, isLucky = isLucky && !isPassed)
        }

        /** Getting up without the Keeper, once and after a moment on the ground. */
        fun canGetUp(m: MS) = m.input.skill(SkillEffect.GETS_UP) > 0f && !m.hasRisen && !m.grievous

        fun getUp(m: MS) {
            m.upFor = if (isUp(m)) m.upFor + 1 else 0
            m.downFor = if (isUp(m)) 0 else m.downFor + 1
            if (m.downFor < SkillRules.DOWN_FOR || !canGetUp(m)) return
            m.hasRisen = true
            m.hp = m.maxHp * m.input.skill(SkillEffect.GETS_UP)
            countSkill(m, SkillEffect.GETS_UP, 1f)
        }

        // Dark Hours and inspirations
        val inspired = mutableListOf<Inspiration>()
        val answered = mutableSetOf<String>()       // each person has one inspiration in them
        var darkHours = 0
        var darkHourShown = 0
        var kindledFor = 0
        var secondsOffHold = 0

        var keeperHealingThisTick = false  // set once the Keeper has acted

        fun canGiveLight() = light > 0f || during(Inspiration.LAURELIN)
        fun canRescue() = keeper != null && canAct(keeper) &&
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
                Inspiration.RED_DAWN -> {
                    standing().forEach { m.healing += applyHeal(it, DAWN_HEAL * it.maxHp, by = m) }
                    // Fewer wounds can put someone who was out for good back within the Keeper's reach.
                    party.forEach { it.wounds = max(0, it.wounds - DAWN_WOUNDS); it.grievous = it.grievous && it.wounds >= GRIEVOUS_WOUNDS }
                }
                Inspiration.BARUK_KHAZAD -> { m.hp = m.maxHp; m.poison = 0f; takenByWarden = 0f }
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

        fun guestStands() = guest != null && guestHp > 0f
        val inspiredBy = if (newStrength) BEAUTY_CHANCE else 0f

        fun rollFor(chance: Float) {
            val ready = standing().filter { it.input.id !in answered && !it.isFrozen }
            if (ready.isEmpty()) return
            // Everyone has an even share of the chance, and a skill makes someone's own share bigger.
            val each = (chance + inspiredBy) * (if (guestStands()) guest!!.inspires else 1f) / ready.size
            // The skills only help with the first. When they helped with every one, they beat every other plan.
            val isFirst = inspired.isEmpty()
            fun likelier(m: MS) = if (isFirst) m.input.skill(SkillEffect.INSPIRED) else 0f
            val inspirer = strongest(SkillEffect.INSPIRES_ALL).takeIf { isFirst }
            val forAll = 1f + (inspirer?.input?.skill(SkillEffect.INSPIRES_ALL) ?: 0f)
            var roll = rng.nextFloat()
            for (m in ready) {
                roll -= each * (1f + likelier(m)) * forAll
                if (roll >= 0f) continue
                if (likelier(m) > 0f) countSkill(m, SkillEffect.INSPIRED, 1f)
                if (inspirer != null) countSkill(inspirer, SkillEffect.INSPIRES_ALL, 1f)
                return inspire(m)
            }
        }

        var isDark = false

        /** It's dark once nobody can be got back up and two are down or close to it, and it lasts until fewer than two are. */
        fun checkForDarkHour() {
            fun inTrouble(below: Float) = party.count { it.grievous || spare(it) < below * it.maxHp } >= 2
            if (isDark) {
                isDark = inTrouble(DARK_UNTIL)
            } else if (standing().isNotEmpty() && !canRescue() && inTrouble(SECOND_IN_TROUBLE)) {
                isDark = true
                darkHours++
                darkHourShown = DARK_HOUR_SHOWN
                rollFor(inspirationChance(standing().map { it.input.grade }) * DARK_HOUR_ANSWERS * hope())
            }
        }

        /** Everything helping or hurting someone as this second ends. Skills that never switch on or off aren't here. */
        fun effectsOn(m: MS): List<Effect> = buildList {
            fun state(what: State, amount: Int = 0, until: Int = 0) { add(Effect(what.name, amount = amount, until = until)) }
            fun skill(from: MS?, effect: SkillEffect, until: Int = 0, amount: Int = 0) {
                if (from != null && effect in from.input.skills) add(Effect(effect.name, EffectSource.SKILL, from.input.id, until, amount))
            }
            fun percent(share: Float) = (share * 100).roundToInt()

            if (m.wounds > 0) state(State.WOUNDS, amount = m.wounds)
            if (!isUp(m)) return@buildList

            if (m.isFrozen) state(State.FROZEN)
            if (m.braveUntil > now) state(State.FREED, until = m.braveUntil)
            if (m.maxHp < m.fullHp) state(State.DREAD, amount = percent(1f - m.maxHp / m.fullHp))
            if (m.poison > 0f) state(State.POISONED, amount = percent(m.poison / m.maxHp))
            if (warmEnough(m) < 1f) state(State.COLD, amount = percent(1f - warmEnough(m)))
            if (captain != null && m !== captain && !captainStands()) state(State.LOST_HEART)

            if (hot1?.targetId == m.input.id || hot2?.targetId == m.input.id) state(State.HEALING)
            if (now < m.safeUntil) skill(keeper, SkillEffect.RISEN_ARE_SAFE, until = m.safeUntil)
            skill(m.shieldedBy, SkillEffect.HEALED_ARE_SHIELDED)
            if (m.input.id in opened) skill(fighter, SkillEffect.OPENING)
            if (now < m.healedUntil) skill(keeper, SkillEffect.HEALED_HIT_HARDER, until = m.healedUntil)
            if (now < ralliedUntil) skill(warden, SkillEffect.RALLIES, until = ralliedUntil)
            if (now < fallRalliedUntil) skill(captain, SkillEffect.FALL_RALLIES, until = fallRalliedUntil)
            Inspiration.entries.filter { during(it) && (it != Inspiration.BARUK_KHAZAD || m === warden) && it != Inspiration.BLACK_ARROW }
                .forEach { add(Effect(it.id, EffectSource.INSPIRATION, until = now + secondsLeft[it.ordinal])) }

            if (m.luckWaits || m.luckyLeft > 0 || m.luckFollows) state(State.LUCKY_NEXT, amount = max(1, m.luckyLeft).takeIf { it > 1 } ?: 0)
            else if (passesLeft > 0 && passedBy !== m) skill(passedBy, SkillEffect.LUCK_PASSES)
            if (m.luckyFor > 0) state(State.FATE)
            if (m.wasHit) skill(m, SkillEffect.ANSWERS_HIT)
            if (m.hasDodged) skill(m, SkillEffect.ANSWERS_DODGE)
            if (m.hasHealed) skill(m, SkillEffect.HARDER_AFTER_HEAL)
            if (m.hp > m.maxHp / 2) skill(m, SkillEffect.HARDER_WHILE_WELL)
            if (light > lightAtStart / 2) skill(m, SkillEffect.HARDER_WITH_MANA)
            if (light <= 0f) skill(m, SkillEffect.HEALS_WITHOUT_MANA)
            if (firstFallAt != null) skill(m, SkillEffect.HARDER_ONCE_FALLEN)
            if (isNearlyBeaten()) skill(m, SkillEffect.HARDER_NEAR_END)
            if (m.hitsTaken > 0) skill(m, SkillEffect.HARDER_EACH_HIT, amount = min(m.hitsTaken, SkillRules.HITS_COUNTED))

            // What others do for them just by standing there
            if (m !== captain && captainStands()) state(State.PRESENCE, amount = percent(presenceBonus(captain!!.input)))
            strongest(SkillEffect.LIFTS)?.let { if (it !== m) skill(it, SkillEffect.LIFTS) }
            strongest(SkillEffect.LIFTS_GROW)?.let { skill(it, SkillEffect.LIFTS_GROW, amount = percent(it.input.skill(SkillEffect.LIFTS_GROW) * min(1f, it.upFor.toFloat() / SkillRules.LIFT_FULL_AFTER))) }
            strongest(SkillEffect.SHELTERS)?.let { if (it !== m) skill(it, SkillEffect.SHELTERS) }
            skill(strongest(SkillEffect.WEARS_LESS), SkillEffect.WEARS_LESS)
            skill(strongest(SkillEffect.INSPIRES_ALL), SkillEffect.INSPIRES_ALL)
            if (stage.dread > 0) {
                if (captain != null && canAct(captain)) state(State.CAPTAINS_COURAGE)
                if (stage.dreadHeldPct > 0f && (guest == null || guestHp > 0f)) state(State.GUESTS_COURAGE)
            }
            if (guestStands() && guest!!.inspires > 1f) state(State.KINDLED)

            // What they brought with them
            if (m.input.hope > 0f) state(State.HOPE)
            if (m.input.warmth > 0f) state(State.WARM)
            if (m.input.draughtPotency > 0f) state(State.FOCUSED)
            if (m.input.hasBadBlood) state(State.BAD_BLOOD)
            if (m.input.relicBonus > 1f) state(State.RELIC, amount = percent(m.input.relicBonus - 1f))
            if (m.input.startDamage > 1f && now < START_SECONDS) state(State.STRONG_START, until = START_SECONDS)
            if (m.input.firstBlow < 1f && m.isUntouched) state(State.FIRST_BLOW)
            if (m.input.steadyDamage < 1f) state(State.STEADY)
            if (m.recoveryBuffMult > 1f) state(State.HEALED_MORE)
            if (m.input.healthTimes > 1f) state(State.HEALTHIER)
            m.input.fromMeal.keys.filter { it != SkillEffect.GETS_UP || !m.hasRisen }.forEach { add(Effect(it.name, EffectSource.MEAL)) }
            if (newStrength) state(State.MOVED)
            m.input.comfort?.let { leaf ->
                val until = firstFallAt?.let { it + ComfortEffect.COURAGE_SEC } ?: 0
                val isSpent = when (leaf) {
                    Comfort.SECOND_WIND -> m.hadSecondWind
                    Comfort.LAST_LIGHT -> hadLastLight
                    Comfort.LUCKY_START -> m.luckyLeft == 0
                    Comfort.COURAGE -> until in 1..now
                    else -> false
                }
                if (!isSpent) add(Effect(leaf.name, EffectSource.LEAF, until = if (leaf == Comfort.COURAGE) until else 0))
            }
        }

        /** The same for the enemy, both what it is and what's been done to it. */
        fun effectsOnEnemy(): List<Effect> = buildList {
            fun state(what: State, amount: Int = 0) { add(Effect(what.name, amount = amount)) }
            fun skill(from: MS?, effect: SkillEffect, until: Int = 0) {
                if (from != null && from.input.skill(effect) > 0f) add(Effect(effect.name, EffectSource.SKILL, from.input.id, until))
            }
            for (skill in listOf(SkillEffect.BLEEDING, SkillEffect.BLEEDING_GROWS))
                bleeds.filter { it.skill == skill }.maxByOrNull { it.secondsLeft }?.let { skill(it.from, skill, until = now + it.secondsLeft) }
            if (isBlunted || willBeBlunted) skill(warden, SkillEffect.BLUNTS)
            if (now < healingShinesUntil) for (effect in listOf(SkillEffect.HEALING_DAZZLES, SkillEffect.HEALING_WEAKENS)) skill(strongest(effect), effect, until = healingShinesUntil)
            for (effect in listOf(SkillEffect.ENEMY_HITS_SOFTER, SkillEffect.ENEMY_TAKES_MORE, SkillEffect.GROWS_SLOWER, SkillEffect.STRIKES_LESS)) skill(strongest(effect), effect)

            val slowed = strongest(SkillEffect.GROWS_SLOWER)?.input?.skill(SkillEffect.GROWS_SLOWER) ?: 0f
            val grown = (stage.growthPctPerMin * (now / 60f) * (1f - slowed)).roundToInt()
            if (grown > 0) state(State.GROWN, amount = grown)
            front?.let { state(State.BAND, amount = bands.indexOf(it) + 1) }
            val armor = front?.wave?.physMitPct ?: stage.physMitPct
            if (armor > 0f) state(State.ARMORED, amount = armor.roundToInt())
            if (front?.wave?.isHuge ?: stage.isHuge) state(State.HUGE_BLOWS)
            if (stage.huntsHurt > 0f) state(State.HUNTS)
            if (stage.lightHurtsPct > 0f) state(State.FEARS_LIGHT, amount = stage.lightHurtsPct.roundToInt())
            if (stage.isQuarrelingAt(now)) state(State.QUARRELING)
            if (stage.steelLostPct > 0f) state(State.DEAD)
            if (stage.takesBlood > 0f) state(State.FEEDS)
            if (stage.poison > 0f) state(State.BITES)
            if (stage.dread > 0) state(State.DREADFUL)
            if (stage.cold > 0) state(State.CHILLING)
        }

        // As they were last written down, so only the changes are.
        val effectsWritten = mutableMapOf<String, List<Effect>>()
        fun newEffects(): Map<String, List<Effect>> {
            val all = party.associate { it.input.id to effectsOn(it) } + (ENEMY to effectsOnEnemy())
            val changed = all.filter { (id, effects) -> effects != effectsWritten[id].orEmpty() }
            effectsWritten += changed
            return changed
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
            rescuesLeft = rescuesLeft,
            rescues = rescuesAtStart,
            shieldsLeft = guards - wardGuards,
            shields = guards,
            isBleeding = bleeds.isNotEmpty(),
            openings = opened,
            poison = party.filter { it.poison > 0f }.associate { it.input.id to it.poison },
            dread = party.filter { it.maxHp < it.fullHp }.associate { it.input.id to it.fullHp - it.maxHp },
            frozen = party.filter { it.isFrozen }.map { it.input.id }.toSet(),
            guestHp = guest?.let { guestHp },
            effects = newEffects()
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
            memberMaxHp = party.associate { it.input.id to it.fullHp },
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
            bloodTaken = bloodTaken, badBloodDamage = badBloodDamage,
            fellToPoison = party.filter { it.poisonFalls > 0 }.associate { it.input.id to it.poisonFalls },
            poisonCleared = party.filter { it.poisonCleared > 0f }.associate { it.input.id to it.poisonCleared },
            fromSkills = party.sharesOf { m, effect -> 1f - m.input.mealShare(effect) },
            fromMeals = party.sharesOf { m, effect -> m.input.mealShare(effect) },
            healthLeft = party.associate { it.input.id to if (it.grievous) 0f else max(0f, it.hp / it.fullHp) },
            frozenFor = party.filter { it.frozenFor > 0 }.associate { it.input.id to it.frozenFor },
            guestFell = guest != null && guestHp <= 0f, guestLeft = guest?.let { guestHp / it.health },
            manaLeft = if (lightAtStart > 0f) max(0f, light / lightAtStart) else 0f
        )

        for (t in 1..stage.durationSec) {
            now = t
            // Settled once a second, so a band that falls this second is still in front until it's over.
            front = bands.firstOrNull { it.health > 0f && it.wave.arrivesAtSec < t }
            feelDread()
            keeperHealingThisTick = false
            fateDealt.clear()
            fateHealed.clear()
            fated = strikesOfFate()
            if (darkHourShown > 0) darkHourShown--
            val heldTheLine = secondsLeft[Inspiration.BARUK_KHAZAD.ordinal] == 1
            for (i in secondsLeft.indices) if (secondsLeft[i] > 0) secondsLeft[i]--
            if (heldTheLine && warden != null) {
                val back = takenByWarden * STRIKE_BACK * (1f - armorAgainst(warden.input)) * steelBites(warden.input, stage) * max(1f, warden.input.relicBonus)
                hurt(back)
                warden.damage += back
            }
            if (kindledFor > 0 && --kindledFor == 0) rollFor(KINDLED_CHANCE)

            // ── Keeper HoT ticks ──────────────────────────────────────────────────
            if (keeper != null && canAct(keeper)) {
                val healMult = vigor(keeper)
                for (hot in listOfNotNull(hot1, hot2)) {
                    val target = party.find { it.input.id == hot.targetId }
                    if (target != null && !target.grievous && target.hp > 0) {
                        val delivered = giveLight(target, hot.healPerTick * healMult, fateOf(keeper))
                        countLuckyHeal(keeper, delivered)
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
            if (captain != null && canAct(captain)) {
                captainHealCooldown--
                if (captainHealCooldown <= 0) {
                    val frees = captain.input.skill(SkillEffect.FREES) > 0f
                    val worstOff = standing().sortedWith(compareBy({ !(frees && it.isFrozen) }, { spare(it) / it.maxHp })).take(if (captain.input.skill(SkillEffect.HEALS_TWO) > 0f) 2 else 1)
                    worstOff.forEachIndexed { i, target ->
                        if (frees && target.isFrozen) {
                            target.isFrozen = false
                            target.braveUntil = t + SHAKEN_FOR
                            countSkill(captain, SkillEffect.FREES, 1f)
                        }
                        val wasNearlyDown = spare(target) < SkillRules.NEARLY_DOWN * target.maxHp
                        val delivered = applyHeal(target, captain.input.will * CAPTAIN_HEAL_MUL * fateOf(captain) * vigor(captain) * target.recoveryBuffMult * healTimes(captain, target) * (if (i > 0) captain.input.skill(SkillEffect.HEALS_TWO) else 1f), by = captain, onPoison = HEALING_HANDS)
                        afterHeal(captain, target, delivered, wasNearlyDown, wasDry = light <= 0f)
                        if (i > 0) countSkill(captain, SkillEffect.HEALS_TWO, delivered)
                        countLuckyHeal(captain, delivered)
                        healingLostToCold += lostToCold(captain, delivered)
                        captain.healing += delivered
                        val often = captain.input.skill(SkillEffect.HEALS_OFTEN)
                        countSkill(captain, SkillEffect.HEALS_OFTEN, delivered * often / (1f + often))      // the share that would have come later
                    }
                    if (worstOff.isNotEmpty()) {
                        captainHealFlashTargetId = worstOff.first().input.id
                        captainHealFlashTicks = CAPTAIN_HEAL_FLASH_TICKS
                    }
                    captainHealCooldown = captainHealsEvery
                }
            }

            // ── Blows. The Keeper's come after his healing, further down ──────────
            jitter = 1f + rng.nextFloat() * 2 * JITTER - JITTER
            if (captain != null && !isUp(captain)) captainDownSec++
            if (firstFallAt == null && party.any { it.wounds > it.input.startWounds }) firstFallAt = t
            val falls = party.sumOf { it.wounds }
            if (falls > fallsSoFar) fallRalliedUntil = t + SkillRules.AFTER_A_FALL
            fallsSoFar = falls      // it can go down too, when Red Dawn takes wounds away
            if (hasStruck) { isBlunted = willBeBlunted; willBeBlunted = false; hasStruck = false }
            party.forEach(::getUp)
            if (t % SkillRules.MEND_EVERY == 0) standing().forEach { countSkill(it, SkillEffect.MENDS, applyHeal(it, it.maxHp * it.input.skill(SkillEffect.MENDS))) }
            bleedOn()
            for (m in standing()) {
                if (m === keeper) continue
                if (m.input.id in fated) m.luckWaits = true
                fightOn(m)
            }
            if (beaten()) {
                recordTick(t, boss)
                return buildResult(Outcome.VICTORY, t, healthLeft())
            }

            // ── Drain ─────────────────────────────────────────────────────────
            // Each member always soaks drain/4. Losing a member never increases
            // pressure on survivors — the cascade was removed by design.
            val slower = strongest(SkillEffect.GROWS_SLOWER)
            val grown = stage.growthPctPerMin / 100f * (t / 60f)
            val growth = 1f + grown * (1f - (slower?.input?.skill(SkillEffect.GROWS_SLOWER) ?: 0f))
            val drainPerMember = stage.drain * growth * hurtMore() / FULL_BAND
            val easer = strongest(SkillEffect.WEARS_LESS)
            val shelterer = strongest(SkillEffect.SHELTERS)
            for (m in standing()) {
                if (t <= m.safeUntil) continue
                val eased = easer?.input?.skill(SkillEffect.WEARS_LESS) ?: 0f
                val sheltered = if (m === shelterer) 0f else shelterer?.input?.skill(SkillEffect.SHELTERS) ?: 0f
                val worn = drainPerMember * m.input.steadyDamage * m.input.cloakSteady * takes(m.input) * (1f - eased) * (1f - sheltered)
                countLess(m, worn)
                if (easer != null) countSkill(easer, SkillEffect.WEARS_LESS, worn / (1f - eased) - worn)
                if (shelterer != null) countSkill(shelterer, SkillEffect.SHELTERS, worn / (1f - sheltered) - worn)
                if (slower != null) countSkill(slower, SkillEffect.GROWS_SLOWER, worn * (1f + grown) / growth - worn)
                applyDamage(m, worn, invulnerable = (during(Inspiration.BARUK_KHAZAD) && m === warden))
            }

            // ── Poison ────────────────────────────────────────────────────────
            if (stage.poisonSpreadsPct > 0f) for (m in standing()) {
                if (t > m.safeUntil) addPoison(m, m.poison * stage.poisonSpreadsPct / 100f)
            }
            // TODO(v2): shadow drain tick — apply SHADOW_RATE drain to Will/Fate toward SHADOW_FLOOR per stage.shadow severity

            // ── Charge ────────────────────────────────────────────────────────
            if (stage.chargesAt(t)) {
                val chargeRoll = stage.charge * hurtMore() * rng.nextFloat(1f - CHARGE_SPREAD, 1f + CHARGE_SPREAD)
                standing().forEach { strike(it, chargeRoll) }
            }

            // ── Spike ─────────────────────────────────────────────────────────
            /** One blow on someone. True if it felled the guest, which loses the fight. */
            fun blow(strength: Float, isHuge: Boolean): Boolean {
                val spread = if (isHuge) HUGE_SPREAD else SPIKE_SPREAD
                val spikeRoll = strength * growth * hurtMore() * rng.nextFloat(1f - spread, 1f + spread)
                val isHunting = stage.huntsHurt > 0f && rng.nextFloat() < stage.huntsHurt
                val target = when {
                    during(Inspiration.BARUK_KHAZAD) -> warden
                    isHunting -> standing().minByOrNull { spare(it) / it.maxHp }
                    else -> standing().randomOrNull(rng)
                }
                val isForGuest = guest != null && rng.nextFloat() >= GUEST_DRAW * party.count(::canAct)
                if (isForGuest) return strikeGuest(spikeRoll)
                if (target != null) strike(drawnTo(target, spikeRoll), spikeRoll, isHuge)
                return false
            }
            /** When the one after it comes. */
            fun after(everySec: Int, isReal: Boolean): Float {
                val delayer = strongest(SkillEffect.STRIKES_LESS)
                val wait = 1f + (delayer?.input?.skill(SkillEffect.STRIKES_LESS) ?: 0f)
                val next = t + (everySec * rng.nextDouble(0.5, 1.5)).toFloat() * wait
                if (delayer != null && isReal) countSkill(delayer, SkillEffect.STRIKES_LESS, 1f - 1f / wait)     // a share of a blow that never came
                return next
            }
            if (!stage.isQuarrelingAt(t)) {
                if (bands.isEmpty() && t >= nextSpike) {
                    if (blow(stage.spike, stage.isHuge)) {
                        recordTick(t, boss)
                        return buildResult(Outcome.DEFEAT, t, healthLeft())
                    }
                    nextSpike = after(stage.spikeIntervalSec, isReal = stage.spike > 0f)
                }
                for (band in bands) if (band.health > 0f && band.wave.arrivesAtSec < t && t >= band.nextSpike) {
                    // The first time is only them arriving.
                    if (band.nextSpike > 0f) blow(band.wave.spike, band.wave.isHuge)
                    band.nextSpike = after(band.wave.spikeIntervalSec, isReal = band.wave.spike > 0f)
                }
            }

            // ── Keeper rescue ─────────────────────────────────────────────────
            if (canRescue() && keeper != null) {
                val downed = active().filter { it.hp <= 0 && it !== keeper && !canGetUp(it) }
                if (downed.isNotEmpty()) {
                    val rescued = downed.find { it === captain } ?: downed.first()   // everyone is lost without him
                    rescued.hp = min(lightAtStart * RESCUE_HEALTH, 40f + keeper.input.will * 4f) * rescued.recoveryBuffMult
                    if (keeper.input.skill(SkillEffect.RISEN_ARE_SAFE) > 0f) rescued.safeUntil = t + SkillRules.RISEN_SAFE_FOR
                    if (!during(Inspiration.LAURELIN)) {
                        if (rescuesLeft <= rescuesAtStart - RESCUES) countSkill(keeper, SkillEffect.MORE_RESCUES, 1f)
                        rescuesLeft--
                    }
                    rescues++
                }
            }

            checkForDarkHour()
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
            if (keeper != null && canAct(keeper)) {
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
                        countLuckyHeal(keeper, totalGroupHeal)
                        groupHealTimer = GROUP_HEAL_IV
                        actionTaken = true
                        keeperHealTicksCount++
                    }
                    else -> {
                        val triageTarget = standing()
                            .filter { it.input.id != keeper.input.id }
                            .firstOrNull { spare(it) < TRIAGE_HP * it.maxHp }
                        if (triageTarget != null && triageCooldown == 0 && canGiveLight()) {
                            val delivered = giveLight(triageTarget, keeper.input.will * TRIAGE_MUL * healMult, fateOf(keeper))
                            countLuckyHeal(keeper, delivered)
                            keeper.healing += delivered
                            triageCooldown = TRIAGE_COOLDOWN
                            actionTaken = true
                            keeperHealTicksCount++
                        } else {
                            if (canGiveLight() && (hot1 == null || hot2 == null)) {
                                val covered = setOfNotNull(hot1?.targetId, hot2?.targetId)
                                val hotTarget = standing()
                                    .filter { it.input.id !in covered && needsHealing(it) }
                                    .minByOrNull { spare(it) / it.maxHp }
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
                // He fights whenever he isn't healing.
                val doesBoth = actionTaken && keeper.input.skill(SkillEffect.HEALS_AND_FIGHTS) > 0f
                if (!actionTaken || doesBoth) {
                    if (keeper.input.id in fated) keeper.luckWaits = true
                    val before = keeper.damage
                    fightOn(keeper)
                    if (doesBoth) countSkill(keeper, SkillEffect.HEALS_AND_FIGHTS, keeper.damage - before) else keeperDpsTicksCount++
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
            if (standing().isEmpty() && party.none(::canGetUp)) {
                return buildResult(Outcome.DEFEAT, t, healthLeft())
            }
        }

        // Time ran out with someone still standing. That's how a Hold is won, and nothing else is.
        val outcome = when {
            standing().isEmpty() -> Outcome.DEFEAT      // someone was about to get up, but not in time
            holding -> Outcome.VICTORY
            stage.objective == FightType.UNTIL_DAWN && boss <= stage.resolve * stage.breaksAtPct / 100f -> Outcome.VICTORY
            else -> Outcome.STALEMATE
        }
        return buildResult(outcome, stage.durationSec, healthLeft())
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

    private fun morale(m: MemberInput): Float =
        ((m.baseHealth + m.vitality * HEALTH_PER_VITALITY) * m.healthTimes * m.armorHealth * (1f + m.skill(SkillEffect.MORE_HEALTH))).roundToInt().toFloat()

    private fun share(stat: Float, scale: Float) = stat / (stat + scale)

    internal fun dodgeChance(m: MemberInput): Float = share(m.agility, DODGE_SCALE) + m.skill(SkillEffect.DODGES)
    private fun softened(hit: Float, m: MemberInput): Float = hit * (1f - share(m.might, TOUGHNESS_SCALE)) * takes(m)

    /** How much of anything that hurts them gets through their skills. */
    private fun takes(m: MemberInput): Float = 1f - m.skill(SkillEffect.TAKES_LESS)

    /** How much of this person's weapon damage counts against the dead. Armor is separate, and still takes its share. */
    private fun steelBites(m: MemberInput, stage: Stage): Float = if (m.relicBonus > 1f) 1f else 1f - stage.steelLostPct / 100f
    private fun presenceBonus(captain: MemberInput): Float = share(captain.might, PRESENCE_SCALE)

    // Damage per point of the stat each role hits with. Aims for these totals over a fight,
    // with the Fighter at 100: Keeper 75 (after the time he spends healing), Captain 75, Warden 35.
    private const val WARDEN_COEF  = 1.3f
    private const val FIGHTER_COEF = 3.73f
    private const val KEEPER_COEF  = 2.84f
    private const val CAPTAIN_COEF = 2.0f   // counted for both Might and Will, so his damage is half and half

    /** What someone does in one second, before anything else counts. */
    internal fun rawDps(m: MemberInput): Float = when (m.role) {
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
