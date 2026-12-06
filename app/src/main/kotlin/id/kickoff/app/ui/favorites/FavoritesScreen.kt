package id.kickoff.app.ui.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.kickoff.app.data.local.FavoriteEntity
import id.kickoff.app.data.prefs.SettingsRepository
import id.kickoff.app.data.repo.KickoffRepository
import id.kickoff.app.ui.components.EmptyState
import id.kickoff.app.ui.components.LeagueGroup
import id.kickoff.app.ui.components.groupedByLeague
import id.kickoff.app.ui.components.matchGroups
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

data class FavoritesUiState(
    val favorites: List<FavoriteEntity> = emptyList(),
    val groups: List<LeagueGroup> = emptyList(),
    val zone: ZoneId = ZoneId.systemDefault(),
    val use24h: Boolean = true,
)

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val repo: KickoffRepository,
    settingsRepo: SettingsRepository,
) : ViewModel() {

    val state: StateFlow<FavoritesUiState> = combine(
        repo.observeFavorites(),
        repo.observeFavoriteUpcoming(Instant.now().minusSeconds(3 * 3600)),
        settingsRepo.settings,
    ) { favs, matches, s ->
        FavoritesUiState(
            favorites = favs.sortedBy { it.ref },
            groups = matches.groupedByLeague(),
            zone = s.zone.toZoneId(),
            use24h = s.use24h,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FavoritesUiState())

    fun remove(item: FavoriteEntity) {
        viewModelScope.launch { repo.toggleFavorite(item.kind, item.ref) }
    }
}

@Composable
fun FavoritesScreen(padding: PaddingValues, vm: FavoritesViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    if (state.favorites.isEmpty()) {
        EmptyState(
            title = "Belum ada favorit",
            message = "Buka tab Klasemen, lalu ketuk sebuah tim atau tombol \"Favoritkan liga ini\" untuk menambahkannya.",
            modifier = Modifier.padding(padding),
        )
        return
    }
    LazyColumn(
        modifier = Modifier.padding(padding).fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item(key = "chips") {
            Text(
                "Favoritmu (ketuk untuk menghapus)",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.favorites, key = { it.kind + it.ref }) { fav ->
                    AssistChip(
                        onClick = { vm.remove(fav) },
                        label = { Text("★ " + fav.ref) },
                    )
                }
            }
            Text(
                "Laga mendatang",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
        if (state.groups.isEmpty()) {
            item(key = "none") {
                Text(
                    "Belum ada laga mendatang dari favoritmu.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        } else {
            matchGroups(state.groups, state.zone, state.use24h)
        }
    }
}
