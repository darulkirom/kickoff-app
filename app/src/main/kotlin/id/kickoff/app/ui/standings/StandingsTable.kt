package id.kickoff.app.ui.standings

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.ScrollState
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.kickoff.app.data.local.StandingEntity
import id.kickoff.app.ui.components.EmptyState
import id.kickoff.app.ui.components.TeamLogo
import id.kickoff.app.ui.components.leagueLogo

private val LeftWidth = 190.dp
private val ColWidth = 34.dp
private val PtsWidth = 46.dp
private val ColLabels = listOf("M", "W", "D", "L", "GM", "GK", "SG")

@Composable
private fun tableNoteColor(note: String?): Color {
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

@OptIn(ExperimentalFoundationApi::class)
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
    val scroll = rememberScrollState()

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
                    shape = RoundedCornerShape(10.dp),
                )
            }
        }
        val code = selected
        if (code != null) {
            val isFav = code in favLeagues
            val league = leagues.firstOrNull { it.code == code }
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TeamLogo(leagueLogo(code, league?.logo), league?.name ?: code, 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        league?.name ?: code,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "Geser tabel ke kanan untuk GM, GK, SG",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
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
                    stickyHeader(key = "h-$groupName") {
                        TableHeader(groupName, scroll)
                    }
                    items(list, key = { r -> "r-${r.groupName}-${r.team}" }) { row ->
                        TableRow(
                            row = row,
                            favorite = row.team in favTeams,
                            scroll = scroll,
                            onOpen = { onOpenTeam(row.team) },
                            onFavorite = { vm.toggleTeam(row.team) },
                        )
                    }
                }
                item(key = "legend") {
                    Column(
                        Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        notes.forEach { note ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(tableNoteColor(note)))
                                Spacer(Modifier.width(8.dp))
                                Text(note, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                            }
                        }
                        Text(
                            "M main, W menang, D seri, L kalah, GM gol masuk, GK gol kemasukan, SG selisih gol. Ketuk tim untuk detail, bintang untuk favorit.",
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
private fun TableHeader(groupName: String, scroll: ScrollState) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(colors.surfaceContainerHigh)) {
        if (groupName.isNotBlank()) {
            Text(
                groupName,
                style = MaterialTheme.typography.titleSmall,
                color = colors.primary,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp),
            )
        }
        Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "TIM",
                modifier = Modifier.width(LeftWidth).padding(start = 44.dp),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
            Row(Modifier.weight(1f).horizontalScroll(scroll)) {
                ColLabels.forEach {
                    Text(
                        it,
                        modifier = Modifier.width(ColWidth),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Text(
                "PTS",
                modifier = Modifier.width(PtsWidth),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TableRow(
    row: StandingEntity,
    favorite: Boolean,
    scroll: ScrollState,
    onOpen: () -> Unit,
    onFavorite: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val tint = tableNoteColor(row.note)
    val gd = if (row.gd > 0) "+${row.gd}" else row.gd.toString()
    val cells = listOf(row.played.toString(), row.won.toString(), row.draw.toString(), row.lost.toString(), row.gf.toString(), row.ga.toString(), gd)
    Row(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .background(if (favorite) colors.primaryContainer.copy(alpha = 0.4f) else colors.background)
            .clickable(onClick = onOpen),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.width(LeftWidth).padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(4.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (row.note != null) tint else Color.Transparent),
            )
            Text(
                row.position.toString(),
                modifier = Modifier.width(28.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant,
            )
            TeamLogo(row.logo, row.team, 26.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                row.team,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
                color = if (favorite) colors.primary else colors.onSurface,
            )
            IconButton(onClick = onFavorite, modifier = Modifier.size(34.dp)) {
                Icon(
                    Icons.Rounded.Star,
                    contentDescription = "Favoritkan tim",
                    modifier = Modifier.size(18.dp),
                    tint = if (favorite) colors.primary else colors.outlineVariant,
                )
            }
        }
        Row(Modifier.weight(1f).horizontalScroll(scroll)) {
            cells.forEach {
                Text(
                    it,
                    modifier = Modifier.width(ColWidth),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface,
                )
            }
        }
        Text(
            row.points.toString(),
            modifier = Modifier.width(PtsWidth),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
        )
    }
}
