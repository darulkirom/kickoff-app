package id.kickoff.app.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.kickoff.app.data.prefs.SettingsRepository
import id.kickoff.app.data.repo.KickoffRepository
import id.kickoff.app.domain.Match
import id.kickoff.app.domain.MatchStatus
import id.kickoff.app.util.ShareText
import id.kickoff.app.util.formatDateTime
import id.kickoff.app.util.shareText
import id.kickoff.app.work.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** Dipakai MatchCard saat tidak diberi onClick: membuka dialog aksi laga. */
val LocalMatchClick = compositionLocalOf<(Match) -> Unit> { {} }

@HiltViewModel
class MatchActionsViewModel @Inject constructor(
    private val repo: KickoffRepository,
    private val scheduler: ReminderScheduler,
    private val settingsRepo: SettingsRepository,
) : ViewModel() {

    val reminderIds: StateFlow<Set<Long>> = repo.observeReminderIds()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun toggleReminder(match: Match) {
        viewModelScope.launch {
            if (match.id in reminderIds.value) {
                repo.deleteReminder(match.id)
                scheduler.cancel(match.id)
            } else {
                val lead = settingsRepo.settings.first().reminderLeadMinutes
                val now = System.currentTimeMillis()
                val trigger = maxOf(match.kickoff.toEpochMilli() - lead * 60_000L, now + 3_000L)
                repo.saveReminder(match.id, trigger)
                scheduler.schedule(match.id, trigger)
            }
        }
    }
}

@Composable
fun MatchActionsDialog(
    match: Match,
    zone: ZoneId,
    use24h: Boolean,
    onDismiss: () -> Unit,
    onOpenTeam: (String) -> Unit,
    vm: MatchActionsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val reminders by vm.reminderIds.collectAsStateWithLifecycle()
    val hasReminder = match.id in reminders
    val canRemind = match.status == MatchStatus.SCHEDULED && match.kickoff.isAfter(Instant.now())
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.toggleReminder(match)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${match.homeTeam} vs ${match.awayTeam}") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text(match.leagueName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(formatDateTime(match.kickoff, zone, use24h), style = MaterialTheme.typography.bodyMedium)
                if (match.status != MatchStatus.SCHEDULED) {
                    Text(
                        "Skor ${match.homeScore ?: 0}-${match.awayScore ?: 0}" + (match.minute?.let { " ($it)" } ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (match.channels.isNotEmpty()) {
                    Text(
                        "Siaran: " + match.channels.joinToString(", ") { it.name },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (canRemind || hasReminder) {
                    TextButton(onClick = {
                        val needsPermission = !hasReminder &&
                            Build.VERSION.SDK_INT >= 33 &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                            PackageManager.PERMISSION_GRANTED
                        if (needsPermission) {
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            vm.toggleReminder(match)
                        }
                    }) { Text(if (hasReminder) "🔔 Batalkan pengingat" else "🔔 Ingatkan saya") }
                }
                TextButton(onClick = { shareText(context, ShareText.match(match, zone, use24h)) }) {
                    Text("↗ Bagikan")
                }
                TextButton(onClick = { onOpenTeam(match.homeTeam) }) { Text("Lihat tim: ${match.homeTeam}") }
                TextButton(onClick = { onOpenTeam(match.awayTeam) }) { Text("Lihat tim: ${match.awayTeam}") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } },
    )
}
