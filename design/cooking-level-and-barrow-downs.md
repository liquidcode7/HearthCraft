# HearthCraft: the cooking level, flat food and the Barrow-downs

27 December 2026. **Wes said to build part 1 on 27 December. It's built, in version 0.42. The rest isn't.**

**Out of date in parts 3 and 4 (28 December):** athelas meals, spare meals, poultices at the fire, falling twice, the three leaves and the wight's sleep. `barrow-draughts.md` replaces them, and wins wherever the two disagree. Wes is trying it in Barrow-downs Test.

**[Wes]** is his idea or something he agreed to. **[Rec]** is Claude's recommendation, for Wes to approve or change. The numbers here were tested on 27 December on the branch `barrow-lab`. The results are at the end.

## Why

- Bree-land feels like a grind with not much to do **[Wes]**. It has three fights, at levels 1, 3 and 7.
- Going to the Lone-lands and coming back for the Barrow-downs doesn't make sense **[Wes]**. They belong to Bree-land.
- Finding them should be exciting, because people will wonder whether they're in the game **[Wes]**.
- Percentage food gives no clear reason to want new food **[Wes]**.

**It has failed if** the barrows are one more thing to repeat, if one meal is always right, or if Bree-land gets longer.

**Not part of this:** ailments, cold and warmth (they wait for the Lone-lands), the Houses of Healing, and the special dishes on the wishlist.

## The rule behind all of it

> What you learn in Bree-land stays true everywhere. **[Wes]**

Later zones can add something new, and they can ask for different preparation. They never change how something already works. Every place with several fights in a row works the way the barrows do.

## Build order

Wes plays each part before the next one starts.

1. The cooking level and flat food
2. Stances
3. The Houses of Healing, which have their own design to write, then athelas meals and the wight as a single fight
4. The other barrows, the fire between them, and going deeper or going home

---

## Part 1: Cooking

### One cooking level

> Every dish you cook raises your cooking level. A higher level means better food.

- One level for all cooking. Dishes no longer have their own XP **[Wes]**.
- Nothing is locked behind a level. Each one improves the odds for every dish **[Rec]**.
- Levels 1 to 10 in Bree-land. Early ones are quick and later ones take longer **[Rec]**.
- Every dish has a level, and all of Bree-land's are level 1. That isn't in the data yet, because nothing needs it until the Lone-lands. The further the cook is past a dish's level, the better it comes out. Lone-lands dishes start higher, but the rule is the same from the first day **[Rec]**.
- Each level adds 6 to the number behind a Bree-land pot, so level 10 adds 60, the same as a mastered dish does now. Care still adds 20 and the kitchen 20. The odds table doesn't change **[Rec]**.
- Cooking gets faster with the level, down to the same 3 and 33 minutes **[Rec]**.
- A batch gives the same XP it does today **[Rec]**.
- Level 10 takes about 3,800 XP: 45 for the first level, and each one costs more. Finishing Bree-land then takes about 12 days at five short sittings a day, where today it's about 19 **[Rec]**.
- It stops at 10 until the Lone-lands exist. There it goes on past 10 **[Rec]**.

**Old saves:** the XP from every dish is added together to set the level. Someone who only ever cooked one dish may find that dish's odds a little worse, and their other dishes better.

### Flat food

> A Fine Boar with Apples gives +10 Might, whoever eats it.

Flat boosts are **[Wes]**. The numbers are **[Rec]**.

| | Crude | Common | Fine | Superb | Pristine |
|---|---|---|---|---|---|
| Bree-land | +6 | +8 | +10 | +13 | +16 |
| Lone-lands, for later | | +15 | +18 | +21 | +25 |

- The hidden zone cap goes away. Old food fades because the company's own stats grow.
- Nothing cooks Crude now. The number is there for old food in the pantry and for the simulator.
- Mutton for everyone still loses, so it doesn't need a smaller number: 26% against the Wolves and 33% against the Wolf-Master.
- Every fight is measured again, before and after, and Wes sees the table before any fight is retuned.

---

## Part 2: Stances

> Each person can fight their usual way, or one other way.

The idea is **[Wes]**. The details are **[Rec]**.

