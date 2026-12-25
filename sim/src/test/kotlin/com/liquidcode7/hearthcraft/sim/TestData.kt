package com.liquidcode7.hearthcraft.sim

import java.io.File

/** The game's real data files. Gradle runs tests from the sim folder. */
val realData = GameData.load(File("../app/src/main/assets/data"))
