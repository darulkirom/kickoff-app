package id.kickoff.app.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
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
import java.time.Duration
import java.time.Instant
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
fun LeagueHeader(code: String, name: String, logo: String?, count: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TeamLogo(leagueLogo(code, logo), name, 30.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            name,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
            Text(
                "$count",
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
fun MatchCard(
    match: Match,
    zone: ZoneId,
    use24h: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    onClick: (() -> Unit)? = null,
) {
    val globalClick = LocalMatchClick.current
    val colors = MaterialTheme.colorScheme
    val live = match.status == MatchStatus.LIVE
    val container = if (live) colors.errorContainer.copy(alpha = 0.3f).compositeOver(colors.surfaceContainerLow) else colors.surfaceContainerLow
    BouncySurface(
        onClick = { if (onClick != null) onClick() else globalClick(match) },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 1.5.dp),
        shape = shape,
        color = container,
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TeamSide(match.homeLogo, match.homeTeam, 44.dp, Modifier.weight(1f))
                ScoreCenter(match, zone, use24h, big = false, modifier = Modifier.width(92.dp))
                TeamSide(match.awayLogo, match.awayTeam, 44.dp, Modifier.weight(1f))
            }
            if (match.channels.isNotEmpty()) ChannelTags(match.channels)
        }
    }
}

@Composable
private fun TeamSide(logo: String?, name: String, logoSize: Dp, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        TeamLogo(logo, name, logoSize)
        Text(
            name,
            modifier = Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ScoreCenter(match: Match, zone: ZoneId, use24h: Boolean, big: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val numStyle = if (big) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineMedium
    val score = "${match.homeScore ?: 0} - ${match.awayScore ?: 0}"
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        when (match.status) {
            MatchStatus.LIVE -> {
                Text(score, style = numStyle, fontWeight = FontWeight.Black)
                Surface(shape = CircleShape, color = colors.error) {
                    Text(
                        match.minute ?: "LIVE",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        color = colors.onError,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            MatchStatus.FINISHED -> {
                Text(score, style = numStyle, fontWeight = FontWeight.Black)
                Text("Selesai", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            }
            else -> {
                Text(
                    formatTime(match.kickoff, zone, use24h),
                    style = numStyle,
                    fontWeight = FontWeight.Black,
                    color = colors.primary,
                )
                Text("kickoff", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ChannelTags(channels: List<Channel>) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        channels.take(4).forEach { channel ->
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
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

/** Kartu besar untuk laga yang sedang live atau kickoff berikutnya. */
@Composable
fun FeaturedMatch(match: Match, zone: ZoneId, use24h: Boolean) {
    val colors = MaterialTheme.colorScheme
    val globalClick = LocalMatchClick.current
    val live = match.status == MatchStatus.LIVE
    val brush = Brush.linearGradient(listOf(colors.primaryContainer, colors.tertiaryContainer))
    val subtitle = if (live) {
        "Sedang berlangsung"
    } else {
        val minutes = Duration.between(Instant.now(), match.kickoff).toMinutes()
        when {
            minutes <= 1 -> "Sebentar lagi"
            minutes < 60 -> "Mulai dalam $minutes menit"
            else -> "Mulai dalam ${minutes / 60} jam ${minutes % 60} menit"
        }
    }
    BouncySurface(
        onClick = { globalClick(match) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.primaryContainer,
    ) {
        Box(Modifier.background(brush).padding(horizontal = 16.dp, vertical = 20.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    subtitle.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onPrimaryContainer,
                )
                Text(
                    match.leagueName,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onPrimaryContainer.copy(alpha = 0.75f),
                    modifier = Modifier.padding(top = 2.dp),
                )
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    TeamSide(match.homeLogo, match.homeTeam, 64.dp, Modifier.weight(1f))
                    ScoreCenter(match, zone, use24h, big = true, modifier = Modifier.width(118.dp))
                    TeamSide(match.awayLogo, match.awayTeam, 64.dp, Modifier.weight(1f))
                }
            }
        }
    }
}

fun LazyListScope.matchGroups(
    groups: List<LeagueGroup>,
    zone: ZoneId,
    use24h: Boolean,
) {
    groups.forEach { group ->
        item(key = "h-${group.code}") {
            LeagueHeader(group.code, group.name, group.logo, group.matches.size, Modifier.animateItem())
        }
        itemsIndexed(group.matches, key = { _, match -> "m-${match.id}" }) { index, match ->
            MatchCard(
                match = match,
                zone = zone,
                use24h = use24h,
                modifier = Modifier.animateItem(),
                shape = groupShape(index, group.matches.size),
            )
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

@Suppress("unused")
private val unusedHeight = 0.dp.let { Modifier.height(it) }
