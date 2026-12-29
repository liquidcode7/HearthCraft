package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.db.FightDetail

/** Who had which draught in a fight, one line for each kind. */
internal fun draughtReport(detail: FightDetail, nameOf: (String) -> String, draughtName: (String) -> String?): List<String> =
    detail.drunk.entries.groupBy({ it.value }, { nameOf(it.key) }).mapNotNull { (id, who) ->
        draughtName(id)?.let { "${namesTogether(who)} had a ${it.lowercase()}." }
    }
