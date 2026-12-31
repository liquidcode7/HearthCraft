package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.wornBy
import com.liquidcode7.hearthcraft.data.model.outfitOf
import com.liquidcode7.hearthcraft.data.model.GearRules
import com.liquidcode7.hearthcraft.data.model.GearSlot
import com.liquidcode7.hearthcraft.data.repository.ForgeRepository
import com.liquidcode7.hearthcraft.data.model.relicsOf
import com.liquidcode7.hearthcraft.data.db.detail
import com.liquidcode7.hearthcraft.data.model.favoriteOf
import com.liquidcode7.hearthcraft.data.model.lessonFor
import com.liquidcode7.hearthcraft.data.model.Lesson
import com.liquidcode7.hearthcraft.data.model.hasKitchenAt
import com.liquidcode7.hearthcraft.data.model.isAt
import com.liquidcode7.hearthcraft.worker.WIN_XP
import com.liquidcode7.hearthcraft.data.model.ownXp
import com.liquidcode7.hearthcraft.data.model.tableIn
import com.liquidcode7.hearthcraft.data.repository.tableXp
import com.liquidcode7.hearthcraft.data.repository.HouseRepository
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.Draught
import com.liquidcode7.hearthcraft.data.model.roundXp
import com.liquidcode7.hearthcraft.data.repository.AleRepository
import com.liquidcode7.hearthcraft.data.repository.TestMode
import com.liquidcode7.hearthcraft.data.repository.PipeWeedRepository
import com.liquidcode7.hearthcraft.data.db.FightDetail
import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.data.db.PreparedFood
import com.liquidcode7.hearthcraft.data.db.saved
import com.liquidcode7.hearthcraft.data.model.Eaten
import com.liquidcode7.hearthcraft.data.model.Leaf
import com.liquidcode7.hearthcraft.data.model.Preparation
import com.liquidcode7.hearthcraft.data.model.STILL_ROOM
import com.liquidcode7.hearthcraft.data.model.SkillTrees
import com.liquidcode7.hearthcraft.data.model.Trip
import com.liquidcode7.hearthcraft.data.model.pipefulsOf
import com.liquidcode7.hearthcraft.data.model.prepare
import com.liquidcode7.hearthcraft.data.model.setOut
import com.liquidcode7.hearthcraft.data.repository.RestRepository
import com.liquidcode7.hearthcraft.engine.with
import com.liquidcode7.hearthcraft.engine.EncounterResult
import com.liquidcode7.hearthcraft.engine.atTheFire
import android.content.Context
import kotlinx.coroutines.delay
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
import com.liquidcode7.hearthcraft.data.model.relicsLeft
import com.liquidcode7.hearthcraft.data.model.rollRelics
import com.liquidcode7.hearthcraft.data.model.relics
import com.liquidcode7.hearthcraft.data.model.called
import com.liquidcode7.hearthcraft.data.model.canBeCarriedBy
import com.liquidcode7.hearthcraft.data.db.CombatReport
import com.liquidcode7.hearthcraft.data.db.EncounterSession
import com.liquidcode7.hearthcraft.data.db.EncounterTicks
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.chosenMembers
import com.liquidcode7.hearthcraft.data.model.isOpenTo
import com.liquidcode7.hearthcraft.data.model.levelForCombatXp
import com.liquidcode7.hearthcraft.data.model.Growth
import com.liquidcode7.hearthcraft.data.model.Grown
import com.liquidcode7.hearthcraft.data.model.grownTo
import com.liquidcode7.hearthcraft.data.repository.BandRepository
import com.liquidcode7.hearthcraft.data.repository.CombatRepository
import com.liquidcode7.hearthcraft.data.repository.EncounterRepository
import com.liquidcode7.hearthcraft.data.repository.FightPause
import com.liquidcode7.hearthcraft.data.model.EffectBook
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

