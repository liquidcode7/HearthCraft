#!/usr/bin/env python3
"""Plays Bree-land start to finish many times, to see how long everything takes.

Run it with: python3 tools/economy.py

One "visit" is a player opening the app once: collect the finds, cook, send the company
to a fight, serve the hungry guest and the spare meals, and go out again.

What it assumes, so don't trust it for exact numbers:
- The player goes wherever they're shortest of something, and keeps taters in the first bed.
- They cook the dish they have least of, and what the guest wants if they can.
- A win depends only on how good the food is. Fine and Pristine come from the fight
  simulator. The other chances are guesses.
- After a loss, the company sits out one visit.

Each run stops when the company reaches level 10. The percentages are the plates eaten from
the Wolf-Master opening until then.

The food, the land, the garden and the cooking rules are read from the game's own files.
The numbers under THE GAME are copies. If you change one in the game, change it here too.
"""
import json
import random
from pathlib import Path
from statistics import median

DATA = Path(__file__).parent.parent / "app/src/main/assets/data"


def read(name):
    return json.loads((DATA / f"{name}.json").read_text())


LAND, GARDEN, COOKING, PONY = read("land"), read("garden"), read("cooking"), read("inns")[0]
DISHES = {r["id"]: {i["id"]: i["qty"] for i in r["ingredients"]} for r in read("recipes") if r["class"] == "food"}
STARTER = {i["id"]: i["qty"] for i in read("starter_inventory")["greycloaks"]}
QUALITIES = ["CRUDE", "COMMON", "FINE", "SUPERB", "PRISTINE"]
COMMON, FINE, SUPERB, PRISTINE = 1, 2, 3, 4

# --- THE GAME (PlayerRepository.kt, CombatLeveling.kt, Recipe.kt) ---
FIGHT_LEVEL_COST, SLOW_CURVE, XP_FIGHT_WIN = 20, 1.35, 40
SERVINGS = 2
WOLF_MASTER_LEVEL = 7

# --- THE PLAYER ---
WIN_CHANCE = [0.32, 0.51, 0.71, 0.90, 0.97]     # Crude to Pristine
MOST_POTS = 4               # two fires, filled twice
MEALS_TO_KEEP = 8           # two fights' worth. The rest go to the Pony
PLAYTHROUGHS = 400
LONGEST = 200               # visits


def level(xp):
    reached = 1
    while xp >= round(FIGHT_LEVEL_COST * reached ** SLOW_CURVE):
        xp -= round(FIGHT_LEVEL_COST * reached ** SLOW_CURVE)
        reached += 1
    return reached


def cook(rng, times, care):
    """The same sums as Cooking.kt."""
    skill = min(COOKING["mostPractice"], times * COOKING["practicePerPot"]) + (COOKING["care"] if care else 0)
    roll, quality = rng.randrange(100), COMMON
    for odds in COOKING["odds"]:
        if skill < odds["from"]:
            continue
        climbed = (skill - odds["from"]) / (100 - odds["from"])
        if roll < round(odds["chanceThere"] + (odds["chanceAt100"] - odds["chanceThere"]) * climbed):
            quality = QUALITIES.index(odds["grade"])
    return quality


