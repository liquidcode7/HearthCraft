# HearthCraft: small skill trees

28 December 2026. **Being tried in HearthCraft Full only** (branch `full-game`). All four have a tree now. Wes liked the Fighter's and asked for the rest.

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

## Borin

| | First | Left | Right |
|---|---|---|---|
| **Red** | **Harder hits.** Hits 15% harder. | 1. **Lucky.** Lucky blows come 60% more often. 2. **Twice lucky.** A lucky blow is always followed by another. | 1. **Fresh.** Hits 25% harder while he's above half his health. 2. **Payback.** After a blow lands on him, his next one is twice as hard. |
| **Green** | **Hardy.** Has 6% more health. | 1. **Guards all.** Twice a fight, he takes a blow for a friend who'd fall, if he can stand it. Cael still has his own shields. 2. **Tireless.** He can do that two more times, and has two more shields for Cael. | 1. **Braced.** Blows hurt him 12% less. 2. **Unmoved.** Gets back 30% of his health each time he takes a blow for someone. |
| **Yellow** | **Rally.** When a blow lands on him, everyone hits 5% harder for four seconds. | 1. **Shelter.** While he stands, the others take 5% less damage. 2. **Inspired.** Their inspiration is twice as likely to come. | 1. **Wary enemy.** While he stands, the enemy's blows land 5% softer. 2. **Blunted.** After a blow lands on him, the enemy's next one lands 18% softer. |

## Cael

| | First | Left | Right |
|---|---|---|---|
| **Red** | **Harder hits.** Hits 5% harder. | 1. **Lucky.** Lucky blows come 60% more often. 2. **Twice lucky.** A lucky blow is always followed by another. | 1. **Bright.** Hits 12% harder while more than half his mana is left. 2. **Both hands.** Healing never costs him a blow. |
| **Green** | **Better heals.** His heals are 5% stronger, for the same mana. | 1. **Deep well.** Has 7% more mana. 2. **Just in time.** His heals are twice as strong on anyone nearly down. | 1. **Shielded.** Whoever he heals takes 10% less from the next blow. 2. **Safe.** Nothing can hurt whoever he gets up, for ten seconds. |
| **Yellow** | **Heartened.** Whoever he heals hits 10% harder for four seconds. | 1. **Lasting.** That lasts three times as long. 2. **Inspired.** Their inspiration is twice as likely to come. | 1. **Dazzled.** When he heals, the enemy's blows land 12% softer for four seconds. 2. **Laid bare.** When he heals, the enemy takes 8% more damage for four seconds. |

## Aldric

| | First | Left | Right |
|---|---|---|---|
| **Red** | **Harder hits.** Hits 5% harder. | 1. **Lucky.** Lucky blows come 60% more often. 2. **Twice lucky.** A lucky blow is always followed by another. | 1. **Grim.** Hits 12% harder once anyone has fallen. 2. **In step.** His next blow after a heal is 30% harder. |
| **Green** | **Better heals.** His heals are 10% stronger. | 1. **Steps up.** His heals are 25% stronger once Cael is out of mana. 2. **Two at once.** He heals a second person too, 12% as much. | 1. **Shielded.** Whoever he heals takes 10% less from the next blow. 2. **Steady.** While he stands, everyone takes 6% less of the damage that wears them down. |
| **Yellow** | **Lifted.** While he stands, the others hit 2% harder. | 1. **Avenged.** When someone falls, the rest hit 12% harder for ten seconds. 2. **Inspiring.** While he stands, everyone's inspiration is 50% likelier to come. | 1. **Hesitant.** While he stands, the enemy waits 4% longer between blows. 2. **Cowed.** While he stands, the enemy's blows land 6% softer. |

Where these differ from Wes's page **[Rec]**:

- Borin's yellow starts when a blow lands on him, not when he steps in front of one. He steps in three times a fight at most, so it would hardly ever have happened.
- Guarding the others has its own two blocks and never uses up Cael's shields. Borin won't do it if it would bring him down. The first version did both, and lost far more fights than having no skill at all.
- Aldric's second heal is 12% as strong as the first. At full strength it took the barrow from 32% to 100%.

What three points in one side add, for one person, with the others at none. Without skills the wins are 72, 70, 69 and 32%. 800 fights or 400 trips each, so a few points either way is luck.

| | Neekerbreekers | Wolves | Wolf-Master | Barrow, Superb |
|---|---|---|---|---|
| Borin, red | 0 / 0 | +8 / +20 | +3 / +6 | 0 / 0 |
| Borin, green | +8 / +23 | +9 / +20 | +16 / +10 | 0 / +4 |
| Borin, yellow | +18 / +23 | +20 / +27 | +9 / +19 | +5 / +12 |
| Cael, red | +3 / 0 | +10 / +9 | +5 / +5 | +2 / +2 |
| Cael, green | +18 / +20 | +17 / +25 | +11 / +11 | +3 / +2 |
| Cael, yellow | +1 / +11 | +15 / +24 | +8 / +5 | +7 / 0 |
| Aldric, red | +2 / 0 | +11 / +18 | +6 / +13 | +4 / +5 |
| Aldric, green | +23 / +23 | +22 / +23 | +12 / +17 | +21 / +17 |
| Aldric, yellow | +5 / +24 | +15 / +28 | +8 / +17 | +18 / +14 |

Each pair is left, then right.

## One color or several

A color only holds three points, so nobody can put all five in one. Random companies did about as well with 3 and 2 as with 3, 1 and 1 or 2, 2 and 1: 88, 83 and 90% in the barrow with Fine food. So both are fair choices, and the rule stays as it is **[Rec]**.

## Real blows

Lucky blows, bleeding and openings need blows, so everyone strikes real ones now **[Rec]**. Before, everyone did a little damage every second.

- The Fighter strikes every 4 seconds of the fight, the others every 6. The player sees that three times as fast. Cael only strikes when he isn't healing.
- A blow is worth the seconds since the last one, so nobody does more or less damage than before.
- Luck waits for the next blow. A lucky blow is twice as hard for the Fighter and a bit less for the others. A lucky heal is still five times as strong.
- With no skills, the fights are won as often as they were without stances.

## Stances are gone

Skills do their job. The "Openings" stance lives on in the Fighter's yellow. The pipe-weed Hornblower's Best was about stances, so now it makes someone's first three blows lucky ones.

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

- **The fights are too easy now that all four have skills.** With random skills and Fine food, the Wolf-Master is won 98% of the time and the barrow 88%. Both need new numbers.
- Remembering the last skills used for each fight. It was an idea on Wes's page, and it isn't built.
