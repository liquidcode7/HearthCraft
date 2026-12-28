> Pasted in by Wes on 28 December 2026: "This might help for other fights in the area." Ideas to talk through, nothing decided.

# HearthCraft: Eight Future Fights That Make the Skill Trees Matter

Build eight fights. Five stand alone and three form a linked trip. Each one breaks the current pattern where protective skills win almost everywhere. The best first build is "The one that heals itself", which uses the unused Rhudaur Men drain. It needs no new code and turns Cael's weak red side into a winner.

I read all four files from your full-game branch (commit 7032d0d), plus the engine rules you supplied. Everything below is checked against them. Where they don't settle a question, I say it needs checking.

## TL;DR
- Eight fights, each rewarding a different combination. Together they cover all three colors and both sides of each. Each of the four has at least one fight where their skills are the key. Cael's red, the Fighter's lucky side and the Inspired skills each get a fight where they become strong.
- Only one fight uses a NEW mechanic: a charge that grows. The others reuse what the engine already does (drain, armor, cold, Hold, growing blows), arranged so the usually-best protective skills stop being automatic.
- Build "The one that heals itself", "The armored ones" and "The swarm" first. The weakest design is "The Dark Hour fight". Aldric's green is still too strong. Nothing I designed rescues the lucky side for Borin, Cael or Aldric.

## The eight fights on one screen

| # | Label | Type | The idea | Key person | Weak skill that shines |
|---|---|---|---|---|---|
| 1 | The one that heals itself | Beat | Only damage beats its self-healing | Cael | Cael's red right |
| 2 | The long night | Hold | Cael runs dry; Aldric must carry the end | Aldric | — |
| 3 | The swarm | Fend off | Endless small blows feed Borin | Borin | — |
| 4 | The one that drops people | Beat | People will fall; reward getting back up | Fighter | — |
| 5 | The Dark Hour fight | Beat | Built to reach a Dark Hour | Fighter, Aldric | Inspired |
| 6 | Trip 1: The armored ones | Fend off | Luck opens armor for light | Fighter, Cael | Lucky side, Cael's red |
| 7 | Trip 2: The cold hold | Hold | Swap skills at the fire, or change food? | Borin, campfire choice | — |
| 8 | Trip 3: The charger | Beat | A charge that grows (NEW) | Borin | — |

Tables in each fight list all five skills per person. Order in a cell is the order taken. A bar | separates colors.

---

## Fight 1: The one that heals itself

1. **Idea.** A Beat fight whose main attack is the drain, so the only real answer is steady damage.

2. **What it does.** It drains a random person often, about twice as often as the Wolves' heavy blows, and heals itself each time. Now and then it lands a plain single blow of medium weight. There is no steady damage and no charge.

3. **Rewarded set: "Cael fights while he heals."** Both hands means Cael's healing never costs him a blow, so his light keeps landing while the drain forces constant healing. Deep well keeps his mana above half longer, so Bright stays on. Aldric's In step fires after his regular free heals, and the Fighter's Bleeding and Deep wounds grow freely on a living, unarmored enemy in a long fight.

| Who | Rewarded | Second | Tempting but bad |
|---|---|---|---|
| Fighter | Harder hits, Bleeding, Deep wounds \| Tougher, Back up | Harder hits, Bleeding \| Opening, Slowed, Worn down | Tougher, Quick, Strike back \| Opening, Slowed |
| Borin | Harder hits, Fresh, Payback \| Rally, Shelter | Harder hits, Fresh \| Rally, Shelter \| Hardy | Hardy, Braced, Unmoved \| Rally, Wary enemy |
| Cael | Harder hits, Bright, Both hands \| Better heals, Deep well | Better heals, Deep well, Just in time \| Heartened, Lasting | Better heals, Shielded, Safe \| Heartened, Dazzled |
| Aldric | Harder hits, Grim, In step \| Better heals, Steps up | Harder hits, Grim, In step \| Lifted \| Better heals | Better heals, Shielded \| Lifted, Hesitant, Cowed |

