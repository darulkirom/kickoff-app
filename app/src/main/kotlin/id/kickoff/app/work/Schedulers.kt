package id.kickoff.app.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncScheduler @Inject constructor(@ApplicationContext private val context: Context) {
    fun schedule(minutes: Int) {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(maxOf(15, minutes).toLong(), TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork("kickoff-sync", ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}

@Singleton
class ReminderScheduler @Inject constructor(@ApplicationContext private val context: Context) {
    fun schedule(matchId: Long, triggerAt: Long) {
        val delay = maxOf(0L, triggerAt - System.currentTimeMillis())
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ReminderWorker.KEY_MATCH_ID to matchId))
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork("reminder-$matchId", ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(matchId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork("reminder-$matchId")
    }
}
