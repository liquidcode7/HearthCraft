package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.worker.WIN_XP
import com.liquidcode7.hearthcraft.data.repository.tableXp
import com.liquidcode7.hearthcraft.data.repository.HouseRepository
import com.liquidcode7.hearthcraft.data.model.eaten
import com.liquidcode7.hearthcraft.data.model.addInsFor
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.roundXp
import com.liquidcode7.hearthcraft.data.repository.AleRepository
import com.liquidcode7.hearthcraft.data.repository.TestMode
import com.liquidcode7.hearthcraft.data.repository.PipeWeedRepository
import com.liquidcode7.hearthcraft.data.model.pipesFor
import com.liquidcode7.hearthcraft.data.model.Smoker
import com.liquidcode7.hearthcraft.data.model.Pipe
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.liquidcode7.hearthcraft.data.model.Chance
import com.liquidcode7.hearthcraft.data.model.MapPoint
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.GuideEntry
import com.liquidcode7.hearthcraft.data.model.InspirationInfo
import com.liquidcode7.hearthcraft.data.model.inspirationName
import com.liquidcode7.hearthcraft.data.model.inspirationsOf
import com.liquidcode7.hearthcraft.data.model.BattleFind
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
import com.liquidcode7.hearthcraft.data.db.CombatReport
import com.liquidcode7.hearthcraft.data.db.EncounterSession
import com.liquidcode7.hearthcraft.data.db.EncounterTicks
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.chosenMembers
import com.liquidcode7.hearthcraft.data.model.isOpenTo
import com.liquidcode7.hearthcraft.data.model.levelForCombatXp
import com.liquidcode7.hearthcraft.data.model.MemberStats
import com.liquidcode7.hearthcraft.data.model.memberStatsAtLevel
import com.liquidcode7.hearthcraft.data.repository.BandRepository
import com.liquidcode7.hearthcraft.data.repository.CombatRepository
import com.liquidcode7.hearthcraft.data.repository.EncounterRepository
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.Serving
import com.liquidcode7.hearthcraft.data.repository.SessionRepository
import com.liquidcode7.hearthcraft.data.model.cookingXp
import com.liquidcode7.hearthcraft.engine.Outcome
import com.liquidcode7.hearthcraft.engine.EncounterEngine
import com.liquidcode7.hearthcraft.engine.MemberInput
import com.liquidcode7.hearthcraft.engine.Plate
import com.liquidcode7.hearthcraft.engine.memberInput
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

