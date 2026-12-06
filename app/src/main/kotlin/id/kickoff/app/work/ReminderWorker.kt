package id.kickoff.app.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import id.kickoff.app.data.prefs.SettingsRepository
import id.kickoff.app.data.repo.KickoffRepository
import id.kickoff.app.domain.MatchStatus
import id.kickoff.app.util.formatTime
import kotlinx.coroutines.flow.first

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repo: KickoffRepository,
    private val settingsRepo: SettingsRepository,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val id = inputData.getLong(KEY_MATCH_ID, -1L)
        if (id < 0) return Result.success()
        val match = repo.getMatch(id)
        if (match != null && match.status != MatchStatus.FINISHED) {
            val s = settingsRepo.settings.first()
            val time = formatTime(match.kickoff, s.zone.toZoneId(), s.use24h)
            Notifier.show(
                applicationContext,
                id.toInt(),
                "${match.homeTeam} vs ${match.awayTeam}",
                "Kickoff $time · ${match.leagueName}",
            )
        }
        repo.deleteReminder(id)
        return Result.success()
    }

    companion object {
        const val KEY_MATCH_ID = "matchId"
    }
}
