# HearthCraft: what to build next

Updated 25 December 2026. For Claude Code. Where this page and `design/master-design.md` disagree, this page wins. Anything it doesn't mention stays as it is. On cooking, food and the Barrow-downs, `cooking-level-and-barrow-downs.md` wins over both (27 December 2026).

**[Wes]** is his idea or something he agreed to. **[Rec]** is Claude's recommendation, for Wes to approve or change. Names and numbers are first guesses.

**The loop:** explore, gather, cook, get better at it, feed them, win, move on.

**The idea behind it all [Rec]:** keep the food simple and let the fights make it interesting. The question before every big fight is who pushes and who holds on.

## Build order

Work on one step at a time. At the end of each, stop so Wes can play it on his phone before the next one starts.

1. **Fights.** Rework the Wolf-Master only, in the simulator first.
2. **Cooking.** Plain recipes, practice, cooking with care.
3. **Finding food.** Explore, gather, garden, camp.
4. **The Lone-lands.** Warmth, the wraith, and the secret of the barrow.

Before starting, list what in the build and in `master-design.md` conflicts with this page, and show Wes the list.

## 1. Fights

- **The first fights each teach one thing [Rec].** Neekerbreekers teach holding on. Wolves teach a mix. The Neekerbreekers were made gentler (Wes, 26 December 2026).
- **Boss fights pull each fighter two ways [Rec].** Both of a fighter's stats must be useful in the same fight, at different moments.
- **The mission screen shows the threat, not the answer [Rec].** Up to three short lines about what the enemy does, in the world's words. Never name a stat or a dish. Keep the fight type and how to win. Wes approves the wording.
- After a loss, the report makes it clear what went wrong.

**The Wolf-Master [Rec]:** the pack's first rush hits everyone hard. After that, he keeps calling more wolves until he falls. Holding gets you through the rush, and pushing ends it before there are too many.

**It works when the simulator shows this**, with Fine food at the fight's level, trying every mix of each fighter's two stats:

- At least two plans win about 70%, and they differ for at least two fighters.
- Each fighter's two stats both show up in a plan that wins about 70%.
- Everyone pushing and everyone holding both win under 25%.
- The other win-rate targets still hold.

If this can't be reached by changing the fight's numbers and timing, stop and tell Wes. Don't add a new system to fix it.

## 2. Cooking

- **A recipe is just a recipe [Wes].** It has its own ingredients, shares very few with other recipes, and raises one stat.
- **You know four from the start [Rec],** one for each stat:

| Recipe (example) | Raises | Needs |
|---|---|---|
| Boar with Apples | Might | Boar, apples, sage |
| Buttered Trout | Agility | Trout, wild leek, rosemary |
| Spiced Mutton Roast | Vitality | Mutton, taters, caraway |
| Mushroom Supper | Will | Mushrooms, barley, thyme |

- **Practice makes quality [Wes].** The more you cook a recipe, the better its odds of Fine, Superb and Pristine. Each recipe has its own practice. **Replaced on 27 December 2026 [Wes]: one cooking level for every dish, and flat food. `cooking-level-and-barrow-downs.md` wins over this page on cooking, food and the Barrow-downs.**
- **Cooking with care [Wes]** takes longer and gives better odds. Quick and careful cooking count as the same amount of practice. [Rec]
- Practice, the kitchen and care add up to one number on the screen. [Rec]
- Ingredients have no quality. Cooking level doesn't limit quality. [Rec]
- **Draughts are gone [Wes].** Hide the Barrow-wight until step 4, because he needs warmth. [Rec]
- Poultices stay as they are. [Rec]

## 3. Finding food

- **Explore [Wes]:** pick a direction and find where things grow. You never come home empty. It finds ingredients, new gathering places and hidden places.
- Big finds are always in the same spot, never a dice roll. The map shows what you've found and whether there's more in each direction. [Rec]
- **Gather [Wes]:** go straight to a place you've found. You always get what you went for, plus a few surprises. Meat is always hunted.
- **Garden [Wes]:** grows a lot of exactly what you want. It takes a clipping, a bed and gold, all paid once. Each harvest empties the bed, and the player plants it again for free. [Wes, 26 December]
- Gathering and exploring have a rare chance of a clipping, and it goes up with the gathering level. Some things can only be gathered. [Wes, 26 December]
- You plan the day on a map of Bree-land: morning, noon and evening. [Wes, 26 December.]

**The camp**

- **You can cook everything anywhere. A better camp makes it better [Wes].**
- Three upgrades: a proper kitchen (better odds), a second fire (two dishes at once) and garden beds. [Rec]
- Spare food goes to the guests at the Pony for gold, and gold pays for the camp. [Rec]

**Beautiful places [Wes]:** once in a while, exploring finds somewhere strikingly beautiful, and it gives the company new strength to go on.

- A small chance on any trip, wherever they go. It's never a place to visit (Wes, 26 December 2026). One pixel picture and one line that Wes writes. No loot, XP or gold.
- +50% inspiration chance in their next fight. [Wes]

## 4. The Lone-lands

The first piece, the road there, is built in HearthCraft Full. `design/lone-lands.md` says what it is and wins over this section where they differ.

- **New zone, new danger, new recipes, new camp [Wes].** What you know comes with you, and what you build stays behind. [Rec]
- **The new recipes are plain too [Wes].** There are four, one for each stat, and they're stronger than the old ones. The Wolf-Master gives you the first, and missions give you the rest. [Rec]

**Cold and warmth**

- **Cold grows the longer a fight goes on [Rec].** It does little in a short fight and a lot in a long one. It is never a flat requirement.
- **A special book teaches warmth [Wes].** It's a sure reward from a Lone-lands mission. [Rec]
- **You learn warmth once, and can add it to any dish you know [Rec].** This is different from Wes's idea of learning a warm version for each stat.
- A warm dish takes one extra ingredient, Heartflame pepper. It keeps its full boost and its practice. [Wes on the full boost, Rec on the rest]
- The pepper is hard to find the first time. After that you can gather it and grow it, so with some effort there's enough for everyone. [Rec]

**The wraith at Weathertop [Rec]**

- Steel does almost nothing to it, and the damage meters show that. Light hurts it. Without the blade, a win is close to impossible.
- With the blade, whoever carries it can wound it.
- It should then be winnable two ways: fast, before the cold sets in, or slowly, with warm food. Use the same simulator checks as the Wolf-Master, plus one: warming all four isn't in every good plan.

**The secret of the barrow**

- After a loss to the wraith, the field book gets a page saying blades that could hurt it lie buried with old kings in the downs west of Bree. No marker and no new mission. [Rec]
- **The player works out to go back and explore west. The Barrow-downs are never on a list until they're found [Wes].** Changed by Wes on 26 December: the Barrow-downs show on the Missions map from the start, closed. The barrow itself is still a secret to find.
- Players can find the barrow early. It's very hard without warmth, but not locked. [Rec]
- Beating the Barrow-wight always gives the blade the first time. The page gets plainer after each loss to the wraith. [Rec]

## Later, not now

Compost (scraps give a bigger harvest), travelers, tracks, camp finds, cold store, burgling, two-stat food, scouting a fight, and recipes for the Trollshaws and Rivendell.

## Dropped

Staples with bonuses, matching ingredients, roast, pie and stew as types, guessing at recipes, places tied to meals, quality on ingredients, and a weaker boost on warm dishes.
