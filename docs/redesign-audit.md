# HearthCraft redesign audit

Phase 0 of `docs/redesign.md`. Written 25 December 2026 against commit `3100422`.
Nothing in the game was changed.

---

## Summary

**The redesign fits this codebase.** The fight engine, database, workers and most screens can be adapted. The food data, gathering, inspirations and Houses of Healing rules get replaced.

### Verdicts

Each row in the tables below counts once. Similar files share a row.

| Keep | Change | Replace | Remove | Park |
|---|---|---|---|---|
| 18 | 59 | 15 | 20 | 6 |

### Three things you should know first

1. **The Wolf-Master can't be beaten at his level.** I ran the game's own engine with every split of damage and Vitality food, using the best food you can make before the Tier 2 cooking book. He won every fight, even against a level 22 band. He's the only source of the healing book, so Houses of Healing stays shut until the band is far past his level and has Tier 2 food.
2. **The Market can't be opened.** Its screen exists, but no button or tab leads to it. The redesign says to leave it visible until Phase 5, but it's already hidden.
3. **The game can use up the wrong dish.** Assign a Pristine plate and it takes your worst one from the pantry instead. One dish can also feed all four members.

### The five riskiest changes

| # | Change | Why it's risky |
|---|---|---|
| 1 | Working out a fight in two halves, with a break in the middle (Phase 6) | Today the whole fight is worked out when you press Send. Splitting it touches the engine, saved data, the timer, the replay and the report. It also has to survive the app closing at any point without paying out twice |
| 2 | Replacing all ingredients and recipes (Phase 2) | Old ingredient names are also used in fight rewards, starter items, seeds, healing recipes and the parked Elf and Dwarf recipes. Miss one and something quietly stops working |
| 3 | Percentage food and new stats (Phase 4) | Every fight is tuned for today's numbers. All of them go out of balance until Phase 6 unless we retune at the end of Phase 4 |
| 4 | Dark Hours and the new inspirations (Phase 6) | They could rescue bad plans too often, or decide fights by themselves. Only the simulator can tell us |
| 5 | Replacing seven gathering timers with outings (Phase 5) | It touches six workers, the biggest view model after the Kitchen and Band ones, and a 900-line screen. The player's whole food supply depends on it |

### Size of each phase

| Phase | Size | Note |
|---|---|---|
| 1 Documents | Small | |
| 2 Ingredients and recipes | Large | Also needs temporary bridges, listed under Phase order |
| 3 Simulator | Medium | Moving the engine is small. The GUI is most of the work |
| 4 Food and stats | Medium | Includes a quick retune |
| 5 Gathering | Large | |
| 6 Bree-land's fights | Very large | I'd split it into three parts |
| 7 Houses of Healing | Small to medium | Mostly removal |
| 8 Play | None | |
| 9 Burgling | Medium | |
| 10 Later zones | Large | |

### Questions for you

**Answered 25 December 2026.** My original pick is in bold. Wes changed or commented on three:

- **3:** two different people, not one Mira with two weapons. The melee Fighter uses Might and gets Bullroarer's Five-Iron. Mira stays ranged with Black Arrow.
- **4:** no limit on Dark Hours. My worry about four was wrong: with four people, only three can come before the first inspiration pops, so the chance stays at 78% or less.
- **6:** removing the label is fine. How to show difficulty instead is open.

They didn't comment on the other 12, so those picks are the working plan. They're marked PROPOSED in the design doc.

