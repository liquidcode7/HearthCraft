#!/usr/bin/env python3
"""Plays Bree-land start to finish many times, by the clock, to see how long everything takes.

Run it with: python3 tools/economy.py

A player looks at the game when a timer is up and they have it open. Each look, they bring
in whatever is ready and start everything again: a day out, the pots, the beds and a fight.

What it assumes, so don't trust it for exact numbers:
- A day out always has three stops. The first explores until there's nothing left to find. The
  rest go for whatever they're shortest of, and so does the garden.
- Gold goes on the house first, then the second fire, then beds, then the kitchen.
- One pipe-weed bed always grows Old Toby, and they smoke it as soon as there is any.
- Every barrel always has plain ale in it, brewed cool with their best yeast, and nothing is kept for the tap. It goes to the competition, or is sold, once it's
  as good as it gets. They never go looking for yeast on purpose. Once the Wolf-Master is beaten they feed the barn-raising
  with whatever they have past the next fight's four meals, and that gives them the best yeast. Rounds are shared after a win while they last.
- They cook with care, whichever dish they have the fewest meals of, and what the guest wants if they can.
- They take the hardest fight they have an even chance in, with a good plan for the plates but
  not the best one.
- A win costs everyone the 10 minute rest and a loss the 30 minute one. Some losses cost more.

"Done" is what Wes calls finishing Bree-land: the Wolf-Master is beaten, the cooking level is
at its top, the kitchen is built, and they win against him 3 times in 4.

The food, the land, the garden and the cooking rules are read from the game's own files.
The numbers under THE GAME are copies. If you change one in the game, change it here too.
"""
import json
import random
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
from statistics import median

DATA = Path(__file__).parent.parent / "app/src/main/assets/data"


def read(name):
    return json.loads((DATA / f"{name}.json").read_text())


LEAF, ALE = read("pipeweed"), read("ale")
BARN = next(e for e in read("errands") if e.get("yeastId"))
BARN_GRADE = ["CRUDE", "COMMON", "FINE", "SUPERB", "PRISTINE"].index(BARN["minGrade"])
LAND, GARDEN, COOKING, PONY = read("land"), read("garden"), read("cooking"), read("inns")[0]
TOP_LEVEL = COOKING["levelsPerLand"]     # Bree-land's food has nothing to teach past this
PRICES = {build["id"]: build["price"] for build in read("house")["builds"]}
GROWS = {i["id"] for i in read("ingredients") if i.get("cultivatable")}
PLACES = {p["id"]: p for p in LAND["places"] if not p.get("opensWith")}   # the ones exploring finds
DISHES = {r["id"]: {i["id"]: i["qty"] for i in r["ingredients"]} for r in read("recipes") if r["class"] == "food" and not r.get("fromLevel")}
STARTER = {i["id"]: i["qty"] for i in read("starter_inventory")["greycloaks"]}
QUALITIES = ["CRUDE", "COMMON", "FINE", "SUPERB", "PRISTINE"]
COMMON, FINE, SUPERB, PRISTINE = 1, 2, 3, 4

# --- THE GAME (PlayerRepository.kt, CombatLeveling.kt, Recipe.kt, EncounterWorker.kt) ---
FIGHT_LEVEL_COST, SLOW_CURVE, XP_FIGHT_WIN = 20, 1.35, 30     # gathering levels cost the same
XP_GATHER_STOP, XP_GATHER_DISCOVERY = 10, 20
FIGHT_MINUTES = 4           # about 11 to 15 minutes, played at three times speed
WOUND_MINUTES = 30
REST_AFTER_WIN = 10         # nearly everyone picks up a wound, even in a win

# Chances to win, from Common to Pristine, by level, measured with the simulator on 27 December
# 2026 with flat food: five plans that beat about 9 in 10 others. `tools/sim.sh grid` ranks the
# plans. Past the last level, use the last.
WIN_CHANCE = {
    "greycloaks_neekerbreekers": {1: (53, 76, 95, 99), 2: (61, 82, 96, 100)},
    "greycloaks_wolves": {3: (29, 43, 70, 89), 4: (37, 58, 83, 95), 5: (52, 71, 91, 97), 6: (69, 86, 97, 99)},
    "greycloaks_wolf_master": {7: (25, 40, 57, 71), 8: (36, 54, 67, 80), 9: (50, 63, 78, 88), 10: (65, 74, 86, 94)},
}

