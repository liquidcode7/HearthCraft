# HearthCraft: Master Design

Rewritten 25 December 2026 from `docs/redesign.md`. The design it replaced is in git history.

**This describes the game we're building, not the game as it is today.** `docs/roadmap.md` says what's built. Check the code before relying on a claim here.

- **[DECIDED]** is settled. Only Wes changes it.
- **[PROPOSED]** is the working plan. Build from it, but Wes can change it at any time.
- A heading's tag covers everything under it unless a line says otherwise. Untagged text is explanation.
- When a decision changes, change it here in the same commit as the code.
- **`design/what-to-build-next.md` wins wherever the two disagree.** It's Wes's page from 25 December 2026. Steps 1 to 3 are written in below. Step 4 will change sections 8 and 9 when it's built.

---

## 1. The game

**[DECIDED]**
- An offline Android game set in Middle-earth. You're the hobbit who cooks for a small company of fighters. You never fight. What you put on their plates decides whether they come home.
- There is one band, a mixed company of different peoples.
- The food should feel really homey.
- **What the player learns stays true (Wes, 27 December 2026).** A rule learned in Bree-land works the same way in every later zone. New places can add something new or ask for different preparation, but they never change how something already works.
- It will never have multiplayer, trading, leaderboards, accounts, cloud saves, ads, purchases, or anything that needs the internet.

**[PROPOSED]**
- It's a personal project for now. F-Droid is no longer a goal. A public release would need the rights holders' permission first.
- **Tone in one line:** the world is hard, and the meal is the one warm thing in it.
- Names, places and story text live in the data files, not in Kotlin.
- The separate Elf and Dwarf bands stay parked, and so does the second band that used to unlock at cooking level 10. The choice of people at the start goes away.
- Android backup is turned off, because it can copy saves to Google's servers.
- **The test for any new rule:** if you can't explain it to a player in one short sentence, leave it out.

### Voice

**[PROPOSED]** Carried over from the old design, because it still fits:
- Characters have weight. They're people in a bad situation, not a fantasy party.
- After-action text is specific. It says what went wrong and who it happened to.
- Plain words. No jokes about "just cooking."

---

## 2. The journey

**[DECIDED]**
- The band starts in Bree-land and follows the Fellowship's route east. The first version ends at Rivendell, which has harder dungeons or raids and higher-end cooking. Hollin, Caradhras, Moria and beyond come later.
- Each zone has its own level range, food, ingredients and challenges.
- The band moves around the Fellowship, sometimes ahead of them on the road and sometimes behind.
- Bree-land's main path has no ailments. A hidden boss may have one.

**[PROPOSED]**
- Each fight says where the band is: **ahead** (scouting, clearing the way) or **behind** (dealing with what was stirred up, or what is following).
- Apart from one night under the same roof, the band never meets the Ring-bearer's party on the road. Nothing they do changes the book's events.

### How they get caught up in it

**[DECIDED]**
- The hobbit cooks at the Prancing Pony in Bree, and the company lodges there. The Bree-land chapter is ordinary trouble around town in the summer and autumn before Frodo arrives.
- The chapter ends on the night Frodo's party stays at the inn. The hobbit cooks their supper without knowing who they are. In the night the Black Riders come.
- By morning, Strider has left with four hobbits. Butterbur is sick with guilt, because he forgot to send on a letter Gandalf left with him months ago. He asks the company to look out for them on the road.
- So they go because someone asked, and because it was right. They're never told about the Ring (Wes, 31 December 2026). At Rivendell they learn that a fellowship set out and that it matters most of all. They may suspect the rest.
- Strider's party keeps off the road and goes through the wild. The company takes the road, which is why they're sometimes ahead and sometimes behind.
- Each has a reason to say yes. Aldric is kin to the Rangers. Cael was sent from Rivendell to watch the road. Borin has heard that a messenger from Mordor came to the Dwarves asking about a hobbit and a ring. Mira's home is Bree. The melee Fighter's reason isn't written yet.

**[PROPOSED]** At Rivendell, Elrond's scouts are searching the land for about two months before the Fellowship leaves. The hard fights there could be the band helping them. They aren't designed yet.

### How every land works (Wes, 30 December 2026)

- **Bree-land, the Lone-lands and the Trollshaws all have the same structure.** Each new land needs its kitchen and home base unlocked again: pipe-weed, garden beds, the smokehouse and the other small upgrades.
- **Every one of those quests starts at the inn.** After that, it's followed and worked on where it belongs: the garden, the kitchen, the camp and so on. The Trollshaws have no inn, so there they start at the watch-house by the Last Bridge (Wes, 31 December 2026).
- **Relics aren't regular.** There are more in the Trollshaws, and none in Rivendell for now.
- **Rivendell is different.** It has no fights except special ones the band is sent out on, and those are very hard. It's a place to learn new things, make armor and cloaks, and deepen skills and knowledge. Songs and runes come later. The whole design is `rivendell.md`.
- **Bree-land and the Lone-lands are lined up (Wes, 30 December 2026).** Both have the same pages, and every upgrade in both opens one of three ways. The whole plan is `docs/line-up-the-lands.md`.

| Way | Used for | Cost |
|---|---|---|
| Buy it | Small practical things | Gold only |
| Find it | Things brought home from a trip | Free |
| Earn it from a person | Things with a story behind them | Small ones are free. The ovens, the proper kitchens and the packs for the Road still cost gold |

- What opens by winning a fight or exploring works, and costs, what it did before.
- **There's a quest log (Wes, 31 December 2026).** It's the Quests tab on the Home page, organized like LOTRO's: by land, with who asked, their story, what's left to do and what you get. Finished quests stay, to read again. It only lists what someone has already asked for, and quests are still finished in person.
- **The inn page is laid out the same way (Wes, 31 December 2026).** The hungry guest is at the top. Everything else is one line that says how it's going, and opens a page.
- **A new quest has to be worth telling someone about.** If it's only "bring me some of this", it's bought or found instead.
- **Guests are people.** They say something new each time they're fed. In the Lone-lands they arrive over three fights: the goblins, the spiders and the Rhudaur Men.
- **Hidden places are where something happens, not somewhere to gather.** Only the map table hints at them. Who, why and what happened are never explained.
- **Nothing a save has already built, opened or finished is taken back.** What an old save could already pay for stays for sale.
- **What's added to a picture is painted as part of it (Wes, 30 December 2026).** Pieces drawn on their own and stuck on don't match.

### Zones

**[PROPOSED]**

| Zone | Levels | New challenge | Main boss |
|---|---|---|---|
| Bree-land | 1–10 | Feeding the band well | Wolf-Master |
| Lone-lands | 11–20 | Armor, and dread around Weathertop | Rhudaur Men |
| Trollshaws (`trollshaws.md`) | 21–30 | Huge hits | Troll band |
| Rivendell (`rivendell.md`) | 30 | Crafting, not fights. Very hard ones come later | To design |

---

## 3. The company

**[DECIDED]** They have no name. They aren't trying to found anything. The game calls them "the company." The player never sees "Greycloaks."

**[PROPOSED, except where marked]**

| Role | Who | People |
|---|---|---|
| Captain | Aldric | Man, of the old chieftains' line |
| Warden | Borin Ironmantle (DECIDED) | Dwarf. Moved over from the parked Undermarch band, replacing Hollis |
| Keeper | Cael | Elf. Keeps a journal reaching back to the Elder Days. Sent from Rivendell to watch the road |
| Fighter, ranged | Mira | Woman of Bree, raised in the company |
| Fighter, melee | "Melee Fighter," a placeholder with stats only | To write. Wes thinks he's probably inspired by Boromir, and he's drawn that way: sword, round shield, horn at his belt |
| Provisioner | The player (DECIDED) | Hobbit. Never fights |

- No racial stats or bonuses. A character's people shows in who they are, how they talk and what they like to eat.
- What the player learns about each place (section 8) is from Cael's journal, shared with them.

### Choosing the Fighter

**[DECIDED]**
- The player chooses a melee or a ranged Fighter.
- They are two different people. Mira is the ranged one.
- The melee Fighter mirrors her, with Might in place of Agility and Bullroarer's Five-Iron in place of Black Arrow.

**[PROPOSED]**
- The choice is made once, at the start, and lasts for that save. The other one isn't in that playthrough.
- They are equally strong. Their damage is the same, and so is the size of their inspiration.
- Each has their own personality, favorite food and story.

### Stats

Five stats: Might, Agility, Vitality, Will and Fate. Food can raise any of them except Fate.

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
- The ranged Fighter has less base health than the melee Fighter and relies on dodge.
- For the Warden and Fighter, Will only resists dread. It never frightens or weakens enemies, for anyone (DECIDED).