1. **Can the simulator go before the ingredients?** **Yes.** Players won't notice it, it records today's fights before anything changes, and it lets me check the new dishes in Phase 2.
2. **When should I fix the bugs listed below?** **Fix the wrong-dish, shared-dish, melee and double-payout bugs in a short pass before Phase 2.** The rest are in code we're replacing.
3. **Mira: does the player still choose melee or ranged?** Your stat table has both, but her inspiration is Black Arrow, and Bullroarer's Five-Iron isn't mentioned. **Keep the choice, and use Black Arrow for both.**
4. **How many Dark Hours can one fight have?** At Pristine's 40% each, three give a 78% chance that at least one pops. Four give 87%, which breaks your 80% limit. **At most three per fight.**
5. **What goes in Athelas Poultice?** The redesign doesn't say. Today it needs a kind of honey nothing produces. **2 athelas and 1 honey, like a draught.**
6. **The odds label** (Outmatched to Crushing) runs 75 test fights with your exact food before you commit. You called a fight you've already solved on paper boring. **Remove it in Phase 6, when the screen starts naming the fight type and how to win.**
7. **The Prepare tab** (churning, smoking, curing) has no job once staples stock themselves. **Remove it in Phase 2.**
8. **Two cooking slots and cooking timers** aren't mentioned. **Keep both.**
9. **Light and heavy wounds** rest for 18 or 30 minutes. The redesign only covers grievous ones. **Keep them.**
10. **Stronger healing for one fight after recovery:** listed as existing, but not kept or cut. **Cut it.** It rewards getting badly hurt.
11. **The second band** unlocks at cooking level 10, which clashes with one company. **Hide it along with the choice of people.**
12. **The Excel files and `generate_data.py`** are older than the data. Running the script would overwrite newer recipes. **Remove them in Phase 2.** The encounter workbooks and their two scripts can go with the old sims in Phase 3.
13. **The recipe browser** in `tools/` still works. **Keep it and update it in Phase 2.**
14. **Android backup is switched on.** On a phone with Google backup, that can copy the save to Google's servers. Your rule is no cloud saves. **Turn it off.**
15. **There's no `LICENSE` file,** though the README links to one and says GPL-3.0. **Add the standard text in Phase 1.**

---

## What I ran

| Check | Result |
|---|---|
| `./gradlew build` (JDK 21, unit tests and lint) | Passes. 207 unit tests, 0 failures. Lint: 0 errors, 36 warnings |
| Recipe browser tests (`node --test`) | 27 of 27 pass |
| `tools/sim/run_sim.js` | Runs. Its default settings aren't a real fight, so the result means nothing |
| Data cross-check script | Every recipe and reward names a real ingredient, but some can't be obtained (see Data problems) |
| Today's six fights, run through the app's compiled engine | See below |

The build didn't work as the journal describes. The Java path it gives no longer exists, and the Android SDK location has to be set by hand. Phase 1 should correct that note.

I read the engine, workers, repositories, database code and view models in full. I read most screens in full and skimmed the Kitchen, Gathering, Pantry, Recipe Book, Journal and band-choice screens. I judged the old plans, specs and `legacy/` files by title, status and summary, because all of them are history. I haven't run the app on a phone or emulator.

### Today's fights

Ranged Mira, at each fight's level. "Fine" and "Pristine" mean a +2 dish, or +4 for the last three fights. 400 fights per plan.

| Fight | Level | No food | Everyone on damage, Fine / Pristine | Everyone on Vitality, Fine / Pristine |
|---|---|---|---|---|
| Neekerbreekers | 1 | 7% | 100% / 100% | 73% / 83% |
| Wolves | 3 | 0% | 77% / 95% | 1% / 3% |
| Goblins, no draught | 5 | 0% | 0% / 0% (nearly all stalemates) | 0% / 0% |
| Goblins, potency 65 | 5 | 0% | 100% / 100% | 18% / 29% |
| Wolf-Master | 7 | 0% | 0% / 0% | 0% / 0% |
| Barrow-wight | 8 | 0% | 0% / 0% | 0% / 0% |
| Rhudaur Men | 9 | 0% | 0% / 3% | 0% / 0% |

- **Damage food is always the better plan.** That's the problem the new fight types are meant to solve.
- **The bosses:** I also tried all 16 ways to split damage and Vitality food among the four, with the best Tier 1 food (+3.9), 100 fights each. The Wolf-Master and Barrow-wight won every fight up to levels 22 and 23. Rhudaur Men reached 25% at level 15 and 96% at level 19.
- With the best Tier 2 food (+7.8), the Wolf-Master reached 49% at level 22 and 100% at level 32.
- Bosses unlock by the band's highest Vitality, not its level. In practice Rhudaur Men open at about level 17, when they can be beaten.

---

