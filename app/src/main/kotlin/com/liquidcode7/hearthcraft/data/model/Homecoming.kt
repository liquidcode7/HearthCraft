package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

/** Everything waiting to be shown when the player gets home. */
@Serializable
data class Homecoming(
    val items: List<HarvestItem>,
    val news: List<String> = emptyList(),   // places, clippings and yeast found
    val sightIds: List<String> = emptyList(),
    val passingId: String = "",     // what happened on the way
    val hidden: List<HiddenNews> = emptyList()
)

/** What happened at a hidden place, for its own page. */
@Serializable
data class HiddenNews(val placeId: String, val words: List<String>, val found: List<String> = emptyList())

fun homecoming(land: Land, ingredients: List<Ingredient>, day: DayOut, clippingsBefore: Set<String>, yeast: Yeast? = null, addIns: List<AddIn> = emptyList(), leaves: List<Leaf> = emptyList(), recipes: List<Recipe> = emptyList(), soil: List<SoilPart> = emptyList(), coins: Int = 0): Homecoming {
    fun ingredient(id: String) = ingredients.first { it.id == id }
    val places = (land.places.filter { it.id in day.discovered }.map { it.name } + land.hidden.filter { it.id in day.discovered }.map { it.name }).map { "You found a new place: $it." }
    val taught = land.places.filter { it.id in day.discovered }.map { it.teaches }
    val dishes = recipes.filter { it.id in taught }.map { "You can cook something new: ${it.name}." }
    val clippings = (day.travels.clippings - clippingsBefore).map { "You found a clipping: ${ingredient(it).name}." }
    return Homecoming(
        items = day.finds.map { HarvestItem(it.ingredientId, ingredient(it.ingredientId).name, it.quantity, ingredient(it.ingredientId).rarity) },
        news = places + dishes + clippings + listOfNotNull(yeast?.found) + addIns.groupingBy { it.name }.eachCount().map { (name, count) -> "You found something for the spice shelf: ${if (count == 1) name else "$count ${name.lowercase()}"}." } +
            listOfNotNull("You found $coins gold that someone dropped.".takeIf { coins > 0 }) +
            leaves.map { "You found pipe-weed growing wild: ${it.name}. Now you can plant it." } +
            soil.map { "You brought something back for the pipe-weed patch: ${it.name.lowercase()}." },
        sightIds = listOfNotNull(day.sightId)
    )
}

/** Adds what happened at the hidden places. [before] is how things stood when they set out. */
fun Homecoming.withVisits(before: Household, visits: List<HiddenVisit>, ingredients: List<Ingredient>, addIns: List<AddIn>): Homecoming {
    fun nameOf(id: String) = (addIns.find { it.id == id }?.name ?: ingredients.find { it.id == id }?.name ?: id).lowercase()
    val pages = visits.map { visit ->
        val kept = visit.place.keepsake?.takeIf { visit.place.id in visit.home.kept && visit.place.id !in before.kept }
        HiddenNews(
            placeId = visit.place.id, words = visit.words,
            found = visit.addIns.map { (id, count) -> "$count ${nameOf(id)}" } + listOfNotNull(
                visit.clipping?.let { "A clipping of ${nameOf(it)}" },
                if (visit.honey > 0) "${visit.honey} ${nameOf(HONEY)}" else null,
                kept?.name
            )
        )
    }
    val honey = visits.sumOf { it.honey }
    val combs = if (honey == 0) null else ingredients.find { it.id == HONEY }?.let { HarvestItem(it.id, it.name, honey, it.rarity) }
    return copy(items = items + listOfNotNull(combs), hidden = pages)
}

private const val HONEY = "honey"

/** Adds what someone left at the inn for [errand], so bad luck never blocks it. */
fun Homecoming.withGift(errand: Errand?): Homecoming = if (errand == null) this else copy(news = news + errand.broughtWords)
