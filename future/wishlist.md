# HearthCraft — Wishlist

> Ideas and deferred features. Add freely.
>
> Most of these were written before the December 2026 redesign and use its old names and systems. Check an idea against `design/master-design.md` before building on it.

---

## Gameplay Systems

- **Asked for by Wes, 28 December 2026. Nothing about them is decided yet:**
  - A skill tree for the cook. If it cuts cooking time by enough, careful cooking could start at 45 minutes instead of 30 (Wes, 30 December 2026).
  - Burgling, at some point.
  - A look at the cooking times, which Wes finds too long.

- **Special dishes (Wes, 27 December 2026)** — ideas for later, once food gives flat boosts:
  - A rare dish with a flat boost and a small percentage on top.
  - A dish that gives back a little health all through the fight. This goes against a DECIDED rule:
    food never heals during a fight.
  - A dish that gives back mana all through the fight. Today mana never comes back during one.
  - A dish that makes someone hit harder the longer the fight goes, while they take more and more
    physical damage.
  - A dish that trades one stat for another, such as giving up all their Might for as much Agility
    as possible.

- **Achievements** — discrete milestone rewards (XP, resources, money) for meaningful first-time and
  cumulative accomplishments. Examples: "First Pristine Harvest," "Fed the band three wins in a row,"
  "Mastered your first recipe." Fits the design identity: reinforces the same spike XP moments the
  pacing system already rewards. Build once the core loop is tested — the XP and
  resource reward infrastructure will already exist.

- **Member inspection screen** — tap a member to open a full detail panel: large
  name and role header, personality blurb and flavor text, colored stat bars
  (green for Vitality, red for wounds, blue for Might, etc.) in a proper RPG
  display, wound history, and eventually a small character portrait or icon.
  The stats exist — they just aren't shown beautifully yet. This is the screen
  that makes the band feel alive.

- **Band management as a second pillar** — the game currently has deep
  player-side systems (gathering, cooking, provisioning) but a thin band
  side (pick food, send, wait). Band management needs equal weight:
  mission-specific member selection (choose who goes, not just what they
  eat), recruiting to replace losses, member training and growth arcs,
  equipment that complements provisioning, and inter-member dynamics.
  The vision: two interlocking halves — the hearth and the company.

- **Alchemy** — full parallel crafting track. Takes unusual inputs
  (minerals, foraged oddities, mission components), produces special
  ingredients and eventually potions. Low levels: infusions and enhancers.
  High levels: potions that unlock unusual mission types the band couldn't
  otherwise attempt.

- **Elite and rare ingredient tiers** — high-level gathering unlocks
  ingredients not available any other way. Maxed gardener grows things
  that can't be found in the wild. Maxed forager finds things that can't
  be cultivated.

- **Crafting level design** — the cooking and gathering level curves, tier
  breakpoints, and maximum level are not yet fully designed. Currently the
  highest recipe requires level 12 and the XP formula has no hard ceiling.
  Needs a complete design pass: how many levels total, what each tier boundary
  means, what the Grandmaster ceiling feels like, and how the curve paces
  across the full game. Should be done before adding significant new recipes.

- **Squad level system** — a band needs a meaningful combat level metric: a
  single number (or progression) reflecting how seasoned the band is through
  missions survived, members grown, hard fights endured. Currently the second
  band unlock uses cooking level alone as a proxy. The full design should define
  what "squad level" means, how it is calculated from member stats and mission
  history, how it is displayed, and how it gates the second band unlock and
  eventually the Ettenmoors readiness check. Should combine with cooking level
  for the final unlock condition.

- **Lesser rings** — at very high crafting level, the player can discover
  or forge lesser rings that grant singular, meaningful bonuses to the
  band member who wears one. Not a general stat boost — one unusual
  effect each. A nod to Tolkien's ring lore, and a long-term reward for
  players who have mastered the craft.

- **Cooking skill trees** — specialization paths (Baking, Pastry, Knife
  Work, etc.) that gate recipe categories. Evaluate once the base loop is solid — does it create demand for this?

