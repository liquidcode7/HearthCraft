package com.liquidcode7.hearthcraft.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.liquidcode7.hearthcraft.data.model.COLD
import com.liquidcode7.hearthcraft.data.model.Chance
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.InspirationInfo
import com.liquidcode7.hearthcraft.data.model.inspirationName
import com.liquidcode7.hearthcraft.data.model.inspirationsOf
import com.liquidcode7.hearthcraft.data.model.BattleFind
import com.liquidcode7.hearthcraft.data.db.FieldNote
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.cuttings
import com.liquidcode7.hearthcraft.data.model.plantable
import com.liquidcode7.hearthcraft.data.model.possibleFinds
import com.liquidcode7.hearthcraft.data.model.rollFind
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.data.model.relicCarriedBy
import com.liquidcode7.hearthcraft.data.model.nextRelic
import com.liquidcode7.hearthcraft.data.model.rollRelic
import com.liquidcode7.hearthcraft.data.model.relics
import com.liquidcode7.hearthcraft.data.repository.FieldBookRepository
import com.liquidcode7.hearthcraft.data.db.CombatReport
import com.liquidcode7.hearthcraft.data.db.EncounterSession
import com.liquidcode7.hearthcraft.data.db.EncounterTicks
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.chosenMembers
import com.liquidcode7.hearthcraft.data.model.isOpenTo
import com.liquidcode7.hearthcraft.data.model.levelForCombatXp
import com.liquidcode7.hearthcraft.data.model.memberStatsAtLevel
import com.liquidcode7.hearthcraft.data.repository.BandRepository
import com.liquidcode7.hearthcraft.data.repository.CombatRepository
import com.liquidcode7.hearthcraft.data.repository.EncounterRepository
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.Serving
import com.liquidcode7.hearthcraft.data.repository.SessionRepository
import com.liquidcode7.hearthcraft.engine.Outcome
import com.liquidcode7.hearthcraft.engine.EncounterEngine
import com.liquidcode7.hearthcraft.engine.bestWinChance
import com.liquidcode7.hearthcraft.engine.winChance
import com.liquidcode7.hearthcraft.engine.TickSnapshot
import com.liquidcode7.hearthcraft.engine.watchingMs
import com.liquidcode7.hearthcraft.ui.screen.withChargeSeen
import com.liquidcode7.hearthcraft.ui.screen.withLastLook
import com.liquidcode7.hearthcraft.worker.EncounterWorker
import com.liquidcode7.hearthcraft.worker.enqueueAndWait
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import kotlin.math.roundToInt

