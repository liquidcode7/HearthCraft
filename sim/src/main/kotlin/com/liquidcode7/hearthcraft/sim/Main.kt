package com.liquidcode7.hearthcraft.sim

import java.io.File
import java.net.BindException
import java.net.Inet4Address
import java.net.NetworkInterface
import kotlin.system.exitProcess

private const val DEFAULT_PORT = 8770
private const val DATA_FOLDER = "app/src/main/assets/data"

fun main(args: Array<String>) {
    try {
        val folder = File(DATA_FOLDER)
        if (args.firstOrNull() == "serve") serve(folder, Options(args.drop(1)))
        else println(runCli(GameData.load(folder), args.toList()))
    } catch (e: BadSetup) {
        System.err.println(e.message)
        exitProcess(1)
    }
}

private fun serve(folder: File, options: Options) {
    options.allowOnly(setOf("port"))
    val port = options.int("port") ?: DEFAULT_PORT
    if (port !in 1..65535) throw BadSetup("The port has to be 1 to 65535.")
    GameData.load(folder)   // so a broken data file shows up now and not in the browser
    try {
        startServer(port) { GameData.load(folder) }
    } catch (e: BindException) {
        throw BadSetup("Port $port is already in use. Pick another with --port.")
    }
    println("The simulator is running. Ctrl+C stops it.")
    println("  On this computer:    http://localhost:$port")
    homeAddresses().forEach { println("  On the home network: http://$it:$port") }
    Thread.currentThread().join()   // stay up until Ctrl+C
}

private fun homeAddresses(): List<String> =
    NetworkInterface.getNetworkInterfaces().toList()
        .filter { it.isUp && !it.isLoopback && !it.name.startsWith("docker") && !it.name.startsWith("br-") }   // Docker's own networks aren't home
        .flatMap { it.inetAddresses.toList() }
        .filter { it is Inet4Address && it.isSiteLocalAddress }
        .map { it.hostAddress }
