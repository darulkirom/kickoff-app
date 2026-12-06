package id.kickoff.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import id.kickoff.app.domain.Channel
import id.kickoff.app.domain.Match
import id.kickoff.app.domain.MatchStatus
import id.kickoff.app.util.formatTime
import id.kickoff.app.util.logoUrl
import java.time.ZoneId

data class LeagueGroup(
    val code: String,
    val name: String,
    val logo: String?,
    val matches: List<Match>,
)

fun List<Match>.groupedByLeague(): List<LeagueGroup> =
    groupBy { it.league }.map { (code, list) ->
        LeagueGroup(code, list.first().leagueName, list.first().leagueLogo, list)
    }

@Composable
fun TeamLogo(url: String?, name: String, size: Dp = 24.dp) {
    val full = logoUrl(url)
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (full != null) {
            AsyncImage(
                model = full,
                contentDescription = name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size * 0.74f),
            )
        } else {
            Text(
                name.take(1).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun LeagueHeader(name: String, logo: String?, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TeamLogo(logo, name, 28.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            name,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            "$count laga",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun MatchCard(
    match: Match,
    zone: ZoneId,
    use24h: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val globalClick = LocalMatchClick.current
    val colors = MaterialTheme.colorScheme
    val finished = match.status == MatchStatus.FINISHED
    val h = match.homeScore ?: 0
    val a = match.awayScore ?: 0
    Surface(
        onClick = { if (onClick != null) onClick() else globalClick(match) },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLow,
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TeamRow(match.homeLogo, match.homeTeam, scoreText(match, match.homeScore), finished && h < a)
                    TeamRow(match.awayLogo, match.awayTeam, scoreText(match, match.awayScore), finished && a < h)
                }
                Box(
                    Modifier
                        .padding(horizontal = 14.dp)
                        .width(1.dp)
                        .height(52.dp)
                        .background(colors.outlineVariant),
                )
                StatusBlock(match, zone, use24h)
            }
            if (match.channels.isNotEmpty()) ChannelTags(match.channels)
        }
    }
}

@Composable
private fun StatusBlock(match: Match, zone: ZoneId, use24h: Boolean) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.width(60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        when (match.status) {
            MatchStatus.LIVE -> {
                Surface(shape = CircleShape, color = colors.errorContainer) {
                    Text(
                        match.minute ?: "LIVE",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        color = colors.onErrorContainer,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Text("LIVE", style = MaterialTheme.typography.labelSmall, color = colors.error, modifier = Modifier.padding(top = 4.dp))
            }
            MatchStatus.FINISHED -> Text(
                "FT",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurfaceVariant,
            )
            else -> Text(
                formatTime(match.kickoff, zone, use24h),
                style = MaterialTheme.typography.titleMedium,
                color = colors.primary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun TeamRow(logo: String?, name: String, score: String, dim: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        TeamLogo(logo, name, 32.dp)
        Spacer(Modifier.width(12.dp))
        Text(
            name,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium,
            color = if (dim) colors.onSurfaceVariant else colors.onSurface,
        )
        Text(
            score,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            color = if (dim) colors.onSurfaceVariant else colors.onSurface,
        )
    }
}

@Composable
private fun ChannelTags(channels: List<Channel>) {
    Row(
        modifier = Modifier
            .padding(top = 12.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        channels.forEach { channel ->
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.secondaryContainer) {
                Text(
                    channel.name,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun scoreText(match: Match, score: Int?): String =
    if (match.status == MatchStatus.SCHEDULED) "" else (score?.toString() ?: "-")

fun LazyListScope.matchGroups(
    groups: List<LeagueGroup>,
    zone: ZoneId,
    use24h: Boolean,
) {
    groups.forEach { group ->
        item(key = "h-${group.code}") { LeagueHeader(group.name, group.logo, group.matches.size) }
        items(group.matches, key = { "m-${it.id}" }) { match ->
            MatchCard(match, zone, use24h)
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.Info,
) {
    Box(modifier = modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.padding(22.dp).size(32.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            if (message != null) {
                Text(
                    message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            if (actionLabel != null && onAction != null) {
                Button(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}
