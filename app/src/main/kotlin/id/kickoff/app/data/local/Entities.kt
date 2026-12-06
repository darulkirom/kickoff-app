package id.kickoff.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "matches",
    indices = [Index("kickoffUtc"), Index("league"), Index("status")],
)
data class MatchEntity(
    @PrimaryKey val id: Long,
    val league: String,
    val season: String?,
    val homeTeam: String,
    val awayTeam: String,
    val homeLogo: String?,
    val awayLogo: String?,
    val kickoffUtc: Long,
    val status: String,
    val minute: String?,
    val homeScore: Int?,
    val awayScore: Int?,
    val leagueName: String?,
    val leagueLogo: String?,
    val channelsJson: String,
)

@Entity(tableName = "leagues")
data class LeagueEntity(
    @PrimaryKey val code: String,
    val name: String,
    val shortName: String?,
    val country: String?,
    val region: String?,
    val logo: String?,
    val logoDark: String?,
    val channelsJson: String,
    val sortOrder: Int,
)

@Entity(tableName = "standings", primaryKeys = ["league", "groupName", "team"])
data class StandingEntity(
    val league: String,
    val groupName: String,
    val position: Int,
    val team: String,
    val logo: String?,
    val played: Int,
    val won: Int,
    val draw: Int,
    val lost: Int,
    val gf: Int,
    val ga: Int,
    val gd: Int,
    val points: Int,
    val note: String?,
)

@Entity(tableName = "favorites", primaryKeys = ["kind", "ref"])
data class FavoriteEntity(
    val kind: String,
    val ref: String,
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val matchId: Long,
    val triggerAt: Long,
)

data class TeamRow(
    val name: String,
    val logo: String?,
    val league: String,
)
