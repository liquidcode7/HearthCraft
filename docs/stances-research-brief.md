# HearthCraft: help me design three stances for four people

*You can paste this whole page into a new chat. Everything needed is here.*

## What I'd like from you

Think hard about this one design problem: **how should each of my four characters fight in each of three stances?** Challenge my ideas if they're weak. If you think three stances is the wrong shape, say so and show me something better.

## The game

HearthCraft is an offline Android game set in Middle-earth, made by one hobbyist. You're the hobbit who cooks for a small company of fighters. You never fight. Fights play out on their own, and what you prepared decides whether the company comes home.

Before a fight, the player gives each person a meal, sometimes a drink, a pipe-weed (a very small bonus) and a stance. **The stance is picked before the fight and can't change during it.**

What matters most to me:
- Reading the fight and preparing well should beat grinding. A fight shouldn't have one answer that's always right.
- Characters are people, not four sets of stats.
- A rule has to fit in one short sentence.
- It has to feel like The Lord of the Rings.
- The game never tells you what a fight needs. You lose, read the report, and work it out.

## How a fight works

- The enemy is one health bar, or in some fights a timer to outlast.
- It hurts the company in two ways: slow damage to everyone, all the time, and bigger single hits on **a random person**. Nobody can draw its attention.
- Some enemies charge once and hit everyone. Some hit harder the longer the fight lasts.
- **Four kinds of fight:** beat it, fend it off (it gives up partway), beat it before time runs out, or hold out until time is up.
- The Barrow-downs are three fights in a row: fend off a lesser wight, hold out against hands in the fog, then beat a wight-lord who hits harder over time. A campfire between fights gives back half the health they've lost. Falls leave wounds that carry through all three.

## The four of them

| | What they do now | Damage, with the Fighter at 100 |
|---|---|---|
| **Borin**, warden | Steps in front of a hit that would put Cael down, up to 3 times a fight | 35 |
| **The Fighter**, Mira with a bow or a melee fighter | Damage, and nothing else | 100 |
| **Cael**, keeper | Heals, and does damage when he isn't healing | 75 |
| **Aldric**, captain | Everyone hits harder beside him. Every 12 seconds he gives a small, free heal to whoever is worst off. If he falls, the others hit 30% softer and get hurt 25% more | 75 |

**How Cael heals.** He's the only one with mana, it never comes back during a fight, and he usually runs out.
- He starts healing when someone is below half health. Some of his heals cost him that second's attack.
- He only pays for health he really gives back, so nothing is wasted by healing early.
- He can also get fallen friends up, 3 times a fight, for no mana.

**Inspirations** are rare moments when someone does something extraordinary. Better food makes them likelier.
- **The Dark Hour.** When Cael can't get anyone else up and two people are down or close to it, the screen goes dark and one of the four may answer.
  - Aldric heals everyone still standing and doubles their damage for a while.
  - Borin takes every hit for the company, then gives it all back.
  - The Fighter lands one enormous hit.
  - Cael calls on the Light of Laurelin: everyone gets back up, and his healing costs no mana for 30 seconds.
- **Lightning.** Cael has a second one, for when things aren't desperate: 30 seconds of lightning with huge critical hits.
- **How often, today:** each person can answer a Dark Hour once a fight, and the lightning gets a single chance, when the enemy is down to its last quarter.
- **What I want instead:** any of them can happen more than once in a fight, but rarely. The new numbers aren't worked out.

## The stances in my test version

| | Usual | The other way |
|---|---|---|
| **Borin** | As above | **All out:** hits 75% harder, stops shielding Cael |
| **The Fighter** | As above | **Reckless:** hits 20% harder, with half the health |
| | | **Openings:** hits half as hard, and everyone else hits 30% harder |
| **Cael** | As above | **Fight first:** hits 30% harder, only heals people who are nearly down, and the lightning is half again as likely |
| **Aldric** | As above | **Guarded:** takes 30% less damage, hits 40% softer |

## What's wrong

1. **They feel random.** Everyone has a different list with different names, and the Fighter has three where the others have two. You can't learn one rule and use it for everybody.
2. **Openings isn't obvious.** The name doesn't tell you what it does.
3. **Openings was a patch.** Steel does half damage to the dead, so the Fighter was nearly useless against wights. Openings gave them something to do. I'd rather the Fighter could simply hurt wights.
4. **Cael's stance doesn't feel like a real choice.** Healing late looks like pure efficiency, and he hits harder too. It seems like you'd pick it every time.

## What I tested about Cael

Each number is how often the company wins with the best meals I could find for that stance. Superb food, everyone else in their usual stance, starting each fight at full health. "Heals late only" is Fight first without the extra damage or lightning.

| Fight | Usual | Heals late only | Fight first |
|---|---|---|---|
| The Wolf-Master (one big charge, level 5) | **84%** | 55% | 74% |
| The Wight-lord (hits harder over time, level 8) | 45% | 35% | **80%** |

The other four fights were won nearly every time in every stance, so they can't tell us anything at that food quality.

**What that says:**
- **Healing late isn't an advantage by itself. It's a real cost.** The gain comes from the extra damage and lightning.
- **It isn't always right.** It's worse against the Wolf-Master.
- **But against the Wight-lord it's lopsided.** 45% against 80% is hardly a choice.
- **The player can't see any of this.** The cost is invisible, so it reads as free.

## The direction I like

Everyone gets the same three stances, with the same meaning:

- **Steady:** the way they normally fight.
- **Attack:** more damage, less safety.
- **Support:** less damage, more help for the others.

Each person does them their own way. A first sketch, where nothing marked new has been tested:

| | Attack | Support |
|---|---|---|
| **Borin** | Hits harder, stops shielding Cael | New: shields more, hits softer |
| **The Fighter** | Hits harder, with less health | Helps the others hit harder (today's Openings) |
| **Cael** | Hits harder, heals less | New: heals more, hits softer |
| **Aldric** | New: hits harder, heals less | New: heals more, hits softer |

For the wights, one idea is to drop the half damage completely and make the special blades found in the barrow hit the dead harder, as a pure bonus. That isn't decided.

## What I need help with

1. **Cael.** What should Attack and Support really change about how he heals, so that both cost something you can see? Is "when he starts healing" the right thing to change at all? It could be who he heals, how strongly, how fast he spends mana, or whether he gets people up.
2. **Cael and Aldric both heal.** How do their Support stances stay different?
3. **Borin's Support.** Enemies hit people at random and nobody can draw their attention. What does protecting people look like here?
4. **The Fighter's Support.** Does a Fighter who helps others make sense, and what would make it obvious in one sentence? If it doesn't, does everyone still need three?
5. **The wights.** What's the simplest way to make them feel different from wolves without making the Fighter useless?
6. **Keeping it a choice.** What stops Attack being right whenever there's something to kill, and Support being right whenever you only have to last? What stops "everyone on Attack" or "everyone on Support" from being the answer?

## Limits

- Stances can't change mid-fight, and there are no buttons to press during one.
- Every stance has to be the better pick in some fights and the worse pick in others.
- **Free healing is dangerous.** Making Aldric's free heal half as strong again took one fight from 75% to 98%.
- **Lifting everyone's damage is dangerous.** Openings at 40% was the best choice in nearly every fight, so it went down to 30%.
- No new resources, meters or skill trees. No healing herb used as a weapon, because it doesn't fit Tolkien.

## What a good answer looks like

- A table of all four people in all three stances, with one plain sentence for each, short enough to go on a button's description.
- For each stance: a kind of fight where it's right, and one where it's wrong.
- What the player would notice on screen that tells them what the stance did.
- The weakest part of your own design, and what I should test first.