@HiltViewModel
class BandViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gameData: GameDataRepository,
    private val encounterRepo: EncounterRepository,
    private val band: BandRepository,
    private val inventory: InventoryRepository,
    private val sessions: SessionRepository,
    private val player: PlayerRepository,
    private val pipeWeed: PipeWeedRepository,
    private val combatRepo: CombatRepository,
    private val transactions: Transactions,
    private val testMode: TestMode,
    private val brewery: AleRepository,
    private val houseWork: HouseRepository
) : ViewModel() {

    /** What the best preparation depends on. Changing the food doesn't, so it isn't worked out again for that. */
    private data class BestQuery(val encounter: EncounterDetail?, val going: List<BandMemberWithState>, val bandId: String?, val meals: List<PreparedFoodDetail>, val newStrength: Boolean)

    private data class NowQuery(
        val encounter: EncounterDetail?,
        val foodMap: Map<String, PreparedFoodDetail?>,
        val going: List<BandMemberWithState>,
        val bandId: String?,
        val extras: Extras
    )

    /** What helps them besides food. */
    private data class Extras(val newStrength: Boolean, val moreFate: Float, val addIns: Map<String, AddIn>)

    private val playerState = player.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** The best the player can usually cook, whatever is in the pantry. */
    private val mealsAtBest: Flow<List<PreparedFoodDetail>> = combine(playerState, player.observeDiscoveredIds()) { state, known ->
        bestMeals(gameData.recipes, known, state?.cookingXp ?: 0, gameData.cooking, state?.hasKitchen == true)
    }

    fun inspirationsOf(member: BandMemberWithState): List<InspirationInfo> =
        inspirationsOf(gameData.inspirations, member.role, member.fighterBuild)

    fun inspirationName(id: String): String =
        inspirationName(gameData.inspirations, id, members.value.find { it.role.lowercase() == "fighter" }?.fighterBuild ?: "ranged")

    val fightGuide: List<GuideEntry> = gameData.fightGuide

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
                    combatXp = state?.combatXp ?: 0,
                    woundedSinceMs = state?.woundedSinceMs ?: 0L,
                    woundedDurationMs = state?.woundedDurationMs ?: 0L,
                    woundTypes = state?.woundTypes?.split(",")?.filter { it.isNotBlank() } ?: emptyList(),
                    might = stats.might,
                    agility = stats.agility,
                    vitality = stats.vitality,
                    will = stats.will,
                    fate = stats.fate,
                    fighterBuild = member.fighterBuild ?: "ranged",
                    relicId = relicCarriedBy(member, gameData.relics, pState?.relics.orEmpty())?.id
                )
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val encounters: StateFlow<List<EncounterDetail>> = combine(
        activeBandId, members, playerState
    ) { bandId, memberList, state ->
        if (bandId == null) return@combine emptyList()
        val bandLevel = memberList.filter { it.isAlive }.maxOfOrNull { it.level } ?: 1
        val grown = canGrow(state)
        val company = chosenMembers(gameData.bandMembers, bandId, state?.fighterBuild ?: "ranged")
        encounterRepo.forBand(bandId).map { enc ->
            EncounterDetail(
                encounterId          = enc.id,
                name                 = enc.name,
                difficulty           = enc.difficulty,
                recLevel             = enc.recLevel,
                story                = enc.flavorIntro,
                flavorLine           = enc.flavorLine,
                rewardMoneyMin       = enc.rewardMoneyMin,
                rewardMoneyMax       = enc.rewardMoneyMax,
                rewardMultiplier     = enc.rewardMultiplier,
                findLine             = findLine(enc, possibleFinds(enc, grown), ::ingredientName),
                relicLine            = nextRelic(gameData.relics, enc.id, state?.relics.orEmpty().keys, company)?.let { "1 in ${it.oneIn} chance of a relic" },
                stage                = enc.stages.first(),
                enemyCategory        = enc.enemyCategory,
                chargeLine           = enc.chargeLine,
                overrunLine          = enc.overrunLine,
                isUnlocked           = enc.isOpenTo(bandLevel) && !isHidden(enc.id, state),
                isHidden             = isHidden(enc.id, state),
                at                   = MapPoint(enc.x, enc.y)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Nobody knows the way there until an errand is done. */
    private fun isHidden(fightId: String, state: PlayerState?): Boolean =
        gameData.errands.any { it.opensFight == fightId && it.id !in state?.home?.helped.orEmpty() }

    /** What's on the Missions map. */
    val missionSpots: StateFlow<List<MissionSpot>> = encounters
        .map { missionSpots(gameData.land, it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    val aleRounds: StateFlow<Int> = playerState
        .map { it?.aleRounds ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun roundXp(report: CombatReport): Int = gameData.ale.roundXp(report.xpGranted)

    fun shareRound() {
        val bandId = activeBandId.value ?: return
        viewModelScope.launch { brewery.shareRound(gameData.ale, bandId) { xp -> band.grantCombatXp(bandId, xp) } }
    }

    fun dismissCombatReport() {
        val bandId = activeBandId.value ?: return
        viewModelScope.launch {
            combatRepo.clear(bandId)
            sessions.clearTicks(bandId)
        }
    }

    val pantry: StateFlow<List<PreparedFoodDetail>> = inventory.observePreparedFood()
        .map { preparedMeals(it, gameData.recipes) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** What each of them is taking on the next mission. It's saved, so a meal picked now is still theirs tomorrow. */
    val memberFood: StateFlow<Map<String, PreparedFoodDetail?>> = combine(inventory.observePacked(), inventory.observePreparedFood()) { packed, stock ->
        mealsHeld(packed, preparedMeals(stock, gameData.recipes))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    /** Someone's stats and strengths if they ate this. Null means going hungry. */
    /** What going from one level to another did for someone's stats. */
    fun statsGained(memberId: String, fromLevel: Int, toLevel: Int): MemberStats {
        val member = gameData.bandMembers.first { it.id == memberId }
        return memberStatsAtLevel(member, gameData.growthCurves, toLevel) - memberStatsAtLevel(member, gameData.growthCurves, fromLevel)
    }

    fun asFed(member: BandMemberWithState, plate: Plate?): MemberInput =
        memberInput(gameData.bandMembers.first { it.id == member.memberId }, gameData.growthCurves, member.level, plate)

    private val _selectedEncounter = MutableStateFlow<EncounterDetail?>(null)
    val selectedEncounter: StateFlow<EncounterDetail?> = _selectedEncounter.asStateFlow()

    fun assignFoodToMember(memberId: String, food: PreparedFoodDetail?) {
        viewModelScope.launch {
            if (food == null) inventory.unpack(listOf(memberId))
            else inventory.pack(memberId, Serving(food.recipeId, food.grade))
        }
    }
    fun selectEncounter(detail: EncounterDetail?) { _selectedEncounter.value = detail }

    private fun canGrow(state: PlayerState?): Set<String> =
        plantable(gameData.ingredients, state?.cuttings.orEmpty()).map { it.id }.toSet()

    /** They've been moved by beauty since the last fight, so inspirations are likelier in the next one. */
    val hasNewStrength: StateFlow<Boolean> = playerState
        .map { (it?.newStrength ?: 0) > 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    /** Every jar the company could smoke from. */
    val pipes: StateFlow<List<Pipe>> = combine(pipeWeed.observeJars(), ticking(A_MINUTE_MS)) { jars, now ->
        gameData.pipeWeed.pipesFor(Smoker.COMPANY, jars, now)
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val pickedJar = MutableStateFlow<Int?>(null)

    /** What they'll smoke before the next fight. Null when it's nothing, or there isn't enough to go round. */
    val pipe: StateFlow<Pipe?> = combine(pipes, pickedJar, members) { offered, jarId, company ->
        offered.find { it.jarId == jarId && it.pipefuls >= company.count { member -> member.isFit } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val home: StateFlow<Household> = playerState.map { it?.home ?: Household() }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Household())

    val addIns: List<AddIn> = gameData.addIns

    /** What really goes in each person's meal, by who's eating it. */
    private val addInsNow: StateFlow<Map<String, AddIn>> = combine(home, memberFood, members) { home, food, company ->
        home.addInsFor(company.filter { it.isFit && food[it.memberId] != null }.map { it.memberId }, gameData.addIns)
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun pickAddIn(memberId: String, addInId: String?) { viewModelScope.launch { houseWork.pickAddIn(memberId, addInId) } }

    /** The plainest meals nobody is taking, enough for the long table. Null when there aren't enough. */
    val tablePlates: StateFlow<List<Serving>?> = combine(pantry, memberFood) { stock, held ->
        notHeld(stock, held).sortedBy { it.grade }.flatMap { food -> List(food.quantity) { Serving(food.recipeId, food.grade) } }
            .take(gameData.house.tableMeals).takeIf { it.size == gameData.house.tableMeals }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val tableMeals: Int = gameData.house.tableMeals
    val tableXp: Int = gameData.house.tableXp(WIN_XP)

    fun shareTable() {
        val bandId = activeBandId.value ?: return
        val plates = tablePlates.value ?: return
        viewModelScope.launch { houseWork.shareTable(gameData.house, bandId, plates, WIN_XP) { xp -> band.grantCombatXp(bandId, xp) } }
    }

    /** What the last fight showed or opened. */
    fun newsFrom(report: CombatReport, home: Household): List<String> {
        val favorites = home.justFound.mapNotNull { id ->
            val name = members.value.find { it.memberId == id }?.name?.substringBefore(" ")
            val loved = gameData.addIns.find { it.isLovedBy(id) }?.name
            if (name == null || loved == null) null else "$loved is $name's favorite. It does more for $name than for anyone else."
        }
        val isFirstWin = report.outcome == Outcome.VICTORY.name && home.wins[report.encounterId] == 1
        val places = if (isFirstWin) gameData.land.places.filter { it.opensWith == report.encounterId } else emptyList()
        return favorites + places.map { "There's somewhere new to gather: ${it.name}." }
    }

    fun passRound(jarId: Int?) { pickedJar.value = jarId }

    fun sendOnEncounter() {
        val encounter = _selectedEncounter.value ?: return
        val bandId    = activeBandId.value ?: return
        val enc       = encounterRepo.get(encounter.encounterId) ?: return
        val going     = members.value.filter { it.isFit }.map { it.memberId }.toSet()
        val foodMap   = memberFood.value.filterKeys { it in going }
        val pipe      = pipe.value
        val addIns    = addInsNow.value.filterKeys { foodMap[it] != null }
        viewModelScope.launch {
            if (sessions.activeEncounter(bandId) != null) return@launch
            // Pre-compute fight to find actual end time — band may die early.
            val stage = enc.stages.firstOrNull() ?: return@launch
            val members = band.memberInputsForBand(
                bandId         = bandId,
                memberFood     = foodMap,
                going          = going,
                enemyCategory  = enc.enemyCategory,
                moreFate       = pipe.moreFate,
                addIns         = addIns
            )
            if (members.isEmpty()) return@launch
            val saved = player.get()
            val newStrength = (saved?.newStrength ?: 0) > 0
            val result = EncounterEngine.resolve(stage, members, newStrength = newStrength)

            val watched = withChargeSeen(withLastLook(result.snapshots), stage.chargeAtSec)
            val actualDelayMs = testMode.timer(watchingMs(watched.size))

            // Store combat report so EncounterWorker can apply results and UI can show them.
            val find = if (result.outcome == Outcome.VICTORY) rollFind(enc, canGrow(saved)) else null
            val relic = if (result.outcome == Outcome.VICTORY) rollRelic(nextRelic(gameData.relics, enc.id, saved?.relics.orEmpty().keys, band.membersOf(bandId))) else null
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
                fateDamage               = result.fateDamage,
                fateHits                 = result.fateHits,
                fateBestRun              = result.fateBestRun,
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
            val plates = foodMap.values.filterNotNull().map { Serving(it.recipeId, it.grade) }
            val sent = transactions.run {
                // Checked again here because a double tap can get this far twice.
                if (sessions.activeEncounter(bandId) != null) return@run false
                val shelf = player.get()?.home?.addIns.orEmpty()
                if (addIns.values.groupingBy { it.id }.eachCount().any { (id, count) -> (shelf[id] ?: 0) < count }) return@run false
                if (pipe != null && !pipeWeed.holds(pipe.jarId, going.size)) return@run false
                if (!inventory.takeServings(plates)) return@run false
                if (pipe != null) pipeWeed.smoke(pipe.jarId, going.size)
                inventory.unpack(going)
                player.changeHome { it.eaten(addIns) }
                if (newStrength) player.spendStrength()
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
            pickedJar.value = null
            _selectedEncounter.value = null
        }
    }

    private val Pipe?.moreFate: Float get() = (this?.age?.fatePercent ?: 0) / 100f
    private val extras: Flow<Extras> = combine(hasNewStrength, pipe, addInsNow) { newStrength, pipe, addIns -> Extras(newStrength, pipe.moreFate, addIns) }

    private val going: Flow<List<BandMemberWithState>> = members.map { list -> list.filter { it.isFit } }

    /** The chance of winning with what they've been given. Null while it's being worked out. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val chanceNow: StateFlow<Float?> = combine(_selectedEncounter, memberFood, going, activeBandId, extras, ::NowQuery)
        .distinctUntilChanged()
        .transformLatest { query ->
            emit(null)
            val stage = query.encounter?.stage ?: return@transformLatest
            val bandId = query.bandId ?: return@transformLatest
            val ids = query.going.map { it.memberId }.toSet()
            emit(winChance(stage, band.memberInputsForBand(bandId, query.foodMap, ids, query.encounter.enemyCategory, query.extras.moreFate, query.extras.addIns), newStrength = query.extras.newStrength))
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)    // shared, so the color and the line under it don't each work it out

    /** The chance if everyone had the best the player can usually cook. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val chanceAtBest: Flow<Float?> = combine(_selectedEncounter, going, activeBandId, mealsAtBest, hasNewStrength, ::BestQuery)
        .distinctUntilChanged()
        .transformLatest { query ->
            emit(null)
            val stage = query.encounter?.stage ?: return@transformLatest
            val bandId = query.bandId ?: return@transformLatest
            val ids = query.going.map { it.memberId }.toSet()
            if (query.meals.isEmpty()) return@transformLatest
            val everyoneEats = query.meals.map { meal ->
                band.memberInputsForBand(bandId, ids.associateWith { meal }, ids, query.encounter.enemyCategory)
            }
            emit(bestWinChance(stage, ids.indices.map { person -> everyoneEats.map { it[person] } }, query.newStrength))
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
