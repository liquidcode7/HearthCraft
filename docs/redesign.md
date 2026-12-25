# HearthCraft redesign: Claude Code prompt

> **Folded in (25 December 2026).** The design now lives in `design/master-design.md` and the phase plan in `docs/roadmap.md`. Where they differ from this, they win. Kept as the original brief, and for section 9, which describes the code before the redesign.

---

## Your task

We are reworking HearthCraft around a smaller first version. Follow `CLAUDE.md` as usual, with these changes for this job:

1. **Start with the audit (Phase 0, section 11), then documents (Phase 1). Write no game code until I approve both.**
2. Treat DECIDED items as settled. Treat PROPOSED items as the working plan, and list them for me at the end of Phase 1 so I can confirm them. If something isn't covered here, ask me instead of guessing.
3. `docs/journal.md` (stops July 5) and `docs/roadmap.md` (June) are out of date. The real status is at the bottom of `docs/superpowers/plans/2026-07-04-audit-quick-fixes.md`, plus the git log to July 13.
4. Where this prompt conflicts with `design/master-design.md`, this prompt wins. Update the design doc to match.
5. The design doc describes some things the code doesn't do. Section 9 lists the ones we know about. Check the code before you rely on a claim in either document.

---

## 1. What we're making

- **[DECIDED]** The game is set in Middle-earth.
- **[DECIDED]** The food should feel really homey.
- **[PROPOSED]** It's a personal project for now. Remove the F-Droid release as a goal. A public release would need the rights holders' permission first.
- **[PROPOSED]** Keep all names, places and story text in the data files, not hardcoded in Kotlin.
- **[PROPOSED]** Tone in one line: the world is hard, and the meal is the one warm thing in it. This replaces the unsettled "cozy vs. tragic" note in the wishlist.
- **[DECIDED]** There is one band, and it's a mixed company of different peoples (section 4). The player is its hobbit provisioner.
- **[PROPOSED]** The separate Elf and Dwarf bands stay parked. Remove the choice of people at the start.
- **[PROPOSED]** The test for any new rule: if you can't explain it to a player in one short sentence, leave it out.

## 2. The journey

**[DECIDED]**
- The band starts in Bree-land and follows the Fellowship's route east. The first version ends at Rivendell, which has harder dungeons or raids and higher-end cooking. Hollin, Caradhras, Moria and beyond come later.
- Each zone has its own level range, food, ingredients and challenges.
- The band moves around the Fellowship, sometimes ahead of them on the road and sometimes behind. It is not fixed either way.
- Bree-land's main path has no ailments. A hidden boss may have one.

**[PROPOSED]**
- Each fight says where the band is: **ahead** (scouting, clearing the way) or **behind** (dealing with what was stirred up, or what is following).
- Apart from that one night under the same roof, the band never meets the Ring-bearer's party on the road. Nothing they do changes the book's events.

**[DECIDED]** How they get caught up in the fate of the Ring:
- The hobbit cooks at the Prancing Pony in Bree, and the company lodges there. The Bree-land chapter is ordinary trouble around town in the summer and autumn before Frodo arrives.
- The chapter ends on the night Frodo's party stays at the inn. The hobbit cooks their supper without knowing who they are. In the night the Black Riders come.
- By morning, Strider has left with four hobbits. Butterbur is sick with guilt, because he forgot to send on a letter Gandalf left with him months ago. He asks the company to look out for them on the road.
- So they go because someone asked, and because it was right. They don't know about the Ring until Rivendell.
- Strider's party keeps off the road and goes through the wild. The company takes the road, which is why they're sometimes ahead and sometimes behind.
- Each has a reason to say yes. Aldric is kin to the Rangers. Cael was sent from Rivendell to watch the road. Borin has heard that a messenger from Mordor came to the Dwarves asking about a hobbit and a ring. Mira's home is Bree.

**[PROPOSED]** At Rivendell they learn the truth and join Elrond's scouts, who search the land for about two months before the Fellowship leaves. That's what the raids are.

**[PROPOSED]** The zones:

| Zone | Levels | New challenge | Main boss |
|---|---|---|---|
| Bree-land | 1–10 | Feeding the band well | Wolf-Master |
| Lone-lands | 11–20 | Armor, and dread around Weathertop | Rhudaur Men |
| Trollshaws | 21–30 | Huge hits and fatigue | Troll band |
| Rivendell | 30 | Raids that mix everything | To design |