**[PROPOSED]** Damage targets, with the Fighter at 100: Keeper 75, Captain 75, Warden 35.

**Numbers in the game now** (first guesses, set in Phase 4): A starting 5 Might takes about 8% off a hit. A starting 5 Agility avoids about 1 hit in 7. Both keep growing but slow down as they rise. Each Fighter's damage comes only from their own stat. Mira's base health is 24 and everyone else's is 30, before Vitality adds to it.

### Fate

**[PROPOSED]** Kept from the old design:
- **No Fate food, ever.** Fate only grows with levels.
- **Fate strikes (Wes, 26 December 2026).** Now and then, what someone does in one second is five times as strong, whether that's a hit or a heal. For the next 20 seconds another is 8 times likelier. Nearly half of them lead to another. It works the same for every role, and a lucky heal doesn't tire the Keeper any more than an ordinary one.
- **Five in a row at most (Wes).** Then their luck starts over, so nobody runs away with a fight.
- **The player sees it (Wes).** The fight calls it out in red, with how many in a row. The red part of each person's damage or healing bar is what came from Fate, with how often it struck them, during the fight and in the report.
- Fate no longer affects inspirations.

### Growing

**[PROPOSED]**
- Members earn XP from fights: full for a win, a little for a draw, none for a loss.
- **The report shows it (Wes, 26 December 2026).** Everyone's XP bar fills, one after another. A new level pops, rings a small bell and lists the stats it gave. The bell is the game's first sound, and it keeps quiet when the phone is on silent or vibrate.
- **Stats go up in whole points (Wes, 26 December 2026).** Everyone gets better at what they're best at. A best stat gains 1 every level, so it's 5 at level 1 and 34 at level 30. Borin's Might gains 1 every 2 levels, Aldric's Might and Will 2 every 3, Cael's Vitality and everyone's Fate 1 every 3, and anything else 1 every 4. The numbers are in `growth_curves.json`.
- **Levels are rolled (Wes, 28 December 2026, built).** The rates above are now the odds. Each level, every stat gets its own roll, so one playthrough's Aldric can be far stronger than another's. Aldric's rolls lean to Might and Will, then Vitality (4 in 10), then Agility (1 in 10).
  - About one level in ten is a **great level**: 3 points in each of their best stats instead of 1, with its own moment in the report.
  - No level is empty. If every roll misses, they get a point in one of their best.
  - Bad luck has a floor, about 2 points below the average in any stat. Good luck has no ceiling, so the usual company comes out slightly above the average.
  - One number, saved once, decides every roll. Closing the game can't roll again.
  - A save from before keeps the stats it had. Only new levels roll.
  - The simulator uses the exact average unless it's given `--luck`.
- **A point gained counts for a fifth of a starting point in a fight.** That keeps the fights about as they were, and keeps a good meal worth more than several levels.
- The band's cap in code is 50. This version uses 1–30.

### The Captain

**[DECIDED]**
- He is the heart of the game, modeled on Aragorn. He fights, heals and inspires, good at all three and master of none. Playing without him should feel frightening.
- His total damage is below the Fighter, about even with the Keeper, and above the Warden.
- His damage is half physical and half Light. The Light half is the terror he strikes into enemies, like Aragorn at the Pelennor Fields with the Star of Elendil on his brow. That terror is flavor text, not a separate effect.
- He has the hands of a healer.

**[PROPOSED]**
- **Even stats:** equal starting Might and Will, growing at the same rate.
- **Presence:** while he is standing, the other three hit harder (start at 15%) and resist dread better. It is always on. Might makes it stronger.
- **Losing him is nearly always the end (Wes, 25 December 2026).** He is the heart of the fight. Without him the others lose heart: they hit 30% softer and everything hurts them 25% more. It's the same whether he falls or stayed home, and it lifts if he gets back up. If he and someone else are down together, the Keeper gets him up first.
- **When he falls, his presence stops at once,** and the fight screen and battle report say so. The report also shows how much his presence added.
- **Healing:** every so often he goes to whoever is worst off. If they have an ailment, he lifts it for a while. If nobody has one, he gives a small heal instead. More Will makes both stronger. He helps one person at a time, so draughts still matter. Build this from his existing heal, which fires every 12 ticks. (In the game now: only the small heal, 4 health per point of Will. Lifting ailments and resisting dread wait for Phase 6.)
- **The Keeper heals wounds. The Captain lifts ailments.** Keep those jobs separate.
- **Short-handed missions (built):** anyone wounded stays home, and the player can send the rest after a clear warning. Without this, nobody ever feels his absence. A smaller band is attacked just as hard. (It used to draw fewer attacks, until leaving the Fighter home turned out to win the Neekerbreekers.) Everyone still earns XP, so nobody falls behind.

### The Keeper

**[PROPOSED]** Kept from the old design. Every second he either heals or attacks, and is never idle.
- He can keep two steady heals going at once, on anyone including himself.
- When someone is close to falling, he gives them a big single heal.
- He can heal the whole band at once, for less each.
- He can bring back someone who has gone down, three times in a fight. These are his **rescues** (named by Wes).

### The Keeper's mana

**[PROPOSED]** Wes wants this. Built with the fight types in Phase 6, because a Hold means nothing while healing never runs out.

"Healing takes mana. When Cael runs out, he can only fight."
- **He only heals someone once they're below half health, and fights until then (Wes, 26 December 2026).** That makes his mana go further, so he has 15% less of it and hits 7% softer.
- He starts each fight with all his mana. It doesn't come back by itself.
- Healing takes mana, point for point. Healing someone who's full takes none. Extra healing no longer becomes a shield.
- **Getting a fallen friend up takes no mana, and he can do it 3 times in a fight (Wes, 26 December 2026).** During the Light of Laurelin it doesn't use one up. Enemies hit harder to match. Dots under him show how many are left, and dots under the Warden show the 3 hits he can take for him.
- About two thirds of his mana is always there. Vitality raises the rest. Will makes his heals and attacks stronger but adds no mana.
- The Captain's heal drops to about a quarter of today's, so it can't make up for the limit.
- **Tested against the Wolves:** stew and bannock were about equally good for Cael. When all his mana came from Vitality, stew was the must-pick.
- The Light of Laurelin gives him 30 seconds of healing that takes no mana (section 5).
- **Wording (Wes, 26 December 2026):** the player sees "Mana". Before that it was called strength, and before that the Light of the Eldar. The code still calls it `light`.

---

## 4. Fights

**[DECIDED]**
- There are different types of fight, and each has its own way to win. More types can come later.
- The player picks which fight to take on, and prepares for it. Good preparation is what wins.
- Food makes the band stronger. It never heals during a fight.

**[PROPOSED]** Four types. Built:

| Type | How you win | Favors |
|---|---|---|
| Defeat | Bring it down before it overwhelms you. It gets more dangerous the longer it lasts | Racing |
| Hold | Still be standing when time runs out. It can't be killed | Outlasting |
| Fend off | Hurt it enough that it gives up, partway through its health. It hits very hard until then | A mix |
| Until dawn | Last until sunrise, and have it hurt badly enough by then. Only the troll band | Lasting, without giving up too much damage |

- The test for a new type: it must need a different food plan. If two types want the same meals, they are the same type.
- The mission screen names the type and how to win, in one plain line, before the player picks food.
- The troll band turns to stone at dawn, but only if they've been hurt enough by then. See `trollshaws.md`.
- **The mission you tap takes a color for how it looks for the band as they are (Wes, 25 December 2026).** Red is danger, orange is risky, yellow is possible, green is good, and blue is all but won. It counts their level, food and who has to stay home. There is no percentage.
- Under it, one line says whether they're as ready as they can be for now or could be better prepared. "As ready as they can be" means the best quality the player gets at least half the time when they cook each dish with care. It never says what would help. The color cut-offs and the wording are in `odds.json`.

### How a mission goes

**[PROPOSED]** Agreed with Wes, 25 December 2026. Both steps are built.
1. **The fight starts as soon as the player sends the band.** There is no travel before or after. It plays at three times speed, so a typical win takes about 3 to 5 minutes, with damage and healing meters running. The player can watch it, or close the app and replay it later.
2. **After a win, there's a random chance they bring home one thing** they found near the fight. It arrives with the battle report. After a loss they never do.
   - It's never needed to win the next fight.
   - The chance is shown before the player sends them.
   - The roll is settled with the fight, so closing the app can't change it.
   - **1 win in 3** (Wes, 25 December 2026). It's either 2 athelas, which is one poultice, or a clipping of something the player can't grow yet. A cutting they can already grow never turns up.
   - This replaces the 1 to 3 ingredients every win used to give. Gold and XP still come with every win.

