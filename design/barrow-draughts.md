# HearthCraft: how the company prepares

28 December 2026. **Wes approved writing this down and trying it in Barrow-downs Test.** The game itself doesn't change until Wes has played it and says so.

**In HearthCraft Full** (branch `full-game`), all of this is part of the whole game, joined to the house and the garden. These parts of the join are **[Rec]**, for Wes to change:

- The Barrow-downs open at level 8. All three fights are one trip, and each win pays when it's won. Losing or going home ends the trip, and the next one starts from the first fight.
- **Beating the last barrow brings everyone up to level 10 [Wes, 28 December 2026].** Anyone already there gets the usual 30 XP. It means nobody reaches the Lone-lands too low to fight the goblins.
- Losing to the cold is what lets them build the still-room (80 gold). It turns 3 heartflame peppers into 8 warming draughts in 30 minutes. Draughts are brewed in the Houses of Healing, on the Company page **[Wes, 28 December 2026]**, with whatever still is where they are. The pepper grows on a ledge above the south slope, which goes on the map when the still-room is built.
- Each leaf has to be found growing wild, and each grows in its own place. A pipe uses one pipeful a fight. The company's leaves don't get stronger in the jar. Only Old Toby does.
- Stances are gone. Small skill trees take their place, and only the Fighter has one so far: see `skill-trees.md`. Everything about stances below is history.
- Wounds, the new Dark Hour and steel against the dead work in every fight, not only the barrow.
- Relics come from the last fight in the barrow, and hit the dead 20% harder.

**[Wes]** is Wes's idea or decision. **[Rec]** is Claude's recommendation. Every number is **[Rec]**, from the simulator.

It replaces these parts of `cooking-level-and-barrow-downs.md`: athelas meals, the limit on spare meals, poultices at the fire, falling twice, the three leaves for mana, healing and inspiration, and the wight's sleep.

## The structure

> Each thing they prepare has one job, and none of them compete.

| What | Its one job | When |
|---|---|---|
| **Meal** | Makes them stronger | Before leaving, and at any campfire. Lasts until they eat another |
| **Draught** | Resists the malady: cold, and later Dread or Black Breath | Before leaving, lasts the whole trip |
| **Skills and pipe** | How they fight the next one | Before every fight |
| **Relic** | Hurts the dead properly | Found, and kept for good |
| **Houses of Healing** | Treats wounds | At home |

- Later zones bring a new malady and a new draught, never a new kind of preparation. A place with no malady needs no draught.
- Everyone gets a meal **and** a draught. Nobody ever has to choose between strength and the malady **[Wes]**.
- **If the malady isn't dealt with, they should lose [Wes].**
- A single fight is: prepare, rest, fight. The Barrow-downs are: prepare, rest, fight, campfire, fight, campfire, fight. A campfire is a rest away from home.
- At a campfire, anyone can have a new meal in place of the one they had **[Wes]**. The draught can't be changed.
- After a fight, the summary shows what each person's skills did.
- The pantry is the only limit. There are no carrying limits to remember.
- Nothing tells the player what a fight needs. They hit the wall, and the report shows what the cold and the dead cost them **[Wes]**.

## The dead

> Steel does half its damage to the dead. Light and Westernesse do all of it.

**[Wes, 28 December 2026]** This stays. Claude suggested taking it out, and Wes said to keep it.

- **Athelas isn't used in fights.** Using it as a weapon doesn't fit Tolkien **[Wes]**. It belongs to the Houses of Healing. The one exception is the Hope draught, against dread **[Wes, 29 December 2026]**. See `lone-lands.md`.
- The wight's health allows for the half damage, so nobody has to bring anything for it.
- Relics turn half damage into 1.2 times. The bow is too strong at that number: with it, the best plan clears the trip nearly every time. Not settled.

## The Fighter makes openings

**This was a stance, and it's gone.** Openings are now the Fighter's yellow skills in `skill-trees.md`.

> They hit half as hard, and everyone else hits 30% harder.

The idea of helping the others through fellowship is **[Wes]**. The rest is **[Rec]**. It's the Fighter's third way of fighting, beside their usual way and Reckless. It has to stay a choice, so the Fighter still has good reasons to do their own damage **[Wes]**.

| Win chance, best of the Fighter's own ways against openings | Own damage | Openings |
|---|---|---|
| Neekerbreekers | 97% | 97% |
| Wolves | 83% | 69% |
| Wolf-Master | 85% | 79% |
| Barrow-downs, Superb, no relic, against a wight of 100,000 | 60% | 87% |
| Barrow-downs, Superb, with the bow, against a wight of 150,000 | 22% | 16% |

At 40% instead of 30%, openings were also best against the Wolves and the Wolf-Master. A rule for single enemies was turned down: every fight has one health bar, so the game doesn't know how many there are.

## The malady: cold

- The second and last barrows are cold. Without a warming draught, someone hits and heals 45% less there.
- The draught is made from Heartflame pepper. Where that comes from and where draughts are made aren't settled for the real game. HearthCraft Full tries a still-room.

## The pipe

> A small comfort before a fight. Nobody ever needs it to win.

**[Wes, 28 December]** Pipe-weed is fun to find and use, and almost flavor. A leaf might be clutch now and then, but it never makes a big difference. The first leaves were far too strong: 20% more damage took Superb from 33% to 88%.

