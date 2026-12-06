package id.kickoff.app.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.kickoff.app.data.prefs.AppSettings
import id.kickoff.app.data.prefs.SettingsRepository
import id.kickoff.app.data.repo.KickoffRepository
import id.kickoff.app.ui.components.LeagueGroup
import id.kickoff.app.util.dayBounds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class ScheduleUiState(
    val date: LocalDate = LocalDate.now(),
    val zone: ZoneId = ZoneId.systemDefault(),
    val use24h: Boolean = true,
    val leagueFilter: String? = null,
    val leagueChips: List<Pair<String, String>> = emptyList(),
    val groups: List<LeagueGroup> = emptyList(),
    val loading: Boolean = false,
    val error: Boolean = false,
)

@HiltViewModel
class ScheduleViewModel @Inject constructor(
    private val repo: id.kickoff.app.data.repo.KickoffRepository,
    settingsRepo: SettingsRepository,
) : ViewModel() {

    private val selectedDate = MutableStateFlow<LocalDate?>(null)
    private val leagueFilter = MutableStateFlow<String?>(null)
    private val loading = MutableStateFlow(false)
    private val error = MutableStateFlow(false)

    private data class Query(val date: LocalDate, val settings: AppSettings)

    private val query = combine(selectedDate, settingsRepo.settings) { d, s ->
        Query(d ?: LocalDate.now(s.zone.toZoneId()), s)
    }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<ScheduleUiState> = query.flatMapLatest { q ->
        val zone = q.settings.zone.toZoneId()
        val (from, to) = dayBounds(q.date, zone)
        combine(
            repo.observeMatches(from, to),
            repo.observeLeagues(),
            leagueFilter,
            loading,
            error,
        ) { matches, leagues, filter, isLoading, isError ->
            val visible = matches.filter { it.league !in q.settings.hiddenLeagues }
            val order = leagues.withIndex().associate { it.value.code to it.index }
            val byLeague = visible.groupBy { it.league }
            val sortedCodes = byLeague.keys.sortedBy { order[it] ?: Int.MAX_VALUE }
            val chips = sortedCodes.map { code ->
                code to (leagues.firstOrNull { it.code == code }?.shortName ?: byLeague.getValue(code).first().leagueName)
            }
            val groups = sortedCodes
                .filter { filter == null || it == filter }
                .map { code ->
                    val list = byLeague.getValue(code)
                    LeagueGroup(code, list.first().leagueName, list.first().leagueLogo, list)
                }
            ScheduleUiState(
                date = q.date,
                zone = zone,
                use24h = q.settings.use24h,
                leagueFilter = filter,
                leagueChips = chips,
                groups = groups,
                loading = isLoading,
                error = isError,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ScheduleUiState())

    init {
        viewModelScope.launch {
            query.map { it.date }.distinctUntilChanged().collectLatest { load(it) }
        }
    }

    fun selectDate(date: LocalDate) {
        leagueFilter.value = null
        selectedDate.value = date
    }

    fun selectLeague(code: String?) {
        leagueFilter.value = code
    }

    fun refresh() {
        viewModelScope.launch { load(query.first().date) }
    }

    private suspend fun load(date: LocalDate) {
        loading.value = true
        val result = repo.refreshRange(date.minusDays(1), date.plusDays(1))
        error.value = result.isFailure
        loading.value = false
    }
}