| | The other stance | What it costs |
|---|---|---|
| Aldric | Takes 30% less damage | Hits 40% softer |
| Borin | Hits 75% harder | Stops taking hits for Cael |
| Cael | Hits 30% harder, and the Wrath of Zirakzigil is twice as likely | Only heals someone below a tenth of their health |
| The Fighter, either one | Hits 20% harder | Has half the health |

- The player picks before a fight, and can change it at the fire between barrows. It never changes in the middle of a fight.
- The usual stance is exactly how they fight today.
- They unlock one at a time: Aldric at company level 2, Borin at 3, Cael at 4 and the Fighter at 5. All four are there for the first barrow.
- Aldric's stance doesn't raise his Might. Might is also his damage, so it would give back what the stance takes away.
- The color on a mission counts the stances they're in.
- Wes names them.

- **Aldric gets no stronger heals.** Wes wanted them, but free healing is so strong that half as much again took the Wolves from 75% to 98%. When he only healed himself, the Wolves dropped to 33%.
- Each stance has to be clearly better in some fights and clearly worse in others. If one is always right, it's cut or changed. The Fighter's was first 25% harder for 40% less health, and that beat the usual stance by 12 points against the Wolves and 6 against the Wolf-Master. The version above gains 6 and 0.

### Cael's mana

- Today he runs out in nearly every fight, so a way to get some back is worth having.
- **Mana stays with Vitality [Rec].** Wes asked about Will. Today Cael's two dishes are a real choice: the mutton is better against the Neekerbreekers, the mushrooms against the Wolf-Master, and they're even against the Wolves. When Will raised his mana by the same amount instead, the mushrooms won everywhere: 96 to 93, 93 to 56 and 97 to 72.
- The pipe-weed that brings some back is in part 4.

---

## Part 3: The dead, athelas and the wight

**Mostly replaced by `barrow-draughts.md`.** Only the part on relics still stands, apart from steel now doing half its damage.

### The rule

> Steel does little to the dead. Light and Westernesse hurt them in full.

"The dead" means wights and wraiths.

| | Damage to the dead |
|---|---|
| Plain steel | A third |
| Steel, after an athelas meal | Full |
| Light | Full |
| Westernesse | 1.2 times |

- Cael's damage and half of Aldric's is Light already, so the company can always do something.
- Athelas doesn't turn anything into Light **[Wes]**. The wording: "Athelas drives off the shadow, so their weapons bite on wights and wraiths." It does nothing against anything else.
- A relic and an athelas dish don't add together **[Rec]**.
- The simulator tries Westernesse at 1.2 and at 1.5 **[Wes suggested both, Rec starts at 1.2]**.

### Athelas meals

> An athelas meal lets them hurt the dead, but it doesn't make them stronger.

**[Wes, 27 December]**

- The player cooks one of the four dishes in the Kitchen, then treats it with athelas in the Houses of Healing. It loses its stat boost.
- It never heals anyone. Healing at the fire is what poultices are for.
- One finished meal and 1 athelas. It takes a minute or two at most, because the meal has already been cooked **[Rec]**.
- All four dishes do the same thing once they're treated. Small effects for each dish, a second herb and athelas steeped at the fire were cut to keep this simple. They're on the wishlist.
- The Houses open with the Wolf-Master's book, at about level 7. The first barrow can be won with ordinary food, so the barrows don't teach recipes any more. **The Houses have to be built before this part.**
- Poultices use athelas too, so the two compete for it. The best plan in the tests needs 8 for a trip: 2 meals and 3 poultices.
- In the Lone-lands, warmth is added to a meal the same way.

**Tested** at level 8, with the fire not healing anyone who fell. The best plan found for each:

| The Barrow-wight's health | Fine | Pristine |
|---|---|---|
| 87,000, with the smaller boost tested before | 15% | 80% |
| 87,000, no boost | 5% | 32% |
| 80,000, no boost | 8% | 52% |
| 70,000, no boost | 24% | 89% |
| 60,000, no boost | 37% | 96% |

The tables further down still use the smaller boost, and 87,000.

### Relics

