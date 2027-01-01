package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.ui.viewmodel.QuestViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PipeWeedViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.LogQuest
import com.liquidcode7.hearthcraft.ui.viewmodel.InnDetail
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.liquidcode7.hearthcraft.ui.viewmodel.mealsByLand
import com.liquidcode7.hearthcraft.ui.viewmodel.MealFilter
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import com.liquidcode7.hearthcraft.data.model.LONE_LANDS
import com.liquidcode7.hearthcraft.data.model.TapPerk
import com.liquidcode7.hearthcraft.data.model.guestGold
import com.liquidcode7.hearthcraft.data.model.hintsHeard
import com.liquidcode7.hearthcraft.data.model.tapPercent
import com.liquidcode7.hearthcraft.ui.viewmodel.AleDetail
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.viewmodel.GuestWords
import com.liquidcode7.hearthcraft.data.model.ClosedPlace
import com.liquidcode7.hearthcraft.ui.viewmodel.PonyViewModel
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.AleViewModel
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.HungryGuest
import com.liquidcode7.hearthcraft.data.model.Inn
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.PantryViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PreparedFoodDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.onePerQuality
import com.liquidcode7.hearthcraft.ui.viewmodel.plainestFirst

// Which page is open over the inn. A quest's is its own id.
private const val LAMP = "the lamp"
private const val PATCH = "the patch"
private const val SLATE = "the slate"
private const val NEWS = "the news"
private const val ALE = "the ale"
private const val FETCH = "the pipe-weed"
private const val SALE = "the meals"

/** The inn where they are: the Pony, or another. The hungry guest, then a line for everyone and everything else. Each line opens a page. */
@Composable
fun PonyTab(onGoTo: (Place) -> Unit, viewModel: PantryViewModel = hiltViewModel(), aleViewModel: AleViewModel = hiltViewModel(), ponyViewModel: PonyViewModel = hiltViewModel(), questViewModel: QuestViewModel = hiltViewModel(), leafViewModel: PipeWeedViewModel = hiltViewModel()) {
    val pony by ponyViewModel.detail.collectAsState()
    val ale by aleViewModel.detail.collectAsState()
    val plates by viewModel.preparedFood.collectAsState()
    val forSale by viewModel.forSale.collectAsState()
    val guest by viewModel.guest.collectAsState()
    val inn by viewModel.inn.collectAsState()
    val lastWords by viewModel.lastWords.collectAsState()
    val quests by questViewModel.lists.collectAsState()
    val patch by leafViewModel.patch.collectAsState()
    val leavesFound by leafViewModel.found.collectAsState()
    val fetching by leafViewModel.fetching.collectAsState()
    var page by rememberSaveable { mutableStateOf("") }

    pony?.shut?.let { door ->
        ScrollingColumn { DoorTile(door, door.note, gift = pony?.gift, onTake = ponyViewModel::takeFrom) }
        return
    }
    val now = rememberNow()
    val lamp = pony?.lamp
    val slate = pony?.slate?.takeIf { lamp == null }
    val asking = quests?.open.orEmpty().values.flatten().filter { it.landId == inn.landId && it.where == inn.name }
    val offer = patch?.takeIf { !it.isAsked && it.isOffered }?.ground
    val news = pony?.news.orEmpty() + ale?.takeIf { it.hasRecipe && lamp == null }?.let { it.ale.hintsHeard(it.home, now) }.orEmpty()

    @Composable
    fun Line(id: String, line: InnLine) = LineTile(line.title, line.under, line.status, line.isReady) { page = id }

    ScrollingColumn {
        ScreenTitle(inn.name)
        if (lamp != null) Line(LAMP, lampLine(lamp, now))
        else {
            pony?.gift?.let { DoorTile(it, it.openNote, gift = it, onTake = ponyViewModel::takeFrom) }
            lastWords?.takeIf { it.innId == inn.id }?.let { GuestWordsTile(it) }
            GuestTile(
                inn, guest, visits = pony?.visits?.get(guest?.name) ?: 0,
                dishName = guest?.let { viewModel.dishName(it.dishId) }.orEmpty(),
                plates = onePerQuality(plates.filter { it.recipeId == guest?.dishId }),
                ale = ale, onServe = viewModel::serveGuest
            )
        }
        if (asking.isNotEmpty() || offer != null) SectionHeading(if (lamp == null) "People who need something" else "Things to do")
        asking.forEach { quest -> LineTile(quest.title, quest.who, quest.progress, quest.isReady) { page = quest.id } }
        offer?.let { Line(PATCH, InnLine(it.name, it.who, "New")) }
        if (lamp == null) SectionHeading("The common room")
        slate?.let { Line(SLATE, slateLine(it, now)) }
        if (lamp == null) ale?.let { aleLine(it, now) }?.let { Line(ALE, it) }
        if (inn.landId == LONE_LANDS && leavesFound.isNotEmpty()) Line(FETCH, fetchLine(fetching, now))     // the only one with a patch of its own to mend
        if (lamp == null) Line(SALE, InnLine("Sell your spare meals", "", forSale.sumOf { it.quantity }.let { if (it == 1) "1 meal" else "$it meals" }))
        if (news.isNotEmpty()) Line(NEWS, InnLine(inn.newsTitle, ""))
    }

    val close = { page = "" }
    when (page) {
        LAMP  -> lamp?.let { InnPage("The lamp in the window", close) { LampPage(it, onLight = ponyViewModel::lightLamp, onAnswer = ponyViewModel::answerLamp) } }
        PATCH -> offer?.let { InnPage(it.name, close) { PatchOffer(it, onHelp = { close(); leafViewModel.askAboutGround() }) } }
        SLATE -> slate?.let { InnPage("Tonight's supper", close) {
            SlatePage(
                it.copy(lastDish = viewModel.dishName(it.lastDish)), onePerQuality(forSale), ponyViewModel::servingsFor, goldFor = { food -> ponyViewModel.supperGold(food, it.lastDish) },
                onPick = ponyViewModel::startSupper, onCollect = ponyViewModel::collectSupper
            )
        } }
        NEWS  -> InnPage(inn.newsTitle, close) { news.forEach { Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 12.dp)) } }
        ALE   -> ale?.let { detail -> aleLine(detail, now)?.let { InnPage(it.title, close) { InnAle(detail, aleViewModel, onOpenKitchen = { close(); onGoTo(Place.COOK) }) } } }
        FETCH -> InnPage("Pipe-weed from Bree", close) { FetchPage() }
        SALE  -> InnPage("Sell your spare meals", close) { MealsForSale(inn, plates.isNotEmpty(), forSale, viewModel) }
        else  -> asking.find { it.id == page }?.let { quest ->
            InnPage(quest.title, close) { AskedAtTheInn(quest, pony, ponyViewModel, onGoTo = { close(); onGoTo(it) }) }
        }
    }
    // These come after the pages, so they open on top of them.
    Endings(ponyViewModel)
    val verdict by aleViewModel.verdict.collectAsState()
    verdict?.let { VerdictDialog(it, seller = ale?.sellerInText.orEmpty(), prize = aleViewModel.rules.prize, roundsLeft = aleViewModel.rules.roundsInACask, onDismiss = aleViewModel::verdictSeen) }
}