4. **Second set: "Everyone hits harder together."** The Fighter's Worn down makes every friend's hit count more while she stands. Because the drain keeps people hurt, Cael heals constantly, and Heartened with Lasting keeps most of the team hitting 10% harder. It wins by spreading damage, not by Cael's light.

5. **Tempting but bad: the simulator's favourite protective set.** The drain is not a blow. Quick, Strike back, Braced, Wary enemy, Dazzled, Shielded and Cowed do nothing to it, and Unmoved only fires when Borin shields Cael. Also Wary enemy, Dazzled and Cowed all soften blows, so only the strongest counts at any moment. The team survives a long time and still loses, because the enemy out-heals them.

6. **Meals.** Mushroom Supper (Will) feeds Cael's light and healing and half of Aldric's damage. Spiced Mutton Roast (Vitality) gives Cael more mana, which keeps Bright on longer. That pull between the two is real and interesting. Hot mustard helps a burst in the first minute before the healing adds up. An average set with Pristine Will food should still have a chance.

7. **What teaches the player.** The enemy's health bar visibly climbs back after each drain. The report shows a large "healed itself" figure next to near-zero lines for Blunted, Wary enemy and Shielded. That tells the player defense isn't the problem; damage is.

8. **NEW.** None. The drain exists (unused Rhudaur Men). Needs checking: In step's text says "after a heal". I've assumed it means after Aldric's own heal.

---

## Fight 2: The long night

1. **Idea.** A very long Hold where Cael is sure to run out of mana, so the end of the fight belongs to Aldric.

2. **What it does.** Steady damage on everyone, starting light and growing steadily. Single blows are rare and medium. The Hold lasts much longer than the cold fog in the barrow. No charge.

3. **Rewarded set: "Aldric outlasts the well."** Once Cael is dry, Steps up makes Aldric's free heals 25% stronger, and Two at once spreads a little to a second person. The Fighter's Tougher and Borin's Shelter cut the steady damage. Her Slowed slows its growth, and Back up keeps her standing so Slowed stays on. Red does nothing in a Hold, so nobody takes it.

| Who | Rewarded | Second | Tempting but bad |
|---|---|---|---|
| Fighter | Tougher, Back up, Back up strong \| Opening, Slowed | Opening, Wide open, Inspired \| Tougher, Back up | Tougher, Quick, Strike back \| Harder hits, Bleeding |
| Borin | Hardy, Guards all, Tireless \| Rally, Shelter | Rally, Shelter \| Hardy, Braced, Unmoved | Rally, Wary enemy, Blunted \| Hardy, Braced |
| Cael | Better heals, Deep well, Just in time \| Heartened, Dazzled | Better heals, Shielded, Safe \| Heartened, Dazzled | Heartened, Dazzled, Laid bare \| Better heals, Deep well |
| Aldric | Better heals, Steps up, Two at once \| Lifted, Hesitant | Better heals, Shielded, Steady \| Lifted, Hesitant | Lifted, Hesitant, Cowed \| Better heals, Shielded |

4. **Second set: "Shrink the grind, and bank on the Dark Hour."** Steady, Shelter and Tougher all reduce steady damage while those people stand. The Fighter's Inspired makes her more likely to be the one inspired if a Dark Hour comes, and her deed shortens a Hold. Needs checking: whether Tougher, Shelter and Steady stack fully on the same steady damage.

5. **Tempting but bad: dodge and soften.** Steady damage is not a blow, so Quick, Strike back, Wary enemy, Blunted, Dazzled and Cowed barely matter. Several of them also soften blows the same way, so only the strongest counts. Laid bare, Harder hits and Bleeding are worth nothing in a Hold.

6. **Meals.** Spiced Mutton Roast (Vitality) and Rosehips are the obvious pick. Here's the pull: Vitality gives Cael more mana, which delays the moment Steps up switches on. Mushroom Supper (Will) boosts both healers' healing instead. Hot mustard is wasted. Great Vitality food with an average set should hold out reasonably often.

7. **What teaches the player.** Cael's mana bar empties partway through, and the health bars then slide steadily, not in jumps. The report shows steady damage dwarfing blow damage, and a "Quick: few dodges" line. A player who sees "Cael out of mana" and then reads Steps up has found the answer.