- They're a chance, not a sure thing **[Wes]**.
- The wight gives one 1 time in 5. Each win over him without one adds another 1 in 5, so the fifth is certain. Then it starts again **[Rec]**. That averages about 2 or 3 wins each.
- They still come in order: blade, bow, runes. Never one that nobody can use.
- Whoever carries one hurts the dead at 1.2 times and still eats a full meal.
- **Weathertop:** the wraith follows the same rule, so it can be beaten without the blade. The blade makes it easier **[Rec]**. This replaces "without the blade, a win is close to impossible" and "beating the Barrow-wight always gives the blade the first time".

### The wight

- He no longer brings cold.
- **He puts one of the company to sleep [Rec].** It happens partway through, and it could be anyone. They can't fight, heal or dodge until they wake.
- If it's Aldric, his presence stops, but the others don't lose heart the way they do when he falls. Otherwise that one roll would decide the fight.
- How long the sleep lasts, and whether it comes twice, is set in the simulator.
- Level 8.

---

## Part 4: Going deeper

### Finding the Downs

- They come off the Missions map until they're found **[Rec]**. This undoes Wes's call from 26 December.
- West goes back on the map as a "?". It takes two trips. The first brings home food and thins the mist, and the second finds the Downs.
- After that they're on the Missions map. The first barrow needs level 5.

### The trip

> After each barrow, go deeper or go home.

The choice is **[Wes]**. The barrows themselves are **[Rec]**.

| | Level | Type | What's there |
|---|---|---|---|
| First barrow | 5 | Fend off | A lesser wight. Hurt it enough and it goes back to its stones |
| Second barrow | 7 | Hold | Fog, and hands in the dark. Last until the fog lifts |
| The last barrow | 8 | Defeat | The Barrow-wight |

Three kinds of fight in one trip is the puzzle. What's best in the first barrow isn't best in the second.

- Every trip starts at the first barrow, which can be beaten with ordinary food.
- Everyone eats before they set out. That meal lasts the whole trip, unless they get a new one at a fire.
- The enemies: the first wight has 70,000 health and hits for 29 about every 10 seconds. The fog wears everyone down and hits for 12 about every 6. The Barrow-wight has 77,000 health and hits for 21.5 about every 18, growing 10% a minute. He puts someone to sleep 60 seconds in and every 2 minutes after, for 30 seconds. These are the engine's seconds, and the player watches at three times the speed.
- **Losing ends the trip.** Everyone rests 30 minutes, and they keep everything from the barrows they already won.
- **Going home** means the usual 10 minutes for anyone wounded.
- Each barrow won gives XP and gold the way a fight does now.
- The first two barrows have a 1 in 10 chance of a relic. They don't change the wight's odds.

### Very hard, but not painful

Wes wants it to be really difficult and take a decent amount of preparation, without being frustrating. What keeps it fair **[Rec]**:
- Everything that decides it is in the player's hands before they leave. They know how good each dish is when they pack it.
- They keep what they won in earlier barrows, even if they lose a later one.
- What they packed and didn't use comes home, even after a loss.
- The color shows the danger before every barrow, and going home is always allowed.
- After a loss, the report says what went wrong: steel that didn't bite, Cael out of mana, or who fell twice.

### The fire between barrows

**Replaced by `barrow-draughts.md`.**

> They rest at the fire and get some of their strength back. What you packed does the rest.

The fire is **[Wes]**. How it works is **[Rec]**.

**The fire always gives them this:**
- Anyone who's down gets up, **unless they fell twice or more in that barrow [Wes]**. They're out for the rest of the trip unless they get a poultice. [Rec] The count starts again in each barrow.
- Everyone who didn't fall gets back a third of the health they've lost.
- **The fire can't heal anyone who fell. Only a poultice can [Wes, 27 December].** They still get up and can go on, badly hurt.
- Cael gets back half the mana he's used. His three rescues come back, because he has three in every fight.

**The pack does the rest.** Before they set out, the player packs up to 3 poultices for the whole trip. Each one heals one person completely, and gets them up however many times they fell.

So the choice is who to mend, and whether to save one for the wight. They can also change stances. Whatever isn't used comes home.

