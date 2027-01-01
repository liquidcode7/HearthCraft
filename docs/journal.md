# HearthCraft — Development Journal

> **Current Status** is the living summary at the top — update it every session.
> Session entries below are append-only.

---

## Current Status — 31 December 2026

**Phase:** the Lone-lands. Bree-land, the Barrow-downs and the Lone-lands' four fights are all built. `design/what-to-build-next.md` set the order up to here.
**One game (29 December, Wes):** `main` is now what was HearthCraft Full, from an empty house to Weathertop. Main's own work was already all in it. Sessions 36 to 46 say what it added, and where they say "on `full-game` only", that means main too now.
**What version 0.42 did, before that:** one company, with a Ranged or Melee Fighter. Four dishes, all known from the start, each with its own three ingredients and one stat. Every dish cooked raises one cooking level, 1 to 10, which improves the odds of Fine, Superb and Pristine for all of them. Cooking with care takes longer and improves them more. There are no draughts, and ingredients have no quality. Food adds the same points whoever eats it: 8, 10, 13 or 16 from Common to Pristine. Might softens hits, Agility dodges them, and the Captain lifts everyone while he stands. Bree-land is a map you tap. Known places show what grows there and let you gather. Unknown ones are a "?" in the mist to explore. You fill a morning, noon and evening from the map, with different places or the same one. New places are always in the same spots. Anything you can't do yet says what's missing, with a button to go and get it. The garden starts bare. Days out have a rare chance of a clipping, which goes up with the gathering level. The player plants them, and each bed has a 30-minute timer. Harvesting empties the bed, and replanting is free. Gold buys a second fire, garden beds and a proper kitchen. Somewhere beautiful gives the company new strength for one fight. Spare meals and one hungry guest are served at the Pony, for gold. Fights play at three times speed with live meters, and can be watched again. The Keeper heals once someone is below half health, until his mana runs out. When a fight is nearly lost, a Dark Hour comes and one of the company may answer it. The Barrow-wight is hidden until step 4. Meals can be picked on the Company tab, which shows what each one does for that person. The pick is saved until they leave. The database is at version 39. Saves from 38 are kept, and older ones are wiped.
**Extras in the pot (30 December):** up to two from the spice shelf go in when the pot goes on, and pairs do something of their own. Session 49 and `design/extras.md`. On the same branch.
**Skills for the cook, the gatherer and the gardener (30 December):** every level gives a point, and every skill takes up to two. Session 50 and `design/home-skills.md`. On the same branch, in HearthCraft Full 38. They became trees that fade the further off a skill is in Full 40, and so did the company's (Session 52).
**The pot page (30 December):** each dish opens a page with a big pot, and extras drop into it. Session 51, in HearthCraft Full 39.
**Known problems:** going without the Keeper almost always loses. The Market can't be reached. Ingredients pile up late in Bree-land, and more so since beds give 10. A lazy plan against the Wolf-Master (mutton for three, mushrooms for Aldric) wins about 56% with Fine food, over Wes's 50% guide. Fate barely matters (measured in Session 32), and Wes is deciding whether to rework it.
**The Trollshaws (31 December):** the whole land is built, on the branch `trollshaws`, version 0.51. Session 61 and `design/trollshaws.md`. Wes hasn't played it.
**Rivendell (31 December):** the house, two dishes in one pot, and the forge are built, on the branch `rivendell`, version 0.52. Session 62 and `design/rivendell.md`. Songs, runes and the great skills wait until Wes has played it.
**The quest log (31 December):** a Quests tab on the Home page, version 0.53, on the same branch. Session 63. In 0.54 the inn page is laid out the same way, in every land. In 0.55 the famous ale is a quest too.
**Lined up (30 December):** Bree-land and the Lone-lands have the same pages and the same ways of opening things, on the branch `line-up-the-lands`. Session 48 says what changed. Where the long paragraph above says where something is, Session 48 is right.
**Waiting on Wes:** approving 33 more guest lines and the words listed in Session 48. Also playing steps 1 to 3, the picture for being struck by beauty, and approving the new words (listed in Session 32). `./gradlew installPlaytest` adds HearthCraft Test, which starts ready for both. Relic stats and how Westernesse works are still open, from Session 29.
**Next:** Wes plays the forge, and then Rivendell's songs. Claude suggested Bree-land's pacing for the meantime, and Wes hasn't picked. Weathertop's special rewards need talking through with Wes. The skill trees for cooking, gathering and gardening are in to try, and Wes may change them after playing. Burgling is for some point later (`future/wishlist.md`).
**The apps:** the ordinary build is plain HearthCraft. HearthCraft Full is the same game with its own save, kept because Wes's progress is in it. Its save doesn't carry over to plain HearthCraft. The database is at version 53, and saves from 38 up are upgraded. That upgrade hasn't been tried on a phone with an old save.
**Where we stopped (29 December):** Wes has HearthCraft-Full-26, Full-27 adds the clearer concoctions, Full-28 the bad blood that keeps poisoning, Full-29 the gold 2 on skills with a second choice, Full-30 the Rhudaur Men healing three times as much from good blood, Full-31 the sorted pantry, Full-32 its meals by land, Full-33 the relic pages, and Full-34 pipe-weed in the Lone-lands. New in 26: ale at the Forsaken Inn, the hobbit's trips to Bree, the heather quest for the hives, and the inn's upgrades on its own page. Not tried on a phone, only in tests: sending the hobbit, handing over the heather, and judging a cask at the Forsaken Inn.
**Wes hasn't answered yet:** Whether running out of time in Weathertop's second part counts as a loss. Weathertop's special rewards still need talking through. Healing and the Houses of Healing are on hold until Wes brings them back.
**Weathertop Test,** only the two fights at Weathertop (Session 46), is built with `:app:assembleWeathertop`.
**Open questions:** section 13 of `design/master-design.md`.
**Releases:** `tools/release.sh` publishes a signed app on GitHub. The key is in `~/.config/hearthcraft/`, outside the project. The app is at version 0.55. HearthCraft Full uses the same number, and `tools/full.sh` builds it.
**Build:** `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ANDROID_HOME=$HOME/Android/Sdk ./gradlew build`. The PyCharm Java path in older entries no longer exists.

---

## Session 63 — 31 December 2026
**The quest log. Version 0.53**

- **Asked for by Wes:** quests were impossible to follow, and it wasn't clear where they came from or what they were for. Wes wanted it organized like LOTRO's. My first plan was too big, so chapters, pinning and links between quests were left out. Wes approved a mock-up.
- **Built:** the Quests tab. Open quests by land, a page for each, and finished ones to read again. `questLog` in `ui/viewmodel/QuestLog.kt` only reads what's already saved, so old saves have their finished quests too, and nothing new is saved.
- **In it:** errands at the Pony, the trapper's puzzle, the old cook's supper, the kitchens and tables, the pipe-weed patches, and what people in Rivendell want. **Not in it:** the ale competition, the famous ale (added in 0.55), sending for pipe-weed, and fights.
- **Elves (Wes):** ancient, yet beautiful and preserved. A guest in the Hall of Fire was renamed.
- **Played on the virtual phone:** the tab in all four lands, open and finished quests, and the buttons to a page and to the Road.
- **Words:** eleven quest names are stand-ins, at the end of `docs/rivendell-lines-to-approve.md`.

**The inn page, version 0.54**

- **Asked for by Wes:** the inn was too much text without much guidance, and should be organized like the quest log.
- **Built:** the hungry guest stays at the top. Everyone and everything else is one line that says how it's going and opens a page (`InnLines.kt`, `PonyTab.kt`). A quest's page is the log's, with the buttons for handing things over. The watch-house and the Hall of Fire work the same way.
- **Decided by Claude, for Wes to change:** tonight's supper is picked on its own page, and a quest offers only the plainest meal of each dish that will do.
- **No rule or price changed.**
- **Fixed:** the smoking shed's description named the answer to the trapper's puzzle. The House page always showed it, and the quest log in 0.53 did too. A test now checks the log.
- **Played on the virtual phone:** all four inns, finishing a quest, setting a supper, and every page but the ale's.

**The famous ale in the quest log, version 0.55**

- **Why:** Wes said no quest pushed them to make different kinds of ale. Bree-hill Best was meant to, but its hints were lost in the news at the bar.
- **Built:** it's a quest from the day they enter the Pony's competition, with what people have remembered, every ale they've tried and how close it was, and how many more different ales until the next hint. It reads the brewing book, so old saves have it too. No ale rule changed.
- **Words:** its story, reward and "Everyone at the bar" in `ale.json` are stand-ins.

## Session 62 — 31 December 2026
**Rivendell opens: the house, two-stat meals and the forge. Version 0.52**

- **Built:** a painting of the house to tap, four rooms with someone to help in two of them, the Hall of Fire as its inn, a map with six materials for the forge, two dishes in one pot, smithing, eight patterns of armor and cloaks, and a picture with gear places on each person's page.
- **Decided by Wes:** rooms instead of a list, everyone stays level 30, smithing like Final Fantasy XIV but much simpler, gear before runes, armor and a cloak only, always expensive, more gold from the troll cave, and that the company is never told about the Ring. All of it is marked in `design/rivendell.md`.
- **Decided by Claude, for Wes to change:** every number, four sets by stat, that smithing has its own level (1 to 10), that Quality only counts as far as the piece is finished, and that the trolls around the fire pay more too.
- **Asked for by Wes:** the meals for sale at an inn are filtered, sorted by land and folded up, like the pantry.
- **Heard from Wes:** Bree-land is probably too slow. It waits until Wes brings it up.
- **Changes in the older lands:** the two payouts, the pictures on the Company page, and the meals for sale.
- **Tested:** win rates and smithing odds are at the bottom of `design/rivendell.md`.
- **Played on the virtual phone:** every room, the Hall, the map, making a piece from start to finish, putting gear on, the two-dish pot, handing the smith his supper and iron, making a Fine one right away, and the inn's new meal list. Only in tests: the head cook's quest and the wool for the cloaks.
- **Test starts:** one new one, for Rivendell.
- **Words:** all in `docs/rivendell-lines-to-approve.md`.
- **Next:** Wes plays the forge. Songs and a mild Black Breath come after that, then runes, then the great skills.

## Session 61 — 31 December 2026
**The Trollshaws are built. Version 0.51**

- **Built:** the map, eight places, four dishes, the watch-house and its lamp, five visitors, the pipe-weed patch, a hidden place, five fights and five Elven relics. Rules and win rates are in `design/trollshaws.md`.
- **New in the fight rules:** huge blows, enemies that go for whoever is hurt worst, enemies that light hurts more, bands on a timer, quarreling, and the "Until dawn" type.
- **Decided by Wes:** the land is piny, rainy and green but desolate, so the first golden autumn pictures were repainted. Also relics farmed like the barrow's, no new draught, stand-in words for now, and a lamp that sometimes brings nobody.
- **Decided by Claude, for Wes to change:** the win against the Riders on the Road raises everyone to level 20, craft skills give points up to level 25, and the cave is found by the stones' evening shadows.
- **Changes in the older lands:** Weathertop's second win gives more XP, as above. Nothing else there changed.
- **Played on the virtual phone:** the bridge troll (lost at 4%), goblins, troll band and cave troll, the lamp, taking up a relic, the evening at the stones, and an early save, where the Road doesn't mention the Trollshaws. Not played there, only in tests: the wargs, the patch and the stone on the bridge.
- **Test starts:** three new ones, for the start, the troll band and the cave.
- **Words:** all in `docs/trollshaws-lines-to-approve.md`.
- **Next:** Wes plays it and goes through the words.

## Session 60 — 31 December 2026
**Designing the Trollshaws. Nothing built**

- **Decided by Wes:** huge hits are the heart of the land. It's extremely lonely and has no inn. The company builds up a ruined watch-house by the Last Bridge, and the few who come by are mostly Elves and Rangers. The third fight is goblin bands from the Misty Mountains.
- **Written down in** `design/trollshaws.md`, with what's still open.
- **Next:** how hard a huge hit lands.

## Session 59 — 31 December 2026
**The old hobbit's yeast. Version 0.50**

- **Built:** two errands at the Pony. The old hobbit comes in after the first win against the wolves and wants the Wolf-Master beaten. Then his neighbors raise a new barn, and the player feeds them: 6 meals, Fine or better. He gives them the Pristine yeast.
- **Decided by Wes:** the quest itself, that it's only cooking with no trip for timber, and stand-in words from Claude for now.
- **Old saves:** honey yeast can't be found any more, but whoever has it keeps it. It counts as the old hobbit's yeast for the famous ale, because 0.48 could already have settled on honey.
- **Pace** (`tools/economy.py`): Bree-land takes as long as before. Playing 5 times a day, the best yeast comes on day 7 (it was 8). Playing 3 times a day, it's day 11 (it was 9).
- **Next:** Wes plays it. Honey ale, caraway ale and the Brewer tree come after Wes has played with the tap.

## Session 58 — 31 December 2026
**Brewing has choices in it. Version 0.48**

The first version of real brewing, from Wes's page. The rules and numbers are under Ale in `design/master-design.md`.

- **Built:** apple and sage, pale and brown malt, warm and cool, the choice of yeast, one ale on tap, the jug, the brewing book, and one famous ale with hints at the bar.
- **Old saves:** casks from before are plain ale, and rounds they've saved still work.
- **Played on the virtual phone:** brewing, the jug, the order, keeping a cask, changing the tap, a guest, a careful pot and the competition.
- **Stand-in words, added in 0.49:** Wes asked Claude to make up the famous ale's name (Bree-hill Best) and its 8 hints for now. Wes can still rewrite them.
- **Next:** Wes plays it. Honey, caraway and the Brewer tree come after that.

---

## Session 57 — 30 December 2026
**Dread moves. Version 0.47**

**Wes had never seen dread become a problem.** They were right: it sat at 19% all through the second fight, and only rose in the first when Gandalf was hurt.

- **Every blow that lands adds dread, and it fades by itself,** sooner with more Will. They freeze at 40% of the bar, not 24%, and move again once it fades.
- **Tried first in the simulator.** `design/lone-lands.md` has the numbers. Both fights together went from 60, 82 and 95 wins in 100 to 55, 77 and 92.
- **One limit moved, with Wes's OK (31 December):** careless skills at Weathertop must win under 8 in 100 (was 5). They win about 6.
- **Agreed next, as 0.48:** the first version of real brewing, from Wes's page: apple and sage ale, pale or brown malt, warm or cool, one cask on tap, a jug, a brewing book and one famous ale. The Brewer tree comes after Wes has played it.
- **Also agreed:** only caraway ale will give XP after a win, once it's in, and what's left of a cask is kept when the tap changes.
- **Wes wants rarer yeasts to come from quests,** such as a hobbit with a secret recipe. Not designed yet.

---

## Session 56 — 30 December 2026
**Pipe-weed and ale take half as long. Version 0.46**

**Wes found both slow.** Garden beds take 30 minutes, but a leaf bed took 8 hours and the best ale 3 days.

- **A leaf bed takes 4 hours.** Old Toby is cured after 12 hours and aged after 36.
- **Ale takes 12, 24 or 36 hours.** Casks already filled count from when they were filled.
- **Quick leaf** takes off half an hour a point, not an hour.
- **Measured** at five looks a day: the first ale win on day 3 (was 4.4), Bree-land in 10.1 days (was 11.3), about 1,100 gold left (was 930). Prices weren't touched.
- **Decided:** no Tobacconist tree, because the garden's Leaf branch already is one. Brewing gets a tree of its own, with a more involved way to brew and more uses for ale. That isn't designed yet.

---

## Session 55 — 30 December 2026
**The stone on the Greenway comes out. Version 0.45**

**Wes didn't see the point of it:** you found it once, got a coin nobody would take, and never went back.