- **Band member storylines** — named members with personal arcs that
  unfold over time. Missions tied to specific members. Relationship depth
  beyond mechanical quirks.

- **Band member replacement** — mechanic for replacing lost members.
  New members arrive through missions or reputation, not automatically.

- **Training missions** — but only if they feed back into what the player
  provides. Band member growth should come from better provisioning,
  not independent training.

- **Multiple band relationships** — reputation with bands beyond your
  own. Other bands hear about your work. Competing demands on your time
  and supplies.

- **Potions and unusual mission types** — high-level Alchemy unlocks
  mission types food alone cannot enable.

- **Money as a resource** — currently collected but not spent. Future:
  buy rare ingredients, upgrade equipment, pay for information.

- **Kitchen upgrades** — workspace improvements that affect session
  efficiency or unlock new recipe categories.

- **Pantry freshness and decay** — ingredients and prepared food have
  a shelf life. Adds urgency and planning without artificial energy
  systems.

- **Additional bands** — Norse warband (Tundra), Hedge witch coven
  (Swamp), Dark elf house (Volcanic), Halfling militia (Plains/luck).
  Halflings would be the natural luck band — their missions are things
  like "borrow mushrooms," "pickpocket big folk," "pipeweed tending,"
  and "second breakfast." The player character, who also never fights,
  is basically a Hobbit. There is something to this.

## Recipe Discovery and Alchemy

- **Alchemy discovery system** — does Alchemy have its own combinatorial
  discovery mechanic, or are recipes level-gated (unlock at tier N)? The cooking
  discovery system and the Alchemy discovery system may diverge here. Decide
  before building either.

---

## Fate Balance — Shadow as the Missing Counterweight

**The problem:** Fate's two live mechanics (spike evasion at `Fat × 0.004`, Inspiration
rate boost at `base + Fat × 0.003`) are strong enough in isolation to shift encounter
win rates by ~12 percentage points across food levels. Neekerbreekers at FL1 moved from
27% → 40% after Fate was added. Attempts to compensate by tweaking enemy drain values
revealed a deeper design mismatch: drain is deterministic (constant HP/s pressure), but
Fate is stochastic (probabilistic near-misses and Inspiration triggers). Cancelling a
probabilistic mechanic with an arithmetic offset works in aggregate but feels wrong in
play — you end up fighting a floating bubble with a sledgehammer.

**Why it was accepted:** Neekerbreekers has no Shadow, so Fate runs unchecked there.
That's correct for an early no-magic encounter — lucky near-misses and the occasional
Inspiration should make early fights feel survivable and miraculous. The 27% baseline was
a pre-Fate artifact. 40% with Fate active is the new locked reality for this encounter.

**The designed fix that isn't built yet:** Shadow was always intended as Fate's
counterbalance. Shadow drains Will and Fate toward a floor over time. In a Shadow
encounter, a high-Fate party starts lucky but gets progressively less lucky as the
Shadow deepens — evasion chances drop, Inspiration trigger rates drop. The player
counterplays with Radiance food to raise the drain floor. This creates the right
stochastic tension: Fate vs Shadow is a race between fortune and darkness, not
a fixed offset.

**What needs to happen before the combat system ships:**
1. Validate that Shadow encounters (Mirkwood, Moria, Morgul-vale) produce win rates
   that match the pre-Fate baseline at their intended food levels — specifically, that
   Shadow suppresses Fate enough to restore the difficulty curve at higher rungs.
2. If Shadow suppression is insufficient, tune the Shadow drain rate (`SHADOW_RATE`)
   or the Fate coefficients — but tune them together as a pair, not independently.
3. Do not retune Fate coefficients in isolation for no-Shadow encounters. Neekerbreekers
   is the wrong test bed for Fate balance.

**Locked encounter baselines (post-stat-bonuses, role-matched food, no Shadow):**
- Neekerbreekers FL1=47%, FL2=79%, FL3=99%, FL4=~100%
- Wolves in the Chetwood: not yet re-validated post-stat-bonuses (validate before combat system ships)

---

## Combat System (Simulator)

