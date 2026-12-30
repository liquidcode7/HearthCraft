# Home skills plan

**Spec:** `design/home-skills.md` (approved 30 December 2026, "try as written"). Built natively, tests first, on `line-up-the-lands`. Next APK: Full 38.

**Shape:** `home_skills.json` holds the three trees. `HomeSkills.kt` has the points rules and one lookup, `amount(home, effect)`, which is 0 without the skill. Rules are adjusted by copies: `Land.with(perks)`, `Garden.with(perks)`, `PipeWeed.with(perks)`, `Inn.with(perks)`. Nothing else knows about skills.

**Saved in Household (JSON, so no database change):** `craftPoints` (skill id to points), `pointsBackOn` (craft to day), `gardeningXp`, `lastCooked` (fire to dish), `picked` (day and crops), `basket` (day and count). `Fetch.own` is how many jars came from their own beds. `Stop.surprises` is what they chose.

1. **Core:** trees, points, order, taking back once a day, gardening level. Test: 9 points at level 10, 19 at 20, none after; second skill needs the first; every skill's words and amounts match the design.
2. **Cooking:** pot minutes, big pot, extra meal, extras kept, taste and fresh-picked XP, guests, shelf gifts, smokehouse, at the plate.
3. **Gathering:** trip lengths, extras found, handful, odd corners, never empty-handed, clippings, yeast, coins, chosen surprises, the Road.
4. **Gardening:** XP, faster growing, comes again, basket, leaf hours, jars, second jar, hedgerow, dark comb.
5. **Screens:** Skills button and page on Kitchen, Gather and Garden. Big pot chip, surprise picker, basket tile, at the plate button.
6. **Check:** economy with skills on, whole suite, old save on the virtual phone, docs, full build, APK.

**Edges to test:** a pot, trip, bed or jar started before points were taken back; a double pot with one extra left; two quick taps; an old save with no gardening XP; a held meal never being the one that gets an extra; a full jar shelf when the shelf shrinks.
