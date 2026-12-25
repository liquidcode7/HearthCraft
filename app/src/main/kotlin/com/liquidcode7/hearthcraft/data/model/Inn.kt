package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

/** Where spare meals go. Each zone will have its own. */
@Serializable
data class Inn(
    val id: String,
    val name: String,
    val region: String,
    val note: String,
    val coins: List<Int>,   // what a plate pays, from Crude to Pristine
    val cookXp: Int         // for each plate served
)
