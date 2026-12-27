package com.liquidcode7.hearthcraft.data.repository

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.await
import com.liquidcode7.hearthcraft.worker.HohWorker
import com.liquidcode7.hearthcraft.worker.WoundRecoveryWorker
import com.liquidcode7.hearthcraft.worker.enqueueAndWait
import com.liquidcode7.hearthcraft.worker.recoveryWorkName
import com.liquidcode7.hearthcraft.worker.treatmentTag
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject

/** What Android remembers about a job. [isOver] means it will never run again, however it went. */
data class Job(val isOver: Boolean, val tags: Set<String>)

/** The background jobs that end each timer. An interface so tests can lose one. */
interface Jobs {
    /** Null if Android has no record of it. */
    suspend fun find(workId: String): Job?
    suspend fun queue(request: WorkRequest)
    suspend fun cancel(workId: String)
    suspend fun queueRestIfMissing(memberId: String, waitMs: Long)
    suspend fun queueTreatmentIfMissing(memberId: String, waitMs: Long)
}

class AndroidJobs @Inject constructor(@ApplicationContext private val context: Context) : Jobs {
    private val work get() = WorkManager.getInstance(context)

    override suspend fun find(workId: String): Job? =
        work.getWorkInfoByIdFlow(UUID.fromString(workId)).first()?.let { Job(it.state.isFinished, it.tags) }

    override suspend fun queue(request: WorkRequest) = work.enqueueAndWait(request)

    override suspend fun cancel(workId: String) {
        work.cancelWorkById(UUID.fromString(workId)).await()
    }

    override suspend fun queueRestIfMissing(memberId: String, waitMs: Long) {
        // KEEP does nothing if they already have a rest that hasn't ended.
        work.enqueueUniqueWork(recoveryWorkName(memberId), ExistingWorkPolicy.KEEP, WoundRecoveryWorker.buildRequest(memberId, waitMs)).await()
    }

    override suspend fun queueTreatmentIfMissing(memberId: String, waitMs: Long) {
        if (work.getWorkInfosByTagFlow(treatmentTag(memberId)).first().any { !it.state.isFinished }) return
        work.enqueueAndWait(HohWorker.buildRequest(memberId, waitMs))
    }
}
