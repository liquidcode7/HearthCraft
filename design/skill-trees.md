# HearthCraft: small skill trees

28 December 2026. **Being tried in HearthCraft Full only** (branch `full-game`). Only the Fighter has a tree so far. Wes plays that before the other three are made.

**[Wes]** is Wes's idea or decision. **[Rec]** is Claude's. Every number is **[Rec]**, from the simulator. The numbers live in `skills.json`.

## The rule

> Everyone gets a few points to spend on being good at something. Change them before any fight.

- Three colors: **red** is damage, **green** is healing and shielding, **yellow** helps friends and weakens the enemy **[Wes]**.
- Each color has a first skill, then two more on the left or on the right. Taking one side closes the other until you swap **[Wes]**.
- Five skills in a color, fifteen for each person, and no more than that for now **[Wes]**.
- Every skill is a gain with no drawback. The cost is what you didn't pick **[Wes]**.
- The sides mean the same for everyone **[Wes]**:

| | Left | Right |
|---|---|---|
| **Red** | Lucky hits | Steady damage |
| **Green** | Healing and saving | Taking less damage |
| **Yellow** | Lifts friends | Weakens the enemy |

- A point at levels 2, 4, 6, 7 and 8 **[Rec]**. That's five by the barrow: one full side, and two points for something else.
- Swapping is free at home **[Wes]**. At a campfire it costs something **[Wes]**: whoever gives up a skill gets no rest at that fire **[Rec]**. Spending a new point there is free.
- Everyone keeps their inspiration at today's chance. Only yellow makes it likelier **[Wes]**.
- If two people weaken the enemy the same way, only the stronger one counts **[Rec]**.
- Nothing in the game says which skills are best for a fight.

## The Fighter

| | First | Left | Right |
|---|---|---|---|
| **Red** | Hits 5% harder | 1. Lucky blows come 60% more often. 2. A lucky blow is always followed by another | 1. Every blow leaves the enemy bleeding for 8% more damage. 2. The longer they stay on their feet, the worse it bleeds, up to 15% more |
| **Green** | Takes 5% less damage | 1. The first time they fall, they get up on their own with 25% of their health. 2. With 70% instead | 1. Dodges 9% more blows. 2. After a dodge, their next blow lands twice as hard |
| **Yellow** | A lucky blow leaves an opening: the next friend to strike hits 60% harder | 1. The opening is for everyone's next blow. 2. Their inspiration is twice as likely | 1. The enemy's blows grow 12% more slowly while they stand. 2. The enemy takes 4% more damage from everyone while they stand |

- The dead don't bleed.
- Getting up on their own comes before Cael's rescues, so it saves him one.
- It works even if everyone else is down, so the fight isn't lost until they fall again.
- Two of these aren't what Wes's page said. "The enemy strikes less often" was the best skill in every fight, so dodging now sets up a blow. "Lucky hits land harder" is now a second lucky blow, because it's easier to see.
- The names are Claude's, for Wes to change.

## Real blows

Lucky blows, bleeding and openings need blows, so everyone strikes real ones now **[Rec]**. Before, everyone did a little damage every second.

- The Fighter strikes every 4 seconds of the fight, the others every 6. The player sees that three times as fast. Cael only strikes when he isn't healing.
- A blow is worth the seconds since the last one, so nobody does more or less damage than before.
- Luck waits for the next blow. A lucky blow is twice as hard for the Fighter and a bit less for the others. A lucky heal is still five times as strong.
- With no skills, the fights are won as often as they were without stances.

## Stances are gone

Skills do their job. The "Openings" stance lives on in the Fighter's yellow. The pipe-weed Hornblower's Best was about stances, so now it makes someone's first blow a lucky one **[Rec]**.

## What the simulator showed

Points of win chance the Fighter's skills add, with three points and a good plan of Fine food (Common for the Neekerbreekers, Superb for the barrow). Without skills the wins are 71, 71, 68 and 30%. 1,000 fights or 500 trips each, so a few points either way is luck.

| All three points in | Neekerbreekers | Wolves | Wolf-Master | Barrow |
|---|---|---|---|---|
| Red left, luck | 0 | +14 | +7 | +1 |
| Red right, bleeding | 0 | **+24** | +15 | 0 |
| Green left, getting up | **+22** | +18 | **+18** | +4 |
| Green right, dodging | +12 | +14 | +7 | +5 |
| Yellow left, lifting friends | +3 | +8 | +5 | **+14** |
| Yellow right, weakening | 0 | +12 | +16 | +7 (+31 with Pristine) |

The Neekerbreekers can't be beaten, only lasted out, so red does nothing there. They're a level 1 fight, before there are any points.

The whole barrow at level 8, best skills found, with Fine, Superb and Pristine food:

| | Fine | Superb | Pristine |
|---|---|---|---|
| With stances, before | 38% | 79% | 95% |
| No skills | 13% | 30% | 46% |
| The Fighter's five points | 24% | 47% | 84% |
| The same, changing meals at the campfires | 30% | 69% | 95% |

## Not settled

- The trees for Borin, Cael and Aldric.
- Whether the barrow and the Wolf-Master need new numbers once all four have one. Four trees will make everything easier.
- Remembering the last skills used for each fight. It was an idea on Wes's page, and it's left out until all four have trees.
