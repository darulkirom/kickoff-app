package id.kickoff.app.ui.live

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.kickoff.app.data.prefs.SettingsRepository
import id.kickoff.app.data.repo.KickoffRepository
import id.kickoff.app.ui.components.EmptyState
import id.kickoff.app.ui.components.LeagueGroup
import id.kickoff.app.ui.components.groupedByLeague
import id.kickoff.app.ui.components.matchGroups
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZoneId
import javax.inject.Inject

data class LiveUiState(
    val groups: List<LeagueGroup> = emptyList(),
    val zone: ZoneId = ZoneId.systemDefault(),
    val use24h: Boolean = true,
)

@HiltViewModel
class LiveViewModel @Inject constructor(
    private val repo: KickoffRepository,
    settingsRepo: SettingsRepository,
) : ViewModel() {

    val state: StateFlow<LiveUiState> = combine(repo.observeLive(), settingsRepo.settings) { matches, s ->
        LiveUiState(
            groups = matches.filter { it.league !in s.hiddenLeagues }.groupedByLeague(),
            zone = s.zone.toZoneId(),
            use24h = s.use24h,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LiveUiState())

    fun refresh() {
        viewModelScope.launch { repo.refreshLive() }
    }
}

@Composable
fun LiveScreen(padding: PaddingValues, vm: LiveViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                vm.refresh()
                delay(30_000)
            }
        }
    }
    if (state.groups.isEmpty()) {
        EmptyState(
            title = "Belum ada laga yang sedang berlangsung",
            message = "Halaman ini diperbarui otomatis tiap 30 detik.",
            modifier = Modifier.padding(padding),
        )
    } else {
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            matchGroups(state.groups, state.zone, state.use24h)
        }
    }
}
