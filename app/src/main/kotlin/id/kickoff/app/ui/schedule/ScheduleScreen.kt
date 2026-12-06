package id.kickoff.app.ui.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.kickoff.app.ui.components.EmptyState
import id.kickoff.app.ui.components.matchGroups
import id.kickoff.app.util.ShareText
import id.kickoff.app.util.formatDayHeader
import id.kickoff.app.util.formatDayNumber
import id.kickoff.app.util.formatDayShort
import id.kickoff.app.util.shareText
import java.time.LocalDate

@Composable
fun ScheduleScreen(padding: PaddingValues, vm: ScheduleViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val today = LocalDate.now(state.zone)
    val days = (-3L..10L).map { today.plusDays(it) }
    val dayListState = rememberLazyListState()

    Column(Modifier.padding(padding).fillMaxSize()) {
        LazyRow(
            state = dayListState,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(days, key = { it.toString() }) { day ->
                FilterChip(
                    selected = day == state.date,
                    onClick = { vm.selectDate(day) },
                    label = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (day == today) "Hari ini" else formatDayShort(day))
                            Text(formatDayNumber(day), style = MaterialTheme.typography.labelSmall)
                        }
                    },
                )
            }
        }
        if (state.leagueChips.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "all") {
                    FilterChip(
                        selected = state.leagueFilter == null,
                        onClick = { vm.selectLeague(null) },
                        label = { Text("Semua") },
                    )
                }
                items(state.leagueChips, key = { it.first }) { chip ->
                    FilterChip(
                        selected = state.leagueFilter == chip.first,
                        onClick = { vm.selectLeague(chip.first) },
                        label = { Text(chip.second) },
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                formatDayHeader(state.date),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                enabled = state.groups.isNotEmpty(),
                onClick = {
                    shareText(context, ShareText.day(state.date, state.groups, state.zone, state.use24h))
                },
            ) { Text("↗ Bagikan") }
        }
        if (state.loading) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        }

        when {
            state.groups.isNotEmpty() -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                matchGroups(state.groups, state.zone, state.use24h)
            }
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.error -> EmptyState(
                title = "Gagal memuat jadwal",
                message = "Periksa koneksi internet lalu coba lagi.",
                actionLabel = "Coba lagi",
                onAction = vm::refresh,
            )
            else -> EmptyState(
                title = "Tidak ada pertandingan",
                message = "Belum ada laga di tanggal ini untuk liga yang ditampilkan.",
                actionLabel = "Muat ulang",
                onAction = vm::refresh,
            )
        }
    }
}
