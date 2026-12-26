# HearthCraft Tools

## Fight simulator

`tools/sim.sh` runs the game's own fight engine on the game's own data files. The code is in `sim/`, the fight rules in `engine/`. It needs Java 21, but not the Android SDK.

```
tools/sim.sh help
tools/sim.sh list
tools/sim.sh fight wolves --food warden=goodmans_stew:fine,fighter=hedgerow_hand_pie:pristine
tools/sim.sh grid goblins --potency 65
tools/sim.sh serve
```

- **`fight`** runs one setup 1,000 times and prints the win rate, how long it takes, and what each person did.
- **`grid`** tries every way of handing out one tier's dishes. A Tier 1 grid is 256 plans of 200 fights each, and takes about half a minute. This is the main balancing tool.
- **`serve`** opens the simulator as a web page at http://localhost:8770, and prints the address for other devices on the home network. Watch one fight play out, or run 1,000. It has no password. It only reads the data files, so visitors can run fights but can't change anything.
- **Trying other numbers:** `--health`, `--drain`, `--hit`, `--hit-every` and `--armor`, or the Enemy boxes on the page. Changed values are shown the way `encounters.json` writes them, ready to copy.
- **Repeatable:** the same seed gives the same results.

**What it leaves out:** Recipe Rank, which Phase 4 removes, and the healing boost someone gets after the Houses of Healing. Everyone in the band is the same level here, while in the app each person levels separately. Sending something at the break isn't there yet because the game has no break until Phase 6c.

### When the fight rules change

`GoldenFightsTest` replays 512 recorded fights and fails if any of them plays out differently. If you didn't mean to change the rules, it found a bug. If you did, the failure message says where the new recording is. Copy it over `engine/src/test/resources/golden/fights.txt`.

## The economy: `economy.py`

`python3 tools/economy.py` plays Bree-land from start to finish 400 times and prints how many visits it takes to reach each level, how much gets cooked, and what's left over. Use it before changing XP, how much a stop brings home, or what the garden grows. The top of the file says what it assumes.

## The test app

`./gradlew installPlaytest` puts a second app on the phone called HearthCraft Test. It starts ready for the Wolf-Master: company level 7, cook level 5, Mira as the Fighter, every Bree-land dish known, and 20 Fine plates of each. It has its own save, so the real game isn't touched.

- **Heal everyone:** close the app fully and open it again.
- **Start over:** clear its storage in Android's app settings.

The save is written by `app/src/playtest/`. Nothing in there goes into the real game.
