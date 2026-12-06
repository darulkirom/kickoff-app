package id.kickoff.app.data.repo

import id.kickoff.app.data.local.FavoriteDao
import id.kickoff.app.data.local.FavoriteEntity
import id.kickoff.app.data.local.LeagueDao
import id.kickoff.app.data.local.MatchDao
import id.kickoff.app.data.local.ReminderDao
import id.kickoff.app.data.local.ReminderEntity
import id.kickoff.app.data.local.StandingDao
import id.kickoff.app.data.local.StandingEntity
import id.kickoff.app.data.remote.KickoffApi
import id.kickoff.app.data.toDomain
import id.kickoff.app.data.toEntity
import id.kickoff.app.domain.League
import id.kickoff.app.domain.Match
import id.kickoff.app.domain.SearchResult
import id.kickoff.app.domain.TeamInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import javax.inject.Inject
import javax.inject.Singleton

private suspend fun <T> safeCall(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

@Singleton
class KickoffRepository @Inject constructor(
    private val api: KickoffApi,
    private val matchDao: MatchDao,
    private val leagueDao: LeagueDao,
    private val standingDao: StandingDao,
    private val favoriteDao: FavoriteDao,
    private val reminderDao: ReminderDao,
) {

    // ---- Observasi (UI selalu membaca dari Room) ----

    fun observeMatches(from: Instant, to: Instant): Flow<List<Match>> =
        matchDao.observeBetween(from.toEpochMilli(), to.toEpochMilli())
            .map { list -> list.map { it.toDomain() } }

    fun observeLive(): Flow<List<Match>> =
        matchDao.observeLive().map { list -> list.map { it.toDomain() } }

    fun observeTeamMatches(team: String): Flow<List<Match>> =
        matchDao.observeByTeam(team).map { list -> list.map { it.toDomain() } }

    fun observeFavoriteUpcoming(from: Instant): Flow<List<Match>> =
        matchDao.observeFavoriteUpcoming(from.toEpochMilli()).map { list -> list.map { it.toDomain() } }

    fun observeLeagues(): Flow<List<League>> =
        leagueDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeStandings(league: String): Flow<List<StandingEntity>> = standingDao.observe(league)

    fun observeFavorites(): Flow<List<FavoriteEntity>> = favoriteDao.observeAll()

    fun observeReminderIds(): Flow<List<Long>> = reminderDao.observeIds()

    suspend fun getMatch(id: Long): Match? = matchDao.byId(id)?.toDomain()

    // ---- Sinkronisasi dari API ----

    suspend fun refreshRange(from: LocalDate, to: LocalDate): Result<Unit> = safeCall {
        val res = api.matches(from = from.toString(), to = to.toString(), tz = 0, limit = 1000)
        matchDao.upsertAll(res.data.map { it.toEntity() })
    }

    suspend fun refreshLive(): Result<Unit> = safeCall {
        val live = api.matches(status = "live", tz = 0, limit = 200).data
        val before = matchDao.liveIds()
        matchDao.upsertAll(live.map { it.toEntity() })
        val stillLive = live.map { it.id }.toSet()
        if (before.any { it !in stillLive }) {
            // Ada laga yang tidak live lagi: ambil ulang hari ini supaya skor akhir/status terbarui.
            val today = LocalDate.now(ZoneOffset.UTC)
            val res = api.matches(
                from = today.minusDays(1).toString(),
                to = today.plusDays(1).toString(),
                tz = 0,
                limit = 1000,
            )
            matchDao.upsertAll(res.data.map { it.toEntity() })
        }
    }

    suspend fun refreshLeagues(): Result<Unit> = safeCall {
        val res = api.leagues()
        leagueDao.upsertAll(res.data.mapIndexed { index, dto -> dto.toEntity(index) })
    }

    suspend fun refreshStandings(league: String): Result<Unit> = safeCall {
        val res = api.standings(league)
        val rows = res.groups.flatMap { group ->
            group.rows.map { it.toEntity(league, group.name) }
        }
        standingDao.replaceFor(league, rows)
    }

    suspend fun refreshTeam(team: String): Result<Unit> = safeCall {
        val res = api.matches(team = team, tz = 0, limit = 200)
        matchDao.upsertAll(res.data.map { it.toEntity() })
    }

    // ---- Favorit ----

    suspend fun toggleFavorite(kind: String, ref: String) {
        if (favoriteDao.count(kind, ref) > 0) {
            favoriteDao.delete(kind, ref)
        } else {
            favoriteDao.add(FavoriteEntity(kind, ref))
        }
    }

    // ---- Pengingat ----

    suspend fun saveReminder(matchId: Long, triggerAt: Long) =
        reminderDao.upsert(ReminderEntity(matchId, triggerAt))

    suspend fun deleteReminder(matchId: Long) = reminderDao.delete(matchId)

    suspend fun pendingReminders(): List<ReminderEntity> = reminderDao.all()

    // ---- Pencarian ----

    suspend fun search(query: String): SearchResult {
        val q = query.trim()
        if (q.length < 2) return SearchResult(emptyList(), emptyList())
        val teams = (matchDao.searchHomeTeams(q) + matchDao.searchAwayTeams(q))
            .distinctBy { it.name }
            .sortedBy { it.name }
            .take(40)
            .map { TeamInfo(it.name, it.logo, it.league) }
        val leagues = leagueDao.search(q).map { it.toDomain() }
        return SearchResult(teams, leagues)
    }

    // ---- Pemeliharaan ----

    suspend fun pruneOld(days: Long = 60) {
        val cutoff = Instant.now().minusSeconds(days * 86_400).toEpochMilli()
        matchDao.deleteBefore(cutoff)
        reminderDao.deleteBefore(cutoff)
    }

    suspend fun clearCache() {
        matchDao.clear()
        standingDao.clear()
        leagueDao.clear()
    }
}
