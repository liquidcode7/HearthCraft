# HearthCraft Roadmap

**`design/what-to-build-next.md` sets the order now** (Wes, 25 December 2026): fights (built), cooking and finding food (built 26 December 2026), the Lone-lands. The table below is the older plan. It still covers what comes after.

Rewritten 25 December 2026. `design/master-design.md` says what we're building. This says in what order, and where we are.

**Stop after each phase and wait for Wes's OK.** The game has to build and be playable at the end of every one.

## Order

| Order | Phase | Size | Status |
|---|---|---|---|
| 1 | 0. Audit | | Done |
| 2 | 1. Documents | Small | Done, 25 December 2026 |
| 3 | Bug fixes | Small | Done, 25 December 2026. Not yet tried on a phone |
| 4 | 3. Simulator | Medium | Done, 25 December 2026. `tools/sim.sh help` |
| 5 | 2. Ingredients and recipes | Large | Done, 25 December 2026. Not yet tried on a phone |
| 6 | 4. Food and stats | Medium | Done, 25 December 2026 |
| 7 | 5. Gathering | Large | Built, 25 December 2026. Places, weather, the field book, serving at the Pony, the leveling pace and the garden are in. Not yet tried on a phone |
| 8 | 6. Bree-land's fights (6a, 6b, 6c) | Very large | Under way. Shorter fights, live meters, the replay, finds after a win, the three fight types, the Light of the Eldar, going short-handed, cold with the Warmth draught, the mission colors, Dark Hours with the inspirations, and the barrow relics are in |
| 9 | 7. Houses of Healing | Small to medium | |
| 10 | 8. Stop and play | None | |
| 11 | 9. Burgling | Medium | |
| 12 | 10. Later zones | Large | |

The simulator moved ahead of ingredients. It records how today's fights play before anything changes, and it can check the new dishes. The phase numbers stay as they were so they still match `docs/redesign-audit.md`.

## The phases

**Bug fixes.** Numbers 1 to 5 in the audit's bug list: the wrong dish gets used up, one dish can feed everyone, melee Mira fights with ranged stats, a fight or dish can pay out twice, and a fight can finish without showing as active. The rest are in code we're replacing.

**3. Simulator.** The shared engine module, the headless simulator and the plan grid, matching today's fights exactly before any rule changes. Then a basic GUI. Delete the two old simulators and the encounter spreadsheets.

**2. Ingredients and recipes.** New data files for Bree-land only, filling the pot, and recipe discovery. Old saves are wiped, so no migrations. Also in this phase:
- Borin replaces Hollis, "the company" replaces "Greycloaks," and the choice of people and the second band go away.
- The melee Fighter joins as their own person. Done, as a placeholder with stats and no name or background. Wes will write them later.
- The Prepare tab goes, along with `generate_data.py` and its spreadsheets. The recipe browser is updated.
- Android backup is turned off.

**4. Food and stats.** Percentage food with caps, cook levels, Recipe Rank removed, the new stats, and the Captain's presence and healing. Quick retune of the Bree-land fights.

**5. Gathering.** Places, weather, the field book and the garden, for Bree-land only. Serving spare meals at the Pony, and the pace of leveling. The Market stays hidden.

**6. Bree-land's fights,** in three playable parts:
- **6a:** five-minute fights with live meters, the Light of the Eldar, the fight types, real draughts, cold and Warmth, going short-handed, and balancing. The odds label goes, and a color on the mission replaces it.
- **6b:** Dark Hours and inspirations, and each character's page showing theirs.
- **6c:** the break in the middle, and the barrow relics (built).
- The Bree-land story goes in here too: the Pony, the night of the Black Riders, Butterbur's request.

**7. Houses of Healing.** Needs a design from Wes first. See section 10 of the design doc for what they want so far.

**8. Stop and play.** Wes plays Bree-land for about two weeks. Nothing gets designed or built further until they say it's fun.

**9. Burgling.** Only once Bree-land is fun.

**10. Later zones.** The first piece of the Lone-lands is built in HearthCraft Full (`design/lone-lands.md`). Lone-lands (armor, Potency, dread and Hope), then Trollshaws, then Rivendell. The Trollshaws are built, on the branch `trollshaws` (`design/trollshaws.md`). Rivendell is being built on the branch `rivendell` (`design/rivendell.md`): the house, two-stat meals and the forge first, then Wes plays.

## Bridges

Temporary fixes that keep the game playable between phases. Remove each one when its real version arrives.

| Phase | Problem | Bridge |
|---|---|---|
| 2 | No places to gather from until Phase 5 | Put hog, hedgerow berry, brookcress, heartflame pepper and athelas in today's foraging pool. Grow taters in today's garden and farm |
| 2 | Hive, coop and dairy produce things no recipe uses | Removed for good, since the design drops them |
| 2 | Food isn't a percentage until Phase 4 | Give each new dish a flat +2, which is 40% of a starting 5 |
| 2 | 19 of the 20 healing recipes lose their ingredients | Keep only Athelas Poultice, and make every fight cause physical wounds only |
| 2 | Fight rewards name old ingredients | Point them at the new ones |
| 2 | Elf and Dwarf recipes need their old ingredients | Move both to a parked folder the game doesn't load, with copies of barleycorn, river trout, eel and milk |
| 2 | Warmth does nothing until cold works in Phase 6 | Leave the Warmth pairing out until Phase 6 |
| 2 to 7 | Healing is locked behind a boss who can't be beaten at his level | Keep the 2-hour rest |
| 4 | New stats and food put every fight out of balance | Retune enemy health and hits with the plan grid |
| 6 | Goblins and Rhudaur Men move to levels 11–20, which don't exist yet | Hide them until Phase 10 |

## Rules for the whole redesign

- Don't add ingredients, recipes, stats or systems the design doc doesn't list. Ideas go in `future/wishlist.md`.
- Don't push to a public repo or publish anything without asking Wes.
- Don't delete Elf or Dwarf data without asking Wes.
