package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Ingredient(
    val id: String,
    val name: String,
    val kind: String = "",             // meat, herb and so on
    val region: String = "",
    val rarity: String = "c",
    val gatheringMode: String = "forage",
    val cultivatable: Boolean = false,
    val notes: String = ""
)