FIGHTS = {e["id"]: e for e in read("encounters") if e["id"] in WIN_CHANCE}      # Bree-land's three

# --- THE PLAYER ---
MEALS_TO_KEEP = 8           # two fights' worth. The rest go to the Pony
WORTH_TRYING, RELIABLE = 0.5, 0.75
PLAYTHROUGHS = 200
DAY = 24 * 60
LONGEST = 60 * DAY


def sittings(count, minutes, first=8, last=22):
    """When the game is open, in minutes of the day, spread evenly over the waking hours."""
    gap = (last - first) * 60 / max(count - 1, 1)
    return [(first * 60 + round(i * gap), first * 60 + round(i * gap) + minutes) for i in range(count)]


HABITS = {
    "3 sittings of 10 min": sittings(3, 10),
    "5 sittings of 10 min": sittings(5, 10),
    "10 sittings of 5 min": sittings(10, 5),
    "Every half hour": sittings(29, 5),
    "2 hours each evening": [(19 * 60, 21 * 60)],
    "Never puts it down": [(0, DAY)],
}


def next_look(when, habit):
    """The first moment from [when] on that the game is open."""
    day, minute = divmod(when, DAY)
    for start, end in habit:
        if minute <= end:
            return day * DAY + max(minute, start)
    return (day + 1) * DAY + habit[0][0]


def level(xp):
    reached = 1
    while xp >= round(FIGHT_LEVEL_COST * reached ** SLOW_CURVE):
        xp -= round(FIGHT_LEVEL_COST * reached ** SLOW_CURVE)
        reached += 1
    return reached


def win_chance(fight, company, plates):
    by_level = WIN_CHANCE[fight]
    row = by_level[min(company, max(by_level))]
    return sum(row[max(q, COMMON) - COMMON] for q in plates) / len(plates) / 100


def cooking_level(xp):
    reached = 1
    while reached < TOP_LEVEL and xp >= round(COOKING["firstLevelXp"] * reached ** COOKING["levelCurve"]):
        xp -= round(COOKING["firstLevelXp"] * reached ** COOKING["levelCurve"])
        reached += 1
    return reached


def cook(rng, xp, care, kitchen):
    """The same sums as Cooking.kt."""
    skill = cooking_level(xp) * COOKING["perLevel"] + (COOKING["care"] if care else 0) + (COOKING["kitchen"] if kitchen else 0)
    roll, quality = rng.randrange(100), COMMON
    for odds in COOKING["odds"]:
        if skill < odds["from"]:
            continue
        climbed = (skill - odds["from"]) / (100 - odds["from"])
        if roll < round(odds["chanceThere"] + (odds["chanceAt100"] - odds["chanceThere"]) * climbed):
            quality = QUALITIES.index(odds["grade"])
    return quality


def cook_minutes(xp, care, speedups):
    first, at_top = (COOKING["carefulMinutes"], COOKING["carefulMinutesAtTop"]) if care else (COOKING["quickMinutes"], COOKING["quickMinutesAtTop"])
    return first - (first - at_top) * (cooking_level(xp) - 1) // (TOP_LEVEL - 1) if "cooking" in speedups else first


