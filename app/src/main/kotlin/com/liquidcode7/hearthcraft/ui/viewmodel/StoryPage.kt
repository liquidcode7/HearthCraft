package com.liquidcode7.hearthcraft.ui.viewmodel

/** Something to read before going on. [isSeenBefore] is when they've asked to see it again, so nothing comes after it. */
data class StoryPage(
    val id: String, val title: String, val words: String, val picture: String, val isBeforeAFight: Boolean, val isSeenBefore: Boolean = false
)

/** The page they read as they go in to a fight. Null for the ones without a look of their own. */
fun EncounterDetail.page(): StoryPage? =
    if (picture.isEmpty()) null else StoryPage(encounterId, name, story, picture, isBeforeAFight = true)

/** The page that opens the whole trip. It has a picture if the fight does. */
fun EncounterDetail.approachPage(): StoryPage? =
    if (approach.isEmpty()) null else StoryPage("$encounterId:approach", region, approach, if (picture.isEmpty()) "" else "barrow_downs", isBeforeAFight = false)