@HiltViewModel
class BandViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gameData: GameDataRepository,
    private val encounterRepo: EncounterRepository,
    private val band: BandRepository,
    private val inventory: InventoryRepository,
    private val sessions: SessionRepository,
    private val player: PlayerRepository,
    private val combatRepo: CombatRepository,
    private val transactions: Transactions,
    private val fieldBook: FieldBookRepository
) : ViewModel() {

    /** What the best preparation depends on. Changing the food doesn't, so it isn't worked out again for that. */
    private data class BestQuery(val encounter: EncounterDetail?, val going: List<BandMemberWithState>, val bandId: String?, val cookingLevel: Int)

    private data class NowQuery(
        val encounter: EncounterDetail?,
        val foodMap: Map<String, PreparedFoodDetail?>,
        val draughts: Map<String, PreparedFoodDetail?>,
        val going: List<BandMemberWithState>,
        val bandId: String?
    )

    private val playerState = player.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val cookingLevel: StateFlow<Int> = playerState
        .map { it?.cookingLevel ?: 1 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1)

    fun inspirationsOf(member: BandMemberWithState): List<InspirationInfo> =
        inspirationsOf(gameData.inspirations, member.role, member.fighterBuild)

    fun inspirationName(id: String): String =
        inspirationName(gameData.inspirations, id, members.value.find { it.role.lowercase() == "fighter" }?.fighterBuild ?: "ranged")

    fun ingredientName(id: String): String = gameData.ingredients.find { it.id == id }?.name ?: id
    /** What the player has won from hidden bosses. */
    val relics: StateFlow<List<Relic>> = playerState
        .map { state -> gameData.relics.filter { it.id in state?.relics.orEmpty() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun relic(id: String): Relic? = gameData.relics.find { it.id == id }

    fun giveRelic(relicId: String, memberId: String) {
        viewModelScope.launch { transactions.run { player.giveRelic(relicId, memberId) } }
    }

    fun grimoireName(id: String): String = gameData.grimoires.find { it.id == id }?.name ?: id

    private val activeBandId: StateFlow<String?> = playerState
        .map { it?.chosenBandId?.takeIf { id -> id.isNotEmpty() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val members: StateFlow<List<BandMemberWithState>> = combine(
        band.observeMemberStates(),
        activeBandId,
        playerState
    ) { states, bandId, pState ->
        if (bandId == null) return@combine emptyList()
        chosenMembers(gameData.bandMembers, bandId, pState?.fighterBuild ?: "ranged")
            .map { member ->
                val state = states.find { it.memberId == member.id }
                val level = levelForCombatXp(state?.combatXp ?: 0)
                val stats = memberStatsAtLevel(member, gameData.growthCurves, level)
                BandMemberWithState(
                    memberId = member.id,
                    name = member.name,
                    personality = member.personality,
                    foodPreference = member.foodPreference,
                    quirkNote = member.quirkNote,
                    role = member.role,
                    isAlive = state?.isAlive != false,
                    woundStatus = state?.woundStatus ?: "healthy",
                    level = level,
                    woundedSinceMs = state?.woundedSinceMs ?: 0L,
                    woundedDurationMs = state?.woundedDurationMs ?: 0L,
                    woundTypes = state?.woundTypes?.split(",")?.filter { it.isNotBlank() } ?: emptyList(),
                    might = stats.might.roundToInt(),
                    agility = stats.agility.roundToInt(),
                    vitality = stats.vitality.roundToInt(),
                    will = stats.will.roundToInt(),
                    fate = stats.fate.roundToInt(),
                    fighterBuild = member.fighterBuild ?: "ranged",
                    relicId = relicCarriedBy(member, gameData.relics, pState?.relics.orEmpty())?.id
                )
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val encounters: StateFlow<List<EncounterDetail>> = combine(
        activeBandId, members, playerState, fieldBook.observe()
    ) { bandId, memberList, state, pages ->
        if (bandId == null) return@combine emptyList()
        val bandLevel = memberList.filter { it.isAlive }.maxOfOrNull { it.level } ?: 1
        val cookLvl = state?.cookingLevel ?: 1
        val grown = canGrow(state, pages)
        val known = state?.discoveredRecipeIds.orEmpty().split(",")
        val knowsWarmth = gameData.recipes.any { it.hazardEffect == COLD && it.id in known }
        val company = chosenMembers(gameData.bandMembers, bandId, state?.fighterBuild ?: "ranged")
        encounterRepo.forBand(bandId).map { enc ->
            EncounterDetail(
                encounterId          = enc.id,
                name                 = enc.name,
                difficulty           = enc.difficulty,
                recLevel             = enc.recLevel,
                requiredCookingLevel = enc.requiredCookingLevel,
                flavorLine           = enc.flavorLine,
                rewardMoneyMin       = enc.rewardMoneyMin,
                rewardMoneyMax       = enc.rewardMoneyMax,
                rewardMultiplier     = enc.rewardMultiplier,
                findLine             = findLine(enc, possibleFinds(enc, grown), ::ingredientName),
                relicLine            = nextRelic(gameData.relics, enc.id, state?.relics.orEmpty().keys, company)?.let { "1 in ${it.oneIn} chance of a relic" },
                stage                = enc.stages.first(),
                enemyCategory        = enc.enemyCategory,
                knowsWarmth          = knowsWarmth,
                coldClue             = enc.coldClue,
                chargeLine           = enc.chargeLine,
                overrunLine          = enc.overrunLine,
                isUnlocked           = enc.isOpenTo(bandLevel, cookLvl)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeEncounterSession: StateFlow<com.liquidcode7.hearthcraft.data.db.EncounterSession?> = activeBandId
        .flatMapLatest { bandId ->
            if (bandId == null) flowOf(null)
            else sessions.observeEncounter(bandId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val hasAliveMembers: StateFlow<Boolean> = members
        .map { list -> list.isEmpty() || list.any { it.isAlive } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    @OptIn(ExperimentalCoroutinesApi::class)
    val combatReport: StateFlow<CombatReport?> = activeBandId
        .flatMapLatest { bandId ->
            if (bandId == null) flowOf(null)
            else combatRepo.observe(bandId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val encounterTicks: StateFlow<EncounterTicks?> = activeBandId
        .flatMapLatest { bandId ->
            if (bandId == null) flowOf(null)
            else sessions.observeEncounterTicks(bandId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun dismissCombatReport() {
        val bandId = activeBandId.value ?: return
        viewModelScope.launch {
            combatRepo.clear(bandId)
            sessions.clearTicks(bandId)
        }
    }

    private val _memberFood = MutableStateFlow<Map<String, PreparedFoodDetail?>>(emptyMap())
    val memberFood: StateFlow<Map<String, PreparedFoodDetail?>> = _memberFood.asStateFlow()

    val anyFoodAssigned: StateFlow<Boolean> = _memberFood
        .map { it.values.any { food -> food != null } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _selectedEncounter = MutableStateFlow<EncounterDetail?>(null)
    val selectedEncounter: StateFlow<EncounterDetail?> = _selectedEncounter.asStateFlow()

    private val _memberDraughts = MutableStateFlow<Map<String, PreparedFoodDetail?>>(emptyMap())
    val memberDraughts: StateFlow<Map<String, PreparedFoodDetail?>> = _memberDraughts.asStateFlow()

    fun assignFoodToMember(memberId: String, food: PreparedFoodDetail?) {
        _memberFood.value = _memberFood.value + (memberId to food)
    }
    fun assignDraughtToMember(memberId: String, draught: PreparedFoodDetail?) {
        _memberDraughts.value = _memberDraughts.value + (memberId to draught)
    }
    private fun clearProvisions() {
        _memberFood.value = emptyMap()
        _memberDraughts.value = emptyMap()
    }
    fun selectEncounter(detail: EncounterDetail?) { _selectedEncounter.value = detail }

    private fun canGrow(state: PlayerState?, pages: Map<String, FieldNote>): Set<String> =
        plantable(gameData.garden, gameData.ingredients, pages, state?.cuttings.orEmpty()).map { it.id }.toSet()

    fun sendOnEncounter() {
        val encounter = _selectedEncounter.value ?: return
        val bandId    = activeBandId.value ?: return
        val enc       = encounterRepo.get(encounter.encounterId) ?: return
        val going     = members.value.filter { it.isFit }.map { it.memberId }.toSet()
        val foodMap   = _memberFood.value.filterKeys { it in going }
        val draughts  = draughtsToTake(encounter.stage, _memberDraughts.value, going)
        viewModelScope.launch {
            if (sessions.activeEncounter(bandId) != null) return@launch
            // Pre-compute fight to find actual end time — band may die early.
            val stage = enc.stages.firstOrNull() ?: return@launch
            val members = band.memberInputsForBand(
                bandId         = bandId,
                memberFood     = foodMap,
                memberDraughts = draughts,
                going          = going,
                enemyCategory  = enc.enemyCategory
            )
            if (members.isEmpty()) return@launch
            val result = EncounterEngine.resolve(stage, members)

            val watched = withChargeSeen(withLastLook(result.snapshots), stage.chargeAtSec)
            val actualDelayMs = watchingMs(watched.size)

            // Store combat report so EncounterWorker can apply results and UI can show them.
            val find = if (result.outcome == Outcome.VICTORY) rollFind(enc, canGrow(player.get(), fieldBook.pages())) else null
            val relic = if (result.outcome == Outcome.VICTORY) rollRelic(nextRelic(gameData.relics, enc.id, player.get()?.relics.orEmpty().keys, band.membersOf(bandId))) else null
            val report = CombatReport(
                bandId                   = bandId,
                encounterId              = enc.id,
                encounterName            = enc.name,
                outcome                  = result.outcome.name,
                endedAtSec               = result.endedAtSec,
                durationSec              = stage.durationSec,
                woundsJson               = result.woundsByMember.entries.joinToString(",") { "${it.key}:${it.value}" },
                rescuesUsed              = result.rescuesUsed,
                wardGuardsUsed           = result.wardGuardsUsed,
                resolveRemainingFraction = result.resolveRemainingFraction,
                createdAtMs              = System.currentTimeMillis(),
                dpsJson                  = result.damageByMember.entries.joinToString(",") { "${it.key}:${it.value}" },
                healJson                 = result.healingByMember.entries.joinToString(",") { "${it.key}:${it.value}" },
                presenceDamage           = result.presenceDamage,
                captainDownSec           = result.captainDownSec,
                coldIds                  = slowedByCold(stage, members).joinToString(","),
                darkHours                = result.darkHours,
                inspired                 = result.inspired.joinToString(","),
                foundId                  = find?.ingredientId.orEmpty(),
                foundCutting             = find?.isCutting == true,
                foundRelicId             = relic?.id.orEmpty()
            )

            // Persist tick snapshots for in-progress health bar replay.
            val memberMaxHpEncoded = result.memberMaxHp.entries.joinToString(",") { "${it.key}:${it.value}" }
            val ticks = EncounterTicks(
                bandId                 = bandId,
                ticksJson              = Json.encodeToString<List<TickSnapshot>>(watched),
                totalTicks             = watched.size,
                bossMaxResolve         = enc.stages.firstOrNull()?.resolve?.toFloat() ?: 1f,
                memberMaxHpJson        = memberMaxHpEncoded
            )

            val request = EncounterWorker.buildRequest(
                encounterId    = encounter.encounterId,
                bandId         = bandId,
                durationMs     = actualDelayMs
            )
            val plates = (foodMap.values + draughts.values).filterNotNull().map { Serving(it.recipeId, it.grade) }
            val sent = transactions.run {
                // Checked again here because a double tap can get this far twice.
                if (sessions.activeEncounter(bandId) != null) return@run false
                if (!inventory.takeServings(plates)) return@run false
                combatRepo.save(report)
                sessions.saveTicks(ticks)
                sessions.startEncounter(
                    EncounterSession(
                        bandId         = bandId,
                        encounterId    = encounter.encounterId,
                        startedAtMs    = System.currentTimeMillis(),
                        durationMs     = actualDelayMs,
                        workRequestId  = request.id.toString()
                    )
                )
                WorkManager.getInstance(context).enqueueAndWait(request)
                true
            }
            if (!sent) return@launch
            clearProvisions()
            _selectedEncounter.value = null
        }
    }

    private val going: Flow<List<BandMemberWithState>> = members.map { list -> list.filter { it.isFit } }

    /** The chance of winning with what they've been given. Null while it's being worked out. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val chanceNow: StateFlow<Float?> = combine(_selectedEncounter, _memberFood, _memberDraughts, going, activeBandId, ::NowQuery)
        .distinctUntilChanged()
        .transformLatest { query ->
            emit(null)
            val stage = query.encounter?.stage ?: return@transformLatest
            val bandId = query.bandId ?: return@transformLatest
            val ids = query.going.map { it.memberId }.toSet()
            emit(winChance(stage, band.memberInputsForBand(bandId, query.foodMap, draughtsToTake(stage, query.draughts, ids), ids, query.encounter.enemyCategory)))
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)    // shared, so the color and the line under it don't each work it out

    /** The chance if everyone had the best the player can cook, whatever is in the pantry. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val chanceAtBest: Flow<Float?> = combine(_selectedEncounter, going, activeBandId, cookingLevel, ::BestQuery)
        .distinctUntilChanged()
        .transformLatest { query ->
            emit(null)
            val stage = query.encounter?.stage ?: return@transformLatest
            val bandId = query.bandId ?: return@transformLatest
            val ids = query.going.map { it.memberId }.toSet()
            val draught = if (stage.cold > 0) bestDraught(gameData.recipes, query.cookingLevel) else null
            val everyoneEats = bestMeals(gameData.recipes, query.cookingLevel).map { meal ->
                band.memberInputsForBand(bandId, ids.associateWith { meal }, ids.associateWith { draught }, ids, query.encounter.enemyCategory)
            }
            emit(bestWinChance(stage, ids.indices.map { person -> everyoneEats.map { it[person] } }))
        }

    /** How the chosen fight looks for them as they are. Null when no fight is chosen or it isn't worked out yet. */
    val chance: StateFlow<Chance?> = chanceNow
        .map { now -> now?.let(gameData.oddsGuide::chance) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Whether they could be any better prepared for it. Takes a little longer than the chance. */
    val readiness: StateFlow<String?> = combine(chanceNow, chanceAtBest) { now, best ->
        if (now == null || best == null) null else gameData.oddsGuide.readiness(now, best)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}

/** "1 in 3 chance to bring home Athelas or a Brookcress cutting". */
internal fun findLine(encounter: Encounter, possible: List<BattleFind>, nameOf: (String) -> String): String? {
    if (encounter.findOneIn <= 0 || possible.isEmpty()) return null
    val names = possible.map { if (it.isCutting) withArticle("${nameOf(it.ingredientId)} cutting") else nameOf(it.ingredientId) }
    val list = if (names.size == 1) names.single() else "${names.dropLast(1).joinToString(", ")} or ${names.last()}"
    return "1 in ${encounter.findOneIn} chance to bring home $list"
}

private fun withArticle(noun: String): String = if (noun.first().lowercaseChar() in "aeiou") "an $noun" else "a $noun"
