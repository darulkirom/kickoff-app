package id.kickoff.app.ui.schedule

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.kickoff.app.ui.components.BouncySurface
import id.kickoff.app.ui.components.EmptyState
import id.kickoff.app.ui.components.matchGroups
import id.kickoff.app.util.ShareText
import id.kickoff.app.util.formatDayHeader
import id.kickoff.app.util.formatDayShort
import id.kickoff.app.util.shareText
import java.time.LocalDate

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ScheduleScreen(padding: PaddingValues, vm: ScheduleViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val today = LocalDate.now(state.zone)
    val days = (-3L..10L).map { today.plusDays(it) }
    val dayListState = rememberLazyListState()
    LaunchedEffect(Unit) { dayListState.scrollToItem(2) }

    Column(Modifier.padding(padding).fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                formatDayHeader(state.date),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                enabled = state.groups.isNotEmpty(),
                onClick = { shareText(context, ShareText.day(state.date, state.groups, state.zone, state.use24h)) },
            ) { Icon(Icons.Rounded.Share, contentDescription = "Bagikan jadwal hari ini") }
        }
        LazyRow(
            state = dayListState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(days, key = { it.toString() }) { day ->
                DayPill(day, isToday = day == today, selected = day == state.date) { vm.selectDate(day) }
            }
        }
        if (state.leagueChips.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "all") {
                    FilterChip(
                        selected = state.leagueFilter == null,
                        onClick = { vm.selectLeague(null) },
                        label = { Text("Semua") },
                        shape = RoundedCornerShape(10.dp),
                    )
                }
                items(state.leagueChips, key = { it.first }) { chip ->
                    FilterChip(
                        selected = state.leagueFilter == chip.first,
                        onClick = { vm.selectLeague(chip.first) },
                        label = { Text(chip.second) },
                        shape = RoundedCornerShape(10.dp),
                    )
                }
            }
        }
        if (state.loading) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp))
        } else {
            Spacer(Modifier.height(6.dp))
        }

        when {
            state.groups.isNotEmpty() -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                matchGroups(state.groups, state.zone, state.use24h)
            }
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LoadingIndicator()
            }
            state.error -> EmptyState(
                title = "Gagal memuat jadwal",
                message = "Periksa koneksi internet lalu coba lagi.",
                actionLabel = "Coba lagi",
                onAction = vm::refresh,
                icon = Icons.Rounded.Warning,
            )
            else -> EmptyState(
                title = "Tidak ada pertandingan",
                message = "Belum ada laga di tanggal ini untuk liga yang ditampilkan.",
                actionLabel = "Muat ulang",
                onAction = vm::refresh,
                icon = Icons.Rounded.DateRange,
            )
        }
    }
}

@Composable
private fun DayPill(day: LocalDate, isToday: Boolean, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (selected) colors.primary else colors.surfaceContainerHigh, label = "dayBg")
    val fg = if (selected) colors.onPrimary else colors.onSurface
    BouncySurface(
        onClick = onClick,
        shape = if (selected) RoundedCornerShape(30.dp) else RoundedCornerShape(18.dp),
        color = bg,
        modifier = Modifier.width(if (selected) 64.dp else 58.dp).height(76.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                formatDayShort(day),
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                textAlign = TextAlign.Center,
            )
            Text(day.dayOfMonth.toString(), style = MaterialTheme.typography.titleLarge, color = fg)
            Box(
                Modifier
                    .padding(top = 2.dp)
                    .size(5.dp)
                    .background(if (isToday) fg else bg, CircleShape),
            )
        }
    }
}
