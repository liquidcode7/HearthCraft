package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

/** What changed in one version, from changelog.json. The newest comes first. */
@Serializable
data class PatchNotes(val version: String, val changes: List<String>)
