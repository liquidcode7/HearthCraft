package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

/** What the player is told about an inspiration, from inspirations.json. */
@Serializable
data class InspirationInfo(
    val id: String,
    val role: String,
    val fighterBuild: String? = null,   // the two Fighters do the same thing under different names
    val name: String,
    val text: String
)

/** What someone could do in a Dark Hour. The Keeper has two, and the fight decides which. */
fun inspirationsOf(all: List<InspirationInfo>, role: String, fighterBuild: String): List<InspirationInfo> =
    all.filter { it.role == role.lowercase() && (it.fighterBuild == null || it.fighterBuild == fighterBuild) }

fun inspirationName(all: List<InspirationInfo>, id: String, fighterBuild: String): String =
    all.find { it.id == id && (it.fighterBuild == null || it.fighterBuild == fighterBuild) }?.name ?: id