## Corrections to section 9 of the redesign

Everything in section 9 checks out except these points:

- **Market:** already unreachable, as above. The garden still says to buy seeds there.
- **Red Dawn and the Horn** roll each time the band enters a crisis, not once per fight. While Red Dawn is active, the Horn rolls every second.
- **Hold can't simply build on "survive."** A fight that isn't "kill" ends in a stalemate when time runs out, so holding on never counts as a win. It needs new code.
- **Crafted draughts can be eaten as meals.** They show up in the food picker, count as a full meal, do nothing and get used up.
- **Grace** can happen twice per fight, each time someone reaches five downs.
- **The 3% in the old sims** is in the browser version as well as `run_sim.js`.
- **Old saves:** the database already wipes itself if it can't upgrade. The wishlist says otherwise. That makes Phase 2's save wipe easy.

---

## Bugs in today's code

Found by reading the code. I haven't reproduced them on a device.

**Numbers 1 to 5 were fixed on 25 December 2026.** For number 4, the hive, coop and dairy were left alone. They stop at a small cap, and Phase 2 hides them.

| # | What the player sees | Where | Fixed by |
|---|---|---|---|
| 1 | Sends a Pristine dish, but the worst one of that kind is used up | `BandViewModel.kt:330`, `InventoryRepository.kt:81` | Before Phase 2 |
| 2 | One dish can be given to all four, and all get the boost | `BandViewModel.kt:267` | Before Phase 2 |
| 3 | A melee Mira looks strong on screen but fights with ranged stats, so she's weaker than shown | `BandViewModel.kt:144`, `BandRepository.kt:92` | Before Phase 2 |
| 4 | If the app dies at the wrong moment, a fight or dish could pay out twice. Rewards are given before the session is cleared | `EncounterWorker.kt:71-84`, `CookingWorker.kt:46-71`, and the gathering workers | Before Phase 2 |
| 5 | The job is started before its session is saved. If the app dies between the two, the fight can finish without ever showing as active | `BandViewModel.kt:340` | Before Phase 2 |
| 6 | Emptying your stock of a dish earns the first-cook XP bonus again | `CookingWorker.kt:45` | Phase 2 |
| 7 | A badly wounded member can have no wound type listed, and then any treatment heals them at once. The wound type comes from a second fight, run without food | `EncounterWorker.kt:58-70`, `HohRepository.kt:101` | Phase 7 |
| 8 | Curing one wound type eventually heals all of them | `HohWorker.kt:34` | Phase 7 |
| 9 | Fights unlock by highest Vitality, not band level | `BandViewModel.kt:193` | Phase 6 |
| 10 | Winning or drawing never wounds anyone, even someone downed many times | `EncounterWorker.kt:93-131` | Phase 6. Red Dawn's rule needs this |
| 11 | The Journal promises effects that don't exist, such as Agility dodging | `JournalScreen.kt` | Phase 4 |

### Data problems

- **Recipes nobody can make,** because an ingredient can't be obtained: `lone_lands_venison`, `old_forest_broth`, `roadwise_berry_mix`, `wolf_moss_draught`, `weather_hills_grouse`, `crowberry_warmth_draught`, and 11 of the 20 healing recipes, **including Athelas Poultice.**
- **50 of the 163 ingredients** aren't used by any recipe.
- **Nothing unlocks** Tier 3 or 4 food, Tier 3 or higher draughts, or Tier 2 or higher healing.
- `starter_inventory.json` has items for a band called `kingswake` that doesn't exist.

All of these go away with the new data.

---

## Phase order

**The order nearly works.** I'd make four changes.

**1. Move the simulator ahead of ingredients** (question 1).

**2. Give these jobs a phase.** The redesign describes them but doesn't assign them:

| Job | My pick |
|---|---|
| Borin replaces Hollis, "the company" replaces "Greycloaks," and the choice of people goes away | Phase 2, because saves are wiped then anyway |
| The Bree-land story: the Pony, the night of the Black Riders, Butterbur's request | Phase 6, with the fights |
| Each character's page showing their inspiration | Phase 6 |

**3. Add temporary bridges so the game stays playable:**