**Spare meals.** At the fire, the player can give anyone a new meal. It replaces the one they had **[Wes, 27 December]**. The pack holds up to 3 of each meal **[Wes]**, and what they eat before setting out comes from it too **[Rec]**. A meal is used up when someone eats it, and the rest come home. Nobody ever has two meals at once, so athelas always costs that person their strength.

**One plan with each leaf,** smoked at both fires. Level 8, 1,000 trips each, the wight at 77,000:

| Leaf | Fine | Superb | Pristine |
|---|---|---|---|
| None | 7% | 22% | 45% |
| Mana | 22% | 55% | 83% |
| Healing | 26% | 63% | 90% |
| Inspiration | 23% | 49% | 72% |

Better plans do a little more. Mana at the first fire and inspiration at the second cleared 78% with Superb.

**The fire is one step at a time:** mend, smoke, eat, then how they fight. The next barrow and its color stay in view.

The next table is from before the pipe, with the wight at 70,000. Tested at level 8, best plan found, 3,000 trips each:

| Spare meals packed | Fine | Superb | Pristine |
|---|---|---|---|
| None | 23% | 60% | 88% |
| Up to 2 | 26% | 66% | 88% |
| Up to 4 | 28% | 70% | 88% |

The best use is mutton for Borin in the first two barrows, then athelas meals for him and the Fighter before the wight.

- Poultices come from the Wolf-Master's book, at level 7. Before that there's nothing to pack. That gives the book a real use, and it arrives just before the wight.
- **A poultice should work the same way at home,** and end that person's rest at once. Today it takes 2 hours, the same as resting without one. This is part of the Houses of Healing, so it's settled there, before part 4 is built.
- **A pipe at the fire [Wes].** Anything that helps Cael's mana is only smoked there, never before an ordinary fight. One pipe at each fire, and it lasts for the next barrow. There are three leaves, so there's a reason not to pick mana every time **[Wes]**. The numbers are **[Rec]**, and Wes picks the names:
  - **Mana:** Cael gets back half the mana he's still missing, on top of what the fire gives.
  - **Healing:** all healing is 20% stronger, for the same mana.
  - **Inspiration:** inspirations are twice as likely, for everyone.
  - Giving back all his mana cleared 97% with Superb food, against 56% without a pipe. Healing 30% stronger cleared 96%. Both are too much.
  - Where the leaves are found, and whether they age, isn't designed.
- Ale keeps its usual rules and doesn't take up the pack. A round after a win gives more XP. It still never heals. How Southlinch fits with the pipe at the fire isn't settled.
- The fire shows how everyone is, and the color for the next barrow. It never says what would help.
- It waits as long as it takes, even with the app closed. The company is away until the player chooses.

---

## What the tests showed

Every number is from fights the search for good plans never saw, 1,000 to 2,000 each.

### Clearing all three barrows, level 8

| Food | Best plan found | Wes's target |
|---|---|---|
| Pristine | 90% | nearly always |
| Superb | 53% | |
| Fine | 15% | a low chance |
| Common | 6% | |
| No food | 0% | |

The melee Fighter does about the same: 88% with Pristine, 47% with Superb and 10% with Fine.

**What each part of the preparation is worth.** This is one Pristine plan that wins 89%, with one thing taken away:

| Without | Clears |
|---|---|
| One poultice of the three | 77% |
| The new pipe-weed | 72% |
| Two of the poultices | 58% |
| Any stances | 56% |
| Any poultices | 35% |
| Poultices and pipe-weed | 17% |
| Athelas dishes | 3% |

- Athelas dishes for everyone get 66%, so they aren't always the answer.
- With Pristine food: 45% at level 5, 63% at 6, 80% at 7, 95% at 9, 97% at 10.
- One wrong dish usually hurts a lot. Borin or Aldric in a different athelas dish gives 45 to 87%. The Fighter in one gives about 51%, and Cael in anything but mutton gives 27 to 37%, or 71% with the athelas mutton.
- With Superb food (51%), at 1.2 times: the bow makes it 89%, the blade 76 to 79%, the runes 68% and all three 95%. At 1.5 all three make it 99%, so 1.2 is the better pick.
- If the wight always picked Aldric it would be 78%. For anyone else it's 87 to 95%.
- The first barrow alone, at level 5 with ordinary Fine dishes, was 76% with the usual stances.
- The three barrows take about 2.5, 4 and 5 minutes to watch.