8. **NEW.** None. A longer Hold only changes a number.

---

## Fight 3: The swarm

1. **Idea.** A Fend off fight with a storm of small blows, so skills that fire "when a blow lands" fire all the time.

2. **What it does.** Single small blows come even more often than the Neekerbreekers' do, at random standing people. The blows grow slowly. There is no steady damage and no charge. It gives up at 40% health left.

3. **Rewarded set: "Borin feeds on blows."** About a quarter of all blows land on Borin, so Rally is almost always up and Payback doubles most of his swings. With healing to keep him high, Fresh stays on too. The Fighter's Quick gives many dodges against many blows, and each dodge sets up a double-strength Strike back. Cael's Dazzled and Laid bare stay up because small hits keep people drifting below half.

| Who | Rewarded | Second | Tempting but bad |
|---|---|---|---|
| Fighter | Tougher, Quick, Strike back \| Harder hits, Bleeding | Harder hits, Bleeding, Deep wounds \| Opening, Slowed | Tougher, Back up, Back up strong \| Opening, Slowed |
| Borin | Harder hits, Fresh, Payback \| Rally, Shelter | Hardy, Braced \| Rally, Wary enemy, Blunted | Hardy, Guards all, Tireless \| Rally, Wary enemy |
| Cael | Better heals, Shielded \| Heartened, Dazzled, Laid bare | Harder hits, Bright, Both hands \| Better heals, Deep well | Better heals, Deep well, Just in time \| Heartened, Dazzled |
| Aldric | Better heals, Shielded \| Lifted, Hesitant \| Harder hits | Harder hits, Grim, In step \| Better heals, Shielded | Lifted, Hesitant, Cowed \| Better heals, Shielded |

4. **Second set: "Light and bleed, little healing."** Small blows mean little healing, so Cael keeps more than half his mana and Bright stays on. That is the "Bright where healing is rarely needed" case. Borin's Blunted fires after almost every blow on him. Aldric's Hesitant is worth more when blows are many. Note that Wary enemy and Blunted soften the same way, so only the stronger counts while Blunted is up.

5. **Tempting but bad: stack every softener and every rescue.** Wary enemy, Dazzled and Cowed all soften blows, so only one counts at a time. Small blows rarely bring anyone close to falling, so Guards all, Tireless's extra guards, Just in time and Back up barely fire. The team rarely dies, but it doesn't do enough damage, and the enemy never gives up in time. Needs checking: what exactly happens when time runs out in a Fend off.

6. **Meals.** Buttered Trout (Agility) means more dodges for everyone, which suits Quick. Boar with Apples (Might) makes every blow hurt a bit less and makes Borin hit harder. Picking between them is a real choice. Marrow bone is nearly worthless here because it only softens the first blow.

7. **What teaches the player.** The screen is busy with small numbers and constant dodges. The report shows Rally and Payback with big counts when taken. When they aren't, it shows "Guards all: 0" and "Just in time: 0". A loss reads "survived, but it didn't give up".

8. **NEW.** None.

---

## Fight 4: The one that drops people

1. **Idea.** A Beat fight where someone will almost certainly fall, so the reward goes to falling well: getting up, and hitting harder for it.

2. **What it does.** Huge single blows come rarely, about half as often as the Wolves' heavy blows but much harder. They grow quickly. Light steady damage runs underneath. There is no charge.

3. **Rewarded set: "Fall and rise."** The Fighter's Back up strong gets her up with 70% health on her own, without using one of Cael's rescues. Her fall switches on Aldric's Grim for the rest of the fight and his Avenged for ten seconds. Cael's Safe makes anyone he rescues untouchable for ten seconds. Borin's Unmoved works through his three shields for Cael, because those count as taking a blow for someone.

