package id.kickoff.app.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
import id.kickoff.app.util.formatTime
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

/** Dipakai MatchCard saat tidak diberi onClick: membuka sheet aksi laga. */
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

@OptIn(ExperimentalMaterial3Api::class)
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
    val colors = MaterialTheme.colorScheme
    val reminders by vm.reminderIds.collectAsStateWithLifecycle()
    val hasReminder = match.id in reminders
    val canRemind = match.status == MatchStatus.SCHEDULED && match.kickoff.isAfter(Instant.now())
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.toggleReminder(match)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Text(
                match.leagueName,
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TeamColumn(match.homeLogo, match.homeTeam, Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(100.dp)) {
                    if (match.status == MatchStatus.SCHEDULED) {
                        Text(formatTime(match.kickoff, zone, use24h), style = MaterialTheme.typography.headlineMedium, color = colors.primary)
                    } else {
                        Text("${match.homeScore ?: 0} - ${match.awayScore ?: 0}", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            match.minute ?: if (match.status == MatchStatus.FINISHED) "FT" else "LIVE",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (match.status == MatchStatus.LIVE) colors.error else colors.onSurfaceVariant,
                        )
                    }
                }
                TeamColumn(match.awayLogo, match.awayTeam, Modifier.weight(1f))
            }
            Text(
                formatDateTime(match.kickoff, zone, use24h),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                textAlign = TextAlign.Center,
            )
            if (match.channels.isNotEmpty()) {
                Text(
                    "Siaran: " + match.channels.joinToString(", ") { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.padding(top = 12.dp))
            if (canRemind || hasReminder) {
                ActionRow(
                    icon = if (hasReminder) Icons.Rounded.Close else Icons.Rounded.Notifications,
                    label = if (hasReminder) "Batalkan pengingat" else "Ingatkan saya sebelum kickoff",
                ) {
                    val needsPermission = !hasReminder &&
                        Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    if (needsPermission) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        vm.toggleReminder(match)
                    }
                }
            }
            ActionRow(Icons.Rounded.Share, "Bagikan laga ini") {
                shareText(context, ShareText.match(match, zone, use24h))
            }
            ActionRow(Icons.Rounded.Star, "Lihat tim ${match.homeTeam}") { onOpenTeam(match.homeTeam) }
            ActionRow(Icons.Rounded.Star, "Lihat tim ${match.awayTeam}") { onOpenTeam(match.awayTeam) }
        }
    }
}

@Composable
private fun TeamColumn(logo: String?, name: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TeamLogo(logo, name, 56.dp)
        Text(name, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 2)
    }
}

@Composable
private fun ActionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
