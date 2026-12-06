package id.kickoff.app.domain

import java.time.Instant

enum class MatchStatus { SCHEDULED, LIVE, FINISHED, OTHER }

data class Channel(
    val id: String,
    val name: String,
    val logo: String?,
)

data class Match(
    val id: Long,
    val league: String,
    val leagueName: String,
    val leagueLogo: String?,
    val homeTeam: String,
    val awayTeam: String,
    val homeLogo: String?,
    val awayLogo: String?,
    val kickoff: Instant,
    val status: MatchStatus,
    val minute: String?,
    val homeScore: Int?,
    val awayScore: Int?,
    val channels: List<Channel>,
)

data class League(
    val code: String,
    val name: String,
    val shortName: String,
    val country: String?,
    val region: String?,
    val logo: String?,
    val logoDark: String?,
    val channels: List<Channel>,
)

data class TeamInfo(
    val name: String,
    val logo: String?,
    val league: String,
)

data class SearchResult(
    val teams: List<TeamInfo>,
    val leagues: List<League>,
)

object FavoriteKind {
    const val TEAM = "team"
    const val LEAGUE = "league"
}