| Phase | Problem | Bridge |
|---|---|---|
| 2 | No places to gather from until Phase 5 | Put hog, hedgerow berry, brookcress, heartflame pepper and athelas in today's foraging pool. Grow taters in today's garden and farm |
| 2 | Hive, coop and dairy produce things no recipe uses | Hide them. Staples are always stocked |
| 2 | Food isn't a percentage until Phase 4 | Give each new dish a flat +2, which is 40% of a starting 5 |
| 2 | 19 of the 20 healing recipes lose their ingredients | Keep only Athelas Poultice, and make every fight cause physical wounds only. Otherwise some wounds can't be cured |
| 2 | Fight rewards name old ingredients | Point them at the new ones |
| 2 | Elf and Dwarf recipes need their old ingredients | Move their recipes and ingredients to a parked folder the game doesn't load. The recipes only use their own regions' ingredients. Six of their prepared ingredients are made from barleycorn, river trout, eel or milk, so copies of those four go along too |
| 2 | Warmth does nothing until cold works in Phase 6 | Leave the Warmth pairing out until Phase 6 |
| 2 to 7 | Healing is locked behind a boss who can't be beaten at his level | Keep the 2-hour rest, as you planned |
| 4 | New stats and food put every fight out of balance | Retune enemy health and hits for the Bree-land fights, using the plan grid |
| 6 | Goblins and Rhudaur Men move to levels 11–20, which don't exist yet | Hide them until Phase 10 |

**4. Split Phase 6 into three,** each one playable:

- **6a:** the fight types, real draughts, cold and Warmth, going short-handed, and balancing.
- **6b:** Dark Hours and inspirations.
- **6c:** the break in the middle, and the Barrow-blade.

---

## What depends on the Market and gold

**Nothing the player needs is sold only at the Market,** since nobody can open it.

- **Market:** `MarketScreen`, `MarketViewModel`, the `market` route in `MainScreen`, one line of text in `GatheringScreen`, and `MarketSeedsTest`.
- **Seeds today** come only from the starter set and foraging. Farm-only crops can't be found that way.
- **Gold is shown** on the Pantry, mission cards and the battle report. `EncounterWorker` pays it, `encounters.json` sets the amounts, and `PlayerState` stores it.
- Hiding gold in Phase 5 means changing those three screens and the payout. The saved field stays.

---

## Every item

"Used by" lists what depends on it. For anything marked Remove, it says what would break.

### Fight engine

| Item | Verdict | Why | Phase | Used by |
|---|---|---|---|---|
| `EncounterEngine.kt`: tick loop, damage, hits, healing, streaks | **Change** | Already free of Android code. Moves to a shared module, then gains presence, toughness, dodge, dread and cold | 3, 4, 6 | `BandViewModel`, `EncounterWorker`, `OddsEstimator`, tests |
| `EncounterEngine.kt`: the four inspirations | **Replace** | Four separate triggers become Dark Hours and one shared roll | 6 | Journal text, mission banners, battle report |
| `TickSnapshot.kt` | **Change** | Moves with the engine. Must cover two halves and the Dark Hour | 3, 6 | Fight replay, `EncounterTicks` |
| `OddsEstimator.kt` | **Remove** | Tells you the answer before the fight. Question 6 | 6 | Breaks the odds label in `BandViewModel` and `MissionsScreen`, and `OddsEstimatorTest` |

### Data classes (`data/model`, `data/quality`)

