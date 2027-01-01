package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.ui.graphics.vector.ImageVector

/** The five buttons along the bottom, in order. */
enum class Section(val route: String, val label: String, val icon: ImageVector) {
    MAP("map", "Gather", Icons.Filled.Map),
    KITCHEN("kitchen", "Kitchen", Icons.Filled.LocalDining),
    HOME("home", "Home", Icons.Filled.Home),
    COMPANY("company", "Company", Icons.Filled.Groups),
    MISSIONS("missions", "Missions", Icons.Filled.Flag)
}

/** Everywhere the player can go: a section, and the tab inside it. The order here is the order of the tabs. */
enum class Place(val section: Section, val label: String) {
    MAP(Section.MAP, "Go out"),
    GARDEN(Section.MAP, "Garden"),
    COOK(Section.KITCHEN, "Cook"),
    PANTRY(Section.KITCHEN, "Pantry"),
    TODAY(Section.HOME, "Today"),
    INN(Section.HOME, "Inn"),
    HOUSE(Section.HOME, "House"),
    QUESTS(Section.HOME, "Quests"),
    PEOPLE(Section.COMPANY, "People"),
    HEALING(Section.COMPANY, "Healing"),
    MISSIONS(Section.MISSIONS, "Fights");

    /** Which tab this is, counting from 0. */
    val tab: Int get() = placesIn(section).indexOf(this)
}

fun placesIn(section: Section): List<Place> = Place.entries.filter { it.section == section }
