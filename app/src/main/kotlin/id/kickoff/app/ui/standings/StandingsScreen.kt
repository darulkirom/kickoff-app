package id.kickoff.app.ui.standings

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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
import id.kickoff.app.ui.components.groupShape
import id.kickoff.app.ui.components.leagueLogo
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
    val c = MaterialTheme.colorScheme
    val n = note?.lowercase() ?: return Color.Transparent
    return when {
        "champion" in n || "qualif" in n || "promotion" in n -> c.primary
        "europa" in n || "conference" in n -> c.secondary
        "playoff" in n || "play-off" in n || "knockout" in n -> c.tertiary
        "relegat" in n || "degrad" in n || "eliminat" in n -> c.error
        else -> c.outline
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
    var expanded by remember { mutableStateOf<String?>(null) }
    val colors = MaterialTheme.colorScheme

    Column(Modifier.padding(padding).fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(leagues, key = { it.code }) { league ->
                FilterChip(
                    selected = league.code == selected,
                    onClick = { vm.select(league.code); expanded = null },
                    label = { Text(league.shortName) },
                    shape = CircleShape,
                )
            }
        }
        val code = selected
        if (code != null) {
            val isFav = code in favLeagues
            val league = leagues.firstOrNull { it.code == code }
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                TeamLogo(leagueLogo(code, league?.logo), league?.name ?: code, 36.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    league?.name ?: code,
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
                    if (groupName.isNotBlank()) {
                        item(key = "g-$groupName") {
                            Text(
                                groupName,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.primary,
                                modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp),
                            )
                        }
                    }
                    itemsIndexed(list, key = { _, r -> "r-${r.groupName}-${r.team}" }) { index, row ->
                        val key = "${row.groupName}-${row.team}"
                        StandingRow(
                            row = row,
                            favorite = row.team in favTeams,
                            expanded = expanded == key,
                            shape = groupShape(index, list.size),
                            modifier = Modifier.animateItem(),
                            onToggleExpand = { expanded = if (expanded == key) null else key },
                            onFavorite = { vm.toggleTeam(row.team) },
                            onOpenTeam = { onOpenTeam(row.team) },
                        )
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
                            "Ketuk sebuah tim untuk statistik lengkap, bintang untuk favorit.",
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
private fun StandingRow(
    row: StandingEntity,
    favorite: Boolean,
    expanded: Boolean,
    shape: Shape,
    modifier: Modifier,
    onToggleExpand: () -> Unit,
    onFavorite: () -> Unit,
    onOpenTeam: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val tint = noteColor(row.note)
    val hasNote = row.note != null
    Surface(
        onClick = onToggleExpand,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 1.5.dp),
        shape = shape,
        color = colors.surfaceContainerLow,
    ) {
        Column(Modifier.animateContentSize().padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (hasNote) tint.copy(alpha = 0.2f) else colors.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        row.position.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (hasNote) tint else colors.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(10.dp))
                TeamLogo(row.logo, row.team, 30.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        row.team,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (favorite) colors.primary else colors.onSurface,
                    )
                    Text(
                        "${row.played} main · ${row.won}-${row.draw}-${row.lost} · SG ${if (row.gd > 0) "+" else ""}${row.gd}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Text(
                    row.points.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
                IconButton(onClick = onFavorite, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = "Favoritkan tim",
                        tint = if (favorite) colors.primary else colors.outlineVariant,
                    )
                }
            }
            if (expanded) {
                Row(Modifier.fillMaxWidth().padding(top = 12.dp, end = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat("Main", row.played)
                    Stat("Menang", row.won)
                    Stat("Seri", row.draw)
                    Stat("Kalah", row.lost)
                    Stat("GM", row.gf)
                    Stat("GK", row.ga)
                    Stat("SG", row.gd)
                }
                if (row.note != null) {
                    Text(row.note, style = MaterialTheme.typography.labelMedium, color = tint, modifier = Modifier.padding(top = 8.dp))
                }
                TextButton(onClick = onOpenTeam) { Text("Lihat detail tim") }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.toString(), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