| Who | Rewarded | Second | Tempting but bad |
|---|---|---|---|
| Fighter | Tougher, Back up, Back up strong \| Harder hits, Bleeding | Opening, Slowed, Worn down \| Harder hits, Bleeding | Harder hits, Lucky, Twice lucky \| Opening, Wide open |
| Borin | Hardy, Braced, Unmoved \| Rally, Shelter | Hardy, Guards all, Tireless \| Rally, Wary enemy | Harder hits, Fresh, Payback \| Rally, Shelter |
| Cael | Better heals, Shielded, Safe \| Heartened, Lasting | Better heals, Deep well, Just in time \| Heartened, Lasting | Harder hits, Bright, Both hands \| Better heals, Deep well |
| Aldric | Lifted, Avenged, Inspiring \| Harder hits, Grim | Better heals, Shielded, Steady \| Lifted, Hesitant | Harder hits, Grim, In step \| Lifted, Avenged |

4. **Second set: "Nobody falls."** Guards all and Tireless let Borin take four would-be killing blows for friends, if he can stand them. Cael's Just in time doubles heals on anyone left nearly down, which huge blows do often. The Fighter's Slowed attacks the real danger, the quick growth. This plan is the opposite of the first one, and both should work.

5. **Tempting but bad: "Grim race".** Grim and Avenged look great in a fight where people fall. But here nobody gets back up except through Cael's three rescues. Every fall is a wound, and the blows land on random people. Sooner or later the one who falls is Aldric, and then everyone hits 30% softer and takes 25% more.

6. **Meals.** Spiced Mutton Roast (Vitality) suits it: more health means surviving a huge blow, and Back up strong returns a share of a bigger bar. Boar with Apples (Might) makes blows hurt a bit less. Marrow bone is weaker than it looks, because the first blow is the smallest one. A Pristine Vitality meal could carry an average set.

7. **What teaches the player.** Big single numbers, then a body on the floor. The report shows "Back up strong: got up" and "Grim: on for most of the fight" in wins. In losses it shows "Cael's rescues: 3 of 3 used" and a Dark Hour. Losing Aldric is plainly the turning point.

8. **NEW.** None. Needs checking: whether Avenged still triggers while Aldric himself is down.

---

## Fight 5: The Dark Hour fight

1. **Idea.** A long, punishing Beat fight that usually reaches a Dark Hour near the end, so the Inspired skills finally matter.

2. **What it does.** Very large health. Steady damage that grows. A charge on everyone about every minute, as the Wolf-Master does; it does not grow. Light snaps in between.

3. **Rewarded set: "Plan for the Dark Hour."** The Fighter's Inspired doubles her chance of being the one inspired, and Aldric's Inspiring raises everyone's chance while he stands. Her deed takes a quarter of the enemy's full health, which is a finisher on a huge health bar. Opening and Wide open use her lucky blows in the meantime. This only works if Aldric is standing, which keeps his fall frightening.

| Who | Rewarded | Second | Tempting but bad |
|---|---|---|---|
| Fighter | Opening, Wide open, Inspired \| Harder hits, Bleeding | Harder hits, Bleeding, Deep wounds \| Tougher, Back up | Opening, Wide open, Inspired \| Harder hits, Lucky |
| Borin | Hardy, Braced, Unmoved \| Rally, Shelter | Hardy, Guards all, Tireless \| Rally, Shelter | Rally, Shelter, Inspired \| Hardy, Braced |
| Cael | Better heals, Deep well, Just in time \| Heartened, Lasting | Better heals, Shielded, Safe \| Heartened, Dazzled | Heartened, Lasting, Inspired \| Better heals, Deep well |
| Aldric | Lifted, Avenged, Inspiring \| Better heals, Shielded | Better heals, Shielded, Steady \| Lifted, Hesitant | Harder hits, Grim, In step \| Lifted, Avenged |

4. **Second set: "Never get there."** Steady, Shelter and Tougher cut the growing steady damage. Guards all and Tireless absorb the charges that would kill. Bleeding and Deep wounds grind the health down. If this works, no Dark Hour comes at all.

5. **Tempting but bad: "Everyone Inspired".** Only one person can be inspired in a Dark Hour, and each only once. Three Inspired skills compete, so two are wasted. Those points also came out of what keeps the team alive long enough to reach the Dark Hour. Without Inspiring and Shielded, Aldric falls first.

6. **Meals.** Spiced Mutton Roast (Vitality) and Dark honey help you last until the Dark Hour. Damage food helps finish afterwards. The pull is between surviving long enough and having the punch to end it.

