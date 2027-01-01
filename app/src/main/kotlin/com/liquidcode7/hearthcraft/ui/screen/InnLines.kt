package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.AleStep
import com.liquidcode7.hearthcraft.data.model.Fetch
import com.liquidcode7.hearthcraft.data.model.ageOf
import com.liquidcode7.hearthcraft.ui.viewmodel.AleDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.LampDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.SlateDetail

/** One thing at the inn, in a line: what it is, how it's going, and whether there's something to do about it now. */
data class InnLine(val title: String, val under: String, val status: String = "", val isReady: Boolean = false)

private const val READY = "Ready"

fun slateLine(slate: SlateDetail, now: Long): InnLine {
    val supper = slate.on ?: return InnLine("Tonight's supper", "The slate is clean.")
    return if (supper.readyAt <= now) InnLine("Tonight's supper", "They've finished. There's ${supper.gold} gold for you.", READY, isReady = true)
    else InnLine("Tonight's supper", slate.dishName, clock(supper.readyAt - now))
}

fun fetchLine(gone: Fetch?, now: Long): InnLine = when {
    gone == null      -> InnLine("Pipe-weed from Bree", "A hobbit here will walk there for you.")
    gone.backAt > now -> InnLine("Pipe-weed from Bree", "They're on their way.", clock(gone.backAt - now))
    else              -> InnLine("Pipe-weed from Bree", "They're back.", READY, isReady = true)
}

fun lampLine(lamp: LampDetail, now: Long): InnLine {
    val lit = lamp.lit ?: return InnLine("The lamp in the window", "It's out.")
    return if (lit.readyAt > now) InnLine("The lamp in the window", "It's lit, with ${lamp.dishName} beside it.", clock(lit.readyAt - now))
    else InnLine("The lamp in the window", "The night's over.", READY, isReady = true)
}

/** Null until there's a competition. */
fun aleLine(detail: AleDetail, now: Long): InnLine? {
    val isFit = detail.casks.any { detail.ale.ageOf(it, now) != null }
    return when (detail.step) {
        AleStep.NO_COMPETITION -> null
        AleStep.COMPETITION -> InnLine("The ale competition", "The prize is ${detail.ale.prize} gold.", "New", isReady = true)
        AleStep.ENTERED -> InnLine(
            "The ale competition", if (isFit) "You have a cask to enter." else if (detail.casks.isEmpty()) "You have no cask yet." else "Your ale is brewing.",
            if (isFit) READY else "", isFit
        )
        AleStep.SELLS_ALE -> {
            val isWanted = now >= detail.orderFrom
            InnLine(
                "${detail.seller} sells your ale", if (isWanted) "It's waiting for a cask." else "It wants its next cask in ${clock(detail.orderFrom - now)}.",
                if (isWanted && isFit) READY else "", isWanted && isFit
            )
        }
    }
}
