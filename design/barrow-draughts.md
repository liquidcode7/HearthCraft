# HearthCraft: how the company prepares

28 December 2026. **Wes approved writing this down and trying it in Barrow-downs Test.** The game itself doesn't change until Wes has played it and says so.

**[Wes]** is Wes's idea or decision. **[Rec]** is Claude's recommendation. Every number is **[Rec]**, from the simulator.

It replaces these parts of `cooking-level-and-barrow-downs.md`: athelas meals, spare meals, poultices at the fire, falling twice, the three leaves for mana, healing and inspiration, and the wight's sleep.

## The structure

> Each thing they prepare has one job, and none of them compete.

| What | Its one job | When |
|---|---|---|
| **Meal** | Makes them stronger | Before leaving, lasts the whole trip |
| **Draught** | Resists the malady: cold, and later Dread or Black Breath | Before leaving, lasts the whole trip |
| **Stance and pipe** | How they fight the next one | Before every fight |
| **Relic** | Hurts the dead properly | Found, and kept for good |
| **Houses of Healing** | Treats wounds | At home |

- Later zones bring a new malady and a new draught, never a new kind of preparation. A place with no malady needs no draught.
- Everyone gets a meal **and** a draught. Nobody ever has to choose between strength and the malady **[Wes]**.
- **If the malady isn't dealt with, they should lose [Wes].**
- A single fight is: prepare, rest, fight. The Barrow-downs are: prepare, rest, fight, campfire, fight, campfire, fight. A campfire is a rest away from home.
- The pantry is the only limit. There are no carrying limits to remember.
- Nothing tells the player what a fight needs. They hit the wall, and the report shows what the cold and the dead cost them **[Wes]**.

## The dead

> Steel does half its damage to the dead. Light and Westernesse do all of it.

- **Athelas isn't used in fights.** Using it as a weapon doesn't fit Tolkien **[Wes]**. It belongs to the Houses of Healing.
- The wight's health allows for the half damage, so nobody has to bring anything for it.
- Relics turn half damage into 1.2 times. The bow is too strong at that number: with it, the best plan clears the trip nearly every time. Not settled.

## The Fighter makes openings

> They hit half as hard, and everyone else hits 30% harder.

The idea of helping the others through fellowship is **[Wes]**. The rest is **[Rec]**. It's the Fighter's third way of fighting, beside their usual way and Reckless. It has to stay a choice, so the Fighter still has good reasons to do their own damage **[Wes]**.

| Win chance, best of the Fighter's own ways against openings | Own damage | Openings |
|---|---|---|
| Neekerbreekers | 97% | 97% |
| Wolves | 83% | 69% |
| Wolf-Master | 85% | 79% |
| Barrow-downs, Superb, no relic | 60% | 87% |
| Barrow-downs, Superb, with the bow, against a wight of 150,000 | 22% | 16% |

At 40% instead of 30%, openings were also best against the Wolves and the Wolf-Master. A rule for single enemies was turned down: every fight has one health bar, so the game doesn't know how many there are.

## The malady: cold

- The second and last barrows are cold. Without a warming draught, someone hits and heals 45% less there.
- The draught is made from Heartflame pepper. Where that comes from in Bree-land isn't settled, and neither is where draughts are made.

## The pipe

One leaf before each fight, for the whole company, and it lasts for that fight. All four smoke **[Wes]**. The names are Tolkien's **[Wes]**, and the effects are **[Rec]** unless marked.

| Leaf | What it does |
|---|---|
| Longbottom Leaf | A little health back all through the fight: 1% every 10 seconds **[Wes]** |
| Southern Star | Everyone hits 20% harder |
| Southlinch | Inspirations are twice as likely. This replaces Fate, which never mattered |

- Old Toby stays the cook's.
- No leaf gives mana. In the tests it beat everything else, because Cael is the only one who uses it.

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

## The barrows

| | Type | What's there | Numbers, in the engine's seconds |
|---|---|---|---|
| First | Fend off | A lesser wight. Not cold | 52,500 health, gives up at 40%. Hits for 29 about every 10 |
| Second | Hold | Hands in the dark, in the fog. Nothing to kill **[Wes]**. Cold | 750 seconds. Hits for 10.2 about every 6, and wears everyone down |
| Last | Defeat | The Barrow-wight. Cold | 100,000 health. Hits for 21.5 about every 18, growing 10% a minute |

## What the tests showed

All three barrows, level 8, without a relic. Between 500 and 1,500 trips each.

| | Fine | Superb | Pristine |
|---|---|---|---|
| Best plan found | 57% | 87% | 97% |
| Best plan if the Fighter only does their own damage | 25% | 60% | 85% |
| The best plan without warmth | 0% | 0% | 1% |
| Obvious meals, usual stances, warm | 5% | 13% | 25% |

At level 5 the best plan clears 20, 40 and 77%. At level 10 it clears 82, 97 and 99%. Wes wants level 8 with Pristine food to be close to certain.

## Not settled or not tested

- Fine may be too generous at 57%.
- Openings weren't tested with the melee Fighter.
- The three ordinary fights with the new leaves, wounds and Dark Hour all together. They need balancing before any of this goes into the game.
- Whether the company turns back if Aldric is out.
