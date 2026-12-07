package id.kickoff.app.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import id.kickoff.app.domain.Match
import id.kickoff.app.domain.MatchStatus
import id.kickoff.app.util.formatTime
import id.kickoff.app.util.logoUrl
import java.time.ZoneId
import kotlin.math.abs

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

private val ShirtColors = listOf(
    Color(0xFFE5484D), Color(0xFF3E63DD), Color(0xFFF2F2F2), Color(0xFF7CC4F2),
    Color(0xFFFFC53D), Color(0xFF30A46C), Color(0xFF8E4EC6), Color(0xFFF76B15),
)
private val SkinColors = listOf(Color(0xFFC9A184), Color(0xFF8D5E45), Color(0xFFD9B08F), Color(0xFFB98A6B))

private fun DrawScope.drawPlayer(cx: Float, bottom: Float, height: Float, shirt: Color, skin: Color, flip: Boolean) {
    val s = height / 110f
    val ox = cx - 42f * s
    fun fx(x: Float) = if (flip) ox + (84f - x) * s else ox + x * s
    fun fy(y: Float) = bottom - height + y * s
    val legs = Color(0xFF2B2540)
    for (lx in listOf(27f, 46f)) {
        val a = fx(lx)
        val b = fx(lx + 16f)
        drawRoundRect(
            color = legs,
            topLeft = Offset(minOf(a, b), fy(76f)),
            size = Size(16f * s, 32f * s),
            cornerRadius = CornerRadius(6f * s),
        )
    }
    drawLine(skin, Offset(fx(62f), fy(44f)), Offset(fx(80f), fy(60f)), strokeWidth = 10f * s, cap = StrokeCap.Round)
    val torso = Path().apply {
        moveTo(fx(24f), fy(36f))
        lineTo(fx(34f), fy(28f))
        lineTo(fx(54f), fy(28f))
        lineTo(fx(64f), fy(36f))
        lineTo(fx(68f), fy(78f))
        lineTo(fx(22f), fy(78f))
        close()
    }
    drawPath(torso, shirt)
    drawCircle(skin, 12f * s, Offset(fx(44f), fy(16f)))
}

@Composable
private fun Stage(match: Match, modifier: Modifier) {
    val sky = when (match.status) {
        MatchStatus.LIVE -> listOf(Color(0xFF17123A), Color(0xFF3B2A8F), Color(0xFFFFF3B0), Color(0xFF2A2070))
        MatchStatus.FINISHED -> listOf(Color(0xFF1D2330), Color(0xFF3A4560), Color(0xFFDDE6FF), Color(0xFF2A3248))
        else -> listOf(Color(0xFF14263A), Color(0xFF1F5C7A), Color(0xFFD8F6FF), Color(0xFF1A4560))
    }
    val homeShirt = ShirtColors[abs(match.homeTeam.hashCode()) % ShirtColors.size]
    val awayShirt = ShirtColors[abs(match.awayTeam.hashCode()) % ShirtColors.size]
    val homeSkin = SkinColors[abs(match.homeTeam.hashCode() / 7) % SkinColors.size]
    val awaySkin = SkinColors[abs(match.awayTeam.hashCode() / 7) % SkinColors.size]
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(sky[0], sky[1])))
        for (gx in listOf(w * 0.09f, w * 0.91f)) {
            val c = Offset(gx, h * 0.08f)
            drawCircle(
                Brush.radialGradient(listOf(sky[2].copy(alpha = 0.85f), Color.Transparent), center = c, radius = h * 0.34f),
                radius = h * 0.34f,
                center = c,
            )
        }
        drawRect(sky[3], Offset(0f, h * 0.48f), Size(w, h * 0.18f))
        for (i in 0..14) {
            drawCircle(
                sky[2].copy(alpha = 0.35f),
                h * 0.017f,
                Offset(w * (i + 0.5f) / 15f, h * 0.53f + (i % 2) * h * 0.05f),
            )
        }
        val pitchTop = h * 0.66f
        drawRect(Color(0xFF1F7A4F), Offset(0f, pitchTop), Size(w, h - pitchTop))
        for (i in listOf(0, 2, 4)) {
            drawRect(Color(0xFF27895A), Offset(w * i / 6f, pitchTop), Size(w / 6f, h - pitchTop))
        }
        drawLine(Color.White.copy(alpha = 0.35f), Offset(0f, h * 0.79f), Offset(w, h * 0.79f), strokeWidth = 2f)
        val ph = h * 0.86f
        drawPlayer(w * 0.2f, h, ph, homeShirt, homeSkin, flip = false)
        drawPlayer(w * 0.8f, h, ph, awayShirt, awaySkin, flip = true)
    }
}

@Composable
fun MatchCard(
    match: Match,
    zone: ZoneId,
    use24h: Boolean,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") shape: Shape = MaterialTheme.shapes.large,
    onClick: (() -> Unit)? = null,
) {
    val globalClick = LocalMatchClick.current
    val colors = MaterialTheme.colorScheme
    val live = match.status == MatchStatus.LIVE
    val container = if (live) colors.primary else colors.surfaceContainerHigh
    val content = if (live) colors.onPrimary else colors.onSurface
    BouncySurface(
        onClick = { if (onClick != null) onClick() else globalClick(match) },
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.large,
        color = container,
    ) {
        Column(Modifier.padding(bottom = 8.dp)) {
            Row(
                Modifier.fillMaxWidth().height(48.dp).padding(start = 12.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TeamLogo(leagueLogo(match.league, match.leagueLogo), match.leagueName, 28.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    match.leagueName,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val chip: String? = when (match.status) {
                    MatchStatus.LIVE -> "● " + (match.minute ?: "LIVE")
                    MatchStatus.FINISHED -> "Selesai"
                    else -> match.channels.firstOrNull()?.name
                }
                if (chip != null) {
                    Surface(
                        shape = CircleShape,
                        color = if (live) colors.tertiaryContainer else colors.secondaryContainer,
                    ) {
                        Text(
                            chip,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (live) colors.onTertiaryContainer else colors.onSecondaryContainer,
                            maxLines = 1,
                        )
                    }
                }
            }
            Box(
                Modifier
                    .padding(horizontal = 8.dp)
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(20.dp)),
            ) {
                Stage(match, Modifier.fillMaxSize())
                Column(
                    Modifier.align(Alignment.TopCenter).padding(top = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val big = if (match.status == MatchStatus.SCHEDULED) {
                        formatTime(match.kickoff, zone, use24h)
                    } else {
                        "${match.homeScore ?: 0} : ${match.awayScore ?: 0}"
                    }
                    Text(
                        big,
                        color = Color.White,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1.5).sp,
                    )
                    Text(
                        when (match.status) {
                            MatchStatus.LIVE -> match.minute ?: "LIVE"
                            MatchStatus.FINISHED -> "Selesai"
                            else -> "kickoff"
                        },
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                Row(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD90D0A1E))))
                        .padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        match.homeTeam,
                        modifier = Modifier.weight(1f),
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        match.awayTeam,
                        modifier = Modifier.weight(1f),
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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
        items(group.matches, key = { match -> "m-${match.id}" }) { match ->
            MatchCard(
                match = match,
                zone = zone,
                use24h = use24h,
                modifier = Modifier.animateItem(),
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
