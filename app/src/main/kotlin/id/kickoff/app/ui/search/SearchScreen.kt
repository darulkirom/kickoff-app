package id.kickoff.app.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.kickoff.app.data.repo.KickoffRepository
import id.kickoff.app.data.repo.TeamDirectory
import id.kickoff.app.domain.FavoriteKind
import id.kickoff.app.domain.SearchResult
import id.kickoff.app.ui.components.TeamLogo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repo: KickoffRepository,
    private val directory: TeamDirectory,
) : ViewModel() {

    val query = MutableStateFlow("")

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val results: StateFlow<SearchResult> = query
        .debounce(250)
        .map { it.trim() }
        .distinctUntilChanged()
        .mapLatest { q ->
            if (q.length < 2) {
                SearchResult(emptyList(), emptyList())
            } else {
                val local = repo.search(q)
                val remote = directory.search(q)
                SearchResult(
                    teams = (remote + local.teams).distinctBy { it.name }.sortedBy { it.name }.take(60),
                    leagues = local.leagues,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchResult(emptyList(), emptyList()))

    val favoriteLeagues: StateFlow<Set<String>> = repo.observeFavorites()
        .map { list -> list.filter { it.kind == FavoriteKind.LEAGUE }.map { it.ref }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun setQuery(value: String) {
        query.value = value
    }

    fun toggleLeague(code: String) {
        viewModelScope.launch { repo.toggleFavorite(FavoriteKind.LEAGUE, code) }
    }
}

@Composable
fun SearchScreen(
    padding: PaddingValues,
    onOpenTeam: (String) -> Unit,
    vm: SearchViewModel = hiltViewModel(),
) {
    val query by vm.query.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    val favLeagues by vm.favoriteLeagues.collectAsStateWithLifecycle()

    Column(Modifier.padding(padding).fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = vm::setQuery,
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            placeholder = { Text("Cari tim atau liga") },
            singleLine = true,
        )
        if (query.trim().length < 2) {
            Text(
                "Ketik minimal 2 huruf.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        } else if (results.teams.isEmpty() && results.leagues.isEmpty()) {
            Text(
                "Tidak ada hasil untuk \"${query.trim()}\".",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
            if (results.leagues.isNotEmpty()) {
                item(key = "lh") { Header("Liga (ketuk untuk favorit)") }
                items(results.leagues, key = { "l-${it.code}" }) { league ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { vm.toggleLeague(league.code) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TeamLogo(league.logo, league.name, 24.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(league.name, modifier = Modifier.weight(1f))
                        Text(if (league.code in favLeagues) "★" else "☆")
                    }
                }
            }
            if (results.teams.isNotEmpty()) {
                item(key = "th") { Header("Tim") }
                items(results.teams, key = { "t-${it.name}-${it.league}" }) { team ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpenTeam(team.name) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TeamLogo(team.logo, team.name, 24.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(team.name, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}