## 3. Fights

**[DECIDED]** There are different types of fight, and each has its own way to win. More types can come later.

**[PROPOSED]** The first three types:

| Type | How you win | Favors |
|---|---|---|
| Defeat | Bring it down before it overwhelms you. It gets more dangerous the longer it lasts | Racing |
| Hold | Still be standing when time runs out. It can't be killed | Outlasting |
| Fend off | Hurt it enough that it gives up, partway through its health. It hits very hard until then | A mix |

- The test for a new type: it must need a different food plan. If two types want the same meals, they are the same type.
- The mission screen names the type and how to win, in one plain line, before the player picks food.
- The troll fight is a Hold until dawn, when they turn to stone.

**[DECIDED]** The player picks which fight to take on, and prepares for it. Good preparation is what wins.

**[PROPOSED]** A break in the middle of each fight:
- Halfway through, the band falls back to catch their breath and the player sees how it's going.
- The player can send one thing they packed: a draught, a meal or a poultice.
- If they aren't there, the band carries on without it after a few minutes. It's never required.
- Today the whole result is worked out when the fight starts. It would need to be worked out in two halves.

### Inspirations

**[DECIDED]**
- An inspiration is a last, desperate act that turns the tide, as in the books. They're powerful and unique to each character, but not so rare that players don't know about them.
- They come in a **Dark Hour**, when the fight is about to be lost. A fight can have more than one.
- Food raises the chance of one popping, but never its power. The overall chance in a fight stays under 80%.
- One inspiration makes the next more likely.

**[PROPOSED]** When a Dark Hour comes. Both must be true:
1. Someone is down and isn't getting back up: they're out for good, or the Keeper is down or has used all his pick-ups (5 per fight today).
2. A second person is down too, or below 35% health.

- At least one person must still be standing to answer.
- Each new Dark Hour needs someone new to go down and stay down. Someone who was brought back counts as new if they fall again.
- The fight slows and the screen darkens, so the player knows what this is.

**[PROPOSED]** The roll: one per Dark Hour for the whole band, set by the average food quality of whoever is still standing. If it pops, pick at random from those standing who haven't had theirs yet. Each person's inspiration can pop once per fight.

| No food | Crude | Common | Fine | Superb | Pristine |
|---|---|---|---|---|---|
| 15% | 20% | 25% | 30% | 35% | 40% |

**[PROPOSED]** Hope Kindled: when one pops, the band is kindled for 60 seconds. After 30 seconds, someone else who is standing gets a roll at a flat 50%, with no new Dark Hour needed. If it pops, the band is kindled again. The longest chain is four.

**[PROPOSED, except where marked]** What each one does:

| Who | Inspiration | Effect |
|---|---|---|
| Aldric | Red Dawn | **Everyone gets back up, even someone out for good, and everyone hits harder for a while (DECIDED).** Everyone heals 50% of their health, loses 2 wounds, and is freed from ailments. Damage doubles for 60 seconds, with no cost afterward |
| Borin | Baruk Khazâd! | For 30 seconds he takes every hit meant for anyone and can't go down. He heals to full first. At the end he strikes back with all the damage he took |
| Cael | Grace | **Brings back one person who is out for good (DECIDED),** with all their wounds cleared, at 40% health. If nobody is out, he clears the most wounded person's wounds. He also gets 3 pick-ups back, and for 30 seconds his healing is doubled and his healing shield can grow twice as big |
| Mira | Black Arrow | **One huge hit, based on the enemy's max health (DECIDED):** start at 25%. Armor doesn't reduce it and Red Dawn doesn't double it. In a Hold fight, it takes 15% off the clock instead |

- Anyone who was out for good and got up through Red Dawn still goes to the Houses of Healing afterward. Someone Grace brought back doesn't, unless they go out again.
- Each character's page shows their inspiration from the start, with a line of story. The battle report says whether a Dark Hour came and who answered.
- Remove Fate from inspirations. It still drives streaks.
- This replaces the four separate triggers in the code and in section 6.3 of the design doc, and Red Dawn unlocking the others.

