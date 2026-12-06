package id.kickoff.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChannelDto(
    val id: String,
    val name: String,
    val logo: String? = null,
    val country: String? = null,
)

@Serializable
data class MatchDto(
    val id: Long,
    val league: String,
    val season: String? = null,
    @SerialName("home_team") val homeTeam: String,
    @SerialName("away_team") val awayTeam: String,
    @SerialName("home_logo") val homeLogo: String? = null,
    @SerialName("away_logo") val awayLogo: String? = null,
    @SerialName("kickoff_utc") val kickoffUtc: String,
    val status: String = "scheduled",
    val minute: String? = null,
    @SerialName("home_score") val homeScore: Int? = null,
    @SerialName("away_score") val awayScore: Int? = null,
    @SerialName("league_name") val leagueName: String? = null,
    @SerialName("league_logo") val leagueLogo: String? = null,
    val channels: List<ChannelDto> = emptyList(),
)

@Serializable
data class MatchesResponse(val data: List<MatchDto> = emptyList())

@Serializable
data class LeagueDto(
    val code: String,
    val name: String,
    @SerialName("short_name") val shortName: String? = null,
    val country: String? = null,
    val region: String? = null,
    val logo: String? = null,
    @SerialName("logo_dark") val logoDark: String? = null,
    val channels: List<ChannelDto> = emptyList(),
)

@Serializable
data class LeaguesResponse(val data: List<LeagueDto> = emptyList())

@Serializable
data class StandingRowDto(
    val rank: Int = 0,
    val team: String,
    val logo: String? = null,
    val played: Int = 0,
    val won: Int = 0,
    val draw: Int = 0,
    val lost: Int = 0,
    val gf: Int = 0,
    val ga: Int = 0,
    val gd: Int = 0,
    val points: Int = 0,
    val note: String? = null,
)

@Serializable
data class StandingGroupDto(
    val name: String = "",
    val rows: List<StandingRowDto> = emptyList(),
)

@Serializable
data class StandingsResponse(
    val league: String = "",
    val groups: List<StandingGroupDto> = emptyList(),
)
