package com.liquidcode7.hearthcraft.ui.screen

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
import com.liquidcode7.hearthcraft.ui.viewmodel.HouseViewModel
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

/** The inn where they are: the Pony, or another. The hungry guest, then the common room, which buys anything. */
@Composable
fun PonyTab(onGoTo: (Place) -> Unit, viewModel: PantryViewModel = hiltViewModel(), houseViewModel: HouseViewModel = hiltViewModel(), aleViewModel: AleViewModel = hiltViewModel(), ponyViewModel: PonyViewModel = hiltViewModel()) {
    val pony by ponyViewModel.detail.collectAsState()
    val finished by ponyViewModel.finished.collectAsState()
    val ale by aleViewModel.detail.collectAsState()
    val plates by viewModel.preparedFood.collectAsState()
    val forSale by viewModel.forSale.collectAsState()
    val guest by viewModel.guest.collectAsState()
    val verdict by aleViewModel.verdict.collectAsState()
    val inn by viewModel.inn.collectAsState()
    verdict?.let { VerdictDialog(it, seller = ale?.sellerInText.orEmpty(), prize = aleViewModel.rules.prize, roundsLeft = aleViewModel.rules.roundsInACask, onDismiss = aleViewModel::verdictSeen) }

    finished?.let { ErrandDoneDialog(it, onDismiss = ponyViewModel::finishedSeen) }

    val remembered by ponyViewModel.remembered.collectAsState()
    remembered?.let { RememberedDialog(it, onDismiss = ponyViewModel::rememberedSeen) }

    val slate = pony?.slate
    pony?.shut?.let { door ->
        ScrollingColumn { DoorTile(door, door.note, gift = pony?.gift, onTake = ponyViewModel::takeFrom) }
        return
    }
    val solved by ponyViewModel.solved.collectAsState()
    solved?.let { SolvedDialog(it, onDismiss = ponyViewModel::solvedSeen) }
    val lastWords by viewModel.lastWords.collectAsState()
    val house by houseViewModel.detail.collectAsState()
    val quests = house?.quests.orEmpty()
    val morning by ponyViewModel.morning.collectAsState()
    morning?.let { MorningDialog(it, onDismiss = ponyViewModel::morningSeen) }
    pony?.lamp?.let { lamp ->
        ScrollingColumn {
            ScreenTitle(inn.name)
            LampTile(lamp, onLight = ponyViewModel::lightLamp, onAnswer = ponyViewModel::answerLamp)
            quests.forEach { quest -> BuildQuestTile(quest, onGoTo) }
            PatchOffer()
            NewsTile(inn.newsTitle, pony?.news.orEmpty())
        }
        return
    }

    var filter by remember { mutableStateOf(MealFilter()) }
    ScrollingColumn {
        ScreenTitle(inn.name)
        pony?.gift?.let { DoorTile(it, it.openNote, gift = it, onTake = ponyViewModel::takeFrom) }
        lastWords?.takeIf { it.innId == inn.id }?.let { GuestWordsTile(it) }
        GuestTile(
            inn, guest, visits = pony?.visits?.get(guest?.name) ?: 0,
            dishName = guest?.let { viewModel.dishName(it.dishId) }.orEmpty(),
            plates = onePerQuality(plates.filter { it.recipeId == guest?.dishId }),
            ale = ale, onServe = viewModel::serveGuest
        )
        if (pony?.errands.orEmpty().isNotEmpty() || pony?.oldSupper != null || pony?.puzzle != null || quests.isNotEmpty()) SectionHeading("People who need something")
        pony?.errands.orEmpty().forEach { errand ->
            ErrandTile(errand, onGive = { ponyViewModel.give(errand.errand, it) }, onLeave = { food, heat -> ponyViewModel.leaveHot(errand.errand, food, heat) }, onFinish = { ponyViewModel.finish(errand.errand) })
        }
        pony?.puzzle?.let { PuzzleTile(it, onTry = ponyViewModel::tryPuzzle) }
        pony?.oldSupper?.let { OldSupperTile(it, onTry = ponyViewModel::tryOldSupper) }
        quests.forEach { quest -> BuildQuestTile(quest, onGoTo) }
        PatchOffer()

        SectionHeading("The common room")
        slate?.let { SlateTile(it, onCollect = ponyViewModel::collectSupper) }
        NewsTile(inn.newsTitle, pony?.news.orEmpty() + ale?.takeIf { it.hasRecipe }?.let { it.ale.hintsHeard(it.home, rememberNow()) }.orEmpty())
        ale?.let { PonyAleTile(it, aleViewModel, onOpenKitchen = { onGoTo(Place.COOK) }) }
        if (inn.landId == LONE_LANDS) FetchTile()     // the only one with a patch of its own to mend

        SectionHeading("Sell your spare meals")
        Text(inn.note, style = MaterialTheme.typography.bodySmall, color = Sage)
        if (plates.isEmpty()) Text("Nothing cooked yet.", style = MaterialTheme.typography.bodyMedium)
        else if (forSale.isEmpty()) Text("The company is taking every meal you have.", style = MaterialTheme.typography.bodyMedium)
        else MealFilters(forSale, filter, onChange = { filter = it }, viewModel.lands)
        mealsByLand(filter.of(forSale), viewModel.lands).forEach { (land, dishes) ->
            Text(land, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))
            dishes.forEach { dish -> DishForSale(dish) { food -> PlateForSale(inn, food, onServe = { viewModel.serve(food, it) }) {
            if (slate != null && slate.on == null) OtherButton(onClick = { ponyViewModel.startSupper(food) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text("Tonight's supper: ${ponyViewModel.servingsFor(food)} for ${ponyViewModel.supperGold(food, slate.lastDish)} gold")
            }
            } } }
        }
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
private fun PlateForSale(inn: Inn, food: PreparedFoodDetail, onServe: (count: Int) -> Unit, slate: @Composable () -> Unit) {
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
        slate()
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
