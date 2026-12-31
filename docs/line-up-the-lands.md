# HearthCraft: line up the two lands and clear up the menus

## Goal

Make the two lands feel like one game. Both use the same three ways of opening things and the same pages, and the Forsaken Inn becomes the home of the Lone-lands. Quests should be worth telling someone about, not errands. Menus, buttons and colors should make it plain where things are and what to tap.

This plan was written from a design comparison of the game at Full 34 and two design boards from December 26, not from the code or the live screens.

## Before you change anything

1. Read the current code and data files for guests, quests, unlocks, upgrades, places, and the inn, house, camp, garden and kitchen screens. `journal.md` can be out of date, so check it against the code.
2. Tell Wes about anything below that doesn't match the code.
3. List every place where the live screens are unclear: things found in two places, buttons that don't say what they do, and colors that mean more than one thing. Suggest a fix for each, using sections 5 and 8.
4. Ask Wes the questions under "Ask Wes first".

## Rules

- **Keep existing numbers** except where this plan makes an upgrade free. Other costs, amounts, timers, levels and feeding counts stay as they are. If something new needs a number, ask Wes.
- **Use known characters first.** When a quest or a line needs a person, look for someone already in the game, then someone from Tolkien who fits the place and time. In Bree that could be Nob, Bob, Harry Goatleaf, Mat Heathertoes, Rowlie Appledore, Tom Pickthorn or Bill Ferny. Only invent someone when nobody known fits, which will happen more in the Lone-lands. Show Wes any invented character before building them.
- **Keep to the game's rules on big names.** The Fellowship and the Nine show up only as traces, rumors and aftermath, except where the game already does otherwise.
- **Don't invent places** beyond the five in section 7. Ask when something new is needed.
- **Protect existing saves.** Anything a player has already built, opened or finished stays that way. Nobody has to redo or rebuy anything.

## Three ways to open things

| Way | Use it for | Cost |
|---|---|---|
| **Buy it** | Small practical things | Gold only, no quest |
| **Find it** | Things you bring home from a trip | Free. The find is the payment |
| **Earn it from a person** | Things with a story behind them | Small ones are free. Big ones still cost gold |

- **Big** means the ovens, the proper kitchens and the packs for the Road. Everything else is small.
- Things that open by winning a fight or exploring, such as the long table, mushroom cellar, mantelpiece and map table, keep working as they do now, cost included.

**The test for a new quest:** would a player tell someone about it afterward? It needs a puzzle, a choice, a joke or a place to discover. If it is only "bring me some of this", use one of the other two ways.

## Changes

### 1. The Forsaken Inn becomes the Lone-lands' home

- The camp is where you start. Once the goblins are beaten and the inn opens, the inn is home.
- The House page for the Lone-lands (section 5) then shows the inn. Its picture changes as you build, from a ruin to a working inn, the way Bree's house does.
- The common room table and the shelf over the bar (section 7) belong on this House page.
- The Inn page stays separate. It is for people.
- This decision is for the Lone-lands only. Don't assume later lands work the same way.

### 2. The "Fixing up the inn" list goes away

| Upgrade | Way | How it opens now |
|---|---|---|
| Common room table | Earned | Feed 5 guests, as today. It counts feedings, not five different people. The innkeeper then drags the table out himself. Free |
| Hives | Bought | For sale once the inn is open. The 6 heather tips are dropped |
| Hazel trees | Found | Bring home a hazel cutting and plant it. Free |
| Bilberry patch | Found | Bring home a bilberry cutting and plant it. Free |
| The inn's kitchen | Earned | The innkeeper's second quest, below. Still costs gold |
| Smoking shed | Earned | A guest's puzzle, below. Free |

The old cook's supper and the hobbit's pipe-weed quest stay as they are. The garden beds and pipe-weed bed they open are small, so they become free.

#### The old cook's kitchen

- **Who:** the innkeeper, after the old cook's supper is solved.
- **The trouble:** he has kept the kitchen locked since the cook left. He won't open it for just anyone.
- **He wants:** 3 Superb Lone-lands meals, as today.
- **Opens:** the inn's kitchen, to build with gold.
- **Asking:** "The key's on that nail. I walk around it."
- **After:** "He held the door a while before he let you by. Her apron is still on the hook."

#### What was it smoked over?

- **Who:** one of the five guests, from the first group to arrive.
- **The trouble:** they have a last piece of smoked venison from somebody who used to make it out here, and nobody remembers how.
- **What you do:** work out what it was smoked over by trying things you've gathered. The answer is juniper.
- **Wrong guesses are part of the fun,** and never cost much. Nettles: "They chewed for a long time. 'No,' they said." Wild garlic: "The whole inn had to go and stand outside."
- **Opens:** the smoking shed.
- **After:** "That's it. That's the one. They saved you none of it."

### 3. Guests are people, not errands

