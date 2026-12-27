package com.liquidcode7.hearthcraft.ui.viewmodel

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** The time, again and again, for anything that changes by the clock. */
fun ticking(everyMs: Long): Flow<Long> = flow {
    while (true) {
        emit(System.currentTimeMillis())
        delay(everyMs)
    }
}

/** Often enough for things that take hours. */
const val A_MINUTE_MS = 60_000L