**Check in the sim:** how often a Dark Hour comes, how often a band wins from there, and that a wrong plan still wins under 25% of the time. If inspirations save too many bad plans, lower the chances before weakening the effects. Also check that Borin's strike doesn't end hard-hitting fights by itself.

**[PROPOSED]** Bree-land's fights:

| Fight | Type | What it teaches |
|---|---|---|
| Neekerbreekers | Hold | A slow drain. Racing fails, because the swarm can't be killed |
| Wolves | Fend off | Fast, frequent hits. Break the pack's nerve |
| Wolf-Master (main boss) | Defeat | Hard hits on everyone. Outlasting fails, because the pack keeps growing |
| Barrow-wight (hidden boss) | Defeat | Cold, which slows both damage and healing |

**[PROPOSED]** The Barrow-wight side quest:
1. You find the barrow and probably lose. The report says the cold got into them.
2. That loss gives the clue for the Warmth draught (section 5, Recipe discovery).
3. You go back prepared and win.
4. You find the Barrow-blade (section 6).

## 4. The band

**[PROPOSED]** The company, changing the existing characters as little as possible:

| Role | Who | People |
|---|---|---|
| Captain | Aldric | Man, of the old chieftains' line |
| Warden | Borin Ironmantle (DECIDED) | Dwarf. Moved over from the parked Undermarch band, replacing Hollis |
| Keeper | Cael | Elf. He already keeps a journal reaching back to the Elder Days. Sent from Rivendell to watch the road |
| Fighter | Mira | Woman of Bree, raised in the company |
| Provisioner | The player (DECIDED) | Hobbit. Never fights |

- No racial stats or bonuses. A character's people shows in who they are, how they talk and what they like to eat.
- **They have no name (DECIDED).** They aren't trying to found anything. The game calls them "the company." Remove "Greycloaks" from everything the player sees. Where this prompt says Greycloaks, it means the existing data.
- The field book (section 5) is Cael's journal, shared with the player.

**[DECIDED]** Each character has two stats that matter, and they do different things: one helps win faster, one helps last longer. That makes a single-stat dish a real choice.

| | Win faster | Last longer |
|---|---|---|
| Captain | Might: physical damage, and a stronger presence | Will: Light damage, and the hands of a healer |
| Warden | Might: hits harder | Vitality: more health |
| Fighter, melee | Might: big damage, some toughness | Vitality: more health |
| Fighter, ranged | Agility: big damage, some dodge | Vitality: more health |
| Keeper | Will: stronger magic and healing | Vitality: stays standing to keep healing |

The Fighter rows, and what Will does, are DECIDED. The rest of the table is PROPOSED.

**[PROPOSED]** Every stat also protects everyone in one way:

| Stat | What it does for everyone |
|---|---|
| Might | Toughness: each hit hurts a little less |
| Agility | Dodge: a chance to avoid a hit completely |
| Vitality | Health |
| Will | Resists dread (DECIDED) |

- Toughness and dodge only work against hits, never against a steady drain. Health works against both.
- Keep toughness and dodge clearly weaker than the survival you'd get from Vitality food. Otherwise the damage stat is always the best pick.
- The ranged Fighter has less base health than the melee Fighter and relies on dodge. Their damage is equal.
- For the Warden and Fighter, Will only resists dread. It never frightens or weakens enemies, for anyone (DECIDED).

### The Captain

**[DECIDED]**
- He is the heart of the game, modeled on Aragorn. He fights, heals and inspires, good at all three and master of none. Playing without him should feel frightening.
- His total damage is below the Fighter, about even with the Keeper, and above the Warden.
- His damage is half physical and half Light. The Light half is the terror he strikes into enemies, like Aragorn at the Pelennor Fields with the Star of Elendil on his brow. That terror is flavor text, not a separate effect.
- He has the hands of a healer.

**[PROPOSED]**
- **Even stats:** give him equal starting Might and Will, growing at the same rate. Today they start at 3 and 5 and grow at 1% and 3.5%, so his damage would be 77% Light by level 30, not half.
- **Presence:** while he is standing, the other three hit harder (start at 15%) and resist dread better. It is always on. Might makes it stronger.
- **When he falls, it stops at once,** and the fight screen and battle report say so. The report also shows how much his presence added.
- **Healing:** every so often he goes to whoever is worst off. If they have an ailment, he lifts it for a while. If nobody has one, he gives a small heal instead. More Will makes both stronger. He helps one person at a time, so draughts still matter. Build this from his existing heal, which fires every 12 ticks.
- **The Keeper heals wounds. The Captain lifts ailments.** Keep those jobs separate.
- **Red Dawn** is his inspiration. See Inspirations in section 3.
- **Short-handed missions:** let the player send the band with someone missing, after a clear warning. Without this, nobody ever feels his absence.

