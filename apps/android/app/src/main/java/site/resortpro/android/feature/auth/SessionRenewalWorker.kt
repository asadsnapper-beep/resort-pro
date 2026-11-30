package site.resortpro.android.feature.auth

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import site.resortpro.android.ResortProApplication

/** Best effort: Android can defer background work and cannot renew while offline. */
class SessionRenewalWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repository = (applicationContext as ResortProApplication).container.authRepository
        return if (repository.renewSavedSession()) Result.success() else Result.retry()
    }

    companion object {
        private const val UNIQUE_WORK = "resortpro-session-renewal"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<SessionRenewalWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK, ExistingPeriodicWorkPolicy.KEEP, request,
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK)
        }
    }
}