| Item | Verdict | Why | Phase | Used by |
|---|---|---|---|---|
| `Encounter.kt` | **Change** | Needs fight type, ahead or behind, and the win line. The engine uses `Stage`, so it moves too | 3, 6 | Engine, encounter repository |
| `Recipe.kt` | **Change** | Boosts become a list; add lead, staple and hint. Drop tier, rank and grimoire checks | 2, 4 | Kitchen, workers, most food tests |
| `Ingredient.kt` | **Change** | 21 simple entries. Most fields go | 2 | Kitchen, Gathering, Pantry, Market |
| `Band.kt`, `BandMember.kt` | **Change** | One company. Add each person's people and inspiration text | 2, 6 | Band repository, Journal, Band screen |
| `CombatLeveling.kt`, `GrowthCurve.kt` | **Change** | Level cap 30 for now. Captain's Might and Will grow equally | 4 | Band stats, engine inputs |
| `model/Grade.kt` | **Keep** | The five qualities stay | – | Everywhere |
| `QualityUtils.kt` | **Change** | Keep the quality average, with the lead counting double. Replace multipliers with percentages, and the random roll goes with old gathering | 4, 5 | Cooking, gathering workers, tests |
| `quality/CookQuality.kt`, `quality/Grade.kt` | **Remove** | The second quality cap, used for healing. Tomes replace it | 7 | Breaks healing crafts in `HohViewModel`, and `QualityTest` |
| `quality/QualityRoll.kt` | **Remove** | Never used by the app | 4 | Breaks only `QualityTest` |
| `Grimoire.kt` | **Replace** | Becomes the healing tome. Cooking and draught books go | 2, 7 | Rewards, recipe visibility |
| `HarvestItem.kt` | **Remove** | Holds a finished crop from the old timers | 5 | Breaks the growing workers and stockpile test, removed in the same phase |
| `Mission.kt` | **Remove** | Leftover from before the fight engine | 2 | Nothing breaks |

### Database (`data/db`, `di`)

| Item | Verdict | Why | Phase | Used by |
|---|---|---|---|---|
| `HearthCraftDatabase.kt`, `DatabaseModule.kt` | **Change** | New version when tables change. The wipe on failed upgrade already exists | 2, 5, 6, 7 | Everything saved |
| `Migration10To11` and `14To15` to `21To22` (9 files) | **Remove** | You decided old saves can be wiped | 2 | Existing saves are erased on update. `DatabaseModule` must stop listing them |
| `app/schemas/*.json` (20 files) | **Keep** | Room's record of each version. Harmless | – | Build only |
| `PlayerState` and its DAO | **Change** | Add discovered pairings, field book, weather and tomes. Drop gathering level, healing level, second band and two dead hint fields. Keep gold | 2, 5, 7 | Nearly every screen |
| `BandMemberState` and its DAO | **Change** | Drop wound types and recovery buff once healing is cut down. Three "survived" counters are never used | 7 | Band, healing |
| `PreparedFood` and its DAO | **Change** | Drop rank | 4 | Kitchen, missions |
| `InventoryItem` and its DAO | **Keep** | Ingredient, quality and count is still right | – | Kitchen, Pantry |
| `CookingSession` and its DAO | **Keep** | Cooking stays on a timer | – | Kitchen, Home |
| `EncounterSession`, `EncounterTicks`, `CombatReport` and their DAOs | **Change** | Must store the packed item, the break, both halves, Dark Hours and the wound type | 6 | Missions, fight worker |
| `GatheringSession` and its DAO | **Replace** | Becomes one outing to a place | 5 | Gathering, Home |
| `GrowingSlot` and its DAO | **Replace** | Becomes garden beds counted in outings, not minutes | 5 | Gathering, Home |
| `SeedStock` and its DAO | **Park** | Only the parked Market needs it after the garden changes | 5 | Market, old garden |
| `HohCookingSession`, `HohSession` and their DAOs | **Change** | One cure and one wound type needs much less | 7 | Healing |
| `MissionSession` and its DAO | **Remove** | Old mission system. Nothing creates one any more | 2 | Breaks reads in the Home, Band and Missions screens, which must go too |

### Repositories

| Item | Verdict | Why | Phase | Used by |
|---|---|---|---|---|
| `GameDataRepository.kt` | **Change** | Loads the new files and ignores the parked ones | 2, 5 | Everything |
| `BandRepository.kt` | **Change** | Percentage food with caps, melee stats, missing members | 4, 6 | Fights, odds |
| `EncounterRepository.kt`, `CombatRepository.kt` | **Keep** | Thin and correct | – | Missions |
| `InventoryRepository.kt` | **Change** | Use up the exact dish. Staples never run out | 2 | Kitchen, missions |
| `PlayerRepository.kt` | **Change** | New XP curve. Drop gathering and healing XP, and two unused hint functions | 4, 5, 7 | Workers, tests |
| `SessionRepository.kt` | **Change** | Drop old missions. Add outings and the break | 2, 5, 6 | Workers, Home |
| `GrowingRepository.kt` | **Replace** | Built around timers and stockpiles | 5 | Gathering, growing workers |
| `HohRepository.kt` | **Change** | Tome times for one wound type. Drop tiers and XP | 7 | Healing screen |

