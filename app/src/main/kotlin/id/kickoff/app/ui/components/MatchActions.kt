package id.kickoff.app.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Notifications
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.shape.RoundedCornerShape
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

    ModalBottomSheet(onDismissRequest = onDismiss, shape = MaterialTheme.shapes.large.let { androidx.compose.foundation.shape.RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) }) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 20.dp)) {
            MatchCard(match = match, zone = zone, use24h = use24h, onClick = {})
            Text(
                formatDateTime(match.kickoff, zone, use24h),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                textAlign = TextAlign.Center,
            )
            if (match.channels.isNotEmpty()) {
                Text(
                    "Siaran: " + match.channels.joinToString(", ") { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    textAlign = TextAlign.Center,
                )
            }
            val actions = buildList<Triple<ImageVector, String, () -> Unit>> {
                if (canRemind || hasReminder) {
                    add(
                        Triple(
                            if (hasReminder) Icons.Rounded.Close else Icons.Rounded.Notifications,
                            if (hasReminder) "Batalkan pengingat" else "Ingatkan saya sebelum kickoff",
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
                        },
                    )
                }
                add(Triple(Icons.Rounded.Share, "Bagikan laga ini") { shareText(context, ShareText.match(match, zone, use24h)) })
                add(Triple(Icons.Rounded.Star, "Lihat tim ${match.homeTeam}") { onOpenTeam(match.homeTeam) })
                add(Triple(Icons.Rounded.Star, "Lihat tim ${match.awayTeam}") { onOpenTeam(match.awayTeam) })
            }
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 12.dp)) {
                actions.forEachIndexed { index, (icon, label, onClick) ->
                    ActionRow(icon, label, segmentShape(index, actions.size), onClick)
                }
            }
        }
    }
}

private fun segmentShape(index: Int, count: Int): Shape {
    val outer = 20.dp
    val inner = 4.dp
    return RoundedCornerShape(
        topStart = if (index == 0) outer else inner,
        topEnd = if (index == 0) outer else inner,
        bottomStart = if (index == count - 1) outer else inner,
        bottomEnd = if (index == count - 1) outer else inner,
    )
}

@Composable
private fun ActionRow(icon: ImageVector, label: String, shape: Shape, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(40.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