### The three fights we have, with flat food and stances

| | Hits change to | Best plan with Fine | Ignoring stances | Meal plans that win 70% or more, today and then |
|---|---|---|---|---|
| Neekerbreekers | 1.07 times | 96% | 97% | 72, then 44 |
| Wolves | 1.03 times | 81% | 76% | 2, then 6 |
| Wolf-Master | 0.99 times | 79% | 79% | 3, then 4 |

- Quality matters more than it does today. Against the Wolf-Master, from Crude to Pristine: 58/77/89/95/98 becomes 31/55/79/96/99.
- No stance helps against the Wolf-Master, and Borin's drops him to 9%. The usual way is right there. Stances matter most in the barrows.

### How long Bree-land takes

Medians from a copy of `tools/economy.py`, for a player with decent plans but not the best. Days from the first look:

| | Wolf-Master | Wight | All 3 relics | Finished |
|---|---|---|---|---|
| 3 sittings a day | 11 | 16 | 20 | 20 |
| 5 sittings a day | 7 | 9 | 12 | 12 |
| 10 sittings a day | 3 | 5 | 6 | 6 |

It takes about 10 trips, 7 of them won, to find all three relics. This counts the athelas for the poultices, but not the time to make them.

### What still bothers me

- **Falling twice hardly ever happens,** so that rule alone did nothing. The fire not healing anyone who fell is what makes a fall matter. The tables above are from before that rule. With it, one plan clears 86% with Pristine food, 44% with Superb and 12% with Fine, where it was 90, 48 and 13%. With no poultices, Pristine drops from 37% to 28%.
- **No stance helps against the Wolf-Master.** That's how his fight is built. A softer opening charge took the Fighter's and Aldric's stances together to 87%, where the usual ones win 80%. Lighter, faster hits as well took Cael's to 97%, which is too much. Part 2 retunes him so a good stance is worth about 10 points **[Rec]**.
- **Cael always wants mutton in the barrows.** Mushrooms drop the trip from 89% to 36%. In the other fights he still has a choice.
- **The new pipe-weed beats Southlinch every time.** Even the freshest leaf adds 1 to 3 points in an ordinary fight, and the aged one up to 9. Southlinch adds less than half a point.
- **Level 10 makes the barrows easy with Pristine food.** That's probably fair by then.
- **The first barrow is no danger by level 8.** It's won every time, and only costs some health and mana.

### Not tested

- Anything on a phone. None of this has screens yet.
- Whether the fights feel good to watch.
- Better plans may exist. The search changes one thing at a time, so it can miss some.

## Choices we looked at

| Question | Picked | Passed over |
|---|---|---|
| The Downs | Go deeper or go home **[Wes]** | A place with no fight, which is over in a minute. One secret boss, which is one more fight to repeat |
| Hurting the dead | Treating the four dishes with athelas in the Houses **[Wes, 27 December]** | Four new athelas recipes, which was the plan before. One extra herb of the player's choice, which is more to learn |
| Getting better at cooking | One level **[Wes]** | XP for each dish, which would start from zero with every new recipe |
| Food | Flat **[Wes]** | A percentage with a hidden cap |

## Left to the builder

- Saving the trip between barrows, so closing the app can't roll anything again or pay twice.
- Each barrow is settled when they go in, the same way a fight is now.
- `LostTimers` has to cover a barrow that's under way.
- Taking packed things out of the pantry once, and bringing back what wasn't used.
- Moving old saves over without losing anything.
- Leaving room in the food data for the special dishes on the wishlist.
- The code for cold and warmth stays, hidden, for the Lone-lands.

## What changes in the other docs once this is approved

- `master-design.md`: section 4 (the wight), section 6 (flat food), section 7 (the cooking level replaces practice for each dish) and section 9 (damage to the dead, relics).
- `what-to-build-next.md`: the secret of the barrow leaves step 4, and so does the page about the old kings' blades. The wraith no longer needs the blade. Step 4 adds warmth to any dish with pepper, and athelas now works the same way.
