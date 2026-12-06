package id.kickoff.app.ui.team

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.kickoff.app.data.prefs.SettingsRepository
import id.kickoff.app.data.repo.KickoffRepository
import id.kickoff.app.domain.FavoriteKind
import id.kickoff.app.domain.Match
import id.kickoff.app.domain.MatchStatus
import id.kickoff.app.ui.components.MatchCard
import id.kickoff.app.ui.components.TeamLogo
import id.kickoff.app.util.ShareText
import id.kickoff.app.util.shareText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

data class TeamUiState(
    val name: String = "",
    val logo: String? = null,
    val upcoming: List<Match> = emptyList(),
    val recent: List<Match> = emptyList(),
    val favorite: Boolean = false,
    val loading: Boolean = true,
    val zone: ZoneId = ZoneId.systemDefault(),
    val use24h: Boolean = true,
)

@HiltViewModel
class TeamViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: KickoffRepository,
    settingsRepo: SettingsRepository,
) : ViewModel() {

    private val name: String = savedStateHandle.get<String>("name").orEmpty()
    private val loading = MutableStateFlow(true)

    val state: StateFlow<TeamUiState> = combine(
        repo.observeTeamMatches(name),
        settingsRepo.settings,
        repo.observeFavorites(),
        loading,
    ) { matches, s, favs, isLoading ->
        val cutoff = Instant.now().minusSeconds(3 * 3600)
        val upcoming = matches.filter { it.status == MatchStatus.LIVE || (it.status != MatchStatus.FINISHED && it.kickoff.isAfter(cutoff)) }
            .sortedBy { it.kickoff }
        val recent = matches.filter { it !in upcoming }.sortedByDescending { it.kickoff }
        val sample = matches.firstOrNull()
        TeamUiState(
            name = name,
            logo = sample?.let { if (it.homeTeam == name) it.homeLogo else it.awayLogo },
            upcoming = upcoming,
            recent = recent,
            favorite = favs.any { it.kind == FavoriteKind.TEAM && it.ref == name },
            loading = isLoading,
            zone = s.zone.toZoneId(),
            use24h = s.use24h,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TeamUiState(name = name))

    init {
        viewModelScope.launch {
            repo.refreshTeam(name)
            loading.value = false
        }
    }

    fun toggleFavorite() {
        viewModelScope.launch { repo.toggleFavorite(FavoriteKind.TEAM, name) }
    }
}

@Composable
fun TeamScreen(padding: PaddingValues, vm: TeamViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.padding(padding).fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item(key = "header") {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TeamLogo(state.logo, state.name, 48.dp)
                Spacer(Modifier.width(12.dp))
                Text(state.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            }
            Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = vm::toggleFavorite) {
                    Text(if (state.favorite) "★ Favorit" else "☆ Favoritkan")
                }
                TextButton(onClick = {
                    shareText(context, ShareText.team(state.name, state.upcoming, state.zone, state.use24h))
                }) { Text("↗ Bagikan") }
            }
        }
        if (state.upcoming.isNotEmpty()) {
            item(key = "uh") { SectionLabel("Laga mendatang") }
            items(state.upcoming, key = { "u-${it.id}" }) { MatchCard(it, state.zone, state.use24h) }
        }
        if (state.recent.isNotEmpty()) {
            item(key = "rh") { SectionLabel("Hasil terakhir") }
            items(state.recent, key = { "r-${it.id}" }) { MatchCard(it, state.zone, state.use24h) }
        }
        if (state.upcoming.isEmpty() && state.recent.isEmpty() && !state.loading) {
            item(key = "empty") {
                Text(
                    "Belum ada data laga untuk tim ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}