### Workers

| Item | Verdict | Why | Phase | Used by |
|---|---|---|---|---|
| `EncounterWorker.kt` | **Change** | Two halves, wounds after any result, wound types from the real fight, no double payout | 6 | Missions |
| `CookingWorker.kt` | **Change** | Two servings, discovery, compost. No rank or level-up unlocks | 2, 4, 5 | Kitchen |
| `GatheringWorker.kt` | **Replace** | A random pool becomes a chosen place | 5 | Gathering |
| `GardenWorker.kt`, `FarmWorker.kt` | **Remove** | Crops grow by outings, so they need no timer | 5 | Breaks the old garden and farm, replaced in the same phase |
| `HiveWorker.kt`, `CoopWorker.kt`, `DairyWorker.kt` | **Remove** | The redesign removes them. Staples stock themselves | 5 | Breaks their Gathering cards and Home timers. Hidden from Phase 2 |
| `ProcessWorker.kt` | **Remove** | Its products are no longer ingredients. Question 7 | 2 | Breaks the Prepare tab, and parts of two tests |
| `HohCookingWorker.kt`, `HohWorker.kt` | **Change** | One cure, no XP, new times | 7 | Healing |
| `WoundRecoveryWorker.kt` | **Keep** | Light and heavy wounds still rest. Question 9 | – | Fight worker |
| `MissionWorker.kt` | **Remove** | Only clears jobs left by an old version | 2 | Nothing breaks once saves are wiped |

### Screens and view models

| Item | Verdict | Why | Phase | Used by |
|---|---|---|---|---|
| `MissionsScreen.kt` | **Change** | Fight type line, real draughts, short-handed warning, the break, Dark Hour. At 912 lines it should be split | 2, 6 | – |
| `BandViewModel.kt` | **Change** | Fix the food bugs. Drop second band, free draughts and odds | 2, 6 | Missions, Band, Journal, Healing |
| `KitchenScreen.kt`, `KitchenViewModel.kt` | **Change** | Fill the pot, hints and discovery. Drop tiers, ranks and the Prepare tab | 2, 4 | – |
| `RecipeBookScreen.kt`, `PlayerViewModel.kt` | **Change** | Show known dishes and hints. The view model uses an outdated XP formula | 2 | Kitchen link |
| `GatheringScreen.kt`, `GatheringViewModel.kt` | **Replace** | Places, weather, field book and beds | 5 | Home timers |
| `PantryScreen.kt`, `PantryViewModel.kt` | **Change** | Hide gold, show staples and compost | 2, 5 | – |
| `HouseOfHealingScreen.kt`, `HohViewModel.kt` | **Change** | One cure, open from the start, no levels | 7 | – |
| `JournalScreen.kt`, `JournalViewModel.kt` | **Change** | Fix false stat text. Add inspirations and stories | 4, 6 | Home, Band |
| `BandScreen.kt` | **Change** | One company, no second band | 2 | Home link |
| `BandSelectionScreen.kt`, `BandSelectionViewModel.kt` | **Change** | Drop the choice of people. Keep the Fighter choice (question 3) | 2 | First launch |
| `StartupViewModel.kt` | **Change** | Decides whether to show the band choice | 2 | `MainActivity` |
| `HomeScreen.kt`, `HomeViewModel.kt` | **Change** | Fewer timers. Show weather and the current outing | 2, 5 | – |
| `InventoryViewModel.kt` | **Change** | Drop gold and rank | 4, 5 | Missions |
| `UiModels.kt` | **Change** | Follows the data | 2, 4, 6 | All screens |
| `MarketScreen.kt`, `MarketViewModel.kt` | **Park** | Decided. Already out of reach | – | `market` route |
| `MainScreen.kt` | **Keep** | The four tabs still fit | – | – |
| `FilterSortControls.kt`, `GradeBadge.kt`, `TimeFormat.kt` | **Keep** | Small shared pieces | – | Kitchen, Pantry |
| `ui/theme` (3 files) | **Keep** | Not affected | – | All screens |
| `MainActivity.kt`, `HearthCraftApp.kt` | **Keep** | Start-up and notifications | – | – |

