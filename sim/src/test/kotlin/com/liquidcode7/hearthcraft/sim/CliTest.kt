package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.data.model.Grade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CliTest {
    private fun run(line: String) = runCli(realData, line.split(" "))
    private fun setup(line: String) = readSetup(realData, Options(line.split(" ")))

    @Test
    fun `a short fight name means our band's fight, at its own level`() {
        val setup = setup("wolves")
        assertEquals("greycloaks_wolves", setup.fightId)
        assertEquals(3, setup.level)
    }

    @Test
    fun `every option ends up in the setup`() {
        val setup = setup(
            "goblins --level 7 --food warden=spiced_mutton_roast:pristine,fighter=boar_with_apples --potency 65 " +
                "--fighter melee --missing captain,keeper --health 50000 --drain 9 --hit 80 --hit-every 12 --armor 40 --growth 10 --breaks-at 30 --seconds 900 --cold 35 --charge 300 --charge-at 40 --charge-every 90 --warmth fighter=pristine"
        )
        assertEquals(
            FightSetup(
                fightId = "greycloaks_goblins", level = 7,
                food = mapOf("warden" to Meal("spiced_mutton_roast", Grade.PRISTINE), "fighter" to Meal("boar_with_apples", Grade.FINE)),
                warmth = mapOf("fighter" to Grade.PRISTINE), potency = mapOf("warden" to 65f, "fighter" to 65f), missing = setOf("captain", "keeper"), fighterBuild = "melee",
                changes = EnemyChanges(50000, 9f, 80f, 12, 40f, 10f, 30f, 900, 35, 300f, 40, 90)
            ),
            setup
        )
    }

    @Test
    fun `one quality of Warmth is for everyone who's going`() {
        assertEquals(setOf("warden", "fighter", "keeper"), setup("barrow_wight --warmth fine --missing captain").warmth.keys)
    }

    @Test
    fun `mistyped options are pointed out`() {
        fun problem(line: String) = assertThrows(BadSetup::class.java) { run(line) }.message!!
        assertTrue(problem("fight wolves --levle 4").contains("--levle"))
        assertTrue(problem("fight wolves --level four").contains("four"))
        assertTrue(problem("fight wolves --level").contains("--level"))
        assertTrue(problem("fight wolves --food warden:stew").contains("warden:stew"))
        assertTrue(problem("fight wolves --food warden=spiced_mutton_roast:yummy").contains("yummy"))
        assertTrue(problem("fight wolves --warmth hot").contains("hot"))
        assertTrue(problem("fight wolvs").contains("\"wolvs\""))
        assertTrue(problem("fight").contains("which fight"))
        assertTrue(problem("fight wolves --top 5").contains("--top"))
        assertTrue(problem("dance").contains("dance"))
        assertTrue(problem("fight wolves --seed 1 --seed 2").contains("--seed"))
        assertTrue(problem("fight wolves --food warden=spiced_mutton_roast,warden=boar_with_apples").contains("warden"))
        assertTrue(problem("grid wolves --top 0").contains("--top"))
    }

    @Test
    fun `running the same command twice prints the same thing`() {
        val command = "fight wolves --food fighter=buttered_trout --fights 40 --seed 3"
        assertEquals(run(command), run(command))
    }

    @Test
    fun `changed enemy numbers are printed ready for the data file`() {
        assertTrue(run("fight wolves --health 50000 --armor 40 --fights 5").contains("\"resolve\": 50000, \"physMitPct\": 40"))
    }

    @Test
    fun `the grid prints how many plans were tried`() {
        assertTrue(run("grid wolves --fights 5 --missing captain,keeper").contains("16 plans"))
    }

    @Test
    fun `list shows every fight and dish`() {
        val text = run("list")
        assertTrue(text.contains("wolf_master"))
        assertTrue(text.contains("spiced_mutton_roast"))
    }
}