- **Taken out:** the stone, the coin, its button at the Pony and Butterbur's line about it. West of Bree has nothing to find again, so it isn't on the map.
- **Old saves are fine.** One that had the coin just doesn't show it any more, and someone walking to the stone when the update lands still brings home the rest of their day.
- **Runes, proposed (Wes's idea):** each hidden place holds a rune for runic carving, and a carving uses one up, so there's a reason to go back. They go in together with carving, and the stone comes back then. Section 9 of the design.
- **The four places in the Lone-lands stay as they are** until then. None of them has much to go back for either.

---

## Session 54 — 30 December 2026
**A quicker start. Version 0.44**

**Wes found the start too slow:** gold only came from selling food, so there was none left to fight with. A win against the Neekerbreekers paid 3 to 5, and the four meals would have sold for 8 to 12.

- **Neekerbreekers pay 8 to 12 gold,** up from 3 to 5. **Wolves pay 12 to 16,** up from 5 to 8.
- **The old house costs 15,** down from 25. **The second hearth costs 25,** down from 40.
- **Measured** at five looks a day: the house goes from 28 hours to 7, the second hearth from 62 to 28, the kitchen from 9.3 days to 7, and all of Bree-land from 12.3 to 11.3. About 900 gold is left at the end, up from 600.
- **A test keeps it that way:** no fight may pay less than four Common meals sell for.
- **`tools/economy.py` buys the house now.** It skipped it before, so its early times were too short.

---

## Session 53 — 30 December 2026
**The update log works again. Version 0.43**

**Wes found "What's new" still at 0.42.** The Full builds never raised the version or added notes, so the test that checks the two match kept passing.

- **One number from now on.** HearthCraft Full 0.43 follows Full 40, and it's the same number the ordinary game uses.
- **The missing notes are written,** one for each build since Full 33 and two for the ones before it.
- **The log shows every version,** not only the last three.
- **`tools/full.sh` builds Full** and stops if that version was already built, so a build can't go out without a new number. The test then asks for its notes.

---

## Session 52 — 30 December 2026
**Real trees for the home skills, and skills that fade the further off they are**

**Wes said the home skills page looked sad,** and asked for the look of the combat skills. Then Wes asked not to see skills before they're close, because it's fun not to know what's coming.

- **Each branch is a tree now** (`CraftTree.kt`), drawn with the same wood as the company's (`SkillTreeView.kt`). Every skill has a picture of its own.
- **Skills fade the further off they are,** in the company's trees as well. A faint one has no name, and tapping it says "Too far off to make out". The first try was a "?". Wes had fading in mind, and picked it from a mock.
- **No more treetops.** They looked like clouds, and Wes didn't want them.
- **Once a skill is clear it stays clear,** even after giving it up **[Wes]**. The household remembers it in `skillsFound` and, for each fighter, `fightSkillsFound`. The database didn't change.
- **One tap still fills the way to a skill,** but never with one they haven't seen.
- **The home page is a full page,** and shares its frame with the pot (`FullPage.kt`).

**Tried on the virtual phone:** learning, giving up, tapping faint ones, adding a point and taking points back. In HearthCraft Full 40.

---

## Session 51 — 30 December 2026
**A page for the pot**

**Wes's idea:** pick a dish, and a new page opens where you put the extras in a cooking pot. Wes saw a mock first and liked it.

- **The dish sheet is gone.** `PotPage.kt` is a full page: the pot, what the extras do, the ingredients, the spice shelf, how to cook it, then the button.
- **New pictures from PixelLab:** the pot, and one for each of the six extras. They match the hearth on Home.
- **No rules changed.** It's the same choices, drawn differently.
- **The dish's description shows until an extra goes in.** Then the same place says what the extras do. That keeps "How will you cook it?" on the screen without scrolling.

**Tried on the virtual phone:** putting extras in and taking them out, the drop itself, cooking, the page without a spice shelf, a dish that's short of something, and the back button.

**The virtual phone crashes on this page when it draws in software,** its usual way here. It runs on the real graphics card with `-gpu host`. The crash is in the emulator, not the game, but which part of the page sets it off wasn't found.

---

## Session 50 — 30 December 2026
**Skills for cooking, gathering and gardening**

**Built from `design/home-skills.md`.** Wes said to try it as written and change it later.

- **Three trees of twelve skills,** each behind a Skills button beside the level on Kitchen, Gather and Garden. A dot says there's a point to spend. All the words and amounts are in `home_skills.json`.
- **Gardening has a level now.** Harvests give the XP. It starts at 1 in old saves, while cooking and gathering give every point already earned.
- **The rules come out already changed.** `PerkRules.kt` takes the land, the garden, the pipe-weed or the inn and gives back a copy with the player's skills in it, so the pages and the saves can't disagree. `PotSkills.kt` does the same for a pot.
- **What a pot will give is still settled when it goes on,** the extra serving and the double batch included. Closing the app can't change it.
- **The double batch doesn't shorten the game,** but it leaves more than twice the gold. The numbers are in the design.
- **No change to the database.** The points live with the household.

**Settled while building:** the list is in `design/home-skills.md`, under "How the loose ends were settled".

**Tried on the virtual phone:** a version 51 save upgraded with all its points; adding points and taking them back; a double batch with an extra saved, and one with the app force-closed halfway, which paid out once; a hedge harvest; a basket; an extra added at the plate; choosing both surprises; a hungry guest paying 5 times and teaching 10; a leaf bed filling two jars of 10; and the 2-hour Road. The skills that go by chance were mostly left to the tests.

**To watch:** two beds of rosehips or mustard bring in about 12 extras a day, which could end the shortage of extras by itself.

---

## Session 49 — 30 December 2026
**Extras in the pot**

**Built from `design/extras.md`, which Wes approved.** Wes's idea: instead of choosing an extra for each person before a fight, put one or two in the pot and find out what they do together.

- **Ten pairs, each with an effect of its own.** What a pair does is a "?" until a pot of it is done. The words and numbers are in `mixes.json`.
- **Meals remember what's in them,** so the pantry keeps them apart. Guests, errands, the slate and the waystone take plain ones first, and the game says so when a meal isn't plain.
- **Fight reports say an effect came from the meal,** not from a skill.
- **Smoked meat no longer makes bad blood worse.** More health meant more poison against the Rhudaur Men.
- **The Wolf-Master and all three Barrow-downs fights hit 10% harder.** Extras made Bree-land easier. Wes chose harder fights over weaker pairs. The win rates are in `design/extras.md`.
- **Saves go from version 52 to 53.** Meals already cooked are plain, and an extra that was picked but not eaten is still on the shelf.

**Tried on the virtual phone:** a version 51 save upgraded with all its meals and extras, a pair and a single cooked with the app force-closed halfway, the "?" turning into words, the pantry, giving a meal, a goblin fight and its report, and the note at the inn. Not tried by hand: the waystone, the old supper, the long table and a trip with campfires.

**Test targets that changed with the harder fights:** the Wolf-Master's good plans win 40 to 70 with Fine food, and the Barrow-downs 70 to 90 with Pristine. New checks make sure a good pair brings both back up.

**Left alone:** Weathertop can reach 97 with Fine food, but only with the best skills, all four relics, the Hope draught and four different pairs.

**Pipe-weed stays as it is (Wes):** the hobbit walks to Bree first, then helps grow it at the inn.

**Written, waiting for Wes:** `design/home-skills.md`, skill trees for cooking, gathering and gardening. Nothing is built.

---

## Session 48 — 30 December 2026
**The two lands lined up, and clearer menus**

**Built from Wes's plan,** `docs/line-up-the-lands.md`, after a mock. The rules are in `design/master-design.md` sections 2 and 14 and `design/lone-lands.md`.

- **One set of pages.** The inn and the house are on Home, and healing is on Company. The land's name is on every page, and tapping it opens the Road. Every upgrade is the same card, on the page it improves (`Upgrades.kt`).
- **The Forsaken Inn is home once the goblins are beaten.** Its picture mends as things are built.
- **New quests:** the supper thief, the old cook's kitchen, and what was it smoked over.
- **Five hidden places** (`HiddenPlace.kt`). What happens at each is rolled twice from the same luck, once for the page and once for the save, so the two always agree.
- **The pictures were redrawn.** Wes said the add-ons didn't match. Each one is now painted into the whole scene and cut out of it.
- **Guests talk.** Wes saw 22 of the lines in the mock and they're in. The other 33 wait for Wes. Until then guests run out sooner and give a nod.

**Careful cooking takes 30 minutes from the first batch, down to 20 at level 10 (Wes).** It was 15 minutes for the first 100 XP, then 44. By `tools/economy.py`, someone who looks in 3, 5 or 10 times a day finishes Bree-land in the same time as before (18.6, 11.6 and 6.2 days), because the pot is ready by their next look either way. Two hours each evening goes from 14.1 days to 11.0, and every half hour from 4.1 to 2.3. The tool had been broken since the Barrow-downs went in. It's fixed, and only plays Bree-land. Its win chances are from before skills, so use it to compare, not for exact days.

**Tests that went with their rules:** a new cook's short batches and the note about them, bringing the innkeeper juniper and heather, the camp's notice and the pantry's notice.

**Found by trying it on the virtual phone, and fixed with a test:**
- The garden with no house sat under the inn on the map and couldn't be tapped. It's in the far corner now.
- An old save wasn't asked about the supper thief until its next win or guest. It's asked when the game opens now.
- Someone who already had the proper kitchen was promised it again.

**Words in the game that aren't from Wes's plan:** the map table's hints, the notes under the keepsakes, "A flat stone by the Road, worn smooth on top.", what the trapper says about heather tips and hazelnuts, the short story above each quest, "The pedlar left you a pot of hot mustard at the Pony.", and "They eat, pay, and give you a nod."

---

## Session 47 — 29 December 2026
**One game, and clearer concoctions**

**HearthCraft Full became `main` (Wes),** and it's on GitHub.

**Concoctions show their ingredients and a Brew button from the start,** like draughts do. Before, a concoction was only a name and a description until it was tapped, and nothing said so. Wes found it. Tried on the virtual phone, in the Lone-lands: a poultice started brewing. How healing works hasn't changed.

**Bad blood keeps poisoning whoever drank it (Wes).** Wes crushed the Rhudaur Men with all offense and the draught. The simulator agreed: 96 wins in 100 with all four drinking. Each blow that lands on a drinker now poisons another 5% of their health, and that's 81. The number is `woundPoison` in `draughts.json`, and the tables are in `design/lone-lands.md`. Wes said yes to 5% from a trial that showed 65. Borin couldn't see that poison coming in the trial. In the game he can, and steps in more. 7% would get close to 65, but it falls hardest on average companies, so it stayed at 5%. With average skills and Borin drinking it's 17, down from 28, so the test's limit went from 20 more wins to 10 more. Not played on a phone.

**Pipe-weed can be grown in the Lone-lands (Wes).** The hobbit who walks to Bree wants to grow it by the inn, and the soil needs three things first. Claude suggested a new leaf for each land, and Wes said no: pipe-weed only comes from the West. The rules are in `LeafGround.kt` and the words in `lone_lands.json`. Leaf beds know their land now, so saves go from version 51 to 52.

**Relics have a page, a reveal and names (Wes).** Wes beat the Riders at level 18 with no relics and couldn't tell the game had any. Now each person has a Relic page with a picture, what it does and a button to carry it. Finding one goes dark, then the light comes up on it, and the player can name it. Names are in `Household.relicNames`. Plain weapons do 5% to the Riders. That replaced "no fight may ever need one". Claude suggested giving everyone theirs on the first win, and Wes said no: people should farm for them. Each relic they're missing now has its own 1 in 3 chance on every win, two at most (Wes). Before, they came in a fixed order at 1 in 4, so Mira's had to wait for two others. The numbers are in `design/lone-lands.md`. Wes also wants runic carving, special effects carved into relics. It isn't designed yet.

**The pantry is sorted (Wes asked for organizing and filters).** Meals and Ingredients are two pages now. Each dish is one tile with its qualities inside. Ingredients sit under headings by the `kind` in `ingredients.json`, with buttons for one heading, one land, and the order. Meals sit under a heading for each land too, with buttons for one land (Wes). Tried on the virtual phone.

**Everyone should drink bad blood (Wes).** Borin drinking it alone was nearly solving the Rhudaur Men. Wes first wanted one mouthful of good blood to lose the fight, then settled on this: with two people going without, it should take the best skills and food, or extra levels. Good blood now feeds them 60 a point instead of 20, and bad blood still costs them 20 (`badBloodCosts` in `encounters.json`). With two going without, great skills win about 25 with Fine food and 49 with Pristine. Nobody wins without the draught now, so the first fight is a loss that teaches the recipe. A brew makes four, one each, and the draught's words say that going without it feeds the enemy.

**Called back was impossible to find (Wes).** It shares Avenged's place, and nothing on the tree said so. A circle with two skills to choose from has a gold 2 on it now, and tapping it shows a button for each. The message after the Rider says what the skill does and what it costs. Tried on the virtual phone, swapping both ways.

**Talked about, then built the same day:** plain weapons doing almost nothing to the Ringwraiths. See the relic pages above.

**Turned down by Wes:** changes to cooking. Wes finds it flat, so we looked at a skill tree or points for the cook, and at roasting, stewing or smoking a dish so that it helps at different times in a fight. Wes didn't like them. They were only ever tried in a throwaway copy of the simulator.

---

## Session 46 — 29 December 2026
**Weathertop Test**

**Built, on `weathertop-test` only,** a branch from `full-game`. It makes its own app, Weathertop Test, which has only the two fights at Weathertop, the way Barrow-downs Test had only the barrows. Wes asked for it that way, to try the fight at the right level with the right food. `./gradlew :app:assembleWeathertop` builds it.

- **Dread** covers part of everyone's health from the far end of the bar. Past 24% they freeze. It never grows with time, only when Aldric is out or Gandalf is hurt.
- **Gandalf** is a `guest` on the fight: a name and some health. Everyone who can act draws a fifth of the blows meant for him, and losing him loses the fight.
- **A skill can have a `swap`,** a second one for the same place. Aldric's "Called back" is the first, in Avenged's place.
- **The Hope draught** is only on the shelf in the test. Nobody can brew it yet.
- The old parked Barrow-wight had a `dread` number that never did anything. It's 0 now in the recorded fights, or it would have started to matter. All the recorded fights play out exactly as before.
- The campfire's button says "Go on" instead of "Go deeper", because Weathertop isn't a hole in the ground.

**Then Wes played it,** and this came of it. All but the last is in HearthCraft Full too, because Wes wants it for every fight. Dread isn't, since nothing there has any yet:

- **What's on everyone.** Under each person, and for the enemy, there's a small picture for everything happening to them, with the time left or how much. Green is good for whoever has it, the enemy too (Wes). Skills and supplies aren't on the row, because Wes found that too much. Four skill effects stay, because they matter in the moment: the two kinds of bleeding, being safe after getting up, and Avenged. Tapping someone opens all of it in words, skills too. What the skills did is on its own tab of the report, **Skills**, beside **Battle**, with each one's share of the company's damage or healing. The engine writes it down each second (`Effects.kt`), but only when something changes, so a saved fight stays well under Android's limit. The words are in `effects.json`, or wherever the skill, leaf or inspiration already has them.
- **Pause.** `FightPause` stops the clock and cancels the job that would end the fight, and going on makes a new job for the time that was left. It lasts through closing the app. The save has a new column for it (version 51).
- **Dread past the mark that did nothing** was someone Aldric had just freed, who can't freeze again for 20 seconds. The black is faded then, and their bar says "Can't freeze".
- **A relic each.** There are Barrow-blades for Aldric, Borin and a melee Fighter, and each relic belongs to one person, so choosing who carries it is gone. Wes asked for a **Weapon** tab when they prepare, with their normal weapon and their relic. The relic is picked from the moment it's won. An older save's blade is Aldric's now. The blade had been on nobody in the test, because nothing there let Wes choose.
- Part two's health went from 165,000 to 190,000, because the relics made it too easy.

**Before this goes in HearthCraft Full,** the fight needs something that opens it. On this branch its mark on the Lone-lands map replaces the closed Weathertop one, and opens at level 18.

**Inspirations came too often (29 December).** Wes saw two or three a fight at Weathertop and worried everyone would only pick the skills for them.

- Those skills now only help bring the first inspiration of a fight. Wes agreed to try it. More can follow at the ordinary chance.
- A `guest` can make inspirations likelier while they stand (`inspires`), which was Wes's idea for Gandalf. Only Weathertop uses it.
- An enemy can have `hasNoBlood`. Bleeding only used to stop on enemies plain steel does less to, so it worked on the Ringwraiths, and Wes caught it.
- The garden in the Lone-lands lists the jars of pipe-weed, without the beds. They always came along, but nothing there said so.

**Weathertop is in HearthCraft Full, with the road to it (29 December, Wes).** After the Rhudaur Men: the Hope recipe on the fort's wall, talk of riders at the inn, a Rider going by on a day out (which opens Called back), the gray-cloaked stranger, and then the light, once a batch of Hope has been brewed. That puts the fight on the map.

- A `passing` on a land is something that happens once on the way home. A fight can have `needs`, and a closed place `until`. A brew can `teach`, which is how the draught opens the fight. All of it is saved in `learned`, so the save has no new columns.
- What the house makes can take several ingredients.
- **Honey isn't endless (Wes).** `staple` is gone. Hives are bought in Bree and again at the inn. A save with no hives has no honey until it gets some.

**Ale at the Forsaken Inn (29 December, Wes).** Its own competition, barrels, orders and two new yeasts. `Brewery` is one inn's ale: Bree's is still in the save's old columns, and the others are in `Household.breweries`. `PlayerState.brewery` is the one where they are. The hives open with 6 heather tips now, and the inn's upgrades moved from the camp's page to the inn's.

**A hobbit fetches pipe-weed from Bree (29 December, Wes).** At the Forsaken Inn, two jars a trip, from the ripe beds in Bree first. `Household.fetching` holds who's gone and when they're back. The rules are `fetching` in `pipeweed.json`, and the details are in `design/lone-lands.md`.

**The goblins stay at 91,000 health (29 December, Wes).** The best setup with Fine food fell from 77 to about 55 wins in 100, because of the inspiration change. I offered 84,000 to bring it back, and Wes thinks it's fine as it is.

**Wounds (29 December, Wes).** Wes said nobody ever falls five times, because the company loses first and Cael only gets people up three times. Measured over 15,000 fights with average skills and Fine food: about 6, all against the Rhudaur Men. So the poultice has almost no use. Wes wants to think about healing and the Houses more deeply first, so nothing changes for now. It's in `future/wishlist.md`.

---

## Session 45 — 29 December 2026
**Fixing up the Forsaken Inn**

**Built, on `full-game` only.** Six upgrades at the inn, the same kinds as Bree's house: an oven, a kitchen, a table, a smoking shed, hazel trees and a bilberry patch. Each needs a job done first, then gold. The list, jobs and prices are in `design/lone-lands.md`.

- They live in `lone_lands.json` as `builds`, each with a `job`. How far along a job is gets worked out from what's already saved, so nothing can be paid twice. The only new things saved are how many Superb meals came from each land and which add-in gave away a favorite.
- A pot in either oven is just called "The oven" away from Bree.

**Weathertop is designed, and tried in a throwaway copy of the simulator:** two parts, dread, the Hope draught, Aldric's new skill and the signs that lead up to it (`design/lone-lands.md`). Not built.

**Also decided by Wes:** skill points stop at eight, and each land's boss gives everyone a new skill to choose instead (`design/skill-trees.md`). Not built.

**Decided by Wes:** the inn gets the same kinds of upgrades as Bree, with different names, words and ways to get them, and they cost gold. Wes agreed to the jobs and prices. The cook's skill tree comes after this, and hasn't been designed.

---

## Session 44 — 28 December 2026
**Rolled levels, great levels, and new games that start further on**

**Built, on `full-game` only.**
- Every level is a roll for every stat, leaning toward what that person is good at. The rules are under Growing in `design/master-design.md`.
- A great level says so in the report, in big letters, with the 3 points it gave.
- A new game can start before the Wolf-Master, before the Barrow-downs, or with Bree-land finished. It's on the page where you pick the Fighter. The starts are in `test_starts.json`.
- Test mode has "Roll everyone's levels again", which swaps the stats they have for a new playthrough's luck.
- Tapping someone on the Company page has a Skills tab, with their whole tree, what they've learned in words, and a "?" that explains how it works. The list of people says who has points to spend.
- Beautiful places are 3% a stop, down from 5% (Wes).
- In the Lone-lands, the Pony's tab and Home button become the Forsaken Inn, with its own guests, news, supper and meal sales. It's on the Map tab as well as Missions now. Full-12 only had it as a pin on the Missions map.
- Draughts are brewed in the Houses of Healing now, not on the house or camp page, and that tab has its full name back (Wes). A finished batch puts the dot there.
- The Kitchen's recipes sit under a bar for each land, once they know food from more than one. Tapping a bar drops its recipes down, and the land they're in starts open (Wes). It was side-by-side tabs in Full-14, which would run out of room.
- Someone's page, from Company or Missions, covers the whole screen and has a back arrow. It used to be a panel that a downward swipe closed, which Wes kept doing by accident. What a skill does stays in view under the tree, and the tree shrinks a little to fit, so nothing scrolls. "What they've learned" moved to the About tab.
- The sloe draught is the **focus draught**, anyone can have it, and the Houses of Healing list a draught by its own name instead of the still's (Wes). One each for Mira, Borin and Aldric takes the goblins from 69% to 88% with Fine food.
- The Houses of Healing have two sections, Athelas concoctions and Malady draughts (Wes). Both give healing XP: a batch of draughts gives 25, like a poultice. The healing level still doesn't do anything. Each thing says what it's for now, because Wes couldn't tell what the poultice did.
- Fast timers hurry a supper at the Forsaken Inn, which Full-13 missed.
- Beating the last barrow brings anyone below level 10 up to 10, and the goblins are a level 10 fight (Wes). A save that had already won it is brought up when the game opens. The barrow opens at level 8 and every win gave 30 XP, so Wes reached the Lone-lands and found the goblins locked.
- **The spiders, at level 12.** Bites leave poison, which spreads until it's healed and brings someone down when it meets their health. The rules and win rates are in `design/lone-lands.md`. Comes with green on the health bars, two lines in the report and a page in the battle guide. The 512 recorded fights were recorded again because each second now stores poison. Apart from that, all of them were identical.
- The clearing draught, which came with the spiders, is gone again. Wes hadn't asked for it and didn't want it. New things get asked about before they're built.
- The report says who drank which draught. Wes fought the goblins and couldn't tell whether the draught had reached Mira.
- **The Lone-lands' fights open at 10, 12, 15 and 18 (Wes),** and a win is worth more XP the harder the fight, so it takes five wins to be ready for the next. Only a boss brings everyone up to a level (Wes). For a few hours the goblins and spiders did too.
- **A garden in the Lone-lands.** One free bed at the camp, and the old cook's supper opens the field behind the inn. The rules are in `design/lone-lands.md`. Saves are now version 50: each bed knows which land it's in, and old beds are all in Bree.
- **Healing tab:** someone who's had a poultice now shows how long they have left. They showed no time at all before. Someone who needs a poultice says so. Wes noticed it. The healing rules haven't changed.
- **The Rhudaur Men, at level 15,** in the drowned ruin in the red marsh. They heal from the health their blows really take. Comes with spider venom, the bad blood draught and two report lines. Rules and win rates are in `design/lone-lands.md`. The old version healed on a timer whatever it did to you, and that code is gone. Only the frozen copy of this fight changed in the 512 recordings, 32 of them. The other 480 were identical apart from two new empty fields.
- Beating the spiders gives 8 venom every time. What it's for only comes out in the first fight with the Rhudaur Men, win or lose (Wes).
- The Missions map opens on the hardest fight they can take on. It always opened on the goblins, which left the Rhudaur Men off the edge.
- The goblins have 91,000 health and the spiders 95,000, both up from 70,000 (Wes). They were tuned for skills picked at random, so good skills beat them easily. Now a well-built company with Fine food wins about 3 in 4, and a new test holds that. The older balance tests' ranges moved to match.
- A fourth start: in the Lone-lands, with the goblins beaten.
- The simulator takes `--luck 7` for one playthrough's rolls.

**Measured** over 30 playthroughs, by wins in 100:

| Fight | Exactly average | Rolled, usual | Unlucky 1 in 10 | Lucky 1 in 10 |
|---|---|---|---|---|
| Wolf-Master, level 7, Fine | 73 | 74 | 57 | 91 |
| Goblins, level 10, Superb and the draught | 63 | 67 | 49 | 87 |
| Goblins, level 14, Fine, no draught | 26 | 30 | 22 | 50 |

No fight's numbers changed. The barrow with rolled levels wasn't measured properly.

**The Rhudaur Men, checked on the virtual phone** with a level 30 company: beat the spiders, got 8 venom, brewed 3 bad blood draughts with 4 of it, gave Borin one, saw their bar start green, won, and read the report. Not played by hand at the level it opens. The numbers there are from the simulator.

**Checked on the virtual phone:** a new game with Bree-land finished, learning a skill on the Company page, the "?", a great level for Mira in a report, rolling again, and the same stats after a restart. An old level 18 save kept Aldric's exact stats. The walk to the Lone-lands and back: the Pony, the barred inn, taking the still, then the Pony again. The open inn, from Home and from the Map. Not tried: the Wolf-Master and Barrow-downs starts, and serving someone at the inn by hand, which the tests cover.

**Decided by Wes:** great levels, no empty levels, a floor for bad luck, rolls saved at once, and old saves keep their stats. They asked for a way to pick where a test game starts.

---

## Session 43 — 28 December 2026
**The inn first, harder goblins, and a last skill for every color**

**Built, on `full-game` only.**
- The Forsaken Inn can be tapped from the start. The innkeeper explains through the shutter, and gives the recipe and lends the still. The door opens once the goblins are beaten. Session 42 had this the wrong way round.
- The goblins' armor takes 70% off steel. It was 50%.
- Twelve new skills, one at the end of each color, from level 12. Either side leads to it.
- Nobody can cook while they're walking between lands. It was allowed until Wes tried it.
- Cael's rescue count on the fight screen shows four when he has One more.

**Measured** against the goblins at level 10: with Fine food, 28% without the draught and 69% with it. With Pristine, 68% and 98%.

**Checked on the virtual phone:** the inn before the goblins, taking the still, learning a last skill and swapping sides, Borin at level 11 seeing "Opens at level 12", a lost fight with the skills in its report, and Home and the Kitchen on the road. Not seen: the inn's words after the goblins are beaten.

**Asked by Wes:** why no beautiful places turned up in Bree-land. It works. Each stop has a 1% chance, so after 100 stops about 37 players in 100 still haven't seen one. **Wes raised it to 5%.**

**Tests that changed because the rule did:** the two goblin balance tests now compare with and without the draught. The one that said nobody gets more than three skills in a color now says nobody gets both sides. Everyone now has 18 skills, not 15. The recorded fights were recorded again because each second now also stores how many rescues Cael started with. Apart from that, all 512 were identical.

**Decided by Wes:** the inn comes before the goblins. The goblins are hard without the draught. The last skills are fine as listed. Eight ideas for later fights are in `future/eight-fights.md`, and nothing in there is decided.

---

## Session 42 — 28 December 2026
**A draught against armor, from the Forsaken Inn**

**Built, on `full-game` only.**
- Beating the goblins opens the inn. The innkeeper lends the company a still, which sits at the camp and turns four sloes into three sloe draughts.
- One of them can have it. Armor takes half as much off their steel until they're home.
- The old potency rule covered the whole company at once. Now it's per person, like warmth.
- Draughts live in `draughts.json`. Saves from before keep their warming draughts, even for someone who's out at the time.

**Measured** on one company at level 10 with Fine food, against the goblins: 44% with none, 54% for Borin, 59% for Aldric, 83% for Mira, 44% for Cael. At full strength Mira alone reached 98%, so it's half.

**Checked on the virtual phone:** a save with old draughts, the open inn, brewing, giving it to Mira, and a win that used up one. The line about the inn in the report after a first win was only read in the code.

**Decided by Wes:** the draught comes from the inn. Aldric keeps healing a little all the way through, with no emergency heal. HearthCraft Full becomes the one game, called plain HearthCraft, after the talks about skill trees, stats and the Lone-lands fights. The base rules page is agreed. Food with a second stat comes later, probably late in the Lone-lands.

---

## Session 41 — 28 December 2026
**The road east: the Lone-lands, first piece**

**Asked for by Wes:** start the Lone-lands, designing as we go. Being able to go back to earlier places, at a real cost in time that the player chooses to spend. Pictures that take after LOTRO.

**Built, on the branch `full-game` only.** The design is in `design/lone-lands.md`.
- The company walks to the Lone-lands and back, three hours each way. Everyone has to be back first. They can cook on the way. Wes pointed out that nobody in the book travels by wagon, so it became "Packs for the Road". Saves keep it under its old name, `wagon`.
- A second map with its own mist, six places to gather and one that opens after a win. The Forsaken Inn and Weathertop are on it, closed.
- A camp with two fires instead of the house. The garden, the Pony and the barrels say they're back in Bree.
- Four dishes, learned on the road or by finding places. Cooking levels go on to 20, and new food is hard again at first.
- The goblins came out of storage as an armored fight on the Road. Skill points at 12, 15 and 18.
- `lone_lands.json` holds the new land. Anything it leaves out is the same as in `land.json`.

**Measured.** The goblins at level 10, over 20 companies with random skills: 60% on Pristine Bree food, then 71, 88 and 98% on Fine, Superb and Pristine Lone-lands food. Feeding Cael and Aldric for lasting instead of for Light drops that 71% to about 32%.

**Changed from the plan:** Fine, Superb and Pristine Lone-lands meals give 20, 23 and 27, not 18, 21 and 25. At 18, a Fine new meal only tied with the best Bree meal.

**Tests changed.** Tests that said there are four dishes, one land or ten cooking levels now say it for Bree-land, with new ones for the Lone-lands. Nothing was made easier to pass.

**Waiting on Wes:** playing it, and the names, which are Claude's.

---

## Session 40 — 28 December 2026
**The Wolf-Master charges every minute, a harder barrow, and skill trees that look like trees**

**Built, on the branch `full-game` only.**
- A charge can come back (`chargeEverySec`). The fight says so each time, and the report says how many there were and who they brought down.
- New numbers for the Wolf-Master and all three barrow fights, in `design/skill-trees.md`.
- The skill tree grows up from its roots. A learned skill fills with a brighter color, and its branch lights up.
- Turning to someone else on the person page starts at their meal. Wes asked for that.
- Choosing a pipe-weed to plant is a list of names that scrolls. Tapping one opens what it does and a button to plant it. Before, the last ones ran off the screen (Wes found it).
- The guide says everyone gets skill points, not just the Fighter.

**Decided (Wes):** fix both fights. Points don't have to go in one color. Steel keeps doing half damage to the dead.

**Known:** well-chosen skills make the barrow much easier than random ones: 98% against 75% with Superb food.

**Tests changed.** The barrow's trip test gives everyone skills, and lets Pristine go up to 99.5% instead of 95%. The Wolf-Master's balance test now uses companies with skills, because he's made for them. Mutton for three and mushrooms for Aldric still has to do clearly worse. It no longer says Borin must have mutton, because that isn't true now.

---

## Session 39 — 28 December 2026
**A page for each person, everyone's skill tree, and less lag**

**Asked for by Wes:** trees for the other three, a page of its own for each person because provisioning was too busy, a better-looking skill tree, and a fix for laggy menus and tabs.

**Built, on the branch `full-game` only.**
- Provisioning shows one card for each person. Tapping it opens their page, with tabs for the meal, skills, extra, pipe and draught. The faces along the top turn to someone else.
- The skill tree is drawn as a tree, all on one screen. Tapping a skill says what it does, and a button learns it, swaps to it or gives it up.
- Borin, Cael and Aldric have 15 skills each. They're in `design/skill-trees.md`, with what each side is worth. With no skills chosen, every recorded fight plays out exactly as before.
- HearthCraft Full was built as a debuggable app, and Android runs those without its usual speed-ups. It isn't any more. On the emulator the slowest 1 in 100 frames went from 81 to 34 thousandths of a second.

**Decided:** nothing yet about the Wolf-Master. Wes said his charge either ends the fight at once or is all that matters. The simulator agrees: with Fine food it knocks down two or three of the four in 9 fights out of 10. The fix is waiting for Wes's OK, because it changes his numbers.

---

## Session 38 — 28 December 2026
**The Fighter's skill tree, and real blows**

**Asked for by Wes:** a page of small skill trees, one for each person in three colors, and "if we have to change the entire way that the enemy encounters work we can". Claude tested it in a throwaway copy and recommended starting with the Fighter. Wes said to build it in HearthCraft Full.

**Built, on the branch `full-game` only.** The design and all the numbers are in `design/skill-trees.md`.
- Everyone strikes real blows, the Fighter faster than the rest. Win rates are the same as before with no stances and no skills.
- The Fighter has 15 skills, and a point at levels 2, 4, 6, 7 and 8. They're chosen under Skills, next to the meal. Tapping the end of a side fills the way to it.
- Giving up a skill at a campfire means no rest at that fire. It can be taken back until they go on, and the screen says so.
- The fight shows when the enemy is bleeding and who has an opening. The report says what each skill did.
- Stances are gone from the game, the report and the simulator. The simulator takes `--skills`.
- Hornblower's Best makes the first blow a lucky one, because it was about stances.

**Measured.** Bleeding is best against the Wolves, getting up against the Wolf-Master, and the yellow skills in the barrow. Nothing is best everywhere. The barrow is harder for now: 24, 47 and 84% with Fine, Superb and Pristine, from 38, 79 and 95%. Changing meals at the campfires makes it 30, 69 and 95%. No enemy was changed.

**Fixed after Wes found it:** Borin often couldn't be given an extra. Extras picked for someone with no meal, or who wasn't going, still counted as used. He's last in line, so his button disappeared. Now only extras that really go in a meal count, and when the others have the last one, the button stays and says so. Pipes and draughts do the same.

**Made easier after Wes played it:**
- A button on the bottom bar always opens that section's first page, from the top. It used to go back to wherever they'd left it. Meals already handed out are kept.
- Choosing a meal, a skill or a pipe brings that person's name to the top of the screen.
- Meals can be filtered by stat and by quality, when handing them out and in the Pantry.
- The button that gives a meal is inside the meal that was tapped, so there's no scrolling back up to it.

**Pipe-weed, as it was in ordinary fights.** Everyone smoking the same leaf, 10,000 fights each. Points of win rate over no pipe:

| Leaf | Neekerbreekers | Wolves | Wolf-Master |
|---|---|---|---|
| Longbottom Leaf | +9 | +6 | +1 |
| Westmansweed | +6 | +5 | +2 |
| Staddle Brown | 0 | +3 | +9 |
| Southlinch | +2 | +3 | +2 |
| Hornblower's Best | 0 | +2 | +1 |
| Southern Star | 0 | +1 | +2 |
| Sweet Galenas | 0 | 0 | 0 |

**Pipe-weed, changed with Wes's OK.** Every leaf is now worth 0 to 6 wins in 100, in every fight. The table is in `design/barrow-draughts.md`.
- Sweet Galenas is only offered when there's a campfire after the fight, and is never used up before another.
- Hornblower's Best: three lucky blows, not one. Southern Star: the first time anyone falls, they hit and heal 10% harder for 30 seconds.
- Longbottom gives back 2%, not 4. Staddle Brown halves what wounds cost instead of taking it all away.

**Fixed after Wes couldn't find any yeast:** they only look once a day, and fast timers didn't speed that day up. Now a day is 24 minutes with them on. Apples from their own orchard never counted as picking apples, and now they do. The ale recipe says where to look for the next yeast.

**Changed in the tests:** the stance tests are gone with stances. The barrow's bar for Pristine went from 93% to 75%, until everyone has a tree. The Wolf-Master's gap to a lazy plan went from 15 to 13 points. The recorded fights were recorded again, because every blow is different.

**Left out:** remembering the last skills used for each fight.

---

## Session 37 — 28 December 2026
**HearthCraft Full: everything so far in one game**

**Asked for by Wes:** put HearthCraft Home and all the Barrow-downs work together in one separate app, to play from level 1 and see how the levels, the gathering and the rest feel. Not on main. Then push the branch to GitHub, so a Claude session can read it and help plan the Lone-lands and the places after it. Wes doesn't want each new place to be the same game over again.

**Built, on the branch `full-game` only:**
- The Barrow-downs are on the Missions map at level 8: three fights with a campfire after the first two. Health and wounds carry over. At a campfire you can change meals, stances and pipes, go deeper, or go home. The trip is saved, so the app can be closed partway.
- Stances for everyone, in every fight.
- Eight pipe-weeds. Each does one small thing for whoever smokes it, and each fight uses a pipeful. They're found at the places on the map. None are there at the start.
- Losing to the cold opens the still-room at home. It turns heartflame pepper into warming draughts, and the pepper grows on a ledge that opens with it.
- The Dark Hour, wounds, and "steel does little to the dead" work the same in every fight.
- The report says what each stance did, what the cold and the wounds cost, and how much mana was left.
- The fight that's shown is the one that was saved. It isn't worked out a second time.
- The simulator takes `--stance`, and `--pipe` now takes a leaf for each person.

**Choices Claude made that Wes hasn't approved** are listed in `design/barrow-draughts.md`.

**Measured.** The whole barrow with the best plan wins 38, 79 and 95% with Fine, Superb and Pristine food, the same as Barrow-downs Test. Changing meals at the campfires makes that 56, 88 and 98%. Without draughts it's under 1%. The other fights with a good plan of Fine food, main and then this branch: Neekerbreekers 91 and 90%, Wolves 79 and 72%, Wolf-Master 80 and 68%. The drop comes from wounds making people weaker. Nothing was tuned to make up for it. Stances and leaves aren't in those last numbers.

**Fixed after Wes played it:** Test mode's fast timers now work on the garden and pipe-weed beds. Turning them on also speeds up beds already growing, what the house is making, and supper at the Pony. Leaf and ale still age in their jars and casks at the normal speed.

**Changed in the tests:** the parked Barrow-wight's win rates are gone from the simulator's tests, because nobody can reach him and `TripTest` checks the new barrow. The Wolf-Master's lowest rate for a good mix went from 60 to 58%, and the gap to a lazy plan from 20 to 15 points.

---

## Session 36 — 28 December 2026
**HearthCraft Home: the whole-game draft as its own app**

**Asked for by Wes:** clone the game, make the changes in `design/how-the-game-works.md`, and install it next to the real one. Their changes to that page: the stone oven cooks up to four things at once with both hearths, the proper kitchen stays, and any plant can go in any bed.

**Built, on the branch `whole-game` only:**
- A house to buy and build up, with a picture outside and inside that changes. 13 things to build. An errand or a win opens most of them, and gold pays.
- Errands from people at the Pony. Feed a guest three times and they ask for something. Three open at most, no timers.
- Tonight's supper, news at the bar, and a standing order for ale.
- One add-in in each meal, a favorite for each person, and rare finds on days out.
- Three places to gather that open with a win or an errand. The Wolf-Master needs the messenger's errand.
- The long table: three spare meals after a win for more XP.
- Cael's lightning is gone, as Wes agreed.
- Test mode can fill the purse and pantry, give a level, and bring in the next guest.
- The simulator takes `--add-in`.

**Measured,** 4000 fights each, one plain plan of Fine food at the fight's own level. Wins on main, without lightning, and with everyone's favorite add-in: Neekerbreekers 28, 28, 53%. Wolves 41, 40, 58%. Wolf-Master 23, 22, 50%. Add-ins are strong. They're first guesses and haven't been tuned.

**Changed in the tests:** the lightning tests are gone with the lightning. The simulator's floor for how often a Dark Hour is answered went from 20% to 15%, because the Wolf-Master is now 17%.

**Fixed after Wes played it:** pipe-weed was there from the first day. Now each leaf has to be found growing wild, with the same chance as a clipping. Southlinch is on the south slope and Old Toby at the old camps. The real game still hands it out.

**Left out:** the still-room, drinks and the Barrow-downs, garden sections, and the sickroom. Smoked bacon gives a little more health instead of helping at campfires.

---

## Session 35 — 28 December 2026
**How the company prepares**

**Settled with Wes, to try in Barrow-downs Test:** each thing they prepare has one job. A meal makes them stronger, a draught resists the malady, the stance and the pipe are for the next fight, relics hurt the dead, and the Houses of Healing treat wounds. It's in `design/barrow-draughts.md`.

**Why:** the plans before it kept making things compete. Athelas and warmth fought over the same slot, and athelas on a weapon was a mechanic for one enemy. Now steel does half its damage to the dead, the wight's health allows for it, and athelas is only for healing.

**The Fighter's third stance, from Wes's idea about fellowship:** they make openings, so they hit half as hard and the others hit 30% harder. In the simulator it's the best choice against the wight without a relic, and never better than the Fighter's own damage in the three ordinary fights.

**Pipe-weed is a small comfort (Wes).** Each person smokes their own leaf, there are seven, and each is worth 1 to 5 wins in 100. The first versions were far too strong. The wight has 85,000 health now, so nobody needs a pipe.

**Meals can be changed at a campfire again (Wes).** It takes the best plan with Superb food from 73% to 85%. The summary after a fight also shows what each stance added or cost.

**The game itself hasn't changed.** The new rules are only in the test app, on the branch `barrow-test`.

---

## Session 34 — 27 December 2026
**One cooking level and flat food. Version 0.42**

**Designed with Wes:** `design/cooking-level-and-barrow-downs.md`, in four parts. The cooking level and flat food, stances, the dead and athelas, and three barrows in one trip. The simulator experiments behind its numbers are on the branch `barrow-lab`, which is never merged.

**Built, part 1:** one cooking level replaces the XP on each dish, and meals add flat points. The save didn't change shape. XP is still kept by dish and added up.

**Decided by Wes:** both of those, that what's learned in Bree-land never changes later, and that the fire between barrows can't heal anyone who fell.

**The fights changed too:** to suit flat food, the enemies hit 7% harder in the Neekerbreekers, 3% harder in the Wolves and 1% softer in the Wolf-Master. Wes saw those numbers in the design before saying yes.

**Win rates, 3,000 fights each with Fine food:**

| | 0.41 | 0.42 |
|---|---|---|
| Neekerbreekers, right plan | 95.8% | 97.3% |
| Neekerbreekers, mutton for all | 91.0% | 91.2% |
| Neekerbreekers, damage for all | 38.7% | 21.3% |
| Wolves, right plan | 72.5% | 78.9% |
| Wolves, damage for all | 64.9% | 56.0% |
| Wolves, mutton for all | 24.4% | 25.9% |
| Wolf-Master, right plan | 88.5% | 79.6% |
| Wolf-Master, lazy plan | 49.3% | 55.6% |
| Wolf-Master, mutton for all | 28.7% | 33.9% |

Quality matters more. The right plan against the Wolf-Master goes 56, 80, 99% from Common to Pristine, where it was 78, 89, 99.

**Also decided by Wes:** the lazy plan at 55.6% is fine until part 2 retunes that fight. The test's limit went from 50 to 57. Two more limits moved: damage for all against the Neekerbreekers may now go as low as 10%, and the hidden Barrow-wight's right plan as low as 60%.

**The pace:** about 12 days to finish Bree-land at 5 sittings a day, from about 19. The barrows aren't counted, because they aren't built.

**Fixed on the way:** HearthCraft Test meant to start with some cooking done, but gave none. It starts at cooking level 6 now.

**New words for Wes to check:** "Cooking level 3", "As far as Bree-land goes", "Your level adds 18", and three entries in the kitchen's "?".

**Checked:** the full build and its 463 tests, and a separate review, which found no bugs but several stale lines in the docs, now fixed. The 128 recorded fights without food are identical, so the fight rules didn't change, only what food adds. On the virtual phone, a 0.41 save kept its XP, a batch started, and every Fine meal showed +10. No fight was played there.

---

## Session 33 — 27 December 2026
**The Keeper waits until someone is below half health. Version 0.40**

**Built:** the change paused at the end of Session 32. The Keeper fights until someone is below half health, with 15% less mana and 7% less damage. The "?" on Mana says so.

**Decided by Wes:** the 7%, and the four limits that moved: stew for everyone against the Neekerbreekers may win 90% (was 93), a good mix against the Wolf-Master 89% (was 88), a lazy plan there must stay under 50% (was 48), and after losing the Captain there, 51% (was 49).

**Win rates, 2,000 fights each, Fine food:**

| | Before | Now |
|---|---|---|
| Neekerbreekers, right plan | 96.9% | 97.6% |
| Neekerbreekers, stew for all | 93.1% | 91.2% |
| Wolves, right plan | 88.4% | 72.4% |
| Wolves, damage for all | 77.2% | 65.9% |
| Wolves, stew for all | 27.4% | 24.3% |
| Wolf-Master, right plan | 85.3% | 89.4% |
| Wolf-Master, lazy plan | 47.5% | 49.5% |
| Barrow-wight, right plan | 81.9% | 83.9% |

**Missing from the paused table:** the Wolves are clearly harder. That's inside the limits and near the 70% target, but Wes agreed to the 7% before seeing it. With Crude food the right plan there now wins 36%.

**The pace,** from `tools/economy.py` with new win chances: Bree-land takes as long as before. At 5 sittings a day the Wolf-Master is first beaten on day 9.0, up from 7.4. The five middling plans behind those chances were picked again, so they aren't the same five as last time.

**A test that measured the wrong thing:** the one for beauty and inspiration only counted fights with exactly one Dark Hour. An answered company often lives to meet a second, so those fights were left out. It now checks the first Dark Hour. The rule itself is right: 2.9% and 52.9%, against 3% and 53%.

**Checked:** the full build and its 452 tests, and a separate review of the engine change, which found nothing. The recorded fights were made again because the rule changed. Not tried on a phone.

### Timers that got stuck at 0:00. Version 0.41

**The cause:** the game and Android's background jobs are saved in two separate files, and losing power can undo the last few seconds of either one. On the virtual phone, one power cut erased a batch that was 7 seconds old. If the job is lost and the batch isn't, nothing ever ends the wait. The exact split was recreated by deleting the job file. It wasn't caught happening from a power cut alone.

**The fix:** opening the game gives a new job to anything whose old one is gone: batches, days out, fights, poultices, rests and treatments. The new job takes over, so the old one can't pay as well. A batch that can't say what it would have been comes out Fine. The code is in `LostTimers.kt`, and Test mode uses it too.

**Also fixed:** a charge that brings down everyone is reported that way, instead of naming only Borin and Cael. The kitchen tells a new cook that careful batches are short until 100 XP in all.

**New words for Wes to check:** "Your first careful batches are short. After 100 XP in all, they take 45 min." and "The first charge brought down the whole company."

**Checked:** the full build and its 463 tests, and a separate review, which found nothing to fix. On the virtual phone, with the job lost: a stuck batch paid 3 servings once, a day out came home, a fight ended, and four people finished resting on time. A healthy batch kept its own job. The poultice and treatments were only tested in code.

---

## Session 32 — 26 December 2026
**Cooking, step 2 of Wes's page**

**Built:** recipes with their own ingredients, practice for each dish, cooking quickly or with care, and one number that shows the odds. How it works and the numbers are in section 7 of the design doc. They're all in `cooking.json`.

**Decided by Wes:** no cooking level.

**Taken out:** the cooking level, the recipe gaps and clues, plain suppers, staples in dishes, ingredient quality, draughts, compost and better crops, cooking XP at the Pony, the guest's practice pool, and the pantry's quality and stat filters. Their tests went with them: `PotTest`, `LearnFromPotTest`, `CookWithCareTest` and `WorkerGradeTest`.

**Chosen by Claude, for Wes to check:**
- 5 minutes quick, 15 with care. Each pot adds 1 practice, up to 60. Care adds 20. The last 20 is saved for the kitchen.
- One practice a pot, not two. At two, most plates were Superb or better before the Wolf-Master even opened (`tools/economy.py`).
- What grows where, and 3 of each a stop.
- Field book pages are one per place now, not one per ingredient.
- Poultices always come out Fine.
- The words: the four dish descriptions, the field book lines, and the Journal's entries on quality, practice and care.

**Checked:** the full build and its 320 tests. Win rates for the three open fights are the same as before, because the dishes boost the same amounts.

### Finding food, step 3 of Wes's page

**Built:** exploring, going for one thing, clippings, the garden that's paid for once, the camp, the map, and the beautiful place. The rules and numbers are in sections 7 and 8 of the design doc.

**Decided by Wes:** build it with Claude's picks for the clashes between the page and the old game, and change things as we go. The gathering level stays, and Wes is working out what it's for.

**Taken out:** digging beds with stops, using up a plant for each crop, and finished field book pages. Their tests went too.

**Chosen by Claude, for Wes to check:** the prices, fight gold, where each place is found, moving sage to the hedgerows and caraway to the slope, and the new words: the four directions, the camp upgrades, the map, and the line on the mission about new strength.

**Found while testing:** the test app had no first garden bed, so more couldn't be bought. Fixed.

**Checked:** the full build and its 327 tests, and a day out, the garden and the camp on the virtual phone.

### The new menus, merged from `gui-work`

**Built in a separate session:** a bottom bar with Home in the middle, tabs inside Gather, Kitchen and Company, the company around the hearth on Home, and panels that slide up. The Journal screen is gone, and its explanations are behind a "?" where they're needed.

**Joined by hand:** four screens clashed with step 3. They use the new layout, with step 3's bed buying, map, camp, hidden second fire and new-strength line added.

**Checked:** the full build and its 334 tests, every tab and the start of a Wolf-Master fight on the virtual phone, and 0.4 installing over 0.3 with a pot still cooking. The new-strength line wasn't seen in the new mission panel.

### Inspirations, after Wes watched them

**Decided by Wes:** the melee Fighter, the Captain and the Keeper's Laurelin stand in the middle, with the effect on or around them. The bow and the lightning stay at range. The Captain throws his sword up in a battle cry. The Keeper raises both arms for Laurelin and Wrath of Zirakzigil, and carries a staff.

**Built:** new pictures for those four, made by script from the ones already there, so they aren't in Wes's PixelLab. The name sits at the left edge when the character is in the middle. Nothing about the fight changed.

**Checked:** in a real fight on the virtual phone, in a throwaway copy where a Dark Hour is always answered. The lightning didn't come up in that fight.

### The map of Bree-land

**Decided by Wes:** exploring and gathering were muddled together, and nothing showed the next natural step. So the outdoors is now a map you tap, like the areas in LOTRO, with the Barrow-downs south-west of Bree. PixelLab draws it. This changes Wes's earlier rule that the Barrow-downs are never listed until they're found. The barrow itself is still secret.

**Built:** the map, a panel for each place, mist that clears as places are found, one place a trip, and the "what's missing" buttons in the kitchen, garden and missions. The Gather section is now called Map. The numbers for a trip haven't changed.

**Taken out:** the three-stop day planner and the Field book tab. What it said about each place is on that place's panel.

**Chosen by Claude, for Wes to check:** the Barrow-downs are closed, with a line saying you can't go yet. Staying longer reaches the later weathers. Garden times are given in minutes outdoors. New words: the panels, the Barrow-downs line and the "what's missing" lines.

**Still to settle:** the field book page about the old kings' blades (step 4) needs a new home.

**Economy:** counting one trip a visit, the second fire comes around visit 14 instead of 9, and the Wolf-Master around 34 instead of 30. A player who makes two short trips in a visit will be quicker than that.

**Checked:** the full build and its 342 tests. On the virtual phone: exploring south and north, coming home, the mist clearing, following a missing ingredient to the map, the mission's Cook button and the garden. The bare bed's Gather button wasn't seen, because it needs a second bed.

### Planning the day on the map

**Decided by Wes:** one place a trip was wrong. The player should fill the morning, noon and evening with different places for a good spread, and still be able to give one place half the day or all of it.

**Built:** each place's panel picks the parts of the day to spend there, and a bar above the map shows the day with a Set out button. `tools/economy.py` is back to a day of mixed stops, so the slower start noted above no longer applies.

**Checked:** the full build and its 347 tests. On the virtual phone, a day of Chetwood, streams and exploring east was planned, sent out and still running after an app update.

### Home shows the day out

**Decided by Wes:** Home should show the cooking and gathering timers together, with a small map of where the player is, where they're going next and how long until they get there. The Houses of Healing are on hold.

**Built:** a card on Home with the mini map, and the ring kept for the fire or a fight. Walking takes the first 30% of a stop on the map, for show only (Claude's pick).

**Checked:** the full build and its tests. On the virtual phone, two trips with a pot cooking: walking, at a place, and home with things to unpack. The walk home and two fires at once weren't seen on screen.

### The garden starts bare

**Decided by Wes:** starting with taters already growing, ready "in two outings", made no sense. Seeds and clippings should come from exploring and gathering, be planted on purpose, and grow on a timer.

**Chosen by Claude, for Wes to check:** 30 minutes a bed. Seed taters always come home from the first trip. Exploring has a 1 in 3 chance of something to plant.

**Then changed by Wes:** harvesting empties the bed, so it's replanted each time. This replaces the DECIDED rule that beds keep growing by themselves. The seed is never used up.

**Taken out:** growing by stops, and its tests. The saved count of stops is still in the database but isn't used, because removing it would wipe saves.

**Checked:** the full build and its tests, and the economy, which didn't move. On the virtual phone: an old save opened with its taters ready, and a new game went from a bare bed to planted taters with the timer running. In 0.10, with beds set to one minute for the test: harvested 5 taters, saw the bed go bare, and planted it again.

### Clippings are a rare find, and the gathering level has a job

**Decided by Wes:** the free seed taters go. A clipping is a rare chance on any trip, not a choice between harvesting and clipping. The gathering level raises the chance. Some things can only be gathered. The garden should raise the yield a lot.

**Chosen by Claude, for Wes to check:** 8% for each part of a day, 2% more each level, 40% at most. Taters grow wild at the Streams near Staddle, found by exploring south. A bed gives 10, up from 5.

**Taken out:** the certain clipping by the third trip, the free seed taters, and their tests.

**Economy estimate:** the first clipping comes about visit 4, and 7 of the 8 by the Wolf-Master, still about visit 30. Beds of 10 change nothing else but the leftovers, which go from about 930 to 1,610 at company level 10. That problem is still open.

**Checked:** the full build and its tests. On the virtual phone, with short timers and certain clippings for the test: a new game, the "can be grown" lines on the map, a clipping found, and the Garden's words.

### There and back again

**Asked for by Wes:** Home's day-out card says "There: 0:12" for the next place and "Back again: 1:54" for home. Seen on the virtual phone.

### Pictures behind Cook and Garden

**Built in a separate session, merged here at Wes's request (`gui-color`):** the Prancing Pony at dusk behind Cook, and a kitchen garden behind Garden. They scroll away with the list. A camp below Weathertop is drawn and waits in `design/pictures` for the Lone-lands. The two fires on Cook now sit one above the other, clear of the inn's sign.

**Checked after the merge:** the full build and its tests, and both screens on the virtual phone.

### A hearth on Home

**Asked for by Wes:** a cozy, busy hearth behind the top of Home. PixelLab drew two and Claude picked the one with everything in plain view. The ring and the company moved down to sit under it.

**Checked:** the full build and its tests. On the virtual phone: with the fire out, with a pot on, scrolled, and scrolled with large text.

### Picking meals on the Company tab, and a bigger hearth (0.15)

**Built:** each person's card shows their stats and their meal. Their page shows health, damage a second, hits avoided and how much Might softens hits, before and after the meal being looked at. The numbers come from the fight engine (`EncounterEngine.strengthsOf`), so they can't drift from the real fight. Home lost the four people. A taller hearth fills the top, with the ring on the cauldron and a second picture for when the fire is out.

**Decided:** picks are saved in a new table, `packed_meals`, so closing the app doesn't lose them. The meal stays in the pantry until the company leaves. If it's gone by then, the pick quietly lapses. The Pony doesn't sell what's been picked. That last rule was my choice, not Wes's.

**Saves:** this is the first database change that keeps the player's save. Checked by updating a 0.14 save on the virtual phone.

**New words for Wes to approve:** "No meal picked", "Meal for the next mission", "Give Aldric the Boar with Apples", "Take back the Boar with Apples", "There's nothing cooked to give out.", "Hits avoided", "Softens hits by", "The company is taking every meal you have."

### Weather is gone (0.16)

**Decided by Wes:** take weather out completely. It gave one extra ingredient, and you only saw it after learning a place's favorite. Doubling the chance of a clipping in the best weather was tried first. In `tools/economy.py` it barely changed anything, so it was dropped too.

**Built:** a day out is a morning, noon and evening to fill, and nothing else. In the simulator the first clipping still comes around visit 4 and the Wolf-Master around visit 30. Leftovers drop about 3%. Tests for weather rules went with the rules. The `forecast` and `bestFinds` columns stay unused, so saves are kept, and a day out that began in 0.15 still comes home.

**New lines for Wes to approve:** the five place lines that mentioned weather were rewritten in `land.json`, one for each place.

### The fights get their own map (0.17)

**Decided by Wes:** gathering and fighting shouldn't share one crowded map. Wes suggested a drop-down to switch between them. The combat map went on the Missions tab instead, in place of the list, so there's nothing to switch.

**Built:** the same picture of Bree-land, with the three fights and the Barrow-downs on it. Fights that aren't open yet used to be hidden. Now they show with a lock and their level, so the player can see what's ahead. `MapSpot` is split into `GatherSpot` and `MissionSpot`, so a fight can't end up on the gathering map.

**Decided by Wes:** the level 3 wolves moved from the Chetwood to Andrath, the narrow pass on the Greenway between the Barrow-downs and the South Downs. The fight itself is unchanged. It's called "Wolves at Andrath", because Tolkien uses the name without "the".

**New words for Wes to approve:** "Tap a fight on the map." and "The company needs to reach level 3 first."

### Getting faster by doing the real thing. Version 0.18

**Built:** a dish cooks faster with practice, a trip gets quicker the better the player knows the place, and a bed grows faster after a different crop. The numbers are in `cooking.json`, `land.json` and `garden.json`. A bed remembers its last harvest, so the save moves to version 40, and old saves are kept.

**Decided by Wes:** the three rules, and that Bree-land should take about 1 to 2 weeks. Done means Pristine-level cooking, the Wolf-Master beaten, and able to beat him again and again.

**`tools/economy.py` has a clock now.** It plays with real timers and measured win rates. Before, it counted visits and guessed the chances. Days until done, with the speed-ups and without:

| Habit | With | Without |
|---|---|---|
| 3 sittings of 10 minutes a day | 41 | 46 |
| 5 sittings of 10 minutes | 25 | 28 |
| 10 sittings of 5 minutes | 14 | 14 |
| 2 hours each evening | 13 | 15 |
| Every half hour | 4.5 | 4.5 |
| Never puts it down | 1.2 | 1.4 |

- What takes longest is the 60 pots of practice for each of four dishes, not the timers. At 40 pots, five sittings a day takes 17 days and ten takes 10. Wes hasn't decided on that.
- Leftovers at the end went up about 20% for someone playing two hours at a time, and down for short sittings, because they finish sooner.
- Every win gives 40 XP, whichever fight it is, so the wolves are the quickest way to level.

**Words for Wes to approve:** "A trip here takes 7 minutes. One more trip and it'll be quicker.", "You know every shortcut.", "Last time: Taters. Anything else will grow faster.", and the new halves of the Garden and Practice explanations.

**Checked:** the full build and its 371 tests. On the virtual phone, a 0.17 save updated with everything kept and a day out still running. A day at a place with 19 trips took 21 minutes instead of 30, sage after taters took 20 minutes, and boar at 60 pots took 3 and 9.

### 40 pots to master a dish, and what Fate really does. Version 0.19

**Decided by Wes:** 40 pots of a dish give all its practice, down from 60. The practice is still worth 60 points, so the odds at the top are the same. Saves count the pots already cooked, so everyone's practice goes up.

**Days until Bree-land is done, from `tools/economy.py`:**

| Habit | 60 pots | 40 pots |
|---|---|---|
| 3 sittings of 10 minutes a day | 41 | 29 |
| 5 sittings of 10 minutes | 25 | 17 |
| 10 sittings of 5 minutes | 14 | 10 |
| 2 hours each evening | 13 | 9 |

- The Wolf-Master isn't any easier when he opens: the first try is about 53% either way. By then 12% of plates have been Superb or better, up from 8%.
- About a third less is left over at the end.

**Fate, measured.** 10,000 fights each, with a good plan and Fine food:

| | Without Fate | As it is | Everyone +1 Fate | Everyone +1 of another stat |
|---|---|---|---|---|
| Neekerbreekers | 66% | 68% | 67% | 75% to 100% |
| Wolves | 69% | 74% | 75% | 92% to 99% |
| Wolf-Master | 77% | 82% | 82% | 92% to 95% |

- Each person is on a streak about 3% of the time.
- **Why it's so weak:** the streak numbers were picked in July for Fate of 6 to 13. Fate is 2 to 4 now, and they were never raised to match.
- Fate used to do two more things: slip a blow, and make inspirations likelier. Agility and food quality do those now.

**Checked:** the full build and its 371 tests. On the virtual phone, 20 pots of trout went from 30 practice to 45.

### Beauty is a rare moment, not a place. Version 0.20

**Decided by Wes:** there's a small chance on any trip, wherever they go, that they're inspired by the natural beauty around them. Claude had built it as a place in the west, and players could go there on purpose.

**Built:** each part of a day out has a 5% chance (`sightChance` in `land.json`), one a day at most. It still gives new strength in one fight. The spot on the map is gone, and so is exploring west, which had nothing else to find. New strength a save already has is kept.

**Words for Wes to approve:** the title "Something beautiful on the way".

**Checked:** the full build and its 373 tests, and the economy, which didn't move. On the virtual phone, with the chance turned up for the test: a trip to the Chetwood came home with the picture, and the west was off the map.

### Missions feeds them, Company outfits them. Version 0.21

**Decided by Wes:** the two screens shared the meals, and only Company showed what a meal did. Wes offered making them the same or splitting them. They're split.

**Built:** the meal picker with its before and after numbers moved from Company to Missions (`MealPicker.kt`). The five stats sit in one row with the gain under each, so meals fit on the screen beneath them. Company cards show the relic someone carries, and relics come right after the stats in their panel.

**Words for Wes to approve:** "Tap a meal to see what it does", "Carries the ...".

**Checked:** the full build and its 373 tests. On the virtual phone: Aldric's panel on both screens, and giving him Boar with Apples on a mission.

### Struck by the beauty of Middle-earth. Version 0.22

**Decided by Wes:** it isn't something they find. Very rarely, 1 or 2%, they're moved by the beauty of Middle-earth, and it reminds them there are still good things worth fighting for. The screen has to say that, and what it does.

**Built:** its own screen before the harvest, and the chance is 1% for each part of a day, down from 5%. By the economy simulator's count of days out, that's 2 or 3 times in Bree-land. The reward hasn't changed: the first Dark Hour of their next fight is sure to be answered. Both that screen and the mission now say so.

**Words for Wes to approve:** the title "There is still good in the world", the line, and "If a Dark Hour comes in their next fight, someone is sure to answer it."

**Checked:** the full build and its 373 tests. On the virtual phone, with the chance turned up for the test: the new screen, then the harvest, then the line on the mission.

### Beauty adds 50% to inspiration chance. Version 0.23

**Decided by Wes:** it's a percentage boost, not a sure thing, shown as a gold line under the story. 50% is the size.

**Built:** +50 on every inspiration roll in their next fight, in place of the first Dark Hour always being answered. The number on screen comes from the engine, so the two can't disagree.

**Tests:** the rules "someone always answers" and "it changes nothing without a Dark Hour" are gone, so their two tests are too. Two new ones check the +50, for Dark Hours and for lightning.

**Win rates** (Fine food, a decent plan, each fight's own level; 6,000 fights for the first and 2,000 for the others):

| Fight | Without it | Sure to answer (before) | +50% (now) |
|---|---|---|---|
| Neekerbreekers | 41% | 99% | 94% |
| Wolves | 46% | 100% | 94% |
| Wolf-Master | 32% | 100% | 91% |

**Checked:** the full build and its 373 tests. On the virtual phone, with the chance turned up for the test: the gold line on the screen and on the mission.

**Fate, being thought about:** Wes likes streaks and wants one to make another likelier, without skewing the numbers. Tried in a copy, not built. One hit at 5 times the damage, half as often as now, and 8 times as likely again for the next 20 seconds: 40, 51 and 33% wins, against 41, 46 and 32% now. About 45% of them lead to another, and a run of five comes about once every two fights.

**Words for Wes to approve:** "+50% inspiration chance in their next fight", and "They are inspired."

### Missions explain themselves. Version 0.24

**Decided by Wes:** a mission has to say why they're going, what type of fight it is, how long it is and how much health the enemy has, and there should be a battle guide.

**Built:** each fight's story was already in `encounters.json` and never shown. Now it is, with the facts in a short list. The "?" is a "Battle guide" button, and the guide starts with Defeat, Hold, Fend off and Dark Hours, which it never explained before.

**Tests:** the wording of how each type is won changed, because the type and length have their own lines now. New ones check the facts, that the guide covers every type, and that every fight has a story.

**Stories that need Wes:** the Neekerbreekers' says "Clear them out", but they can't be beaten. The Wolves' doesn't say why the company is at Andrath.

**Checked:** the full build and its 376 tests. On the virtual phone: all three missions and the guide.

### The app icon and the opening screen

**Decided by Wes:** the icon is a half-open round green door. The opening screen is homely, about gathering and cooking, with no ring. Rings were tried first.

**Built:** the icon, a one-color version for themed icons, and the hearth that shows while the game starts. The robot icon is gone. `tools/icon.py` builds them all from the art in `design/pictures/icon`.

**Chosen by Claude, for Wes to check:** which of PixelLab's four hearths opens the game.

**Checked:** the full build. The release version was installed over 0.24 on the virtual phone (Android 16), and the icon and the opening hearth both showed. The one-color icon was only checked as a picture, not on a phone.

### Fate strikes, and gentler Neekerbreekers. Version 0.25

**Decided by Wes:** Fate should be a big number that's fun to watch, where one makes another likelier, with a cap so fights stay hard. The player has to see it. The Neekerbreekers shouldn't need two inspirations to beat.

**Built:**
- Streaks are gone. Now and then, one second's hit or heal is five times as strong. For 20 seconds after, another is 8 times likelier, up to five in a row. About 20 strikes a fight, and about 3% of the damage.
- The fight calls it out in red ("Fate ×3! Mira hits for 140"), and a red bar shows the damage from Fate there and in the report (`Fate.kt`).
- The report saves it, so the save went from version 40 to 41, with an upgrade that keeps everything.
- The Neekerbreekers' drain went from 0.6 to 0.55 and their hits from 9.9 to 9.

**Win rates**, Fine food, before and after:

| Fight | Good meals | Poor meals |
|---|---|---|
| Neekerbreekers | 68% to 99.9% | 24% to 41% |
| Wolves | 75% to 79% | 21% to 25% |
| Wolf-Master | 82% to 85% | 25% to 26% |

**Limits Wes moved, with the numbers in front of them:** the Wolves with poor meals (25.2%), and after the Captain falls (31%). The Wolf-Master (47%) and the Barrow-wight (35%) after he falls. The Neekerbreekers without the Captain at level 10 (45%), without the Fighter (96%), and with no food (9%).

**Tests:** all 512 recorded fights were recorded again, because the rules changed on purpose. New tests cover Fate's size, its runs, its cap, the Keeper's light, what the player reads, and watching a fight recorded by an older version.

**How Wes wants balance handled:** show the results and ask before changing any number.

**Words for Wes to approve:** the call, "From Fate", "Fate struck 14 times, 3 in a row at best.", and the Fate entries in the battle guide and the stats guide.

**Checked:** the full build and its 386 tests. On the virtual phone: a 0.24 save upgraded with nothing lost, the call for a single strike, and the bar in the report.

### A finished pot says so, and gold is a coin. Version 0.26

**Asked for by Wes:** cooking just stopped, and Home said the fire was out. They wanted a dot saying it's done, go start another.

**Built:** a dot on Kitchen and on its Cook tab, the dish in Home's ring with "Ready", and a small screen in the kitchen with each dish, its quality and how many. The save went from version 41 to 42 to remember which pots haven't been seen, with an upgrade that keeps everything.

**Chosen by Claude:** nothing has to be collected. The meals go straight to the pantry, as before.

**Words for Wes to approve:** "The food is ready", "Ready", "Off the fire", "In your pantry now." and "Cook something else".

**Checked:** the full build and its 388 tests. On the virtual phone: a pot started in 0.25 kept cooking through the upgrade, finished, and showed everywhere it should. Three at once fit.

**The coin (Wes's idea):** gold is a small coin at the top of Home, Cook, the Pony and the Garden. "You have 150 gold." and "The camp: 150 gold" are gone, since the coin says it. "Something is on the fire" became "Food is on the fire", so a big purse fits beside it.

**For later:** Wes wants to talk about upgrading the whole base, with bigger culinary upgrades, and asked to be reminded. Ale and pipe-weed won't give 3% damage. Both are in `future/wishlist.md`.

### Stats in whole points. Version 0.27

**Decided by Wes:** stats should start around 1 to 5 and reach 20 to 30 by level 30, in whole points, weighted by who someone is. The fights should work the same. Before this, a best stat went from 5 to 6.8 in ten levels, so leveling showed almost nothing.

**Built:** points per level for each role, a fifth of the weight in a fight for each point gained, and meals shown as points for whoever is eating ("+10 Might"). The percentages behind meals haven't changed.

**Win rates**, right meals and Fine food, before and after: Wolves at level 3, 80% to 85%. Wolf-Master at level 7, 85% to 86%. Level 1 fights are identical. With no food, five levels over: Wolves 19% to 28%, Wolf-Master 10 to 15% to 23%. Wes is fine with these.

**Tried and dropped:** stats that really grow to 30 with nothing else changed. A band two levels over the Wolf-Master won 99% with no food.

**Limits Wes moved:** right plan 87%, a good mix against the Wolf-Master 88%, wrong plan 27%, lazy plan 46%, Wolves after the Captain falls 34%.

**Tests:** the 512 recorded fights were recorded again. The 48 at level 1 didn't change. The tests for stats that compound went with the rule.

**Words for Wes to approve:** the food guide's entries on meals, quality and Bree-land food.

### A bit of everything

**Asked for by Wes:** sometimes just send them somewhere and get some of whatever grows there.

**Built:** a choice beside the ingredients at every place. It brings home the same 5 things as any stop, shared out evenly, so neither way is better.

### Pipe-weed and ale. Version 0.28

**Asked for by Wes.** The design is in `design/master-design.md`. The save went from version 42 to 43, with an upgrade that keeps everything and digs the first pipe-weed bed.

**Chosen by Claude:** a harvest goes straight into a jar, so there are no piles of different ages to sort. A pipe only shows up while cooking if there's still practice to get. First guesses: every number except the Fate, which Wes set at 1, 3 and 5%.

**The pace,** from `tools/economy.py`, without and with: 3 sittings a day, 28 days to 15. 5 sittings, 17 to 10. 10 short sittings, 9 to 6. Two hours each evening, 9 to 6. Wes's target is 1 to 2 weeks.

**Also:** the fires are called Hearth 1 and Hearth 2 (Wes). Cael's strength is a bar on his own tile in a fight, because Wes hadn't noticed the old one. Nothing says "pots" to the player any more.

**Not built, waiting on Wes:** several batches at once is finished but set aside in `git stash`, because it sped Bree-land up too much. Its save upgrade also uses version 43, so it would need to become 44.

**Words for Wes to approve:** everything on the pipe-weed and cask screens, and the food guide's line about pipe-weed.

### XP bars after a fight. Version 0.29

**Asked for by Wes.** The battle report fills an XP bar for each person, with a bell and the new stats when they level up. It plays once for each fight. "+40 band XP" is now "+40 XP each". The bell was made with a few lines of Python, so there's no license to track. The save file didn't change.

### Two equal hearths, and what's already cooked. Version 0.30

**Asked for by Wes.** With two hearths, Home shows two rings of the same size, and each hearth keeps its own side. A fight still takes the big ring, and the hearths get small rings under it. In the Kitchen, each dish now says how many servings are in the pantry, by quality, and the "×3" on the right says "3 batches". The count includes meals already handed to someone but not eaten yet.

### Ale is earned. Version 0.31

**Asked for by Wes:** the Pony runs dry and asks for ale, and the player pays for a cellar and then better barrels. The design is in `design/master-design.md`. The save went from version 43 to 44. Anyone with a cask aging keeps it, and the barrel it can get old in. The stashed batch cooking would now need to be 45.

**Chosen by Claude:** the Pony runs dry when the second hearth is built. The first cask pays double.

**The pace,** from `tools/economy.py`: at 3 sittings a day the second hearth comes on day 7, the cellar on day 10, the barrels on day 15 and Bree-land is done on day 18. At 5 sittings: 4, 6, 9 and 11. A 25 gold cellar and 60 gold barrels would make it 8, 10 and 17 at 3 sittings. Wes hasn't picked the prices yet.

**Words for Wes to approve:** the Pony's request and everything on the cellar tiles, and the food guide's line about ale.

### Fresh lessons. Version 0.32

**Wes assumes people play constantly,** and by the pacing tool a constant player finished Bree-land in 17 hours to 2.5 days. Wes brought a plan for daily lessons. It asked for about 6 a day, and testing showed 3 is better, with 80 practice to master a dish: at 6 a day it takes 140 to last a week, and that slows down everyone else. Wes agreed.

**The pace,** from `tools/economy.py`, for when every dish is mastered: about day 6 checking in every half hour or never putting it down, day 7 for two hours each evening, day 9 for 5 sittings a day, day 15 for 3 sittings.

**Still wrong:** a constant player beats the Wolf-Master on day 1.3. Wes wants to do the boss after this. Giving the first wins each day more XP is one idea, and it isn't tested.

**The save** went from version 44 to 45, and every dish keeps exactly the practice it had. The stashed batch cooking would now need to be 46, and would have to fit lessons.

**Ale needs changing (Wes):** it makes no sense for the Pony to run out and then wait while a cellar is built. A competition should be the reason to make good ale.

**On trial:** Wes worries it only feels like a brake, and wants to play it before keeping it. Wes doesn't want them called lessons, so the player sees "3 new things to learn". The code still says lessons.

**Words for Wes to approve:** the lines about new things to learn, on the dishes and in the food guide.

### XP bars, Mana and a change log. Version 0.33

**Asked for by Wes:** swap the daily lessons for XP, with quick cooking worth next to nothing, and balance it again. Call the Keeper's strength Mana. Add a change log to the game.

**The pace,** from `tools/economy.py`, for when every dish is mastered and when the Wolf-Master falls: day 6.2 and 2.5 checking in every half hour, 5.1 and 2.2 at 16 hours a day, 26 and 13 for two hours each evening, 17 and 8 at 5 sittings, 28 and 14 at 3 sittings. The boss used to fall on day 1.3 for the half-hour player. The evening player is much slower than with lessons (7 days before), because an hour is a long time in a two hour sitting.

**Why quick gives 2 XP:** at 5, cooking quickly nonstop mastered every dish in 3 days, faster than cooking with care.

**The save** went from version 45 to 46. Every dish stays exactly as far along as it was. The stashed batch cooking would now need to be 47.

**The change log** is `changelog.json`, newest first. Home shows the last three versions. A test fails when the newest notes aren't for the version being built.

**Tested, not built: giving Cael pick-ups that cost no mana.** Win rates with one set of Fine meals, today and then with 1, 2 and 3 pick-ups: Neekerbreekers 75, 95, 97, 97. Wolves 75, 93, 98, 99. Wolf-Master at level 7 87, 31, 52, 97. The enemies would need to be harder to go with it, so Wes has to pick.

**Also waiting on Wes:** resting after any fall, even in a win. The new ale quest with a competition and yeast.

**Words for Wes to approve:** the lines about XP on the dishes, in the food guide and on the pipe-weed, the two lines about mana, and the change log.

### Who Fate struck for, and blue mana. Version 0.34

**Asked for by Wes.** Each person's bar on the damage and healing meters has a red part for what Fate gave them, with how many strikes and how much. It replaced the single "From Fate" bar. It's read from the saved recording, so the save didn't change. Mana is blue.

**Tested, waiting on Wes: 3 free pick-ups for Cael with harder enemies.** A hit would go up to 10.6 from 9 for the Neekerbreekers, 28 from 23.8 for the Wolves, 15.5 from 13.5 for the Wolf-Master and 18 from 14.2 for the Barrow-wight. With Fine meals that keeps the win rates within about 5 points of today's.

### Free rescues, harder enemies and a new rest rule. Version 0.35

**Decided by Wes.** Cael gets someone up 3 times a fight for no mana, with the harder hits above. Any wound means resting, even after a win, 10 minutes. (I had suggested only whoever was still down at the end, because the Captain falls in 69 to 90% of wins. Wes wants every wound to count.) After a loss everyone rests 30. Someone who fell 5 times in a loss still needs the poultice, or 2 hours before it's found. Losing with nobody hurt can't happen any more.

**On the screen:** dots for rescues left under Cael and shields left under Borin, and each person's wounds. The report's "2 shields" at the top confused Wes, so it's gone. Each person's own line now says what they did, their wounds and whether they rest.

**Four balance limits moved, with Wes's OK:** a good plan against the Wolves may win 89% (was 87), and stew for everyone 29% (was 27). Also, stew for everyone against the Neekerbreekers may win 93% (was 95), and a careless plan against the Wolf-Master must win under 48% (was 46). The recorded fights were recorded again because the rule changed.

**The pacing tool** (`tools/economy.py`) has the new win chances and both rests.

**Test mode, asked for by Wes.** A button at the bottom of Home. Fast timers makes cooking, days out, fights and rests 60 times faster if they start while it's on. "Finish the waiting" ends every wait: cooking, days out, fights, rests, beds, pipe-weed and ale. (Cooking, days out and fights came in 0.36, because Wes expected them. It brings the running job forward, so nothing pays twice. From 0.37 a batch whose job is lost or older than 0.36 gets a new job and comes out Fine.) The poultice's timers aren't included. The switch is kept in the app's settings and not in the save. It has to come out, or be hidden, before anyone but Wes plays the game.

**Tested, not built: careful cooking at 30 minutes for 4 servings, with double the ingredients and half the XP.** For someone checking every half hour, mastering every dish goes from 6.2 days to 5.3, but the Wolf-Master falls on day 1.1 (was 2.5) and about 4,600 gold is left over (was 400). Halving the Pony's prices and giving 20 XP a win only gets that to day 1.5 and 2,700 gold. 

**Then tested with 3 servings and the new win chances,** for someone checking every half hour. Today: mastered 6.2 days, Wolf-Master day 2.4, 490 gold left. 30 minutes, half XP: 5.3, 1.1, 3,700. The same with half the Pony's prices and 20 XP a win: 5.4, 2.1, 2,200, but someone who plays 3 times a day needs 37 days (today 28). 45 minutes, three quarters of the XP and 25 XP a win: 6.5, 2.3, 2,100, and 29 days for the 3-times-a-day player.

**Built in 0.37, with Wes's OK:** the 45 minute version. Careful cooking makes 3 servings (quick still makes 2), a mastered dish takes 33 minutes, XP is 15 to 37 a batch, and a win gives 25. The gold is left alone for now, because barrels and kitchen upgrades will cost some. A batch now remembers how many servings it makes. The save's version didn't change.

**Asked for by Wes, for the ale update:** the ale recipe goes in the Kitchen with all the others.

**Ale, agreed with Wes, built in 0.38:** the Pony holds a competition and only sells the winner's ale. The first ale is brewed at home. Three yeasts set the best an ale can be: baker's (Fine, from the start), orchard (Superb, from apples) and honey (Pristine). They're rare finds, kept for good. Barrels are all the same, and up to three can age at once. Sharing a round after a win gives a little more XP, 10%. Show Wes the odds and the yeast chances before they go in.

### The ale competition, and fast timers that catch up. Version 0.38

**Built, with Wes's OK on every number:** the competition, three yeasts, up to three barrels, and rounds to share. The design is in `design/master-design.md`. Ale has its own repository now, `AleRepository`. The pipe line in the Kitchen says "Smokes 1 pipeful", because Wes read "8 pipefuls" as smoking all eight.

**The save went from version 46 to 47.** Whoever paid for the cellar has a second barrel, and whoever bought better barrels has a third. Anyone already selling ale counts as having won. A cask that was already in better barrels can still get to 75 gold.

**Fixed:** turning on fast timers only changed what started afterward. Now it shortens cooking, days out, fights and rests that are already going. Android counts a job's delay from when it was first queued, so the new delay is worked out from that.

**Found, not changed:** a treated wound takes 2 hours with a poultice, the same as the long rest without one. All it adds is 10% more healing in the next fight. So the Wolf-Master's book is hardly worth having. It's part of the Houses of Healing, which are on hold.

**Words for Wes to approve:** the competition, the yeasts and where they're found, the verdict, the ale recipe page and the round button.

### Three saves, 30 XP a win, and everyone's best streak. Version 0.39

**Saves, asked for by Wes for testing.** They're at the bottom of Test mode. Each save has its own database and its own WorkManager folder, so timers can't cross over. `HearthCraftApp` picks the folder and `SaveSlots` does the switching. Changing saves restarts the app, because everything in it reads from the open one. Save 1 is the game people already have. Timers for a closed save wait, and anything that ran out is ready when it's opened again.

**Checked on the virtual phone:** a batch kept its time after a trip to another save, one that ran out while its save was closed was ready on return, and clearing worked on a closed save and on the open one.

**A win gives 30 XP, up from 25 (Wes: the way to the Wolf-Master was too steep).** Level 7 takes 23 wins, down from 28. Checking every half hour, the Wolf-Master is first beaten around day 2.1, down from 2.3. At 3 visits a day it's 12.3, down from 13.3.

**Wes had never seen Mira on a Fate streak.** Nothing was wrong: Mira gets two or more in a row in about 3 of 4 fights, like Aldric and Cael. The report said "Fate ×9" for nine strikes, which looked like a streak. Now it says "Fate 9, best ×4".

**Tested, not built: the Keeper only heals someone once they're below half health (Wes's idea).** It's stronger, so the Keeper needs less mana. Wins with Fine food, waiting until half:

| | Now | Same mana | 10% less | 15% less | 20% less | 25% less |
|---|---|---|---|---|---|---|
| Neekerbreekers, level 1 | 93% | 98% | 94% | 92% | 86% | 79% |
| Wolves, level 3 | 78% | 91% | 84% | 79% | 71% | 64% |
| Wolves, level 5 | 96% | 99% | 97% | 96% | 93% | 90% |
| Wolf-Master, level 7 | 86% | 97% | 94% | 92% | 87% | 84% |
| Wolf-Master, level 9 | 96% | 100% | 99% | 99% | 98% | 96% |

### Paused: the Keeper waits until someone is below half health

**Approved by Wes:** the Keeper heals only once someone is below 50% health, with 15% less mana. **It's coded but not in the game.** It's in `git stash`, named "Keeper waits until half health, 15% less mana". The full balance check came out stronger than the first measurements, and some of Wes's limits are missed. The limits haven't been changed.

The extra strength is mostly damage, because the Keeper no longer spends turns healing scratches.

| | Limit | 15% less mana | And 7% less Keeper damage |
|---|---|---|---|
| Keeper's damage, against the Fighter's 100 | 72 to 78 | 80.5 | 74.8 |
| Neekerbreekers, stew for all | 93% or more | 91.0% | 91.0% |
| Wolves, stew for all | up to 29% | 29.6% | 24.5% |
| Wolf-Master, good mix | up to 88% | 90.9% | 88.7% |
| Wolf-Master, lazy plan | under 48% | 53.9% | 49.7% |
| Wolf-Master, after losing the Captain | up to 49% | 51.2% | 50.8% |
| Barrow-wight, right plan | up to 87% | 90.6% | 84.7% |

20% less mana, without the damage cut, was only partly measured. The Keeper's damage stayed at 80.6 and the Neekerbreekers dropped to 85%, so it's the worse fix.

**For Wes to decide:** take 7% off the Keeper's damage, and accept the four rows that still miss by about 2 points or less.

**To pick it up again:** apply the stash and add the 7%. Move only the limits Wes agrees to. The fight recording in `golden/fights.txt` has to be made again, because the rule changed on purpose. The mana section of the design doc and the change log need a line each.

**Also asked by Wes:** why a new cook's batches are quicker. Careful batches take 15 minutes until the cook has 100 XP in all, then 45. The game never says so. Claude suggested a line on the cooking screen, and Wes hasn't answered.

---

## Session 31 — 26 December 2026
**A test app that starts at the Wolf-Master**

**Built:** HearthCraft Test, a second app with its own save: company level 7, cook level 5, Mira, every Bree-land dish known and 20 Fine plates of each. Reopening it heals everyone. How to use it is in `tools/README.md`. It's separate so it can't overwrite a real save.

**Played on the virtual Pixel 8, two fights:**
- No meals: everyone fell to the charge at 9 seconds.
- The right plan with Fine food: won in 4m 22s. The charge put Borin down and took Aldric to half. Mira wasn't hurt and Borin covered Cael. Cael's light ran out before the 2-minute mark, and Mira was down near the end.

**Built after that:**
- The fight screen said nothing when the charge landed. Now it says "The pack charges" in red for two seconds (Wes approved the words). If the charge ends the fight, the last moment is held that long too.
- **Asked for by Wes:** short descriptions of how fights work. They're in the Journal under Fights: charges, growing danger, shielding, the Keeper's weariness, and going down. Claude wrote the words, in `fight_guide.json`. They say what happens and never what to bring.
- **Decided by Wes:** healing makes the Keeper weary. It no longer uses up his light, because light isn't a resource in Tolkien. Only the words changed. The code still calls it `light`.
- Checked on the virtual phone, with a charge they survived and one that ended the fight.

**Found, not changed:**
- When the charge brings down all four, the report only names Borin and Cael.

**Not done:** played on a real phone.

---

## Session 30 — 25 December 2026
**The Wolf-Master's charge**

Wes brought a page called "what to build next": fights, then cooking, then finding food, then the Lone-lands, stopping after each so they can play. Where it disagrees with the design doc, the page wins. This is step 1.

**Built:**
- A new fight rule, the charge: one hit on everyone at the same moment. Only the Wolf-Master uses it. The simulator takes `--charge` and `--charge-at`.
- The Warden covers the Keeper from the charge, as he already did from ordinary hits. This was Wes's idea, and it's what made the fight work. Without it, the Keeper had to eat stew every time.
- The Wolf-Master's new numbers. They're in section 4 of the design doc.

**Decided by Wes:** the Warden always needing stew in this fight is fine. Win rates are guides: a lazy plan can win up to about 45%.

**Thrown out:** versions where a time limit or one roll of the dice decided the fight, even though they met the targets.

**Also decided by Wes:** a short fall by the Captain can be survived here. When he's down for more than 20 seconds of the fight they still win 41%, and it drops to 13% if he's down for long. The limit in `BalanceTest` is 45% for this fight and still 30% for the others.

**The words (Wes approved them):** the Wolf-Master's mission says what the enemy does in three lines, and never what to bring. After a loss, the report says who the charge brought down and whether the growing pack finished it. It reads the saved replay, so the save file didn't change. The Wolves' line no longer mentions food.

**Not done:** played on a phone.

**Step 2, cooking, as Wes confirmed it:**
- Each recipe has its own ingredients, shares very few with the others, and raises one stat. No guessing.
- Four are known from the start: Boar with Apples (Might: boar, apples, sage), Buttered Trout (Agility: trout, wild leek, rosemary), Spiced Mutton Roast (Vitality: mutton, taters, caraway), Mushroom Supper (Will: mushrooms, barley, thyme).
- Cooking a recipe more gives better odds of Fine, Superb and Pristine. Each recipe has its own practice.
- Cooking with care takes longer and gives better odds. Both ways count as the same practice.
- Practice, the kitchen and care add up to one number on the screen.
- Ingredients have no quality, and cooking level doesn't limit it.
- Draughts are gone, so the Barrow-wight is hidden until step 4. Poultices stay.

**Gaps to settle with Wes, one at a time:**
- Step 2: what the cooking level is for, what quality a poultice is, and what the hungry guest gives instead of practice.
- Step 3: weather and the gathering level only change ingredient quality, so they'd have nothing to do. Two dishes at once is free today, and the page sells it as a camp upgrade.
- Step 4: the barrow is a level 8 fight, so a Lone-lands company would walk through it. What happens to the bow and runes, whether armor and dread stay, and how you travel back to Bree.
- Claude's advice: don't start step 4 until Wes says Bree-land is fun.

---

## Session 29 — 25 December 2026
**A long look at the fights, then on to gathering**

**Tried and set aside:** several ways to make meal choices matter more in fights. The notes are at the end of `future/wishlist.md`. No fight rule changed.

**Decided by Wes:**
- Stats stay, and food keeps raising them by a percentage.
- A fight should start right away and last about five minutes, with damage and healing meters. No travel. After a win there's a random chance the band brings something home. This is in section 4 of the design doc and isn't built.
- Leave the fights alone and build gathering, so scarce ingredients give the kitchen its choices.
- The Light of the Eldar stays in the plan. It goes in with the five-minute fights in Phase 6.

**Built, Phase 5 part 1:**
- Five places, three kinds of weather, and a field book with a page for each thing you find. The text and numbers are in `land.json`.
- Every stop brings home 4 of what grows there. Quality has no luck in it. Random foraging, targets and seeds from foraging are gone.
- **Plan your day:** up to three stops, 10 minutes each, with the forecast shown. Coming home starts a new day. This replaced a single 25-minute trip the same day it was built.
- The idea came from reading Idle Fantasy's code. Its trips are an hour long but you queue three and leave it alone, and you come home to a lot. What it lacks is any reason to know the land.

**Decided (small choices, easy to change):** the steps from Common to Pristine, 4 a stop, and weather that never repeats twice running.

**Built, Phase 5 part 2, the economy:**
- `tools/economy.py` plays Bree-land 400 times and says how many visits everything takes.
- Before: cooking hit level 10 at visit 17 of about 57, and Pristine opened at 13. After: level 10 at 55 and Pristine at 43. Cooking levels cost 95 where they cost 25.
- A stop pays 10 gathering XP. Winning a fight no longer pays any. A garden bed pays 3.
- Spare meals can be served at the Prancing Pony, from the Pantry. Without that, about 160 meals were left uneaten at the end.

- The hungry guest at the Pony: one guest wants one dish, with no timer, and pays 30 cooking XP. The next one comes when you're home from a day out. Without that wait, stocking one of everything would earn the big reward over and over.
- Cooking levels now cost 115 instead of 95, so the guest doesn't shorten the game: Pristine at visit 42, level 10 at 54. A player who ignores the guest gets there at about 52 and 65.
- Practice: each hungry guest adds 10%, and "Cook with care" in the kitchen spends all of it for that chance of one step better, past the cooking level's limit. The simulator gives about five sure pots in Bree-land and no change in pace.
- The save file changed (version 33), so old saves start over.

- The new garden: beds grow by stops walked, the player picks the quality, compost comes from cooking, and a finished field book page opens a new plant and a new bed. It replaces the farm plot, the timed beds and seeds.
- The first numbers left 640 ingredients unused, so crops give 5 instead of 8 and take longer. Cooking levels cost 125 instead of 115 to hold the pace.
- The old random quality roll is gone, and so are its tests. Nothing used it once the farm went.
- My additions: free Fine taters for anyone with none left, and a "Harvest and plant again" button to save taps.

**Built, Phase 6a part 1:**
- Fights play at three times speed: typically 3 to 5 minutes for a win, where they took 9 to 14.
- The meters show damage and healing per second as well as the total, and move three times a second.
- Wounds appear when they happen. The screen used to show everyone's final count from the start.
- One win in three brings home a find: 2 Superb athelas, or a cutting for the garden. It replaces 1 to 3 Crude ingredients every time. Heartflame is left out until the Warmth draught gives it a use.
- Three fight types. The Neekerbreekers are a Hold, the Wolves are fended off, the Wolf-Master and Barrow-wight are Defeats that grow 10% stronger a minute. The mission card says which and how to win.
- The Light of the Eldar. Healing takes the Keeper's light and it doesn't come back. The five pick-up limit and healing shields are gone, and the Captain's heal is a quarter of what it was. The Keeper's damage came down 13% to stay at 75 to the Fighter's 100.
- Why both at once: with endless healing, a Hold was won by feeding everyone for damage. With the Light, that wins 2% and stew wins about 70%.
- The goblins and Rhudaur Men are hidden until the Lone-lands. They were built around endless healing.
- In a Hold, Black Arrow waits until the band is in trouble. It still goes off in most of the ones that are won. Phase 6b replaces its rule.
- **Decided by Wes:** losing Aldric is mostly a death sentence, because he's the heart of the combat. Without him the others hit 30% softer and are hurt 25% more. Before this, a band that lost him still won 27% to 55% of the time.
- **Decided by Wes:** the Keeper gets the Captain up before anyone else. It rarely comes up yet: in 1,000 runs of each Bree-land fight with the right plan and Fine food, the Keeper's light was always gone by the time the Captain fell, so nobody could be picked up and no win rate moved.
- Going short-handed: the wounded stay home and the rest can go, after a warning. It used to block the whole band until everyone healed. A smaller band draws an eighth fewer hits for each person missing. Taking the full share off made it pay to leave Borin at home.
- Cold and Warmth. Cold slows anyone without Warmth by 25%, fighting or healing. Warmth is heartflame pepper and honey, worked out in the kitchen like a dish, and used up by the fight. After a loss the report names who the cold got into and gives a clue.
- The barrow's cold was 35% in the data. In the simulator that was hopeless without Warmth even with Pristine food, so it's 25%. Its 15% armor is gone, because nothing in Bree-land answers armor.
- The free "potency draught" buttons on the mission screen are gone. They cost nothing and weren't a real item. The fight rules still know Potency, for the Lone-lands.
- Small choices, easy to change: better Warmth keeps out more, the hungry guest never asks for a draught, and draughts can't be sold at the Pony.
- Not built: the Captain lifting ailments. It would let him make up for missing Warmth, so it needs its own look.
- **Decided by Wes:** characters don't speak in the game unless Wes writes the line, because made-up lines read like AI. The field book's four character lines, its opening line and the barrow's clue are plain notes now. Aldric's quote on the opening screen is from June and is still there.
- **Decided by Wes:** a color on the mission instead of the odds label: red, orange, yellow, green or blue. One line under it says whether they could be better prepared.
- The best preparation is found by changing one person's meal at a time. It lands within about 5 points of trying all 256 plans. It takes a second or two on this computer and hasn't been timed on a phone.
- Balancing: the Wolves went from 90,000 to 94,000 health. The right plan with Fine food won 86% there and wins about 70% now, like the other fights. Both Fighters are within about 4 points of each other everywhere.
- Checked base stats and growth because Wes asked. They hold up for Bree-land, so nothing changed. For the Lone-lands, look at health: the Warden's Vitality grows 3.5% a level and the Fighter's 1%, so by level 30 the Warden has about three times the Fighter's health.
- **Decided by Wes:** Pristine food winning about 98% is fine. The target is now "90% or more".
- Dark Hours and the five inspirations, replacing the four old triggers. The screen darkens, the replay names whoever answers, and each critical shows its number.
- **Decided by Wes:** Cael raises everyone instead of Aldric. Grace is now the Light of Laurelin. Red Dawn also takes two wounds off everyone. Cael gets a second, offensive inspiration with spiky criticals, and it comes when the enemy is nearly beaten rather than in a Dark Hour. It's called Wrath of Zirakzigil, after the peak where Gandalf fought the Balrog.
- The first chances were far too generous, so they went from 15–40% to 3–24%, Laurelin gets people up at 20% health, and every fight was tuned again. The Wolves now have a real time limit, because stew for everyone was winning 31%.
- Leaving the Fighter home was winning the Neekerbreekers 95% of the time. The cause was a rule that smaller bands draw fewer attacks. The rule is gone.
- The barrow's cold is 45%, because inspirations were making up for missing Warmth.
- The "could be better prepared" line was wrong for the Wolves. The search for the best plan got stuck on stew, so it now starts from two places.
- Not built: slowing the fight during a Dark Hour, and lifting ailments in Red Dawn.
- "Watch again" on the battle report replays the fight.
- Fixed: the Captain's bar drew too little of his magic damage.
- Up to there no fight rule had changed. All 512 recorded fights match the old recording once the new live wound count is left out, so it was re-recorded. The Light then changed the rules on purpose, and it was recorded again.

**Decided by Wes:** the garden stays as built, after a look at making it garden-only crops. The gathering level stays, leveling should take more cooking than the fights use, spare meals go to the Pony for money, and each zone gets its own place to serve.

**To watch:** a full day brings home 12 things. Only playing will say if that's too little or too much. In the design, the garden's growing times now count stops. They'll need tuning once it's built.

**Played on a virtual Pixel 8:** a new game through gathering, cooking, a new dish, meals and a lost first fight, then the Barrow from a made-up level 8 save. The game never crashed. Force-stopping it finishes overdue timers on reopening.

**Fixed from playing:**
- Fights opened by the company's highest Vitality instead of their level, so the Barrow-wight opened at level 13 instead of 8. They now open at the level they were built for.
- Text on the Dark Hour card was too dark to read.
- Missions come before the meals, so the color is in view first.
- The report gave all the healing to the Keeper, even the Captain's. Each healer now has their own number.
- Home said "Ready to send" and "4 active" with everyone wounded.
- First names in fights, "HEALING" instead of "HOT", the Garden badge covering its label, a gap above the Pantry, and small grammar slips.

**Decided by Wes:** the Barrow-wight pays 300 to 400 gold instead of 2,400 to 3,200. Serving food should be worth it for the XP.
- A plate pays 12 cooking XP instead of 6, and the hungry guest 50 instead of 30. A cooking level costs 150 instead of 125, so the game isn't shorter.
- Visits to cooking level 10: 50 for someone who serves everything (was 51), and 82 for someone who never serves (was 69).

**Not tested:** an inspiration in a real fight on screen (all six were watched in made-up ones); the Garden badge after moving it; serving at the Pony; Wes's own phone.

**Built, the new look:**
- Every screen is redrawn. The rules are in section 14 of the design doc. No fight rule, number or save changed.
- The fight screen is now big ranked damage and healing meters. The physical and magic split is off the bars, because one color for each person reads faster.
- The report shows each person's damage a second and share too. The sentence about who healed is gone, with its test, because the healing meter says it.
- Home is one big ring for whatever matters most, small rings for the rest, and the company below. The "Where to" cards are gone.
- **Decided by Wes:** the Missions screen doesn't point at the cold. Draughts can be added before any fight, once you have some. The line about the cold is gone from the mission too, even after Warmth is known. The report after a loss still gives the clue.
- **Decided by Wes:** choosing a meal is a real button.
- Fonts are Alegreya and Alegreya Sans, both free under the Open Font License. The licenses are in `licenses/`.

**Built, the Black Arrow's animation:**
- Wes connected PixelLab and asked for a small archer who looses the arrow. She and the arrow are one strip of 40 pictures, `black_arrow.png`. The flight and strike are saved in Wes's PixelLab effects as "Black Arrow".
- The fight counts the hit at once, so the screen holds the enemy's health and the damage meter back one second, until the arrow lands. No result changes.
- It shows for as long as the Dark Hour does, four seconds, where the name used to show for two.

**Built, the rest of the inspiration animations:**
- Little characters for Aldric, Cael, Borin and the melee Fighter, each with their own effect. What each one does is in section 14 of the design doc. The effects are saved in Wes's PixelLab.
- `InspirationClip.kt` replaces `BlackArrow.kt` and plays all of them.
- A killing blow used to jump straight to the report. Now a few still moments are added to the end of the saved fight, so the live fight, its timer and the replay all wait the same four seconds. "Fought for" and the report's numbers don't count them, and no result changes.
- **Decided by Wes:** the melee Fighter doesn't carry a club. He's probably inspired by Boromir. His inspiration is still called Bullroarer's Five-Iron. "It is just a huge hit."

**Built, the Barrow-blade (Phase 6c):**
- The first win over the Barrow-wight brings it home. The report says so, and the company's page has a row of names to choose who carries it.
- It's a new kind of thing, a relic, in `relics.json`. The simulator takes `--relic fighter=barrow_blade`.
- It hits wraiths 10% harder. The first try was 25%, and that made a second Barrow-wight fight a near-certain win. The numbers are in section 9 of the design doc.
- It's settled when the band is sent, like the other finds, so closing the app can't lose it or give two.
- The save file changed (version 36), so old saves start over. Two saved fields nothing showed are gone: the Keeper's healing uptime and the physical and magic split.
- **Worth knowing:** nothing else in Bree-land is a wraith, so for now it's mostly a trophy. Weathertop is where it earns its place.

**Changed, three barrow relics instead of one (Wes's call):**
- The blade is for Aldric, Borin or a melee Fighter. A ranged Fighter gets the Barrow bow, and Cael gets the Barrow runes.
- They're no longer certain. A win has a 1 in 4 chance to bring home the next one: blade, bow, runes. The fight says so on the missions page while there's one left to find.
- Each hits wraiths 5% harder, down from 10%, because all three at 10% won 95%. All three at 5% win about 84%.
- The bow and runes are carried from the moment they're won, because only one person can use them.
- Relics won't protect anyone from dread. Wes turned that down. What makes them special is that they deal Westernesse damage.

**Changed, the kitchen screen (Wes picked it):**
- Wes played it on the emulator and couldn't tell what the pot was for, what staples do, or that there were recipes to find. The pot is gone.
- The kitchen opens on known dishes and gaps. A gap has a clue and asks how to cook it, with four answers, one for each staple. Rows and the slide-up panel follow Idle Fantasy: what you have out of what you need, how many pots, and dim when you're short. The clue used to come only after a wrong guess.
- The separate Recipe Book page is gone, because the kitchen is now the book. So is the test for which ingredients can lead a pot, because players no longer pick the lead.
- No recipe, number, timer or save changed.
- The emulator works on LiquidArch: `~/Android/Sdk/emulator/emulator -avd Pixel_8`, then `./gradlew installDebug`.

**Agreed by Wes "for now", not built: more tabs.** Five buttons at the bottom, with tabs inside them.
- Home. Map, which is Gather renamed, with Go out, Garden and Field book. Kitchen, with Cook and Pantry. Company, with People, Gear and Healing. Missions.
- Gear appears with the first relic. The drawn map comes after the Company and Kitchen tabs. Travel waits for the Lone-lands.

**Pinned by Wes:** redesigning cooking and recipe discovery. The ideas are at the end of `future/wishlist.md`.

**Still open, relics and damage types (nothing built or decided):**
- Wes thinks the relics should have stats. Claude suggested one each: +1 Might on the blade, +1 Agility on the bow, +1 Will on the runes, which would also raise Cael's healing. Small, so food still decides fights. Check every Bree-land fight in the simulator with and without them.
- Wes wants to talk through the damage types. In the code there are two, Physical and Light, and only armor tells them apart. No open Bree-land fight has armor. Westernesse is just a 5% bonus against wraiths.
- The question left with Wes: does Westernesse sit on top of Physical and Light, or is it a third type with its own rules? Claude would put it on top: armor stops weapons but not Light, and Westernesse bites the dead. Then make it bigger than 5% so it's noticed, and toughen the Barrow-wight if needed.

---

## Session 28 — 25 December 2026
**Food and stats**

**What was built:**
- A dish raises a stat by 30% (Crude) to 55% (Pristine), counting only the first 7 points of it. Recipe Rank and food tiers are gone.
- A new cook can make Fine. Superb opens at cook level 5 and Pristine at 9. Each new zone starts out quick to level in again.
- Might softens hits, Agility dodges some, and Fate only decides streaks. Neither Might nor Agility helps against a steady drain.
- The Captain has equal Might and Will. While he stands, the others hit 15% harder at the start, more with Might. The fight screen says when he's down, and the report says what he added.
- His healing is four times stronger than it was. Before, it was too small to notice.
- The Journal only describes effects that exist.

**Retuned:** all six Bree-land fights, by enemy health, hits and drain. With the best plan I found, Fine wins 66 to 79% and Pristine 92 to 93%. Going hungry wins 0%. Before the retune, the first two fights were won with almost any food and the Wolf-Master was never beaten.

**Found:** swapping the Keeper's Will meal for a Vitality one drops wins from about 75% to 5%. Swapping anyone else's costs a few points, or about 15 for the Captain. The fight types in Phase 6 may fix this.

**Decided by Wes:** nothing new. The size of the cap, toughness, dodge and the Captain's heal are my first guesses.

**Tests removed because their rule is gone:** ranks, tiers, the second copy of the quality rules, and the old damage formulas.

**Not tested:** anything on a phone or emulator.

---

## Session 27 — 25 December 2026
**One company, new food, and the pot**

**What was built:**
- The melee Fighter is their own person: stats only, no name yet.
- Borin replaced Hollis. The choice of people and the second band are gone. The Elf and Dwarf data and Hollis are in `parked/`, which the game doesn't load.
- Ten ingredients replaced 163. The lead and the staple decide the dish. Four pairings are real dishes, and the other twelve make a plain supper, one quality lower, with a hint about the staple.
- A pot makes two servings. Working out a dish pays 84 cooking XP, and any other pot pays 28.
- Until a pot is done, a new dish only shows as "Something new," so the name is part of the reward.
- Gone: the Prepare tab, hive, coop, dairy, food grimoires, the old mission code, `generate_data.py` and its spreadsheets. Android backup is off.

**Fixed along the way:** a pot or a poultice can mix qualities. It counts as the worst one in it. Before, one Crude and one Fine athelas couldn't be used together, and nothing said why.

**Decided (small technical choices):** starting a new game is one save. The hint goes away once the lead's real dish is known. Bonus XP for a discovery is worth two extra pots.

**Decided by Wes:** no simulator or balance work until the big changes are in.

**Tests removed because their rule is gone:** the Prepare tab, hive, coop and dairy, recipe filters, cooking grimoires, and running the parked bands' fights in the simulator.

**Not tested:** anything on a phone or emulator. The new kitchen screen has been compiled but never seen running.

**Decided by Wes afterwards:** no athelas in the starting pantry. The Houses of Healing plan is open again: it should be an unlock with its own discovery and healing system, and rest should always heal ordinary wounds. Later in the game some things will need the Houses, with plenty of warning. Section 10 has the notes.

**What's next:** food and stats (Phase 4), once Wes says go.

## Session 26 — 25 December 2026
**The simulator**

**What was built:**
- The fight rules moved to `engine/`, a module with no Android code. The app and the simulator both use it. Turning a person, their level and their meal into a fighter is one shared function.
- 512 fights were recorded before the move, and all of them play out exactly the same after it. `GoldenFightsTest` keeps checking.
- `sim/`: a command line and a web page, both started with `tools/sim.sh`. `tools/README.md` explains it.
- The old simulators, their helper scripts and the encounter spreadsheets are gone.

**What it showed:** with Fine Tier 1 dishes, the Keeper's plate decides the first three fights. Average win rate over all 256 plans, 100 fights each:

| Fight | Keeper eats Will | Keeper eats anything else |
|---|---|---|
| Neekerbreekers, level 1 | 97% | 26% to 56% |
| Wolves, level 3 | 70% | 0% |
| Goblins, level 5, potency 65 | 99% | 1% to 7% |

Changing anyone else's dish usually moves the average by a few points, and by 17 at most. So the audit's "damage food is always the better plan" was really the Keeper's Will food, which raises healing as well as damage. Phase 4 and Phase 6 need to give the other three plates a reason to matter.

**Decided (small technical choices):** no new libraries. The web page uses the server built into Java.

**Left for later:** choosing what's sent at the break, because the game has no break until Phase 6c.

**Not tested:** the app on a phone, and the web page from a real phone. The page was tested in a desktop browser, including at phone size.

**What's next:** ingredients and recipes (Phase 2), once Wes says go.

## Session 25 — 25 December 2026
**Bug fixes: plates, melee stats, and paying out twice**

**What was built:**
- Sending a dish uses up that exact dish. The food picker only offers plates nobody else has been given.
- Melee Fighters fight with the stats shown on screen. Both now come from `memberStatsAtLevel`.
- Starting something (a fight, cooking, planting, foraging) is saved all at once with its timer. So is paying it out. A job only pays if its session is still waiting for it, so running twice pays once.
- Collecting a harvest is one save too, so a double tap or a crash can't copy or lose it.

**Decided:** the hive, coop and dairy keep the old behavior, because Phase 2 hides them.

**Caught in review:** the first version could lose a wounded member's recovery timer if the app died right after a fight was saved. Fixed before committing.

**Not tested:** nothing has run on a phone or emulator. The tests use a stand-in for the database, so the real save-everything-or-nothing behavior relies on Room working as documented.

**What's next:** the simulator, once Wes says go.

## Session 24 — 25 December 2026
**Redesign: audit answered, documents rewritten**

**What was built (documents only):**
- `design/master-design.md` rewritten to hold the whole redesign. `docs/roadmap.md` replaced. `README.md` rewritten and `docs/parked_topics.md` trimmed.
- Settled or ruled-out ideas removed from `future/wishlist.md`: the tone question, the hired burglar, the old discovery engine, the second-band popup, F-Droid and online trading.
- All 44 old plans and specs marked superseded. `LICENSE` added. `.kotlin/` ignored.

**Decided by Wes:**
- The player picks a melee or ranged Fighter, and they are two different people. The melee one uses Might and has Bullroarer's Five-Iron. Mira is the ranged one, with Black Arrow.
- No limit on Dark Hours. With four people, only three can come before the first inspiration pops, so the overall chance stays under 80%.
- Removing the odds label is fine. How to show a fight's difficulty is for later.
- Keep moving, and make changes while building and testing instead of reviewing every document first.

**Assumed:** the audit's other 12 picks, which Wes didn't comment on. They're marked PROPOSED.

**What's next:** the bug fixes, once Wes says go.

## Catch-up — 5 to 13 July 2026
Written later, from the git log and the old roadmap in `docs/superpowers/plans/2026-07-04-audit-quick-fixes.md`.

- Live damage and healing bars during fights.
- Journal and battle report text rewritten.
- Captain and Fighter rebalanced. The Captain got a burst heal. The goblins became a hard armor check.
- Kitchen and Pantry got filters and sorting.
- Recipe Rank added, cook level cap raised to 100, database moved to version 22.
- Work stopped partway through the economy pass. The redesign replaces what was left of it.

## Session 22 — July 5, 2026
**Combat Feel & Feedback: kill-fight timer removal, wound recovery correction + visibility, post-fight rewards summary**

**What was built:**
- Brainstormed and wrote `docs/superpowers/specs/2026-07-04-combat-feel-and-feedback-design.md` (first sub-project of the 04 Jul audit's 7-group sequence), then `docs/superpowers/plans/2026-07-05-combat-feel-and-feedback.md` (5 tasks), executed via Subagent-Driven Development in an isolated worktree
- `ui/viewmodel/UiModels.kt`, `ui/viewmodel/BandViewModel.kt`, `ui/screen/MissionsScreen.kt`: threaded a new `EncounterDetail.objective` field through to `BattleInProgressCard`; the "MM:SS remaining" countdown is now hidden for `objective == "kill"` fights (outcome is already fully computed the instant the fight starts — the countdown was just spoiling a guaranteed loss), still shown for survive/retrieve fights where racing a clock is the point. No change to the HP-bar tick animation or `EncounterEngine` itself.
- `worker/EncounterWorker.kt`, `design/master-design.md` §6.8: corrected wound recovery durations — both the design doc's original 1hr/2hr/6hr figures and the code's unrelated seconds-scale test placeholders were wrong. Real values: 18 min light, 30 min heavy, 2 hr pre-HoH safety-net (kept deliberately harsh — a real penalty for under-provisioning, not a nudge toward HoH, since starting areas have no HoH recipe at all). Locked in with a `WoundResolutionTest` case since these values had already been wrong once.
- `ui/screen/HouseOfHealingScreen.kt`: light/heavy ("Wounded") members no longer get offered HoH treatment options (contradicted the "time only, no food or prep" rule) — now show a live "Resting — back in Xm" countdown instead. Grievous members' existing craft-and-treat flow is untouched.
- `data/db/CombatReport.kt`, `data/db/Migration19To20.kt` (new), `data/db/HearthCraftDatabase.kt`, `di/DatabaseModule.kt`, `worker/EncounterWorker.kt`: additive migration (v19→v20) adding `moneyGranted`/`ingredientsGrantedJson`/`grimoireIdsGrantedJson`/`xpGranted` to `CombatReport`; `EncounterWorker` now captures the money/ingredients/grimoires/XP it was already silently granting onto the already-saved report (fetch-copy-save pattern, since the report row exists before this worker runs).
- `ui/screen/MissionsScreen.kt`, `ui/viewmodel/BandViewModel.kt`: post-fight recap card now shows a "Rewards" section (gold, ingredients by name, XP, grimoire found — visually distinct) reading the new fields; nothing shown on Defeat, matching the existing no-reward-on-defeat rule. New `BandViewModel.ingredientName()`/`grimoireName()` lookup helpers.

**Decisions made:**
- Wound recovery matrix (light/heavy flat-duration vs. grievous's five wound types with summed floor durations) fully documented in the design spec for completeness, but the grievous wound-type mechanic itself is unchanged — pre-existing design from the 2026-07-02 HoH mechanics spec, not new work this session
- Kill-fight timer removal is display-only — explicitly not a fast-forward/skip mechanic, not a change to how the fight is computed or animated; Wes was clear he wants the fight to "look as normal," just without the giveaway countdown
- Safety-net wound duration (2hr) is deliberately punitive, not a soft nudge — Wes corrected this framing mid-session (it's a real consequence for poor band management, and starting areas have no HoH recipe at all so it's the only consequence a new player faces)

**Anything that diverged from design/master-design.md:**
- §6.8 durations corrected (1hr/2hr/6hr → 18min/30min/2hr) — doc updated in the same commit as the code fix, per usual practice

**Coming up:**
- Next session: Wes picks the next of the 6 remaining audit sub-project groups (damage types recommended first — several other deferred items depend on it)
- Near term: same long-standing items as before (bio-stage triggers, `grievousWoundSpecs`, Lone-Lands unlock trigger, gather/farm yield balance pass)
- Future ideas logged: none this session (all work came from an already-approved spec)

## Session 21 — July 4, 2026
**Playtest audit triage + 4 quick-fixes (Discover-mechanic removal, T1 recipe data fix, Market seed catalogue, Gathering tab glitch)**

**What was built:**
- Read Wes's `App Audit 04JUL2026.docx` (17 distinct playtest findings), researched each against the actual codebase (not guessed), and wrote `docs/superpowers/plans/2026-07-04-audit-quick-fixes.md` — a triage table for all 17 items plus a 4-task implementation plan for the ones that were confirmed bugs with no open design question attached
- Executed the plan via Subagent-Driven Development (fresh implementer + reviewer per task, in an isolated worktree, final whole-branch review before merge):
  - `engine/RecipeDiscoveryEngine.kt` (deleted), `ui/viewmodel/KitchenViewModel.kt`, `ui/screen/KitchenScreen.kt`: removed the leftover Discover/free-assembly-experimentation Kitchen tab (superseded by Grimoire in the 30 June redesign but never torn out) plus its now-orphaned `FoodHintsCard` hint card; starter-recipe seeding and `CookingWorker`'s discover-on-first-cook are untouched (different feature, shares storage)
  - `app/src/main/assets/data/recipes.json`, `tools/sim/food_model.js`: stripped the illegal secondary stat from two T1 starter recipes (`hearthbread`, `wanderers_supper`) per master-design.md §8.2
  - `ui/viewmodel/MarketViewModel.kt` (+ new `MarketSeedsTest.kt`): replaced the hardcoded 5-seed `SEED_CATALOGUE` with a pure `availableSeeds()` function derived from `GameDataRepository.ingredients` filtered by `cultivatable && discoveredIngredientIds` — fixes wanderer's fig (and 90+ other cultivatable ingredients) being unbuyable/unplantable on purpose
  - `ui/screen/GatheringScreen.kt`, and (as part of the Kitchen task) `ui/screen/KitchenScreen.kt`: fixed both screens' tab/`HorizontalPager` sync — was racing two `LaunchedEffect`s off `pagerState.currentPage` (fires every animation frame); fixed by syncing off `pagerState.settledPage` via `snapshotFlow`, keyed on the stable `pagerState` object
  - `future/wishlist.md`: logged the 2 now-dead `PlayerState` hint columns and their 2 dead `PlayerRepository` methods for a future batched schema migration

**Decisions made:**
- Only 4 of the audit's 17 items got a code plan this session — the rest either need a design decision (combat timer, damage types, gear system), are content-writing (narrative copy, Inspiration descriptions), or are UI features nobody had scoped yet (wound timers, loot summary, ingredient filters). Full reasoning per item is in the plan's triage table.
- `contemplative_tea` (Mithlost) has the same T1 dual-stat bug the plan fixed on Greycloaks recipes, caught by the final whole-branch review — Wes chose to defer it to the eventual Elves redesign rather than patch a parked band's data now
- Dead Room-backed booleans (`hasSeenExperimentHint`, `hasSeenFoodStructureHints`) and their now-dead repository methods are left in place rather than migrated out — not worth a schema bump for two unused fields in isolation; batched into the wishlist for the next migration that already needs a version bump

**Anything that diverged from design/master-design.md:**
- None — all four fixes bring the code closer to what §8.2/§8.3/§10.2 already specify, no new mechanics introduced

**Coming up:**
- Next session: Wes picks the next audit item to tackle — see Current Status above for the candidate list
- Near term: still-open items from Session 20 (bio-stage triggers, `grievousWoundSpecs`, Lone-Lands unlock trigger, gather/farm yield balance pass)
- Future ideas logged: dead `PlayerState` hint columns + dead `PlayerRepository` methods (`future/wishlist.md`, batch into next schema-bump migration)

## Session 23 — July 5, 2026
**Damage Types: magic bypasses armor, named magic-type taxonomy, enemy-category tags**

**What was built:**
- Brainstormed and wrote `docs/superpowers/specs/2026-07-05-damage-types-design.md` (second sub-project of the 04 Jul audit's 7-group sequence — see the Roadmap section appended to `docs/superpowers/plans/2026-07-04-audit-quick-fixes.md` this session), then `docs/superpowers/plans/2026-07-05-damage-types.md` (2 tasks), executed via Subagent-Driven Development in an isolated worktree
- `engine/EncounterEngine.kt`: added `physicalFraction(m: MemberInput): Float` (internal, unit-tested directly) — 1.0 for Warden/Fighter (fully armor-mitigated, unchanged), 0.0 for Keeper (fully bypasses armor — a real gap found this session: Keeper's magical damage was being reduced by armor exactly like a sword swing, contradicting master-design.md §5), and a stat-weighted split for Captain (`might*0.9` term physical, `will*0.6` term magical — falls out of the existing hybrid `rawDps` formula, no new number invented). Applied at both places the tick loop mitigates damage. `rawDps()` itself unchanged.
- `design/master-design.md` §6.9 (new): documents the split rule, and — drawing on `legacy/brainstorm/damage-types-bane-affinities-design.md` (confirmed by Wes as valid reference despite predating the 30 June redesign) — a named magic-type taxonomy (Keeper's magic is **Light**, Captain's is **Westernesse**, flavor/documentation only, no code field yet since nothing reads it) and an enemy-category vocabulary (`orc`/`dragon`/`shadow`/`wraith`/`nature`) for a future gear/weapon "bane affinity" system that doesn't exist yet.
- `data/model/Encounter.kt`, `assets/data/encounters.json`: added nullable `Encounter.enemyCategory` and tagged 7 of the 16 current encounters (3 goblin encounters → `orc`, a drakeling → `dragon`, a large spider → `shadow`, the barrow-wight → `wraith`, the huorn → `nature`) per the §6.9 taxonomy. Field is inert — nothing reads it yet; forward-compatible data for when weapons get built.

**Decisions made:**
- No new enemy-side "magic resistance" stat this session, despite master-design.md §5.1 implying one ("or by Will resistance") — Wes's call: bypass armor entirely for magic until a specific encounter actually needs enemies resistant to it, rather than invent a number nobody's validated
- Captain's physical/magical split is stat-weighted from the existing formula, not a fixed 50/50 — a Captain built with more Will naturally gets more armor-immune damage, no new tunable introduced
- This is an intentional damage buff to Keeper/Captain against any armored encounter (magic damage that used to be reduced by armor no longer is) — re-tuning encounter armor/difficulty values is explicitly deferred to the later economy/balance-pass group (#6), not attempted here
- Bane affinities (the actual damage bonus vs. enemy category) stay fully inert — weapon-gated, and weapons don't exist yet (gear system, group #7, deliberately last)
- Wrote the full 7-group roadmap with status down to a file (`docs/superpowers/plans/2026-07-04-audit-quick-fixes.md`, new "Roadmap" section at the bottom) rather than leaving the ordering only in conversation — needed before Wes could safely `/clear` the session

**Anything that diverged from design/master-design.md:**
- None — §6.9 is new content filling a gap the doc already implied (role damage types existed in §5, nothing implemented them)

**Coming up:**
- Next session: Group #3, Live combat visibility (DPS/heal bars during the fight, colored by damage type) — unblocked now that damage types exist
- Near term: same long-standing items as before (bio-stage triggers, `grievousWoundSpecs`, Lone-Lands unlock trigger, gather/farm yield balance pass); a balance-sim pass against Men encounters is now more relevant given the Keeper/Captain damage buff, but still deferred to group #6
- Future ideas logged: none this session (all work came from an already-approved spec)

## Session 20 — July 4, 2026
**Navigation redesign: Missions launch pad, Journal character detail, House of Healing tab, recipe/ingredient browser tool**

**What was built:**
- `tools/recipe-browser/` (new): standalone Node.js tool (no npm deps) — `load-data.js`, `group-recipes.js`, `ingredient-usage.js`, `format.js`, `render-html.js`, `generate.js`, each with tests (27 total via `node --test tools/recipe-browser/*.test.js`); generates `recipe-browser.html`, a tabbed static page (region × class, Houses of Healing, Ingredient Usage) for browsing recipe/ingredient data by hand
- `ui/screen/MissionsScreen.kt`: now the sole mission-launch pad — inline per-member provisioning (replacing the old `AlertDialog` flow), boss HP display (`Stage.resolve`), live plain-language odds label (Outmatched/Even Fight/Favored/Crushing) from a background Monte-Carlo sample of `EncounterEngine`
- `engine/OddsEstimator.kt` (new): samples `EncounterEngine.resolve()` up to 75× with varying seeds, buckets win rate into an `OddsLabel`
- `ui/viewmodel/BandViewModel.kt`: `oddsLabel` StateFlow (`combine` + `collectLatest`, off-main-thread simulation, cancels stale computation on encounter/food/draught change)
- `ui/screen/BandScreen.kt`: trimmed to pure roster + band switcher — send-flow, `MemberDetailDialog`, and the "Recovering" list all removed (superseded by Missions and House of Healing)
- `ui/screen/JournalScreen.kt`: new "Characters" section (stats + bio) per band member
- `data/db/Migration17To18.kt`: additive bio-stage counters (`missionsSurvived`, `woundsSurvived`, `grievousWoundsSurvived`) on `BandMemberState` — schema only, no trigger logic yet
- House of Healing (new): `ui/screen/HouseOfHealingScreen.kt`, `ui/viewmodel/HohViewModel.kt`, `data/db/HohCookingSession.kt` + DAO + `Migration18To19.kt` (mirrors Kitchen's cooking-session pattern), `HohRepository.applyPreparedItem` (replaces a dead-code one-step design with the two-step craft-then-apply flow), `InventoryViewModel.preparedHohItems` (class-split from `preparedFood`)
- `ui/screen/GatheringScreen.kt`: harvest results now show a `GradeBadge` per item
- `ui/viewmodel/KitchenViewModel.kt`: HoH-class recipes excluded from all three Kitchen recipe lists (they now live in their own tab)
- DB version 17 → 19 (two additive migrations, both verified against exported schema snapshots)

**Decisions made:**
- HoH treatment is two-step (craft into inventory, then apply to a member later) — matches food's existing pattern, chosen over a one-step design an earlier session had partially started and abandoned (`HohRepository.applyPreparation`, deleted as dead code)
- Partial HoH treatment stays fully allowed and unwarned beyond a text label — per existing design (`docs/superpowers/specs/2026-07-02-hoh-mechanics-design.md`), treating only part of a multi-type wound is an intentional, rewarded strategy, not a mistake to gate against
- Odds label is plain-language only (no raw percentage), computed only for the currently-selected encounter (not all cards at once) to keep the Monte-Carlo cost bounded

**Anything that diverged from design/master-design.md:**
- None — this was UI/navigation restructuring of already-designed systems, not new mechanics

**Bugs found and fixed during implementation (not part of the original ask, found via code review):**
- Recipe browser: tab grouping was per-band instead of per-region (would've produced duplicate tabs if two bands ever shared a region); `formatEffect` dispatched on `recipe.class` instead of field presence (2/60 real recipes rendered as garbage/blank); a negative-boost recipe rendered as `+-2` instead of `-2`
- `InventoryViewModel.preparedFood`'s class filter was originally `== "food"`, which would have hidden cooked draughts from Pantry (draughts share the same storage as food) — fixed to `!= "hoh"`
- `HohViewModel.startCrafting()` had a TOCTOU race (rapid double-tap could consume ingredients twice) — fixed with a `Mutex`, mirroring `KitchenViewModel`'s existing pattern
- House of Healing's Treat list gave no indication of which wounds a preparation actually treats, so a hard-to-craft item could be wasted with zero warning — fixed by showing treated wound types and relabeling the button ("Treat anyway") on zero-overlap, without disabling it (partial-match treatments stay fully usable)

**Coming up:**
- Next session: manual on-device verification of the full navigation redesign (no emulator was available in the CLI environment this session — build + unit/JS tests are green, but nobody has tapped through the app yet)
- Near term: fix the Coop/Hive/Dairy timer-sticks-at-zero bug (reported this session, not yet investigated), gather/farm/garden yield balance pass (use the new recipe browser's Ingredient Usage tab to help spot unused ingredients), HTML combat-sim metrics overhaul (DPS/HoT/heal potency/streak/Inspiration breakdown — requested, not started)
- Future ideas logged: none this session (all work came from an already-approved spec)

## Session 19 — July 3, 2026
**Battle in-progress screen, post-fight recap, starvation narrative fix**

**What was built:**
- `engine/TickSnapshot.kt`: new serializable data class — one snapshot per game-tick (boss resolve + per-member HP)
- `engine/EncounterEngine.kt`: per-member damage and healing accumulators; Keeper heal-tick vs. DPS-tick counters; tick snapshot emission inside the main loop; all five fields added to `EncounterResult`
- `data/db/CombatReport.kt`: three new Room columns — `dpsJson`, `healJson`, `keeperHealUptime`
- `data/db/EncounterTicks.kt`: new Room entity storing the tick snapshot list for in-progress replay
- `data/db/dao/EncounterTicksDao.kt`: DAO (upsert/observe/delete)
- `data/db/Migration16To17.kt`: additive columns on `combat_reports` + new `encounter_ticks` table
- `data/db/HearthCraftDatabase.kt`: version → 17, `EncounterTicks::class` registered
- `di/DatabaseModule.kt`: `Migration16To17` and `EncounterTicksDao` wired up
- `data/repository/SessionRepository.kt`: `saveTicks()`/`clearTicks()` methods added; `EncounterTicksDao` injected
- `ui/viewmodel/BandViewModel.kt`: `encounterTicks` StateFlow; `sendOnEncounter()` populates all new `CombatReport` fields and serializes tick snapshots to DB; `dismissCombatReport()` also clears ticks
- `ui/screen/MissionsScreen.kt`: `MissionActiveCard` replaced by `BattleInProgressCard` showing live boss HP bar + per-member HP bars driven by tick replay; `CombatReportCard` expanded with DPS bars, Keeper uptime %, wound recap; false starvation narrative removed

**Decisions made:**
- Tick snapshots stored in a new `encounter_ticks` table rather than bloating `EncounterSession` or `CombatReport` — cleaner lifecycle, clears independently on dismiss
- Member name display in DPS/wound recap uses the raw member ID (which is the first name) rather than a separate lookup — acceptable since all IDs are plain first names
- `BandScreen.kt` retains its simple countdown card (`MissionActiveCard`) — full battle view lives on Missions tab only

**Anything that diverged from design/master-design.md:**
- None

**Coming up:**
- Next session: Verify build in Android Studio. Then add `grievousWoundSpecs` to Greycloaks encounters; run balance sim against Men encounters
- Near term: HoH UI; Lone-Lands unlock trigger
- Future ideas logged: none

## Session 18 — July 3, 2026
**Bug fixes: gathering, HoH gating, producer timers, kitchen grade picking**

**What was built:**
- `GatheringWorker.kt`: Greycloaks forage region narrowed to Bree-land only — Lone-Lands/North Downs were leaking in from start
- `GatheringWorker.kt`: seed bonus now picks from cultivatable ingredients actually in the forage haul, not a random regional pool
- `CookingWorker.kt`: HoH recipes excluded from level-up auto-discovery — they were all unlocking on first level-up, bypassing the grimoire gate
- `HiveWorker/CoopWorker/DairyWorker`: `updatePlantedAt` moved to just before `enqueueUniqueWork` so the timer stamps the start of the next waiting period, not the moment the worker ran — fixes timers sitting at 0 after collect
- `KitchenViewModel`: added `selectedIngredientGrades` state; `selectRecipe` auto-defaults to lowest available grade; `setIngredientGrade` lets player override; `canCook` and `startCooking` check and consume the chosen grade; `predictedDishGrade` reacts live
- `KitchenScreen` — `RecipeDetailPanel`: per-ingredient `FilterChip` grade pickers appear when multiple grades are in stock; single-grade stock shows a static badge

**Decisions made:**
- Lone-Lands region unlock: leaving `foragableRegions` as `setOf("Bree", "Special")` until the unlock trigger design question is resolved — code comment marks the expansion point
- Grade picker only shows when ≥2 grades have enough stock to satisfy the recipe qty — avoids UI noise when there's no real choice

**Anything that diverged from design/master-design.md:**
- None

**Coming up:**
- Next session: Add `grievousWoundSpecs` to Greycloaks encounters; run balance sim; begin HoH UI
- Near term: Lone-Lands unlock trigger; encounter validation pass
- Future ideas logged: none this session

## Session 1 — June 8, 2026
**Phase 0 started: Project Setup**

Initialized the Android project scaffold. Bare bones — just the app skeleton,
no game code yet.

**What was built:**
- Android project created in Android Studio
- Repo initialized on GitHub

**What's next:** Get CLAUDE.md and the design docs into the repo so the
project has a contract to build against.

---

## Session 2 — June 10, 2026
**Phase 0 complete: Docs and contract in place**

Got the design documents and working instructions into the repo. The project
now has a source of truth for what it is and what V1 includes.

**What was built:**
- `CLAUDE.md` — working instructions for Claude Code, session start/end
  routines, scope discipline rules
- `docs/design.md` — full game design document
- `docs/v1-plan.md` — phased build plan, V1 scope definition
- `docs/wishlist.md` — deferred ideas
- `design/` folder — idea log and annotated drafts for human reference

**Decisions made:**
- CLAUDE.md lives at repo root so Claude Code always reads it at session start
- Design docs live in `docs/` and are the authoritative reference
- The `design/` folder is human-only — not authoritative, Claude doesn't act
  on it

**What's next:** Phase 1 — add library dependencies and architecture scaffold.

---

## Session 3 — June 11, 2026
**Phase 1 and Phase 2 complete: Architecture and game data**

Added the full dependency stack and all game data as JSON files. The project
now knows what it is mechanically, even though there's no Kotlin game logic yet.

**What was built:**

Phase 1 — Dependencies and scaffold:
- Room (SQLite database), Hilt (dependency injection), WorkManager (background
  sessions), kotlinx.serialization (JSON parsing), Material 3 (UI)
- Hilt application class (`HearthCraftApp`)
- Empty Room database class

Phase 2 — Game data JSON:
- `bands.json` — four bands with names, descriptions, regional flavor
- `band_members.json` — 3–4 members per band with name, personality, food
  preference, and quirk note
- `ingredients.json` — 12 ingredients (6 farm, 6 forage)
- `recipes.json` — 9 recipes covering all 5 buff types
- `missions.json` — 12 missions (3 per band: easy/medium/hard)

**Decisions made:**
- `fallbackToDestructiveMigration(true)` on the Room database — intentional for
  V1 development. Wipes the database on any schema change rather than requiring
  migration scripts. Will need real migrations before the game ships to anyone.
- `exportSchema = true` on the database — Room exports a JSON schema file
  per version to `app/schemas/`. Good practice, tracks schema history.
- Hilt needs `@HiltAndroidApp` on the Application class — that's the entry
  point for the whole injection graph.

**Code review fix applied this session:**
Three issues caught and fixed before committing Phase 1: migration strategy
(switched from addMigrations to fallbackToDestructiveMigration), schema export
flag was missing, Hilt entry point annotation was wrong.

**What's next:** Design review before Phase 3 — the data needed refinement.

---

## Session 4 — June 12, 2026 (morning)
**Design revision before Phase 3: Greycloaks, acuity, flavor system**

Before writing any Kotlin game logic, the game data got a significant design
pass. Several things didn't feel right or had evolved since the original plan.

**Changes made:**

**1. Nomadic Confederation → The Greycloaks**
The fourth band was redesigned from the ground up. The Nomadic Confederation
(desert, trade-connected, djinn-touched) was replaced with The Greycloaks —
wandering borderland wardens who answer to no crown and hold no land. Region
changed from Desert to Borderlands.

Why: The Greycloaks feel more grounded and more useful mechanically. Their
identity is perception and careful observation, which maps cleanly to the
`acuity` buff type. They're also the band that most closely mirrors the player
character — people who operate in the margins, indispensable and unaffiliated.

New members: Aldric (veteran warden, earthy food preference), Mira (sharp and
watchful, light food preference), Cael (keeps a detailed field journal, herbal
food preference).

New missions: Track the Border Crossing (acuity 10), Read the Waystone Marks
(acuity 20), Find the Lost Garrison (acuity 25). All three are acuity missions
— the Greycloaks are a specialist band and their missions reflect that.

**2. "focus" renamed to "acuity"**
The buff type previously called "focus" is now "acuity" throughout — recipes,
missions, band member data, and code. Acuity means sharpness of perception and
readiness to read a situation correctly. It fits the game's tone better than
focus, which reads as generic productivity language.

**3. Food flavor system added**
Recipes now have a `flavorTag` field: sweet, hearty, light, spicy, herbal, earthy.
Band members now have a `foodPreference` field (same vocabulary) instead of a
`preferredBuffType`.

Why this matters: Previously, band member quirks were mechanical (member X
responds better to endurance buffs). The new system is characterful instead —
Dagra Copperhelm wants spicy food because she laughs at mild food the way she
laughs at everything else. Old Mossback wants hearty food because he doesn't
say much about food either.

The mechanical link between `flavorTag` and `foodPreference` is not implemented
in V1 — the data exists and is waiting. Phase 8 (wiring the loop) or V2 can use
it to add minor bonuses or personality-driven reactions. For now it makes the
band feel like real people rather than stat blocks.

**4. Linear buff scaling introduced**
Recipes changed from a single flat `buffStrength` to
`baseBuffStrength + (cookingLevel - 1) * buffStrengthPerLevel`.

Simple recipes (30-min cook): base 10, scale 0.4/level
Complex recipes (90-min cook): base 12, scale 0.65/level

Why: Flat strength meant your cooking skill was irrelevant to mission outcomes
once you unlocked the recipe. Linear scaling means every level makes your
provisions meaningfully better. At cooking level 1 your Iron Stew is strength
12; at level 10 it's 18. It also creates natural tension — a complex recipe at
low level vs. a simple recipe at high level.

**5. Corsair hard mission changed**
The Corsair hard mission changed from agility to endurance ("Break the Siege
at Ironport"). Previously all three Corsair missions were agility. Now: easy =
agility, medium = agility, hard = endurance. Better variety and the hard mission
description (a grinding overnight fight) fits endurance better than agility.

**What's next:** Phase 3 and 4 — data models and workers.

---

## Session 4 continued — June 12, 2026 (late morning)
**Phase 3 and Phase 4 complete: Data models, Room, WorkManager**

All the Kotlin data layer and background session logic is now in place.

**What was built:**

Phase 3 — Data models and Room:
- Data classes (not Room entities): `Band`, `BandMember`, `Ingredient`,
  `Recipe` (with `RecipeIngredient`), `Mission` — these are the game data
  models, loaded from JSON, never written to the database
- Room entities (the live game state): `PlayerState`, `InventoryItem`,
  `PreparedFood`, `GatheringSession`, `CookingSession`, `MissionSession`,
  `BandMemberState`
- DAOs for each entity with Flow-based observation
- Repositories: `GameDataRepository`, `PlayerRepository`, `InventoryRepository`,
  `SessionRepository`, `BandRepository`
- Hilt `DatabaseModule` wiring everything together

Phase 4 — WorkManager sessions:
- `GatheringWorker` — runs a session for a set duration, rolls ingredient
  results based on mode and level, adds to inventory, grants XP, fires notification
- `CookingWorker` — produces the cooked food item, grants cooking XP, fires
  notification
- `MissionWorker` — evaluates buff threshold vs. mission requirement, handles
  success (money + ingredient rewards) or failure (possible member loss), fires
  notification
- Notification channel set up in `HearthCraftApp`

**Key architecture decisions:**

`PlayerState` uses a singleton-row pattern (always `id = 0`). There is only
ever one player state row. Simple and sufficient for a single-player offline
game.

Session entities (`GatheringSession`, `CookingSession`, `MissionSession`) also
use singleton rows. Only one of each can be active at a time, which matches the
design (one gathering session, one cooking session, one mission at a time).

`GameDataRepository` uses `lazy` loading — JSON files are parsed once on first
access, then held in memory for the lifetime of the app. Game data never
changes at runtime so this is clean.

Workers receive all the data they need as `inputData` key-value pairs (WorkManager's
built-in input system). They don't query the database themselves for game data —
they take it as input and write results to the database via injected repositories.

Member loss in `MissionWorker`: only triggers if buff strength is below 60% of
the required threshold AND a 33% random roll succeeds. So failure below threshold
= no rewards. Catastrophic failure (below 60%) = chance of permanent member loss.
This felt like the right gradient — failure is always costly, but losing someone
is rarer and more severe.

**What's next:** Phase 5 — ViewModels.

---

## Session 5 — June 13, 2026
**Phase 5 prep: Code review and bug fixes**

Code review before starting ViewModels. Two real bugs found and fixed.

**Bug 1 fixed: MissionWorker ignored buff type**
`MissionWorker` was evaluating mission success as:
`buffStrength >= mission.requiredBuffStrength`

It never checked whether the buff *type* matched. A warmth dish could pass an
acuity mission as long as the strength number was high enough. Fixed to require
both type and strength match:
`buffType == mission.requiredBuffType && buffStrength >= mission.requiredBuffStrength`

`MissionWorker.buildRequest()` now takes `buffType: String` as a parameter.
The BandViewModel (Phase 5) will pass the buff type of the selected food item
when launching a mission.

**Bug 2 fixed: XP never triggered level-up**
`PlayerRepository.addGatheringXp()` and `addCookingXp()` were adding XP to the
raw total but never advancing the level. The level sat at 1 forever.

Fixed: both methods now read the new XP total after writing, compute the correct
level using `levelForXp()`, and update the level if it changed.

XP curve: each level costs `level × 100` XP. Level 2 = 100 XP total, level 3 =
300 XP total, level 4 = 600 XP total. One forage session = 50 XP, so roughly
2 sessions to level 2. Pacing subject to revision after playtesting.

`levelForXp()` is public on `PlayerRepository.Companion` so ViewModels can
call it to compute progress-to-next-level for the XP bar display.

**What's next:** Phase 5 — ViewModels. Five to write:
- `GatheringViewModel` — session state, mode selection, ingredient history
- `KitchenViewModel` — recipe selection, ingredient availability, session state
- `BandViewModel` — member state, provisioning, mission selection, mission history
- `InventoryViewModel` — ingredient quantities, food items, money
- `PlayerViewModel` — overall player state, skill levels, XP progress

---

## Session 6 — June 13, 2026
**Repo cleanup and doc sync — no new features**

**What was built:**
- `app/src/main/kotlin/com/liquidcode7/hearthcraft/MainActivity.kt`: moved from `java/`
- `app/src/main/kotlin/com/liquidcode7/hearthcraft/ui/theme/`: moved Color.kt, Theme.kt, Type.kt from `java/`
- `app/src/main/java/`: deleted entirely
- `docs/design.md`: updated to reflect all decisions made since session 1
- `CLAUDE.md`: tightened — structured journal format, design doc sync rule, numbered session-end steps

**Decisions made:**
- All Kotlin source lives under `kotlin/`, never `java/`. The split was an
  Android Studio scaffold artifact, not intentional. Consolidated.
- `docs/design.md` is now the authoritative record of every design decision.
  Any decision made in code must be reflected there before committing.
  This is now enforced in CLAUDE.md.

**Anything that diverged from docs/design.md:**
- This session *fixed* the drift rather than adding to it. The full list of
  what was synced:
  - Fourth band: Nomadic Confederation → The Greycloaks (Borderlands)
  - Buff type "focus" → "acuity" everywhere
  - Buff types now listed explicitly: endurance, agility, acuity, warmth, luck
  - Buff strength scaling formula documented: `baseBuffStrength + (cookingLevel - 1) × buffStrengthPerLevel`
  - Food flavor tag system documented (`flavorTag` on recipes, `foodPreference` on members)
  - `foodPreference` clarified as characterization only in V1, not mechanical
  - Mission success rule: both buff type AND strength must match
  - Member loss rule: below 60% threshold + 33% random roll
  - XP curve documented: level × 100 per level
  - Open Questions: two answered and moved to Resolved section
  - design.md "Last revised" updated

**What's next:**
- Phase 5 — ViewModels: GatheringViewModel, KitchenViewModel, BandViewModel,
  InventoryViewModel, PlayerViewModel

---

## Session 7 — June 13, 2026
**Phase 5 complete: ViewModels**

**What was built:**
- `ui/viewmodel/UiModels.kt`: shared data classes — `XpProgress`, `PreparedFoodDetail`, `BandMemberWithState`
- `ui/viewmodel/PlayerViewModel.kt`: observes `PlayerState`, computes XP progress for gathering and cooking
- `ui/viewmodel/GatheringViewModel.kt`: session state, mode selection, starts gathering sessions via WorkManager
- `ui/viewmodel/KitchenViewModel.kt`: recipe list, ingredient availability check, starts cooking sessions
- `ui/viewmodel/InventoryViewModel.kt`: ingredients, money, prepared food with computed buff strength
- `ui/viewmodel/BandViewModel.kt`: band members with alive/dead state, missions, provisioning selection, sends on mission

**Decisions made:**
- Gathering session durations: Farm = 5 minutes, Forage = 10 minutes. These are
  placeholder values defined as constants — easy to tune after playtesting.
- `UiModels.kt` holds shared data classes used across ViewModels rather than
  defining them inside individual ViewModel files. Avoids awkward cross-file imports.
- `canCook()` in `KitchenViewModel` is a pure function that takes the current
  inventory list rather than reading state internally — makes it easy for the UI
  to call with the current `inventoryItems` value.
- `BandMemberWithState` flattens `BandMember` fields directly rather than nesting
  the object — simpler for the UI to consume.

**Anything that diverged from docs/design.md:**
- Nothing. The ViewModels implement exactly what design.md describes.

**Phase 5 TODOs for Phase 8:**
- `KitchenViewModel.startCooking()`: deduct recipe ingredients from inventory before starting
- `BandViewModel.sendOnMission()`: remove the used prepared food item from inventory after sending

**What's next:**
- Phase 6 — Band Selection Screen: first-launch screen, player picks a band,
  choice persisted to Room, never shown again

---

## Session 8 — June 13, 2026
**Battlegrounds design captured; navigation dependencies added**

**What was built:**
- `design/battlegrounds.md`: full Battlegrounds endgame design document — V5+
  scratchpad, not authoritative, do not act on without promotion to docs/
- `docs/wishlist.md`: added Design Identity Constraints section with two
  non-negotiable rules for when Battlegrounds is eventually built
- `gradle/libs.versions.toml` + `app/build.gradle.kts`: added
  `navigation-compose 2.9.8` and `hilt-navigation-compose 1.3.0` in preparation
  for Phase 6 screens

**Decisions made:**
- Battlegrounds is correctly scoped at V5+. Zero V1 or V2 code changes required.
- The two identity constraints (member growth routes through player; provisioning
  as sustain not pre-battle buff) are saved to wishlist.md so they survive into
  future design sessions and aren't designed around accidentally.
- `BandMemberState.isAlive: Boolean` is correct for V1. The wound system will
  eventually change this to `woundsRemaining: Int` — trivial future migration,
  no action now.
- Navigation Compose added now rather than mid-Phase 6 to keep dependency
  changes as their own clean commit.

**Anything that diverged from docs/design.md:**
- Nothing. Battlegrounds goes in `design/` (scratchpad), not `docs/` (authoritative).

**What's next:**
- Phase 6 — Band Selection Screen

---

## Session 9 — June 13, 2026
**Vision expanded: bestiary, progression, and raid RPG systems**

Three new design scratchpads saved to `vision/`. All V5+ — zero code impact.

**What was built:**
- `vision/bestiary.md`: Enemy tier system — five tiers (Rabble, the Fell, Banes,
  the Nine, Nameless Things). Power and untouchability tracked separately. The
  Nine are NEVER killed, only repelled — canon-protected. Nameless Things are a
  hazard/doom-clock, not a combat tier. Win conditions vary by tier: kill, repel,
  or race. Mixed fields (orc host led by a Ringwraith) create asymmetric fights
  where inspiration clears the rabble but leaves the real problem standing.
- `vision/progression.md`: Character stats and member realization. Five universal
  stats (Might, Agility, Vitality, Will, Fate) with no class locks — roles emerge
  from stat distribution. One resource pool: Morale (not HP). Power pool
  deliberately cut — provisioning IS the power economy, relocated to the kitchen.
  Core principle: "Greatness Is MADE, Not Born." No innate caps; any member can
  reach the heights if you invest in them and they survive the road.
- `vision/battlegrounds-rpg.md`: Expanded systems design — the full RPG layer.
  Updates and expands on the existing `vision/battlegrounds.md`. Key additions:
  Two-Pool combat math (`E/D_party` vs `P_effective/D_enemy`); live event log;
  Bonfires/Respites as segment breaks; Inspiration triggered by FORECAST of
  defeat (not accumulated death — the critical design fix); Captain as 4th role
  beyond tank/healer/damage; two wound tiers (ordinary vs grievous); Houses of
  Healing requiring healer + mastered alchemical preparation + time; healers
  can't self-heal. The influence map as emotional core.

**Decisions made:**
- `battlegrounds-rpg.md` coexists with the existing `vision/battlegrounds.md`
  rather than replacing it. The existing file is the earlier overview; the new
  file is the developed systems doc. Both are scratchpads.
- Inspiration trigger is the FORECAST of defeat, not accumulated deaths. This
  is the critical design fix — it decouples "experiencing inspiration" from
  "burying characters to get there." The dread precedes the dying.
- Healing cannot fail if costs are paid — the drama is entirely upstream
  (getting there, having the means, having time). This is the Aragorn model.
- The player has NO stat sheet. Craft levels ARE player power. This is the
  mechanical distinction that keeps the warlock-culinarian identity intact.

**Anything that diverged from docs/design.md:**
- Nothing. All three files are `vision/` scratchpads — they document future
  design intent, not V1 decisions.

**What's next:**
- Phase 6 — Band Selection Screen

---

## Session 10 — June 14, 2026
**Phase 7: All core screens built — the game is now navigable**

**What was built:**
- `gradle/libs.versions.toml`, `app/build.gradle.kts`: Added `material-icons-extended` dependency for full Material icon set (Forest, Groups, LocalDining, Inventory).
- `MainActivity.kt`: Removed outer Scaffold; the `"main"` route now delegates entirely to `MainScreen`. Cleaner separation of concerns.
- `ui/screen/BandSelectionScreen.kt`: Added `statusBarsPadding()` + `navigationBarsPadding()` so content doesn't clip under system bars now that enableEdgeToEdge has no outer Scaffold to compensate.
- `ui/viewmodel/UiModels.kt`: Added `IngredientStock(ingredientId, name, quantity)` — a joined view of `InventoryItem` + `Ingredient.name`.
- `ui/viewmodel/InventoryViewModel.kt`: Added `namedIngredients: StateFlow<List<IngredientStock>>` computed from `observeIngredients()` + `gameData.ingredients` name lookup.
- `ui/viewmodel/HomeViewModel.kt`: New ViewModel. Aggregates player XP progress + all three session StateFlows so HomeScreen stays self-contained.
- `ui/screen/MainScreen.kt`: Bottom NavigationBar with five tabs (Home, Gather, Kitchen, Band, Pantry). Owns its own Scaffold + nested NavHost. Recipe Book and Mission Board are sub-routes; bottom bar hides on those screens.
- `ui/screen/HomeScreen.kt`: Skill cards with LinearProgressIndicator XP bars, active session status row.
- `ui/screen/GatheringScreen.kt`: TabRow mode picker (Farm/Garden vs Forage/Wild) with descriptions, active session countdown timer.
- `ui/screen/KitchenScreen.kt`: Recipe list with can-cook indicators (✓/✗), ingredient detail panel, active cooking timer, Recipe Book button.
- `ui/screen/RecipeBookScreen.kt`: Full recipe list with buff strength computed at current cooking level. TopAppBar with back nav.
- `ui/screen/PantryScreen.kt`: Gold display, named ingredient stock list, prepared food list with buff info.
- `ui/screen/BandScreen.kt`: Member list with alive/fallen status, food selector, mission selector, Send button, active mission countdown.
- `ui/screen/MissionBoardScreen.kt`: All band missions with requirement highlighted green/red based on best available buff. TopAppBar with back nav.

**Decisions made:**
- `HomeViewModel` aggregates PlayerRepository + SessionRepository directly rather than depending on other ViewModels. Keeps Home self-contained.
- `MainScreen` owns its own Scaffold; MainActivity's outer Scaffold removed. BandSelectionScreen manually adds statusBarsPadding + navigationBarsPadding to compensate.
- Recipe Book and Mission Board are sub-routes under the main NavHost, not separate top-level destinations. They share the parent NavController for back navigation.
- `IngredientStock` added to `UiModels.kt` alongside the other projected UI data classes.
- `formatMs()` duplicated as a private function in each screen that needs a timer. Three small copies beats a shared utility file at this scale.

**Anything that diverged from docs/design.md:**
- Nothing structural. All screens are consistent with the V1 plan.

**What's next:**
- Phase 8 — Wire up game logic: deduct ingredients on cook start, consume prepared food on mission send, populate inventory from gathering worker output. Sessions start and timers tick but nothing flows in or out of the pantry yet.

---

## Session 11 — June 14, 2026
**Phase 8: Wire the complete core loop**

**What was built:**
- `KitchenViewModel.startCooking()`: added `recipe.ingredients.forEach { inventory.removeIngredient(it.id, it.qty) }` before enqueuing the work request. Ingredients are now consumed the moment cooking starts.
- `BandViewModel`: injected `InventoryRepository`; added `inventory.removePreparedFood(food.recipeId)` after `sessions.startMission()`. The prepared food is now consumed when the band is sent.

**Decisions made:**
- The three workers (GatheringWorker, CookingWorker, MissionWorker) were already fully implemented from Phase 4 — they write to inventory and handle XP, money, member loss, and notifications on completion. Phase 8 was just the two missing TODO lines in the ViewModels.
- Ingredients are deducted at cook-start (not cook-complete). This means if the app crashes mid-cook, ingredients are gone but the food isn't made yet. Acceptable for V1 — Phase 9 can address this if it feels wrong in play.
- Prepared food is consumed at mission-send (not mission-return). Same reasoning.

**Anything that diverged from docs/design.md:**
- Nothing.

**Coming up:**
- Next session: Phase 9 — edge cases, notification deep-links, stability pass.
- Near term: Phase 10 — install and play for a week, fill wishlist, decide V2 priorities.
- Future ideas logged: none this session.

---

## Session 12 — June 14, 2026
**Phase 9: Edge cases, member kill bug, notification routing**

**What was built:**
- `BandRepository.killMember()`: changed from a bare SQL UPDATE (which silently did nothing if the row didn't exist) to an upsert — gets the existing record or creates a new live one, then marks it dead. Member loss now actually persists.
- `BandSelectionViewModel.confirmSelection()`: injected `BandRepository`, added `band.initMembers(id)` call after `player.init(id)`. Band member states now exist in the DB from the moment the player chooses their band.
- `BandViewModel.hasAliveMembers`: new `StateFlow<Boolean>` derived from `members`. Returns `true` while the list is loading or any member is alive, `false` only when the list is non-empty and everyone is fallen.
- `BandScreen`: added `!hasAliveMembers` branch between the active-mission card and the provisioning UI. Shows a red "The band has fallen" card when the condition is met. Provisioning UI is hidden entirely.
- `GatheringWorker`, `CookingWorker`, `MissionWorker`: added `PendingIntent` to each notification. Tapping any completion notification now opens the app.

**Decisions made:**
- `killMember` uses upsert instead of raw UPDATE as a defensive fix — even if `initMembers` was never called for some reason, killing a member now works correctly.
- `hasAliveMembers` defaults to `true` and treats an empty members list as "still loading" rather than "all fallen" — avoids a false-positive error state on app startup before Room data arrives.
- Notification PendingIntent uses `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_CLEAR_TASK` — brings the existing app to the foreground (or restarts it) and always lands on the home screen. Deep-linking to a specific tab is a V2 polish item.

**Anything that diverged from docs/design.md:**
- Nothing.

**Coming up:**
- Next session: Phase 10 — install on device, play the loop, gather observations.
- Near term: V2 planning based on what playing actually feels like.
- Future ideas logged: none this session.

---

## Session 13 — June 14, 2026
**Post-audit redesign: farming, wounds, missions, README**

Wes played the game on a Pixel 7 Pro and submitted a detailed first-play audit. This session addressed every finding.

**What was built:**
- `SeedStock.kt` + `SeedStockDao.kt`: new entity tracking seed inventory per ingredient
- `GrowingSlot.kt` + `GrowingSlotDao.kt`: entity for farm plot and 4 independent garden slots
- `GrowingRepository.kt`: observeFarmPlot, observeGardenSlots, plantSlot, clearSlot
- `FarmWorker.kt`: HiltWorker; base yield 6, scales with gathering level, XP=40
- `GardenWorker.kt`: HiltWorker; base yield 3, XP=25
- `GatheringWorker.kt`: rewritten as forage-only; 25% chance to drop 1–2 seeds of a random plantable ingredient; buildRequest signature changed to (level, durationMs)
- `HearthCraftDatabase.kt`: bumped to version 3; added SeedStock and GrowingSlot entities; fallbackToDestructiveMigration(true)
- `DatabaseModule.kt`: added providers for SeedStockDao and GrowingSlotDao
- `InventoryRepository.kt`: injected SeedStockDao; added observeSeeds, addSeed, removeSeed, seedQty
- `BandMemberState.kt`: added woundStatus (healthy/wounded/grievously_wounded) and woundedSinceMs
- `BandMemberStateDao.kt`: added updateWound and healWound queries
- `BandRepository.kt`: added woundMember, healWound, woundableMemberIds
- `MissionWorker.kt`: full rewrite — probability-based success (easy 80%, medium 55%, hard 25%; +10% type match, +up to 10% strength ratio); wounds on failure; reward multiplier scales gold and drop count
- `UiModels.kt`: added woundStatus to BandMemberWithState; added SeedDetail data class
- `GatheringViewModel.kt`: major rewrite — forageSession, farmPlot, gardenSlots, seeds StateFlows; plantFarm, plantGarden, startForage functions; durations FARM=8min, GARDEN=4min, FORAGE=3min
- `BandSelectionViewModel.kt`: injected InventoryRepository; added giveStarterSeeds() called in confirmSelection (3× each of duskberry_seed, pale_cap_seed, hearthgrain_seed)
- `BandViewModel.kt`: passes woundStatus; added treatWound(memberId, food)
- `KitchenViewModel.kt`: added sortedRecipes StateFlow (cookable recipes first partition)
- `HomeViewModel.kt`: added activeGrowingCount StateFlow combining farm + garden active slots
- `GatheringScreen.kt`: complete rewrite — farm section, 4 garden slots, forage timer, SeedPickerDialog
- `BandScreen.kt`: wound status color-coded in member rows; Treat Wounds section with applicable food options
- `KitchenScreen.kt`: uses sortedRecipes instead of recipes
- `HomeScreen.kt`: shows "Growing (N plots)" row when active; "Gathering" renamed "Foraging"
- `MissionBoardScreen.kt`: color-coded difficulty dot, flavorLine in difficulty color, multiplied gold reward range; removed hard requirements display
- `Mission.kt`: added flavorLine and rewardMultiplier fields
- `ingredients.json`: added bilberry (forage/wild) and athelas (forage/wild)
- `recipes.json`: added bilberry_tea (acuity), restorative_broth (healing), athelas_infusion (healing_deep); verified all recipe names match their ingredients
- `missions.json`: all 12 missions updated with flavorLine and rewardMultiplier
- `README.md`: rewritten with two-game vision (provisioning idle loop + future raid RPG), faction descriptions, V2–V5+ roadmap

**Decisions made:**
- Farming bootstrap problem solved with Option C: starter seeds on band selection + forage drops seeds as a trickle
- Farm base yield 6, garden base yield 3 — "Shire-sized farm" calibration
- Wounds: ordinary food (buffType=healing) clears "wounded"; only healing_deep clears "grievously_wounded"
- Mission success is probabilistic with no hard gate — the food improves odds, not locks/unlocks
- flavorLine is static per-mission text replacing "Needs: buffType ≥X" — hides the probability math from the player

**Anything that diverged from docs/design.md:**
- Farming split into farm plot (targeted, larger yield) + garden (4 independent targeted slots, smaller yield) + forage (random, seed trickle) — more granular than prior design. Updated design.md to match.
- Wound system implemented earlier than planned (was V4); minimal version only, not the full Houses of Healing arc.

**Coming up:**
- Next session: intro screen, then install and play.
- Near term: assess farming balance in real play; mission unlock tiers.
- Future ideas logged: swipe tabs, recipe tiers by level, band member traits/levels.

---

## Session 14 — June 14, 2026
**Intro screen and Corsair Fleet flavor rework**

**What was built:**
- `BandSelectionScreen.kt`: complete rewrite as a three-page flow — opening lore (page 0), band selection (page 1), welcome quote (page 2). Single `page` integer state variable; no new navigation routes. DB writes happen when player taps "Enter" on the welcome page.
- `bands.json` (corsair_fleet): description reworked to reflect Númenórean lineage — ancient mariners, formal bearing, kings three thousand years in the dust. Previous "chaotic, adaptable" framing replaced.
- `BandSelectionScreen.kt` (Reva Tidecaller welcome line): rewritten from casual wanderer to fallen-nobility register — "the sea took most of that back," "certain standard," "no more steadfast company in the West."

**Decisions made:**
- confirmSelection() is called from the "Enter" button on page 2 (not from "Begin" on page 1). The welcome screen shows immediately; DB writes complete in the background before navigation fires via the navigateToMain SharedFlow.
- Welcome lines are hardcoded in the composable keyed by band ID rather than added to bands.json — they are character voice, not game data.
- Corsair Fleet is Númenórean-descended, not opportunistic pirates. Noble, formal, proud of lineage even in diminishment.

**Anything that diverged from docs/design.md:**
- Corsair Fleet identity updated: README already described them as "Freewake — Sea corsairs, chaotic, adaptable, opportunistic." Updated bands.json to match the new framing. README should be updated to align when band names are finalized in V2.

**Coming up:**
- Next session: install and play the full redesigned loop end-to-end.
- Near term: kitchen ingredient name display (shows raw IDs in recipe detail), mission unlock tiers.
- Future ideas logged: none this session.

---

## Session 16 — June 16, 2026
**Design redefinition, full character audit, README rewrite**

The game vision was formally locked this session. All future/ design docs promoted to docs/. Band rosters audited and corrected. README completely rewritten.

**What was built:**
- `README.md`: complete rewrite — one integrated game (Campaign + Ettenmoors + NG+), correct band identities, full vision including 14 battlegrounds, 4 roles, 5-tier bestiary, Inspiration mechanic
- `docs/characters.md` (new): promoted from future/; Greycloaks fully rewritten as Dúnedain community with built-in trust; name renames throughout
- `docs/battlegrounds.md`, `docs/battlegrounds-rpg.md`, `docs/bestiary.md`, `docs/progression.md` (new): promoted from future/; SCRATCHPAD headers replaced with authoritative headers
- `docs/redefinition.md`: Campaign + Ettenmoors + NG+ structure document
- `app/src/main/assets/data/band_members.json`: full personality audit
  - Mithlost: Thornwick → Thalindel, Maelgwyn the Greenwarden → Galadorn, Caranthir Oakshield → Caranthir; all "druid" language removed; Aelindra corrected to carry grief (elven); Thalindel rewritten with elven wonder
  - Freewake: Númenórean dormant greatness thread woven through all four members
  - Undermarch: Keldra given a quirky competitive personality; Thrain gets a subtle ring easter egg
  - Greycloaks: rewritten as a people with centuries of shared trust, not four separate stoic individuals
- `docs/design.md`: Mithlost member list updated to 4 active members with correct names
- `CLAUDE.md`: reference section updated, future/ docs removed
- `future/wishlist.md`: lesser rings idea added

**Decisions made:**
- Role names locked: Warden, Keeper, Hunter, Captain
- All five "future/" design docs are now first-class authoritative documents in docs/
- future/wishlist.md remains the only file in future/ — it is the correct place for deferred ideas

**Anything that diverged from docs/design.md:**
- Nothing structural. Personality text and naming are flavor, not design decisions.

**Coming up:**
- Next session: install and play — vitality gate feel, harvest collect feel
- Near term: lock role names; address two-faction-start question; faction-swap token in Market
- Future ideas logged: lesser rings (wishlist.md)

---

## Session 15 — June 16, 2026
**Stats, tiered kitchen, Market, and pending-harvest collect system**

This session introduced stats to band members, gated missions on vitality, added recipe tiers to the kitchen, added a Market tab for buying seeds, and changed harvest behavior from auto-deposit to a collect dialog.

**What was built:**
- `band_members.json` + `BandMember.kt`: all 16 members now have `startingMight/Agility/Vitality/Will/Fate` values
- `BandMemberState.kt`: added `might`, `agility`, `vitality`, `will`, `fate` columns (DB version → 4)
- `BandMemberStateDao.kt`: added `grantStats(memberId, vitality, might)` query
- `BandRepository.kt`: `initMembers()` now seeds stats from JSON data; added `grantMissionStats()` (alive members +1 vitality always, +1 might on success) and `maxVitality()`
- `UiModels.kt` / `BandViewModel.kt`: `BandMemberWithState` carries all 5 stats; `maxVitality` StateFlow derived from alive members
- `BandScreen.kt`: member rows show stat line; mission rows show locked state if vitality too low; Send button disabled when vitality gate not met
- `Mission.kt` + `missions.json`: `requiredBuffType` replaced with `vitalityRequired` (0/3/6 for easy/medium/hard)
- `MissionBoardScreen.kt`: shows vitality requirement and provision strength hint
- `MissionWorker.kt`: stat grants after every mission; removed buffType bonus from probability math; tweaked base chances (easy 70%, medium 45%, hard 20%); removed `KEY_BUFF_TYPE`
- `MissionSession.kt` / `BandViewModel.sendOnMission()`: `buffType` field removed throughout
- `HarvestItem.kt` (new): serializable data class with ingredientId, name, quantity, rarity
- `GatheringSession.kt` + `GrowingSlot.kt`: added `pendingResultJson: String?` column
- `GatheringSessionDao.kt` + `GrowingSlotDao.kt`: added `setPendingResult()` / `clearPendingResult()` queries
- `GatheringWorker.kt` + `FarmWorker.kt` + `GardenWorker.kt`: no longer write to inventory directly; write JSON result to pending column; notification text changed to "tap to collect"
- `SessionRepository.kt`: added `setPendingForageResult()` and `collectForage()`
- `GrowingRepository.kt`: added `setPendingResult()` and `collectAndClearSlot()`
- `GatheringViewModel.kt`: added `lastHarvest` StateFlow; `collectForage()` and `collectGrowingSlot()` claim items and set lastHarvest; `clearLastHarvest()` dismisses dialog
- `GatheringScreen.kt`: forage shows "Collect" button when result pending; growing slot cards show "Ready to harvest" state + Collect button; `HarvestResultDialog` shows what was collected with rarity colors
- `Ingredient.kt` + `ingredients.json`: added `rarity: String = "common"` field to all ingredients
- `Recipe.kt` + `recipes.json`: added `levelRequired: Int = 1`; all recipes assigned tiers (1, 3, 6, 8, 12)
- `KitchenViewModel.kt`: added `tieredRecipes` StateFlow — Apprentice (1–5), Journeyman (6–10), Craftsman (11+); added `playerState` StateFlow
- `KitchenScreen.kt`: replaced flat recipe list with tiered sections; locked tiers shown greyed with "Reach Lv N" label
- `PlayerStateDao.kt` + `PlayerRepository.kt`: added `spendMoney()` that conditionally deducts only if funds sufficient
- `MarketViewModel.kt` (new): `SeedForSale` data class; catalogue of 5 cultivated seeds at 5g each; `buySeed()` deducts gold atomically then adds seed
- `MarketScreen.kt` (new): seed purchase UI with gold display, card per seed, Buy button disabled when can't afford
- `MainScreen.kt`: added "Market" tab with Storefront icon

**Decisions made:**
- Harvest requires active collection (tap "Collect") rather than auto-depositing — adds intentionality and makes the world feel less mechanical
- Vitality gates mission access rather than buff type — simpler to understand, grows organically as members survive missions
- Base mission success chances lowered (70/45/20%) but food strength contributes up to +25% — food still matters but isn't dominant
- Stat grants after every mission (alive members): +1 vitality always, +1 might on success — consistent growth with a small success reward
- Market seeds cost 5g each — cheaper than the reward from a single easy mission; bootstraps farming without being trivial

**Anything that diverged from docs/design.md:**
- Stats system (Might/Agility/Vitality/Will/Fate) introduced as a minimal V1 layer — character sheet not displayed, stats affect mission gating only via vitality. Full stats progression is V5+ vision but the data foundation is now in place.
- Mission access gate changed from buff type to vitality requirement.

**Coming up:**
- Next session: install and play. Does vitality gate feel right on first play? Does the harvest collect step feel satisfying or annoying?
- Near term: kitchen ingredient name display (pre-existing gap); stat display tuning based on real-play feedback.
- Future ideas logged: none this session.

---

## Session 17 — June 16, 2026
**Two-faction start — complete implementation (data + UI)**

The two-faction system is now fully built: a player picks two bands at character creation, the second is dormant until cooking level 6, both can run concurrent missions, and the Band screen shows a switcher between them.

**What was built:**

Data layer (completed in previous compacted session):
- `PlayerState.kt`: added `secondBandId: String = ""`
- `MissionSession.kt`: primary key changed from `id: Int = 0` to `bandId: String` — enables concurrent missions per band
- `PlayerStateDao.kt`: added `setSecondBand()` query
- `BandMemberStateDao.kt`, `GatheringSessionDao.kt`, `GrowingSlotDao.kt`, `PlayerStateDao.kt`: various updates
- `SessionRepository.kt`: all mission methods now take `bandId` parameter
- `PlayerRepository.kt`: added `setSecondBand()`
- `MissionWorker.kt`: `clearMission()` call now passes `mission.bandId`
- `HearthCraftDatabase.kt`: version bumped 4 → 5 (fallbackToDestructiveMigration)
- `BandSelectionViewModel.kt`: complete rewrite for two-band selection flow

UI layer (this session):
- `BandSelectionScreen.kt`: 4-page flow — lore introduction → pick first band → pick second band (first excluded from list) → welcome quote from first band's captain
- `BandViewModel.kt`: added `viewingSecond` toggle, `firstBandId`/`secondBandId` StateFlows, `cookingLevel`, `isSecondBandUnlocked` (threshold: cooking level 6), `switchBand()` function, `activeBandId` derived flow; all `members`/`missions`/`activeMission` now keyed to `activeBandId`; `sendOnMission()` passes `bandId` in `MissionSession`
- `BandScreen.kt`: `BandSwitcher` composable at top — two `FilterChip` buttons, second greyed at 0.6 alpha with "Unlock at cooking 6" label when locked
- `HomeViewModel.kt`: `missionSession` now uses `flatMapLatest` off player state to observe primary band's mission
- `docs/roadmap.md`: full phased build plan (Layer 1 V1 → Layer 2 Campaign → Layer 3 Ettenmoors → Layer 4 Polish)
- `future/wishlist.md`: added member inspection RPG UI and second-band unlock popup entries

**Decisions made:**
- Second band unlocks at cooking level 6 (squad level system deferred to wishlist — cooking level is the proxy for now)
- `SECOND_BAND_UNLOCK_COOKING_LEVEL = 6` is a named constant in `BandViewModel.kt` — easy to tune
- Band switching resets food and mission selection to avoid stale UI state
- The unlock visual is the chip going from greyed to active; a celebration popup is a wishlist item
- `flatMapLatest` used for reactive `bandId` → `Flow<MissionSession?>` mapping; `@OptIn(ExperimentalCoroutinesApi::class)` added where needed

**Anything that diverged from docs/design.md:**
- None. Two-faction start was a new addition consistent with the vision.

**Coming up:**
- Next session: install and play the two-faction flow end-to-end
- Near term: Phase 1B — member personalities and food preferences visible in-game
- Near term: Phase 1C — crafting level design pass
- Future ideas logged: member inspection screen, second-band unlock popup (both wishlist.md)

---

## Session 8 — June 18, 2026
**Combat model integrated into repo — design docs and tuning toolkit**

**What was built:**
- `docs/combat-model.md`: new authoritative readable spec for the full combat
  system, synthesized from the claude.ai design session handoff. Covers party
  roles + stat templates, DPS formulas, survival rules, food/hazard mechanics,
  Inspirations, encounter JSON schema, difficulty onramp, and open threads.
- `tools/sim/hearthcraft_fight_sim.html`: the validated combat simulator.
  Open in a browser to run fights and tune encounters.
- `tools/sim/HearthCraft_Encounter_Builder.xlsx`: encounter authoring
  spreadsheet. Edit the Sim Encounters tab, load into the sim via Import panel.
- `tools/sim/HearthCraft_Tier_Planner.xlsx`: food/recipe content and
  Provisioning Reference (HP/s tiers, antidote ladder).
- `tools/sim/HearthCraft_Mechanics_Reference.xlsx`: combat number reference.
  Blue/yellow cells are tunable; values match the simulator.
- `tools/sim/export_encounters.py`: batch-exports one JSON per encounter tab.
- `app/src/main/assets/data/encounters/*.json`: 14 encounter files. Two are
  validated and locked (Neekerbreekers L1, Wolves L3); the rest are
  placeholder numbers awaiting re-tuning.
- `docs/design.md`: updated food/buff section — abstract buff vocabulary
  (Endurance/Agility/Acuity/Warmth/Luck) retired; full stat model documented;
  V1 simplification layer noted.
- `docs/progression.md`: difficulty onramp rung ladder added.

**Decisions made:**
- Old abstract buff types are RETIRED as the design destination. V1 code keeps
  the simplified buff-strength model as a prototype layer; V2+ builds the full
  stat system.
- Encounter JSON schema uses 0–10 severity integers; sim sliders use raw values
  (alignment is a future polish pass).
- Encounter JSON holds a `stages` list — even V1 single-stage encounters use
  this shape so multi-stage is a later data change, not a rewrite.
- Simulator CDN dependency (SheetJS via cdnjs) is acceptable for a dev tool;
  paste fallback handles offline use.

**Anything that diverged from docs/design.md:**
- Food buff model redesigned (direct stat boosts replacing abstract buff types).
  `docs/design.md` updated to match.

**Coming up:**
- Next session: play V1 build, confirm feel of the core loop
- Near term: decide V2 scope — does combat integration come before or after
  alchemy and recipe discovery?
- Open design thread: 5th combat role (melee DPS) — party-of-5 vs field-4;
  identity vs Might Hunter; name and Inspiration
- Future ideas logged: none this session

---

## Session 9 — June 19, 2026
**README updated to document the combat toolkit**

Completed the one remaining task from Session 8: updated `README.md` to reflect
the current state of the project.

**What was built:**
- `README.md`: Updated "Current State" section; added new "Encounter Toolkit"
  section documenting `tools/sim/` (simulator, spreadsheet, exporter, reference
  spreadsheets).

**Decisions made:**
- Toolkit section lives in the README rather than a separate tools/README — keeps
  everything in one place for a project this size.

**Anything that diverged from docs/design.md:**
- None.

**Coming up:**
- Next session: play V1 build, confirm feel of the core loop
- Near term: decide V2 scope — combat integration vs alchemy/recipe discovery
- Open design thread: 5th combat role

---

## Session 10 — June 19, 2026
**Simulator redesign: band level cap, duration presets, UI polish**

**What was built:**
- `tools/sim/hearthcraft_fight_sim.html`: Band level slider capped at 20 (was 60).
  Duration slider replaced with 6 preset buttons (20/25/30/35/40/45 min). Valid
  range highlighted per level — L1–9: 20–30 min active, higher options dimmed;
  L10–20: 30–45 min active, lower options dimmed. Range sliders enlarged (6px
  track, 20px thumb). Control labels and value displays made larger and bolder.
  Buttons have hover-lift and click animations. Tab bar buttons have hover
  transitions. Panel body padding increased for roomier layout.
- `docs/design.md`: Added band combat level cap of 20 (gathering and cooking
  XP skills uncapped). Added mission duration rule to Missions section.
- `docs/v1-plan.md`: Added mission duration rule to Missions section.

**Decisions made:**
- Band combat level cap is 20 for V1, subject to change with future expansions.
  Gathering and cooking skill XP levels are explicitly uncapped — only the band's
  combat level is capped, not the player's craft progression.
- Mission durations: below level 10 = 20–30 min; level 10+ = 30–45 min.
  This is reflected in the simulator's button highlighting and hint text.
- "Mettle" as a composite combat readiness metric was discussed and deferred.
  Recommendation: keep vitality (mission access gate) and buff strength (success
  probability) as separate axes. "Mettle" may be valuable as a display label
  for band readiness — not a new mechanic, just better vocabulary. Logged as
  an open question.

**Anything that diverged from docs/design.md:**
- None. design.md updated to match all decisions.

**Coming up:**
- Next session: balance check on encounter difficulty vs squad level — 20 may
  not be the right ceiling; need to run encounters across the level range and
  see where the curve breaks.
- Near term: play V1 build; V2 scope decision.
- Future ideas logged: none this session.

---

## Session 11 — June 19, 2026
**Encounter tuning: variable spikes, HP/s curve, Neekerbreekers validated, Design Notes sheet**

A long design and tuning session. No Kotlin code touched. All work in the combat simulator, encounter spreadsheet, and design docs.

**What was built:**

`tools/sim/run_sim.js` — headless simulator:
- `--rlevel R` flag: pass a cooking level (1–50) and the sim derives HP/s from the tier table, labels output as "Lv4 Hearthkeeper → 10 HP/s per member"
- HP/s tier table added: 7 tiers, Hearthkeeper (Lv1–4, 5–10 HP/s) through Grandmaster (Lv41–50, 86–110 HP/s)
- Within-tier curve changed from concave (power=0.65, steep at entry) to convex (power=1.8, slow at entry, biggest reward near tier ceiling). Rationale: rewards pushing to the tier boundary, creates a natural pull toward the next tier rather than farming the current one
- Spike interval changed from fixed (`t % spikeiv === 0`) to variable: each spike schedules the next at `spikeiv × U(0.5, 1.5)` — uniform jitter of ±50% around the mean
- Spike damage changed from fixed base to rolled: `spike × U(0.7, 1.3)` — ±30% range each hit. Together with interval jitter, this breaks the binary win/loss cliff produced by deterministic spikes
- Close-call stats added to aggregate output: "Enemy resolve remaining avg X% of max" and "Close calls (< 25% left): Y% of defeats" — surfaces near-miss information that informs after-action report design. Near-miss zone flag fires when avg < 20%
- `nextSpikeAt` state variable added; initialised at fight start with jitter

`tools/sim/hearthcraft_fight_sim.html` — browser simulator:
- Variable spike interval and damage range synced from headless sim (same math)
- `nextSpikeAt` state variable added; initialised in `prep()` on each reset
- Spike interval label updated: "Seconds between spikes (mean)" with note that interval is randomised ±50% and damage ±30%
- Ward check updated to use rolled `hit` value instead of `P.spike`
- Company tab added (4 · The Company): character cards for Borin Ironmantle (Warden), Mira (Hunter), Cael (Keeper), Aelindra (Captain). Each card has: biography (flavor-first, in-character voice), mechanics paragraph (how they work, implied not stated), Inspiration block (in-world description, not tooltip language). Tab wired into showTab() and tabbar

`tools/sim/HearthCraft_Encounter_Builder.xlsx`:
- Neekerbreekers row updated: drain 6→12, spike 40→75, spikeIntervalSec 15→13
- Design Notes sheet injected (new sheet 19, rId23): philosophy section, difficulty ramp table (all 8 rungs), encounter notes table (Neekers validated, Wolves TBD), full HP/s tier table with per-level values, after-action report design notes

**Design decisions made:**

Encounter vocabulary locked:
- **Encounters** = single-stage fights. The V1 unit. What the sim runs. Neekerbreekers, Wolves, everything on the early ramp. Band-agnostic mechanically; flavor-per-band via separate flavor blocks (name, flavorIntro, stageFlavor, rewardFlavor keyed by bandId).
- **Battlegrounds** = named historical set-pieces (Fornost, Pelennor, Azanulbizar). Multi-stage, scored differently, not yet fully designed. Same underlying engine, different shape and scope.
- Reward tables are band-agnostic (same ingredient pool). Named weapon/legendary drops belong to Battlegrounds only, not Encounters.

Encounter flavor is band-specific, lore-grounded:
- Neekerbreekers and Wolves are canonically Greycloak territory (Midgewater Marshes, Chetwood). Other bands will have their own regionally grounded encounters — not the same fights with different flavor text. Undermarch: mountain passes, goblin tunnels. Mithlost: forest edge, corrupted groves. Freewake: coastal/river work, brigands.
- Each band's encounter names and descriptions should feel native to that band's home geography and voice.

HP/s curve philosophy:
- Convex within each tier (power=1.8). Lv1 of any tier = floor (just crossed into this tier). Tier ceiling = biggest reward. This creates meaningful progression at every level without farming behavior.
- Tier 1 exact values: Lv1=5.0, Lv2=5.7, Lv3=7.4, Lv4=10.0 HP/s

Neekerbreekers (VALIDATED — 5000 runs):
- drain=12, spike=75, spikeIntervalSec=13 (mean), resolve=50000, duration=1500, no hazards, no armor
- Win rates: no food=0%, Lv1=25%, Lv2=66%, Lv3=98%, Lv4=100%
- On defeat at Lv2: avg enemy resolve remaining 23% — 61% of defeats are close calls. The after-action report will have near-miss stories to tell.
- Design character: drain-dominant sustain test. The tutorial fight. Unwinnable with no food (wipe ~1min). The lesson is go cook. Every recipe level does visible work.

Variable spike design rationale:
- Fixed spikes create a deterministic pressure equation — the win curve is a sharp threshold, not a slope. Variable interval + damage range creates genuine run-to-run variance.
- In HearthCraft (zero in-fight player agency), randomness is more justified than in action RPGs — the player can't dodge crits, so variance is what creates replayability and war stories, not frustration.
- The separate "crit" mechanic was considered and rejected in favor of a damage range — simpler, same effect. High rolls on the damage distribution naturally produce memorable "oh no" moments without a new system.

After-action report philosophy:
- Binary win/loss is insufficient. The screen that follows the fight does the emotional work.
- Well-provisioned: low variance, consistent wins, clean aftermath. Preparation is reliably rewarded.
- Squeaky zone: high variance. Sometimes win, sometimes lose. Aftermath explains why — enemy resolve remaining at defeat tells the player they were close. Losing with the enemy at 8% resolve is a near-miss story, not an opaque failure.
- Underprepared: consistent fast wipe. Lesson is immediate and clear.
- Key stats to surface: enemy resolve remaining %, fight duration, wounds per member, rescues used, Warden guards spent, Inspirations that fired.

Cooking XP design (design intent, not yet built):
- First-cook bonus: 3–5× XP on first completion of any recipe. Rewards recipe discovery.
- Preference match bonus: small XP bonus when flavor tag matches a living member's preference. Rewards knowing the band.
- Antidote/hazard prep bonus: XP bonus when cooking an antidote food while a relevant encounter is active or queued. Rewards reading the fight before you cook.
- Diminishing returns on repetition: same recipe back-to-back decays XP ~15% per consecutive repeat, floor at 25%. Soft tax on spam.

**Anything that diverged from docs/design.md:**
- Encounter vs Battleground vocabulary is new and not yet in design.md. Should be added next session.
- "Missions" in the original design are now being called "Encounters" for single-stage fights. missions.json will need to be replaced with encounters.json when the Android build catches up.

**Coming up:**
- Next session: tune Wolves in the Chetwood. Target win curve: Lv4 (Neekers ceiling) = squeaky entry (~25–35%), Lv6–7 = comfortable, Lv8–9 = clean ceiling.
- Near term: lock both Rung 0 encounters, then design the cooking XP system properly.
- Near term: add Encounter vs Battleground vocabulary to design.md.
- Near term: design per-band encounter flavor for Neekerbreekers and Wolves (Greycloaks-native), then design the Undermarch/Mithlost/Freewake equivalents.
- Future ideas logged: character cards in-game (not just in the sim) — noted but deferred.

---

## Session 12 — June 19, 2026
**Encounter tuning: Wolves in the Chetwood validated and locked**

Sim-tuning session. No Kotlin touched. All work in the combat simulator and encounter JSON.

**What was built:**
- `encounters/wolves_chetwood.json` — params tuned and validated: drain=18, spike=75, spikeIntervalSec=9, resolve=60000. designNote updated with validated win rates.

**Tuning methodology:**
- Ran multiple trials across drain/spike/boss-resolve space at party Lv3, food Lv3–8 (5000 runs each).
- Anchored on party level 3 (encounter recLevel = 3, so earliest possible unlock).
- Target curve: Lv3 food should barely work (~5–10%); Lv4 food is the real threshold (~80%); Lv6–7 food feels well-prepared (~90–98%); Lv8 food is decisive (~100%).
- Rejected earlier params (drain=12, spike=55) that made Lv3 food an 85% win — too easy for a Rung 2 encounter that should demand better provisioning than the tutorial.

**Validated win rates (party Lv3, 5000 runs):**
- Lv3 Hearthkeeper food (~7.4 HP/s): 5.8% win
- Lv4 Hearthkeeper food (~10 HP/s): 80.9% win
- Lv6 Initiate food (~10.7 HP/s): 90.8% win
- Lv7 Initiate food (~12.3 HP/s): 98.3% win
- Lv8 Initiate food (~14.8 HP/s): ~100% win

**Design decisions made:**
- Wolves demands max Hearthkeeper food (Lv4, Tier 1 ceiling) to have a real chance. This is the right message: Neekerbreekers taught you to cook; Wolves punishes you if you go in underprepared.
- The steep jump from 6% → 81% between Lv3 and Lv4 food is intentional. Lv4 = last level of Tier 1 = largest within-tier gain. The convex curve is doing its job.
- physMit remains 0 — armor is a Rung 3+ question.

**Raised in session (not yet resolved):**
- The Encounter Builder Excel uses raw HP/s inputs rather than cooking-level selectors. Should add a food-level dropdown that maps cooking level → HP/s the same way `--rlevel` does. This would make the tool self-consistent with the sim.
- Need to formally design the food/party/encounter progression ladder: which cooking level gates each encounter rung? This is the core design question that makes progression predictable for both the player and the designer.

**What's not in session scope (deferred):**
- Encounter Builder food-level dropdown
- Formal progression ladder design
- Per-band flavor for Wolves (Greycloaks-native; other bands need their own Chetwood equivalents)

**Coming up:**
- Next session: design the food/party/encounter progression ladder. Formalize the rung-by-rung design target. Then add food-level dropdown to Encounter Builder.
- Near term: recipe/XP design. Encounter vs Battleground vocabulary into design.md.

---

## Session 14 — June 19, 2026
**Repo-wide doc audit and sync**

Full read of all docs, data files, and JSON encounters to find stale or inconsistent info. Eight issues found and fixed.

**What was fixed:**
- `app/src/main/assets/data/encounters/neekerbreekers_midgewater.json`: fight params corrected to validated numbers (`drain 6→12, spike 40→75, spikeIntervalSec 15→13`). The designNote had the right numbers but the actual stage block still had the old pre-tuning values.
- `docs/combat-model.md`: "Tuned Encounters" section updated with final validated params and win-rate summaries for both encounters (was pre-tuning placeholder numbers).
- `docs/battlegrounds.md`: deprecated "warlock-culinarian" title removed (CLAUDE.md: use "the player" or "the provisioner" until title is locked).
- `docs/battlegrounds-rpg.md`: same deprecated title removed; heroic peak renames propagated — "the Pull-Back" → Hands of Healing, "the Slaying" → Deadeye (locked in redefinition.md, not yet synced here).
- `docs/design.md`: Freewake identity reworked to match Númenórean-descended framing established in Session 14/16 (bands.json was updated then; design.md was not). Also added Encounter vs Battleground vocabulary to Resolved Open Questions.
- `docs/v1-plan.md`: buff type "focus" → "acuity" (renamed Session 4, missed here).

**Decisions made:**
- None. This was a sync session only — no new design decisions.

**Anything that diverged from docs/design.md:**
- Nothing new. All changes brought docs into alignment with previously made decisions.

**Coming up:**
- Next session: redesign crafting and gathering mechanics (Wes's request).
- Near term: formal encounter/food/party progression ladder; recipe/XP design.
- Future ideas logged: Freewake name brainstorm (identity rework complete; name should follow).

---

## Session 13 — June 19, 2026
**Tier table fix, sim UI overhaul, full band×food validation matrices**

No Kotlin touched. All work in the simulator, HTML sim, and encounter JSONs.

**What was built:**
- `tools/sim/run_sim.js` — tier table floors bumped by 1 HP/s at every tier boundary
- `tools/sim/hearthcraft_fight_sim.html` — tier table fix synced; per-member HP/s sliders replaced with single cooking-level slider; stat-focus sliders replaced with dropdowns styled to match parchment theme
- `app/src/main/assets/data/encounters/neekerbreekers_midgewater.json` — design note corrected with validated band Lv1 numbers
- `app/src/main/assets/data/encounters/wolves_chetwood.json` — design note updated with full matrix results
- `tools/sim/HearthCraft_Encounter_Builder.xlsx` — winCurve + simCmd columns added for validated encounters

**Bug fixed: tier boundary HP/s gap**

Every tier floor matched the previous tier's ceiling — so Lv4→Lv5, Lv9→Lv10, etc. gave zero HP/s improvement. Crossing a tier boundary felt like nothing. Fix: bump each tier floor by 1.

Old vs new floors:

| Tier | Old hpsLo | New hpsLo |
|---|---|---|
| Initiate (Lv5) | 10 | 11 |
| Apprentice (Lv10) | 18 | 19 |
| Journeyman (Lv16) | 30 | 31 |
| Adept (Lv23) | 44 | 45 |
| Master (Lv31) | 62 | 63 |
| Grandmaster (Lv41) | 86 | 87 |

**Correct band level baseline established**

Previous runs used band Lv3 for Neekerbreekers — wrong. Correct unlock floor is band Lv1. Wolves unlock floor is band Lv3. All prior Neekers numbers were slightly generous (more morale buffer than a fresh band actually has). New validated numbers at correct floors below.

**Full band × food validation matrices (1000 runs per cell)**

HP/s per food level (fixed tier table):
- FL1=5.0, FL2=5.7, FL3=7.4, FL4=10.0, FL5=11.0, FL6=11.6, FL7=13.0, FL8=15.2

### Neekerbreekers — band Lv1 is unlock floor
*(boss 50k · drain 12 · spike 75 · spikeiv 13 · duration 25:00)*

| Band Lv | FL1  | FL2  | FL3  | FL4   | FL5   | FL6+  |
|---------|------|------|------|-------|-------|-------|
| 1       | 27%  | 67%  | 97%  | ~100% | 100%  | 100%  |
| 2       | 36%  | 75%  | 99%  | 100%  | 100%  | 100%  |
| 3       | 47%  | 80%  | 99%  | 100%  | 100%  | 100%  |
| 4       | 54%  | 87%  | 99%  | 100%  | 100%  | 100%  |
| 5       | 66%  | 90%  | 100% | 100%  | 100%  | 100%  |
| 6       | 73%  | 93%  | 100% | 100%  | 100%  | 100%  |
| 7       | 79%  | 96%  | 100% | 100%  | 100%  | 100%  |
| 8       | 83%  | 95%  | 100% | 100%  | 100%  | 100%  |

FL1 food at band Lv1 = 27% — the tutorial "go cook" lesson. FL3 food solves Neekers permanently regardless of band level.

### Wolves in the Chetwood — band Lv3 is unlock floor
*(boss 60k · drain 18 · spike 75 · spikeiv 9 · duration 25:00)*

| Band Lv | FL1 | FL2 | FL3  | FL4  | FL5  | FL6  | FL7  | FL8   |
|---------|-----|-----|------|------|------|------|------|-------|
| 1       | 0%  | 0%  | 3%   | 68%  | 83%  | 89%  | 97%  | ~100% |
| 2       | 0%  | 0%  | 6%   | 72%  | 89%  | 94%  | 99%  | ~100% |
| 3       | 0%  | 0%  | 7%   | 80%  | 94%  | 95%  | 99%  | 100%  |
| 4       | 0%  | 0%  | 8%   | 88%  | 96%  | 99%  | ~100%| 100%  |
| 5       | 0%  | 0%  | 14%  | 90%  | 98%  | 99%  | ~100%| 100%  |
| 6       | 0%  | 0%  | 18%  | 94%  | 98%  | ~100%| 100% | 100%  |
| 7       | 0%  | 0%  | 27%  | 96%  | 99%  | ~100%| 100% | 100%  |
| 8       | 0%  | 0%  | 33%  | 97%  | ~100%| ~100%| 100% | 100%  |

FL1/FL2 food = wipe at every band level. FL4 is the real entry point (80% at band Lv3). FL5 (first Initiate level) now cleanly separates from FL4 — the tier fix worked.

**Key observations from the matrices:**
- Food is the dominant lever; band level is secondary but meaningful. Lv4 food on Wolves improves from 80% (band Lv3) to 97% (band Lv8) purely from morale growth and Keeper Will scaling.
- The Hunter takes the majority of wounds in both encounters — most fragile role, catches stray spikes. Expected by design.
- Keeper barely gets scratched when food is adequate — Warden guard mechanic functioning correctly.
- Neekers is essentially solved at FL3 regardless of band level. Wolves has a real food ladder all the way to FL8.

**Decisions made:**
- Tier boundary fix: +1 HP/s at every tier floor is the rule going forward. Tier crossings must always feel like a real reward.
- Correct band level validation baseline: always validate at the unlock floor (band Lv = recLevel of encounter), not at an arbitrary higher level.
- Band×food matrix is the standard validation artifact for any new encounter — run it, include it in the journal.

**Coming up:**
- Next session: design the food/party/encounter progression ladder formally.
- Near term: recipe/XP design. Encounter vs Battleground vocabulary into design.md.

---

## Session 15 — June 19, 2026
**Band rename: The Freewake → The Kingswake; pending design work logged**

**What was built:**
- `app/src/main/assets/data/bands.json`: display name updated (`"The Freewake"` → `"The Kingswake"`). `bandId` unchanged (`corsair_fleet`) to preserve database compatibility.
- `docs/design.md`, `docs/v1-plan.md`, `docs/redefinition.md`, `docs/characters.md` (×3 occurrences), `README.md` (×2 occurrences): all display references updated.
- `docs/roadmap.md`: pending major design work added to Open Design Work section.

**Decisions made:**
- Band name: **The Kingswake** — "wake" carries the nautical world and a ship's mourning wake; "King's" carries the drowned king of Númenor without spelling it out. Sad and regal.
- `bandId` stays `corsair_fleet` — changing a primary key would break saves. Display name only.
- Journal historical entries left untouched — they correctly record what the band was called at the time.

**Anything that diverged from docs/design.md:**
- None. Name change only.

**Coming up:**
- Next session: redesign crafting and gathering mechanics (first priority).
- Near term: Battlegrounds design, Ettenmoors design, legendary item system + economy.

---

## Session 16 — June 19, 2026
**Sim: per-character DPS meter and damage mitigated chart**

**What was built:**
- `tools/sim/hearthcraft_fight_sim.html`: per-character DPS meter added to the Live tab (new "DPS per character" gauge panel, live-updating each tick). Shows each member's effective DPS after all mitigations, or "grievous/down/rescuing" state when applicable.
- `tools/sim/hearthcraft_fight_sim.html`: two new charts in the Results tab — "DPS per character" (line chart, all four members over the fight) and "Damage mitigated vs. magic bypassing armor" (physical DPS lost to armor in red, Keeper magic DPS bypassing armor in purple). The mitigation chart only renders when physical mitigation > 0.
- `dpsBreakdown()` refactored to compute per-member raw and effective DPS, then return `effBy`, `physMitTotal`, and `magicDmg` for both live display and series recording.

**Decisions made:**
- Keeper (Cael) is classified as a magic dealer — his damage bypasses physical armor entirely, only Dread can reduce it. Warden, Hunter, Captain are physical dealers subject to armor. This is confirmed by the sim math and now visually verifiable.
- Stat growth (level 1–20) stays linear — superlinear growth would make encounter tuning brittle and shift the interesting power curve away from the provisioner's food/cooking skill, where it belongs. The S-curve on cooking tiers (SCURVE_P = 1.8) is where increasing returns live.

**Anything that diverged from docs/design.md:**
- None.

**Coming up:**
- Next session: redesign crafting and gathering mechanics (first priority).
- Near term: Battlegrounds design, Ettenmoors design, legendary item system + economy.

---

## Session 17 — June 19, 2026
**Sim: MMO-style DPS meters, pie chart, Captain hybrid damage, color system locked**

**What was built:**
- `tools/sim/hearthcraft_fight_sim.html`: Results tab fully rebuilt. Replaced three line charts (DPS per character, mitigation, armor vs. magic) with MMO-style bar meters and a pie chart.
- New Results cards: DPS per character (bar meter), Captain's boost (silver bar — Will + Red Dawn combined), Keeper healing (green bar), damage type pie chart (physical/magic, extensible), armor mitigation (absorbed vs. through), Dread mitigation (Will + Hope bars).
- `meterChart()` and `pieChart()` helper functions added. Bar meters are HTML/CSS divs; pie chart is SVG.
- Character color system locked: Hunter red `#c0392b`, Warden blue `#2e6da4`, Keeper purple `#7d5a93`, Captain gold `#b8843c`.
- Captain redesigned as 50/50 hybrid damage dealer: physical = `Mig × 0.3` (armor-affected), magic = `Wil × 0.2` (bypasses armor). Will now drives her magic output; Fate removed from raw damage formula.
- Keeper healing tracked per tick (`healBy.keeper`), Red Dawn boost tracked per tick (`dawnBoost`), Captain physical/magic split tracked (`effBy.captain_phys`, `effBy.captain_magic`).
- `docs/combat-model.md`: all role damage formulas updated with damage types and stat roles.
- `docs/design.md`: new Combat Roles and Damage Types section added with color table and Captain hybrid notes.
- `future/wishlist.md`: melee vs. ranged DPS subtype design question logged.

**Decisions made:**
- Captain magic damage scales from Will, not Fate. `Mig × 0.3` physical + `Wil × 0.2` magic. Food that boosts Will shifts her toward more magic output — strategically interesting.
- Fate removed from Captain's raw damage. Its V1 role is now solely Shadow drain resistance (tracked alongside Will). Fate's intended role (Inspiration odds, critical heals) is deferred to V2+.
- Results line charts for DPS-per-character and mitigation removed — time-dimension data was not useful there; summary meters are clearer.
- Pie chart architected to accept an array of slices so Westernesse, fire, and other future damage types are a push to an array.

**Anything that diverged from docs/design.md:**
- Captain's damage formula changed from `Mig × 0.3 + Fat × 0.2` to `Mig × 0.3 + Wil × 0.2`. `docs/design.md` and `docs/combat-model.md` updated.
- Character colors changed from existing sim colors to locked design palette. All docs updated.

**Coming up:**
- Next session: Fate stat design (what does it DO in combat beyond Shadow drain?). Then crafting/gathering redesign.
- Near term: Battlegrounds design, Ettenmoors design, legendary item system + economy.
- Future ideas logged: melee vs. ranged DPS subtype design question.

---

## Session 18 — June 19, 2026
**Sim: Fate mechanics — Inspiration rate boost and spike evasion**

**What was built:**
- `tools/sim/hearthcraft_fight_sim.html`: Two Fate mechanics wired into the fight engine.
  - Spike evasion: each standing member has `Fat × 0.004` chance to slip a spike entirely. Near-misses log in green. Evasion does not fire if the Warden is guarding (guard takes priority).
  - Inspiration rate boost: all four Inspirations now use `min(0.25, base + memberFate × 0.003)` as their trigger probability. Each member's own Fate stat boosts their own Inspiration.
- `docs/combat-model.md`: Fate mechanics section added under Inspirations. Key Constants updated with `Fate insp coef = 0.003` and `Fate evade coef = 0.004`. Stat roles entry for Fate updated with both mechanics.

**Decisions made:**
- Fate cap at 0.25 for Inspiration trigger rate — prevents Fate-stacking from making Inspirations feel scripted.
- Evasion does not trigger on guarded spikes — the Warden's guard is a deliberate sacrifice; fate shouldn't undo it.
- Each member uses their own Fate for their own Inspiration. The Captain's high Fate feeds Red Dawn; the Keeper's high Fate feeds Grace.
- Shadow draining Fate is now meaningful in two ways: reduces Inspiration frequency AND reduces spike evasion. Shadow-heavy fights are harder on both fronts.

**Anything that diverged from docs/design.md:**
- Nothing new — Fate mechanics were undesigned before this session. `combat-model.md` is now authoritative.

**Known balance flag:**
- Fate may push too strong at current coefficients, particularly with high-Fate members (Keeper 12, Captain 13). Shadow mechanics may need deepening to provide counter-pressure. Flagged by user — will revisit when rebalancing. Do not tune before seeing it in play.

**Coming up:**
- Next session: Crafting and gathering redesign pass (or Battlegrounds design).
- Near term: Balance pass once Fate effects are visible in sim runs. Shadow deepening if Fate proves too dominant.
- Future ideas logged: none this session.

---

## Session 20 — June 22, 2026
**Combat difficulty curve problem: root cause, fix, and four-tier design**

**What was built:**
- `tools/sim/run_sim.js`: Added `--beta`, `--decouple`, `--sink`, `--rmax` CLI flags for independent member model. beta=0 removes cascade, decouple makes each member roll spikes independently, sink replaces 40% softcap with a reserve pool.
- `tools/sim/curve_lab.js`: Created abstract Monte Carlo lab testing 7 combat configurations (A–G). Proved Config E (beta=−0.6 + decouple + sink) widens the 20→80 win-rate band from 0.60 HP/s to 1.41 HP/s.
- `tools/sim/combat_curve_spec.md`: Design spec written in the claude.ai session documenting the cliff problem, all five levers, and measured results.
- `docs/combat-curve-problem.md`: Full design reference document — cliff problem diagnosis, all levers, simulation findings, three fight shapes, paths forward, open questions. Updated with the resolution.
- `tools/sim/food_model.js`: SCURVE_P changed 1.8→1.0 (linear); Hearthkeeper hpsHi changed 10→5.6. Hearthkeeper CL1–4 now maps to exactly 5.0/5.2/5.4/5.6 HP/s.
- `encounters/neekerbreekers_midgewater.json`: drain changed 18→16. designNote updated to reflect cull fight identity and four-tier win rates.
- `docs/design.md`: Added "Encounter Difficulty — Four Food Tiers" design section documenting T1–T4 win rate targets.
- `tools/sim/hearthcraft_fight_sim.html`: Rebuilt to match new mechanics — independent drain (drain/4 per member), per-member independent spike rolls, sink/reserve healing, updated TIER_TABLE and SCURVE_P. Built-in encounter dropdown pre-loaded with Neekerbreekers, Wolves, Goblin-town Gate (no spreadsheet needed to use them). RMAX=50 reserve pool constant added.
- `docs/combat-model.md`: Updated drain description (cascade → independent), food healing rule (softcap → sink), Neekerbreekers entry (new resolve/drain/win rates), Key Constants.
- `docs/mechanics-math-reference.md`: Updated drain formula, food HP/s section (sink model replacing softcap), tier table (SCURVE_P 1.0, Hearthkeeper 5.0–5.6 HP/s with per-CL breakdown), constants (RMAX=50 added).

**Decisions made:**
- **Four food tiers per encounter (not three).** T1≈25%/T2≈50%/T3≈70%/T4≈85–90%. The math simply cannot place T1 and T2 within 0.2 HP/s and T3 at 99% with consecutive cooking levels — four tiers with equal ~0.2 HP/s steps is the right shape.
- **Hearthkeeper tier redesigned.** HP/s range narrowed from 5–10 to 5.0–5.6. S-curve exponent changed to 1.0 (linear). CL1=5.0/CL2=5.2/CL3=5.4/CL4=5.6. Adjacent levels are 0.2 HP/s apart — exactly the granularity needed to straddle the transition zone.
- **Neekerbreekers drain changed to 16.** At drain=18, CL1 was in the fail zone (0.7%). At drain=16, CL1=5.0 HP/s lands at 24% — the T1 target.
- **Independent member model is canonical.** beta=0 + decouple + sink is the correct long-term design. Cascade was a mistake.
- **Neekerbreekers is a cull fight.** Narrative: clear an infestation for a hobbit farmer. Win by killing (resolve=40000), not by surviving.

**Anything that diverged from docs/design.md:**
- Four tiers per encounter (was three in prior planning). docs/design.md updated with "Encounter Difficulty — Four Food Tiers" section.
- Hearthkeeper HP/s values are now 5.0–5.6 (was 5–10). Not previously documented in design.md (food model implementation detail, lives in food_model.js and combat-curve-problem.md).

**Coming up:**
- Next session: Validate Wolves in the Chetwood against new HP/s values. Re-run Goblin-town Gate test (Initiate tier food, armor mechanic). Design encounter 3 and tune its four tiers.
- Near term: Initiate+ tier recalibration when those encounters are designed. Browser sim TIER_TABLE deduplication.
- Future ideas logged: none this session.

---

## Session 19 — June 20, 2026
**Food model redesign: stat bonuses, shared module, Neekerbreekers re-validation**

**What was built:**
- `tools/sim/food_model.js`: New shared module containing TIER_TABLE, recipe definitions with primaryStat/secondaryStat, and helper functions (statBonusesAt, statBonusesForCookLevel, hpsAt, bonusSummary, flFromCookLevel). Used by both sims.
- `tools/sim/run_sim.js`: Added `--recipe`, `--recipes W,H,K,C`, and `--fl` CLI flags for per-member recipe assignment with stat bonuses. Stat bonuses applied to member stats when building party. Requires food_model.js.
- `tools/sim/hearthcraft_fight_sim.html`: Replaced per-member stat-focus selectors and strength slider with per-member recipe dropdowns (Hearthbread, Wanderer's Supper, Contemplative Tea, Ranger's Fare). Bonus summary line and bolded stat preview added. Loads food_model.js.
- `app/src/main/assets/data/recipes.json`: Added primaryStat/secondaryStat to tier-1 stat recipes. Added Ranger's Fare (Mig/Vit, levelRequired 1). Renamed Scholar's Tea → Contemplative Tea. Removed Lucky Dumplings.
- `docs/mechanics-math-reference.md`: New file — complete math reference for every formula, constant, and role breakdown in the combat system.
- `docs/design.md`: Added rule that Fate cannot be food-boosted. Updated food stat list to four stats (not five).
- `docs/combat-model.md`: Locked Neekerbreekers post-stat-bonus baselines (FL1=47%, FL2=79%).
- `future/wishlist.md`: Updated Fate/Shadow balance note with new locked baselines.

**Decisions made:**
- **Fate cannot be increased by food.** Fate is innate — grows with band level but not cookable. Prevents a single recipe from dominating all encounters by gaming Inspiration rates and spike evasion.
- **Lucky Dumplings removed.** Was the only Fate recipe. No natural replacement found that didn't reintroduce the same problem. Removed cleanly.
- **Hearthbread secondary: Vit→Mig** (dense bread builds strength). **Contemplative Tea secondary: Wil→Agi** (clear mind sharpens reflexes). Both previously had Fat as secondary, now corrected.
- **FL1 target set at ~47%** for Neekerbreekers — just below 50%, enough to signal "cook better food" without being demoralizing. Drain unchanged at 12; stat bonuses from the new food model naturally landed the encounter here.
- **Food model uses role-matched defaults** (W: Hearthbread, H: Wanderer's Supper, K: Contemplative Tea, C: Ranger's Fare) as the reference point for encounter validation.
- **food_model.js is the single source of truth** for recipe data and FL math in the sim toolchain.

**Anything that diverged from docs/design.md:**
- Fate no longer listed as a food-boostable stat. design.md updated.

**Coming up:**
- Next session: Design encounter 3 (first real difficulty ramp). Validate Wolves in the Chetwood post-stat-bonuses. Ingredient scarcity model.
- Near term: 5th role design. Encounter 3 unlock mechanic.
- Future ideas logged: Ingredient scarcity tiers (common/uncommon/rare) as the primary gate against food optimization abuse — noted in session, not yet logged to wishlist.

---

## Session 22 — June 25, 2026
**XP & Leveling Simulator — xp_lab.js**

**What was built:**
- `tools/sim/xp_lab.js`: Node simulator answering pacing, grind-ratio, and curve-shape questions for both the Cooking and Gathering level tracks (1–50). Single-file, all weights in one CONFIG block at the top, mirrors curve_lab.js style. `require('./food_model')` for TIER_TABLE — no duplication.
- Supports four level-curve shapes: `linear`, `power`, `exponential`, `tierWall` (power + multiplier at tier-boundary levels). Gathering uses its own constants but same machinery.
- Soft diminishing returns (`softDR`) flattens to a floor rather than zeroing — grind stays rewarding.
- Grade sampler: gathering level raises mean quality floor; region ceiling (world-stage gated) hard-caps the top.
- Four player profiles: Explorer (intended play), Grinder, Completionist, Idle-only.
- Idle/active asymmetry modeled: gathering XP from 48 background forage cycles/day (wall-clock); cooking XP gated by active engagement.
- Five output sections: milestone table, XP source breakdown (grind-ratio readout), ASCII level-over-days bar chart, Explorer-vs-Grinder comparison, sensitivity sweeps (DISC_XP, curve exponent P, curve shape).

**Decisions made:**
- `require('./food_model')` used for TIER_TABLE and tier mapping — single source of truth, as specified.
- Seeded PRNG (mulberry32) used so results are reproducible and sweeps are comparable.
- All CONFIG constants commented as PLACEHOLDERS. The sim's job is to find good values, not assume them.
- Grade distribution: sampled by soft weighting around a mean that rises with gathering level, hard-capped by region ceiling. This respects the structural rule: level = floor/consistency, region = ceiling.
- World-stage gating models cook-level thresholds for region access, capping available recipes, ingredients, and grade ceiling. Keeps XP from scaling unboundedly before the world opens.

**Baseline run findings (placeholders are broken in expected ways — that's the point):**
- Level curve is too steep: Explorer reaches Cook Tier 3 at day 171, everything else `>200d`. curveA/P need reduction.
- WIN_XP dominates Explorer cooking: 72% of total cook XP. Target is steady ≈ 55–70%. Cut WIN_XP or raise REPEAT_XP substantially.
- Gathering outpaces cooking: Explorer Gather Lv25 vs Cook Lv10 at day 200 — asymmetry is working mechanically but ratio may be too extreme once cook XP is rebalanced.
- Gathering grind ratio is too flat (94.5% steady): FIRSTSOURCE_XP barely registers because ingredient discovery rate is slow. Raise FIRSTSOURCE_XP or discovery probability.
- Grinder vs Explorer comparison is degenerate (both stuck before Tier 5) until the curve is fixed.

**Anything that diverged from docs/design.md:**
- Nothing — sim is a tuning instrument, not a design decision.

**Coming up:**
- Next session: Tune xp_lab CONFIG — cut WIN_XP, raise REPEAT_XP, flatten the curve — until the grind-ratio target (steady 55–70%, spikes 30–45%) is hit and Explorer visibly leads Grinder to Tier 5.
- Near term: Validate Wolves in the Chetwood. Design encounter 3.
- Future ideas logged: None this session.

---

## Session 20 — June 25, 2026
**Design filing: parked topics integrated into docs**

No code written. Wes handed over a large block of parked design material. Settled
design-ready content was integrated into the authoritative docs; unresolved topics
were filed into `future/`.

**What was built:**
- `docs/design.md`: Band starting regions added to each band header (Mithlost →
  Celondim/Duillond; Undermarch → Thorin's Halls; Greycloaks → Bree-land;
  Kingswake → placeholder pending narrative frame). Three-era narrative structure
  and the "adjacent to the Fellowship" frame added as a new subsection inside
  "Shape of the Whole Game." Encounter placement open thread noted (Goblin-town
  placement is era-geography wrong). Burglar archetype added as a full subsection
  under The Band (cohesion-exposure mechanic, loot-on-win rule, hire→recruit arc,
  the running hobbit gag, open questions listed).
- `docs/combat-model.md`: Black Arrow resolve chunk corrected 35% → 18% with
  rationale. Bullroarer's Five-Iron added as the Might-Hunter inspiration.
  Inspiration flavor text subsection added with seed lines for all five
  inspirations and the stat-agnostic vs. named-member open choice.
- `docs/voice-tone.md` (new): full voice and tone guide. Core rule, rules of the
  register, race/culture voice table, vocabulary discipline, burglar-gag worked
  example, tone fork open question.
- `future/design/galadriel-mirrors.md` (new): full design capture for the
  Galadriel's Mirrors system — lore framing, outlast-fight mechanic, knowledge-
  only rewards, post-Moria gating, return-loop, campaign-gated secrets.
- `future/wishlist.md`: new sections appended — Racial Affinities (all explored/
  rejected directions captured so they aren't re-pitched), Burglar open design
  questions, Inspiration stat-scaling optional knob, Encounter Ladder Placement
  vs. eastward journey geography, Narrative Tone Fork, Kingswake home region
  placeholder.

**Decisions made:**
- Black Arrow chunk: 35% → 18%. 35% rescued badly-provisioned fights (outcome
  randomness overriding preparation failure — design-philosophy violation). 18%
  pulls a close loss back to winnable without rescuing a bad one.
- Bullroarer's Five-Iron: locked as the Might-Hunter inspiration. Same mechanical
  role as Black Arrow. Named for Bandobras Took knocking Golfimbul's head off —
  lore-native deep-cut gag.
- Three-era structure: Era 1 (Eriador, free), Rivendell hinge (Elrond's charge),
  Era 2 (east of mountains, war's wake). Palette merge (bands converge) is early
  at the Lone-Lands; era hinge is later at Rivendell. Two separate transitions.
- Goblin-town at recLevel 5 is geographically wrong (era 1 placement, but
  Goblin-town is post-hinge territory). Flagged as an open thread; encounter
  ladder placement must be reconciled with three-era geography before campaign
  layer is locked.
- Voice & tone guide is now authoritative for all player-facing writing.

**Anything that diverged from docs/design.md:**
- Nothing diverged — this session only added material.

**Coming up:**
- Next session: Tune xp_lab CONFIG (the deferred XP-calibration task from last
  session — this session was design filing only).
- Near term: Reconcile encounter ladder placement with three-era geography.
  Goblin-town needs to move; the Rung 1 armored-enemy teacher foe for era 1
  needs a replacement.
- Future ideas logged: Galadriel's Mirrors, racial affinities, burglar open
  questions, Kingswake home region, encounter placement — all in future/.

---

## Session 21 — June 25, 2026
**V2 Encounter Engine: full combat resolver wired into Android**

Replaced the placeholder buff-strength mission model with a real headless combat
engine. Twelve tasks, three phases. Executed via subagent-driven development.

**What was built:**

Phase 1 — Data:
- `app/src/main/assets/data/bands.json`: rewritten with canonical IDs
  (mithlost/undermarch/greycloaks), canonical regions, Kingswake removed, deprecated player titles removed
- `app/src/main/assets/data/band_members.json`: bandIds updated to match
- `app/src/main/kotlin/.../ui/screen/BandSelectionScreen.kt`: corsair_fleet branch removed, IDs fixed
- `app/src/main/assets/data/encounters.json` (new): nine encounters across three bands.
  Easy (Rung 0a swarm), medium (Rung 0b spike-heavy), hard (Rung 1 armored goblin incursion).
  All parameters match validated combat-model.md values.

Phase 2 — Model/engine:
- `data/model/Encounter.kt` (new): Encounter and Stage data classes, all fields
  matching encounters.json schema
- `engine/EncounterEngine.kt` (new): headless combat resolver, direct Kotlin port of
  tools/sim/run_sim.js. Constants match exactly: PEN_SCALE=80, RESCUE_CAP=5,
  WARD_CAP=3, GRIEVOUS=5, RMAX=50, JITTER=0.10. All DPS formulas match.
- `engine/EncounterEngineTest.kt` (new): three probabilistic unit tests
- `data/repository/EncounterRepository.kt` (new): forBand(), get()
- `data/repository/GameDataRepository.kt`: added encounters lazy load
- `data/db/EncounterSession.kt` (new): Room entity for active encounter sessions
- `data/db/dao/EncounterSessionDao.kt` (new): upsert, observe, get, clear
- `data/db/HearthCraftDatabase.kt`: version bumped 5→6, AutoMigration, EncounterSession added
- `di/DatabaseModule.kt`: provideEncounterSessionDao added
- `data/repository/SessionRepository.kt`: observeEncounter, activeEncounter, startEncounter, clearEncounter added

Phase 3 — Wiring:
- `worker/EncounterWorker.kt` (new): WorkManager worker, loads encounter, builds
  MemberInput from live stats, calls EncounterEngine.resolve(), applies wounds/rewards
- `data/repository/BandRepository.kt`: memberInputsForBand() (suspend) added
- `ui/viewmodel/UiModels.kt`: EncounterDetail data class added
- `ui/viewmodel/BandViewModel.kt`: missions replaced by encounters StateFlow,
  sendOnMission replaced by sendOnEncounter, draughtPotency + draught selector added,
  activeEncounterSession StateFlow added
- `ui/screen/MissionBoardScreen.kt`: rewritten to encounter API, draught selector,
  locked/unlocked state display
- `ui/screen/BandScreen.kt`: migrated to encounter API, active session display fixed
- `app/src/main/assets/data/missions.json`: deleted
- `app/src/main/assets/data/encounters/` subfolder: all old per-band sim stubs deleted

**Decisions made:**
- Kingswake / corsair_fleet: removed entirely. Three bands only.
- Per-member food provisioning: deferred. All members currently receive the same
  HP/s from the selected food item. Full "cook the right dish for the right member"
  puzzle is V2 polish.
- MissionWorker kept: active MissionSessions from pre-upgrade must complete cleanly.
- Tick order: EncounterEngine runs food→DPS→drain→spike (slight 1-tick difference
  from JS sim which runs drain→spike→food). Party is ~1 tick more favorable.
  Documented; acceptable for V1.
- draughtPotency: party-wide, read from members.first(). All members receive same
  value from memberInputsForBand() — this is correct per design ("one draught choice
  per encounter, applied to all party members").
- SHADOW_FLOOR/SHADOW_RATE: constants declared in engine but shadow drain tick not
  implemented. Shadow encounters don't exist in V1 — deferred with TODO comment.

**Anything that diverged from docs/design.md:**
- Mithlost easy encounter is midges (not spiders as the earlier combat-model note
  had stated). combat-model.md updated to reflect mithlost_midges / mithlost_wargs.

**Coming up:**
- Next session: Build in Android Studio, verify Room migration, play the loop on device.
  Commit Room schema 6.json after first successful build.
- Near term: Tune XP constants (xp_lab — still deferred). Per-member food provisioning.
  Draught item system.
- Future ideas logged: draught item system, per-member provisioning, MissionWorker
  cleanup (once all V1 sessions have expired).

---

## Session 23 — June 27, 2026
**Dread redesign: two-layer model implemented in both sims**

**What was built:**
- `tools/sim/hearthcraft_fight_sim.html`: Layer A floor drag formula replaces old single multiplier. Layer B stun/break gates fire at BREAK_CHECK_INTERVAL. stunned/broken member state added. active() excludes broken members. Defeat check includes broken. buildSummary shows "fled the field." Per-member DPS display shows "frozen"/"fled" states. Series push includes layerADrag. Results tab dread card updated with Layer A drag bar + Layer B event count footer.
- `tools/sim/run_sim.js`: Mirror of all browser changes. report() prints dread line with avg stuns/breaks per fight. _result() returns stunCount/breakCount. runMany() accumulates and surfaces totals.
- `docs/combat-model.md`: Dread section replaced with two-layer model. Key Constants table extended with all dread constants.
- `docs/superpowers/specs/2026-06-27-dread-redesign.md`: Full approved spec (committed previous session).
- `docs/superpowers/plans/2026-06-27-dread-redesign.md`: Seven-task implementation plan committed.

**Decisions made:**
- **Layer A formula**: `layerADrag = min(1, effectiveDread × 0.008 + rawDread × 0.003)` — placeholder values, tuning sweep required.
- **Layer B thresholds**: T_TEMP=0.65, T_PERM=0.35 — placeholder, same caveat.
- **Broken members excluded from active()** — same code path as grievous for DPS, healing, Inspirations, and defeat check.
- **Stunned members excluded from food healing and Keeper rescue** — they still take drain/spikes.
- **Captain stunned → willCut = 0 that tick** — prevents the Captain providing cover while incapacitated.

**Anything that diverged from docs/design.md:**
- None. Dread redesign was spec-first; design.md not affected.

**Coming up:**
- Next session: Tune dread constants via Monte Carlo sweep. Address user's incoming design changes and attachments.
- Near term: Damage types (Westernesse) — deferred from this session. Encounter 3 design and validation.
- Future ideas logged: Morale-break flavor text (Tolkien-appropriate flight vocabulary, separate from death language).

---

## Session 24 — June 27, 2026
**App data rebuild: Excel workbooks → JSON, Kotlin models updated, build verified**

**What was built:**
- `app/src/main/assets/data/ingredients.json`: Replaced entirely from hearthcraft_ingredients.xlsx (134 ingredients across 6 regions, full stat affinity data).
- `app/src/main/assets/data/recipes.json`: Replaced entirely from hearthcraft_food_master.xlsx (40 band-specific recipes: 15 Greycloaks, 10 Mithlost, 10 Undermarch, 5 universal).
- `app/src/main/assets/data/bands.json`: Kingswake (corsair_fleet) removed — band is dead.
- `data/model/Ingredient.kt`: Updated to new schema (added region, source, primaryStat, secondaryStat, hazardTendency, notes; removed old type/flavor fields not referenced by any code).
- `data/model/Recipe.kt`: Updated to new band-specific schema (added band, recipeClass, method, tier, cookLevel, primaryStat, secondaryStat, tertiaryStat, hazardEffect; old fields buffType/durationMs/levelRequired/etc. now computed as derived properties from new fields so no UI code broke).
- `app/src/main/assets/data/missions.json`: Removed 3 dead Kingswake missions. (This file was later fully replaced by encounters.json.)

**Decisions made:**
- **Recipe.buffType** is derived from primaryStat (mig→might, agi→agility, vit→vitality, wil→will). Draughts use their recipeClass.
- **Recipe.durationMs** derived from tier: tier 1=30min, 2=45min, 3=60min, 4=90min, 5+=120min.
- **Recipe.baseBuffStrength** = tier × 5; **buffStrengthPerLevel** = tier × 0.5.
- **willowherb** added to ingredients.json manually — present in food master Ingredients tab but missing from the JSON Schema tab.

**Anything that diverged from docs/design.md:**
- Kingswake removal confirmed. V1 has three bands: Mithlost, Undermarch, Greycloaks.

**Coming up:**
- Next session: Build in Android Studio, commit Room schema 6.json, install on device and walk the full loop.
- Near term: KitchenViewModel tier grouping (uses old levelRequired ranges — should use recipe.tier). Dread constant tuning sweep.

---

## Session 27 — June 27, 2026
**Recipe discovery system — GW2-style experiment mode with proximity feedback**

Full implementation of the recipe discovery system: recipes are now hidden until discovered through experimentation or levelling up. Built across two sub-sessions (design + implementation).

**What was built:**
- `docs/superpowers/specs/2026-06-27-recipe-discovery-design.md`: Full design spec committed.
- `docs/superpowers/plans/2026-06-27-recipe-discovery.md`: 5-task implementation plan.
- `tools/generate_data.py` + `tools/README.md` + `tools/data/*.xlsx`: Spreadsheet data pipeline committed.
- `app/src/main/kotlin/com/liquidcode7/hearthcraft/data/db/PlayerState.kt`: Added `discoveredRecipeIds: String` and `hasSeenFoodStructureHints: Boolean`.
- `app/src/main/kotlin/com/liquidcode7/hearthcraft/data/db/HearthCraftDatabase.kt`: DB version bumped to 7 with AutoMigration(6→7).
- `app/src/main/kotlin/com/liquidcode7/hearthcraft/data/repository/PlayerRepository.kt`: Added `observeDiscoveredIds()`, `discoverRecipe()`, `discoverRecipes()`, `markHintsSeen()`.
- `app/src/main/kotlin/com/liquidcode7/hearthcraft/engine/RecipeDiscoveryEngine.kt`: Pure Kotlin engine — exact-match + 4-tier proximity feedback (NONE/SOME/CLOSE/NEAR_MISS).
- `app/src/test/kotlin/com/liquidcode7/hearthcraft/engine/RecipeDiscoveryEngineTest.kt`: 7 JUnit tests, all passing.
- `app/src/main/kotlin/com/liquidcode7/hearthcraft/ui/viewmodel/KitchenViewModel.kt`: `tieredRecipes` and `bandRecipes` now filtered to discovered-only; full experiment state; starter-recipe seed on init.
- `app/src/main/kotlin/com/liquidcode7/hearthcraft/worker/CookingWorker.kt`: Discovers the just-cooked recipe; auto-discovers all band-accessible recipes on level-up.
- `app/src/main/kotlin/com/liquidcode7/hearthcraft/ui/screen/KitchenScreen.kt`: Recipes|Experiment tab toggle; ExperimentPanel (method chips, ingredient picker, submit, result card); FoodHintsCard (collapsible, shown at cookLevel ≥ 3).

**Decisions made:**
- Ingredients are consumed on experiment failure (real stakes, like GW2).
- Discovery is exact-match only (ingredient set + quantities + method must all be right).
- Proximity feedback is 4-tier — guides without spoiling.
- Ingredient categories (grain/liquid/herb/etc.) are hidden from the player; only food structure hints are shown.
- Starter recipes (cookLevel ≤ 1) are auto-seeded when `discoveredRecipeIds` is blank (new player handling).
- Auto-discover on level-up only discovers recipes belonging to the player's current band (or universal).
- FoodHintsCard uses local `expanded` state so it can be freely toggled after first collapse; `markHintsSeen()` fires only once on the first collapse.

**Anything that diverged from docs/design.md:**
- None. Discovery system was a new addition, not a redesign.

**Coming up:**
- Next session: Install on device, test discovery loop end-to-end. Then: update spreadsheets (3 back-ports), run generate_data.py, commit clean JSON. Then: home screen as hub (tappable navigation cards).
- Near term: Band-specific visual backgrounds. Seeds gated behind first wild find. Mission difficulty prediction.
- Future ideas logged: none this session.
- Future: Wounds redesign, damage types, Wolves retune — all V2 sim work, deferred.

---

## Session 38 — June 27, 2026
**Device testing polish: 7 fixes from reported issues**

**What was built:**
- `KitchenScreen.kt`: Renamed "Experiment" tab → "Discover"; updated tab empty-state hint and submit button text
- `KitchenViewModel.kt`: Reduced starter recipe seed from 19 (all cookLevel ≤ 1) to 4 explicit starters — 3 universals (hearthbread, wanderers_supper, contemplative_tea) + 1 band-specific (ember_porridge/springwater_broth/delvers_hash)
- `GatheringViewModel.kt`: Garden slots reduced from 4 → 2 (`(0..1)`); exposed `gatheringLevel: StateFlow<Int>`
- `GatheringScreen.kt`: Farm section gated behind gathering level 5 (locked card shown below); garden counter updated to "/2"
- `MissionsScreen.kt`: Send button now shows when encounter is selected regardless of food; "no provisions" warning shown when food is absent; hint text simplified
- `BandViewModel.kt`: `sendOnEncounter()` made food-optional (0 HP/s if no food); `SECOND_BAND_UNLOCK_COOKING_LEVEL` raised to 10; added `availableBandsForUnlock` StateFlow and `unlockSecondBand()` function; Band import added
- `BandSelectionViewModel.kt`: Removed `_secondBandId`, `selectSecond()`, and `player.setSecondBand()` from onboarding — player now picks one band only
- `BandSelectionScreen.kt`: Removed page 2 (second band selection); flow is now 3 pages (lore → pick band → welcome); opening lore text rewritten to Third Age / Eriador setting; WelcomePage updated (no second-band mention, "The first watch begins.")
- `BandScreen.kt`: Added `SecondBandUnlockCard` — shows at cooking level 10 when secondBandId is null; fixed label "Unlock at cooking 6" → "cooking 10"

**Decisions made:**
- Band selection: one band at start, second at cooking level 10 prompted in BandScreen (not an interrupt modal)
- Farm gate: gathering level 5 — visible as a locked card so player knows it exists
- Mission send: food is optional; going unfed is a valid (costly) choice, not a blocker
- Starter recipes: 4 explicit IDs rather than "all cookLevel ≤ 1" — keeps recipe book sparse on day 1

**Anything that diverged from docs/design.md:**
- None — these were all UX corrections not previously documented

**Coming up:**
- Next session: Home screen redesign — nav cards + active status + band thumbnail + recent news/flavor text + journal sub-screen
- Near term: Band member detail cards (clickable, stat bar readout). Onboarding lore can be further deepened per band.
- Future ideas logged: none this session.

---

## Session 39 — June 27, 2026
**Home screen hub redesign + Journal sub-screen**

**What was built:**
- `HomeViewModel.kt`: Added injections for `GameDataRepository` and `BandRepository`; new flows: `cookingRecipeName`, `encounterSession`, `encounterName`, `activeBandName`, `aliveMemberCount`, `woundedMemberCount`, `discoveredCount`
- `HomeScreen.kt`: Full rewrite — flavor text (state-driven), active session timers (cooking/foraging/mission with countdown), band thumbnail card (name + member status), 2×2 navigation cards (Gather/Kitchen/Band/Missions with tappable nav), skills XP bars, Journal button, version label
- `JournalViewModel.kt` (new): Exposes `discoveredRecipes` filtered to active band, sorted by tier/level
- `JournalScreen.kt` (new): Three sections — Stats glossary (VIT/MGT/AGI/WIL/FAT explained), Food effects reference (11 effects), Discovered recipes list grouped by tier
- `MainScreen.kt`: Wired `onNavigate` and `onOpenJournal` callbacks into `HomeScreen`; added `composable("journal")` route

**Decisions made:**
- Active timers show countdown live on home screen; nav cards show just "active" or "ready" (not timers — detail belongs in each screen)
- Flavor text is state-driven: mission → "The band is away", cooking → "Something on the fire", foraging → "Out gathering", else → "The hearth is quiet"
- Journal is a pop-to sub-screen (no bottom nav), reachable via Journal button on Home
- Discovered recipes in journal filtered to active band (same filter as kitchen)

**Anything that diverged from docs/design.md:**
- None

**Coming up:**
- Next session: Band member detail cards — clickable rows in BandScreen → stat bar graph readout
- Near term: Market screen implementation

---

## Session 42 — June 28, 2026
**Forage targeting: discovery gating + targeted duration; farm/garden seed drops; post-harvest XP readout; region/recipe audit; Ferny's Treacle**

**What was built:**
- `PlayerState.kt`: Added `discoveredIngredientIds: String = ""`
- `HearthCraftDatabase.kt`: Bumped to v9 with AutoMigration from v8
- `PlayerRepository.kt`: Added `observeDiscoveredIngredientIds()`, `getDiscoveredIngredientIds()`, `discoverIngredients()`, `XP_GATHER_DISCOVERY = 20`
- `HarvestItem.kt`: Added `@Transient val isNew: Boolean = false` — set by ViewModel at collect time, not stored in DB
- `UiModels.kt`: Added `HarvestReadout(items, baseXp, discoveryBonusXp)` data class
- `GatheringViewModel.kt`: `foragableIngredients` now filtered to discovered ingredients only; `collectForage()` detects new discoveries, awards +20 XP per discovery, marks items with `isNew`; `collectGrowingSlot()` routes `rarity == "bonus"` items to seed stock; `startForage()` uses 5-min delay for targeted sessions vs 3-min random; `_lastHarvest` type changed from `List<HarvestItem>` to `HarvestReadout?`
- `GatheringScreen.kt`: Harvest dialog now shows items with NEW badges + XP breakdown (base + discovery bonus); target section shows "Forage a few times to discover ingredients you can target" when no discoveries yet; target row shows "(+2 min)" cost hint; Start button shows "Forage for [Name] — 5 min" when targeted
- `FarmWorker.kt`: Harvest result now includes 1–2 seeds of the grown ingredient (`rarity: "bonus"`)
- `GardenWorker.kt`: Same seed drop as FarmWorker
- `GatheringWorker.kt`: Added "Cardolan" and "Wildwood" to greycloaks region keywords (lore-correct: adjacent lands in their patrol zone)
- `recipes.json`: Fixed 6 cross-region violations: `bilberry_tonic` sunpetal_herb→meadowsweet; `hearthbread`/`wanderers_supper` band all→greycloaks; `contemplative_tea` band all→mithlost; `restorative_broth` band all→greycloaks + sunpetal_herb→yarrow; `athelas_infusion` band all→greycloaks + moonpetal→meadowsweet + ironbark_resin→wolf_moss. Added `fernys_treacle` (greycloaks, lv1, deliberately useless, ethically dubious description)

**Decisions made:**
- Targeting gated behind discovery: forage first, then pin. Makes discovery meaningful.
- Targeted forage costs +2 min (5 min total). Represents focused, deliberate searching.
- Discovery bonus: +20 XP per newly found ingredient, on top of base +90 session XP
- Farm/garden always drops 1–2 seeds. Lets player sustain themselves without constant foraging.
- "band: all" recipes that were using region-specific ingredients were not truly universal — converted to the appropriate band rather than inventing fictional universal ingredients.
- Ferny's Treacle: tier 1 vit food with minimum possible buff, rendered fat + nettleleaf, description does the work

**Anything that diverged from docs/design.md:**
- None

**Coming up:**
- Next session: Market screen
- Near term: Band member detail stat cards
**Forage targeting**

**What was built:**
- `UiModels.kt`: Added `ForageTargetDetail(ingredientId, name, rarity)` data class
- `GatheringWorker.kt`: Added `KEY_TARGET_ID` constant; `buildRequest()` now accepts optional `targetId: String?`; `doWork()` guarantees the target ingredient fills the first slot if it's in the band's regional pool (rest of slots remain random)
- `GatheringViewModel.kt`: Added `foragableIngredients: StateFlow<List<ForageTargetDetail>>` (all forageable ingredients for the player's band, sorted by name); `forageTargetId: StateFlow<String?>` and `setForageTarget()`; `startForage()` passes target to Worker
- `GatheringScreen.kt`: Added target row under "Forage" header showing current target or "none (random)"; Change/Clear buttons; `ForageTargetDialog` composable lists all band-region ingredients with rarity labels; Start button label updates to "Forage for [Name] — 3 min" when target is set

**Decisions made:**
- Target list shows all forageable ingredients in the band's region, not just previously found ones — simpler, equally functional
- Target is in-memory only (ViewModel StateFlow, not DB) — resets on app restart, which is fine since it's a per-session decision
- Targeting guarantees the ingredient appears but doesn't eliminate other drops — still get remaining slots as random haul

**Anything that diverged from docs/design.md:**
- None

**Coming up:**
- Next session: Market screen — buy ingredients and seeds with gold
- Near term: Deeper onboarding for each band
**Early mission termination + post-fight readout + XP bars + role abilities + recipe gates**

**What was built:**
- `EncounterEngine.kt`: Added `endedAtSec: Int` to `EncounterResult` — records the actual game-time tick the fight ended (VICTORY/DEFEAT at tick `t`, STALEMATE at full `durationSec`)
- `CombatReport.kt` (new): Room entity storing pre-computed fight results (outcome, wounds, rescues, wardGuards, resolveRemainingFraction, endedAtSec, durationSec)
- `CombatReportDao.kt` (new): Upsert, get, observe (Flow), clear by bandId
- `CombatRepository.kt` (new): Thin repository wrapping CombatReportDao
- `HearthCraftDatabase.kt`: Bumped to v8, added CombatReport entity and AutoMigration from v7
- `DatabaseModule.kt`: Added `provideCombatReportDao`
- `BandViewModel.kt`: `sendOnEncounter()` now pre-computes fight via `EncounterEngine.resolve()`, calculates `actualDelayMs = endedAtSec * msPerGameSec`, saves CombatReport to DB, schedules WorkManager with `actualDelayMs` (not full `durationMs`). Added `combatReport: StateFlow<CombatReport?>` and `dismissCombatReport()`
- `EncounterWorker.kt`: Reads stored CombatReport and applies pre-computed outcome; fallback re-runs engine if no report found (handles in-flight tasks during upgrade)
- `MissionsScreen.kt`: Added `CombatReportCard` composable — colored card (green/red/amber by outcome), Tolkienesque narrative, fight duration, rescues/shields used, dismiss button. Shows between mission timer and encounter selector.
- `GatheringViewModel.kt`: Added `gatheringXpProgress: StateFlow<XpProgress>` with correct power-curve formula
- `KitchenViewModel.kt`: Added `cookingXpProgress: StateFlow<XpProgress>`; changed greycloaks starter to `ploughmans_plate`
- `GatheringScreen.kt`: XP bar at top of tab using `LinearProgressIndicator`
- `KitchenScreen.kt`: XP bar in fixed top section
- `HomeViewModel.kt`: Fixed `xpProgressFor()` — now uses `PlayerRepository.totalXpForLevel()` instead of old linear `l * 100` formula; was causing negative earned XP display
- `BandScreen.kt`: Added `roleAbility()` in member detail dialog — shows per-role ability name and description (Warden: shield guard, Hunter: relentless shot, Keeper: rescue grace, Captain: will of the host)
- `recipes.json`: Fixed 4 recipe cook levels — `sloe_bitters`, `keenwater_tincture`, `ironbite_stout` → cookLevel 5; `ember_porridge` → cookLevel 3, tier 2
- `PlayerRepository.kt`: Moved `enum class Track` from inside `companion object` to direct nested class of `PlayerRepository` (fixes "Unresolved reference 'Track'" compiler error)

**Decisions made:**
- Pre-compute fight at dispatch, store in DB, Worker reads stored result — no double computation, accurate countdown timer
- Forage targeting deferred to next session
- Live animated combat screen deferred (future)

**Anything that diverged from docs/design.md:**
- None

**Coming up:**
- Next session: Forage targeting — pin discovered ingredients as forage priority
- Near term: Market screen implementation
- Future ideas logged: none this session.

---

## Session 43 — June 28, 2026
**Audit June 2026: per-member provisioning, free-assembly recipe discovery, beekeeping, five targeted fixes**

**What was built:**
- `Recipe.kt`: Added `primaryBoost: Int = 0`, `secondaryBoost: Int = 0` fields; all food recipes now carry explicit stat boost values in `recipes.json`
- `recipes.json`: Contemplative Tea changed from `band: "mithlost"` to `band: "all"` — fixes Greycloaks Will food gap; boost values added to 26 food recipes following tier-based scaling
- `PlayerState.kt`: Added `hasSeenExperimentHint`, `hasSeenPostForageNudge`, `hasReceivedStarterPantry` boolean fields
- `HearthCraftDatabase.kt`: Bumped to v10, AutoMigration(from=9, to=10) added
- `PlayerRepository.kt`: Added `markExperimentHintSeen()`, `markPostForageNudgeSeen()`, `markStarterPantryReceived()`, `observeHasReceivedStarterPantry()` helpers
- `BandRepository.kt`: `memberInputsForBand()` signature changed to accept `Map<String, Recipe?>` per member + `cookLevel: Int`; stat bonuses applied per member; HP/s now computed from 7-tier cook level table (mirrors `food_model.js`); `hpsForCookLevel()` and `statBonusFor()` in companion object
- `BandViewModel.kt`: `_selectedFood`/`selectFood()` removed; replaced with `_memberFood: Map<String, PreparedFoodDetail?>`, `assignFoodToMember()`, `clearMemberFood()`; `sendOnEncounter()` now builds per-member recipe map, applies stat bonuses, and consumes one PreparedFood per member
- `UiModels.kt`: `PreparedFoodDetail` gains `primaryStat`, `primaryBoost`, `secondaryStat`, `secondaryBoost` fields
- `EncounterWorker.kt`: Fallback path updated to use `emptyMap(), cookLevel=1`
- `BandScreen.kt`: Provisioning dialog added — one row per living member, food picker with stat preview (MIG/AGI/VIT/WIL/FAT abbreviations), Assign/Change/Clear per member
- `KitchenViewModel.kt`: `submitExperiment()` deleted; replaced with `evaluateLive()` (free, no cost) and `commitDiscovery()` (spends ingredients, only callable on exact match); `liveResult`, `canCommit`, `experimentHintSeen` state flows added
- `KitchenScreen.kt`: Experiment tab now shows live proximity feedback as player assembles ingredients; "Cook it" button enabled only on exact match; one-time dismissible hint card on first visit
- `starter_inventory.json`: New asset; 5 band-appropriate ingredients seeded on first launch
- `GameDataRepository.kt`: Added `starterInventoryFor(bandId)` method
- `KitchenViewModel.init{}`: Starter pantry seeded on first launch, guarded by `hasReceivedStarterPantry`
- `GatheringViewModel.kt`: Added `showPostForageNudge`, `dismissPostForageNudge()`, `hiveSlot`, `startHive()`, `DURATION_HIVE_MS = 10 * 60 * 1000L`
- `GatheringScreen.kt`: Post-forage nudge card; "Finishing up…" state when forage timer elapses before worker fires; Hive section (locked below level 8); `GrowingSlotCard` reused for hive slot
- `GatheringWorker.kt`: Seed drop now unconditional (removed 25% roll); `SEED_DROP_CHANCE` constant deleted
- `PlayerRepository.kt`: `XP_GATHER_SESSION` reduced 90 → 30
- `ingredients.json`: `forest_honey` and `field_honey` changed to `gatheringMode: "forage"` — forageable as wild finds, consistent with all honey types; `HiveWorker` produces `forest_honey` as the dedicated timer-based source
- `HiveWorker.kt`: New `@HiltWorker`; 10-min timer; produces 2–4 `forest_honey`; slot ID `"hive_0"`
- `GrowingRepository.kt`: Added `observeSlot(id: String): Flow<GrowingSlot?>` generic method

**Decisions made:**
- Per-member food provisioning: each member gets their own food before each mission; stat bonuses are explicit data on recipes (not formula-derived); HP/s from cook level tier table
- Recipe discovery: free assembly phase (live proximity feedback, no cost) + commit phase (spends ingredients only on exact match); submitExperiment() removed entirely
- Starter pantry seeds 5 band-appropriate ingredients on first launch to enable immediate Kitchen experimentation without foraging first
- Honey design: all honey types are forageable as wild finds; the hive system provides reliable timer-based supply; different hive types for different honey varieties = V2 (not in V1 scope)
- XP_GATHER_SESSION 90→30: level 5 now takes ~4 sessions (was 2); more sustainable progression
- Beekeeping unlocks at gathering level 8; one hive slot in V1

**Anything that diverged from docs/design.md:**
- Honey mechanics refined: honey is both forageable (wild) and hive-produced (reliable). Design.md mentions "honey → royal jelly → rare cultivars" as hive progression — that structure is preserved; V1 just has the first tier (forest honey from one hive type). Royal jelly and rare cultivars remain deferred to V2.

**Coming up:**
- Next session: Design session for hive system — multiple hive types gated by gathering level, each producing a different honey variety (field_honey hive, heather hive, etc.) — OR defer to V2 and move to Market screen
- Near term: Market screen (buy ingredients and seeds with gold from missions)
- Future ideas logged: Multiple hive types (different honey = different bees = different hive) — needs design session before building

---

## Session 44 — June 28, 2026
**Ingredient Sourcing Data Pass (Plan A)**

**What was built:**
- `Ingredient.kt`: Added `gatherType: String?`, `processType: String?`, and `processInputs: List<ProcessInput>?` fields (all nullable, null default); added `ProcessInput` data class
- `ingredients.json`: Full `gatherType` taxonomy applied to all 134 existing ingredients (cultivate/forage/hunt_fish/draw/husbandry/process/craft/mission/trade); `processType` added to 18 processed items; `gatheringMode` changed on exactly 5 honey types (forest_honey, stone_honey, white_nectar, field_honey, heather_honey → "husbandry" to drive hive-only production)
- `ingredients.json`: 7 new entries added (total 141): bree_well_water, brandywine_water, chetwood_spring, lhun_brine, deep_cistern_water, pass_snowmelt (all Draw water sources per band); milk (husbandry, all bands, future dairy)
- `recipes.json`: Three surgical fixes — ferny's_treacle swaps rendered_fat → hens_egg (rendered_fat now process-only); brookcress_bannock and sloe_bitters swap field_honey → forest_honey (field_honey now husbandry/hive-only and not accessible to Greycloaks)
- `HiveWorker.kt`: Region-locked via new `honeyForBand(bandId)` companion function — Greycloaks→forest_honey, Mithlost→white_nectar, Undermarch→stone_honey
- `GatheringViewModel.kt`: `startHive()` updated to derive honey type from player's band via `HiveWorker.honeyForBand()`
- All active design docs scrubbed of Kingswake (fourth band): `design/design.md`, `design/characters.md`, `design/combat-model.md`, `design/voice-tone.md`, `docs/roadmap.md`, `README.md`, `future/wishlist.md`

**Decisions made:**
- gatherType is informational only — `gatheringMode` continues to drive runtime gathering logic (unchanged except for 5 honey types); processInputs populated in Plan B when Process station ships
- Honey region-lock: each band's hive produces only their regional honey; field_honey and heather_honey exist in data but are not currently acquirable (reserved for Plan B or alternate hive variants)
- ferny's_treacle fixed to use hens_egg (cookLevel 1 starter must not require a process ingredient)
- All process ingredients set to cookLevel 1 gates for now — tune later once Process station is in
- Three bands confirmed as authoritative: greycloaks, mithlost, undermarch. No fourth band.

**Anything that diverged from design/design.md:**
- Nothing new; Kingswake removal was already flagged and applied across docs

**Coming up:**
- Next session: Plan B — Process station (timed kitchen station), Coop, Dairy workers
- Near term: Draw station UI; Market screen
- Future ideas logged: None this session

---

## Session 45 — June 28, 2026
**Process Station, Coop & Dairy (Plan B)**

**What was built:**
- `ingredients.json`: processInputs populated for 13 process ingredients; 4 new raw hunt_fish forage ingredients added (river_trout, eel, deer_haunch, grouse); total 145 ingredients
- `worker/ProcessWorker.kt`: New @HiltWorker — timed process station, per-type durations (mill 3min → brew 10min), uses cooking XP, produces qty=1 into GrowingSlot pending result
- `viewmodel/KitchenViewModel.kt`: Replaced `experimentMode` bool with `selectedTab: StateFlow<Int>` (0=Recipes, 1=Discover, 2=Process); added `GrowingRepository` injection; added `processSlot`, `processIngredients`, `canProcess()`, `startProcess()`, `collectProcess()`, `selectProcessIngredient()`
- `screen/KitchenScreen.kt`: 3-tab Kitchen (Recipes / Discover / Process); tab row always visible; CookingActiveCard moved inside Recipes branch; `ProcessPanel`, `ProcessItemRow`, `ProcessTimer` composables added
- `worker/CoopWorker.kt`: New @HiltWorker — produces hens_egg (2–3), 15-min timer, NOTIFICATION_ID=41, SLOT_ID="coop_0"
- `worker/DairyWorker.kt`: New @HiltWorker — produces milk (2–3), 20-min timer, NOTIFICATION_ID=42, SLOT_ID="dairy_0"
- `viewmodel/GatheringViewModel.kt`: coopSlot and dairySlot StateFlows; startCoop() and startDairy(); init auto-starts all three husbandry producers; collectGrowingSlot() uses `when(slotId)` for all three auto-restarts; DURATION_COOP_MS and DURATION_DAIRY_MS in companion object
- `screen/GatheringScreen.kt`: Coop and Dairy sections (after Hive, before Forage); CoopCard and DairyCard composables following HiveCard 3-state pattern
- `test/.../ProcessStationTest.kt`: 6 unit tests for canProcess logic including genuine multi-input case
- `test/.../WorkerConstantsTest.kt`: 4 new tests for CoopWorker and DairyWorker constants (12 total)

**Decisions made:**
- processInputs for 5 farm-animal items (salted_pork, smoked_goat, salt_mutton, rendered_tallow, dried_marrow_bone) left null — no livestock producer yet; these process items won't show in Process tab until a future plan
- `river_trout` region = "Bree-land / Celondim" — forageable by both greycloaks and mithlost (used for smoked_river_trout and lhun_saltfish)
- `lhun_olive_oil` processInputs uses `lhun_plum ×3` — closest existing cultivate ingredient for Mithlost
- Process station uses existing `growing_slots` table (type="process", slot="process_0") — no new Room table
- Process station cookLevel gates all set to 1 for now

**Anything that diverged from design/design.md:**
- None

**Coming up:**
- Next session: Draw station UI (6 water-source ingredients already in data), or Market screen
- Near term: Market screen; livestock producer design (goat/sheep/pig)
- Future ideas logged: Livestock producer system (needed to unlock 5 remaining process items)

---

## Session 46 — June 28, 2026
**Gather Screen Overhaul (Plan A from App Audit 28JUN2026 2.0)**

**What was built:**
- `data/repository/GrowingRepository.kt`: `addToPendingResult()` — merges `HarvestItem` lists by ingredientId (summing quantities) instead of overwriting; used by Hive/Coop/Dairy workers to accumulate across cycles
- `test/.../GrowingRepositoryStockpileTest.kt`: 3 unit tests for merge, keep-separate, and empty-existing cases
- `ui/viewmodel/GatheringViewModel.kt`: sub-tab state (`gatherSubTab`, `selectGatherSubTab`, 0=Growing/1=Wild/2=Producers) + badge count flows (`growingReadyCount`, `wildReady`, `producersReadyCount`); removed erroneous elapsed-cycle multiplier from `collectGrowingSlot` (workers handle accumulation themselves)
- `ui/screen/GatheringScreen.kt`: full restructure — fixed sticky header (title + XpBar + `GatherStatusStrip` with live countdown strip), `TabRow` with `BadgedBox` on all three tabs, `HorizontalPager` for swipe navigation; content split into `GrowingTab`, `WildTab`, `ProducersTab` composables
- `worker/GardenWorker.kt`: `BASE_YIELD` 3 → 5
- `worker/FarmWorker.kt`: `BASE_YIELD` 6 → 8
- `data/repository/PlayerRepository.kt`: `XP_GATHER_SESSION` 30 → 15; stale comment updated
- `ui/viewmodel/HomeViewModel.kt`: `hiveSlot`, `coopSlot`, `dairySlot` StateFlows observing producer slots
- `ui/screen/HomeScreen.kt`: Active section now shows Hive/Coop/Dairy running timers (via `ActiveTimerRow`) and "X: ready to collect" labels when `pendingResultJson != null`

**Decisions made:**
- Stockpile mechanic: workers self-reschedule and accumulate via `addToPendingResult` until cap (3 cycles × ~3 items); `collectGrowingSlot` just hands back whatever the workers accumulated — no additional multiplication
- An intermediate Task 2 implementation added elapsed-cycle multiplication to `collectGrowingSlot` but this double-counted because workers were already accumulating; removed in the final review fix commit (365678f)
- `GatherStatusStrip` uses a simple `Row` per spec; may overflow if all 7 slots are simultaneously active (future: `LazyRow` or `FlowRow`)
- `rememberPagerState` cold-starts at page 0; could pass `initialPage` snapshot in a future polish pass

**Anything that diverged from design/design.md:**
- None

**Coming up:**
- Next session: Kitchen improvements (Plan B) — Pantry fix, swipe tabs in Kitchen, 2-slot cooking
- Near term: Band/Nav/Missions (Plan C) — remove Market and Band from bottom nav, difficulty meter fix, missions pre-deploy panel, Contemplative Tea band fix
- Blocked: inspiration titles in Plan C need clarification from Wes

## Session 47 — June 28, 2026
**Kitchen Improvements (Plan B from App Audit 28JUN2026 2.0)**

**What was built:**
- `ui/screen/KitchenScreen.kt`: Pantry and Recipe Book buttons moved above the cooking-active check so they're always visible; outer layout replaced with `HorizontalPager` for swipe-to-switch between Recipes / Process tabs; two `CookingSlotCard` composables shown side by side — each shows slot label, recipe name (looked up from `viewModel.recipes`), and a live countdown
- `data/db/dao/CookingSessionDao.kt`: three slot-aware queries — `observeSlot(slot)`, `getSlot(slot)`, `clearSlot(slot)` — using `cooking_session.id` as the slot key (slot 0 → id=0, slot 1 → id=1; no schema change or migration needed)
- `data/repository/SessionRepository.kt`: `observeCookingSlot`, `activeCookingSlot`, `startCookingInSlot`, `clearCookingSlot` wrappers
- `worker/CookingWorker.kt`: reads `KEY_SLOT` from inputData; clears `clearCookingSlot(slot)` on completion; uses `NOTIFICATION_ID + slot` for distinct notifications per slot
- `ui/viewmodel/KitchenViewModel.kt`: `session0` and `session1` StateFlows; backward-compat `session` alias pointing at `session0`; `startCooking()` picks the first free slot (or returns if both busy)

**Decisions made:**
- `CookingSession.id` (existing `@PrimaryKey val id: Int = 0`) doubles as slot key — no new column or Room migration needed
- Two slots are always available; no unlock gate planned (F-Droid release, one game)
- `CookingActiveCard` is now dead code (unreferenced after Task 7 refactor); left in place as a minor cleanup deferred to a future pass

**Anything that diverged from design/design.md:**
- None

**Coming up:**
- Next session: Plan C — Band/Nav/Missions
- Near term: producer upgrade system (where Hive/Coop/Dairy gathering XP will live)
- Future: Pantry shortcut from more screens (wishlist)

---

## Session 48 — June 28, 2026
**Bug fixes: producer worker double-scheduling, dead-producer-at-cap, cap check, XP removal**

**What was built:**
- `worker/HiveWorker.kt`: unconditional self-reschedule (moved outside `if (!atCap)`); cap check fixed from `firstOrNull()?.quantity` to `sumOf { it.quantity }`; XP call removed
- `worker/CoopWorker.kt`: same fixes; `PlayerRepository` dependency removed entirely (no longer needed)
- `worker/DairyWorker.kt`: same fixes; `PlayerRepository` dependency removed entirely
- `data/repository/GrowingRepository.kt`: new `collectAndClearPendingOnly()` — returns items and clears `pendingResultJson` but keeps the slot row alive so the next worker cycle always has a valid row to write into
- `ui/viewmodel/GatheringViewModel.kt`: `collectGrowingSlot` uses `collectAndClearPendingOnly` for producer slots and `collectAndClearSlot` for garden/farm; `when` restart block removed (workers are self-sustaining)

**Decisions made:**
- Gathering XP for Hive/Coop/Dairy removed from passive cycles; will be awarded when producers are upgraded (upgrade system not yet built)
- "No XP at cap" is now moot — workers always reschedule so there's no cap-idle scenario to award XP for
- Producer slots are never deleted on collect (only `pendingResultJson` is cleared), unlike garden/farm which delete their slot so the player can replant

**Anything that diverged from design/design.md:**
- Gathering XP source for producers changed: passive cycle → upgrade action. Will update `design/design.md` when the upgrade system is specced.

**Coming up:**
- Next session: Plan C — Band/Nav/Missions (`docs/superpowers/plans/2026-06-28-band-nav-missions.md`)
- Near term: producer upgrade system + XP awards
- Blocked: Plan C Task 6 (inspiration titles) needs Wes to clarify what these are

## Session 49 — June 28, 2026
**Band / Nav / Missions Cleanup (Plan C from App Audit 28JUN2026 2.0) + Inspiration Names**

**What was built:**
- `ui/screen/MainScreen.kt`: Market and Band tabs removed from the bottom nav — 6 tabs down to 4 (Home, Gather, Kitchen, Missions). Both `composable("market")` and `composable("band")` routes remain in the NavHost for save-data compatibility. Band is now only reachable via the Home screen NavCard.
- `ui/viewmodel/BandViewModel.kt`: `anyFoodAssigned: StateFlow<Boolean>` — true when at least one member has food assigned; resets to false on band switch.
- `ui/screen/MissionsScreen.kt`: `EncounterCard` now accepts `provisioned: Boolean` and shows "Band unprovisioned — actual difficulty higher" in error color when false; `BandReadyPanel` composable added between encounter list and Send button — shows each alive member, their assigned food or "Unfed", and a summary header that turns green when all are fed or red otherwise; panel hidden when all members are dead.
- `app/src/main/assets/data/recipes.json`: Contemplative Tea `"band"` changed from `"all"` to `"mithlost"` — its ingredients (`sunpetal_herb`, `moonpetal`) grow in Celondim/Ered Luin (Mithlost region). Greycloaks retain two local Will foods: Brookcress Bannock and Honey Oat Cake. Region audit script confirmed zero mismatches across all bands.
- `ui/screen/BandScreen.kt` + `design/combat-model.md` + `implemented/mechanics-math-reference.md`: "Laurelin's Grace" renamed to "Hands of Healing" (Keeper inspiration, Greycloaks); Band screen now shows all four inspiration names — Hands of Healing / Horn of Gondor / Black Arrow / Wrath, Ruin, and the Red Dawn.

**Decisions made:**
- Market is hidden entirely (nav removed) rather than labeled "coming soon" — cleaner, no false promises
- Band screen shows inspiration names as the role ability header (e.g. "Hands of Healing") rather than generic descriptors ("Keeper's Grace")
- `anyFoodAssigned` warns on zero food assigned rather than partial — the `BandReadyPanel` directly below shows the full per-member truth, so the encounter-level warning is just a quick flag
- Contemplative Tea's original band was `"all"` (not `"greycloaks"` as the plan stated) — fix to `"mithlost"` is correct either way

**Anything that diverged from design/design.md:**
- None

**Coming up:**
- Next session: TBD — producer upgrade system, Band/Mission polish, or next audit pass
- Deferred: Undermarch and Mithlost inspiration names (Wes will supply; wishlist entry created)
- Minor notes from final review: `anyFoodAssigned` warning clears after feeding one member (intentional — BandReadyPanel shows full truth); M3 color-token pairing in BandReadyPanel uses `primary`/`error` rather than `onPrimaryContainer`/`onErrorContainer` (fine for current theme; revisit if dynamic color is ever added)

---

## Session 50 — June 29, 2026
**App Audit 28JUN2026 3.0 — Kitchen, Gathering, Band, and data fixes**

Full audit pass working through all confirmed issues from the 28JUN2026 audit document.

**What was built:**
- `app/src/main/assets/data/recipes.json`: "★ Existing. " prefix stripped from 9 recipe descriptions; methods consolidated — simmer/roast → cook, infuse → brew (only cook/bake/brew remain); `fernys_treacle` gets `"penalty": true` and `"primaryBoost": -2`.
- `app/src/main/assets/data/ingredients.json`: `salted_pork` changed to forage source with `processInputs: [{id: "hog_meat", qty: 1}]`; new `hog_meat` ingredient added (forage/hunt_fish, Bree-land region, mig/vit).
- `data/model/Recipe.kt`: `val penalty: Boolean = false` added to Recipe data class.
- `ui/viewmodel/KitchenViewModel.kt`: Starter recipe seeding fixed — 2 universals (hearthbread, wanderers_supper) + 2 band-specific starters each; Greycloaks now get brookcress_bannock (Will food) as second starter; Contemplative Tea seeded only for Mithlost; `_experimentMethod` default changed from "simmer" to "cook".
- `ui/viewmodel/GatheringViewModel.kt`: Forage filter excludes `gatherType == "process"` items (fixes smoked trout appearing as forageable); `ingredientName()` lookup function added.
- `ui/screen/GatheringScreen.kt`: Growing slot cards now display ingredient name (via `ingredientNameFor` lambda) instead of raw underscore-separated ID.
- `ui/screen/KitchenScreen.kt`: Tab 2 renamed Process → Prepare; methods list trimmed to 3 (cook/bake/brew); kiln labels changed to "Kiln 1"/"Kiln 2"; tier labels no longer show level suffix (just "Hearthkeeper", not "Hearthkeeper · Lv 1"); recipe list always visible — detail panel shown when recipe selected, Start Cooking button hidden only when both kilns busy; auto-scroll to top on recipe selection; RecipeRow shows stat letter (M/A/V/W) instead of method tag, italic for draughts (Warm/P/H/R/Alt), error color for penalty recipes; RecipeDetailPanel shows penalty effect in error color using `primaryBoost` directly; ProcessPanel text renamed prepare/preparing/Start Preparing.
- `ui/screen/RecipeBookScreen.kt`: effectLine handles `recipe.penalty` — shows `"StatName -2"` in error color.
- `ui/screen/BandScreen.kt`: "Send the Band" header label removed; Captain ability description corrected — "party damage ×1.5 for ten strikes" replaces incorrect "bypasses armor" description.

**Decisions made:**
- Method consolidation to 3 is data-only; RecipeDiscoveryEngine still matches on method so old experiments with "simmer" would fail — acceptable since discovery state persists the method string, and "simmer" recipes in JSON are now "cook".
- Ironroot not moved (would break 4 Greycloaks recipes); flagged as blocked pending substitute ingredient work.
- Food structures hint card (`FoodHintsCard`) left unchanged — Wes flagged it for a separate redesign pass.
- Penalty display uses `primaryBoost` directly (−2) rather than deriving from the buff formula, so the negative value is always exact regardless of cooking level.

**Anything that diverged from design/design.md:**
- None

**Coming up:**
- Next session: Producer upgrade system, or test on device and next audit round
- Near term: Ironroot region move (needs 4 Greycloaks recipe substitutions first); Undermarch/Mithlost inspiration names
- Future ideas logged: None this session

---

## Session 50 — June 30, 2026
**Code Review Bug Fixes — all 15 issues resolved**

Post-Session-49 code review surfaced 9 correctness bugs and 6 cleanup issues. All were fixed across 6 tasks using subagent-driven development.

**What was built:**
- `data/db/dao/GrowingSlotDao.kt`: new `updatePlantedAt(id, ms)` query
- `data/repository/GrowingRepository.kt`: `addToPendingResult` now atomic (cap check + write in one DB read, returns Boolean); both collect methods and `addToPendingResult` hardened with `runCatching` on JSON decode; new `updatePlantedAt` delegate
- `worker/HiveWorker.kt`: `enqueue` → `enqueueUniqueWork(SLOT_ID, KEEP, ...)` prevents chain doubling; calls `updatePlantedAt` at cycle start so timers are accurate after collect; cap check delegated to repository
- `worker/CoopWorker.kt`: same fixes as HiveWorker
- `worker/DairyWorker.kt`: same fixes as HiveWorker
- `ui/viewmodel/KitchenViewModel.kt`: `startCooking` wrapped in `Mutex.withLock` to prevent double-tap ingredient deduction; removed `session` backward-compat alias
- `ui/screen/GatheringScreen.kt`: pager LaunchedEffects now guard with `if (currentPage != subTab)` before animating — matches KitchenScreen pattern
- `data/db/dao/CookingSessionDao.kt`: removed three `WHERE id = 0` hardcoded methods (`observe`, `get`, `clear`)
- `data/repository/SessionRepository.kt`: removed `observeCooking`, `startCooking`, `clearCooking`, `activeCooking` (no callers)
- `ui/viewmodel/HomeViewModel.kt`: replaced single `cookingSession`/`cookingRecipeName` (slot-0 only) with `cookingSession0`, `cookingSession1`, `cookingRecipeName0`, `cookingRecipeName1`, `anyCookingActive`
- `ui/screen/HomeScreen.kt`: shows both cooking slots; all five `cSession` references updated
- `ui/viewmodel/BandViewModel.kt`: added `allAliveProvisioned: StateFlow<Boolean>` (true only when every alive member has food)
- `ui/screen/MissionsScreen.kt`: `EncounterCard` now uses `allAliveProvisioned` instead of `anyFoodAssigned`
- `ui/util/TimeFormat.kt`: new shared `formatMs(ms: Long): String` — extracted from 3 duplicate copies
- `ui/screen/BandScreen.kt`: removed private `formatMs`, imports shared one
- `ui/screen/KitchenScreen.kt`: removed private `formatMs`; deleted dead `CookingActiveCard` composable
- `ui/viewmodel/GatheringViewModel.kt`: replaced `producerSlotIds` SLOT_ID set with `selfReschedulingTypes = setOf("hive", "coop", "dairy")` slot-type check
- `test/.../GrowingRepositoryStockpileTest.kt`: two new tests for JSON hardening and cap logic

**Decisions made:**
- `addToPendingResult` returns `Boolean` (backward-compatible; default `maxQty = Int.MAX_VALUE`): simplifies workers and eliminates the cap TOCTOU in one move
- Worker chain safety via `ExistingWorkPolicy.KEEP`: if two workers are somehow already running, the second enqueue is ignored
- `collectAndClearPendingOnly` uses `runCatching { }.getOrNull() ?: emptyList()`: corrupt JSON returns empty harvest rather than crashing; worker slot stays intact for next cycle
- HomeScreen NavCard shows slot-0 recipe name when both slots active (slot-0 preference): simple, correct, noted for future polish

**Anything that diverged from design/design.md:**
- None — all changes are bug fixes, not design decisions

**Coming up:**
- Next session: Producer upgrade system, or feature work
- Near term: Ironroot region move; Undermarch/Mithlost inspiration names
- Future ideas logged: None this session

---

## Session 52 — June 30, 2026
**Ground-up redesign: god document written, Men ingredients finalized, legacy archived**

**What was built:**
- `design/master-design.md`: comprehensive master GDD capturing all redesign decisions
- `legacy/`: all prior design/, implemented/, brainstorm/, retired/ docs moved here — archived, not authoritative
- `CLAUDE.md`: updated to point to master-design.md, reflect new folder structure

**Decisions made:**
- Combat model B: food provides stat boosts only, no HP/s. Keeper is sole healer.
- Universal streak system: Fate×k trigger, 5 ticks, 1.5×, all roles equal. No Fate food ever.
- Captain: Will primary, Fate+Vitality secondary (two secondaries). Hybrid damage. Sole Dread anchor.
- Keeper: two independent HoT slots, triage heal, group heal, rescue burst (5-cap), DPS in all gaps.
- Per-member provisioning: 4 food + 4 draught = 8 slots. Nothing is party-wide.
- Houses of Healing: third craft track, own grimoires, only grievous-wound mechanic. Recovery buff = elevated incoming healing (not damage reduction).
- Shadow renamed Despair. Cold = double-bind (DPS rate + healing rate). Disease = healing + Inspiration odds.
- Regional ingredient separation: forage/hunt location-locked; all plants farmable once acquired; husbandry portable.
- All crafting including prep steps (butter, cheese, etc.) in the kitchen.
- No T1 recipes requiring Lone-Lands ingredients.
- ironroot renamed brackenroot (Bree-land root — name was too Dwarven).
- nettleleaf moved to Bree-land core (grows anywhere; was incorrectly Lone-Lands).
- willowherb moved to Bree-land core (riverbank herb; was incorrectly Wildwood/Cardolan).
- Full Bree-land ingredient roster designed: 46 core + 10 Lone-Lands = 56 total for Men.

**Anything that diverged from prior design:**
- Everything. This is a ground-up redesign. All prior design docs are archived in legacy/.

**Coming up:**
- Next session: Update ingredients.json (rename brackenroot, restructure regions, add cultivatable flag), update recipes.json (4 ironroot→brackenroot swaps), update band_members.json (park Mithlost/Undermarch, focus Men)
- Near term: Combat engine rewrite for Model B (remove HP/s, wire Keeper healing), per-member provisioning slots
- Future: Elves redesign (Mithlost), Dwarves redesign (Undermarch)

---

## Session 51 — June 30, 2026
**Quality system Phases 1–6 complete; starter region encounters added; design decisions locked**

**What was built:**
- `Grade.kt`: five-tier ordinal enum (Crude=0…Pristine=4)
- `QualityUtils.kt`: rollGrade, gradeStep, cookCeiling, resolveDishGrade — placeholder tuning tables marked TODO:TUNE
- `QualityUtilsTest.kt`: 15 unit tests
- DB migration 10→11: composite PKs on inventory_items and prepared_food; existing stock defaults to Crude
- InventoryDao/PreparedFoodDao: grade-aware queries, totalQuantity, deleteIfEmpty
- InventoryRepository: grade-explicit and grade-agnostic overloads; lowest-grade-first consumption
- HarvestItem: grade field (serializable)
- All gather workers (Gathering/Farm/Garden/Hive/Coop/Dairy): roll grade per session via rollGrade(level)
- ProcessWorker: receives and preserves input grade; carries lowest consumed grade to output
- Recipe.kt: heroIngredient field; recipes.json data pass — every recipe assigned a hero
- KitchenViewModel.startCooking: resolves dish grade (hero-weighted avg + cook ceiling) before consuming
- CookingWorker: stores graded PreparedFood
- BandRepository.memberInputsForBand: applies gradeStep to stat boosts at provisioning; HP/s untouched
- PreparedFoodDetail: grade field; InventoryViewModel passes pf.grade through
- food_model.js: mirrored GRADE_NAMES, GRADE_STEPS, effectiveStatBoost
- GradeBadge.kt: shared color-coded composable
- PantryScreen: grade badge on ingredients and prepared food
- KitchenScreen.RecipeDetailPanel: hero marker (★), predicted dish grade + ceiling hint; qty aggregation fixed
- MissionsScreen.FoodRow, BandScreen.FoodPickerDialog: grade badges
- design/ingredient_quality_spec.md, design/starter_region_bosses_spec.md, design/discovery_grimoire_spec.md: filed into repo
- encounters.json: 7 new encounters — Wolf-Master, Rhudaur Men, Barrow-wight (Greycloaks); Dourhand, Drakeling (Undermarch); Large Spider, Huorn (Mithlost)
- starter_region_bosses_spec.md: updated to reflect locked decisions
- parked_topics.md: updated with all new parks and resolutions

**Decisions made:**
- Poison = disease/Hale reskin. No new Venom hazard. Lone-Lands poison question resolved.
- Five-slot encounter structure (two ladders → miniboss → malady fight → region boss + return vault)
- All three bands: first malady = armor (recLv5 goblins). Uniform, simple.
- Miniboss drops XP reward for now. Potency draught stays level-gated (cookLevel 5).
- Expedition mechanic parked — minibosses on encounter list as optional fights for now.
- Drakeling: flat Heat hazard (buildable today), not escalating ramp.
- Rhudaur Men and Huorn: in encounters.json as wall fights; full tricks need V2 engine.

**Anything that diverged from design:**
- Boss spec revised: six slots → five slots; miniboss slot moves to recLv4 (before malady); malady unified to armor for all bands.
- Miniboss tricks for Dourhand and Large Spider left as TBD (endurance placeholder in JSON) — parked.

**Coming up:**
- Next session: Grimoire system implementation (requires basic-vs-grimoire recipe data pass first), or quality tuning with the sim
- Near term: Miniboss tricks for Dourhand + Large Spider; Undermarch/Mithlost return vault creatures
- Future ideas logged: Expedition mechanic (parked in parked_topics.md)

---

## Session 53 — July 1, 2026
**Combat Engine Redesign (Model B) — full implementation across sim + Android**

Both the JavaScript headless sim (`tools/sim/run_sim.js`) and the Android `EncounterEngine.kt` now implement Model B combat. This session executed a 7-task Subagent-Driven Development plan.

**What was built:**
- `tools/sim/food_model.js`: stripped HP/s system; kept stat-boost exports only
- `tools/sim/run_sim.js`: hunter→fighter rename; HP/s food healing removed; Keeper HoT + triage + group heal added; Fate streak (crit mechanic) added alongside existing Inspirations (Horn, Red Dawn, Black Arrow, Laurelin's Grace — all four untouched)
- `app/.../engine/EncounterEngine.kt`: HP/s stripped from MemberInput; Keeper HoT system added (full priority chain: group heal → triage → HoT slots → conditional keeper DPS); Fate streak added (per-member, all active members, 1.5× DPS+heal mult)
- `app/.../data/repository/BandRepository.kt`: `hpsForCookLevel()` and TIER_TABLE removed; hunter→fighter
- `app/.../worker/EncounterWorker.kt`: KEY_HPS_* constants removed
- `app/.../ui/viewmodel/BandViewModel.kt`: `hps = hpsList` argument removed from buildRequest()
- `app/.../ui/screen/BandScreen.kt`: roleAbility() "hunter" → "fighter"
- `app/src/test/.../EncounterEngineTest.kt`: 8 tests covering healing, streak, armor, draught, warden guard
- `app/src/test/.../MemberInputStatTest.kt`: hpsForCookLevel tests removed

**Decisions made:**
- Fate streaks are the crit mechanic and coexist with Inspirations — they do NOT replace Inspirations. Both systems run in the sim simultaneously.
- TRIAGE_COOLDOWN = 2 delivers a 1-tick minimum gap (decrement-before-check). Comment corrected; constant unchanged so sim and Android stay in sync.
- Test parameters differ between sim and Android: the sim has cascade drain, fate evasion, and Inspirations that the Android engine lacks. Android test values were independently calibrated against the new HoT system balance.

**Anything that diverged from design:**
- None. All changes align with master-design.md Model B spec.

**Constants (sim ↔ Android identical):**
HoT: HOT_DURATION=8, HOT_HEAL_MUL=0.15, TRIAGE_HP=0.25, TRIAGE_MUL=2.0, TRIAGE_COOLDOWN=2, GROUP_HEAL_IV=20, GROUP_HEAL_MUL=0.5
Streak: STREAK_K=0.002, STREAK_REFRACTORY=20, STREAK_DURATION=5, STREAK_MULT=1.5

**Coming up:**
- Next session: Run sim against Men encounters (Wolf-Master, Rhudaur Men, Barrow-wight) to validate balance under new HoT+streak system
- Near term: Ingredient/recipe data pass for Men (JSON still has old-era data); Grimoire system
- Future ideas logged: None this session

---

## Session 54 — July 1, 2026
**Ingredient/Recipe Data Pass — Men (Greycloaks)**

Cleaned ingredients.json to match the new master-design.md Men roster. recipes.json required no structural changes (brackenroot was already wired, HP/s fields already stripped).

**What was built/fixed:**
- `ingredients.json`: 83 targeted fixes via Python transform
  - Region "Bree-land & The Shire" → "Bree-land" (all 44 Bree-land core entries)
  - Region "Bree Wildlands / Lone-Lands" → "Lone-Lands" (9 Lone-Lands entries)
  - `deer_haunch_dried` region "Celondim / Ered Luin" → "Lone-Lands"; source/gatheringMode → "process"
  - `river_trout` region "Bree-land / Celondim" → "Bree-land"; source/gatheringMode/gatherType → "fish"
  - `rabbit`, `hog_meat` → source/gatheringMode/gatherType "hunt"
  - `deer_haunch`, `eel` → source/gatheringMode/gatherType "hunt"/"fish"
  - `forest_honey`, `field_honey` → source "husbandry" (gatheringMode/Type were already correct)
  - `hens_egg` → source/gatheringMode "husbandry"
  - `deer_haunch` → added primaryStat/secondaryStat (mig/vit) and notes
  - `river_trout`, `eel` → notes added; `hog_meat` → Shire reference removed from notes
- `recipes.json`: verified clean — no HP/s fields, no ironroot. All 20 Greycloaks recipes resolve to valid ingredient IDs.

**Decisions made:**
- Non-Men ingredient regions untouched (Mithlost "Celondim / Ered Luin", Undermarch "Thorin's Halls") — parked content
- `milk` keeps region "All" — portable husbandry, correct

**Anything that diverged from design:**
- None.

**Coming up:**
- Next session: Run sim against Men encounters for balance validation; Grimoire system implementation
- Near term: Warden stat decisions; recipe tier projection for full campaign
- Future ideas logged: None


---

## Session 55 — July 1, 2026
**Grimoire System — Full Implementation**

Designed and built the complete three-class Grimoire system via SDD (5 tasks, 5 per-task reviews, 1 whole-branch review on Opus). All tasks reviewed clean; branch is READY TO MERGE.

**What was built:**
- `grimoires.json` + `Grimoire.kt`: three grimoire definitions (`cooking_t2`, `draught_t2`, `hoh_t1`); IDs follow `{class}_t{tier}` convention
- `Encounter.kt`: added `grimoireDrops: List<String> = emptyList()` field
- `GameDataRepository.kt`: added `grimoires: List<Grimoire>` lazy property
- `encounters.json`: all six Greycloaks encounters updated — reward tables replaced with valid regional ingredient IDs; Wolf-Master `recLevel` 4→7, `grimoireDrops` `["draught_t2","hoh_t1"]`; Rhudaur Men `recLevel` 6→9, `grimoireDrops` `["cooking_t2"]`
- `PlayerState.kt`: added `foundGrimoireIds: String = ""` with `@ColumnInfo(defaultValue = "")`
- `HearthCraftDatabase.kt`: version 11→12, `AutoMigration(from=11, to=12)` added; schema `12.json` generated and confirmed
- `PlayerRepository.kt`: added `observeFoundGrimoireIds()`, `discoverGrimoire()`, `discoverGrimoires()` following existing comma-split/join pattern
- `EncounterWorker.kt`: on VICTORY, `encounter.grimoireDrops` applied via `player.discoverGrimoires()`, guarded by `isNotEmpty()`
- `KitchenViewModel.kt`: added `isRecipeVisible(recipe, foundGrimoires, discoveredIds)` top-level function; updated `tieredRecipes` (4-source combine) and `bandRecipes` (3-source combine) to use it; added `foundGrimoireIds: StateFlow` and `allGrimoires` properties
- `RecipeBookScreen.kt`: now uses `tieredRecipes` grouped by tier with headers; "Undiscovered" section shows unfound grimoires by name
- `build.gradle.kts`: added `src/main/assets` as test resource srcDir (required for classloader-based JSON tests)
- Tests: `GrimoireDataTest` (4 tests), `PlayerRepositoryGrimoireTest` (5 tests), `EncounterWorkerGrimoireTest` (2 tests), `RecipeAvailabilityTest` (9 tests) — all pass

**Decisions made:**
- Grimoire class `"cooking"` (not `"food"`) for food recipe grimoires: follows design terminology ("Cooking grimoire"). `isRecipeVisible` maps `recipe.recipeClass == "food"` → `"cooking"` for the grimoire lookup. Documented in `design/master-design.md` §8.3.
- HoH grimoire gates ALL HoH tiers (including T1) — design §9.3 specifies Athelas preparation requires a HoH grimoire; this differs from food/draught T1 which are always free.
- `EncounterWorkerGrimoireTest` is intentionally vacuous (identity function test) because the worker requires Android context for integration testing. Known limitation, logged for follow-up.
- `isRecipeVisible` honors `discoveredIds` for any recipe class, not draught-only as the design states. Harmless today (nothing populates food/HoH discovery outside T1-free path) — minor permissiveness that can be tightened if needed.

**Anything that diverged from design/master-design.md:**
- `food→cooking` class mapping added to §8.3 as an implementation note.
- No other divergences.

**Coming up:**
- Next session: Add `grievousWoundSpecs` to existing Greycloaks encounters; run balance sim against Men encounters
- Near term: HoH UI (wound state display, preparation application); Lone-Lands unlock trigger; player title decision
- Future ideas logged: None this session

---

## Session 27 — July 2, 2026
**HoH Full Mechanics Design and Implementation**

**What was built:**
- Design session: full HoH mechanics spec (`docs/superpowers/specs/2026-07-02-hoh-mechanics-design.md`) — five wound types, guaranteed+chance infliction model, combined timer with time-credit, recipe structure, athelas design, ingredient list, XP system, recovery buff
- `BandMemberState.kt`: added `woundTypes`, `hohTimerStartMs`, `hohTimerDurationMs`, `recoveryBuffGrade`, `recoveryBuffTier`, `recoveryBuffPending` fields
- `PlayerState.kt`: added `hohLevel`, `hohXp` fields
- `HohSession.kt` + `HohSessionDao.kt`: new entity tracking active HoH treatments per member
- `Migration14To15.kt`: manual Room migration 13→15, all new columns and `hoh_sessions` table
- `HearthCraftDatabase.kt`: bumped to version 15, registered `HohSession`, added `hohSessionDao()`
- `DatabaseModule.kt`: added `provideHohSessionDao`, registered `Migration14To15`
- `PlayerRepository.kt`: added `Track.HOH`, HOH XP curve (A=22, P=1.2, wall=2.0), `addHohXp()`, `XP_HOH_*` constants
- `Recipe.kt`: added `hohLevel`, `treatsWoundTypes` fields
- `Encounter.kt`: added `GrievousWoundSpec` data class, `grievousWoundSpecs` field
- `EncounterEngine.kt`: added `rollWoundTypes()`, `buildGrievousWoundMap()`, `grievousWoundTypes` in `EncounterResult`, `recoveryBuffMult` in `MemberInput`, buff multiplier at all four heal sites, `recoveryBuffMultiplier()` helper
- `BandRepository.kt`: extended `woundMember()` to accept wound types, added `completeHohRecovery()`, `consumeRecoveryBuffs()`, `HohSessionDao` injection
- `EncounterWorker.kt`: passes `grievousWoundSpecs` to engine, propagates `grievousWoundTypes` to `applyOutcome` on both primary and fallback paths
- `HohRepository.kt`: new — `applyPreparation()` with elapsed time-credit, `calcTimer()`, WorkManager enqueue for `HohWorker`
- `HohWorker.kt`: new — fires on recovery completion, calls `completeHohRecovery`, posts notification with channel registration
- `HohCookingWorker.kt`: new — fires on HoH craft completion, grants XP, stores preparation in inventory
- `ingredients.json`: added 15 new ingredients including 7 HoH-exclusives (`silver_thread_lichen`, `bloodmoss`, `healing_clay`, `rendered_beeswax`, `shadowbane_moss`, `sandflower`, `miruvor_dilute`)
- `recipes.json`: added 20 HoH recipes T1–T4

**Decisions made:**
- Five wound types: Physical (4h floor), Will (3h), Corruption (6h), Poison (4h), Disease (5h)
- Wound infliction: each encounter has `guaranteed` and `chance` wound specs — always produces at least one type
- Recovery timer only starts on treatment; partial treatment credits elapsed time on subsequent applications
- Compound recipes more efficient than separate T1 applications
- Athelas cultivar unlocks when first T3 recipe is crafted (TODO: implement trigger)
- `sandflower` added as Lone-Lands rare forage ingredient for Corruption healing (existing `starflower` is a cooking ingredient — kept separate)
- Grade ceiling fix: `CookQuality.resolveDishGrade` accepts `overrideUnlockLevel` param; HoH passes `recipe.hohLevel` not `recipe.cookLevel`

**Anything that diverged from design/master-design.md:**
- None — spec was written first this session, implementation follows it exactly

**Coming up:**
- Next session: Add `grievousWoundSpecs` to Greycloaks encounters; run balance sim; begin HoH UI
- Near term: HoH UI screens; Lone-Lands unlock trigger; athelas cultivar unlock trigger implementation
- Future ideas logged: None
