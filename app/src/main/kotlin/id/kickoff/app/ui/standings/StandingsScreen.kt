package id.kickoff.app.ui.standings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.kickoff.app.data.local.StandingEntity
import id.kickoff.app.data.prefs.SettingsRepository
import id.kickoff.app.data.repo.KickoffRepository
import id.kickoff.app.domain.FavoriteKind
import id.kickoff.app.domain.League
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StandingsViewModel @Inject constructor(
    private val repo: KickoffRepository,
    settingsRepo: SettingsRepository,
) : ViewModel() {

    val leagues: StateFlow<List<League>> = combine(repo.observeLeagues(), settingsRepo.settings) { all, s ->
        all.filter { it.code !in s.hiddenLeagues }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val picked = MutableStateFlow<String?>(null)

    val selected: StateFlow<String?> = combine(picked, leagues) { p, list ->
        if (p != null && list.any { it.code == p }) p else list.firstOrNull()?.code
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val rows: StateFlow<List<StandingEntity>> = selected.flatMapLatest { code ->
        if (code == null) flowOf(emptyList()) else repo.observeStandings(code)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteTeams: StateFlow<Set<String>> = repo.observeFavorites()
        .map { list -> list.filter { it.kind == FavoriteKind.TEAM }.map { it.ref }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val favoriteLeagues: StateFlow<Set<String>> = repo.observeFavorites()
        .map { list -> list.filter { it.kind == FavoriteKind.LEAGUE }.map { it.ref }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val loading = MutableStateFlow(false)
    val error = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            selected.filterNotNull().collectLatest { load(it) }
        }
    }

    fun select(code: String) {
        picked.value = code
    }

    fun retry() {
        val code = selected.value ?: return
        viewModelScope.launch { load(code) }
    }

    fun toggleTeam(name: String) {
        viewModelScope.launch { repo.toggleFavorite(FavoriteKind.TEAM, name) }
    }

    fun toggleLeague(code: String) {
        viewModelScope.launch { repo.toggleFavorite(FavoriteKind.LEAGUE, code) }
    }

    private suspend fun load(code: String) {
        loading.value = true
        error.value = repo.refreshStandings(code).isFailure
        loading.value = false
    }
}
