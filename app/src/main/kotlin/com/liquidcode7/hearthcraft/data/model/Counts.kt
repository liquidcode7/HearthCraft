package com.liquidcode7.hearthcraft.data.model

/** Reads "sage:2,thyme:1", the way the save keeps a count for each of several things. */
fun countsFrom(text: String): Map<String, Int> =
    text.split(",").filter { it.isNotBlank() }.associate { it.substringBefore(':') to it.substringAfter(':').toInt() }

fun Map<String, Int>.asText(): String = entries.joinToString(",") { "${it.key}:${it.value}" }

fun Map<String, Int>.plusOne(id: String): Map<String, Int> = this + (id to (this[id] ?: 0) + 1)