7. **What teaches the player.** The Dark Hour banner, then which deed happened. The report shows "Inspired: never used" for the losers, and the Fighter's quarter-health deed on the win. Needs checking: whether Inspiring changes who is chosen, or only whether anyone is.

8. **NEW.** None.

---

## The linked trip: Fights 6, 7 and 8

One trip, two campfires. The draught is chosen at home and can't change, so the player must bring a warming draught for Fight 7 before they ever see it. At each campfire, meals change for free. Anyone who gives up a skill loses their rest: no half health back, and for Cael no mana refill.

## Fight 6 (Trip 1): The armored ones

1. **Idea.** A Fend off fight against heavy armor, where the Fighter's lucky blows open the way for Cael's and Aldric's light.

2. **What it does.** Heavily armored, like the unused Goblin Raiders. Heavy blows now and then, light steady damage, as the Wolves do. It gives up at 40% health left.

3. **Rewarded set: "Luck opens the armor."** Lucky and Twice lucky make the Fighter's lucky blows far more common, and each one leaves an opening. With Wide open, everyone's next blow hits 60% harder. That includes Cael's light, which ignores armor, and Aldric's half-light blows. Both hands lets Cael keep striking through his heals, and Deep well keeps Bright on. Needs checking: whether a second lucky blow from Twice lucky renews an opening or adds a new one.

| Who | Rewarded | Second | Tempting but bad |
|---|---|---|---|
| Fighter | Harder hits, Lucky, Twice lucky \| Opening, Wide open | Tougher, Back up, Back up strong \| Opening, Slowed | Harder hits, Bleeding, Deep wounds \| Tougher, Quick |
| Borin | Hardy, Braced, Unmoved \| Rally, Shelter | Hardy, Guards all, Tireless \| Rally, Shelter | Harder hits, Fresh, Payback \| Rally, Shelter |
| Cael | Harder hits, Bright, Both hands \| Better heals, Deep well | Better heals, Shielded \| Heartened, Dazzled, Laid bare | Better heals, Deep well, Just in time \| Heartened, Lasting |
| Aldric | Better heals, Shielded \| Lifted, Hesitant, Cowed | Harder hits, Grim, In step \| Better heals, Shielded | Better heals, Shielded, Steady \| Lifted, Hesitant |

4. **Second set: "Aldric's light."** Aldric heals regularly, so In step fires often, and half of each blow is light that armor ignores. Cael's Laid bare raises the enemy's damage taken whenever he heals. The Fighter turns protective and keeps Slowed on. Needs checking: whether Laid bare is applied before or after armor. Grim only adds value once someone falls.

5. **Tempting but bad: "Hit harder" with steel.** Bleeding, Deep wounds, Fresh and Payback all ride on steel, and armor shrinks both the hit and the bleed. The fight drags, the heavy blows keep coming, and the enemy doesn't give up in time.

6. **Meals.** Mushroom Supper (Will) is the right food, for Cael's light and half of Aldric's damage. Boar with Apples (Might) for Borin is mostly eaten by the armor. The pull is that the trip's draught is fixed, so the warming draught for Fight 7 has to be chosen now.

7. **What teaches the player.** Small numbers on steel hits, big numbers on light hits, and visible "opening" flashes. The report shows "Bleeding: small" and a large share of damage from Cael. That points straight to light.

8. **NEW.** None. Armor exists.

## Fight 7 (Trip 2): The cold hold

1. **Idea.** A cold Hold right after the armored fight, where the skills that just won are now useless, and changing them costs rest.

2. **What it does.** Cold slows anyone without a warming draught. Heavy steady damage that grows, plus frequent small blows. It's a Hold, so damage is worth nothing.

3. **Rewarded set: "Swap only the Fighter."** Her lucky side and openings are worthless in a Hold. She gives up Harder hits, Lucky and Twice lucky for Tougher, Back up and Back up strong, and skips her rest. Cael keeps everything and rests, so his mana comes back full. Borin's Shelter and Aldric's Cowed and Hesitant handle the rest.

