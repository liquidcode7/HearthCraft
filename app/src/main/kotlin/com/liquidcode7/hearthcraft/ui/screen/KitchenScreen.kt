package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.Craft
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.BuildPage
import com.liquidcode7.hearthcraft.data.model.campPlaceName
import com.liquidcode7.hearthcraft.ui.viewmodel.Stay
import com.liquidcode7.hearthcraft.data.model.cookingPlaceName
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import com.liquidcode7.hearthcraft.data.model.LevelProgress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.AleViewModel
import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.repository.DonePot
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BookEntry
import com.liquidcode7.hearthcraft.ui.viewmodel.CampDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.KitchenViewModel
import com.liquidcode7.hearthcraft.ui.viewmodel.PotLine

private const val FIRES_WIDTH = 0.42f   // stops short of the Pony's sign
internal const val SHORT_ALPHA = 0.55f   // dim enough to skip past, clear enough to read

/** The book of dishes. Tapping one opens its pot. */
@Composable
fun CookTab(
    backdrop: Backdrop, stay: Stay, onFind: (Place, String) -> Unit, onOpenPony: () -> Unit,
    viewModel: KitchenViewModel = hiltViewModel(), aleViewModel: AleViewModel = hiltViewModel()
) {
    val cooking by viewModel.cooking.collectAsState()
    val pot by viewModel.pot.collectAsState()
    val camp by viewModel.camp.collectAsState()
    val donePots by viewModel.donePots.collectAsState()

    KitchenBookPage(viewModel, aleViewModel, backdrop, stay, camp, cooking, onOpenPony)
    // Waits while a dish is open, so it never lands on top of what they're doing.
    if (donePots.isNotEmpty() && pot == null) DonePotsDialog(donePots, viewModel::dishName, viewModel::extra, onDismiss = { viewModel.potsSeen(donePots.size) })
    pot?.let {
        PotPage(
            it, viewModel, isWalking = stay.journey != null, hasFreeFire = camp.canUse.any { place -> cooking.none { it.id == place } },
            onFind = { place, id -> viewModel.close(); onFind(place, id) }
        )
    }
}

/** What came off the fire, and how well. */
@Composable
private fun DonePotsDialog(pots: List<DonePot>, dishName: (String) -> String, extra: (String) -> AddIn?, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Off the hearth") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                pots.forEach { pot ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(dishName(pot.recipeId), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        GradeBadge(pot.grade)
                        Text("×${pot.servings}", style = MaterialTheme.typography.titleMedium, color = Milk)
                    }
                    ExtraLine(extra(pot.extras))
                }
                Text("In your pantry now.", style = MaterialTheme.typography.bodySmall, color = Sage)
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Cook something else") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KitchenBookPage(
    viewModel: KitchenViewModel, aleViewModel: AleViewModel, backdrop: Backdrop, stay: Stay, camp: CampDetail,
    cooking: List<CookingSession>, onOpenPony: () -> Unit
) {
    val brewing by aleViewModel.detail.collectAsState()
    val ale = brewing.takeIf { stay.journey == null }     // each inn has its own barrels
    val book by viewModel.book.collectAsState()
    val pages by viewModel.pages.collectAsState()
    // It opens on the land they're in, and goes back to that when they travel.
    var openLands by rememberSaveable(stay.land.id) { mutableStateOf(listOf(stay.land.id)) }
    val level by viewModel.level.collectAsState()
    var isAleOpen by rememberSaveable { mutableStateOf(false) }
    ale?.takeIf { isAleOpen }?.let {
        ModalBottomSheet(onDismissRequest = { isAleOpen = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = DoorRaised) {
            AlePanel(it, aleViewModel.ingredientName, onBrew = { aleViewModel.brew(); isAleOpen = false })
        }
    }

    val (hearths, oven) = camp.places.partition { it <= 1 }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(backdrop.scroll).padding(horizontal = SCREEN_EDGE, vertical = 12.dp)) {
        // One above the other, so they stay clear of the inn on the right.
        Column(modifier = Modifier.fillMaxWidth(FIRES_WIDTH).heightIn(min = backdrop.room), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            hearths.forEach { place -> Fire(placeName(place, stay), cooking.find { it.id == place }, viewModel::dishName, viewModel::extra) }
            stay.journey?.let { OnTheWay(stay.land, it) }
        }
        // Below the picture, where there's room for both side by side.
        if (oven.isNotEmpty()) Row(modifier = Modifier.padding(top = 14.dp)) {
            oven.forEach { place -> Fire(placeName(place, stay), cooking.find { it.id == place }, viewModel::dishName, viewModel::extra, Modifier.weight(1f)) }
        }

        val kept by viewModel.kept.collectAsState()
        if (kept.isNotEmpty()) Text("Not used up after all, and back on the shelf: ${kept.joinToString(", ") { it.name.lowercase() }}.", style = MaterialTheme.typography.bodySmall, color = Milk, modifier = Modifier.padding(top = 14.dp))
        Spacer(Modifier.height(20.dp))
        CookingLevel(level, asFarAs = stay.land.nameInText.takeIf { book.isNotEmpty() && book.all { it.isTopLevel } })
        Spacer(Modifier.height(20.dp))
        SectionTitle("Recipes you know")
        pages.forEach { page ->
            val id = page.land.id
            val isOpen = pages.size == 1 || id in openLands
            // With one land there's nothing to choose between, so there's no bar.
            if (pages.size > 1) DropBar(page.land.name, if (page.dishes.size == 1) "1 recipe" else "${page.dishes.size} recipes", isOpen, onTap = { openLands = if (isOpen) openLands - id else openLands + id })
            if (isOpen) {
                page.dishes.forEach { BookRow(it, viewModel::ingredientName, onOpen = { viewModel.open(it.dish) }) }
                ale?.takeIf { it.hasRecipe && id == stay.land.id }?.let { AleRow(it, aleViewModel.ingredientName, onOpen = { isAleOpen = true }) }
            }
            if (pages.size > 1) Spacer(Modifier.height(10.dp))
        }
        ale?.takeIf { it.hasRecipe }?.let {
            Spacer(Modifier.height(20.dp))
            SectionTitle("Your barrels")
            BarrelsTile(it, onOpenPony)
        }
        if (stay.journey != null) return@Column
        WorkingHere(BuildPage.COOK, "Smoking")
        val barrel = ale?.takeIf { it.canBuyBarrel }
        UpgradesHere(BuildPage.COOK, others = { barrel?.let { BarrelUpgrade(it, onBuy = aleViewModel::buyBarrel) } }, hasOthers = barrel != null)
    }
}

