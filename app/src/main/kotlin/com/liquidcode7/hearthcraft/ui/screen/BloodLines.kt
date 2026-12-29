package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.db.FightDetail

/** What an enemy that feeds on them got back, and what bad blood did to it. Empty for any other fight. */
internal fun bloodReport(detail: FightDetail): List<String> = listOfNotNull(
    if (detail.bloodTaken < 1f) null else "The enemy healed ${readable(detail.bloodTaken)} from the wounds it gave.",
    if (detail.badBloodDamage < 1f) null else "Bad blood cost the enemy ${readable(detail.badBloodDamage)}."
)
