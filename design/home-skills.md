# Skills for the cook, the gatherer and the gardener

30 December 2026. **Approved by Wes the same day, to try as written and change later. In the game since HearthCraft Full 38.** The skills, words and amounts are in `home_skills.json`. **[Wes]** is what Wes asked for or decided. Everything else is Claude's suggestion, names and numbers included, and Wes can change any of it.

## Why

Wes wants something every time the cook levels up **[Wes]**, small buffs **[Wes]**, and trees for cooking, gathering and gardening **[Wes]**.

In one sentence: **every level gives you a point, and every skill takes up to two.**

## What the simulator says about pace

Two things from `tools/economy.py` shaped this. They're for someone who looks in five times a day.

- **Faster timers don't finish Bree-land any sooner.** It takes 11.6 days with today's speed-ups and 11.6 without, because the pot is done by the next look either way. So most of these skills do more each visit, and only a few cut minutes. Someone who plays for two hours straight does feel the minutes.
- **Nothing runs short.** By the end of Bree-land there are about 80 spare of each meat, fish, mushroom and apple, and about 195 of each herb and vegetable. So no skill just gives more ingredients.

## The rules

- A point at every level from 2 to 20, for each of the three. That's 9 by the end of Bree-land and 19 at level 20.
- Each tree has three branches of four skills. A skill takes one point or two, and the second makes it better.
- Each skill needs a point in the one before it.
- Filling a whole tree takes 24 points, so there's always something you gave up.
- You can take a tree's points back once a day, for free. If it were any time, the best way to play would be swapping before every pot, and that's a chore.
- **None of them make anyone stronger in a fight,** and none change how well a dish turns out. The cooking level does that already.
- Every skill is a gain with no drawback.

### How the loose ends were settled

Claude's calls while building. Any of them can change.

- The first pot on a fire and the first crop in a bed have nothing to follow, so A change of pot and the 5 extra XP don't count for them.
- Long strides lowers the starting time of every place, so a place you know never gets slower than a new one.
- Most places only have two possible surprises. With two points in Knows what grows, you can pick the same one twice.
- Not empty-handed needs all three parts of the day used.
- What a guest leaves is something that turns up in that land. It needs the spice shelf.
- Table talk stops teaching when the cooking level is at its top.
- Good soil doesn't speed up rosehips and mustard. A thick hedge does that.
- What the orchard, the cellar and the hives give counts as fresh picked too.
- The basket needs an open inn, so there's none at the camp.
- Leaf the hobbit picks from your own beds gets Packed tight, but no second jar and no gardening XP.

## Cooking

| Branch | Skill | One point | Two points |
|---|---|---|---|
| **Fire** | Banked coals | Careful pots cook 5% faster | 10% |
| | A change of pot | A fire cooking something different from last time is 5% faster | 10% |
| | A busy hearth | Careful pots are 5% faster while another fire is going | 10% |
| | **The big pot** | You can cook a double batch: twice the ingredients and extras, twice the meals, twice as long | One and a half times as long |
| **Table** | One for the road | 1 careful pot in 10 makes an extra meal | 1 in 5 |
| | Good company | The hungry guest pays 4 times the usual gold, not 3 | 5 times |
| | Table talk | Feeding the hungry guest teaches 5 cooking XP | 10 |
| | **Something for the cook** | 1 time in 4, the hungry guest leaves something for the spice shelf | 1 in 2 |
| **Spice** | A light hand | 1 time in 10, an extra isn't used up | 1 in 5 |
| | Learning by taste | A careful pot with an extra in it teaches 3 more XP | 6 |
| | Slow smoke | A batch in the smokehouse or the shed makes 4, not 3 | 5 |
| | **At the plate** | Put one extra on a plain meal that's already cooked | Each extra does two meals |

- All of Fire together takes a level 20 careful pot from 20 minutes to 14.
- The big pot teaches the same as one pot.
- At the plate gives back a little of what went away when extras moved into the pot: picking for one person. It does what a single extra does, never a pair.

## Gathering

| Branch | Skill | One point | Two points |
|---|---|---|---|
| **Paths** | Knows the way | A place gets a minute quicker every 4 trips, not 5 | Every 3 |
| | Long strides | Somewhere new takes 9 minutes, not 10 | 8 |
| | Short cuts | The quickest a stop can get is 5 minutes, not 6 | 4 |
| | **The long Road** | The Road between lands takes 2½ hours, not 3 | 2 hours |
| **Finds** | Sharp eyes | Extras turn up 29 times in 100, not 25 | 33 |
| | A handful | 15 times in 100, you find two | 30 |
| | Odd corners | Places with no extra of their own have one 5 times in 100 | 10 |
| | **Not empty-handed** | If a whole day finds no extra, 1 time in 4 there's one after all | 1 in 2 |
| **Lore** | Green eye | Clippings are likelier by 4 in 100 | 8 |
| | A nose for yeast | Wild yeast turns up half again as often | Twice |
| | Dropped on the road | 1 stop in 10 turns up 5 gold | 1 in 5 |
| | **Knows what grows** | Pick one of the two surprises yourself | Both |