| Who | Rewarded (one swap) | Second (no swaps, change food) | Tempting but bad (swap Cael) |
|---|---|---|---|
| Fighter | Tougher, Back up, Back up strong \| Opening, Wide open (swapped, no rest) | Harder hits, Lucky, Twice lucky \| Opening, Wide open | Harder hits, Lucky, Twice lucky \| Opening, Wide open |
| Borin | Hardy, Braced, Unmoved \| Rally, Shelter | Hardy, Braced, Unmoved \| Rally, Shelter | Hardy, Braced, Unmoved \| Rally, Shelter |
| Cael | Harder hits, Bright, Both hands \| Better heals, Deep well | Harder hits, Bright, Both hands \| Better heals, Deep well | Better heals, Shielded, Safe \| Heartened, Dazzled (swapped, no rest) |
| Aldric | Better heals, Shielded \| Lifted, Hesitant, Cowed | Better heals, Shielded \| Lifted, Hesitant, Cowed | Better heals, Shielded \| Lifted, Hesitant, Cowed |

4. **Second set: "Keep the skills, change the food."** Nobody swaps, so everyone rests. Meals change for free at the fire. Spiced Mutton Roast (Vitality) plus Rosehips carries the team through. This is a different answer: fix it in the kitchen, not the skill tree.

5. **Tempting but bad: swap Cael.** Bright and Both hands look useless here, so the player swaps Cael to green right. Because Deep well is on the left, he must drop it too. That costs four skills and his rest, so he starts the Hold with whatever mana he had left. The new healing skills have little mana behind them.

6. **Meals.** Spiced Mutton Roast (Vitality) and Rosehips. The warming draught was chosen at home. If it was forgotten, this fight teaches that for next time. The pull is deliberate: food is free to change, skills are not.

7. **What teaches the player.** A visible "no rest" mark on whoever swapped, and Cael's mana bar starting low if he swapped. The report shows "cold: hit and heal 45% less" for anyone without a draught. Steady damage is the main killer, as in Fight 2.

8. **NEW.** None. Needs checking: whether a player may leave a point unspent at home to spend free at a campfire. If so, that is a hidden, rewarding plan.

## Fight 8 (Trip 3): The charger

1. **Idea.** A Beat fight whose charge hits everyone and grows each time, so it is a race against a clock you can watch.

2. **What it does.** A charge on all standing people about every minute, growing every time. Light single blows in between. No steady damage. Shields, guards, dodges and softening all apply to the charge, as they already do.

3. **Rewarded set: "Borin's guard wall."** At the second campfire, Borin gives up Braced and Unmoved for Guards all and Tireless and skips his rest. He can then take four would-be killing charges for friends, if he can stand them, and Cael gets two more shields. Aldric's Cowed softens every charge. The Fighter keeps her Fight 7 skills and rests.

| Who | Rewarded (Borin swaps) | Second (Fighter swaps back) | Tempting but bad (chase Slowed) |
|---|---|---|---|
| Fighter | Tougher, Back up, Back up strong \| Opening, Wide open | Harder hits, Lucky, Twice lucky \| Opening, Wide open (swapped, no rest) | Tougher, Back up \| Opening, Slowed, Worn down (swapped, no rest) |
| Borin | Hardy, Guards all, Tireless \| Rally, Shelter (swapped, no rest) | Hardy, Braced, Unmoved \| Rally, Shelter | Hardy, Braced, Unmoved \| Rally, Shelter |
| Cael | Harder hits, Bright, Both hands \| Better heals, Deep well | Harder hits, Bright, Both hands \| Better heals, Deep well | Harder hits, Bright, Both hands \| Better heals, Deep well |
| Aldric | Better heals, Shielded \| Lifted, Hesitant, Cowed | Better heals, Shielded \| Lifted, Hesitant, Cowed | Better heals, Shielded \| Lifted, Hesitant, Cowed |

4. **Second set: "Race it."** The Fighter swaps back to her lucky side and skips rest. Openings plus Cael's Bright light kill it before the charge grows too big. This works best if Cael rested and Bright stays on.

5. **Tempting but bad: chase Slowed.** The player sees a hit that grows and reaches for Slowed. But Slowed only slows blows and steady damage, not this charge. The Fighter gives up her rest and Back up strong for nothing.

