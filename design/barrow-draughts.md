# HearthCraft: draughts for the barrows

27 December 2026. **A proposal. Wes asked for it to be written up and tested. Nothing here is built or decided unless it's marked [Wes].**

If Wes says yes, it replaces these parts of `cooking-level-and-barrow-downs.md`: athelas meals, spare meals at the fire, and the wight's sleep. It also brings back draughts, which Wes cut on 25 December.

## Why

- Meals had too many jobs, and the mechanics felt half wired together **[Wes]**.
- A meal picked before a fight feels different from one picked during the trip **[Wes]**.
- The wight should bring cold **[Wes]**. The sleep was Claude's idea. It's random and the player can't prepare for it.

## One job each [Rec]

| Thing | Its one job | When |
|---|---|---|
| Meal | Makes them stronger | Once, before they set out |
| Draught | Deals with what's in there | One each, before every barrow |
| Poultice | Heals one person completely | At the fire |
| Pipe | One boost for the next barrow | At the fire |

## The rules [Rec]

- **Athelas draught:** their steel hurts the dead in full. Without it, steel does a third of its damage.
- **Warmth draught:** the cold can't slow them. Without it, they hit and heal 45% less in the cold.
- Each person drinks one before a barrow, and it lasts for that barrow. Never both.
- **The pack holds 3 of each draught and 3 poultices, for the whole trip.** What isn't used comes home.
- A draught works or it doesn't. It has no quality.
- They're made in the Houses of Healing, along with poultices. Athelas for one, Heartflame pepper for the other. Where the pepper is found before the Lone-lands isn't settled.
- A relic hurts the dead at 1.2 times without athelas, so whoever carries one is free to drink warmth.
- Stances and the three leaves stay as they are.
- The Lone-lands would use the same warmth draught, in place of warm dishes. Cold there was going to grow through the fight. It should work the same way in both places.

## The barrows

1. **A lesser wight.** It gives up at 40% health. Not cold.
2. **Hands in the dark [Wes].** The fog follows them in, the light goes, and hands come out of the dark. Nothing to kill, only last. Cold. It hits 15% softer than in the test app.
3. **The Barrow-wight.** He has to be killed, and he hits harder the longer it takes. Cold. 86,000 health. No sleep.

## The look

- **An opening screen** with a misty tomb and a few lines **[Wes]**. A short intro before each barrow **[Wes]**, in full the first time and a tap to reread after that **[Rec]**.
- **A small picture of the enemy** by its health bar **[Wes]**.
- **What's wrong with someone, by their health bar,** for both sides **[Wes]**. A small icon with a word, and only for things that are really happening **[Rec]**.
- Try one tomb and one wight from PixelLab on the real screens first **[Rec]**. Check its terms against the game's license.

## What the tests showed

Trips through all three barrows at level 8, 2,000 each, in the simulator only.

| | Fine | Superb | Pristine |
|---|---|---|---|
| Best plan found | 26% | 66% | 93% |
| A first try with good meals | 7% | 21% | 40% |
| A first try with the obvious meals | 1% | 5% | 10% |

Both first tries use the usual stances, save all but one draught for the wight, and smoke mana twice. The obvious meals are mutton for Borin, trout for Mira, mushrooms for Cael and boar for Aldric. The good ones swap Cael to mutton and Aldric to mushrooms.

**The rest was measured with the wight at 82,000,** where the best plan clears 41, 80 and 98%:

| Change | Fine | Superb | Pristine |
|---|---|---|---|
| Mana leaf at both fires | 29% | 67% | 89% |
| Inspiration leaf at both fires | 37% | 72% | 93% |
| No pipe | 16% | 43% | 75% |
| No poultices | 10% | 33% | 71% |
| Usual stances | 20% | 39% | 68% |
| Level 5 | 11% | 35% | 70% |
| Level 10 | 73% | 96% | 99% |
| Melee Fighter | 37% | 77% | 96% |
| The Barrow bow, with Mira free to drink warmth | 80% | 97% | 100% |
| The sleep put back | 18% | 46% | 75% |

**What each person drinks before the wight** (Superb):

| | Nothing | Athelas | Warmth |
|---|---|---|---|
| Borin | 70% | 80% | 72% |
| Mira | 25% | 80% | 42% |
| Cael | 17% | 17% | 80% |
| Aldric | 20% | 28% | 80% |

- **Who drinks what isn't a hard choice.** Athelas for the fighters and warmth for Cael and Aldric is right nearly every time. Claude had said the Fighter would be the hard one, and that was wrong.
- **The limit is what makes a choice.** With no limit, everyone drinks the right one every time. With 3 of each, spending one early costs the wight fight, and the ways of spending them differ by a few points or by 40.
- **The second barrow was the wall.** With its old hits, a first try with the obvious meals got through it 7% of the time, and one with good meals 45%. At 15% softer that's about 25% and 90%, and the best plan hardly changed.
- **Going without draughts never worked,** even with Pristine food.
- Cold that hurts people, instead of slowing them, gave the same drinks and nothing new, so it was dropped.

## Not tested

- Any of this in the app, or with a player who doesn't know the rules.
- Better plans may exist. Fresh searches kept finding slightly better ones, so the wight may need another small change.
- Cold that grows through a fight.