- The first two in Lore stop mattering once you've found everything. That's when you take the points back.
- Nothing raises the chance of a beautiful place. Wes set that at 3% on purpose, and it helps in fights.

## Gardening

This one is new: gardening doesn't have a level yet.

- **A harvest gives 10 XP,** and 5 more when it's not what that bed grew last. Pipe-weed gives 40, because it takes 4 hours.
- It uses the gathering level's costs. That puts most players near level 10 by the end of Bree-land, from about 140 harvests.
- Gathering XP stays the same.

| Branch | Skill | One point | Two points |
|---|---|---|---|
| **Beds** | Good soil | Beds, orchard, cellar and hives are 10% faster | 20% |
| | Fresh picked | A careful pot with something you harvested that day teaches 3 more XP | 6 |
| | A basket for the inn | Once a day, trade 10 spare of something you grew for 5 gold | Twice a day |
| | **Comes again** | 1 time in 4, a picked bed starts growing the same thing again | 1 in 2 |
| **Leaf** | Quick leaf | A leaf bed takes 3 and a half hours, not 4 | 3 |
| | Packed tight | A jar you grow holds 9 pipes, not 8 | 10 |
| | A longer shelf | Room for 10 jars, not 8 | 12 |
| | **A second jar** | 1 time in 2, a leaf bed fills two jars | Every time |
| **Hedgerow** | Rosehip hedge | A bed can grow rosehips: 1 in 8 hours | 2 |
| | Mustard row | A bed can grow mustard: 1 in 8 hours | 2 |
| | Dark comb | 1 time in 10, the hives give a dark honey too | 1 in 5 |
| | **A thick hedge** | Rosehips and mustard take 6 hours | 4 |

- A bed growing rosehips or mustard isn't growing anything else, so it's a real choice.
- All of Leaf together gives 20 pipes every 3 hours from one bed, where without it it's 8 every 4.

## Pipe-weed

**It stays as it is [Wes, 30 December 2026].** First the hobbit walks to Bree for you. Later they help you mend the ground, and you grow leaf at the inn. The waystone still opens with it.

- The Leaf skills work on the beds in Bree and the one at the inn.
- Bree has two beds and the inn has one, so a trip home still gets you more.
- Jars the hobbit buys hold 8, whatever your skills. Jars picked from your own beds are yours, so the skills count.

## On the screen

- The Kitchen, Gather and Garden pages each get a Skills button beside the level, with a dot when there's a point to spend.
- It opens a full page. Each branch is a tree like the ones the company has, with its own color and a picture for every skill **[Wes, 30 December 2026]**. A circle's ring has a half for each point, and light climbs the trunk as points go in.
- **You can't see what's coming [Wes, 30 December 2026].** The first skill in each tree is clear, and a point in one makes the next one clear. The rest are faint, fainter the further off they are, with no name. Taking points back doesn't hide what you've found.
- Tapping a skill says what one point does and what two do.

## Old saves

- Cooking and gathering give every point for the levels already earned, all at once.
- Gardening starts at level 1, because the game never counted harvests.

## Other ways it could work

1. **Points at every level, two in a skill.** This one. Something at every level, and few enough skills to read.
2. **The company's trees again:** six skills to a color, with a left side and a right side. Bigger choices, but only 8 points in 18 levels, so most levels would give nothing.
3. **No choices: each level gives a set reward.** Simplest, but there's nothing to decide.

## Worth watching

- **The big pot is the strongest thing here.** Fires are what limit a player who looks in now and then, so doubling a pot could have shortened the game a lot. **Tested, and it doesn't:** Bree-land takes 11.6 days at five looks a day without it and 11.4 with it, because levels and fights set the pace, not meals. Playing two hours every evening it's 11 days without and 14 with, since a double pot teaches the same as one. What it does change is gold: about 1,900 left at the end of Bree-land, not 700. It went in as written.
- **More extras means more fights won with a pair.** Several skills bring extras in or save them. The fights are already balanced for everyone eating the best pair, so this makes that easier to keep up, not stronger. Worked out by hand for five looks a day, leaving out smoked meat, which is already plentiful:

  | Skills | Extras a day |
  |---|---|
  | None | About 3 |
  | All of Finds | About 7 |
  | Finds and Something for the cook | About 9 |
  | Those, plus all of Hedgerow and two beds growing nothing else | About 22 |

  Ten careful pots with two extras each use 20. So the hedge is the one to watch: it can end the shortage by itself, for two beds and 8 points.
- **36 small skills is a lot of rules.** If it feels that way on paper, each branch can lose one.

## Left out on purpose

- Better food, more ingredients, and anything that changes a fight.
- A third extra in a pot, and hints about pairs nobody has tried.
- Healing and draughts, which are on hold until Wes brings them back.
