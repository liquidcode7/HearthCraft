package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

/** What the camp's upgrades cost, from camp.json. Garden beds have their prices in garden.json. */
@Serializable
data class Camp(val secondFire: Int, val kitchen: Int)
