package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

/** What changed in one version, from changelog.json. The newest comes first. Some of HearthCraft Full's builds had a name instead of a number. */
@Serializable
data class PatchNotes(val version: String, val changes: List<String>) {
    val title: String get() = if (version.first().isDigit()) "Version $version" else version
}