private const val PLAN_SETTLES_MS = 250L    // so tapping through the choices doesn't work out the chance of each one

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
    private val houseWork: HouseRepository,
    private val forge: ForgeRepository,
    private val rests: RestRepository,
    private val fightPause: FightPause
) : ViewModel() {

    /** What the best preparation depends on. Changing the food doesn't, so it isn't worked out again for that. */
    private data class BestQuery(val fight: EncounterDetail?, val prepared: Preparation, val members: List<BandMemberWithState>, val meals: List<PreparedFoodDetail>, val newStrength: Boolean)

    private data class NowQuery(val fight: EncounterDetail?, val prepared: Preparation, val members: List<BandMemberWithState>, val newStrength: Boolean)

    private val playerState = player.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** The best the player can usually cook, whatever is in the pantry. */
    private val mealsAtBest: Flow<List<PreparedFoodDetail>> = combine(playerState, player.observeDiscoveredIds()) { state, known ->
        bestMeals(gameData.recipes, known, state?.cookingXp ?: 0, gameData.cooking, state != null && hasKitchenAt(state, System.currentTimeMillis()))
    }

    fun inspirationsOf(member: BandMemberWithState): List<InspirationInfo> =
        inspirationsOf(gameData.inspirations, member.role, member.fighterBuild)

    fun inspirationName(id: String): String =
        inspirationName(gameData.inspirations, id, members.value.find { it.role.lowercase() == "fighter" }?.fighterBuild ?: "ranged")

    val fightGuide: List<GuideEntry> = gameData.fightGuide

    /** The words for everything that can be on someone in a fight. */
    val effects = EffectBook(gameData.effectWords, gameData.skills, gameData.pipeWeed.leaves, gameData.inspirations, gameData.extras)

    /** Stops the fight under way, or lets it go on. */
    fun pauseOrGoOn() {
        viewModelScope.launch {
            val fight = sessions.activeEncounter(activeBandId.value ?: return@launch) ?: return@launch
            val now = System.currentTimeMillis()
            if (fight.isPaused) fightPause.goOn(fight.bandId, now) else fightPause.pause(fight.bandId, now)
        }
    }

    fun ingredientName(id: String): String = gameData.ingredients.find { it.id == id }?.name ?: id
    /** What the player has won from hidden bosses. */
    val relics: StateFlow<List<Relic>> = playerState
        .map { state -> gameData.relics.filter { it.id in state?.relics.orEmpty() }.map { it.called(state?.home?.relicNames.orEmpty()) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** As it was made, whatever the player calls it. */
    fun relic(id: String): Relic? = gameData.relics.find { it.id == id }

    /** The ones made for them, found or not. */
    fun relicsFor(member: BandMemberWithState): List<Relic> = gameData.relics.filter { it.canBeCarriedBy(member.role, member.fighterBuild) }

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
                val stats = grownTo(level, member, gameData.growthCurves, pState?.home?.growth).stats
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
                    treatedSinceMs = state?.hohTimerStartMs ?: 0L,
                    treatedDurationMs = state?.hohTimerDurationMs ?: 0L,
                    woundTypes = state?.woundTypes?.split(",")?.filter { it.isNotBlank() } ?: emptyList(),
                    might = stats.might,
                    agility = stats.agility,
                    vitality = stats.vitality,
                    will = stats.will,
                    fate = stats.fate,
                    fighterBuild = member.fighterBuild ?: "ranged",
                    wonRelics = relicsOf(member, gameData.relics, pState?.relics.orEmpty()).map { it.called(pState?.home?.relicNames.orEmpty()) },
                    relicId = relicCarriedBy(member, gameData.relics, pState?.relics.orEmpty(), pState?.home?.plainWeapons.orEmpty(), pState?.home?.carrying.orEmpty())?.id,
                    worn = pState?.home?.wornBy(member.id).orEmpty()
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
                relicLine            = relicsLeft(gameData.relics, enc.id, state?.relics.orEmpty(), company).firstOrNull()?.let { "1 in ${it.oneIn} chance of each relic they don't have" },
                stage                = enc.stages.first(),
                enemyCategory        = enc.enemyCategory,
                chargeLine           = enc.chargeLine,
                overrunLine          = enc.overrunLine,
                isUnlocked           = enc.isOpenTo(bandLevel) && !isHidden(enc.id, state),
                picture              = enc.picture,
                approach             = enc.approach,
                fights               = generateSequence(enc) { gameData.encounters.find { next -> next.id == it.deeper } }.count(),
                isDeeper             = gameData.encounters.any { it.deeper == enc.id },
                region               = enc.region,
                landId               = enc.landId,
                wonLine              = enc.wonLine,
                lostLine             = enc.lostLine,
                needs                = enc.needs,
                isHidden             = isHidden(enc.id, state),
                at                   = MapPoint(enc.x, enc.y)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Nobody knows the way there until an errand is done. */
    private fun isHidden(fightId: String, state: PlayerState?): Boolean =
        gameData.errands.any { it.opensFight == fightId && it.id !in state?.home?.helped.orEmpty() }

    /** What's on the Missions map. */
    val missionSpots: StateFlow<List<MissionSpot>> = combine(encounters, playerState) { fights, state -> 
        val home = state?.home ?: Household()
        missionSpots(gameData.landOf(home), fights, home.done, gameData.innOf(home))
    }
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
        .map { preparedMeals(it, gameData.recipes, gameData.extras) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** What each of them is taking on the next mission. It's saved, so a meal picked now is still theirs tomorrow. */
    val memberFood: StateFlow<Map<String, PreparedFoodDetail?>> = combine(inventory.observePacked(), inventory.observePreparedFood()) { packed, stock ->
        mealsHeld(packed, preparedMeals(stock, gameData.recipes, gameData.extras))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val growth: Growth? get() = playerState.value?.home?.growth

    /** What going from one level to another gave someone, and which of those levels were great ones. */
    fun gained(memberId: String, fromLevel: Int, toLevel: Int): Grown {
        val member = gameData.bandMembers.first { it.id == memberId }
        val (before, after) = listOf(fromLevel, toLevel).map { grownTo(it, member, gameData.growthCurves, growth) }
        return Grown(after.stats - before.stats, after.greatLevels - before.greatLevels.toSet())
    }

    /** Someone's stats and strengths if they ate this. Null means going hungry. */
    fun asFed(member: BandMemberWithState, meal: PreparedFoodDetail?): MemberInput =
        memberInput(gameData.bandMembers.first { it.id == member.memberId }, gameData.growthCurves, member.level, meal?.plate, growth = growth, outfit = gameData.gear.outfitOf(member.worn)).with(meal?.extra)

    private val _selectedEncounter = MutableStateFlow<EncounterDetail?>(null)
    val selectedEncounter: StateFlow<EncounterDetail?> = _selectedEncounter.asStateFlow()

    fun assignFoodToMember(memberId: String, food: PreparedFoodDetail?) {
        viewModelScope.launch {
            if (food == null) inventory.unpack(listOf(memberId))
            else inventory.pack(memberId, food.serving)
        }
    }
    fun selectEncounter(detail: EncounterDetail?) { _selectedEncounter.value = detail }

    private fun canGrow(state: PlayerState?): Set<String> =
        plantable(gameData.ingredients, state?.cuttings.orEmpty()).map { it.id }.toSet()

    /** They've been moved by beauty since the last fight, so inspirations are likelier in the next one. */
    val hasNewStrength: StateFlow<Boolean> = playerState
        .map { (it?.newStrength ?: 0) > 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val home: StateFlow<Household> = playerState.map { it?.home ?: Household() }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Household())

    val extras: List<AddIn> = gameData.extras
    val draughts: List<Draught> = gameData.draughts

    val skills: SkillTrees = gameData.skills

    /** The company's leaves, and how many pipefuls there are of each. */
    val leaves: StateFlow<Map<Leaf, Int>> = pipeWeed.observeJars().map { jars ->
        gameData.pipeWeed.leaves.filter { it.comfort != null }.associateWith { pipefulsOf(it.id, jars) }.filterValues { it > 0 }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    /** The fight after the campfire while they're out, or the one that's open on the map. */
    val nextFight: StateFlow<EncounterDetail?> = combine(home, encounters, _selectedEncounter) { home, fights, selected ->
        if (home.trip == null) selected else fights.find { it.encounterId == home.trip.next }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** What each of them really takes into the next fight. */
    val prepared: StateFlow<Preparation> = combine(home, memberFood, members, pipeWeed.observeJars(), nextFight) { home, food, company, jars, fight ->
        preparation(home, food, company, jars, hasFireNext = (fight?.fights ?: 1) > 1)
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Preparation())

    private fun preparation(home: Household, food: Map<String, PreparedFoodDetail?>, company: List<BandMemberWithState>, jars: List<LeafJar>, hasFireNext: Boolean) = home.prepare(
        fit = company.filter { it.isFit }.map { it.memberId },
        plates = food.mapNotNull { (id, plate) -> plate?.let { id to Eaten(it.recipeId, it.grade, it.extra?.id.orEmpty()) } }.toMap(),
        jars = jars, rules = gameData.pipeWeed, extras = gameData.extras, draughts = gameData.draughts, hasFireNext = hasFireNext
    )

    /** What they've eaten already on this trip, for showing. */
    fun mealOf(eaten: Eaten): PreparedFoodDetail? =
        preparedMeals(listOf(PreparedFood(eaten.dishId, grade = eaten.grade, quantity = 1, extras = eaten.addInId)), gameData.recipes, gameData.extras).singleOrNull()

    fun tapSkill(member: BandMemberWithState, skillId: String) {
        val tree = skills.of(member.role) ?: return
        viewModelScope.launch { houseWork.tapSkill(member.memberId, tree, skillId, skills.pointsAt(member.level), skills.isLastOpenAt(member.level)) }
    }
    fun pickPipe(memberId: String, leafId: String?) { viewModelScope.launch { houseWork.pickPipe(memberId, leafId) } }
    fun pickDraught(memberId: String, draughtId: String?) { viewModelScope.launch { houseWork.pickDraught(memberId, draughtId) } }
    fun pickWeapon(memberId: String, relicId: String?) { viewModelScope.launch { houseWork.pickWeapon(memberId, relicId) } }
    val gear: GearRules get() = gameData.gear
    fun wear(memberId: String, gearId: Int) { viewModelScope.launch { forge.wear(memberId, gearId, gear) } }
    fun takeOff(memberId: String, slot: GearSlot) { viewModelScope.launch { forge.takeOff(memberId, slot, gear) } }
    fun nameRelic(relicId: String, typed: String) { viewModelScope.launch { houseWork.nameRelic(relicId, typed) } }
    fun unveil(relicId: String, typed: String, bearerId: String?) { viewModelScope.launch { houseWork.unveil(relicId, typed, bearerId) } }
    fun goHome() { viewModelScope.launch { rests.goHome() } }

    /** A page of the story, in front of everything else until they go on. */
    private val _page = MutableStateFlow<StoryPage?>(null)
    val page: StateFlow<StoryPage?> = _page.asStateFlow()

    private fun hasRead(page: StoryPage) = page.id in home.value.read

    /** The page for a fight, once it's been read. */
    fun readAgain(fight: EncounterDetail): (() -> Unit)? {
        val page = fight.page()?.takeIf(::hasRead) ?: return null
        return { _page.value = page.copy(isSeenBefore = true) }
    }

    /** Puts the page away and goes nowhere. */
    fun closePage() { _page.value = null }

    /** Turns the page, and goes on with whatever it was in the way of. */
    fun readOn() {
        val page = _page.value ?: return
        _page.value = null
        if (page.isSeenBefore) return
        viewModelScope.launch {
            houseWork.markRead(page.id)
            if (page.isBeforeAFight) send()
        }
    }

    /** Opens a fight on the map, with its page first if it has one they haven't read. */
    fun openFight(fight: EncounterDetail) {
        selectEncounter(fight)
        fight.approachPage()?.takeIf { !hasRead(it) }?.let { _page.value = it }
    }

    /** The plainest meals nobody is taking, enough for the long table. Null when there aren't enough. */
    val tablePlates: StateFlow<List<PreparedFoodDetail>?> = combine(pantry, memberFood) { stock, held ->
        plainestFirst(notHeld(stock, held)).flatMap { food -> List(food.quantity) { food } }
            .take(gameData.house.tableMeals).takeIf { it.size == gameData.house.tableMeals }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val tableMeals: Int = gameData.house.tableMeals
    /** What sitting down adds after this fight. */
    fun tableXp(report: CombatReport): Int = gameData.house.tableXp(winXp(report))
    private fun winXp(report: CombatReport): Int = gameData.encounters.find { it.id == report.encounterId }?.ownXp(WIN_XP) ?: WIN_XP

    fun shareTable(report: CombatReport, landId: String) {
        val bandId = activeBandId.value ?: return
        val plates = tablePlates.value ?: return
        viewModelScope.launch { houseWork.shareTable(gameData.house, tableIn(landId), bandId, plates.map { it.serving }, winXp(report)) { xp -> band.grantCombatXp(bandId, xp) } }
    }

    /** What the last fight showed or opened. */
    fun newsFrom(report: CombatReport, home: Household): List<String> {
        val favorites = home.justFound.mapNotNull { id ->
            val name = members.value.find { it.memberId == id }?.name?.substringBefore(" ")
            val loved = gameData.extras.find { it.id == home.foundWith[id] }?.favoriteOf(id, gameData.addIns)
            if (name == null || loved == null) null else "$loved is $name's favorite. It does more for $name than for anyone else."
        }
        val isFirstWin = report.outcome == Outcome.VICTORY.name && home.wins[report.encounterId] == 1
        val places = if (isFirstWin) gameData.lands.flatMap { it.places }.filter { it.opensWith == report.encounterId } else emptyList()
        val doors = if (isFirstWin) gameData.lands.flatMap { it.closed }.filter { it.opensWith == report.encounterId } else emptyList()
        val hidden = if (isFirstWin) gameData.lands.flatMap { it.hidden }.filter { it.opensWith == report.encounterId } else emptyList()
        val stillRoom = if (report.outcome == Outcome.DEFEAT.name && report.coldIds.isNotEmpty() && STILL_ROOM !in home.built) listOf("You can build a still-room at home now.") else emptyList()
        val cameAcross = if (isFirstWin) gameData.encounters.find { it.id == report.encounterId }?.firstWinLine.orEmpty() else ""
        return listOf(cameAcross, report.detail.lesson).filter { it.isNotEmpty() } + favorites + places.map { "There's somewhere new to gather: ${it.name}." } + doors.map { "${it.name}: ${it.openNote}" } + hidden.map { "There's somewhere new on your map: ${it.name}." } + stillRoom
    }

    /** Sends them, or shows the page that comes first. */
    fun sendOnEncounter() {
        val page = nextFight.value?.page()?.takeIf { !hasRead(it) }
        if (page != null) _page.value = page else viewModelScope.launch { send() }
    }

    private suspend fun send() {
        val enc    = encounterRepo.get(nextFight.value?.encounterId ?: return) ?: return
        val bandId = activeBandId.value ?: return
        if (sessions.activeEncounter(bandId) != null) return
        if (player.get()?.home?.isAt(enc.landId, System.currentTimeMillis()) != true) return
        val prepared = prepared.value
        val foodMap = memberFood.value.filterKeys { it in prepared.newMeals }
        run {
            // Pre-compute fight to find actual end time — band may die early.
            val stage = enc.stages.firstOrNull() ?: return
            val members = band.memberInputsForBand(bandId, prepared, enc.enemyCategory)
            if (members.isEmpty()) return
            val saved = player.get()
            val newStrength = (saved?.newStrength ?: 0) > 0
            val result = EncounterEngine.resolve(stage, members, newStrength = newStrength, grievousWoundSpecs = enc.grievousWoundSpecs)

            val watched = withChargeSeen(withLastLook(result.snapshots), stage)
            val actualDelayMs = testMode.timer(watchingMs(watched.size))

            // Store combat report so EncounterWorker can apply results and UI can show them.
            val find = if (result.outcome == Outcome.VICTORY) rollFind(enc, canGrow(saved)) else null
            val relicsFound = if (result.outcome == Outcome.VICTORY) rollRelics(relicsLeft(gameData.relics, enc.id, saved?.relics.orEmpty(), band.membersOf(bandId))) else emptyList()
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
                foundRelicId             = relicsFound.joinToString(",") { it.id },
                detailJson               = detailOf(result, prepared, saved?.home?.trip, enc, enc.lessonFor(saved?.home?.done.orEmpty())).saved()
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
                encounterId    = enc.id,
                bandId         = bandId,
                durationMs     = actualDelayMs
            )
            val plates = foodMap.values.filterNotNull().map { it.serving }
            val sent = transactions.run {
                // Checked again here because a double tap can get this far twice.
                if (sessions.activeEncounter(bandId) != null) return@run false
                val now = player.get()?.home ?: return@run false
                // Anything picked or used up since would make this fight a different one.
                if (preparation(now, memberFood.value, this@BandViewModel.members.value, pipeWeed.jars(), hasFireNext = enc.deeper.isNotEmpty()) != prepared) return@run false
                if (!inventory.takeServings(plates) || !pipeWeed.smokeEach(prepared.pipes.values)) return@run false
                inventory.unpack(prepared.newMeals)
                player.changeHome { it.setOut(enc, prepared) }
                if (newStrength) player.spendStrength()
                combatRepo.save(report)
                sessions.saveTicks(ticks)
                sessions.startEncounter(
                    EncounterSession(
                        bandId         = bandId,
                        encounterId    = enc.id,
                        startedAtMs    = System.currentTimeMillis(),
                        durationMs     = actualDelayMs,
                        workRequestId  = request.id.toString()
                    )
                )
                WorkManager.getInstance(context).enqueueAndWait(request)
                true
            }
            if (sent) _selectedEncounter.value = null
        }
    }

    fun draughtName(id: String): String? = gameData.draughts.find { it.id == id }?.name

    /** What the report needs that has no column of its own. */
    private fun detailOf(result: EncounterResult, prepared: Preparation, trip: Trip?, enc: Encounter, lesson: Lesson?) = FightDetail(
        skills = prepared.skills,
        fromSkills = result.fromSkills,
        inMeals = prepared.meals.filterValues { meal -> gameData.extras.any { it.id == meal.addInId && it.isMix } }.mapValues { it.value.addInId },
        fromMeals = result.fromMeals,
        damageLostToCold = result.damageLostToCold,
        healingLostToCold = result.healingLostToCold,
        damageLostToSteel = result.damageLostToSteel,
        drunk = prepared.drunk,
        fellToPoison = result.fellToPoison,
        poisonCleared = result.poisonCleared,
        bloodTaken = result.bloodTaken,
        badBloodDamage = result.badBloodDamage,
        frozenFor = result.frozenFor,
        guestFell = enc.stages.first().guest?.name.orEmpty().takeIf { result.guestFell }.orEmpty(),
        spoils = if (result.outcome == Outcome.VICTORY) enc.spoils else emptyMap(),
        lesson = lesson?.line.orEmpty(),
        manaLeft = result.manaLeft.takeIf { members.value.any { it.role.lowercase() == "keeper" && it.memberId in result.memberMaxHp } },
        woundTypes = result.grievousWoundTypes,
        afterRest = atTheFire(trip?.conditions.orEmpty() + prepared.conditions, result, prepared.pipes.mapNotNull { (id, leaf) -> leaf.comfort?.let { id to it } }.toMap())
    )

    /** The chance of winning with what they've been given. Null while it's being worked out. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val chanceNow: StateFlow<Float?> = combine(nextFight, prepared, members, hasNewStrength, ::NowQuery)
        .distinctUntilChanged()
        .transformLatest { query ->
            emit(null)
            val fight = query.fight ?: return@transformLatest
            val bandId = activeBandId.value ?: return@transformLatest
            delay(PLAN_SETTLES_MS)
            emit(winChance(fight.stage, band.memberInputsForBand(bandId, query.prepared, fight.enemyCategory), newStrength = query.newStrength))
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)    // shared, so the color and the line under it don't each work it out

    /** The chance if everyone had the best the player can usually cook, and nothing else changed. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val chanceAtBest: Flow<Float?> = combine(nextFight, prepared.map { it.copy(meals = emptyMap(), newMeals = emptySet(), newExtras = emptyMap()) }.distinctUntilChanged(), members, mealsAtBest, hasNewStrength, ::BestQuery)
        .distinctUntilChanged()
        .transformLatest { query ->
            emit(null)
            val fight = query.fight ?: return@transformLatest
            val bandId = activeBandId.value ?: return@transformLatest
            val ids = query.prepared.going
            if (query.meals.isEmpty() || ids.isEmpty()) return@transformLatest
            delay(PLAN_SETTLES_MS)
            val everyoneEats = query.meals.map { meal ->
                band.memberInputsForBand(bandId, query.prepared.copy(meals = ids.associateWith { Eaten(meal.recipeId, meal.grade) }), fight.enemyCategory)
            }
            emit(bestWinChance(fight.stage, everyoneEats.first().indices.map { person -> everyoneEats.map { it[person] } }, query.newStrength))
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
