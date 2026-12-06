package id.kickoff.app.util

import android.content.Context
import android.content.Intent
import id.kickoff.app.domain.Match
import id.kickoff.app.domain.MatchStatus
import id.kickoff.app.ui.components.LeagueGroup
import java.time.LocalDate
import java.time.ZoneId

fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, "Bagikan lewat").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

object ShareText {

    private fun scoreLine(m: Match): String = "${m.homeScore ?: 0}-${m.awayScore ?: 0}"

    private fun line(m: Match, zone: ZoneId, use24h: Boolean): String {
        val head = when (m.status) {
            MatchStatus.LIVE -> "LIVE ${m.minute ?: ""}".trim()
            MatchStatus.FINISHED -> "FT"
            else -> formatTime(m.kickoff, zone, use24h)
        }
        val mid = if (m.status == MatchStatus.SCHEDULED || m.status == MatchStatus.OTHER) "vs" else scoreLine(m)
        val tv = if (m.channels.isEmpty()) "" else " (📺 " + m.channels.joinToString(", ") { it.name } + ")"
        return "$head  ${m.homeTeam} $mid ${m.awayTeam}$tv"
    }

    fun match(m: Match, zone: ZoneId, use24h: Boolean): String = buildString {
        appendLine("⚽ ${m.homeTeam} vs ${m.awayTeam}")
        appendLine(m.leagueName)
        appendLine(line(m, zone, use24h))
        if (m.status == MatchStatus.SCHEDULED) appendLine(formatDateTime(m.kickoff, zone, use24h))
        append("— via Kickoff")
    }

    fun day(date: LocalDate, groups: List<LeagueGroup>, zone: ZoneId, use24h: Boolean): String = buildString {
        appendLine("⚽ Jadwal — ${formatDayHeader(date)}")
        groups.forEach { g ->
            appendLine()
            appendLine("🏆 ${g.name}")
            g.matches.forEach { appendLine(line(it, zone, use24h)) }
        }
        appendLine()
        append("— via Kickoff")
    }

    fun team(name: String, matches: List<Match>, zone: ZoneId, use24h: Boolean): String = buildString {
        appendLine("⚽ $name")
        matches.take(8).forEach { appendLine(formatDateTime(it.kickoff, zone, use24h) + "  " + it.homeTeam + " vs " + it.awayTeam) }
        append("— via Kickoff")
    }
}