@Composable
private fun InnPage(title: String, onClose: () -> Unit, content: @Composable () -> Unit) =
    FullPage(onClose, beside = { Text(title, style = MaterialTheme.typography.headlineSmall) }) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 16.dp)) { content() }
    }

/** A quest as it is in the log, with what can be done about it here. */
@Composable
private fun AskedAtTheInn(quest: LogQuest, pony: InnDetail?, viewModel: PonyViewModel, onGoTo: (Place) -> Unit) {
    QuestWords(quest)
    val errand = pony?.errands?.find { it.errand.id == quest.id }
    val puzzle = pony?.puzzle?.takeIf { it.puzzle.id == quest.id }
    val supper = pony?.oldSupper?.takeIf { it.supper.gives == quest.id }
    when {
        errand != null -> ErrandActions(errand, onGive = { viewModel.give(errand.errand, it) }, onLeave = { food, heat -> viewModel.leaveHot(errand.errand, food, heat) }, onFinish = { viewModel.finish(errand.errand) })
        puzzle != null -> PuzzleActions(puzzle, onTry = viewModel::tryPuzzle)
        supper != null -> OldSupperActions(supper, onTry = viewModel::tryOldSupper)
        quest.place != Place.INN -> OtherButton(onClick = { onGoTo(quest.place) }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) { Text("Go to the ${quest.place.label} page") }
    }
}

/** How something turned out, until the player has read it. */
@Composable
private fun Endings(viewModel: PonyViewModel) {
    val finished by viewModel.finished.collectAsState()
    finished?.let { ErrandDoneDialog(it, onDismiss = viewModel::finishedSeen) }
    val remembered by viewModel.remembered.collectAsState()
    remembered?.let { RememberedDialog(it, onDismiss = viewModel::rememberedSeen) }
    val solved by viewModel.solved.collectAsState()
    solved?.let { SolvedDialog(it, onDismiss = viewModel::solvedSeen) }
    val morning by viewModel.morning.collectAsState()
    morning?.let { MorningDialog(it, onDismiss = viewModel::morningSeen) }
}