def stop_minutes(trips, speedups):
    if "gathering" not in speedups:
        return LAND["minutesPerStop"]
    return max(LAND["quickestStop"], LAND["minutesPerStop"] - trips // LAND["tripsPerMinuteSaved"])


def best_ale(found):
    """What a cask of their best yeast ends up as."""
    best = [y for y in ALE["yeasts"] if y.get("isFromStart") or y["id"] in found][-1]["best"]
    return next(a for a in ALE["ages"] if a["grade"] == best)


def play(rng, habit, care, speedups, leaf_and_ale=True):
    stock = dict(STARTER)
    learned, batches = 0, 0
    meals = {dish: [0] * 5 for dish in DISHES}
    wanted, waiting = rng.choice(list(DISHES)), True
    known, explored, trips = set(LAND["startingPlaces"]), dict.fromkeys((d["id"] for d in LAND["directions"]), 0), dict.fromkeys(PLACES, 0)
    clippings, seen, gather_xp = set(), set(), 0
    has_house = False
    beds, last_crop = [None], [None]        # beds hold (crop, when it's ready)
    fires, kitchen = [None], False          # fires hold (dish, quality, when it's done, the XP it gives)
    leaf_ready, pipefuls, jar_filled = None, 0, 0
    casks, barrels, has_won, rounds = [], 1, False, 0       # casks hold (what it ends up as, when that is)
    yeasts, looked_on = set(), None
    barn_meals = BARN["meals"]
    outing, fight = None, None              # (haul, when they're home) and (won, gold, name, when it ends)
    fit_at = 0
    fight_xp = fights = gold = looks = 0
    boss_chance = superb_by_boss = 0       # the first time they face him
    eaten = [0] * 5
    reached = {}

    def total():
        return sum(map(sum, meals.values()))

    def have(item):
        return stock.get(item, 0)

    def go_out(now):
        nonlocal gather_xp, looked_on
        haul, minutes, coming = [], 0, {}
        for stop in range(len(LAND["partsOfDay"])):
            ways = [d for d in LAND["directions"] if explored[d["id"]] < len(d["finds"])]
            if stop == 0 and ways:
                way = rng.choice(ways)
                known.add(way["finds"][explored[way["id"]]])
                explored[way["id"]] += 1
                minutes += LAND["minutesPerStop"]
                found = rng.choices(way["brings"], k=LAND["haul"])
            else:
                choices = [(i, p) for p in PLACES.values() if p["id"] in known for i in p["ingredientIds"] if any(i in d for d in DISHES.values())]
                target, place = min(choices, key=lambda c: (have(c[0]) + coming.get(c[0], 0), rng.random()))
                minutes += stop_minutes(trips[place["id"]], speedups)
                trips[place["id"]] += 1
                rarer = next((y for y in ALE["yeasts"] if y.get("findChance") and y["id"] not in yeasts), None)
                if leaf_and_ale and len(fires) == 2 and rarer and looked_on != now // DAY \
                        and rarer.get("pickingId", target) == target and rarer.get("placeId", place["id"]) == place["id"]:
                    looked_on = now // DAY
                    if rng.randrange(100) < rarer["findChance"]:
                        yeasts.add(rarer["id"])
                        reached[f"{rarer['id']} yeast"] = now
                        looked_on = None
                found = [target] * LAND["haul"] + rng.choices([i for i in place["ingredientIds"] if i != target], k=LAND["surprises"])
            new = [i for i in found if i in GROWS and i not in clippings]
            chance = min(LAND["clippingMostChance"], LAND["clippingChance"] + LAND["clippingChancePerLevel"] * (level(gather_xp) - 1))
            if new and rng.randrange(100) < chance:
                clippings.add(rng.choice(new))
            for item in found:
                coming[item] = coming.get(item, 0) + 1
            gather_xp += XP_GATHER_STOP + XP_GATHER_DISCOVERY * len(set(found) - seen)
            seen.update(found)
            haul += found
        return haul, now + minutes

    now = next_look(0, habit)
    began = now
    while now < LONGEST:
        looks += 1
        if outing and outing[1] <= now:
            for item in outing[0]:
                stock[item] = have(item) + 1
            outing = None
            if not waiting:
                wanted, waiting = rng.choice([d for d in DISHES if d != wanted]), True
        for i, fire in enumerate(fires):
            if fire and fire[2] <= now:
                meals[fire[0]][fire[1]] += COOKING["carefulServings" if care else "quickServings"]
                learned += fire[3]
                batches += 1
                if cooking_level(learned) >= 6:
                    reached.setdefault("cooking 6", now)
                fires[i] = None
        for i, bed in enumerate(beds):
            if bed and bed[1] <= now:
                stock[bed[0]] = have(bed[0]) + GARDEN["harvest"]
                beds[i], last_crop[i] = None, bed[0]
        if leaf_and_ale:
            if leaf_ready is not None and leaf_ready <= now and not pipefuls:
                leaf_ready, pipefuls, jar_filled = None, LEAF["harvest"], now
            if leaf_ready is None:
                leaf_ready = now + LEAF["minutesToGrow"]
            for cask in [c for c in casks if c[1] <= now]:
                casks.remove(cask)
                if has_won:
                    gold += cask[0]["gold"]
                    continue
                rounds += ALE["roundsInACask"]
                if rng.randrange(100) < cask[0]["winChance"]:
                    has_won, gold, reached["ale wins"] = True, gold + ALE["prize"], now
            while len(fires) == 2 and len(casks) < barrels and have(ALE["ingredientId"]) >= ALE["quantity"]:
                stock[ALE["ingredientId"]] -= ALE["quantity"]
                ale = best_ale(yeasts)
                casks.append((ale, now + ale["hours"] * 60))
        if fight and fight[3] <= now:
            won, prize, name, _ = fight
            fight = None
            if won:
                gold += prize
                fight_xp += XP_FIGHT_WIN
                if rounds:
                    rounds -= 1
                    fight_xp += -(-XP_FIGHT_WIN * ALE["roundXpPercent"] // 100)
                fit_at = now + REST_AFTER_WIN
                if name == "greycloaks_wolf_master":
                    reached.setdefault("boss beaten", now)
            else:
                fit_at = now + WOUND_MINUTES

        if not has_house and gold >= PRICES["house"]:
            gold, has_house, reached["house"] = gold - PRICES["house"], True, now
        if has_house and len(fires) == 1 and gold >= PRICES["second_hearth"]:
            gold, reached["2nd hearth"] = gold - PRICES["second_hearth"], now
            fires.append(None)
        if has_won and barrels <= len(ALE["barrelPrices"]) and gold >= ALE["barrelPrices"][barrels - 1]:
            gold, barrels = gold - ALE["barrelPrices"][barrels - 1], barrels + 1
            if barrels == 3:
                reached["3 barrels"] = now
        if len(fires) == 2 and len(beds) <= len(GARDEN["bedPrices"]) and gold >= GARDEN["bedPrices"][len(beds) - 1]:
            gold -= GARDEN["bedPrices"][len(beds) - 1]
            beds.append(None)
            last_crop.append(None)
        if len(beds) > len(GARDEN["bedPrices"]) and not kitchen and gold >= PRICES["proper_kitchen"]:
            gold, kitchen, reached["kitchen"] = gold - PRICES["proper_kitchen"], True, now

        for i, bed in enumerate(beds):
            if bed is None and clippings:
                growing = {b[0] for b in beds if b}
                crop = min(clippings - growing or clippings, key=have)
                another = "garden" in speedups and last_crop[i] not in (None, crop)
                beds[i] = (crop, now + GARDEN["minutesAfterAnotherCrop" if another else "minutesToGrow"])
        for i, fire in enumerate(fires):
            can = [d for d, needs in DISHES.items() if all(have(item) >= q for item, q in needs.items())]
            if fire or not can:
                continue
            cooking = [f[0] for f in fires if f]
            for_guest = waiting and wanted in can and wanted not in cooking and not sum(meals[wanted])
            dish = wanted if for_guest else min(can, key=lambda d: (sum(meals[d]) + cooking.count(d), rng.random()))
            for item, qty in DISHES[dish].items():
                stock[item] -= qty
            quality, teaches = cook(rng, learned, care, kitchen), 0
            if cooking_level(learned) < TOP_LEVEL:
                teaches = COOKING["carefulXp"][quality] if care else COOKING["quickXp"]
                if pipefuls and care:
                    pipefuls -= 1
                    teaches += [a for a in LEAF["ages"] if now >= jar_filled + a["hours"] * 60][-1]["extraXp"]
            fires[i] = (dish, quality, now + cook_minutes(learned, care, speedups), teaches)
        if not outing:
            outing = go_out(now)

        if waiting and sum(meals[wanted]) and total() > 4:
            worst = next(q for q in range(5) if meals[wanted][q])
            meals[wanted][worst] -= 1
            gold += PONY["gold"][worst] * PONY["guestGoldTimes"]
            waiting = False
        if not fight and fit_at <= now and total() >= 4:
            plates = []
            for _ in range(4):
                quality, dish = next((q, d) for q in range(PRISTINE, -1, -1) for d in DISHES if meals[d][q])
                meals[dish][quality] -= 1
                plates.append(quality)
                eaten[quality] += 1
            company = level(fight_xp)
            open_fights = sorted((f for f in FIGHTS.values() if f["recLevel"] <= company), key=lambda f: -f["recLevel"])
            pick = next((f for f in open_fights if win_chance(f["id"], company, plates) >= WORTH_TRYING), open_fights[-1])
            prize = rng.randint(pick["rewardMoneyMin"], pick["rewardMoneyMax"]) * pick["rewardMultiplier"]
            fight = (rng.random() < win_chance(pick["id"], company, plates), prize, pick["id"], now + FIGHT_MINUTES)
            fights += 1
            if pick["id"] == "greycloaks_wolf_master" and not boss_chance:
                boss_chance = 100 * win_chance(pick["id"], company, plates)
                superb_by_boss = 100 * (eaten[SUPERB] + eaten[PRISTINE]) / sum(eaten)
            if pick["id"] == "greycloaks_wolf_master" and win_chance(pick["id"], company, plates) >= RELIABLE:
                reached.setdefault("boss reliable", now)

        while leaf_and_ale and "boss beaten" in reached and barn_meals and total() > 4:
            good = [(q, d) for q in range(BARN_GRADE, 5) for d in DISHES if meals[d][q]]
            if not good:
                break
            quality, dish = good[0]
            meals[dish][quality] -= 1
            barn_meals -= 1
            if not barn_meals:
                yeasts.add(BARN["yeastId"])
                reached["best yeast"] = now

        while total() > MEALS_TO_KEEP:
            quality, dish = next((q, d) for q in range(5) for d in DISHES if meals[d][q])
            meals[dish][quality] -= 1
            gold += PONY["gold"][quality]

        for name, is_done in {
            "all places": len(known & set(PLACES)) == len(PLACES),
            "level 7": level(fight_xp) >= 7,
            "level 10": level(fight_xp) >= 10,
            "cooking top": cooking_level(learned) >= TOP_LEVEL,
        }.items():
            if is_done:
                reached.setdefault(name, now)
        if all(name in reached for name in ("boss beaten", "boss reliable", "cooking top", "kitchen")):
            reached["DONE"] = now
            break

        due = [t for t in (outing and outing[1], fight and fight[3], fit_at, *(f and f[2] for f in fires), *(b and b[1] for b in beds)) if t and t > now]
        now = next_look(max(min(due), now + 1), habit)

    days = {name: (when - began) / DAY for name, when in reached.items()}
    return {**{m: LONGEST / DAY for m in MILESTONES}, **days, "looks": looks, "batches": batches, "fights": fights, "gold": gold,
            "raw left": sum(stock.values()), "1st boss %": boss_chance, "superb+ %": superb_by_boss, "pristine %": 100 * eaten[PRISTINE] / max(sum(eaten), 1)}


MILESTONES = ("house", "2nd hearth", "all places", "level 7", "boss beaten", "boss reliable", "level 10", "orchard yeast", "best yeast", "ale wins", "3 barrels", "kitchen", "cooking 6", "cooking top", "DONE")
COUNTS = ("looks", "batches", "fights", "gold", "raw left", "1st boss %", "superb+ %", "pristine %")
ALL_SPEEDUPS = ("cooking", "gathering", "garden")


def line(title, habit, care=True, speedups=ALL_SPEEDUPS, leaf_and_ale=True):
    runs = [play(random.Random(seed), habit, care, speedups, leaf_and_ale) for seed in range(PLAYTHROUGHS)]
    return (f"{title:34}" + "".join(f"{median(run[name] for run in runs):>14.1f}" for name in MILESTONES)
            + "".join(f"{round(median(run[name] for run in runs)):>12}" for name in COUNTS))


if __name__ == "__main__":
    print("Milestones are in days, counted from the first look.\n")
    print(" " * 34 + "".join(f"{name:>14}" for name in MILESTONES) + "".join(f"{name:>12}" for name in COUNTS))
    jobs = []
    for name, habit in HABITS.items():
        jobs += [(name, habit), ("   without pipe-weed and ale", habit, True, ALL_SPEEDUPS, False), ("   without the speed-ups", habit, True, ())]
    evening = HABITS["2 hours each evening"]
    jobs += [(f"   evening, only {speedup}", evening, True, (speedup,)) for speedup in ALL_SPEEDUPS]
    jobs.append(("   evening, always quick", evening, False))
    with ProcessPoolExecutor(max_workers=6) as pool:
        for row in pool.map(line, *zip(*[(*job, *(True, ALL_SPEEDUPS, True)[len(job) - 2:]) for job in jobs])):
            print(row)
