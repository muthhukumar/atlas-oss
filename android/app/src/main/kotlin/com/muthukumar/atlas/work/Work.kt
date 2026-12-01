package com.muthukumar.atlas.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.muthukumar.atlas.data.ContentPipeline.Outcome
import com.muthukumar.atlas.graph
import com.muthukumar.atlas.model.ContentState
import com.muthukumar.atlas.model.ReadStatus
import java.util.concurrent.TimeUnit

/**
 * Background jobs for the offline library (06-offline-library.md). Every job needs a network and
 * is unique per source, so a source is never fetched twice at once.
 */
object Work {
    private const val SOURCE = "sourceId"
    private const val FORCE = "force"
    private const val BACKFILL = "backfill"

    fun fetch(ctx: Context, sourceId: String, force: Boolean, backfill: Boolean) {
        val req = OneTimeWorkRequestBuilder<ExtractWorker>()
            .setInputData(workDataOf(SOURCE to sourceId, FORCE to force, BACKFILL to backfill))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).apply { if (backfill) setRequiresBatteryNotLow(true) }.build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag("extract")
            .build()
        WorkManager.getInstance(ctx).enqueueUniqueWork("extract-$sourceId", if (force) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP, req)
    }

    /** New saves fetch images on any network; the backfill waits for Wi-Fi. */
    fun images(ctx: Context, sourceId: String, backfill: Boolean) {
        val req = OneTimeWorkRequestBuilder<ImagesWorker>()
            .setInputData(workDataOf(SOURCE to sourceId))
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(if (backfill) NetworkType.UNMETERED else NetworkType.CONNECTED)
                    .setRequiresStorageNotLow(true)
                    .apply { if (backfill) setRequiresBatteryNotLow(true) }
                    .build(),
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 60, TimeUnit.SECONDS)
            .addTag("images")
            .build()
        WorkManager.getInstance(ctx).enqueueUniqueWork("images-$sourceId", ExistingWorkPolicy.KEEP, req)
    }

    /** Looks for anything without a local copy (the backfill, and waiting sources) and queues it. */
    fun sweep(ctx: Context) {
        val req = OneTimeWorkRequestBuilder<SweepWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(ctx).enqueueUniqueWork("sweep", ExistingWorkPolicy.REPLACE, req)
    }

    /** Every 15 minutes while anything is waiting (cheap when nothing is). */
    fun schedulePeriodic(ctx: Context) {
        val req = PeriodicWorkRequestBuilder<SweepWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("sweep-periodic", ExistingPeriodicWorkPolicy.KEEP, req)
    }

    internal fun input(p: WorkerParameters) = Triple(p.inputData.getString(SOURCE).orEmpty(), p.inputData.getBoolean(FORCE, false), p.inputData.getBoolean(BACKFILL, false))
}

class ExtractWorker(ctx: Context, private val params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val (id, force, backfill) = Work.input(params)
        val session = applicationContext.graph.readySession() ?: return Result.success()
        return when (session.pipeline.fetch(id, force)) {
            Outcome.Ready -> { Work.images(applicationContext, id, backfill); Result.success() }
            // Still extracting on the laptop: come back shortly (exponential backoff from 30 s).
            Outcome.Working -> if (runAttemptCount < 8) Result.retry() else Result.success()
            Outcome.Waiting, Outcome.Failed, Outcome.Gone -> Result.success()
        }
    }
}

class ImagesWorker(ctx: Context, private val params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val (id, _, _) = Work.input(params)
        val session = applicationContext.graph.readySession() ?: return Result.success()
        return if (session.pipeline.images(id) || runAttemptCount >= 3) Result.success() else Result.retry()
    }
}

class SweepWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val session = applicationContext.graph.readySession() ?: return Result.success()
        val lib = session.store.library.value
        val local = session.content.dao.indexNow().associateBy { it.sourceId }
        val now = System.currentTimeMillis()
        // Keeps the saved laptop address if it answers; otherwise finds the server on Wi-Fi.
        val hasServer = ServerFinder.ensure(applicationContext, session) != null
        // Continue reading first, then everything else by most recently saved.
        val order = lib.liveSources.sortedWith(compareBy({ it.status != ReadStatus.Reading }, { -it.createdAt }))
        for (s in order) {
            val onDevice = local[s.id]
            if (session.pipeline.wantsFetch(s, onDevice != null, now)) {
                // Without a laptop, only sources another device already extracted can be fetched.
                if (!hasServer && s.contentState != ContentState.Ready) continue
                Work.fetch(applicationContext, s.id, force = false, backfill = now - s.createdAt > 3_600_000L)
            } else if (onDevice != null && !onDevice.imagesDone) {
                Work.images(applicationContext, s.id, backfill = now - s.createdAt > 3_600_000L)
            }
        }
        session.actions.purgeTrash()
        return Result.success()
    }
}