/** Everything the common room would buy, by land. */
@Composable
private fun MealsForSale(inn: Inn, hasMeals: Boolean, forSale: List<PreparedFoodDetail>, viewModel: PantryViewModel) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    var filter by remember { mutableStateOf(MealFilter()) }
    Text(inn.note, style = MaterialTheme.typography.bodyMedium, color = Sage)
    if (!hasMeals) Text("Nothing cooked yet.", style = MaterialTheme.typography.bodyMedium)
    else if (forSale.isEmpty()) Text("The company is taking every meal you have.", style = MaterialTheme.typography.bodyMedium)
    else MealFilters(forSale, filter, onChange = { filter = it }, viewModel.lands)
    mealsByLand(filter.of(forSale), viewModel.lands).forEach { (land, dishes) ->
        Text(land, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))
        dishes.forEach { dish -> DishForSale(dish) { food -> PlateForSale(inn, food, onServe = { viewModel.serve(food, it) }) } }
    }
}

/** What the guest who's just eaten had to say. */
@Composable
private fun GuestWordsTile(said: GuestWords) = Tile {
    Text(said.guest, style = MaterialTheme.typography.titleSmall)
    Text(said.words.ifEmpty { "They eat, pay, and give you a nod." }, style = MaterialTheme.typography.bodyMedium)
    said.thanks.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = Milk) }
}

/** An inn's door, with a button for anything the innkeeper has for them. */
@Composable
private fun DoorTile(door: ClosedPlace, words: String, gift: ClosedPlace?, onTake: (ClosedPlace) -> Unit) {
    Tile(isMarked = gift != null) {
        Text(door.name, style = MaterialTheme.typography.titleSmall)
        Text(words, style = MaterialTheme.typography.bodyMedium)
        if (gift != null) Button(onClick = { onTake(gift) }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) { Text(gift.giveButton) }
    }
}

/** Who's hungry, with a button for each quality of their dish you could give them. */
@Composable
private fun GuestTile(inn: Inn, guest: HungryGuest?, visits: Int, dishName: String, plates: List<PreparedFoodDetail>, ale: AleDetail?, onServe: (PreparedFoodDetail) -> Unit) {
    val morePercent = ale?.let { it.ale.tapPercent(it.home, TapPerk.GUESTS_PAY) } ?: 0
    Tile(isMarked = plates.isNotEmpty()) {
        if (guest == null) {
            Text("Nobody's waiting. Someone new will be in when you're back from a day out.", style = MaterialTheme.typography.bodyMedium)
            return@Tile
        }
        Text("${guest.name} is hungry for $dishName.", style = MaterialTheme.typography.titleSmall)
        Text("Pays ${inn.guestGoldTimes} times the usual gold. No hurry.", style = MaterialTheme.typography.bodySmall, color = Sage)
        if (morePercent > 0) Text("Your ale on tap adds $morePercent%.", style = MaterialTheme.typography.bodySmall, color = Milk)
        val left = inn.visitsToTrust - visits
        if (left > 0) Text(
            if (left == 1) "Once they've eaten, they'll trust you enough to ask for something." else "They don't know you well yet. You've fed them $visits of ${inn.visitsToTrust} times.",
            style = MaterialTheme.typography.bodySmall, color = Milk
        )
        plates.forEach { food ->
            WasteNote(food)
            Row(modifier = Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GradeBadge(food.grade)
                Button(onClick = { onServe(food) }, modifier = Modifier.weight(1f)) {
                    Text("Serve the hungry guest: ${inn.guestGold(food.grade, morePercent)} gold")
                }
            }
        }
    }
}

/** One line for a dish, however many ways it's been cooked. Tapping it brings out what can be done with each. */
@Composable
private fun DishForSale(dish: List<PreparedFoodDetail>, plate: @Composable (PreparedFoodDetail) -> Unit) {
    var isOpen by rememberSaveable(dish.first().recipeId) { mutableStateOf(false) }
    Tile(onClick = { isOpen = !isOpen }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(dish.first().name, style = MaterialTheme.typography.titleSmall)
                if (!isOpen) Qualities(onePerQuality(dish).map { one -> one.copy(quantity = dish.filter { it.grade == one.grade }.sumOf { it.quantity }) })
            }
            Icon(if (isOpen) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = if (isOpen) "Close" else "Open", tint = Brass)
        }
        if (isOpen) plainestFirst(dish).forEach { plate(it) }
    }
}

@Composable
private fun PlateForSale(inn: Inn, food: PreparedFoodDetail, onServe: (count: Int) -> Unit) {
    val gold = inn.gold[food.grade]
    Column(Modifier.padding(top = 14.dp)) {
        Qualities(listOf(food))
        WasteNote(food)
        Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ServeButton("Serve one", gold, Modifier.weight(1f)) { onServe(1) }
            if (food.quantity > 1) {
                ServeButton("Serve all ${food.quantity}", gold * food.quantity, Modifier.weight(1f)) { onServe(food.quantity) }
            }
        }
    }
}

@Composable
private fun ServeButton(label: String, gold: Int, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, Brass), contentPadding = PaddingValues(6.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = Brass)
            Text("$gold gold", style = MaterialTheme.typography.bodySmall, color = Sage)
        }
    }
}
