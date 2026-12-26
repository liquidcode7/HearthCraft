package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

/** One short explanation of how fights work, from fight_guide.json. The Journal shows them. */
@Serializable
data class GuideEntry(val name: String, val text: String)