- **The 5th role (melee DPS)** — slot reserved in the sim and Mechanics Reference.
  Needs full design before the Campaign combat system is built. Key questions:
  party-of-5 vs field-4-from-roster; its mechanical identity vs the Might Hunter;
  name, template member, and what its Inspiration is.

- **Black Arrow IP review** — the Hunter Inspiration "Black Arrow" is direct
  Tolkien coinage. Needs review before public ship to confirm it falls under fair
  use or needs a rename.

- **Test: armor must not reduce magic damage** — an engine test that fights an enemy with high
  armor (e.g. 80%) and checks that the Keeper does just as much damage as with none.

- **Magic mitigation (`magMit %`)** — a `magMit %` on the enemy (parallel to `physMit %`) that
  resists magic damage. Currently the Keeper's Will-based attacks bypass armor entirely,
  which is correct at Rung 0 but may become unbalanced as magic damage scales at higher
  rungs or with stronger Keepers. When magic DPS starts outpacing physical in the sim's
  "damage mitigated vs. magic bypass" chart, introduce a `magMit` slider and a
  corresponding party counter (Radiance is the natural candidate, or a dedicated
  Spirit-penetration stat). Design the counter before adding the mitigation so the
  provisioner always has an answer.

---

## Infrastructure

- **Forgejo migration** — move repo from GitHub to self-hosted Forgejo
  when convenient. Trivial git remote swap, no rush.

---

## Combat Role Subtype Design

**Melee vs. ranged DPS by faction.** Different bands will have the Hunter role
filled by either a melee striker or a ranged archer, and this distinction will
need mechanical locking before combat is built. Questions to resolve:
- Does melee DPS scale differently than ranged? (e.g., melee = higher Might coefficient; ranged = Agility-dominant as now)
- Are there enemy types that resist ranged or melee differently?
- Does the Hunter flavor slider (`hunterA` vs `hunterM`) become a melee/ranged flag instead of just a stat weight?
- How does this interact with armor penetration? (ranged = Agi pen; melee = Mig pen?)

Decision must be locked before the first battleground roster is designed.
Each band's DPS member identity (melee vs. ranged) should be canonical in `design/characters.md`.

---

---

## Racial Affinities (design stalled)

**Status: unresolved. Multiple directions explored and rejected. Captured so we
don't re-pitch them.**

**Settled groundwork:**
- Base stats are (tentatively) race-blind. Might is Might for a dwarf or an
  elf. Leaning no to racial base-stat differences, consistent with "greatness
  is made not born." Not finalized.
- No XP bonuses — rejected: a progression multiplier is just delayed raw power
  and punishes fielding the "slow" race.

**Directions explored and REJECTED (do not re-pitch these):**
- Situational affinities (regional sourcing grade, food affinity, hazard
  resistance by race) — the whole affinity family. Didn't land.
- The "unique verb" model (delve / commune / slip / treat-with) — race as a
  content key. Rejected.
