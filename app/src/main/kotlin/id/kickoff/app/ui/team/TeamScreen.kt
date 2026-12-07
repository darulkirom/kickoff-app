package id.kickoff.app.ui.team

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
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
import id.kickoff.app.ui.components.groupShape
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
    val colors = MaterialTheme.colorScheme

    LazyColumn(
        modifier = Modifier.padding(padding).fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item(key = "header") {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(Brush.linearGradient(listOf(colors.primaryContainer, colors.tertiaryContainer)))
                    .padding(24.dp),
            ) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    TeamLogo(state.logo, state.name, 88.dp)
                    Spacer(Modifier.size(12.dp))
                    Text(
                        state.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.size(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = vm::toggleFavorite) {
                            Icon(
                                if (state.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (state.favorite) "Favorit" else "Favoritkan")
                        }
                        OutlinedButton(onClick = {
                            shareText(context, ShareText.team(state.name, state.upcoming, state.zone, state.use24h))
                        }) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Bagikan")
                        }
                    }
                }
            }
        }
        if (state.upcoming.isNotEmpty()) {
            item(key = "uh") { SectionLabel("Laga mendatang") }
            itemsIndexed(state.upcoming, key = { _, m -> "u-${m.id}" }) { index, match ->
                MatchCard(match, state.zone, state.use24h, Modifier.animateItem(), groupShape(index, state.upcoming.size))
            }
        }
        if (state.recent.isNotEmpty()) {
            item(key = "rh") { SectionLabel("Hasil terakhir") }
            itemsIndexed(state.recent, key = { _, m -> "r-${m.id}" }) { index, match ->
                MatchCard(match, state.zone, state.use24h, Modifier.animateItem(), groupShape(index, state.recent.size))
            }
        }
        if (state.upcoming.isEmpty() && state.recent.isEmpty() && !state.loading) {
            item(key = "empty") {
                Text(
                    "Belum ada data laga untuk tim ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
    )
}
