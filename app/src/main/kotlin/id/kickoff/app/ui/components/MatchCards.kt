package id.kickoff.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import id.kickoff.app.domain.Match
import id.kickoff.app.domain.MatchStatus
import id.kickoff.app.util.formatDayNumber
import id.kickoff.app.util.formatTime
import id.kickoff.app.util.logoUrl
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------
// Warna dari logo tim
// ---------------------------------------------------------------------------

/** Cache warna dominan logo (ARGB). 0 berarti logo tak terbaca atau tak ada warna yang cocok. */
private object LogoColors {
    private const val NONE = 0
    private val cache = ConcurrentHashMap<String, Int>()

    fun peek(url: String): Color? = cache[url]?.takeIf { it != NONE }?.let { Color(it) }

    suspend fun load(context: Context, url: String): Color? {
        cache[url]?.let { return if (it == NONE) null else Color(it) }
        val argb = try {
            extract(context, url)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } ?: NONE
        cache[url] = argb
        return if (argb == NONE) null else Color(argb)
    }

    private suspend fun extract(context: Context, url: String): Int? {
        val request = ImageRequest.Builder(context)
            .data(url)
            .allowHardware(false)
            .size(96)
            .build()
        val result = context.imageLoader.execute(request) as? SuccessResult ?: return null
        return withContext(Dispatchers.Default) {
            val bitmap = result.drawable.toBitmap(96, 96, Bitmap.Config.ARGB_8888)
            val palette = Palette.from(bitmap).maximumColorCount(16).generate()
            // Ambil warna paling dominan yang cukup jenuh dan tidak terlalu terang/gelap,
            // supaya putih/hitam pada tepi logo tidak ikut jadi warna kartu.
            val best = palette.swatches
                .filter { it.hsl[1] >= 0.28f && it.hsl[2] in 0.16f..0.84f }
                .maxByOrNull { it.population }
            (best ?: palette.dominantSwatch)?.rgb
        }
    }
}

@Composable
private fun rememberLogoColor(url: String?): Color? {
    val full = logoUrl(url)
    val context = LocalContext.current
    val state = produceState<Color?>(full?.let { LogoColors.peek(it) }, full) {
        value = if (full == null) null else LogoColors.load(context, full)
    }
    return state.value
}

private data class MatchTones(val start: Color, val end: Color)

/** Gradien kartu: warna logo tim kandang di kiri menuju warna logo tim tandang di kanan. */
@Composable
private fun rememberMatchTones(match: Match): MatchTones {
    val scheme = MaterialTheme.colorScheme
    val home = rememberLogoColor(match.homeLogo)
    val away = rememberLogoColor(match.awayLogo)
    val start by animateColorAsState(
        home?.let { lerp(it, Color.Black, 0.1f) } ?: scheme.primaryContainer,
        label = "homeTone",
    )
    val end by animateColorAsState(
        away?.let { lerp(it, Color.Black, 0.1f) } ?: scheme.secondaryContainer,
        label = "awayTone",
    )
    return MatchTones(start, end)
}

private fun readableOn(bg: Color): Color = if (bg.luminance() > 0.52f) Color(0xFF16131C) else Color.White

// ---------------------------------------------------------------------------
// Hitung mundur
// ---------------------------------------------------------------------------

private fun countdownText(d: Duration): String {
    val minutes = d.toMinutes()
    return when {
        minutes <= 0 -> "Segera dimulai"
        minutes < 60 -> "$minutes menit lagi"
        minutes < 24 * 60 -> {
            val h = minutes / 60
            val m = minutes % 60
            if (m == 0L) "$h jam lagi" else "$h jam $m menit lagi"
        }
        else -> "${minutes / (24 * 60)} hari lagi"
    }
}

@Composable
private fun rememberCountdown(match: Match): String? {
    val now by produceState(Instant.now(), match.id, match.status) {
        if (match.status != MatchStatus.SCHEDULED) return@produceState
        while (true) {
            delay(30_000L)
            value = Instant.now()
        }
    }
    if (match.status != MatchStatus.SCHEDULED) return null
    return countdownText(Duration.between(now, match.kickoff))
}

// ---------------------------------------------------------------------------
// Panggung stadion (gambar latar) dan isi kartu
// ---------------------------------------------------------------------------

@Composable
private fun Stage(status: MatchStatus, modifier: Modifier) {
    val sky = when (status) {
        MatchStatus.LIVE -> listOf(Color(0xFF17123A), Color(0xFF3B2A8F), Color(0xFFFFF3B0), Color(0xFF2A2070))
        MatchStatus.FINISHED -> listOf(Color(0xFF1D2330), Color(0xFF3A4560), Color(0xFFDDE6FF), Color(0xFF2A3248))
        else -> listOf(Color(0xFF14263A), Color(0xFF1F5C7A), Color(0xFFD8F6FF), Color(0xFF1A4560))
    }
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(sky[0], sky[1])))
        for (gx in listOf(w * 0.09f, w * 0.91f)) {
            val c = Offset(gx, h * 0.1f)
            drawCircle(
                Brush.radialGradient(listOf(sky[2].copy(alpha = 0.85f), Color.Transparent), center = c, radius = h * 0.4f),
                radius = h * 0.4f,
                center = c,
            )
        }
        drawRect(sky[3], Offset(0f, h * 0.42f), Size(w, h * 0.2f))
        for (i in 0..16) {
            drawCircle(
                sky[2].copy(alpha = 0.35f),
                h * 0.016f,
                Offset(w * (i + 0.5f) / 17f, h * 0.49f + (i % 2) * h * 0.05f),
            )
        }
        val pitchTop = h * 0.62f
        drawRect(Color(0xFF1F7A4F), Offset(0f, pitchTop), Size(w, h - pitchTop))
        for (i in listOf(0, 2, 4)) {
            drawRect(Color(0xFF27895A), Offset(w * i / 6f, pitchTop), Size(w / 6f, h - pitchTop))
        }
        drawLine(Color.White.copy(alpha = 0.35f), Offset(0f, h * 0.8f), Offset(w, h * 0.8f), strokeWidth = 2f)
    }
}