**[PROPOSED]** Damage targets, with the Fighter at 100: Keeper 75, Captain 75, Warden 35. At level 1 today they are 72, 86 and 32.

**Check in the sim:**
- Racing with everyone fails Hold fights, and outlasting with everyone fails Defeat fights.
- The Captain's Might and Will are both worth picking.
- Losing the Captain hurts more than losing anyone else, but an easy fight can still be won without him.

## 5. Levels, food and quality

**[DECIDED]**
- Level-by-level food (level 1 food for level 1 characters) is too granular. Food belongs to a zone.
- Cook level decides when you can start making food that boosts more than one stat. That comes slowly, because the game will grow well past Moria.
- One food per main stat in each zone.
- Every food is a full meal with meat, berries, a grain, root or nut, and herbs. What it leans toward decides the stat.
- No multi-stat "super foods."

**[PROPOSED]** Drop the word "tier." There are three things to track:

| Thing | What it decides |
|---|---|
| Zone | Which food it is |
| Cook level | What you can make, and its best possible quality |
| Quality | How good this particular dish is |

**[PROPOSED]** The rules:

1. **One scale.** Dungeons, band and cook level all use 1–30 for this version. At 10 levels a zone, Hollin and Caradhras would be 31–40 and Moria 41–50. The band's cap is 50 today, so going past Moria means raising it later.
2. **Food is a percentage of the eater's stat, with a cap set by the zone.** Higher-zone food gives a low-level band nothing extra. Old food fades as the band outgrows its cap.
3. **Quality sets the percentage.** Pristine should be worth about 3 levels over Fine. This is a main-stat estimate, so check it in the sim.

   | Crude | Common | Fine | Superb | Pristine |
   |---|---|---|---|---|
   | 30% | 35% | 40% | 47% | 55% |

4. **Cook level sets the best quality.** You enter a zone able to make Fine. Superb opens 4 levels in, and Pristine 8 levels in.
5. **XP:** early levels in a zone come fast, and the last few are slow.
6. **Recipe Rank is removed.** Cook level takes over its job.
7. **Sweeping old dungeons is allowed,** with reduced XP and loot.
8. **Two-stat food starts at Rivendell** (cook level 30), using the dishes the player already knows. That is Rivendell's higher-end cooking. The lead stat gets the full percentage and the second gets half. Third and fourth stats come well after Moria, so don't design them now. Store a dish's boosts as a list so they can be added later.

**[PROPOSED]** The formula: 2 of the lead ingredient, 1 each of the other three, plus 1 staple. The lead counts double toward quality, and the staple doesn't count. Each pot makes 2 servings. A two-stat dish uses 3 lead, 2 second, 1 each of the other two, plus the staple. There is still no Fate food.

| Lead | Stat |
|---|---|
| Meat | Might |
| Berries | Agility |
| Roots, grains, nuts | Vitality |
| Greens, herbs | Will |

**[PROPOSED]** Bree-land's menu:

| Dish | Lead | The meal |
|---|---|---|
| Ploughman's Plate | Hog | Thick roast pork, berry sauce, buttered taters, cress |
| Hedgerow Hand Pie | Hedgerow berry | Crust full of dark berries, a little pork, tater and cress |
| Goodman's Stew | Taters | Thick tater stew, pork, cress, sharp berries |
| Brookcress Bannock | Brookcress | Green-flecked griddle bread stuffed with pork and tater, berry jam |

### Recipe discovery

**[DECIDED]** Players discover some recipes by experimenting in the kitchen, in the spirit of Guild Wars 2. It has to stay realistic to build.

