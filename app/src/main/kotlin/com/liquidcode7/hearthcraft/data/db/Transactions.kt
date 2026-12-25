package com.liquidcode7.hearthcraft.data.db

import androidx.room.withTransaction

/** Runs several saves as one: either all of them happen or none do. */
interface Transactions {
    suspend fun <T> run(block: suspend () -> T): T
}

class RoomTransactions(private val db: HearthCraftDatabase) : Transactions {
    override suspend fun <T> run(block: suspend () -> T): T = db.withTransaction { block() }
}
