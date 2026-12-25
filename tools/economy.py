#!/usr/bin/env python3
"""Plays Bree-land start to finish many times, to see how long everything takes.

Run it with: python3 tools/economy.py

One "visit" is a player opening the app once: collect the finds, cook, send the company
to a fight, serve the spare meals, and go out again.

What it assumes, so don't trust it for exact numbers:
- The garden covers all the taters.
- A win depends only on how good the food is. Fine and Pristine come from the fight
  simulator. The other chances are guesses.
- After a loss, the company sits out one visit.

The numbers under THE GAME are copies. If you change one in the game, change it here too.
"""
import json
import random
from pathlib import Path
from statistics import median

DATA = Path(__file__).parent.parent / "app/src/main/assets/data"
LAND = json.loads((DATA / "land.json").read_text())
PONY = json.loads((DATA / "inns.json").read_text())[0]

# --- THE GAME (PlayerRepository.kt, CombatLeveling.kt, QualityUtils.kt) ---
COOK_LEVEL_COST, COOK_CURVE = 95, 1.2
GATHER_LEVEL_COST, FIGHT_LEVEL_COST, SLOW_CURVE = 20, 20, 1.35
XP_POT, XP_COOK_WIN, XP_STOP, XP_FIGHT_WIN = 28, 22, 10, 40
SUPERB_LEVEL, PRISTINE_LEVEL = 5, 9
FINE, SUPERB, PRISTINE = 2, 3, 4

# --- THE PLAYER ---
WIN_CHANCE = [0.30, 0.52, 0.70, 0.80, 0.91]     # Crude to Pristine
LEADS = ["hog", "hedgerow_berry", "brookcress", "brookcress"]   # what the best meal plan needs
MOST_POTS = 4               # two cooking slots, filled twice
MEALS_TO_KEEP = 4           # one fight's worth. The rest go to the Pony
PLAYTHROUGHS = 400
LONGEST = 400               # visits

BEST_WEATHER = {p["ingredientId"]: p["bestWeather"] for p in LAND["places"] if p["ingredientId"] in LEADS}
WEATHERS = [w["id"] for w in LAND["weathers"]]


def level(xp, cost, curve):
    reached = 1
    while xp >= round(cost * reached ** curve):
        xp -= round(cost * reached ** curve)
        reached += 1
    return reached


def best_first(pile):
    return next(quality for quality in range(PRISTINE, -1, -1) if pile[quality])


def play(rng, haul, cook_cost, cooks_extra, stops_a_visit, serves_guests):
    stock = {k: [0] * 5 for k in BEST_WEATHER}
    trips = dict.fromkeys(BEST_WEATHER, 0)
    best_finds = dict.fromkeys(BEST_WEATHER, 0)
    meals = [0] * 5
    cook_xp = gather_xp = fight_xp = 0
    pots = fights = coins = eaten = pristine_eaten = resting = turn = 0
    reached = {}

    for visit in range(1, LONGEST + 1):
        # A day out.
        today = []
        while len(today) < stops_a_visit:
            today.append(rng.choice([w for w in WEATHERS if not today or w != today[-1]]))
        for weather in today:
            find = max(stock, key=lambda k: (sum(stock[k]) < 4, BEST_WEATHER[k] == weather, -sum(stock[k])))
            caught = BEST_WEATHER[find] == weather
            quality = 1 + (trips[find] > 0) + caught + (best_finds[find] >= 3)
            chance = LAND["betterChancePerLevel"] * (level(gather_xp, GATHER_LEVEL_COST, SLOW_CURVE) - 1)
            quality += rng.random() < chance
            stock[find][min(quality, PRISTINE)] += haul
            trips[find] += 1
            best_finds[find] += caught
            gather_xp += XP_STOP

        # The kitchen.
        cook_level = level(cook_xp, cook_cost, COOK_CURVE)
        ceiling = FINE + (cook_level >= SUPERB_LEVEL) + (cook_level >= PRISTINE_LEVEL)
        for _ in range(MOST_POTS):
            if not cooks_extra and sum(meals) >= MEALS_TO_KEEP:
                break
            order = [LEADS[(turn + i) % len(LEADS)] for i in range(len(LEADS))]
            lead = next((k for k in order if sum(stock[k]) >= 2), None)
            if lead is None or any(sum(pile) == 0 for pile in stock.values()):
                break
            turn += 1
            used = {}
            for kind in stock:
                for _ in range(2 if kind == lead else 1):
                    quality = best_first(stock[kind])
                    stock[kind][quality] -= 1
                    used[kind] = min(quality, used.get(kind, PRISTINE))
            taters = min(ceiling, SUPERB)
            total = used[lead] * 2 + sum(q for k, q in used.items() if k != lead) + taters
            meals[min(int(total / 5 + 0.5), ceiling)] += 2
            cook_xp += XP_POT
            pots += 1

        # The fight.
        if resting:
            resting -= 1
        elif sum(meals) >= 4:
            plates = []
            for _ in range(4):
                plates.append(best_first(meals))
                meals[plates[-1]] -= 1
            fights += 1
            eaten += 4
            pristine_eaten += plates.count(PRISTINE)
            if rng.random() < sum(WIN_CHANCE[p] for p in plates) / 4:
                fight_xp += XP_FIGHT_WIN
                cook_xp += XP_COOK_WIN
            else:
                resting = 1

        # The Pony gets the worst of what's spare.
        while serves_guests and sum(meals) > MEALS_TO_KEEP:
            worst = next(q for q in range(5) if meals[q])
            meals[worst] -= 1
            coins += PONY["coins"][worst]
            cook_xp += PONY["cookXp"]

        cook_level = level(cook_xp, cook_cost, COOK_CURVE)
        for name, done in {
            "superb": cook_level >= SUPERB_LEVEL,
            "pristine": cook_level >= PRISTINE_LEVEL,
            "cook": cook_level >= 10,
            "gather": level(gather_xp, GATHER_LEVEL_COST, SLOW_CURVE) >= 10,
            "band": level(fight_xp, FIGHT_LEVEL_COST, SLOW_CURVE) >= 10,
        }.items():
            if done:
                reached.setdefault(name, visit)
        if len(reached) == 5:
            break

    return {**reached, "pots": pots, "fights": fights, "coins": coins, "meals left": sum(meals),
            "raw left": sum(map(sum, stock.values())), "pristine %": 100 * pristine_eaten / max(eaten, 1)}


def show(title, haul=LAND["haul"], cook_cost=COOK_LEVEL_COST, cooks_extra=True, stops_a_visit=3, serves_guests=True):
    runs = [play(random.Random(seed), haul, cook_cost, cooks_extra, stops_a_visit, serves_guests)
            for seed in range(PLAYTHROUGHS)]
    middle = {name: round(median(run.get(name, LONGEST) for run in runs)) for name in
              ("superb", "pristine", "cook", "gather", "band", "pots", "fights", "meals left", "raw left", "coins", "pristine %")}
    print(f"{title:32}" + "".join(f"{value:>11}" for value in middle.values()))


if __name__ == "__main__":
    print(" " * 32 + "".join(f"{h:>11}" for h in (
        "Superb", "Pristine", "cook 10", "gather 10", "band 10", "pots", "fights", "meals left", "raw left", "coins", "Pristine %")))
    show("The game as it is")
    show("Never serves guests", serves_guests=False)
    show("Cooks only what's needed", cooks_extra=False)
    show("Two stops a visit", stops_a_visit=2)
    show("One more from every stop", haul=LAND["haul"] + 1)