- Emotional / aftermath traits (how a race handles loss, fear, scars). Rejected.
- Rules-rewriting traits (alt resource loops, Stellaris-style).
- Passive unique-output economies (a dwarf hold producing a good only they make).
- Social/reaction systems (NPCs price or treat you differently by race).
- Identity-by-restriction (what a race can't do).
- World-state traits (night/season/stone-keyed bonuses).

**Direction not yet written into the design doc — worth revisiting:**
Express racial identity through existing systems:
- *Regional sourcing affinity:* each race pulls better grade/character from
  matching terrain (dwarves in the deep, elves in woodland/night-blooming,
  wardens in trackless wild). Plugs into SWG-style quality; rewards using the
  right band for the right region.
- *Food affinity:* a band eats best from its own culinary tradition — makes
  band-regional ingredient flavors mechanically matter.
- *Hazard resistance as character:* dwarves shrug off dark/deep, elves resist
  cold/dread, wardens endure the wild. "Who is the right band to send where."

Guard: keep these as *affinities that suggest the right tool for a region*,
not raw power that makes one band strictly better.

**Open bonus questions:**
- Bonuses on bands/fighters (combat-side) vs the Hearthwright (gathering-side)
  vs both?
- Fixed trait vs *growable* (a dwarf band that gets better in the deep the more
  they fight there — fits "greatness is made not born" but more complex)?
- The Hearthwright is a hobbit — hobbits have their own racial character too
  (homely, lucky, hardy, unobtrusive). Relevant to gathering/burgling design.

---

## Inspiration Stat-Scaling (optional knob — not decided)

An optional variant for Black Arrow and Bullroarer's Five-Iron: let the resolve
chunk scale modestly with the driving stat (higher Might → harder Bullroarer;
higher Agility/Fate → deeper Black Arrow), capped so a maxed stat lands at
~18–20%. Keeps the inspiration "earned through provisioning" rather than purely
random. Decide when the Inspiration system is tuned in the sim.

---

## Encounter Ladder Placement vs. the Eastward Journey

**Open thread raised by the three-era narrative structure.**

The current sim encounter placement is a placeholder. Goblin-town at recLevel
5 puts armored goblins in era 1 (western Eriador), but Goblin-town is deep in
the High Pass of the Misty Mountains — logically a post-Rivendell, post-hinge
destination. Placing it at level 5 is almost certainly too early given the
geography.

Before the campaign encounter ladder is locked:
- Map each encounter to its era (1 = Eriador pre-Rivendell, 2 = east of
  mountains) and verify the placement is geographically defensible.
- Goblin-town should sit in era 2 (post-hinge), probably recLevel 8–10 or later.
- The era 1 armored-enemy rung (Rung 1, "pierce armor?") needs a different
  teacher foe — likely mailed Men of Bree-land's fringe, hill-men, or the
  wolves of the Chetwood being the natural Rung 0/1 bridge.
- The three-era structure and the encounter ladder must be designed together,
  not independently.

---

## Battlegrounds rules

These rules must be honored when the Battlegrounds endgame mode is eventually built.

- **Member growth must route through the player.** Stats, strength, and
  capability must improve because of what the player provides (better food,
  alchemical enhancement, gear) — never through members training independently.
  The whole game is that the band is nothing without you. Any mechanic that lets
  members become self-sufficient breaks the identity.

- **Provisioning as sustain, not a pre-battle buff.** In Battlegrounds, food
  is consumed continuously over hours — you stock a supply train, not one dish.
  This is the connective tissue between the provisioning game and the raid RPG.
  Do not dilute it into a simpler pre-battle buff model when the time comes.

Full Battlegrounds design: `design/battlegrounds.md` and `design/battlegrounds-rpg.md`

---

## Beekeeping Expansion

- **Multiple hive types** — different bee species produce different honey varieties.
  Each hive type is unlocked at a higher gathering level and produces a rarer honey:
  - Common hive (level 1) → `forest_honey` *(already built)*
  - Field hive (level ~5?) → `field_honey` (clover bees, Bree-land)
  - Heather hive (level ~10?) → `heather_honey` (moorland bees)
  - Stone hive (level ~15?) → `stone_honey` (cave bees, rare — Undermarch specialty)
  - Royal jelly and rare cultivars at higher tiers per `design/design.md`
  Needs a design session before building: hive crafting, slot count, unlock gating,
  whether hive type is a separate entity or a slot configuration.

- **Hive label rename** — current "Plant" button on the hive slot reads oddly
  (Plant a hive?). Rename to "Tend" or "Start" in a future polish pass.

## Dead PlayerState columns to drop on the next schema bump
`hasSeenExperimentHint` and `hasSeenFoodStructureHints` on `PlayerState` are now unused
dead columns — the Discover-tab experiment mechanic and its `FoodHintsCard` hint were both
removed (04 Jul 2026 audit), taking their only readers/writers with them. The columns still
exist (defaulting `false`, never touched) because dropping them requires a real Room
migration in this project, and
that wasn't worth doing for two dead booleans in isolation. Batch dropping both columns into
the next migration that already needs a schema version bump for something else. While in
there, also delete `PlayerRepository.markHintsSeen()` and `markExperimentHintSeen()` —
both are now dead code too (zero callers), left in place alongside the columns they write.

## Pantry access from more screens
The Pantry button is now always visible in the Kitchen Recipes tab, but the player might want to check their pantry from other places (e.g. Missions screen when deciding what to cook, Band screen). Add a Pantry shortcut to at least one more logical access point in a future session.

## Inspiration names for Undermarch and Mithlost
Greycloaks inspiration names are settled (Session 48 design):
- Keeper: **Hands of Healing**
- Warden: **The Horn of Gondor**
- Hunter: **Black Arrow**
- Captain: **Wrath, Ruin, and the Red Dawn**

Wes will name the Undermarch (dwarf) and Mithlost (elf) equivalents himself.
The mechanics are identical per role regardless of band — only the displayed name and flavor text differ.
Once named, add per-band entries to `design/combat-model.md` and update `BandScreen.roleAbility()` to return the correct name based on `bandId`.

## Fight ideas set aside, 25 December 2026
Tested in a throwaway copy of the simulator, 256 meal plans each. Wes chose to leave the fights
alone, build gathering, and play before going back to any of this. The Light of the Eldar was tested with these and is staying:
it's in section 3 of the design doc.

- **Quarter-Will healing.** Three quarters of the Keeper's healing from skill, one quarter from fed
  Will. His meal stops deciding fights, but then no single meal matters much.
- **The charge.** Enough damage in time breaks a big blow on everyone. Very touchy: slightly too hard
  and only one plan wins.
- **The hunted.** The pack goes for one person for 20 seconds. It barely changed the best meals.
- **Stew that softens hits, and no dodge from Agility.** Helps a little. Main stat still wins.
- **Each fight tests one stat, and everyone's counts.** Not tested.
- **What they all showed:** feeding everyone their main stat wins almost everywhere, because a meal
  only raises a number and each person has one or two that matter.

## Pinned by Wes, 25 December 2026: redesign cooking and recipe discovery

Nothing here is decided. Wes thinks cooking, discovery and how recipes are handled need a redesign, and put it on hold.

- **The problem:** every meal uses the same four ingredients, so the only real choice is a stat. Discovery is four riddles and then it's over. A staple only matters until its dish is found.
- **Claude's suggestion:** every lead and staple makes a real dish, 16 in all. What you cook decides the stat, and how you cook it decides how it helps in a fight. Plain suppers go away. Clues come from guests at the Pony. It needs new fight effects and a rebalance of all six Bree-land fights.
- **The cheaper option:** keep the four dishes, and learn them from guests, places and wins instead of riddles.

- **More to do at each place (Wes, 26 December 2026)**: Wes feels each location needs more than gathering. Not designed yet.
- **Upgrade the base (Wes, 26 December 2026)**: the kitchen upgrade should be part of building up the whole base. Wes also wants bigger culinary upgrades, and to talk through what each one gives. Wes asked to be reminded.
- **A base that gets built up piece by piece (Wes, 26 December 2026)**: more upgrades and more choices. The player pays people to build them, with no building materials to collect (Wes). The ale cellar is built. Pipe-weed beds and something to age the leaf in are built too, not given. Not designed yet.
  - **Separate unlocks, not one bundle (Wes):** some chores are fine, because the game is meant to take time and each unlock is its own reward.
  - **A regular order for ale at the Pony (Wes)**, now that the competition is built. Rare ale recipes turn up while exploring.
  - **Pipe-weed gets unlocked (Wes)**, by finding the leaf while out gathering or exploring. Leaves should be rare.
  - **A place shows when there's still something there to find (Wes)**, so nobody stops going and misses it.
- **Quick cooking has no point yet (Wes, 26 December 2026)**: Wes always cooks with care. Maybe someone who has mastered a dish can turn out Pristine quickly.
- **More pipe-weed (Wes, 26 December 2026)**: the first two leaves and the ale cask are built. Ideas for later regions: Longbottom Leaf, for XP or for giving the Keeper his strength back slowly in long fights, and Southern Star for inspiration. More jars could be an upgrade.
- **More for athelas to do (27 December 2026)**: set aside to keep athelas meals simple. None of it is tested.
  - Each treated dish has a small effect from its own herb: sage against steady drains, rosemary to wake sooner, caraway for more health back at the fire, thyme for stronger healing.
  - At a higher healing level, a second herb of the player's choice.
  - Athelas steeped in hot water at the fire, which helps everyone a little.
- **Several fights in one trip as its own kind of combat (Wes, 27 December 2026)**: places like the Barrow-downs could have their own reward track. Wes wants to talk about it later. Nothing is designed.
- **A look for each place like that (Wes, 27 December 2026)**: the barrows are darker, foggier and icy while the company is inside. A first version is in Barrow-downs Test, on the branch `barrow-test`.
- **Inspirations a little more often (Wes, 27 December 2026)**: Wes loves them. Tested at 1.25 times as likely in the three fights with Fine food: the right plans gain 1 to 3 points, and lazy ones 0 to 6. The right plan against the Wolves would see one in 44% of fights, up from 38%. Not decided.
- **After the goblins, the Forsaken Inn becomes the hub of the Lone-lands (Wes, 28 December 2026)**: it takes the place of the Prancing Pony there (built the same day). Once the innkeeper approves of them, they can set up a proper camp, with garden fields for growing what they've been gathering in the Lone-lands.
- **Hidden places and secret ingredients in the Lone-lands too (Wes, 28 December 2026)**, for people who've been there long enough, as in Bree-land.
- **Pipe-weed might only grow in Bree-land (Wes, 28 December 2026)**, so they'd go back there to stock up. Wes worries it could be annoying, and thinks bigger jars would make it fine. Not decided.
- **Ale needs another look (Wes, 28 December 2026)**: Wes never got it sorted. It was dictated as "the AL thing", so ale is a guess until Wes says so.
- **A better picture of the house (Wes, 28 December 2026)**: Wes loves that the house changes as you build. But it doesn't look right for the time of The Lord of the Rings, some of the pieces look clearly AI-made, and they seem placed haphazardly. One idea is finer pixel art on a grid, where the player puts each thing where they want it. Not decided.
- **Building materials (Wes, 28 December 2026)**: Wes asked whether building should cost things like stone and wood, not only gold. On 26 December they had decided there'd be no materials to carry, and the player pays people to build. Asked again on 30 December 2026, not answered yet.
- **A fusion capstone (Wes, 29 December 2026)**: someone who fills two colors gets one extra buff that mixes them, like an orange one for red and yellow. Wes said it's for later. A full color costs four points and they have eight at level 18, so two full colors is exactly everything they've got. Three pairs for four people is twelve new skills.
  - **Claude's worry:** if it's strong, filling two colors is always right, and spreading points over three stops being a choice.

## Healing and the Houses of Healing

Wes, 29 December 2026: the Houses don't really have a place right now, and need some deeper thinking. Nothing changes until Wes has done that.

What's known so far:

- Nobody ever falls five times. The company loses first, and Cael only gets people up three times. In 15,000 test fights it happened about 6 times, all against the Rhudaur Men. So the poultice has almost no use.
- In a lost fight, whoever fell most usually fell two or three times.
- One idea from Claude, not agreed: drop the five falls rule, and let a poultice end anyone's rest right away. It would replace the older idea of a poultice halving a rest.
- Lowering five to three would leave someone stuck without a poultice after 25 to 67 of every 100 losses, depending on the fight.
- The healing level still doesn't do anything.

- **Runic carving (Wes, 29 and 30 December 2026).** Runes for special effects. How they're found and carved is settled in `design/rivendell.md`. Not built yet.
  - Someone has to carve them, in places like Rivendell (Wes).
  - It waits for Rivendell. Nobody carves a simpler rune before then (Wes, 30 December 2026).
  - It's expensive, but not crazy expensive (Wes).
  - Mostly offensive (Wes).
  - The runes come from the hidden places, and a carving uses one up. See "Runes for carving" in section 9 of `design/master-design.md` (proposed).
  - Claude's ideas, not agreed: one rune to a relic, and each does something unusual instead of a flat damage bonus. Cael's "Barrow runes" would need another name.

- **New relics in the Trollshaws (Wes, 30 December 2026).** Weathertop doesn't give any. Not designed yet.
