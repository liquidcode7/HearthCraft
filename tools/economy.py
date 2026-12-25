#!/usr/bin/env python3
"""Plays Bree-land start to finish many times, to see how long everything takes.

Run it with: python3 tools/economy.py

One "visit" is a player opening the app once: collect the finds, cook, send the company
to a fight, serve the hungry guest and the spare meals, and go out again.

What it assumes, so don't trust it for exact numbers:
- The player keeps enough of each plant to cook with, and plants the best crop they can afford
  with the rest. They dig a new bed as soon as they can.
- The player knows all four dishes from the start, and cooks what the guest wants if they can.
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
GARDEN = json.loads((DATA / "garden.json").read_text())
PONY = json.loads((DATA / "inns.json").read_text())[0]

# --- THE GAME (PlayerRepository.kt, CombatLeveling.kt, QualityUtils.kt) ---
COOK_LEVEL_COST, COOK_CURVE = 125, 1.2
GATHER_LEVEL_COST, FIGHT_LEVEL_COST, SLOW_CURVE = 20, 20, 1.35
XP_POT, XP_COOK_WIN, XP_STOP, XP_FIGHT_WIN = 28, 22, 10, 40
SUPERB_LEVEL, PRISTINE_LEVEL = 5, 9
FINE, SUPERB, PRISTINE = 2, 3, 4

# --- THE PLAYER ---
WIN_CHANCE = [0.26, 0.43, 0.67, 0.87, 0.97]     # Crude to Pristine
DISHES = ["hog", "hedgerow_berry", "brookcress", "taters"]      # one dish for each main ingredient
LEADS = ["hog", "hedgerow_berry", "brookcress", "brookcress"]   # what the best meal plan needs
MOST_POTS = 4               # two cooking slots, filled twice
MEALS_TO_KEEP = 4           # one fight's worth. The rest go to the Pony
KEEP_TO_COOK = 5            # of each plant, before planting any of the better crops
PLAYTHROUGHS = 400
LONGEST = 400               # visits

BEST_WEATHER = {p["ingredientId"]: p["bestWeather"] for p in LAND["places"] if p["ingredientId"] in LEADS}
CAN_GROW = ["hedgerow_berry", "brookcress"]    # besides taters, among the things in the pot
CROPS = [dict(c, quality=["CRUDE", "COMMON", "FINE", "SUPERB", "PRISTINE"].index(c["grade"])) for c in GARDEN["crops"]]
WEATHERS = [w["id"] for w in LAND["weathers"]]


def level(xp, cost, curve):
    reached = 1
    while xp >= round(cost * reached ** curve):
        xp -= round(cost * reached ** curve)
        reached += 1
    return reached


def best_first(pile):
    return next(quality for quality in range(PRISTINE, -1, -1) if pile[quality])


def total(meals):
    return sum(map(sum, meals.values()))


def take(meals, best):
    """Takes the best or worst plate of any dish, and says how good it was."""
    order = range(PRISTINE, -1, -1) if best else range(5)
    quality, dish = next((q, d) for q in order for d in meals if meals[d][q])
    meals[dish][quality] -= 1
    return quality


def use_worst(pile, count):
    for _ in range(count):
        pile[next(q for q in range(5) if pile[q])] -= 1


def plant(pile, compost, best_crop):
    """Picks the best crop there's enough for. The plain one is always possible."""
    for crop in reversed(CROPS[1:best_crop]):
        if sum(pile) >= crop["plants"] + KEEP_TO_COOK and compost >= crop["compost"]:
            return crop
    return CROPS[0]