- **Guests say something new each time you feed them,** in both lands. Getting to know them is what the feeding is for.
- **Not every guest needs a quest.** In the Lone-lands one guest has the smoking puzzle. The other four eat, pay and talk. Some of what they say can hint at hidden places or where the cuttings grow.
- **Guests arrive over several fights.** The goblins open the inn and its old oven and bring the first guests. The spiders and the Rhudaur Men bring the rest. Those fights keep their current rewards too.
- Draft the new lines in the voice each guest already has, and show them to Wes.

### 4. Butterbur's quest: the supper thief

- **The trouble:** suppers keep vanishing off the Pony's kitchen sill. Nob has seen Bill Ferny wiping his chin. Butterbur can't prove it, and he has forgotten twice that it happened.
- **He wants:** one meal, made far too hot, left on the sill. Hot mustard or Heartflame pepper both work.
- **If you have neither:** after a while the pedlar brings Butterbur a pot of hot mustard to give you, so bad luck can't block the quest.
- **What happens:** Ferny steals it. You never see it, you only hear about it.
- **Opens:** the proper kitchen. Butterbur decides a kitchen worth robbing ought to be a proper one, with a latch.
- **Butterbur, asking:** "That's three suppers gone, or four. I'd have written it down, but I put the pencil somewhere."
- **Nob, afterward:** "He drank the horse trough, Mr. Butterbur. Bob had to fill it again."
- **News at the bar, later:** "Bill Ferny says there was nothing wrong with the supper he never took."
- **News at the bar, after the four hobbits have left:** "Bill Ferny has a sore nose and won't say why. There was an apple in his hedge."

Keep Ferny petty and funny here. He gets away with his pride hurt, and he is never fought. This is a quest, not a battle.

The rest of Bree's upgrades:

- **Still bought, no quest:** the old house, second hearth, extra garden beds, hives and second pipe-weed bed.
- **Now free once the quest is done:** the spice shelf, stable, smokehouse and orchard.
- **Still cost gold after the quest:** the stone oven, proper kitchen and packs for the Road.
- Leave Bree's other quests as they are. If one fails the test above, such as the pedlar's 4 sage, suggest something better to Wes rather than changing it.

### 5. Same tabs and pages in both lands

Sort by what a thing does, not by which building it came from. Keep the five tabs at the bottom:

| Tab | Page | What goes there |
|---|---|---|
| Gather | Go out | Places and trips |
| Gather | Garden | Beds, pipe-weed beds, hives, orchard or hazel trees, mushroom cellar or bilberry patch |
| Gather | Field book | What it holds now |
| Kitchen | Cook | Fires, oven, proper kitchen, spice shelf, smokehouse or smoking shed |
| Kitchen | Pantry | Meals and ingredients |
| Home | Today | Only what needs you now: a finished meal, a waiting guest, a bed ready to harvest |
| Home | Inn | Guests, quests, tonight's supper, ale competition, news, pipe-weed walks |
| Home | House | The changing picture, table, keepsakes, map table, stable, packs for the Road |
| Company | People | The four and their details |
| Company | Healing | Wounds, still-room, stills and draughts |
| Missions | Fights | Fights for this land |

- **Everything lives in one place.** Today is the only page with shortcuts, and tapping one takes you to the real page.
- **The inn moves out of the Kitchen tab,** where the design boards had it as "The Pony".
- **The orchard, cellar, smokehouse and hives leave Bree's house page,** and their matches leave the inn's page. Bree's house picture must still show whatever it shows now.
- **The land's name is at the top of every page,** with its own color strip. There is one place to switch lands, and switching keeps you on the same page.

### 6. One Lone-lands hidden place opens through a person

Bree's Ranger opens the hidden dell. In the Lone-lands, the hobbit who walks to Bree opens the waystone (section 7). The fallen hall stays with the goblin win.

### 7. Five new hidden places

These are places where something happens, not more gathering spots. Each has one small effect, two lines of lore and one small reward. Use the lore lines as written. Never explain them further in the game: who, why and what happened stay unknown.

#### The waystone (Lone-lands)

- **Opens:** after the hobbit's pipe-weed quest, he asks you to leave a meal at a stone by the Road. He used to do it himself.
- **What it does:** leave a meal, and on a later trip something has been left in its place. You never see who.
- **How it ends:** one time, the meal is still there. After that the trades stop.
- **First visit:** "The bowl was empty. It had been washed."
- **Last visit:** "The meal is where you left it. There is frost on it."
- **Reward:** the traded finds, then a keepsake: the washed bowl.

#### The unlit beacon (Lone-lands)

- **Opens:** beating the spiders, who had webbed over the path up.
- **What it does:** you can light it, once. From then on it burns small and far off in the inn's picture.
- **First visit:** "The wood was stacked and kept dry. The word to light it never came."
- **After lighting it:** "Far to the north, a light answered. It has not been seen since."
- **Reward:** the light in the picture, and a keepsake: the watchman's flint.

#### The garden with no house (Lone-lands)