private fun placeName(place: Int, stay: Stay): String = if (stay.isInBree) cookingPlaceName(place) else campPlaceName(place)

/** How good a cook they are. It counts for every dish. [asFarAs] is the land whose food has nothing left to teach, if they know no other. */
@Composable
private fun CookingLevel(level: LevelProgress, asFarAs: String?) {
    Row(modifier = Modifier.padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Cooking level ${level.level}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        SkillsButton(Craft.COOKING)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Bar(if (asFarAs != null) 1f else level.fraction, Brass, Modifier.weight(1f))
        Text(
            if (asFarAs != null) "As far as $asFarAs goes" else "XP ${level.earned} / ${level.needed}",
            style = MaterialTheme.typography.labelSmall, color = Sage
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(bottom = 6.dp))
}

/** One dish: its name, what it does, how many are cooked already, and what you have out of what it needs. Dim when you're short, but it still opens. */
@Composable
private fun BookRow(entry: BookEntry, ingredientName: (String) -> String, onOpen: () -> Unit) {
    val canMake = entry.pots > 0
    Entry(onClick = onOpen) {
        Row(modifier = Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f).alpha(if (canMake) 1f else SHORT_ALPHA)) {
                Text(entry.dish.name, style = MaterialTheme.typography.titleSmall)
                Text(entry.effect, style = MaterialTheme.typography.labelMedium, color = Milk)
                InStock(entry.inStock)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    entry.lines.forEach { line ->
                        Text(
                            "${ingredientName(line.id)} ${line.have}/${line.need}",
                            style = MaterialTheme.typography.bodySmall, color = if (line.isEnough) Sage else Danger
                        )
                    }
                }
            }
            if (canMake) Column(modifier = Modifier.padding(start = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${entry.pots}", style = MaterialTheme.typography.titleMedium, color = Milk)
                Text(if (entry.pots == 1) "batch" else "batches", style = MaterialTheme.typography.labelSmall, color = Sage)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Brass)
        }
    }
}

/** How many servings are in the pantry already, for each quality. */
@Composable
private fun InStock(servings: Map<Int, Int>) {
    if (servings.isEmpty()) {
        Text("None in your pantry", style = MaterialTheme.typography.bodySmall, color = Sage)
        return
    }
    FlowRow(modifier = Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("You have", style = MaterialTheme.typography.bodySmall)
        servings.forEach { (grade, count) ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("$count", style = MaterialTheme.typography.labelMedium)
                GradeBadge(grade)
            }
        }
    }
}

/** How much goes in, and how much there is. */
@Composable
internal fun PotLineRow(line: PotLine, name: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Text("${line.need} $name", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text("you have ${line.have}", style = MaterialTheme.typography.bodySmall, color = if (line.isEnough) Sage else Danger)
    }
}

@Composable
private fun Fire(label: String, session: CookingSession?, recipeName: (String) -> String, extra: (String) -> AddIn?, modifier: Modifier = Modifier) {
    val now = rememberNow()
    val left = session?.let { (it.startedAtMs + it.durationMs - now).coerceAtLeast(0L) } ?: 0L
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Ring(
            fraction = if (session == null) 0f else 1f - left.toFloat() / session.durationMs.coerceAtLeast(1L),
            color = Brass, size = 56.dp, stroke = 5.dp
        ) { Text(if (session == null) "Free" else clock(left), style = MaterialTheme.typography.labelMedium) }
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall)
            if (session != null) Text(recipeName(session.recipeId), style = MaterialTheme.typography.labelMedium, maxLines = 3)
            session?.let { extra(it.extras) }?.let { Text("With ${it.name.lowercase()}", style = MaterialTheme.typography.labelSmall, color = Milk) }
        }
    }
}
