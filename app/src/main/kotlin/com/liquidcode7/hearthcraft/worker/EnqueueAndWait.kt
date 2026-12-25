package com.liquidcode7.hearthcraft.worker

import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.await

/**
 * Hands a job to Android and waits until it's safely stored.
 *
 * Call this last, inside the transaction that saves the job's session. If the app dies
 * before the transaction finishes, the job finds no session and pays nothing, and the
 * player still has what they put in. If it dies after, the job is already stored.
 */
suspend fun WorkManager.enqueueAndWait(request: WorkRequest) {
    enqueue(request).await()
}