**[PROPOSED]** How it works:
- The player fills the pot: a lead ingredient, the other three, and one staple. **The lead and the staple together decide the dish.** That makes 16 pairings per zone, and 4 of them are the zone's real dishes.
- The right pairing discovers the dish, gives bonus cooking XP, and adds it to the recipe book for good. After that it's one tap to make again.
- **No pot is ever wasted.** Any other pairing makes a plain supper: the same stat, one quality step lower.
- A plain supper leaves a hint about the staple, such as "It wants a crust around it." The field book and the band's comments give hints too.
- Goodman's Stew is known from the start, so the player always has one real dish.
- Draughts work the same way: 2 of the remedy ingredient plus 1 staple. The field book hints at each one. A curious player can find Warmth before ever losing to the Barrow-wight.
- Build it as a plain lookup table in the recipe data. No procedural recipes. Unused pairings leave room for more dishes later.

**[PROPOSED]** Bree-land's pairings:

| Recipe | Lead | Staple |
|---|---|---|
| Ploughman's Plate | Hog | Butter |
| Hedgerow Hand Pie | Hedgerow berry | Flour |
| Goodman's Stew | Taters | Onion |
| Brookcress Bannock | Brookcress | Flour |
| Warmth draught | Heartflame pepper | Honey |

### Ingredients

**[DECIDED]** Scrap the current ingredient lists and start over.

**[PROPOSED]** 21 ingredients, down from 163. Each has one job.

| | Bree-land | Lone-lands | Trollshaws |
|---|---|---|---|
| Meat | Hog | Venison | Mutton |
| Berries | Hedgerow berry | Thornberry | Bilberry |
| Roots, grains, nuts | Taters | Burdock | Chestnut |
| Greens, herbs | Brookcress | Heather tips | Wood sorrel |
| Draughts | Heartflame pepper | Sloe, Dawnwort* | Wolf-moss |
| Wounds | Athelas | (athelas) | (athelas) |

- **Staples everywhere:** flour, onion, butter, honey
- \* Placeholder name Claude made up
- Kingsfoil is another name for athelas in Tolkien, so remove it as a separate ingredient.

### Gathering

**[DECIDED]**
- The challenge of cooking is in finding the ingredients: knowing the right place to look. Cooking itself is the reward, with no minigame.
- A field book fills in as the player learns the land.
- The player should never have to wait for rain, or repeat a trip because it came up short.
- Hard-to-find plants can eventually be grown at home, but unlocking that takes real effort.

**[PROPOSED]** Going out:
- One outing at a time, about as long as a fight (25 minutes). The player picks a place, not an ingredient.
- **Every trip brings home enough of that place's main ingredient for at least one pot.** Knowledge and weather change the quality, never whether you get it. No rare-drop rolls.
- **Weather moves when the player does.** It changes after each outing, not by the clock, and the next weather is always shown. Some place is always at its best, so there's always a good trip to take.
- Knowing a place raises the quality you find there. Being there in its best weather raises it again. Cook level still limits the finished dish.
- Remove the gathering level. The field book replaces it.

**[PROPOSED]** Bree-land's places:

| Place | Main find | Best weather |
|---|---|---|
| The Chetwood | Hog | After rain, when tracks are fresh |
| Hedgerows below Bree-hill | Hedgerow berry | A dry spell |
| Streams near Staddle | Brookcress | After rain |
| A sheltered south slope | Heartflame pepper | A dry spell |
| Old camps on the East Road | Athelas | Frost, when little else is green |

**[PROPOSED]** The field book:
- One page per ingredient. Each trip adds a line: where it grows, what weather it likes, how the band takes to it.
- A page is complete once the player has found that ingredient at its best three times.

**[PROPOSED]** The garden:
- It starts with one bed, planted with taters.
- A complete page lets the player bring home a cutting of that plant. Digging the bed for it then costs two outings of work.
- Three beds at most in this version, so the player chooses what's worth growing. Beds can be replanted.
- **The player chooses the quality when they plant, and is guaranteed to get it (DECIDED).** Any bed can grow any quality. Better crops cost more of what was gathered, need fertilizer, and take longer.

  | Crop | Plant this many | Compost | Ready after |
  |---|---|---|---|
  | Fine | 1 | 0 | 1 outing |
  | Superb | 3 | 3 | 3 outings |
  | Pristine | 5 | 8 | 6 outings |