- **Opens:** building the hives. The bees all fly off the same way each morning, and you follow them.
- **What it does:** gives a clipping of a garden plant you haven't found yet. If you have them all, it gives honey.
- **First visit:** "The herbs still come up in rows. There is a doorstep, and nothing behind it."
- **Last line:** "One row was dug and never planted."
- **Reward:** the clipping, and a keepsake: a row marker with the name worn off.

#### The two seats (Lone-lands)

- **Opens:** exploring every way out of the inn.
- **What it does:** someone sent here is more likely to be struck by beauty than anywhere else.
- **First visit:** "Two seats are cut into the rock, looking west. Only one is worn."
- **After someone is struck by beauty here:** "They sat in the worn one. It did not seem right to take the other."
- **Reward:** the moment itself. No keepsake.

#### The stone on the Greenway (Bree-land)

**Taken out on 30 December 2026 (Wes).** It's meant to come back with a rune, once there's carving.

- **Opens:** exploring west, which finds nothing today.
- **What it does:** you find an old coin. Show it at the Pony and there is a new piece of news at the bar.
- **First visit:** "The stone gives the miles to a city. Someone has scratched out the number."
- **At the bar:** "Butterbur turned it over twice and gave it back. He didn't know the king."
- **Reward:** a keepsake: the coin nobody will take.

#### Rules for all five

- Keepsakes are for looking at. They give no fighting bonus.
- Bree's coin goes on the mantelpiece. If the mantelpiece isn't built yet, keep the coin until it is.
- The Lone-lands keepsakes need the shelf over the bar, which was planned for after Weathertop. Build it now, and open it with the first Lone-lands keepsake. Leave a spot for Gandalf's.
- The map table should hint that these places exist without saying what they are.

### 8. Clear up the buttons and colors

On the design boards, gold is used for main buttons, small buttons, the open tab, timers, ready dots, the "?" button and the Pristine grade, so nothing stands out. Cael and the Fine grade are also the same blue. Check what the live screens do, then give each look one meaning:

| Look | Always means |
|---|---|
| Solid gold | The main thing to do here. One per page |
| Gold outline | Something else you can do |
| Cream underline | The tab or page you're on |
| Green dot | Ready |
| Orange | Trouble, such as a wound |
| Gray, with the reason written on it | Can't do it yet |

- Timers are plain text.
- People's colors appear only on their round initials. Grades appear only on square labels that also say the word.
- Fine and Pristine each get a color nothing else uses.
- Color is never the only clue. A word or a shape says the same thing.

**One card for every upgrade,** in both lands: what it does, how it opens, what it costs, and one button. Put it at the bottom of the page it improves. A locked card says what to do next, such as "Butterbur is missing some suppers." Hidden places are the exception: only the map table hints at those.

This section and section 5 are a direction, not a finished design. Where the live screens already do something clearer, say so and suggest keeping it.

## Leave these different

- No pipe-weed grows wild in the Lone-lands.
- Lone-lands food is stronger, and its recipes are found on the way there and in places.
- The Rider on the Road happens only in the Lone-lands.
- The spice shelf, map table and pony come along from Bree and aren't built again.
- The second fire is already there in the Lone-lands.

## Not part of this work

- Weathertop's planned rewards: the four new skills and Gandalf's keepsake
- Anything for the Trollshaws

## Ask Wes first

1. **Is the gold still worth earning?** Making small upgrades free removes some things to spend on. Check how much gold that leaves players with, and tell Wes before building it.
2. **Which guest has the smoking puzzle, and who arrives after which fight?** Suggest a match based on how the five guests are already written.
3. **How much do the new places give?** Suggest how many waystone trades there are and what gets left, what lighting the beacon costs (if anything), how often the garden gives something, and how much likelier beauty is at the two seats.
4. **What happens to the camp page** once the inn is home: does it go away, or stay as something to look back at?
5. **Is west of Bree empty on purpose?** If it is, the stone on the Greenway needs another way to open.
6. **Do the new menus look right?** Show Wes the list of unclear spots and a picture of Today, Inn, House and Cook for both lands before changing the screens.

## Done when

- The "Fixing up the inn" list is gone, and its six upgrades open the ways listed in section 2.
- Every upgrade in both lands is bought, found, earned from a person, or opened by a win or exploring, with the costs described above.
- Guests in both lands say something new each time they're fed, and Lone-lands guests arrive over more than one fight.
- Bill Ferny steals the hot supper, and that opens Bree's proper kitchen.
- Each kind of upgrade is on the same page in both lands, and nothing lives in two places.
- Every button and color follows the table in section 8.
- Every locked upgrade says what to do next.
- The Lone-lands House page shows the inn, with a picture that changes as you build.
- All five new places can be found, with their lore lines exactly as written, and the shelf over the bar holds the Lone-lands keepsakes.
- No quest can get stuck waiting for something the player can't reach yet.
- A save from before this change loads with everything built and opened still in place.