def play(rng, haul, cook_cost, cooks_extra, stops_a_visit, serves_spares, serves_guest, spends_practice_at, beds_wanted, best_crop):
    stock = {k: [0] * 5 for k in [*BEST_WEATHER, "taters"]}
    stock["taters"][0] = 4
    beds = [{"what": "taters", "quality": FINE, "ready": 1}]
    walked = compost = grown = no_taters = 0
    trips = dict.fromkeys(BEST_WEATHER, 0)
    best_finds = dict.fromkeys(BEST_WEATHER, 0)
    meals = {dish: [0] * 5 for dish in DISHES}
    practice = careful_pots = careful_wins = 0
    wanted, guest_waiting, guests_fed = rng.choice(DISHES), True, 0
    cook_xp = gather_xp = fight_xp = 0
    pots = fights = gold = eaten = pristine_eaten = resting = turn = 0
    reached = {}

    for visit in range(1, LONGEST + 1):
        # A day out.
        today = []
        while len(today) < stops_a_visit:
            today.append(rng.choice([w for w in WEATHERS if not today or w != today[-1]]))
        digging = 0
        if len(beds) < beds_wanted and any(best_finds[k] >= 3 for k in CAN_GROW):
            digging = min(GARDEN["stopsToDig"], len(today))
            beds.append(None)
        gather_xp += XP_STOP * digging
        walked += len(today)
        for weather in today[digging:]:
            find = max(BEST_WEATHER, key=lambda k: (sum(stock[k]) < 4, BEST_WEATHER[k] == weather, -sum(stock[k])))
            caught = BEST_WEATHER[find] == weather
            quality = 1 + (trips[find] > 0) + caught + (best_finds[find] >= 3)
            chance = LAND["betterChancePerLevel"] * (level(gather_xp, GATHER_LEVEL_COST, SLOW_CURVE) - 1)
            quality += rng.random() < chance
            stock[find][min(quality, PRISTINE)] += haul
            trips[find] += 1
            best_finds[find] += caught
            gather_xp += XP_STOP

        # The garden. Beds were planted before the player set out.
        for i, bed in enumerate(beds):
            if bed and walked < bed["ready"]:
                continue
            if bed:
                stock[bed["what"]][bed["quality"]] += GARDEN["harvest"]
                grown += GARDEN["harvest"]
            ready_to_grow = [k for k in CAN_GROW if best_finds[k] >= 3]
            what = "taters" if i == 0 else min(ready_to_grow, key=lambda k: sum(stock[k]))
            crop = plant(stock[what], compost, best_crop)
            use_worst(stock[what], min(crop["plants"], sum(stock[what])))
            compost -= crop["compost"]
            beds[i] = {"what": what, "quality": crop["quality"], "ready": walked + crop["stops"]}

        # Someone new sits down when the player gets home, if the chair is empty.
        if not guest_waiting:
            wanted, guest_waiting = rng.choice([d for d in DISHES if d != wanted]), True

        # The kitchen.
        cook_level = level(cook_xp, cook_cost, COOK_CURVE)
        ceiling = FINE + (cook_level >= SUPERB_LEVEL) + (cook_level >= PRISTINE_LEVEL)
        for _ in range(MOST_POTS):
            if not cooks_extra and total(meals) >= MEALS_TO_KEEP:
                break
            order = [LEADS[(turn + i) % len(LEADS)] for i in range(len(LEADS))]
            if serves_guest and guest_waiting and not sum(meals[wanted]):
                order = [wanted] + order
            lead = next((k for k in order if sum(stock[k]) >= 2), None)
            no_taters += sum(stock["taters"]) == 0
            if lead is None or any(sum(pile) == 0 for pile in stock.values()):
                break
            turn += 1
            used = {}
            for kind in stock:
                for _ in range(2 if kind == lead else 1):
                    quality = best_first(stock[kind])
                    stock[kind][quality] -= 1
                    used[kind] = min(quality, used.get(kind, PRISTINE))
            points = sum(used.values()) + used[lead]     # the main ingredient counts double
            quality = min(int(points / 5 + 0.5), ceiling)
            # Cook with care, but never on a pot that can't come out better.
            if practice >= spends_practice_at and quality < PRISTINE:
                careful_pots += 1
                if rng.random() * 100 < practice:
                    quality += 1
                    careful_wins += 1
                practice = 0
            meals[lead][quality] += 2
            cook_xp += XP_POT
            pots += 1
            compost += GARDEN["compostPerPot"]

        # The guest, as long as the company still gets fed.
        if serves_guest and guest_waiting and sum(meals[wanted]) and total(meals) > MEALS_TO_KEEP:
            worst = next(q for q in range(5) if meals[wanted][q])
            meals[wanted][worst] -= 1
            gold += PONY["gold"][worst] * PONY["guestGoldTimes"]
            cook_xp += PONY["guestCookXp"]
            practice = min(100, practice + PONY["guestPractice"])
            guest_waiting = False
            guests_fed += 1

        # The fight.
        if resting:
            resting -= 1
        elif total(meals) >= 4:
            plates = [take(meals, best=True) for _ in range(4)]
            fights += 1
            eaten += 4
            pristine_eaten += plates.count(PRISTINE)
            if rng.random() < sum(WIN_CHANCE[p] for p in plates) / 4:
                fight_xp += XP_FIGHT_WIN
                cook_xp += XP_COOK_WIN
            else:
                resting = 1

        # The Pony gets the worst of what's spare.
        while serves_spares and total(meals) > MEALS_TO_KEEP:
            gold += PONY["gold"][take(meals, best=False)]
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

    return {**reached, "pots": pots, "fights": fights, "gold": gold, "guests fed": guests_fed, "careful": careful_pots, "worked": careful_wins, "meals left": total(meals),
            "raw left": sum(map(sum, stock.values())), "grown": grown, "no taters": no_taters, "compost": compost, "pristine %": 100 * pristine_eaten / max(eaten, 1)}


def show(title, haul=LAND["haul"], cook_cost=COOK_LEVEL_COST, cooks_extra=True, stops_a_visit=3, serves_spares=True,
         serves_guest=True, spends_practice_at=100, beds_wanted=GARDEN["mostBeds"], best_crop=3):
    runs = [play(random.Random(seed), haul, cook_cost, cooks_extra, stops_a_visit, serves_spares, serves_guest, spends_practice_at,
                 beds_wanted, best_crop)
            for seed in range(PLAYTHROUGHS)]
    middle = {name: round(median(run.get(name, LONGEST) for run in runs)) for name in
              ("superb", "pristine", "cook", "gather", "band", "pots", "fights", "meals left", "raw left", "gold", "guests fed",
               "careful", "worked", "grown", "no taters", "compost", "pristine %")}
    print(f"{title:32}" + "".join(f"{value:>11}" for value in middle.values()))


if __name__ == "__main__":
    print(" " * 32 + "".join(f"{h:>11}" for h in (
        "Superb", "Pristine", "cook 10", "gather 10", "band 10", "pots", "fights", "meals left", "raw left", "gold", "guests fed",
        "careful", "worked", "grown", "no taters", "compost", "Pristine %")))
    show("The game as it is")
    show("Only the first bed", beds_wanted=1)
    show("Only plants Fine", best_crop=1)
    show("Never cooks with care", spends_practice_at=101)
    show("Gambles at 40% practice", spends_practice_at=40)
    show("Ignores the hungry guest", serves_guest=False)
    show("Serves nobody at all", serves_guest=False, serves_spares=False)
    show("Cooks only what's needed", cooks_extra=False)
    show("Two stops a visit", stops_a_visit=2)
    show("One more from every stop", haul=LAND["haul"] + 1)