- What you plant can be any quality. Every crop gives 8 back.
- **Compost comes from cooking.** Each pot leaves scraps worth 1 compost. It can't be gathered or bought.
- The cost is paid every time. Beds don't improve or remember anything.
- These numbers are first guesses. Tune them by playing.
- Meat can't be grown. It's always hunted.
- Staples stay stocked by themselves. Remove the hive, coop and dairy.

### Recipe count

**[PROPOSED]** 17 in total. Rivendell adds none.

| | Food | Draughts | Cures |
|---|---|---|---|
| Bree-land | 4 | 1 | 1 |
| Lone-lands | 4 | 2 | 0 |
| Trollshaws | 4 | 1 | 0 |

## 6. Draughts, ailments, damage types and relics

**[DECIDED]**
- Each zone has draughts for the ailments you can meet there.
- All magic damage is **Light** damage, whoever casts it.
- Nobody deals **Westernesse** damage innately, including the Captain. It only comes from relics.
- **Armor does nothing against Light damage,** as today. That gives the player a second answer to armor if they can't or don't bring Potency.

**[PROPOSED]** Draughts:

| Zone | Draughts |
|---|---|
| Bree-land | Warmth (cold), only for the hidden boss |
| Lone-lands | Potency (armor), Hope (dread) |
| Trollshaws | Alert (fatigue) |

- Each member gets one draught, made in the kitchen and used up by the mission. It protects only that member, for the whole fight. Harder fights mix two problems to force a split.
- Hope doesn't exist yet and needs writing.

**[PROPOSED]** Dread:
- It cuts what each member does, both damage and healing. That member's own Will decides how big the cut is.
- Work it out once at the start of the fight from their fed Will. Dread never lowers Will itself, or the two would feed each other in a loop.
- This replaces the design doc's rule that only the Captain's Will protects the band.

**[PROPOSED]** Damage types:
- Two answers to armor: brew Potency so weapons get through, or feed Will to the Captain and Keeper and lean on Light. Check in the sim that both can win an armored fight and neither always wins. The goblins' 90% armor is too high for that (DECIDED). Start around 50% and tune it in the sim.
- The design doc makes shadow creatures weak to Light. Leave that bonus off until a zone has shadow creatures.
- Beleriand and Mormegil stay parked.