### Game data (`assets/data`)

| Item | Verdict | Why | Phase | Used by |
|---|---|---|---|---|
| `ingredients.json`: Bree-land and Lone-lands entries | **Replace** | Decided. Bree-land's new list comes first | 2 | Recipes, rewards, starter items, foraging |
| `recipes.json`: company food, draughts and healing | **Replace** | 4 dishes and Athelas Poultice, then Warmth in Phase 6 | 2, 6 | Kitchen, healing |
| Elf and Dwarf recipes (21) and their ingredients | **Park** | Move to a folder the game doesn't load | 2 | Nothing once the choice of people is gone |
| `band_members.json`, `bands.json` | **Change** | Borin joins and the company loses its name. Hollis and the other Elves and Dwarves are parked, not deleted | 2 | Band, Journal |
| `encounters.json`: Neekerbreekers, Wolves, Wolf-Master, Barrow-wight | **Change** | New types, rewards and numbers. Cold only on the Wight, no dread | 2, 6 | Missions |
| `encounters.json`: Goblins, Rhudaur Men | **Park** | Levels 11–20, about 50% armor. Return in Phase 10 | 6 | Rhudaur drops the Tier 2 cooking book, which goes in Phase 2 |
| `encounters.json`: the ten Elf and Dwarf fights | **Park** | As above | 2 | – |
| `grimoires.json` | **Replace** | One healing tome for Bree-land | 2, 7 | Recipe visibility, rewards |
| `growth_curves.json` | **Change** | Captain's Might and Will | 4 | Band stats, sims |
| `starter_inventory.json` | **Replace** | Goodman's Stew ingredients and enough athelas for two cures. Drop `kingswake` | 2 | First launch |

### Tests

| Test | Verdict | Why | Phase | Used by |
|---|---|---|---|---|
| `EncounterEngineTest` | **Change** | Most still apply. Captain, Fighter and potency numbers change | 3, 4, 6 | Engine |
| `BalanceHarness` | **Replace** | The plan grid does this better, from the same data | 3 | – |
| `OddsEstimatorTest` | **Remove** | Tests the odds label | 6 | Nothing breaks |
| `CombatLevelingTest` | **Change** | New cap | 4 | – |
| `CookResolutionTest`, `QualityUtilsTest`, `MemberInputStatTest` | **Change** | The lead still counts double. Multipliers and caps change | 4 | – |
| `QualityTest` | **Remove** | Tests the second quality cap and an unused roll | 7 | Nothing breaks. Trim the roll tests in Phase 4 |
| `RecipeRankTest`, `CookingWorkerRankTest`, `PreparedFoodRankTest` | **Remove** | Recipe Rank is removed | 4 | Nothing breaks |
| `RecipeStatTest` | **Change** | Boosts become a list | 2 | – |
| `CookingLevelCurveTest` | **Change** | New cap and curve | 4 | – |
| `RecipeAvailabilityTest`, `GrimoireDataTest`, `CookingWorkerDiscoveryTest` | **Replace** | Tests of tiers and books become tests of pairings | 2 | – |
| `PlayerRepositoryGrimoireTest`, `EncounterWorkerGrimoireTest` | **Change** | Still useful for tomes | 7 | – |
| `RewardEncodingTest`, `MissionsScreenTest`, `PantryFilterSortTest` | **Keep** | Still apply | – | – |
| `WoundResolutionTest` | **Change** | The 2-hour rest goes away | 7 | – |
| `WorkerConstantsTest`, `ProcessStationTest` | **Remove** | Test the Prepare tab, coop and dairy | 2, 5 | Nothing breaks |
| `WorkerGradeTest`, `GrowingRepositoryStockpileTest` | **Remove** | Test old gathering. The stockpile test checks its own copy of the code, not the app's | 5 | Nothing breaks |
| `JournalScreenTest` | **Change** | New names and text | 6 | – |
| `MarketSeedsTest` | **Park** | Goes with the Market | – | – |
| `RecipeFilterSortTest` | **Change** | Drop the tier parts | 2 | – |
| `ExampleUnitTest`, `ExampleInstrumentedTest` | **Remove** | Android Studio samples | 2 | Nothing breaks |

