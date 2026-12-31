# Rivendell

The endgame of part one. Wes and Claude worked it out on 31 December 2026, and Wes said to build it.
**[Wes]** means it's Wes's decision. Everything else is Claude's pick, and Wes can change it.

## What it is

- A comfy haven, and the place the game opens up: lots of crafting, and new things to learn **[Wes]**.
- Everyone stays at level 30. What you make and learn is how you get stronger **[Wes]**.
- The very hard fights here aren't designed yet **[Wes: later]**.
- It opens once the trolls' fire is out. The Road from the Trollshaws takes an hour.

**What the company knows [Wes].** A fellowship set out, and it matters more than anything. They may suspect why. They're never told, and never know for sure. The game never says it either: it only shows traces.

## The house

- One big painting of the house in its valley. You tap a part of it to go in **[Wes: rooms, not a list]**.
- Every room can be visited from the start, with a short guide the first time **[Wes]**. People you help open the bigger things, one after another **[Wes]**.
- Trust comes from short jobs for people, not a bar.
- The usual buttons still work. Kitchen on the menu and the kitchens in the painting are the same place.

| Room | Now | Later |
|---|---|---|
| The forges | Armor and cloaks | Runes are sung in here |
| The library | Something to read | Runes and the great skills |
| The Hall of Fire | A hungry guest, a supper, spare meals, news | Songs |
| The kitchens | Cooking. Two fires, an oven and a proper kitchen from the start | |

- There are no new recipes. People ask for dishes from the Trollshaws.
- **How Elves look [Wes].** They're ancient, yet beautiful and preserved. Never describe one as old or aged. Their age shows in what they say and remember.
- **The covered anvil.** One anvil always has a cloth over it. After your first piece, there's hammering at night. After your fourth, the cloth is folded, the anvil is bare, and a small company has left. Nobody explains it.
- Bilbo only comes in if he teaches a song **[Wes]**.

## Outside

- A map with eight places. West is the edge of the Trollshaws, and east climbs to the Misty Mountains **[Wes]**.
- You mostly gather for the forge **[Wes]**: Dwarf-iron, old silver, stag hide, mountain wool, white crystal and green beryl.
- Every ingredient for the Trollshaws dishes grows here too, so nobody has to walk back for supper.
- No hidden places until there are runes to find in them.

## Two dishes together

- The head cook shows you, once you've brought two different Trollshaws dishes, Fine or better.
- Put any two dishes from the same land in one pot. The first gives all its points to its stat, and the second gives half to its own.
- It takes the ingredients of both, and cooks like one batch.
- Once you know how, it works in any proper kitchen.

## The forge

- Like Final Fantasy XIV, and much simpler. No macros. It can get deeper later **[Wes]**.
- You pay a Rivendell smith. The hobbit helps and learns, and you choose every move **[Wes]**.
- It's expensive and stays expensive. Getting better never makes it cheaper **[Wes]**.
- Making lots of things is fun here, unlike chores elsewhere **[Wes]**.
- Armor opens when you bring the smith iron. Cloaks open when you bring wool, after your first piece.

**Making something.** Two bars: Finished and Quality. You have about six moves.

| Move | What it does |
|---|---|
| Shape | Closer to finished. Best while it's glowing |
| Refine | Better quality. Best while it's cooling |
| Steady | The next move does twice as much |

- The metal changes between moves, so no fixed list of moves always works.
- It comes out Crude to Pristine, like food. A bad try gives you a Crude one, never nothing.
- A better meal for the smith gives you more moves.
- Each piece teaches the hobbit, and new moves open.
- Once you've made a Superb one of something, one tap makes a Fine one. It costs the same.

**What gear does.** Everyone can wear one armor and one cloak **[Wes: these two, no keepsakes or brooches, which are for Lórien]**. The relic is still their weapon.

- Gear makes food work better, and never replaces it **[Wes]**. It mustn't rescue a bad meal plan.
- There are four kinds, one for each stat. Each piece makes meals of its own stat give more.
- Armor also gives health. A cloak also takes the edge off whatever wears them down.
- Wearing both of the same kind does a little more.
- Each person's page shows their picture, what they wear, their stats and the set bonus **[Wes]**.

**Paying for it.** Some fights in the Trollshaws pay much more, above all the troll in the deep cave **[Wes]**.

The numbers are in `gear.json` and `forge.json`. How they tested is at the bottom of this page.

## Still to build

1. **Songs, and a mild Black Breath.** The Hall sings before you leave, and the song lasts the whole trip. It comes back once in a fight, at the worst moment. Cael never stops to sing **[Wes]**. The Black Breath comes from the Riders, and a song cures it **[Wes's idea]**. Songs: the Hymn to Elbereth, The Fall of Gil-galad, The Song of Eärendil, and an old walking song.
2. **Runes.** Found out in the world, worked out in the library, and sung in at the forge, in families **[Wes]**. A quest opens them **[Wes]**. One to a person for now. A new one destroys the old one. They come from the hidden places, which is what makes those worth going back to.
3. **A great skill for each person,** each from their own quest.

## How it tested

**Two dishes together.** Wins in 100 at level 30, Fine food, everyone's Elven relic, 1,000 fights each:

| Meals | Cave troll | Troll band | Goblin bands | Wargs |
|---|---|---|---|---|
| The usual plan, one stat each | 76 | 54 | 100 | 100 |
| The same, with Will or Vitality added | 96 | 92 | 100 | 100 |
| Goose for everyone | 26 | 24 | 64 | 83 |
| Goose and perch for everyone | 51 | 57 | 95 | 97 |

It's a big step up. It makes winning the cave's gold a lot safer, and a poor plan still loses about half the time. The very hard fights will have to be built with it in mind.

**Gear.** The same fights and the same Fine food, one stat each, with everyone in a matching pair:

| Gear | Cave troll | Troll band |
|---|---|---|
| None | 76 | 54 |
| Crude | 86 | 76 |
| Fine | 90 | 86 |
| Superb | 91 | 89 |
| Pristine | 94 | 93 |
| Goose for everyone, best gear for it | 49 | 54 |
| No food at all, Pristine gear | 0 | 1 |

It was first tried at twice this, and even Crude gear settled both fights. At this strength the best gear on a poor plan still does worse in the cave than the right food with no gear.

**Smithing.** Out of 100 tries, for someone who watches the metal and gives the smith a Superb meal: a beginner gets Fine or better 90 times and Superb 32. At level 10, it's Superb 80 times. Tapping anything gets a beginner Fine 22 times. A Pristine meal gives one more move, and a beginner who watches the metal gets Pristine 27 times with it.

**Gold.** Armor costs 600 and a cloak 450. The cave pays 280 to 320 (it was 70 to 80), and the trolls around the fire 130 to 150 (it was 60 to 70). The other three fights pay what they did. Two wins in the cave pay for about one piece, so dressing all four takes around 14.
