package id.kickoff.app.data

import id.kickoff.app.data.local.LeagueEntity
import id.kickoff.app.data.local.MatchEntity
import id.kickoff.app.data.local.StandingEntity
import id.kickoff.app.data.remote.ChannelDto
import id.kickoff.app.data.remote.LeagueDto
import id.kickoff.app.data.remote.MatchDto
import id.kickoff.app.data.remote.StandingRowDto
import id.kickoff.app.domain.Channel
import id.kickoff.app.domain.League
import id.kickoff.app.domain.Match
import id.kickoff.app.domain.MatchStatus
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.OffsetDateTime

private val mapperJson = Json { ignoreUnknownKeys = true }
private val channelListSerializer = ListSerializer(ChannelDto.serializer())

fun parseInstantMillis(value: String): Long =
    runCatching { Instant.parse(value).toEpochMilli() }
        .recoverCatching { OffsetDateTime.parse(value).toInstant().toEpochMilli() }
        .getOrDefault(0L)

fun parseStatus(value: String): MatchStatus = when (value.lowercase()) {
    "scheduled", "pre", "upcoming" -> MatchStatus.SCHEDULED
    "live", "in_progress", "in" -> MatchStatus.LIVE
    "finished", "final", "post", "full_time" -> MatchStatus.FINISHED
    else -> MatchStatus.OTHER
}

private fun encodeChannels(items: List<ChannelDto>): String =
    mapperJson.encodeToString(channelListSerializer, items)

private fun decodeChannels(json: String): List<Channel> =
    runCatching { mapperJson.decodeFromString(channelListSerializer, json) }
        .getOrDefault(emptyList())
        .map { Channel(it.id, it.name, it.logo) }

fun MatchDto.toEntity() = MatchEntity(
    id = id,
    league = league,
    season = season,
    homeTeam = homeTeam,
    awayTeam = awayTeam,
    homeLogo = homeLogo,
    awayLogo = awayLogo,
    kickoffUtc = parseInstantMillis(kickoffUtc),
    status = status.lowercase(),
    minute = minute,
    homeScore = homeScore,
    awayScore = awayScore,
    leagueName = leagueName,
    leagueLogo = leagueLogo,
    channelsJson = encodeChannels(channels),
)

fun MatchEntity.toDomain() = Match(
    id = id,
    league = league,
    leagueName = leagueName ?: league,
    leagueLogo = leagueLogo,
    homeTeam = homeTeam,
    awayTeam = awayTeam,
    homeLogo = homeLogo,
    awayLogo = awayLogo,
    kickoff = Instant.ofEpochMilli(kickoffUtc),
    status = parseStatus(status),
    minute = minute,
    homeScore = homeScore,
    awayScore = awayScore,
    channels = decodeChannels(channelsJson),
)

fun LeagueDto.toEntity(order: Int) = LeagueEntity(
    code = code,
    name = name,
    shortName = shortName,
    country = country,
    region = region,
    logo = logo,
    logoDark = logoDark,
    channelsJson = encodeChannels(channels),
    sortOrder = order,
)

fun LeagueEntity.toDomain() = League(
    code = code,
    name = name,
    shortName = shortName ?: name,
    country = country,
    region = region,
    logo = logo,
    logoDark = logoDark,
    channels = decodeChannels(channelsJson),
)

fun StandingRowDto.toEntity(league: String, group: String) = StandingEntity(
    league = league,
    groupName = group,
    position = rank,
    team = team,
    logo = logo,
    played = played,
    won = won,
    draw = draw,
    lost = lost,
    gf = gf,
    ga = ga,
    gd = gd,
    points = points,
    note = note,
)
