package com.example.locationtracker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * Runs only when WorkManager confirms network connectivity (see
 * LocationTrackingService.scheduleSyncOnceOnline). Uploads any location
 * rows logged while offline, then marks them synced.
 *
 * This is the piece you customize to send the trail somewhere you can
 * check remotely. See README.md for a free Firebase option, or swap in
 * your own HTTP endpoint / email step below.
 */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val dao = LocationDatabase.getInstance(applicationContext).locationDao()
        val pending = dao.getUnsynced()
        if (pending.isEmpty()) return Result.success()

        return try {
            // TODO: replace with your real upload call, e.g.:
            //   FirebaseFirestore.getInstance().collection("locations").add(point)
            // or a plain HTTP POST to your own free-tier backend.
            uploadStub(pending)

            pending.forEach { dao.update(it.copy(synced = true)) }
            Result.success()
        } catch (e: Exception) {
            Result.retry() // no/flaky connection after all — try again next window
        }
    }

    private fun uploadStub(points: List<LocationEntity>) {
        // Intentionally empty placeholder — wire up your chosen free backend here.
    }
}