### The break in the middle

**[PROPOSED]**
- Halfway through, the band falls back to catch their breath and the player sees how it's going.
- The player can send one thing they packed: a draught, a meal or a poultice.
- If they aren't there, the band carries on without it after a few minutes. It's never required.
- The result is worked out in two halves, one before the break and one after.

### Bree-land's fights

**[PROPOSED]**

| Fight | Type | What it teaches |
|---|---|---|
| Neekerbreekers | Hold | A slow drain. Racing fails, because the swarm can't be killed |
| Wolves | Fend off | Fast, frequent hits. Break the pack's nerve |
| Wolf-Master (main boss) | Defeat | The pack charges everyone at once, then keeps growing until he falls. A sturdy Warden gets them through the charge, and damage ends it before there are too many wolves |
| Barrow-wight (hidden boss) | Defeat | Cold, which slows both damage and healing |

The goblins and Rhudaur Men move to the Lone-lands, levels 11–20, and are hidden until then. The Barrow-wight loses its dread, so Weathertop introduces it.

**The Barrow-wight is hidden until step 4 (Wes's page).** He needs warmth, and draughts are gone. What follows is how he worked before that, and his numbers in the table below are from then.

**The Barrow-wight side quest:**
1. You find the barrow and probably lose. The report says the cold got into them.
2. That loss gives the clue for warmth. How that works now is in step 4 of the page.
3. You go back prepared and win.
4. You may find one of the barrow relics (section 9). Built.

**A fight opens when the company reaches its level.** Neekerbreekers 1, Wolves 3, Wolf-Master 7. It never depends on the cooking level.

**The Wolf-Master and all three Barrow-downs fights hit 10% harder since 30 December 2026.** Extras made Bree-land easier, and Wes chose harder fights over weaker extras. The newest win rates are in `extras.md`, and they replace the ones below for those two.

**Numbers from 27 December**, from the simulator with Fine food at each fight's level. Measured after food became flat:

| Fight | Right plan | Stew for everyone | Watch time |
|---|---|---|---|
| Neekerbreekers: Vitality, with Will for the Captain | nearly always | nearly always | 5 minutes at most |
| Wolves: a mix of damage, stew for the Keeper, Will for the Captain | about 79% | about 26% | 4 minutes, and never more than 4m 50s |
| Wolf-Master: stew for the Warden, damage from the Fighter, Will for the Keeper and Captain | about 80% | about 34% | 4 minutes |
| Barrow-wight: damage, everyone with Fine Warmth | about 63% | not measured again | 4 to 5 minutes |

- **He charges every minute, for less (Wes, 28 December 2026).** The numbers are in `skill-trees.md`. What follows is how he worked before that.
- **The Wolf-Master's charge (Wes, 25 December 2026).** Nine seconds in, as the player watches it, the pack hits everyone at the same moment. If it would knock the Keeper down, the Warden takes that hit too, the same way he covers him from any other. After that the pack gets 28% stronger every minute.
  - The fight screen says "The pack charges" when it lands. The "?" on a mission explains charges and the other fight rules in a line or two each, and never says what to bring.
  - The Warden needs stew here, which Wes is fine with. Without it they win about 1 time in 4.
  - The others have a choice. Might for the Captain wins about 73%, and stew for the Keeper about 80%.
  - Damage for everyone wins about 27%. Stew for all but the Captain, who gets Will, wins about 56%, which is over Wes's guide of 50. Part 2 of `cooking-level-and-barrow-downs.md` retunes this fight.
- **The Neekerbreekers are gentle (Wes, 26 December 2026).** They're only bugs, and it's the first fight. About 1 fight in 5 reaches a Dark Hour with the right meals, down from nearly all of them.
- Damage for everyone wins about 21% against the Neekerbreekers and about 56% against the Wolves.
- The right plan with Pristine food wins about 99% or more in the first three fights. With Common it wins about 85% against the Neekerbreekers, 49% against the Wolves and 56% against the Wolf-Master.
- **Everything from here down was measured before food became flat.** With Crude it wins about 36% against the Wolves and 60% against the Wolf-Master, and with no food 1 to 3%. The Neekerbreekers are easier: about 90% with Crude and 9% with no food.
- One level is worth about 15 to 20 points near an even fight, and two or three levels are worth about as much as going from Fine to Pristine. With no food, a band five levels over still wins only about 19% against the Wolves and 28% against the Wolf-Master. Against the Neekerbreekers it wins about 73%.
- If the Captain goes down for long, the band still wins only about 1 time in 3 with Fine food: 33% against the Wolves and 35% against the Barrow-wight (Wes is fine with both, 26 December 2026). The Neekerbreekers and the Wolf-Master are kinder. Against him it's about 51% when he's down more than 7 seconds as the player watches it, and about 13% when it's close to a minute (Wes is fine with this, 25 December 2026).
- Going without him from the start is nearly always a loss: under 1% against the Neekerbreekers at level 1, and about 17% there with a level 10 band and Pristine food.
- The Barrow-wight without Warmth: about 2% with Fine food, and 8% with Pristine. With only two people warmed, 13 to 24%, depending on who.

### Win-rate targets

**[DECIDED, for now]** For a band at the fight's level. These are guides, not hard rules (Wes, 25 December 2026). In the Wolf-Master fight, a lazy plan winning up to about 50% is fine, as long as a good one clearly does better.

| Preparation | Win rate |
|---|---|
| Right plan, Fine food | About 70% |
| Right plan, Pristine food | 90% or more (Wes, 25 December 2026) |
| Wrong plan, Fine food | Under 25% |
| No food | Close to 0% |

**Check in the simulator:**
- Racing with everyone fails Hold fights, and outlasting with everyone fails Defeat fights.
- The Captain's Might and Will are both worth picking.
- Losing the Captain mostly loses the fight, but not always (Wes, 25 December 2026).
- Melee and ranged Fighters win about equally often.

---

## 5. Inspirations

**[DECIDED]**
- An inspiration is a last, desperate act that turns the tide, as in the books. They're powerful and unique to each character, but not so rare that players don't know about them.
- They come in a **Dark Hour**, when the fight is about to be lost. The Keeper also has a second, offensive one with its own moment (Wes, 25 December 2026).
- There is no limit on how many Dark Hours a fight can have.
- Food raises the chance of one popping, but never its power. The overall chance in a fight stays under 80%.
- One inspiration makes the next more likely.

### When a Dark Hour comes

**[PROPOSED, built]** Both must be true:
1. Someone is down and isn't getting back up: they're out for good, or the Keeper is down or has no rescues left.
2. A second person is down too, or below 35% health.

- At least one person must still be standing to answer.
- Each new Dark Hour needs someone new to go down and stay down. Someone who was brought back counts as new if they fall again.
- The screen darkens for a few seconds, so the player knows what this is. Slowing the fight down as well isn't built.

**Being tried in Barrow-downs Test (28 December 2026):** a Dark Hour that comes sooner and lasts until it passes. See `barrow-draughts.md`. The game still uses the rule above.

### The roll

**[PROPOSED, built]** One per Dark Hour for the whole band, set by the average food quality of whoever is still standing. If it pops, pick at random from those standing who haven't had theirs yet. Each person's inspiration can pop once per fight.

| No food | Crude | Common | Fine | Superb | Pristine |
|---|---|---|---|---|---|
| 3% | 12% | 15% | 18% | 21% | 24% |

These started at 15% to 40%. That saved about half of all bad meal plans and let hungry bands win up to 1 fight in 5. In the simulator an inspiration now comes in about 33 to 44% of fights with the right meals and Fine food.

**Hope Kindled:** 30 seconds after someone answers, someone else who is standing gets a roll at a flat 25%, with no new Dark Hour needed. If that one is answered too, it happens again.

### What each one does

Wes settled Aldric's and Cael's on 25 December 2026. The numbers are first settings from the simulator.

| Who | Inspiration | Effect |
|---|---|---|
| Aldric | Red Dawn | Everyone still standing heals 50% of their health and hits twice as hard for 60 seconds. Everyone loses 2 wounds, even those who are down. He gets nobody up himself, but someone out for good can come back within Cael's reach |
| Cael | The Light of Laurelin | Everyone gets back up at 20% health, even those out for good. For 30 seconds healing doesn't tire him |
| Cael | Wrath of Zirakzigil (named by Wes) | Lightning. For 30 seconds, 80% of his strikes are criticals of about 6 times the damage, each a different size |
| Borin | Baruk Khazâd! **[PROPOSED]** | He heals to full. For 30 seconds he takes every blow meant for anyone and can't go down. Then he gives back 40 times what he took |
| Mira | Black Arrow | **One huge hit, based on the enemy's max health (DECIDED):** 25%. Armor doesn't reduce it and Red Dawn doesn't double it. In a Hold fight, it takes 15% off the clock instead |
| The melee Fighter | Bullroarer's Five-Iron (DECIDED) | The same effect and numbers as Black Arrow |

- **Wrath of Zirakzigil doesn't answer a Dark Hour.** When the enemy is down to its last quarter, Cael gets one roll at the same chances. If Laurelin is under way, the roll waits until it ends. It never comes in a Hold. A Dark Hour is always Laurelin for him, because that's when he has no light left and has to protect people.
- Someone Laurelin gets up keeps their wounds, so one more fall puts them out again, and if the fight is lost they still go to the Houses of Healing afterward.
- Each character's page shows their inspirations from the start. The battle report says whether a Dark Hour came and who answered. The names and descriptions are in `inspirations.json`.

**Check in the simulator:** how often a Dark Hour comes, how often a band wins from there, and that a wrong plan still wins under 25% of the time. If inspirations save too many bad plans, lower the chances before weakening the effects. Also check that Borin's strike doesn't end hard-hitting fights by itself.

---

## 6. Levels, food and quality

**[DECIDED]**
- Food belongs to a zone. Level-by-level food is too granular.
- Cook level decides when you can start making food that boosts more than one stat. That comes slowly, because the game will grow well past Moria.
- One food per main stat in each zone.
- Every food is a full meal you'd want to eat. A recipe has its own ingredients and raises one stat.
- No multi-stat "super foods."

**[PROPOSED]** The word "tier" goes away. There are three things to track:

| Thing | What it decides |
|---|---|
| Zone | Which food it is |
| Cooking level | How likely every dish is to come out well |
| Quality | How good this particular dish is |

### The rules

**[PROPOSED]**

1. **One scale.** Dungeons and the band both use 1–30 for this version. At 10 levels a zone, Hollin and Caradhras would be 31–40 and Moria 41–50.
2. **Food adds a flat number of points, the same whoever eats it (Wes, 27 December 2026).** This replaced a percentage with a hidden cap. Each zone's food adds more than the last, so there's a clear reason to want it. Old food fades because the company's own stats grow.
3. **Quality sets how many.** The numbers are `points` in `recipes.json`.

   | | Crude | Common | Fine | Superb | Pristine |
   |---|---|---|---|---|---|
   | Bree-land | 6 | 8 | 10 | 13 | 16 |

4. **One cooking level sets the odds of each quality (Wes, 27 December 2026).** See section 7.
5. **XP:** early levels in a zone come fast, and the last few are slow.
6. **Recipe Rank is removed,** and cooking grimoires too.
7. **Sweeping old dungeons is allowed,** with reduced XP and loot.
8. **Two-stat food starts at Rivendell,** using the dishes the player already knows. The lead stat gets all the points and the second gets half. Third and fourth stats come well after Moria, so don't design them now. Store a dish's boosts as a list so they can be added later. Any two dishes from the same land go in one pot (`rivendell.md`).

---

## 7. The kitchen

Rewritten 26 December 2026 from step 2 of Wes's page. Built. The numbers are first guesses, and they're all in `cooking.json`.

**[DECIDED]** Marked [Wes] on the page, or agreed to since:
- **A recipe is just a recipe.** It has its own ingredients, shares very few with other recipes, and raises one stat.
- **One cooking level (Wes, 27 December 2026).** Every dish you cook raises it, and a higher level improves the odds of every dish. No dish is locked behind it. This replaced practice for each recipe.
- **Cooking with care** takes longer, gives better odds and teaches much more than cooking quickly.
- Draughts are gone.

**[PROPOSED]** The rest.

### Recipes

The player knows all four from the start. One of each ingredient makes a batch. Cooked quickly it's 2 servings, and with care 3 (Wes, 26 December 2026).

| Dish | Raises | Needs |
|---|---|---|
| Boar with Apples | Might | Boar, apples, sage |
| Buttered Trout | Agility | Trout, wild leek, rosemary |
| Spiced Mutton Roast | Vitality | Mutton, taters, caraway |
| Mushroom Supper | Will | Mushrooms, barley, thyme |

### Extras in the pot

**[Wes, 30 December 2026]** Once the pedlar's spice box is on the shelf, put up to two extras in a pot and see what they do together. The whole batch gets them. This replaced choosing one for each person before a fight.

- **Every dish opens its own page, with a big pot over the fire (Wes, 30 December 2026).** Tap something on the spice shelf and it drops into the stew. Tap it again and it comes out. It's tapping and not dragging, because a player cooks hundreds of pots.
- An extra does the same thing in every dish. Two together do something of their own, and it's a "?" until a pot of it is done.
- Meals with different extras are kept apart in the pantry. Guests, errands and the slate get plain meals first.
- What each one does, the win rates and the reasons are in `extras.md`. The words and numbers are in `addins.json` and `mixes.json`.

### The cooking level and care

- **One number, out of 100:** the cooking level, plus care, plus a proper kitchen.
- **[PROPOSED]** Levels 1 to 10 in Bree-land. Each adds 6 to the number, so level 10 adds 60. Care adds 20, and the kitchen adds 20. The first level takes 45 XP and each one after takes more, about 3,800 in all. In the Lone-lands it goes on to 20: see `design/lone-lands.md`.
- Older saves add up the XP from every dish to set the level.
- **Cooking with care is how you learn.** It gives 15 XP for Common, 22 for Fine, 30 for Superb and 37 for Pristine. Cooking quickly gives 2, so doing it nonstop is never the fastest way to learn.
- Quick takes 5 minutes and careful takes 30 minutes from the first batch **(Wes, 30 December 2026)**. **The better the cook, the faster it goes (Wes, 26 December 2026):** 3 and 20 at level 10. The 20 is Claude's number. It never gets longer. A new cook used to get 15 minutes and then jump to 44, and Wes said it felt terrible.
- Careful could start at 45 if the cook's skills cut enough off it (Wes, 30 December 2026). All of the Fire skills together take a level 20 pot from 20 minutes to 14.

### Skills for cooking, gathering and gardening

**[Wes, 30 December 2026]** Every level gives a point, and every skill takes up to two. Wes approved them to try as written and change later.

- Each of the three has its own tree: three branches of four skills. Points come from levels 2 to 20, and you can take a tree's points back once a day.
- Harvests give gardening XP, so gardening has a level too.
- None of them make anyone stronger in a fight or change how well a dish turns out.
- They look like the company's trees, and a skill is faint, with no name, until the one before it has a point (Wes, 30 December 2026).
- What each one does, and how the numbers were checked, is in `home-skills.md`. The words and amounts are in `home_skills.json`.
- **[PROPOSED]** The numbers are in `cooking.json`. By `tools/economy.py`, Bree-land is finished in about 12 days at 5 sittings a day, 18 at 3 and 6 at 10. It was about 19 at 5 sittings before the cooking level.
- The dish shows the number, what it's made of, and the chance of each quality:

| Number | Common | Fine | Superb | Pristine |
|---|---|---|---|---|
| 6: first ever pot, quick | 56% | 44% | | |
| 26: first ever pot, careful | 44% | 50% | 6% | |
| 60: level 10, quick | 24% | 36% | 30% | 10% |
| 80: level 10, careful | 12% | 28% | 30% | 30% |
| 100: level 10, careful, in a proper kitchen | | 20% | 30% | 50% |

- Nothing comes out Crude. A bad pot is Common.
- The quality is settled when the pot goes on, so closing the app can't roll it again. The XP is counted when the pot is done.

### Serving the guests

- **Spare meals are served at the Prancing Pony,** for gold only. Better food pays more.
- **The hungry guest.** One guest at a time is hungry for one dish. Serving it pays 3 times the gold.
  - They only ask for dishes the player knows, and never the same one twice running if there's a choice.
  - They wait as long as it takes. The next one comes in when the player gets home from a day out.
  - It's there so the player has a reason to cook more than the few dishes that suit the company best. Keep it to one guest: no order board or reputation.
- Each zone has its own place to serve. The Forsaken Inn is the suggestion for the Lone-lands. The Trollshaws have a watch-house instead of an inn (`trollshaws.md`). Rivendell has the Hall of Fire (`rivendell.md`).

### The camp

**[PROPOSED, except where marked]** Built 26 December 2026. You can cook everything anywhere, and a better camp makes it better (DECIDED).

| Upgrade | Gold | What it does |
|---|---|---|
| The old house | 15 | Everything else in Bree is built there |
| A second hearth | 25 | Two dishes at once. The player starts with one |
| Garden beds | 60, then 100 | Something else to grow. The first bed is free |
| A proper kitchen | 400 | Adds 20 to every pot |

- **The proper kitchen is Butterbur's second quest (Wes, 30 December 2026):** the supper thief. Bill Ferny steals a supper made far too hot. A save that already had it for sale still does.
- **Fighting pays about as well as selling the food (Wes, 30 December 2026).** A win never pays less than four Common meals sell for, which is 8 gold. Four Fine ones sell for 12. The Neekerbreekers pay 8 to 12 gold, the Wolves 12 to 16 and the Wolf-Master 20 to 30. They paid 3 to 5 and 5 to 8 before, so early on it was safer to sell the food than to fight. Guests and spare meals pay the same as they did.

### How long Bree-land takes

**[PROPOSED]** From `tools/economy.py`. About 60 visits, or two weeks at four a day. A visit is one full day out, about three pots and one fight.
- Every place is found by about visit 8, exploring once a day.
- The second fire comes at about visit 9, all the beds by 18, and the kitchen at about 35.
- Those visits are from before 30 December 2026. With the new pay and prices, someone who looks in five times a day has the house after about 7 hours, not 28, and the second fire after about 28 hours, not 62. All of Bree-land takes about 11 days, not 12.
- The Wolf-Master opens at about visit 30, after about 100 pots.
- Someone who only cooks two pots a visit gets there at about 44, and the kitchen at about 64.
- About 950 ingredients are still left over by the end, so nobody runs short.

### Recipe count

**[PROPOSED]** 16 in total. Rivendell adds none.

| | Food | Draughts | Cures |
|---|---|---|---|
| Bree-land | 4 | gone | 1 |
| Lone-lands | 4 | 2 | 0 |
| Trollshaws | 4 | 0 | 0 |

---

## 8. Ingredients, gathering and the garden

### Ingredients

**[DECIDED]** Scrap the old ingredient lists and start over.

**Bree-land now (step 2 of Wes's page).** Ingredients have no quality. The table under this is the old plan. It still stands for the later zones until step 4 replaces it.

| Place | What's there | Found |
|---|---|---|
| The Chetwood | Boar, mushrooms | Known from the start |
| Hedgerows below Bree-hill | Apples, barley, sage | Known from the start |
| Streams near Staddle | Trout, wild leek | South, 1st trip |
| A sheltered south slope | Mutton, caraway, rosemary | North, 2nd trip |
| Old camps on the East Road | Athelas, thyme | East, 2nd trip |

- The two starting places cover all of Boar with Apples.
- Honey, for poultices, comes from hives (Wes, 29 December 2026, in HearthCraft Full). They're bought again in each land. Heartflame pepper is parked for step 4.
- Claude picked what grows where.

**[PROPOSED]** 21 ingredients, down from 163. Each has one job. (The Lone-lands and the Trollshaws were each built with 12 of their own instead. They're in `design/lone-lands.md` and `design/trollshaws.md`.)

| | Bree-land | Lone-lands | Trollshaws |
|---|---|---|---|
| Meat | Hog | Venison | Mutton |
| Berries | Hedgerow berry | Thornberry | Bilberry |
| Roots, grains, nuts | Taters | Burdock | Chestnut |
| Greens, herbs | Brookcress | Heather tips | Wood sorrel |
| Draughts | Heartflame pepper | Sloe, Dawnwort* | Wolf-moss |
| Wounds | Athelas | (athelas) | (athelas) |

- **Staples everywhere:** flour, onion, butter. They stay stocked by themselves. The coop and dairy go away. Hives are back (Wes, 29 December 2026), because honey isn't endless any more.
- \* Placeholder name Claude made up.
- Kingsfoil is another name for athelas in Tolkien, so it isn't a separate ingredient.

### Gathering

**[DECIDED]**
- The challenge of cooking is in finding the ingredients: knowing the right place to look. Cooking itself is the reward, with no minigame.
- What the player learns about the land is written down for them, place by place.
- The player should never have to wait for rain, or repeat a trip because it came up short.
- Hard-to-find plants can eventually be grown at home, but unlocking that takes real effort.

**[PROPOSED]** Going out:
- **The map (Wes, 26 December 2026).** Bree-land is a picture the player taps. Known places are marked, and unknown ones are a "?" in the mist. Tapping one opens its panel. Finding a place clears its mist. It replaces picking places from a list, because Wes felt exploring and gathering were muddled together.
- **Plan your day on the map (Wes, 26 December 2026).** The day has a morning, noon and evening. Tap a place and pick which parts to spend there, then add it to the day. Go to three different places for a good spread, or give one place half the day or all of it to get a lot of one thing. Parts can be left free. Each takes 10 minutes somewhere new, with its own chance of a clipping, and counts as one trip for what's learned.
- **The better you know a place, the quicker the trip (Wes, 26 December 2026).** Every 5 trips there take a minute off, down to 6 minutes. A new zone starts the player as a stranger again. There's no separate exercise to train, because running a timer to shorten timers is a grind. Exploring always takes 10.
- A direction that takes two trips has thinner mist after the first.
- **Fights have their own map, on Missions (Wes, 26 December 2026).** It's the same picture of Bree-land, with fights where the Map tab has ingredients, so neither gets crowded. The neekerbreekers are by the marsh, the wolves at Andrath on the Greenway south of Bree, and the Wolf-Master deep in the Chetwood. Every fight shows its level. One the company isn't ready for has a lock, and tapping it says what level it needs. There's no mist, because nobody explores from there. Where each fight is comes from `encounters.json`.
- **The Barrow-downs are on the Missions map from the start, south-west of Bree (Wes).** They have a name and a lock, and nobody can go there yet. The barrow inside them stays secret.
- **Anything you can't do yet says what's missing, with a button to go and get it (Wes).** A dish says where its ingredient grows. If nobody's found it, the button opens the map with the mist glowing. A mission says when nobody has a meal. A bare bed says how to get a clipping. It never says which meal a fight needs.
- **Gather (Wes):** pick a place and one thing to go for. Each part of the day always gives 3 of it, plus 2 surprises from the same place.
- **Or gather a bit of everything (Wes, 26 December 2026).** The same 5 things, shared out as evenly as they go between everything that grows there.
- **Explore (Wes):** pick a "?". It takes 10 minutes. New places are always in the same spots, never luck. Every trip also brings home 3 things from along the way, so nobody comes home empty.
- **There is no weather (DECIDED, Wes, 26 December 2026).** It used to give one extra ingredient in a place's best weather. It almost never changed where anyone went, and it was one more thing to remember.
- **The gathering level raises the chance of a clipping (Wes, 26 December 2026).** That's its job.

### Beautiful places

**[PROPOSED, except where marked]** Wherever they go, there's a small chance they're inspired by the natural beauty around them, and it gives the company new strength to go on (DECIDED, Wes, 26 December 2026).
- **It's never a place on the map, but for one below.** It used to be one to find in the west, and then anyone could go there on purpose. Now nobody can go looking for it.
- Every part of a day out has a 3% chance (Wes, 28 December 2026), gathering or exploring, and one a day at most. That's about once in 33 stops. At 1%, Wes got through Bree-land without seeing one. Wes then set 5%, and brought it down to 3% the same day.
- It has its own screen when they get home, before the harvest: a picture, that the beauty of Middle-earth reminded them there are still good things worth fighting for, and what it does. It gives no loot, XP or gold.
- West of Bree has nothing to find, so it isn't on the map. It had a stone with an old coin, and Wes took it out: there's no sense in finding a place you never go back to (30 December 2026). It's meant to return with a rune (section 9).
- **The two seats in the Lone-lands are the one exception (Wes, 30 December 2026).** The first visit is always beautiful. After that it's 3%, like anywhere.
- **+50% inspiration chance in their next fight (Wes).** It's added to every inspiration roll, so with Fine food 18% becomes 68%. It's spent on that fight even if no Dark Hour comes. The mission says they have it.
- Still a stand-in: the picture.

### What you learn about a place

**[PROPOSED]**
- It's on the place's own panel on the map. Each trip adds a line: what grows there, and what to look for.
- There's no separate field book any more. Step 4's page about the old kings' blades will need a home.

### The garden

**[PROPOSED, except where marked]**
- **It starts with one bare bed, and the player plants it on purpose (Wes, 26 December 2026).** Clippings come home from days out, and the Garden lists the ones they have.
- Nothing to plant is given away. Taters grow wild at the Streams near Staddle, so they're found like everything else.
- **Some things can only be gathered (Wes):** meat, fish, apples and mushrooms. Honey comes from hives (Wes, 29 December 2026). The map says whether a plant can be grown.
- **Each bed has a timer (Wes).** 30 minutes at most, by the clock, so it's ready about when a full day out is. A ripe bed waits to be harvested, and nothing piles up while the player is away. That and meat are why it can't replace gathering.
- **It takes a clipping, a bed and gold, all paid once (DECIDED).** After that, planting is free for good. A bed takes 30 minutes and gives 10, which is more than a whole day spent gathering that plant. Wes wants the garden to raise the yield a lot.
- **Harvesting empties the bed, and the player plants it again each time (Wes, 26 December 2026).** This replaces beds that kept growing by themselves.
- **Clippings are a rare find, not a choice (Wes, 26 December 2026).** Each part of a day has an 8% chance of one at gathering level 1, 2% more for each level, and 40% at most. It's always of something they're carrying home, and most likely what they went for. There's no sure one by the third trip any more. One is enough to grow that plant in any bed.
- **Plant something different from last time and it grows faster (Wes, 26 December 2026).** 20 minutes instead of 30. Each bed says what it grew last. Only a harvest counts as "last time", so swapping crops can't earn it.
- Changing what a bed is growing is free, and starts the new crop from nothing.
- Three beds at most in this version, so the player chooses what's worth growing.
- The garden pays no gathering XP. That comes from going out.
- Compost is gone for now. It paid for better crops. Wes's page keeps it for later, as a bigger harvest.
- Meat can't be grown. It's always hunted.

### Pipe-weed

- **Each leaf has to be found in the wild first (Wes, 28 December 2026).** So far only in HearthCraft Home. Southlinch grows on the sheltered south slope and Old Toby at the old camps. A stop there has the same chance as a clipping, and once is enough. Until then the garden doesn't mention pipe-weed.
- **Two beds of its own (Wes, 26 December 2026).** The first is free and the second costs 80 gold. A bed takes 4 hours and fills one jar with 8 pipefuls. It was 8 hours until 30 December 2026, when Wes halved it along with the jars and the ale.
- **Old Toby is for the cook, and Southlinch, Bree's own leaf, is for the company (Wes chose the idea, Claude the leaves).** A pipeful while a batch cooks with care gives more XP. Quick batches get nothing from it. A pipeful each before a fight gives everyone more Fate, with one button.
- **The longer it's in the jar, the stronger it is (Wes).** There are only two jars, and a full one can't take a new harvest.

| Age | After | Old Toby: a careful batch gives | Southlinch |
|---|---|---|---|
| Fresh | 0 | 10 more XP | +1% Fate |
| Cured | 12 hours | 20 more | +3% Fate |
| Aged | 36 hours | 30 more | +5% Fate |

- Wes set the Fate at 1 to 5%. In the simulator that changes the win rate by less than half a point. 20, 40 and 60% would add about 2, 5 and 7 points.
- No Fate food still holds. This is a leaf, not a meal.
- **It only comes from the West (Wes, 29 December 2026).** Later lands don't have leaves of their own. Their ground has to be mended before western leaf will grow there, and `design/lone-lands.md` has the first one. The numbers are in `pipeweed.json`.

### Ale

**Ale is for income, and it's earned one step at a time (Wes, 26 December 2026).** The player pays people to build things. There's no timber or stone to carry.

1. Once there's a second hearth, the Pony holds an ale competition. They only sell the winner's ale, which is the reason to make a good one. Everyone who enters gets a plain recipe.
2. They brew at home in one free barrel. A cask takes 6 barley. Water is free.
3. They enter a cask, and the button shows the chance to win. They can try again with every cask, and it always leaves 5 rounds.
4. Winning pays 50 gold, and the Pony buys their ale from then on.
5. A second barrel costs 60 gold and a third 120. Barrels are all alike. More of them means more ale (Wes).

**The yeast sets how good ale can get, and time in the barrel gets it there.** A yeast is kept for good once it's found.

| Yeast | Found | Best ale | Takes | Wins | Sells for |
|---|---|---|---|---|---|
| Baker's | from the start | Fine | 12 hours | 25% | 20 gold |
| Orchard | 30%, the first time they pick apples each day | Superb | 24 hours | 60% | 45 |
| The old hobbit's | he gives it to them, once they've fed his barn-raising | Pristine | 36 hours | 90% | 75 |

- **The old hobbit's yeast is a quest (Wes, 31 December 2026).** He comes to the Pony after the first win against the wolves. They beat the Wolf-Master, and then feed everyone who comes to raise his new barn: 6 meals, Fine or better **[Rec]**. There's no wood or stone to fetch. His words are stand-ins by Claude, in `errands.json`, and Wes can rewrite them.
- **It took the place of honey yeast from the Chetwood.** Old saves keep their honey yeast. For the famous ale, the two count as the same.
- **In HearthCraft Full, apples from their own orchard count as picking apples too.** Otherwise building the orchard made the yeast harder to find. The recipe says where to look for the next yeast.
- **One chance a day, not one a trip.** With a chance on every trip, someone playing 3 times a day waited weeks for what a half-hour player found in 2 days. This way going out more never becomes a chore.
- **A round shared after a win adds 10% to its XP, which is 3 for each of them.** Rounds come from casks they entered, or a cask they keep instead of selling. Once for each fight.
- Ale never heals and never shortens a rest. That belongs to the Houses of Healing.
- By `tools/economy.py` with the halved times, someone playing 5 times a day first wins on day 3 (it was 4.4) and finishes Bree-land in 10.1 days (it was 11.3), with about 1,100 gold left (it was 930).
- Wes agreed to all of these numbers. They're in `ale.json`.
- **[PROPOSED] Still to build:** rare recipes found while exploring.

**Four choices make an ale (Wes, 30 December 2026).** Built in 0.48 as a first version to try. The idea is Wes's, and the numbers are **[Rec]**.

| Choice | Options | What it decides |
|---|---|---|
| Flavor | Apple, sage, or none | What it helps with on tap. It takes 4 apples or 4 sage |
| Malt | Pale or brown | Pale helps less and lasts longer. Brown helps more and runs out sooner |
| Brew | Cool or warm | Warm takes half the time, and stops one grade lower |
| Yeast | Any they've found | The best grade it can reach |

| On tap | Pale | Brown |
|---|---|---|
| Apple: hungry guests pay more | 30%, for 8 guests | 60%, for 3 |
| Sage: careful pots take less time | 10%, for 16 pots | 20%, for 6 |

- Those are for Fine ale. Common lasts three quarters as long, Superb half as long again, and Pristine twice as long.
- **Common ale is only what warm baker's yeast makes:** 3 hours, 10 gold, and 10% to win.
- **One ale is on tap at a time, and it only runs out by being used.** Changing it keeps the rest of the old one. It's one tap wherever they are.
- A cask that's kept goes to the tap, and still gives its 5 rounds. A cask that's judged leaves half as much for the tap.
- **No ale helps in a fight, heals anyone or shortens a rest.**
- **Plain ale is what there was before.** It needs no apples or sage, because neither grows in the Lone-lands. It does nothing on tap.
- **One famous ale, only in Bree-land,** with an exact flavor, malt, brew and yeast. It differs from game to game, and never uses baker's yeast. It's saved with their first cask, so adding flavors later can't change it.
- **A small jug from each cask is ready after 2 hours** and says how many of the 4 choices are right. The brewing book keeps that for every ale they've made.
- Hints at the bar come after 1, 3, 5 and 7 different ales, one for each choice.
- **It's a quest in the log (Wes, 31 December 2026),** from the day they enter the Pony's competition, so there's a reason to try each choice.
- The Pony's regular order pays double for the famous ale. The competition's odds don't change for it.
- In the pace simulator, someone playing 5 times a day who brews everything warm, sells the famous ale and always has apple on tap still takes 10 days over Bree-land. They end with about 1,590 gold, where it was 1,170.
- **Agreed for later:** honey ale (rare finds come more often) and caraway ale (more XP from a win). Once caraway is in, only it gives that XP. The Brewer skill tree comes after Wes has played this.
- **The famous ale's name (Bree-hill Best) and its 8 hints are stand-ins.** Wes asked Claude to make them up for now (31 December 2026) and can rewrite them in `ale.json`.

---

## 9. Draughts, ailments, damage types and relics

**[DECIDED]**
- Each zone has draughts for the ailments you can meet there.
- All magic damage is **Light** damage, whoever casts it.
- Nobody deals **Westernesse** damage innately, including the Captain. It only comes from relics.
- **Armor does nothing against Light damage.** That gives the player a second answer to armor if they can't or don't bring Potency.

### Draughts

**Draughts are gone (Wes, 25 December 2026).** What follows is the old plan. Warmth comes back in step 4 as something added to a dish.

**[PROPOSED]**

| Zone | Draughts |
|---|---|
| Bree-land | Warmth (cold), only for the hidden boss |
| Lone-lands | Potency (armor), Hope (dread) |
| Trollshaws | None of its own (Wes, 31 December 2026). The focus draught matters again there |

- **Built in HearthCraft Full (28 December 2026):** the focus draught, against armor. Anyone can have it, and armor takes half as much off their steel. The Forsaken Inn gives the recipe before the goblins. See `lone-lands.md`.
- Each member gets one draught, made in the kitchen and used up by the mission. It protects only that member, for the whole fight. Built for Warmth. Draughts can be handed out before any fight, and the Missions screen never says which fight wants one (Wes, 25 December 2026). In a fight that isn't cold it stays in the pantry, so none is wasted. Harder fights mix two problems to force a split.
- Hope doesn't exist in the data yet and needs writing.

### Ailments

**[PROPOSED]**
- **Cold** slows both damage and healing. Built: 45% in the barrow, for anyone without Warmth. A warming draught keeps out all of it. Draughts have no quality in HearthCraft Full.
- **Dread:** a newer version is being tried for Weathertop, where it lowers health instead. See `lone-lands.md`. The older plan: it cuts what each member does, both damage and healing. That member's own Will decides how big the cut is.
  - Work it out once at the start of the fight from their fed Will. Dread never lowers Will itself, or the two would feed each other in a loop.
- **Fatigue** was planned for the Trollshaws. The Trollshaws were built without it (`trollshaws.md`).

### Damage types

**[PROPOSED, except where marked]**
- Two answers to armor: brew Potency so weapons get through, or feed Will to the Captain and Keeper and lean on Light. Check in the simulator that both can win an armored fight and neither always wins.
- The goblins' 90% armor is too high for that (DECIDED). Start around 50% and tune it. It's 70% since 28 December 2026, because Wes wants that fight hard without the draught.
- Which kinds of enemy are weak to what is in the next section.

### Kinds of enemy

**[PROPOSED]** Talked through with Wes on 30 December 2026. It only sorts out who's who and what each kind is weak to. How much it matters in a fight isn't decided. Only Steel, Light and Westernesse are in the game so far.

| Kind | Who | Weak to |
|---|---|---|
| Humanoid | Dunlendings, the Rhudaur Men, bandits | Nothing. No damage type goes with them **[Wes]** |
| Beasts | Wolves, wargs, neekerbreekers | Fire |
| Spiders | The Black Firs, Mirkwood | Fire |
| Troll-kind | Stone-trolls, cave-trolls | Light, because the sun turns them to stone |
| Wraiths | Wights, Ringwraiths | Westernesse |
| Orc-kind | Goblins, Orcs, Uruks | Elven Steel |
| Ancient Evil | Balrogs, the Watcher in the Water | Elven Steel |
| Dragon-kind | Drakes, dragons | Star-iron |

- **"The Dead" are the ones Aragorn calls at Dunharrow [Wes].** Wights and Ringwraiths are Wraiths. The relics and the barrow still say "the dead", and need to change.
- **Star-iron** is named for Túrin's black sword, forged from a fallen star, which killed Glaurung. It takes the place of the old Mormegil type, and Elven Steel takes the place of Beleriand.

### Relics

**[PROPOSED]** Wes's idea, and the scope isn't final. Hidden bosses drop rare gear.
- A relic is a named, one-of-a-kind item. Everyone can have one of their own (Wes, 29 December 2026), and carries it from the moment it's won. When they prepare, the player can pick their normal weapon instead (Wes, 29 December 2026).
- It does one unusual thing. It is not a flat stat boost, because the band's strength should come from food.
- There's no gear but relics until Rivendell, and never a gear shop. There, armor and cloaks are made at the forge (Wes, 31 December 2026). They make food work better and never replace it. See `rivendell.md`.
- Build only the Barrow-wight's for now. They all deal Westernesse damage, which is why they hit wights and wraiths harder. Each belongs to certain people:
  - **Barrow-blade:** there's one each for Aldric, Borin and a melee Fighter. Armor still reduces its damage.
  - **Barrow bow:** a ranged Fighter only. It never turns up for a company without one.
  - **Barrow runes:** the Keeper only. They lift Cael's light against the enemy, not the healing.
- Each is 5% harder. With the right plan, Fine food and Fine Warmth, the Barrow-wight goes from about 68% to 72% with the blade, 79% with the bow too, and 84% with all three. At 10% each, all three won 95%, so it was cut. Going in without Warmth still loses, even with all three.
- Relics don't protect anyone from dread (Wes's call).
- **The Riders need them (Wes, 29 December 2026).** Plain weapons do 5% of their damage to the Ringwraiths. In the barrow they still do half. With no relics, Weathertop's second fight can't be won.
- **They're farmed (Wes, 29 December 2026).** Every win over the last barrow has a 1 in 3 chance for each relic they don't have, and brings home two at most. They're never free.
- **Each person has a Relic page,** next to About and Skills: its picture, what it does, and whether they carry it. Finding one is a moment of its own, and the player can name it there or later (Wes, 29 December 2026). The pictures are from PixelLab, and Wes wants them to look like The Lord of the Rings and not a cartoon.
- Built.

### Runes for carving

**[PROPOSED]** Wes had the idea on 30 December 2026: hidden places hold runes for runic carving. Not built.

- **A hidden place should be worth going back to (Wes).** The runes are how.
- **Each place has its own rune, and every carving uses one up.** Another weapon with the same rune means another trip.
- A visit takes one stop of a day out, and brings home one rune and no food.
- The places are the waystone, the beacon, the garden with no house and the two seats. The stone on the Greenway comes back as Bree-land's.
- What happens at each one now stays.
- **Runes and carving go in together, not before.** A rune with no use yet would be the old coin again. Carving waits for Rivendell (`future/wishlist.md`).
- Not decided: what each rune does, and what a carving costs.

---

## 10. Wounds and the Houses of Healing

**Wounds never kill.** Nobody in the company dies.

**Who rests (Wes, 26 December 2026).** "Any wound means resting, even if you win." A fall is a wound.

| How it ended | Who rests | How long |
|---|---|---|
| Won, or ran out of time | Anyone with a wound | 10 minutes |
| Lost | Everyone who went | 30 minutes |
| Lost, and someone fell 5 times | That person | Needs the Houses of Healing |

The Captain falls in most wins, so he'll often need the 10 minutes. Someone who falls 5 times is out for the rest of the fight. Only the Light of Laurelin or Red Dawn brings them back.

Ale never heals anyone or shortens a rest. That belongs to the Houses (Wes, 26 December 2026).

**Being tried in Barrow-downs Test (28 December 2026):** each wound makes someone hit and heal 5% weaker until they've rested. See `barrow-draughts.md`.

### Houses of Healing

**[DECIDED]** It stays in the game.

**Open: Wes is still working this out.** What they want so far (25 December 2026):
- It's an unlock of some kind, not open from the very start.
- Rest always heals ordinary wounds, just slowly. The Houses are the better way, so finding them is a reward and not having them is never a wall.
- Later in the game, some things can't be healed without the Houses. The player gets plenty of warning before they can meet one.
- Someone hurt that way before the Houses are unlocked is out until they are, but never lost. The rest of the company can still fight.
- Unlocking the Houses never depends on winning a fight that needs them.
- It has its own discovery and its own healing system, separate from the kitchen.
- The player doesn't start with athelas.

**For now (Wes, 28 December 2026):** two sections, Athelas concoctions and Malady draughts, and both give healing XP. What the healing level is for isn't decided. **On hold until Wes works out the mechanics (28 December 2026).** The poultice stays as it is until then, without a real use. **A problem to settle here:** before the book, someone who fell 5 times rests 2 hours and is fine. After it, they need a poultice and then 2 hours, so learning the poultice makes that wound worse.

Until that's designed, the game keeps today's rules: the Wolf-Master's book unlocks Athelas Poultice (2 athelas and 1 honey), and before that a grievous wound is a 2-hour rest. Hardly anyone ever gets one (29 December 2026, see `future/wishlist.md`).

**The earlier plan, which Wes isn't happy with.** Don't build it. It had healing open from the start with no XP or levels, one cure known from the start, and tomes from main bosses that made cures better and faster.

---

## 11. The simulator

**[DECIDED]** We need a fight simulator to balance with, both headless and with a GUI for testing by hand and seeing results.

**[PROPOSED]** One engine, used everywhere:
- The fight engine lives in a plain Kotlin module with no Android code. The app, the headless simulator and the GUI all use it.
- **Headless:** a command that runs thousands of fights from the real JSON data files and prints win rates. It takes the fight, band level, each member's food and quality, draughts, who is missing, and what is sent at the break. A fixed random seed makes results repeatable.
- **Plan grid:** one command that tries every food plan against a fight and shows the win rate for each. This is the main balancing tool.
- **GUI:** a local web page served by the same Kotlin code, so it opens on any computer or phone on the home network. Pick a fight and a band, run one fight and watch it, or run 1,000 and see the results.
- The GUI can override numbers (enemy health, drain, hits, armor) for quick testing, and shows the changed values so they can be copied into the data files.
- Once it works, the two old simulators are deleted.

---

## 12. Later: burgling

Don't build this until Wes has played Bree-land and said it's fun.

**[DECIDED]** The hobbit provisioner can burgle. It brings back something physical, as Bilbo did, and it can also scout.

**[PROPOSED, except where marked]**
- It uses a stop in the day, so the player gathers less.
- The player goes in one step at a time and chooses after each: go deeper, or get out.

  | How deep | What you get |
  |---|---|
  | 1 | Who hits hardest, and how |
  | 2 | What they're weak to |
  | 3 | A look at three things. You can carry one |

- The three things are always useful in different ways: something the enemy needs (the fight starts easier), a fine ingredient, or a clue to a secret such as a hidden boss. The player chooses which to take.
- **There's a small chance that one of the three is Pristine, and a very small chance that it's a rare relic (DECIDED).** It's a surprise bonus, and the game never shows the odds. No fight may ever need one from burgling. Weathertop needs the barrow's, which are farmed (Wes, 29 December 2026).
- If you're caught, you keep what you learned but carry nothing out, and the fight starts harder.
- No burgling level.

---

## 13. Open and parked

### Open questions

| Question | Needed by |
|---|---|
| The melee Fighter's name, people, personality, favorite food, and reason for leaving Bree. A placeholder stands in until then | Phase 6 |
| How the Houses of Healing unlock, and how discovery and healing work there (section 10) | Phase 7 |
| What the player character is called. Use "the provisioner" until then | Any time |
| What gold is for | Before Phase 8 |
| A real name for Dawnwort | Lone-lands |
| Rivendell's very hard fights | After the rest of Rivendell |

### Parked

Keep the code or data, hide it from the player, and don't design for it.

- **The Market and gold.** The Market is parked (DECIDED). It will have a use later, but there's no plan for it yet. **[PROPOSED]** Gold stays visible, because guests pay in it (section 7). It's a coin at the top of Home, Cook, the Pony and the Garden, where gold is earned or spent (Wes asked for the coin, 26 December 2026). Seeds were the only thing it bought, and the garden no longer uses them. The hidden Market still sells them until it gets a new purpose.
- **The Elf and Dwarf bands** (Mithlost and Undermarch), and the second-band unlock.
- **Beleriand and Mormegil damage.** Elven Steel and Star-iron are meant to replace them (section 9).
- **Despair, disease and other wound types,** with their Radiance and Hale draughts. No zone in this version uses them.

## 14. The look

Wes approved this on 25 December 2026. It's Bag End's round green door at dusk, kept as plain as an MMO's fight screen.

- Deep green, milk-white words and one brass color. Brass marks what you can press. The phone's own colors and light mode don't change it.
- **Each look means one thing (Wes, 30 December 2026):** solid gold is the main thing to do here, a gold outline is something else you can do, a cream line is the page you're on, a green dot is ready, orange is trouble, and gray with a reason is something you can't do yet. Fine is teal and Pristine is rose, and nothing else uses them. Fights and their reports keep their own colors.
- **Five tabs, the same in every land (Wes, 30 December 2026):** Gather (Go out, Garden), Kitchen (Cook, Pantry), Home (Today, Inn, House), Company (People, Healing) and Missions. An upgrade is on the page it improves, on the same card everywhere. Today has the cooking rings, the day out and what needs the player now, and it's the only page with shortcuts.
- **The land's name is on a strip across the top, in its own color.** Tapping it is the only way to set out for another land.
- Circles are for people and for anything with a timer.
- **Home shows cooking and gathering at once (Wes, 26 December 2026).** The ring is for a fight, or else the hearth. With two hearths there are two rings, the same size. Under it, a card has a small map of the day out: where the player is, where they're going next, and how long until they get there. The first third or so of each stop is drawn as walking. That's only for show, and doesn't change how long the day takes.
- Things you can tap look like buttons.
- **A finished pot says so (Wes, 26 December 2026).** Kitchen gets a dot, and Home's ring shows the dish and "Ready" once nothing else is running. The kitchen then says what came out and how good it is. The meals are already in the pantry, so a pot nobody has looked at never holds up a fire.
- **Home has a hearth behind its top (Wes, 26 December 2026):** pots, a kettle, a sack of taters, leeks in a bag, a table and a sleeping cat. Cozy, and a little busy. The ring sits on the front of the cauldron, and the four people who used to be around it are gone. With nothing cooking, the fire is down to embers. It scrolls away with the page. PixelLab drew it, in the style of the Prancing Pony picture.
- **The app's icon is a round green hobbit door, half open, with hearth light spilling out (Wes, 26 December 2026).** Tapping it opens on a stone hearth with a pot on the fire, a gathering basket and a loaf of bread. It shows only while the game starts, and needs Android 12 or newer. Wes looked at rings first, Barahir's and the One Ring, and chose something homely. PixelLab drew both (`design/pictures/icon`), and `tools/icon.py` turns them into what Android needs.
- **Missions is where the company is fed, and Company is who they are and what they carry (Wes, 26 December 2026).** They used to share the meals, and Missions didn't show what a meal did. Now, on a mission, tapping someone shows their health, damage and stats with the meals left for them. Tapping a meal shows what it changes, and a button gives it to them. The pick is saved. It never says which meal a fight needs. The Pony can't buy a meal someone is taking. Company shows each person's stats, relics, story and inspiration, and has the Healing tab.
- **A mission explains itself (Wes, 26 December 2026).** It shows why they have to go, then the type of fight, its length, the enemy's health, the level and the reward, and one line on how it's won. A "Battle guide" button explains the types of fight, Dark Hours and the rest.
- **Cook and Garden have a picture behind the top, and it changes with the zone (Wes, 26 December 2026).** They're pixel art at dusk and scroll away with the list. In Bree-land, Cook has the Prancing Pony and Garden has a kitchen garden, which is only scenery and doesn't show what's planted. In the Lone-lands, Cook has the Forsaken Inn, and Home has the camp below Weathertop. `tools/backgrounds.py` draws the Bree-land ones. PixelLab made the others, and `tools/finish_backdrop.py` melts their edges into the screen.
- **The meters are the star of a fight.** The company's damage a second is the biggest number. Under it, one bar for each person, ranked, with their total, damage a second and share. The bars change places as the lead changes. Healing has its own.
- Each person keeps one color everywhere.
- Someone's whole tile is their health bar: green, then orange at half, then red at a quarter.
- A Dark Hour takes the green out of the whole screen until it passes.
- **Inspirations get small pixel animations (Wes, 25 December 2026).** They play in the strip under the enemy's health and never cover the meters. For the bow, the lightning and the Warden, the character stands on the left, the effect happens on the right, and the name sits between them. The other three stand in the middle with the effect on or around them, and the name at the left edge (Wes, 26 December 2026). When several are under way, the newest one plays.
  - Aldric throws his sword up in a battle cry, and a red sun rises behind him.
  - Cael raises both arms and his staff to the sky. A golden tree grows up behind him and arches over him. For Wrath of Zirakzigil he calls down lightning that keeps striking.
  - Borin takes blows on his shield, then splits the ground when he strikes back.
  - Mira looses the Black Arrow. The melee Fighter lands one huge sword blow, still called Bullroarer's Five-Iron. The enemy's health drops when either one strikes.
- **A killing blow gets its moment.** If the Black Arrow, the Five-Iron or Borin's strike ends the fight, the screen stays about four seconds before the report.
- The Missions screen never says what a fight needs. Working that out is the player's job.
