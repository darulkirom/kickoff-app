package id.kickoff.app.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import id.kickoff.app.data.prefs.SettingsRepository
import id.kickoff.app.data.repo.KickoffRepository
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repo: KickoffRepository,
    private val settingsRepo: SettingsRepository,
    private val reminders: ReminderScheduler,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val today = LocalDate.now(ZoneOffset.UTC)
        repo.refreshLeagues()
        val range = repo.refreshRange(today.minusDays(1), today.plusDays(7))
        repo.refreshLive()
        scheduleFavoriteReminders()
        repo.pruneOld()
        return if (range.isFailure && runAttemptCount < 3) Result.retry() else Result.success()
    }

    private suspend fun scheduleFavoriteReminders() {
        val lead = settingsRepo.settings.first().reminderLeadMinutes
        val now = System.currentTimeMillis()
        val existing = repo.pendingReminders().map { it.matchId }.toSet()
        repo.observeFavoriteUpcoming(Instant.ofEpochMilli(now)).first().forEach { match ->
            if (match.id in existing) return@forEach
            val trigger = match.kickoff.toEpochMilli() - lead * 60_000L
            if (trigger > now) {
                repo.saveReminder(match.id, trigger)
                reminders.schedule(match.id, trigger)
            }
        }
    }
}
