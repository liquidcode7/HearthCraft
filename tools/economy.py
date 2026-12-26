#!/usr/bin/env python3
"""Plays Bree-land start to finish many times, to see how long everything takes.

Run it with: python3 tools/economy.py

One "visit" is a player opening the app once: collect the finds, cook, send the company
to a fight, serve the hungry guest and the spare meals, and go out again.

What it assumes, so don't trust it for exact numbers:
- The player explores once a day until there's nothing left to find. The rest of the time they
  go for whatever they're shortest of. Every bed is replanted each
  visit with what they're shortest of.
- Gold goes on the second fire first, then beds, then the kitchen.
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


LAND, GARDEN, COOKING, PONY, CAMP = read("land"), read("garden"), read("cooking"), read("inns")[0], read("camp")
GROWS = {i["id"] for i in read("ingredients") if i.get("cultivatable")}
PLACES = {p["id"]: p for p in LAND["places"]}
FIGHTS = sorted((e for e in read("encounters") if not e.get("parked")), key=lambda e: e["recLevel"])
DISHES = {r["id"]: {i["id"]: i["qty"] for i in r["ingredients"]} for r in read("recipes") if r["class"] == "food"}
STARTER = {i["id"]: i["qty"] for i in read("starter_inventory")["greycloaks"]}
QUALITIES = ["CRUDE", "COMMON", "FINE", "SUPERB", "PRISTINE"]
COMMON, FINE, SUPERB, PRISTINE = 1, 2, 3, 4

# --- THE GAME (PlayerRepository.kt, CombatLeveling.kt, Recipe.kt) ---
FIGHT_LEVEL_COST, SLOW_CURVE, XP_FIGHT_WIN = 20, 1.35, 40     # gathering levels cost the same
XP_GATHER_STOP, XP_GATHER_DISCOVERY = 10, 20
SERVINGS = 2
WOLF_MASTER_LEVEL = 7

# --- THE PLAYER ---
WIN_CHANCE = [0.32, 0.51, 0.71, 0.90, 0.97]     # Crude to Pristine
MOST_POTS = 4               # two fires, filled twice. Half that with one fire
MEALS_TO_KEEP = 8           # two fights' worth. The rest go to the Pony
PLAYTHROUGHS = 400
LONGEST = 200               # visits


def level(xp):
    reached = 1
    while xp >= round(FIGHT_LEVEL_COST * reached ** SLOW_CURVE):
        xp -= round(FIGHT_LEVEL_COST * reached ** SLOW_CURVE)
        reached += 1
    return reached


def cook(rng, times, care, kitchen):
    """The same sums as Cooking.kt."""
    skill = min(COOKING["mostPractice"], times * COOKING["practicePerPot"]) + (COOKING["care"] if care else 0) + (COOKING["kitchen"] if kitchen else 0)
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
    known, explored = set(LAND["startingPlaces"]), dict.fromkeys((d["id"] for d in LAND["directions"]), 0)
    clippings, seen, gather_xp = set(), set(), 0
    beds = [None]               # what's growing in each
    fires, kitchen = 1, False
    fight_xp = fights = gold = resting = 0
    eaten = [0] * 5
    reached = {}

    def total():
        return sum(map(sum, meals.values()))

    def have(item):
        return stock.get(item, 0)

    for visit in range(1, LONGEST + 1):
        # The first visit cooks from what the player starts with.
        for stop in range(stops_a_visit if visit > 1 else 0):
            ways = [d for d in LAND["directions"] if explored[d["id"]] < len(d["finds"])]
            if stop == 0 and ways:
                way = rng.choice(ways)
                known.add(way["finds"][explored[way["id"]]])
                explored[way["id"]] += 1
                haul = rng.choices(way["brings"], k=LAND["haul"])
            else:
                choices = [(i, p) for p in PLACES.values() if p["id"] in known for i in p["ingredientIds"] if any(i in d for d in DISHES.values())]
                target, place = min(choices, key=lambda c: (have(c[0]), rng.random()))
                others = [i for i in place["ingredientIds"] if i != target]
                # One stop in three happens to be in its best weather.
                surprises = LAND["surprises"] + (LAND["bestWeatherSurprises"] if rng.random() < 1 / 3 else 0)
                haul = [target] * LAND["haul"] + rng.choices(others, k=surprises)
            new = [i for i in haul if i in GROWS and i not in clippings]
            chance = min(LAND["clippingMostChance"], LAND["clippingChance"] + LAND["clippingChancePerLevel"] * (level(gather_xp) - 1))
            if new and rng.randrange(100) < chance:
                clippings.add(rng.choice(new))
                reached.setdefault("1st clipping", visit)
            for item in haul:
                stock[item] = have(item) + 1
            gather_xp += XP_GATHER_STOP + XP_GATHER_DISCOVERY * len(set(haul) - seen)
            seen |= set(haul)
        # A bed is ready every visit, because it takes less time than anyone waits between visits.
        for i, crop in enumerate(beds):
            if crop:
                stock[crop] = have(crop) + GARDEN["harvest"]
            # Replanted every time, with whatever they're shortest of that isn't in another bed.
            if clippings:
                others = set(beds[:i] + beds[i + 1:])
                beds[i] = min(clippings - others or clippings, key=have)
        if fires == 1 and gold >= CAMP["secondFire"]:
            gold, fires, reached["second fire"] = gold - CAMP["secondFire"], 2, visit
        if fires == 2 and len(beds) <= len(GARDEN["bedPrices"]) and gold >= GARDEN["bedPrices"][len(beds) - 1]:
            gold -= GARDEN["bedPrices"][len(beds) - 1]
            beds.append(None)
            reached["all beds"] = visit
        if len(beds) > len(GARDEN["bedPrices"]) and not kitchen and gold >= CAMP["kitchen"]:
            gold, kitchen, reached["kitchen"] = gold - CAMP["kitchen"], True, visit
        if len(known & set(PLACES)) == len(PLACES):
            reached.setdefault("all places", visit)
        if not waiting:
            wanted, waiting = rng.choice([d for d in DISHES if d != wanted]), True

        for _ in range(most_pots * fires // 2):
            can = [d for d, needs in DISHES.items() if all(have(i) >= q for i, q in needs.items())]
            if not can:
                break
            dish = wanted if waiting and wanted in can and not sum(meals[wanted]) else min(can, key=lambda d: (sum(meals[d]), rng.random()))
            for item, qty in DISHES[dish].items():
                stock[item] -= qty
            meals[dish][cook(rng, pots[dish], care, kitchen)] += SERVINGS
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
                fight = [f for f in FIGHTS if f["recLevel"] <= level(fight_xp)][-1]
                gold += rng.randint(fight["rewardMoneyMin"], fight["rewardMoneyMax"]) * fight["rewardMultiplier"]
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
                    reached["clippings"], reached["gather lvl"] = len(clippings), level(gather_xp)
                    eaten = [0] * 5     # from here on, count what the Wolf-Master is fought with
        if "company 10" in reached:
            break

    plates = max(sum(eaten), 1)
    return {**reached, "pots": sum(pots.values()), "fights": fights, "gold": gold, "raw left": sum(stock.values()),
            **{f"{QUALITIES[q].title()} %": 100 * eaten[q] / plates for q in (COMMON, FINE, SUPERB, PRISTINE)}}


COLUMNS = ("1st clipping", "clippings", "gather lvl", "all places", "second fire", "all beds", "kitchen", "Wolf-Master", "pots by then", "company 10", "pots", "fights", "gold", "raw left",
           "Common %", "Fine %", "Superb %", "Pristine %")


def show(title, stops_a_visit=3, most_pots=MOST_POTS, care=True):
    runs = [play(random.Random(seed), stops_a_visit, most_pots, care) for seed in range(PLAYTHROUGHS)]
    print(f"{title:26}" + "".join(f"{round(median(run.get(name, LONGEST) for run in runs)):>12}" for name in COLUMNS))


if __name__ == "__main__":
    print(" " * 26 + "".join(f"{name:>12}" for name in COLUMNS))
    show("The game as it is")
    show("Always cooks quickly", care=False)
    show("Two pots a visit", most_pots=2)
    show("Six pots a visit", most_pots=6)
    show("Two stops a visit", stops_a_visit=2)