Each person smokes their own leaf, and smokes the same one again until it's changed **[Rec]**. Nobody is offered a leaf that can't help them. Sweet Galenas is only offered when there's a campfire after the fight, and isn't used up before any other.

**[Wes, 28 December]** Pipes can be smoked before any fight now, so the leaves have to be worth something outside the barrow too. A leaf can still be best for the barrow. Wes agreed to these.

How many more fights in 100 are won when everyone it suits smokes it:

| Leaf | What it does | Neekerbreekers | Wolves | Wolf-Master | Barrow, Superb |
|---|---|---|---|---|---|
| Longbottom Leaf | The first time they drop below a quarter health, they get 2% back | +5 | +3 | +1 | +3 |
| Southern Star | The first time anyone falls, they hit and heal 10% harder for 30 seconds | +1 | +5 | +2 | +3 |
| Westmansweed | The first time Cael runs out of mana, he gets 3% back. Only for him | +6 | +5 | +2 | +4 |
| Sweet Galenas | The next campfire gives back 55% of the health they've lost, not half | not offered | not offered | not offered | +5 |
| Staddle Brown | Wounds only weaken them half as much in this fight | 0 | +1 | +5 | +2 |
| Hornblower's Best | Their first three blows are lucky ones | 0 | +6 | +3 | +6 |
| Southlinch | Inspirations are 5% likelier, for each of them who smokes it | +2 | +3 | +2 | +6 |

- 10,000 fights each, and 4,000 trips for the barrow. Differences under about 1 point in a fight and 2 in the barrow could be luck. Mixing leaves wasn't tested.
- The first four names and Southlinch are Tolkien's. Staddle Brown and Hornblower's Best are made up, for Wes to check.
- Old Toby stays the cook's.

## Campfires and wounds

> A campfire heals hurts. It can't heal wounds.

- It gives back half the health they've lost, and all of Cael's mana.
- **A wound is a fall.** Each one makes them hit and heal 5% weaker until they've rested at home. Wounds carry through the whole trip, and at five they're out. The idea of a wound making them weaker is **[Wes]**.
- Poultices stay in the Houses of Healing, where they shorten recovery **[Wes]**.

## The Dark Hour

> It comes when nobody can be got back up and two of them are in the red.

- It starts when Cael can't get anyone else up, and two people are down or below 35% health. Nobody has to be lost first. The old rule was too narrow **[Wes]**.
- The screen stays dark and the banner stays up for as long as it lasts **[Wes]**. It ends when fewer than two are below half health.
- One roll when it starts, twice as likely to be answered, because it comes about once a fight now.

**One inspiration each.** Each person has one, and it can come in a Dark Hour. Cael's is Laurelin. The lightning (Wrath of Zirakzigil) is cut, because nobody else had a second one and it needed rules of its own **[Wes, 28 December]**. The main game still has it until everything moves over. Its animation is kept.

## The barrows

| | Type | What's there | Numbers, in the engine's seconds |
|---|---|---|---|
| First | Fend off | A lesser wight. Not cold | 52,500 health, gives up at 40%. Hits for 29 about every 10 |
| Second | Hold | Hands in the dark, in the fog. Nothing to kill **[Wes]**. Cold | 750 seconds. Hits for 10.2 about every 6, and wears everyone down |
| Last | Defeat | The Barrow-wight. Cold | 81,500 health, down from 85,000 to make up for the lightning. Hits for 21.5 about every 18, growing 10% a minute |

## The story

The fog on the Downs has been spreading as far as the Road, and people who walk into it aren't seen again. Nobody in Bree asks the company to go. They go because somebody should **[Wes]**.

- It's one barrow, and they go deeper into it. Every other barrow is sealed **[Wes]**. The three fights are the Mouth of the Barrow, the Burial Room and the Great Chamber **[Rec]**.
- A short page opens the trip, and another comes before each fight. They show the first time only, and can be read again **[Rec]**.
- The Great Chamber is the heart of the fog. The text never says what's in there. The player should just know they've found the boss **[Wes]**.
- Winning and losing each have a line or two.
- Each page has a picture of where they are **[Wes]**, and the same picture sits dimmed behind the camp and the fight **[Rec]**. They're made with PixelLab, whose terms (read 28 December 2026) leave us owning them, free to share, but not to train other models on.
- The words and pictures are on the branch `barrow-test`.
- Still to make: small pictures of the enemies by their health bars, and icons for effects like Cold.

## What the tests showed

All three barrows, level 8, without a relic or a pipe. 1,000 trips each, in the test app's own code. These are from when the lightning was in and the wight had 85,000 health. Without the lightning the first row was 38%, 79% and 95%, and the second 56%, 88% and 98%. With skill trees in place of stances the enemies have new numbers too. See `skill-trees.md`.

| | Fine | Superb | Pristine |
|---|---|---|---|
| Best plan found, same meals all the way | 35% | 74% | 94% |
| The same plan, with mutton for Borin, Mira and Cael in the second barrow | 47% | 85% | 97% |
| The same plan, but the Fighter does their own damage | 18% | 41% | 77% |
| The best plan without warmth | 0% | 0% | 0% |
| The best plan with the melee Fighter | 32% | 71% | 93% |

Wes wants level 8 with Pristine food to be close to certain.

## Not settled or not tested

- Other levels, and obvious meals, since the wight went down to 81,500.
- The three ordinary fights with the new leaves, wounds and Dark Hour all together. They need balancing before any of this goes into the game.
- Whether the company turns back if Aldric is out.
