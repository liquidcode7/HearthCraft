package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.engine.EncounterEngine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URI

class ServerTest {
    private val server = startServer(port = 0, loadData = { realData })   // 0 picks any free port

    private fun ask(path: String, body: String? = null): Pair<Int, String> {
        val http = URI("http://localhost:${server.address.port}$path").toURL().openConnection() as HttpURLConnection
        if (body != null) {
            http.doOutput = true
            http.outputStream.use { it.write(body.toByteArray()) }
        }
        val stream = if (http.responseCode < 400) http.inputStream else http.errorStream
        return http.responseCode to stream.bufferedReader().readText()
    }
    private fun json(text: String) = Json.parseToJsonElement(text).jsonObject

    @After
    fun stop() = server.stop(0)

    @Test
    fun `the page opens`() {
        val (code, page) = ask("/")
        assertEquals(200, code)
        assertTrue(page.contains("HearthCraft"))
    }

    @Test
    fun `the page gets the real fights and dishes`() {
        val text = ask("/api/data").second
        assertTrue(text.contains("greycloaks_wolf_master"))
        assertTrue(text.contains("spiced_mutton_roast"))
        assertTrue(text.contains(""""id":"melee_fighter","name":"Melee Fighter","role":"fighter","build":"melee""""))
    }

    @Test
    fun `watching one fight shows what the engine did`() {
        val replay = json(ask("/api/watch", """{"setup":{"fightId":"greycloaks_wolves","level":3},"seed":5}""").second)
        val fight = prepare(realData, FightSetup("greycloaks_wolves", 3))
        val real = EncounterEngine.resolve(fight.stage, fight.party, 5, fight.woundSpecs)
        assertEquals(real.outcome.name, replay.getValue("outcome").jsonPrimitive.content)
        assertEquals(real.snapshots.size, replay.getValue("ticks").jsonArray.size)
    }

    @Test
    fun `running many gives the same answer as the command line`() {
        val body = """{"setup":{"fightId":"greycloaks_wolves","level":3},"fights":50,"seed":1}"""
        val expected = runMany(prepare(realData, FightSetup("greycloaks_wolves", 3)), 50, 1)
        assertEquals(expected.defeats, json(ask("/api/run", body).second).getValue("defeats").jsonPrimitive.int)
    }

    @Test
    fun `a bad request says what's wrong`() {
        val (code, text) = ask("/api/run", """{"setup":{"fightId":"balrog","level":3},"fights":50,"seed":1}""")
        assertEquals(400, code)
        assertTrue(text.contains("balrog"))
        assertEquals(400, ask("/api/run", "not json").first)
        assertEquals(400, ask("/api/run", "x".repeat(MAX_REQUEST_BYTES + 1)).first)
    }

    @Test
    fun `nothing else is served`() {
        assertEquals(404, ask("/../build.gradle.kts").first)
        assertEquals(404, ask("/api/nope").first)
    }
}