def play(rng, stops_a_visit, most_pots, care):
    stock = dict(STARTER)
    pots = dict.fromkeys(DISHES, 0)
    meals = {dish: [0] * 5 for dish in DISHES}
    wanted, waiting = rng.choice(list(DISHES)), True
    walked, ready = 0, GARDEN["stopsToGrow"]
    fight_xp = fights = gold = resting = 0
    eaten = [0] * 5
    reached = {}

    def total():
        return sum(map(sum, meals.values()))

    def have(item):
        return stock.get(item, 0)

    for visit in range(1, LONGEST + 1):
        # The first visit cooks from what the player starts with.
        for _ in range(stops_a_visit if visit > 1 else 0):
            def shortage(place):
                needed = [i for i in place["ingredientIds"] if any(i in d for d in DISHES.values())]
                return sum(max(0, most_pots - have(i)) for i in needed)
            place = max(LAND["places"], key=lambda p: (shortage(p), rng.random()))
            for item in place["ingredientIds"]:
                stock[item] = have(item) + LAND["haul"]
            walked += 1
            if walked >= ready:
                crop = GARDEN["startingCrop"]
                stock[crop] = have(crop) + GARDEN["harvest"] - GARDEN["plants"]
                ready = walked + GARDEN["stopsToGrow"]
        if not waiting:
            wanted, waiting = rng.choice([d for d in DISHES if d != wanted]), True

        for _ in range(most_pots):
            can = [d for d, needs in DISHES.items() if all(have(i) >= q for i, q in needs.items())]
            if not can:
                break
            dish = wanted if waiting and wanted in can and not sum(meals[wanted]) else min(can, key=lambda d: (sum(meals[d]), rng.random()))
            for item, qty in DISHES[dish].items():
                stock[item] -= qty
            meals[dish][cook(rng, pots[dish], care)] += SERVINGS
            pots[dish] += 1

        if waiting and sum(meals[wanted]) and total() > 4:
            worst = next(q for q in range(5) if meals[wanted][q])
            meals[wanted][worst] -= 1
            gold += PONY["gold"][worst] * PONY["guestGoldTimes"]
            waiting = False

        if resting:
            resting -= 1
        elif total() >= 4:
            plates = []
            for _ in range(4):
                quality, dish = next((q, d) for q in range(PRISTINE, -1, -1) for d in DISHES if meals[d][q])
                meals[dish][quality] -= 1
                plates.append(quality)
                eaten[quality] += 1
            fights += 1
            if rng.random() < sum(WIN_CHANCE[p] for p in plates) / 4:
                fight_xp += XP_FIGHT_WIN
            else:
                resting = 1

        while total() > MEALS_TO_KEEP:
            quality, dish = next((q, d) for q in range(5) for d in DISHES if meals[d][q])
            meals[dish][quality] -= 1
            gold += PONY["gold"][quality]

        mastered = COOKING["mostPractice"] / COOKING["practicePerPot"]
        for name, done in {
            "Wolf-Master": level(fight_xp) >= WOLF_MASTER_LEVEL,
            "company 10": level(fight_xp) >= 10,
            "1 mastered": max(pots.values()) >= mastered,
        }.items():
            if done and name not in reached:
                reached[name] = visit
                if name == "Wolf-Master":
                    reached["pots by then"] = sum(pots.values())
                    eaten = [0] * 5     # from here on, count what the Wolf-Master is fought with
        if "company 10" in reached:
            break

    plates = max(sum(eaten), 1)
    return {**reached, "pots": sum(pots.values()), "fights": fights, "gold": gold, "raw left": sum(stock.values()),
            **{f"{QUALITIES[q].title()} %": 100 * eaten[q] / plates for q in (COMMON, FINE, SUPERB, PRISTINE)}}


COLUMNS = ("Wolf-Master", "pots by then", "company 10", "1 mastered", "pots", "fights", "gold", "raw left",
           "Common %", "Fine %", "Superb %", "Pristine %")


def show(title, stops_a_visit=3, most_pots=MOST_POTS, care=True):
    runs = [play(random.Random(seed), stops_a_visit, most_pots, care) for seed in range(PLAYTHROUGHS)]
    print(f"{title:26}" + "".join(f"{round(median(run.get(name, LONGEST) for run in runs)):>13}" for name in COLUMNS))


if __name__ == "__main__":
    print(" " * 26 + "".join(f"{name:>13}" for name in COLUMNS))
    show("The game as it is")
    show("Always cooks quickly", care=False)
    show("Two pots a visit", most_pots=2)
    show("Six pots a visit", most_pots=6)
    show("Two stops a visit", stops_a_visit=2)
