# HearthCraft

An offline Android game set in Middle-earth. You are the hobbit who cooks for a small company of fighters. You never fight. What you put on their plates decides whether they come home.

This is a personal, non-commercial fan project. It isn't affiliated with or endorsed by the holders of the Tolkien rights.

---

## The idea

Most fantasy games put you in the armor. This one puts you in the kitchen of the Prancing Pony.

- **The cooking is the game.** Know the land, find good ingredients, and choose the right meal for the fight ahead. The fights reward you for it.
- **The food is homey.** Every dish is a real meal with meat, berries, something from the ground and herbs.
- **The company are people.** A Captain in the mold of Aragorn, a Dwarf, an Elf, a Fighter, and you. Ordinary people doing a hard thing because someone asked and it was right.
- **Fights can turn at the last second.** Good preparation should usually win, not always win.

The first version runs from Bree to Rivendell.

---

## Where it stands

The game is being redesigned around a smaller first version. **The app doesn't match the design yet.**

- **Today:** you can gather, grow, cook, send a band to fight, and read the report. The company, the ingredients and the kitchen follow the new design. Gathering, fights and healing still use the older one.
- **What it's becoming:** [`design/master-design.md`](design/master-design.md)
- **What's next:** [`docs/roadmap.md`](docs/roadmap.md)

---

## What it will never have

- Multiplayer, trading or leaderboards
- Accounts or cloud saves
- Ads or purchases
- Anything that needs the internet

---

## Build

You need JDK 21 and the Android SDK. Point both variables at your own copies:

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export ANDROID_HOME=$HOME/Android/Sdk
./gradlew build
```

Minimum Android version: 8.0 (API 26). No Google Play Services.

Built with Kotlin, Jetpack Compose with Material 3, Room, WorkManager, Hilt and kotlinx.serialization.

---

## Tools

- **`tools/sim.sh`**: the fight simulator. It runs the game's own fight rules on the game's own data, on the command line or as a web page. Run `tools/sim.sh help`.
- **`tools/recipe-browser/`**: makes a page for looking through recipes and ingredients. Run `node tools/recipe-browser/generate.js`.

---

## License

GPL-3.0. See [LICENSE](LICENSE).

The bottom bar's round Home button, and going back to the start of a section by tapping it again, are adapted from [Idle Fantasy](https://github.com/tristinbaker/IdleFantasy) by Tristin Baker and contributors, also GPL-3.0. The big buttons on Home were inspired by its town.