6. **Meals.** Boar with Apples (Might) makes blows hurt a bit less and Borin hit harder, and Hot mustard helps the race. Needs checking: whether Might's "blows hurt less" applies to a charge. The pull is between surviving the late charges and ending the fight before them.

7. **What teaches the player.** Each charge shows a bigger number than the last. The report shows "Slowed: slowed blows" next to a charge that kept climbing, and "Guards all: 4" when Borin swapped.

8. **NEW.** One sentence for the player: "Its charge hits harder every time, and nothing slows that." This is NEW because today's charge does not grow. Needs checking: whether a charge landing on Borin sets off Payback, Rally and Blunted, and whether Hesitant delays charges.

---

## Closing table: fights against skills

| Skill side | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 |
|---|---|---|---|---|---|---|---|---|
| Fighter red left (Lucky, Twice lucky) | | | | | | ★ | | ✓ |
| Fighter red right (Bleeding, Deep wounds) | ★ | | ✓ | ✓ | ✓ | | | |
| Fighter green left (Back up, Back up strong) | | ★ | | ★ | ✓ | ✓ | ★ | ★ |
| Fighter green right (Quick, Strike back) | | | ★ | | | | | |
| Fighter yellow left (Opening, Wide open, Inspired) | | ✓ | | | ★ | ★ | ✓ | ✓ |
| Fighter yellow right (Slowed, Worn down) | ✓ | ★ | ✓ | ✓ | | ✓ | | |
| Borin red right (Fresh, Payback) | ✓ | | ★ | | | | | |
| Borin green left (Guards all, Tireless) | | ✓ | | ✓ | ✓ | ✓ | | ★ |
| Borin green right (Braced, Unmoved) | | ✓ | ✓ | ★ | ✓ | ✓ | ✓ | |
| Borin yellow left (Shelter, Inspired) | ✓ | ★ | ★ | ✓ | ✓ | ✓ | ★ | ✓ |
| Borin yellow right (Wary enemy, Blunted) | | | ✓ | ✓ | | | | |
| Cael red right (Bright, Both hands) | ★ | | ✓ | | | ★ | ✓ | ✓ |
| Cael green left (Deep well, Just in time) | ★ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| Cael green right (Shielded, Safe) | | ✓ | ✓ | ★ | ✓ | ✓ | | |
| Cael yellow left (Lasting) | ✓ | | | ✓ | ✓ | | | |
| Cael yellow right (Dazzled, Laid bare) | | ✓ | ✓ | | ✓ | ✓ | | |
| Aldric red right (Grim, In step) | ★ | | ✓ | ★ | | ✓ | | |
| Aldric green left (Steps up, Two at once) | ✓ | ★ | | | | | | |
| Aldric green right (Shielded, Steady) | | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| Aldric yellow left (Avenged, Inspiring) | | | | ★ | ★ | | | |
| Aldric yellow right (Hesitant, Cowed) | | ✓ | ✓ | ✓ | ✓ | ✓ | ★ | ★ |

★ = a key skill in the main set. ✓ = used in a working set.

**Skills that never get their moment:**
- **Lucky and Twice lucky for Borin, Cael and Aldric.** No fight makes them good. They only matter through Opening, which belongs to the Fighter.
- **Cael's Inspired and Borin's Inspired.** They appear only in the "everyone Inspired" trap. The Fighter's deed is simply better in a Beat.
- **Worn down** gets only a supporting role. It may also overlap with Laid bare; needs checking.
- **Unmoved** can only work through Cael's three shields. Your brief suggests "Tireless and Guards all with Unmoved", but that combination is illegal for one Borin: Guards all and Tireless are green left, Unmoved is green right.

## The three to build first

1. **The one that heals itself.** The drain already exists, unused. It is the clearest answer to your simulator's finding that protective skills win most often, and it gives Cael's weak red side a real job.
2. **The armored ones.** Armor already exists (Goblin Raiders). It makes the lucky side, the weakest skill side in the game, great through Opening and Wide open. It is also the first fight of the trip, so Fight 7 can follow cheaply.
3. **The swarm.** Only existing mechanics. It is Borin's fight, and it shows players the rule that softeners don't stack, which they need to learn anyway.

