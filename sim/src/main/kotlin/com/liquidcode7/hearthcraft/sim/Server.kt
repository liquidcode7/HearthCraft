package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.engine.EncounterEngine
import com.liquidcode7.hearthcraft.engine.partyOrder
import com.liquidcode7.hearthcraft.engine.TickSnapshot
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.InetSocketAddress
import java.util.concurrent.Executors

const val MAX_REQUEST_BYTES = 64 * 1024   // a setup is under 1 KB
private const val REQUEST_SECONDS = "10"  // a phone that drops off the Wi-Fi mid-request can't hang around forever

@Serializable private data class WatchRequest(val setup: FightSetup, val seed: Long)
@Serializable private data class RunRequest(val setup: FightSetup, val fights: Int, val seed: Long)
@Serializable private data class Problem(val error: String)

@Serializable private data class Person(val id: String, val name: String, val role: String, val build: String?)
@Serializable private data class FightInfo(
    val id: String, val name: String, val level: Int, val people: List<Person>, val dishes: List<String>,
    val resolve: Int, val drain: Float, val spike: Float, val spikeIntervalSec: Int, val physMitPct: Float,
    val growthPctPerMin: Float, val breaksAtPct: Float, val cold: Int, val poison: Float, val poisonSpreadsPct: Float, val takesBlood: Float, val charge: Float, val chargeAtSec: Int, val chargeEverySec: Int, val durationSec: Int
)
@Serializable private data class DishInfo(
    val id: String, val name: String, val boosts: List<String>
)
@Serializable private data class PageData(val fights: List<FightInfo>, val dishes: List<DishInfo>, val grades: List<Grade>)

@Serializable private data class Replay(
    val type: FightType, val outcome: String, val endedAtSec: Int, val durationSec: Int, val resolve: Int,
    val maxHp: Map<String, Float>, val wounds: Map<String, Int>, val inspirations: List<String>,
    val ticks: List<TickSnapshot>
)

private val json = Json { encodeDefaults = true }

/**
 * Serves the simulator page to the home network. It only reads the data files and never
 * writes anything, so anyone on the network can run fights but can't change the game.
 * The files are read again on every request, so an edit shows up without a restart.
 */
fun startServer(port: Int, loadData: () -> GameData): HttpServer {
    System.setProperty("sun.net.httpserver.maxReqTime", REQUEST_SECONDS)   // Java only reads this before its first server starts
    val server = HttpServer.create(InetSocketAddress(port), 0)
    server.executor = Executors.newCachedThreadPool { Thread(it).apply { isDaemon = true } }
    server.createContext("/") { http -> http.use { answer(it, loadData) } }
    server.start()
    return server
}

private fun answer(http: HttpExchange, loadData: () -> GameData) {
    try {
        when (http.requestMethod to http.requestURI.path) {
            "GET" to "/"           -> send(http, 200, "text/html", page())
            "GET" to "/api/data"   -> sendJson(http, 200, json.encodeToString(pageData(loadData())))
            "POST" to "/api/watch" -> sendJson(http, 200, json.encodeToString(watch(loadData(), json.decodeFromString(body(http)))))
            "POST" to "/api/run"   -> sendJson(http, 200, json.encodeToString(run(loadData(), json.decodeFromString(body(http)))))
            else                   -> sendProblem(http, 404, "There's nothing here.")
        }
    } catch (e: BadSetup) {
        sendProblem(http, 400, e.message ?: "That setup doesn't work.")
    } catch (e: SerializationException) {
        sendProblem(http, 400, "The simulator couldn't read that request. ${e.message?.lineSequence()?.first()}")
    } catch (e: IOException) {
        System.err.println("A connection dropped: $e")   // usually a phone leaving the Wi-Fi
    } catch (e: Exception) {
        e.printStackTrace()
        sendProblem(http, 500, "Something broke. The details are in the terminal.")
    }
}

private fun page(): ByteArray = GameData::class.java.getResourceAsStream("/index.html")!!.readBytes()

private fun body(http: HttpExchange): String {
    val bytes = http.requestBody.readNBytes(MAX_REQUEST_BYTES + 1)
    if (bytes.size > MAX_REQUEST_BYTES) throw BadSetup("That request is too big.")
    return bytes.decodeToString()
}

private fun sendProblem(http: HttpExchange, code: Int, message: String) = sendJson(http, code, json.encodeToString(Problem(message)))
private fun sendJson(http: HttpExchange, code: Int, text: String) = send(http, code, "application/json", text.toByteArray())
private fun send(http: HttpExchange, code: Int, type: String, bytes: ByteArray) {
    http.responseHeaders.add("Content-Type", "$type; charset=utf-8")
    http.responseHeaders.add("Cache-Control", "no-store")
    http.sendResponseHeaders(code, bytes.size.toLong())
    http.responseBody.write(bytes)
}

private fun run(data: GameData, request: RunRequest): Summary =
    runMany(prepare(data, request.setup), request.fights, request.seed)

private fun watch(data: GameData, request: WatchRequest): Replay {
    val fight = prepare(data, request.setup)
    val result = EncounterEngine.resolve(fight.stage, fight.party, request.seed, fight.woundSpecs)
    return Replay(
        type = fight.stage.objective, outcome = result.outcome.name, endedAtSec = result.endedAtSec, durationSec = fight.stage.durationSec,
        resolve = fight.stage.resolve, maxHp = result.memberMaxHp, wounds = result.woundsByMember,
        inspirations = result.inspired, ticks = result.snapshots
    )
}

private fun pageData(data: GameData): PageData {
    return PageData(
        fights = data.fights.map { fight ->
            val stage = fight.stages.first()
            val people = partyOrder(data.members.filter { it.bandId == fight.bandId })
                .map { Person(it.id, it.name, it.role.lowercase(), it.fighterBuild) }
            FightInfo(
                fight.id, fight.name, fight.recLevel, people,
                dishesFor(data, fight.bandId).map { it.id },
                stage.resolve, stage.drain, stage.spike, stage.spikeIntervalSec, stage.physMitPct,
                stage.growthPctPerMin, stage.breaksAtPct, stage.cold, stage.poison, stage.poisonSpreadsPct, stage.takesBlood, stage.charge, stage.chargeAtSec, stage.chargeEverySec, stage.durationSec
            )
        },
        dishes = data.recipes.filter { it.recipeClass == "food" }.map { DishInfo(it.id, it.name, it.boosts) },
        grades = Grade.entries
    )
}
