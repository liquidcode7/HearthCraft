package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

/** One short explanation, shown behind a "?". The ones about fights come from fight_guide.json. */
@Serializable
data class GuideEntry(val name: String, val text: String)