### Tools

| Item | Verdict | Why | Phase | Used by |
|---|---|---|---|---|
| `run_sim.js`, `hearthcraft_fight_sim.html` | **Replace** | Copies of the fight rules that have drifted | 3 | The layout is reused, then both are deleted |
| `food_model.js`, `tier_grade_sweep.js`, `xp_lab.js`, `curve_lab.js`, `goblintown_gate.json`, `xlsx.full.min.js` | **Remove** | They only support the old sims, tiers and food | 3 | Nothing in the app. `xp_lab.js` and the sweep need `food_model.js` |
| `HearthCraft_*.xlsx` (3), `export_encounters.py`, `add_design_notes.py` | **Remove** | The game reads JSON. Question 12 | 3 | Nothing in the app |
| `combat_curve_spec.md` | **Keep** | A record of past findings. Move it to `legacy/` | 3 | – |
| `generate_data.py`, `tools/data/*.xlsx` (2) | **Remove** | Out of date, and running it would overwrite newer data. Question 12 | 2 | Nothing in the app. `tools/README.md` describes it |
| `tools/recipe-browser` (13 files) | **Change** | Useful for checking the new recipes | 2 | Its own tests |
| `tools/README.md` | **Change** | Describe the new sim | 3 | – |

### Build files and app resources

| Item | Verdict | Why | Phase | Used by |
|---|---|---|---|---|
| `settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts`, `libs.versions.toml` | **Change** | Add the shared engine module and simulator | 3 | Build |
| `gradle.properties`, Gradle wrapper, `gradle-daemon-jvm.properties`, `gradlew`, `gradlew.bat`, `proguard-rules.pro` | **Keep** | Fine as they are | – | Build |
| `.gitignore`, `app/.gitignore` | **Change** | `.kotlin/` shows up as an untracked folder | 1 | – |
| `AndroidManifest.xml`, `backup_rules.xml`, `data_extraction_rules.xml` | **Change** | Backup is on. Question 14 | 2 | – |
| Icons, `colors.xml`, `strings.xml`, `themes.xml` | **Keep** | Not affected | – | App |

### Documents

| Item | Verdict | Why | Phase | Used by |
|---|---|---|---|---|
| `CLAUDE.md` | **Change** | New already. Its "Where the truth is" list changes once the design doc is done | 1 | Every session |
| `docs/redesign.md` | **Keep** | The source for Phase 1 | – | – |
| `design/master-design.md` | **Change** | Stats, inspirations, food, ingredients, gathering, healing and campaign are out of date. The level cap, light and heavy wounds, and armor versus Light damage can stay | 1 | – |
| `docs/roadmap.md` | **Replace** | Describes the June plan, with the Ettenmoors and F-Droid | 1 | – |
| `docs/journal.md` | **Change** | Stops on 5 July. The build note is wrong | 1 | – |
| `docs/parked_topics.md` | **Change** | Most topics are now settled or gone | 1 | – |
| `README.md` | **Change** | Mentions three bands, F-Droid, the Ettenmoors, grimoires, "no whimsy, no cozy," and a missing `LICENSE` | 1 | – |
| `future/wishlist.md` | **Change** | Tone, burglar and alchemy notes are settled or replaced | 1 | – |
| `docs/superpowers/plans` (26 files) | **Keep** | History. Mark each superseded. The last roadmap is in `2026-07-04-audit-quick-fixes.md` | 1 | – |
| `docs/superpowers/specs` (18 files) | **Keep** | Same | 1 | – |
| `legacy/` (26 files) | **Keep** | Already marked as history | – | – |