**[PROPOSED]** Relics (Wes's idea, scope not final): hidden bosses drop rare gear.
- A relic is a named, one-of-a-kind item. Each member can carry one, and the player chooses who.
- It does one unusual thing. It is not a flat stat boost, because the band's strength should come from food.
- No common gear, upgrades, crafting or gear shop.
- Build only the **Barrow-blade** for now, from the Barrow-wight. Its bearer isn't weakened by dread, and their physical hits become Westernesse damage, which hits wights and wraiths harder. Armor still reduces it. It helps at Weathertop but is never required.

## 7. Houses of Healing

**What exists now:** its own tab, leveling, timers, five wound types, 20 recipes, and stronger healing for one fight after recovery.

**[DECIDED]** It stays in the game.

**[PROPOSED]** Wes's idea, not final: it's open from the very start, with no XP or levels. Healing tomes give big jumps in skill instead. They drop from main bosses, so every player gets them.

| Tomes found | Best cure you can make | Recovery time |
|---|---|---|
| 0 (start) | Common | 3 hours |
| 1 (Wolf-Master) | Fine | 2 hours |
| 2 (Rhudaur Men) | Superb | 1.5 hours |
| 3 (Troll band) | Pristine | 1 hour |

- A Crude cure takes 4 hours. These times match the current code for a physical wound.
- Physical wounds only, and one cure: Athelas Poultice, known from the start.
- The player can always get athelas. Start them with enough for two cures, make it findable from the first day, and let the player earn the right to grow it (section 5, Gathering).
- A healthy Keeper speeds up recovery but is never required.
- Remove the healing XP and levels, the healing grimoires, and the 2-hour rest that stood in for having no recipe.

## 8. Changes to the current data

- Move the Greycloaks goblins and Rhudaur Men up to levels 11–20. They're already set in the Lone-lands but tuned for 5 and 9.
- Remove dread from the Barrow-wight, so Weathertop introduces it.
- The Wolf-Master drops `hoh_t1` today. Replace it with the first healing tome.
- All six Greycloaks fights use the "kill" objective. Hold can build on "survive". Fend off is new.

## 9. What the code does today

Found by reading the July 13 code. The design doc says otherwise on several of these.

- **Draughts aren't real items in a fight.** The mission screen has a free picker (None, 45 or 65) that sets one potency number for the whole band. Crafted draughts are never used.
- **Ailments do nothing.** Encounters list cold, dread, disease and so on, but `EncounterEngine.kt` never reads them. Only drain, hits, armor and the Rhudaur Men's siphon matter.
- **No toughness, dodge or dread resistance exists.** The design doc's stat table mentions them, but they were never built.
- **The Captain's Will beats his Might.** Each adds 2.0 damage per point, but Will also ignores armor and heals.
- **The Fighter's Might and Agility are identical** (2.33 each). When each build gets one damage stat, raise its multiplier so total damage stays the same.
- **Everyone must be healthy to start a mission** (`BandViewModel.kt`).
- **Inspirations are mostly luck.** Red Dawn and the Warden's Horn get one roll of about 16% when two standing members drop below 35% health. Fallen members aren't counted. Black Arrow rolls every second once the fight is 40% over and the band is too slow, so it's close to guaranteed.
- **Food boosts are small whole numbers** (+2 on a stat of 5), so percentages need fractions.
- **Gathering is seven separate timers** (a farm plot, two garden beds, foraging, a hive, a coop and a dairy) of 3 to 20 minutes. Quality is a random roll weighted by level, and hunted meat is a random foraging find.
- **There are two quality caps:** one in `QualityUtils.kt` for food and one in `CookQuality.kt` for healing. Food keeps one, driven by cook level. Healing's is replaced by tomes.
- **Known bug:** treating one wound type eventually heals all of them, because `HohWorker` calls `completeHohRecovery`. Physical-only wounds sidestep it. Fix it before other types return.

---

## 10. The fight simulator

**[DECIDED]** We need a fight simulator to balance with, both headless and with a GUI for testing by hand and seeing results.

**What exists now:** `tools/sim/run_sim.js` (headless) and `tools/sim/hearthcraft_fight_sim.html` (GUI). Each has its own hand-copied version of the fight rules, so there are three copies counting the game's. They have drifted before, and they disagree now: `run_sim.js` defaults to a 3% base chance for Red Dawn and the Warden's Horn, and `EncounterEngine.kt` uses 15%.

**[PROPOSED]** One engine, used everywhere:
- Move `EncounterEngine.kt` and the data classes it needs into a plain Kotlin module with no Android code. It only imports Kotlin and two data classes today, so this should be a small job. The app, the headless sim and the GUI all use that module.
- **Headless:** a command that runs thousands of fights from the real JSON data files and prints win rates. It takes the fight, band level, each member's food and quality, draughts, who is missing, and what is sent at the break. Use a fixed random seed so results can be repeated.
- **Plan grid:** one command that tries every food plan against a fight and shows the win rate for each. This is the main balancing tool.
- **GUI:** a local web page served by the same Kotlin code, so it opens on any computer or phone on the home network. Pick a fight and a band, run one fight and watch it, or run 1,000 and see the results. Reuse the layout of the existing page, but not its math.
- Let the GUI override numbers (enemy health, drain, hits, armor) for quick testing, and show the changed values so they can be copied into the data files.
- Once it works, delete the two old sims. Don't maintain a second copy of the rules.

**[DECIDED, for now]** Starting targets for a band at the fight's level:

| Preparation | Win rate |
|---|---|
| Right plan, Fine food | About 70% |
| Right plan, Pristine food | About 90% |
| Wrong plan, Fine food | Under 25% |
| No food | Close to 0% |

## 11. The audit

**[DECIDED]** Assess the whole repo against this design before changing anything.

**[PROPOSED]** How:
- Cover every tracked file: Kotlin code, screens, workers, database, data files, tests, `tools/`, the build files, and all documents, including `docs/superpowers`, `future` and `legacy`. Similar files can share a line.
- Write it to `docs/redesign-audit.md`. Change nothing else.
- Give each item one verdict: **Keep**, **Change**, **Replace**, **Remove** or **Park**. Add one line on why, which phase handles it, and what else depends on it.
- Read the code before giving a verdict. Don't rely on file names, comments or the design doc. Section 9 is a starting point, not the full list, so correct it where it's wrong.
- Run the existing tests first and record what passes. For each test, say whether it still applies, needs changing, or tests something we're removing.
- For everything marked Remove, list what would break.
- List anything in the repo this design doesn't mention, and ask me what to do with it. Don't decide for me.
- **The Market is parked (DECIDED).** It will have a use later, but there's no plan for it yet. Keep the code, hide it from the player, and don't design anything for it. In the audit, list what depends on it, so nothing the player needs can only be bought there.
  - Today it only sells seeds, for 5 gold each. The new garden uses cuttings, so it won't need them. Leave the Market visible until the new garden replaces the old one in the gathering phase, then hide it.
  - **[PROPOSED]** Seeds are the only thing gold buys, so hide gold at the same time: no gold rewards from missions and no gold shown in the Pantry or battle report. Keep the code and the saved field. Bring gold back when the Market has a purpose.
- **Check the phase order.** Phase 2 replaces the ingredients, but gathering isn't rebuilt until Phase 5 and the fights until Phase 6. The app has to build and be playable after every phase. If the order doesn't allow that, propose a better one.
- Mark old plans and specs as superseded where they are. Don't delete them. Do this in Phase 1, after I've approved the audit.

Start the file with a one-page summary: how many items got each verdict, the five riskiest changes, a rough size for each phase (small, medium or large), and your questions for me.

---

## Phases

Stop after each phase and wait for my OK.

0. **Audit.** Section 11. The only thing you write is `docs/redesign-audit.md`.
1. **Documents.** Using the approved audit, update `design/master-design.md`, rewrite `docs/roadmap.md`, and bring the journal's Current Status up to date. Fix lines in `README.md` that no longer fit. `CLAUDE.md` is already new. Once the design doc holds everything in this file, update the "Where the truth is" list in `CLAUDE.md`. No code.
2. **Ingredients and recipes.** New data files for Bree-land only, plus filling the pot and recipe discovery. The old lists stay in git history. Old saves can be wiped (DECIDED), so don't write migrations for them.
3. **The simulator.** The shared engine module, the headless sim and the plan grid, matching today's fights exactly before any rule changes. Then a basic GUI.
4. **Food and stats.** Percentage food with caps, cook levels, Recipe Rank removed, the stats in section 4, and the Captain's presence and healing. Check it in the sim.
5. **Gathering.** Places, weather, the field book and the garden, for Bree-land only.
6. **Bree-land's fights.** Balance them with the plan grid. The three fight types, all four fights, inspirations, the break in the middle, short-handed missions, one real draught per member, cold, Warmth, and the Barrow-blade.
7. **Houses of Healing,** cut down as above, including the Wolf-Master's tome. Until this is done, keep the 2-hour rest so nobody gets stuck.
8. **Stop and play.** I'll play Bree-land for about two weeks. Don't design or build further until I say it's fun.
9. **Burgling** (see "Later" below), once Bree-land is fun.
10. **Lone-lands** (with armor, Potency, dread and Hope), **then Trollshaws, then Rivendell.**

## Later: burgling

Don't build this until I've played Bree-land and said it's fun. It's written here so it isn't lost.

**[DECIDED]** The hobbit provisioner can burgle. It brings back something physical, as Bilbo did, and it can also scout.

**[PROPOSED]**
- It uses an outing, so the player gathers less.
- The player goes in one step at a time and chooses after each: go deeper, or get out.

  | How deep | What you get |
  |---|---|
  | 1 | Who hits hardest, and how |
  | 2 | What they're weak to |
  | 3 | A look at three things. You can carry one |

- The three things are always useful in different ways: something the enemy needs (the fight starts easier), a fine ingredient, or a clue to a secret such as a hidden boss. The player chooses which to take.
- **There's a small chance that one of the three is Pristine, and a very small chance that it's a rare relic (DECIDED).** It's a surprise bonus. No fight may ever need one, and the game never shows the odds.
- If you're caught, you keep what you learned but carry nothing out, and the fight starts harder.
- No burgling level.
- This replaces the old hired-burglar design in `legacy/design/design.md`, where the burglar was not the player.

## Don't

- Don't add ingredients, recipes, stats or systems that aren't listed here. Put ideas in `future/wishlist.md`.
- Don't push to a public repo or publish anything without asking me.
- Don't delete Elf or Dwarf data without asking me.
