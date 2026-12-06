package id.kickoff.app.ui.standings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.kickoff.app.data.local.StandingEntity
import id.kickoff.app.data.prefs.SettingsRepository
import id.kickoff.app.data.repo.KickoffRepository
import id.kickoff.app.domain.FavoriteKind
import id.kickoff.app.domain.League
import id.kickoff.app.ui.components.EmptyState
import id.kickoff.app.ui.components.TeamLogo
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

@Composable
private fun noteColor(note: String?): Color {
    val colors = MaterialTheme.colorScheme
    val n = note?.lowercase() ?: return Color.Transparent
    return when {
        "champion" in n -> colors.primary
        "europa" in n || "conference" in n -> colors.secondary
        "relegat" in n || "degrad" in n -> colors.error
        "promot" in n || "playoff" in n || "play-off" in n -> colors.tertiary
        else -> colors.outline
    }
}

@Composable
fun StandingsScreen(
    padding: PaddingValues,
    onOpenTeam: (String) -> Unit,
    vm: StandingsViewModel = hiltViewModel(),
) {
    val leagues by vm.leagues.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val rows by vm.rows.collectAsStateWithLifecycle()
    val favTeams by vm.favoriteTeams.collectAsStateWithLifecycle()
    val favLeagues by vm.favoriteLeagues.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme

    Column(Modifier.padding(padding).fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(leagues, key = { it.code }) { league ->
                FilterChip(
                    selected = league.code == selected,
                    onClick = { vm.select(league.code) },
                    label = { Text(league.shortName) },
                    shape = CircleShape,
                )
            }
        }
        val code = selected
        if (code != null) {
            val isFav = code in favLeagues
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    leagues.firstOrNull { it.code == code }?.name ?: code,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = { vm.toggleLeague(code) }) {
                    Icon(
                        if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favoritkan liga",
                        tint = if (isFav) colors.primary else colors.onSurfaceVariant,
                    )
                }
            }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 20.dp))

        if (rows.isEmpty()) {
            if (!loading) {
                EmptyState(
                    title = if (error) "Gagal memuat klasemen" else "Klasemen belum tersedia",
                    message = if (error) "Periksa koneksi internet lalu coba lagi." else "Liga ini belum punya data klasemen.",
                    actionLabel = "Muat ulang",
                    onAction = vm::retry,
                    icon = Icons.Rounded.Warning,
                )
            }
        } else {
            val groups = rows.groupBy { it.groupName }
            val notes = rows.mapNotNull { it.note }.distinct()
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                groups.forEach { (groupName, list) ->
                    item(key = "g-$groupName") {
                        if (groupName.isNotBlank() && groups.size > 1) {
                            Text(
                                groupName,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primary,
                                modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp),
                            )
                        }
                        HeaderRow()
                    }
                    items(list, key = { "r-${it.groupName}-${it.team}" }) { row ->
                        StandingRow(row, row.team in favTeams) { onOpenTeam(row.team) }
                    }
                }
                item(key = "legend") {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        notes.forEach { note ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(noteColor(note)))
                                Spacer(Modifier.width(8.dp))
                                Text(note, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                            }
                        }
                        Text(
                            "Ketuk sebuah tim untuk melihat detailnya.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderRow() {
    val style = MaterialTheme.typography.labelSmall
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(8.dp))
        Text("#", Modifier.width(26.dp), style = style, color = color)
        Text("Tim", Modifier.weight(1f).padding(start = 28.dp), style = style, color = color)
        Text("M", Modifier.width(26.dp), style = style, color = color, textAlign = TextAlign.Center)
        Text("M-S-K", Modifier.width(62.dp), style = style, color = color, textAlign = TextAlign.Center)
        Text("SG", Modifier.width(32.dp), style = style, color = color, textAlign = TextAlign.Center)
        Text("Poin", Modifier.width(38.dp), style = style, color = color, textAlign = TextAlign.End)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun StandingRow(row: StandingEntity, favorite: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(start = 20.dp, end = 20.dp)
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .width(4.dp)
                    .fillMaxHeight(0.6f)
                    .clip(CircleShape)
                    .background(noteColor(row.note)),
            )
            Spacer(Modifier.width(4.dp))
            Text(row.position.toString(), Modifier.width(26.dp), style = MaterialTheme.typography.labelLarge)
            TeamLogo(row.logo, row.team, 24.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                row.team,
                Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (favorite) FontWeight.ExtraBold else FontWeight.Medium,
                color = if (favorite) colors.primary else colors.onSurface,
            )
            Text(row.played.toString(), Modifier.width(26.dp), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            Text(
                "${row.won}-${row.draw}-${row.lost}",
                Modifier.width(62.dp),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Text(
                if (row.gd > 0) "+${row.gd}" else row.gd.toString(),
                Modifier.width(32.dp),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
            Text(row.points.toString(), Modifier.width(38.dp), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.End)
        }
        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 20.dp))
    }
}