@Composable
private fun Crest(url: String?, name: String, size: Dp) {
    val full = logoUrl(url)
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.92f)),
        contentAlignment = Alignment.Center,
    ) {
        if (full != null) {
            AsyncImage(
                model = full,
                contentDescription = name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size * 0.78f),
            )
        } else {
            Text(
                name.take(1).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = Color(0xFF3B3548),
            )
        }
    }
}

@Composable
private fun TeamColumn(name: String, logo: String?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Crest(logo, name, 64.dp)
        Text(
            name,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MatchStage(match: Match, zone: ZoneId, use24h: Boolean) {
    val countdown = rememberCountdown(match)
    val big = if (match.status == MatchStatus.SCHEDULED) {
        formatTime(match.kickoff, zone, use24h)
    } else {
        "${match.homeScore ?: 0} : ${match.awayScore ?: 0}"
    }
    val sub = when (match.status) {
        MatchStatus.LIVE -> match.minute ?: "LIVE"
        MatchStatus.FINISHED -> "Selesai"
        else -> countdown ?: "kickoff"
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(RoundedCornerShape(22.dp)),
    ) {
        Stage(match.status, Modifier.fillMaxSize())
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0x330D0A1E), Color(0xB30D0A1E)))),
        )
        Row(
            Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TeamColumn(match.homeTeam, match.homeLogo, Modifier.weight(1f))
            Column(
                Modifier.weight(1.3f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    big,
                    color = Color.White,
                    fontSize = if (big.length > 5) 24.sp else 32.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-1).sp,
                    maxLines = 1,
                )
                Text(
                    sub,
                    color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
            TeamColumn(match.awayTeam, match.awayLogo, Modifier.weight(1f))
        }
    }
}

// ---------------------------------------------------------------------------
// Panel satu laga + kartu kompetisi
// ---------------------------------------------------------------------------

@Composable
private fun RowScope.LeagueTitle(code: String, name: String, logo: String?, color: Color) {
    TeamLogo(leagueLogo(code, logo), name, 28.dp)
    Spacer(Modifier.width(8.dp))
    Text(
        name,
        modifier = Modifier.weight(1f),
        style = MaterialTheme.typography.titleSmall,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun MatchPanel(
    match: Match,
    zone: ZoneId,
    use24h: Boolean,
    header: @Composable RowScope.(Color) -> Unit,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val tones = rememberMatchTones(match)
    val brush = Brush.horizontalGradient(listOf(tones.start, tones.end))
    val onTone = readableOn(lerp(tones.start, tones.end, 0.25f))
    val live = match.status == MatchStatus.LIVE
    BouncySurface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RectangleShape,
        color = Color.Transparent,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(brush)
                .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().height(48.dp).padding(start = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                header(onTone)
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
            MatchStage(match, zone, use24h)
        }
    }
}

@Composable
private fun CardShell(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            content = content,
        )
    }
}

private fun matchDay(match: Match, zone: ZoneId): LocalDate = match.kickoff.atZone(zone).toLocalDate()

/** Satu kartu untuk satu kompetisi; semua laganya ditumpuk di dalam layout yang sama. */
@Composable
fun LeagueCard(
    group: LeagueGroup,
    zone: ZoneId,
    use24h: Boolean,
    modifier: Modifier = Modifier,
) {
    val globalClick = LocalMatchClick.current
    val firstDay = matchDay(group.matches.first(), zone)
    CardShell(modifier) {
        group.matches.forEachIndexed { index, match ->
            val day = matchDay(match, zone)
            MatchPanel(
                match = match,
                zone = zone,
                use24h = use24h,
                header = { tone ->
                    if (index == 0) {
                        LeagueTitle(group.code, group.name, group.logo, tone)
                    } else if (day != firstDay) {
                        Text(
                            formatDayNumber(day),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelLarge,
                            color = tone,
                            maxLines = 1,
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                },
                onClick = { globalClick(match) },
            )
        }
    }
}

/** Kartu untuk satu laga saja (layar tim, sheet aksi laga). */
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
    CardShell(modifier) {
        MatchPanel(
            match = match,
            zone = zone,
            use24h = use24h,
            header = { tone -> LeagueTitle(match.league, match.leagueName, match.leagueLogo, tone) },
            onClick = { if (onClick != null) onClick() else globalClick(match) },
        )
    }
}

fun LazyListScope.matchGroups(
    groups: List<LeagueGroup>,
    zone: ZoneId,
    use24h: Boolean,
) {
    groups.forEach { group ->
        item(key = "lg-${group.code}") {
            LeagueCard(
                group = group,
                zone = zone,
                use24h = use24h,
                modifier = Modifier.animateItem(),
            )
        }
    }
}