## Criticism

- **Weakest fight: The Dark Hour fight.** Designing for a Dark Hour means designing for a near-loss. A Dark Hour is random, comes late, and is hard to read at three times speed. It also strains your rule that good preparation should usually win. I'd build it last, or not at all.
- **Too strong: Aldric's green.** It sits in a working set in most of my fights, as it does across your simulator's table, where it adds +12 to +23 everywhere. Consider trimming Steady or Two at once before adding fights.
- **Possibly too strong: Opening with Wide open.** Paired with the Fighter's lucky side and Cael's light, it could become the only answer to armor. Your simulator should check that the second set in Fight 6 stays close.
- **Too weak: the lucky side for everyone but the Fighter, and Inspired for everyone but the Fighter.** No fight can fix them without breaking a rule. They need a change to the skill, and that's your call, not a fight's.
- **Risk in Fight 8:** Guards all plus Tireless against a growing charge could make the late charges trivial. Or, because Borin also takes his own share of each charge, he may fall while guarding. Only the simulator can tell.
- **Overlap rule:** several of my "bad" sets rely on softeners not stacking. If the report doesn't show that clearly, players will feel cheated, not taught.

## What other games suggest

These are the developer statements that shaped the designs. Player opinion is marked separately.

- **Many answers per fight.** Mega Crit's Anthony Giovannetti told Game Developer they "wanted a wide gamut of enemies that would challenge different strategies in unique ways", so there would not be "a single dominant strategy". [gamedeveloper](https://www.gamedeveloper.com/game-platforms/road-to-the-igf-mega-crit-games-i-slay-the-spire-i-) Overhype's Dev Blog #111 (9 November 2018) said of a new perk: "It's not necessary to have the perk in order to beat the Hexe at all, but it is one possible counter." [battlebrothersgame](https://battlebrothersgame.com/dev-blog-111-psychology-resilience/)
- **Enemies give overlooked skills a reason.** In an April 2015 post in the Battle Brothers forum thread "Defense Skill Tree Discussion", Overhype's "Rap" said Fortified Mind was weak because "there are just too few enemies yet that really attack your men's resolve", and that with charm and dominate skills planned it "should end up becoming more useful in the future". The same blog cut Hold Out because it helped "only in a specific situation you want to avoid". [battlebrothersgame](https://battlebrothersgame.com/dev-blog-111-psychology-resilience/) That is a warning for skills like Back up, and why Fight 4 exists.
- **Tune, don't switch off.** Game Developer's February 2018 article "How Slay the Spire's devs use data to balance their roguelike deck-builder" reported that Mega Crit's data showed Power-heavy decks struggling against The Awakened One. So "the team reduced the rate at which the boss gained strength, while compensating with an overall damage boost". This is the reporter's summary, not a direct quote. Player opinion: some Steam players say Gremlin Nob, which punishes Skill cards, "warps the game". [steamcommunity](https://steamcommunity.com/app/646570/discussions/0/3953658299620443875) That supports your rule against fights that switch a color off.
- **Clarity and learning from losses.** Subset's Justin Ma told Rock, Paper, Shotgun in March 2018: "As a game design principle, we would sacrifice cool ideas for the sake of clarity every time." Unicorn Overlord director Takafumi Noma told GamesRadar (December 2024) that "the sheer number of variables – characters, classes, equipment, skills – could be intimidating", so they eased trial and error "by giving players the exact damage calculations ahead of time and allowing them to skip or fast-forward through battles". World of Warcraft added a Death Recap of the hits that killed you in patch 6.1 (2015). [wowpedia.fandom.com](https://wowpedia.fandom.com/wiki/Death_%28gameplay%29) [wowpedia.fandom.com](https://wowpedia.fandom.com/wiki/Death_Recap)
- **Classes worth bringing, but not required.** In Liquid's Maximum interview about Dragonflight (August 2022), Ion Hazzikostas said, in MMO-Champion's summary rather than verbatim, that "Bring the player not the class" was "too extreme". The team wants reasons to seek out a class, but no buff so strong that you need it.

Links for each source are attached separately by the citation pass.
