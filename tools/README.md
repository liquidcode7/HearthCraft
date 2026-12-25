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

## Data generator

`generate_data.py` reads the master spreadsheets and regenerates the game data JSON files.

```
python3 tools/generate_data.py
```

Requires: `pip install openpyxl`

### Source spreadsheets (edit these)

| File | Drives |
|------|--------|
| `tools/data/hearthcraft_ingredients.xlsx` | `app/…/data/ingredients.json` |
| `tools/data/hearthcraft_food_master.xlsx` | `app/…/data/recipes.json` |

### Before running the generator — required spreadsheet updates

These changes were made directly to the JSON and need to be back-ported
to the spreadsheets before the generator is used:

**hearthcraft_food_master.xlsx → JSON - Recipes sheet:**
- `ember_porridge` : set `tier` = 1  (was 3)
- `rangers_fare`   : set `cookLevel` = 10  (was 1)

**hearthcraft_ingredients.xlsx → JSON Schema sheet:**
- Add row for `willowherb` (used in Field and Fen Potage):
  `willowherb | Willowherb | Wildwood / Cardolan | c | forage | vit | wil | | forage | false | Tall pink herb of riverbanks...`

### Adding ingredient categories (for the recipe discovery system)

Add a `category` column to the JSON Schema sheet in `hearthcraft_ingredients.xlsx`.
Valid values: `grain  liquid  protein  vegetable  mushroom  herb  spice  fat  sweetener  binder  forage  special`

The generator picks it up automatically once the column exists.
