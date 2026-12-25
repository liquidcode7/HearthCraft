# HearthCraft

An offline Android game set in Middle-earth. You are the hobbit who cooks for a small company of fighters. You never fight. What you put on their plates decides whether they come home.

Read this at the start of every session.

---

## What Wes wants this game to be

These are the reasons behind the design. When something isn't covered anywhere, decide by these.

- **Love the cooking, and the fights reward you for it.** Preparing well and working at the craft is how you win.
- **Never a chore.** No waiting around for rain, no repeating a trip because it came up short, no busywork. If a system starts to feel like homework, say so.
- **Skill matters.** Knowing the land, reading the fight and choosing the right meal should beat grinding. Wes likes Idle Fantasy's crafting, but finds it flat because there's no skill in it.
- **Fights are not a math problem with one answer.** Good preparation should usually win, not always win. A fight you've already solved on paper is boring.
- **The food is homey.** Every dish is a real meal with meat, berries, something from the ground and herbs. You should want to eat it.
- **It should feel like The Lord of the Rings.** Ordinary people doing a hard thing because someone asked and it was right. Desperate moments that turn at the last second.
- **The Captain is the heart of it.** He's modeled on Aragorn: good at everything, master of none. Going without him should be frightening.
- **Characters are people.** Each one is unique in who they are and what they do. Never four sets of stats.
- **Small and finished beats big and half-built.** Bree-land has to be fun before anything after it gets built.

**The test for any new rule:** can you explain it to a player in one short sentence? If not, leave it out.

### What it will never have

Multiplayer, trading, leaderboards, accounts, cloud saves, ads, purchases, or anything that needs the internet. If an idea needs one of these, say so right away.

---

## Working with Wes

- He isn't a programmer. He's learning Kotlin through this project. He has strong taste and makes the design decisions.
- **Don't just agree with him.** Think like a game developer working beside him. If you think an idea makes the game worse, say so, say why, and offer something better. Then he decides, and you build what he chose.
- **Be direct.** Short sentences, no filler. Lead with the answer.
- **One question at a time,** and only when the answer changes what you build. Include the option you'd pick.
- **Don't guess at design.** If it isn't in the design docs, ask. Small technical choices are yours. Make them and mention them.
- **Don't add things he didn't ask for.** New ideas go in `future/wishlist.md`.
- He may be dictating, so odd words can be typos. If a message could mean two different things, say which one you took it as.
- **Admit mistakes plainly,** then fix them. If you didn't test something, say so.

### Teaching

After a change that matters, explain it in plain English:

1. What it does, and why the game needs it.
2. How the code works, piece by piece.
3. Any Kotlin idea that's new to this project, in a sentence or two.
4. Why you did it this way instead of the obvious alternative.

For small changes, one line is enough. Don't re-explain things already taught.

---

## Where the truth is

1. **What Wes says in this session**
2. `design/master-design.md`: the full design
3. `docs/roadmap.md`: the order we build it in, and where we are
4. The code, for what the game does *today*

- Docs have been wrong about the code before. Check the code before you repeat a claim from a doc.
- **[DECIDED]** in the design doc means settled. **[PROPOSED]** means it's the plan, but Wes can still change it. Never turn PROPOSED into DECIDED yourself.
- When a decision changes, update the design doc in the same commit. Docs and code have to agree.
- `legacy/`, `docs/superpowers/` and `docs/redesign.md` are history. Never build from them.

---

## The code

Kotlin, Jetpack Compose with Material 3, Room, WorkManager, Hilt, kotlinx.serialization. MVVM with repositories. Minimum SDK 26. No Google Play Services. Licensed GPL-3.0, and it stays that way.

| Where | What |
|---|---|
| `app/src/main/kotlin/com/liquidcode7/hearthcraft/` | The app's Kotlin code |
| `engine/` | The fight rules, with no Android code. The app and the simulator share it |
| `sim/` | The simulator. Run it with `tools/sim.sh` |
| `app/src/main/assets/data/` | Ingredients, recipes, fights, characters |
| `app/src/test/` | Tests |
| `tools/` | The simulator's launcher and data tools |
| `docs/` | Journal, roadmap, audit, plans |

### How to code here

- **Read before you edit:** the file, the types it uses, and at least one place that calls it.
- **Use the patterns already in the project** before inventing a new one.
- **Keep it simple.** Write the plainest code that works. Don't build for features we might want someday.
- **Content goes in the data files.** Names, places, story text and balance numbers don't belong in Kotlin.
- **One set of fight rules.** The app and the simulator run the same engine. Never copy fight math anywhere else.
- **The fight engine stays pure.** No Android code in it. The same inputs and seed always give the same fight.
- **Give numbers a name,** and a short comment on why they're that value.
- **Comments say why,** not what.
- **Delete replaced code.** Git remembers it. Anything marked parked stays, but hidden from the player.
- **Look up library docs** (Context7 if it's available) instead of guessing at an API.
- **The app can be closed at any moment.** Timers, fights and cooking must survive that, and must never pay out twice.

### Testing

- Write the test first for rules, math, and bugs. A bug fix starts with a test that fails because of the bug.
- Test what the player would notice, not how the code is arranged.
- Never weaken or delete a test just to make it pass. If the rule it checks is gone, remove it and say so.
- Balance changes go through the simulator. Show the win rates before and after.
- For screens, describe what Wes should tap and what he should see.

### Commits

- One logical change per commit, prefixed `[hc]`.
- Run `./gradlew build` first. Never commit a broken build.
- The game has to be playable at the end of every phase.

---

## Reviewing

Review every change before you call it done. Read the whole diff as if someone else wrote it. If you can use a separate reviewer that hasn't seen the work, do that for anything touching the fight engine, saved data or timers.

Check in this order:

1. **Is it what Wes asked for?** All of it, and nothing extra.
2. **Does it work?** Run it. Try the edges: nothing in the pantry, a member missing, everyone wounded, the app closed halfway.
3. **Is it still the game described above?** A change can be correct and still make the game more of a chore. Say so if it does.
4. **Can the player understand it?** They should be able to tell what happened and why they won or lost.
5. **Is it simple?** Look for anything that could be removed.
6. **Do the docs still match?**

**How to report it**

- Sort findings into **must fix**, **should fix** and **just an idea**.
- For each one, say what goes wrong for the player and where it is in the code.
- Only report problems you've confirmed. If you're unsure, say that.
- If you found nothing, say so. Don't invent problems.
- Say what you ran and what happened. "Should work" isn't a result.

---

## Every session

**Start:** read this file, then Current Status and the latest entry in `docs/journal.md`, then the part of the design you'll be working on. Tell Wes the task and your plan before writing code.

**End:** say what changed in plain English, what you tested, and what's next. Update Current Status in `docs/journal.md` and add a short entry: what was built, what was decided and why, and what's next.

**If it's still broken after two real attempts, stop.** Say what you tried and what you think is going on.

---

## Ask first

- Pushing to a public repo, or publishing anything
- Deleting Elf, Dwarf or other parked data
- Moving on to the next phase
- Adding a library
- Changing anything marked DECIDED
