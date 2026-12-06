package id.kickoff.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MatchDao {
    @Query("SELECT * FROM matches WHERE kickoffUtc >= :from AND kickoffUtc < :to ORDER BY kickoffUtc, id")
    fun observeBetween(from: Long, to: Long): Flow<List<MatchEntity>>

    @Query("SELECT * FROM matches WHERE status = 'live' ORDER BY kickoffUtc, id")
    fun observeLive(): Flow<List<MatchEntity>>

    @Query("SELECT * FROM matches WHERE homeTeam = :team OR awayTeam = :team ORDER BY kickoffUtc DESC")
    fun observeByTeam(team: String): Flow<List<MatchEntity>>

    @Query(
        """
        SELECT * FROM matches
        WHERE kickoffUtc >= :from AND (
            homeTeam IN (SELECT ref FROM favorites WHERE kind = 'team')
            OR awayTeam IN (SELECT ref FROM favorites WHERE kind = 'team')
            OR league IN (SELECT ref FROM favorites WHERE kind = 'league')
        )
        ORDER BY kickoffUtc, id LIMIT 200
        """
    )
    fun observeFavoriteUpcoming(from: Long): Flow<List<MatchEntity>>

    @Query("SELECT id FROM matches WHERE status = 'live'")
    suspend fun liveIds(): List<Long>

    @Query("SELECT * FROM matches WHERE id = :id")
    suspend fun byId(id: Long): MatchEntity?

    @Upsert
    suspend fun upsertAll(items: List<MatchEntity>)

    @Query("DELETE FROM matches WHERE kickoffUtc < :before")
    suspend fun deleteBefore(before: Long)

    @Query("DELETE FROM matches")
    suspend fun clear()

    @Query("SELECT DISTINCT homeTeam AS name, homeLogo AS logo, league AS league FROM matches WHERE homeTeam LIKE '%' || :q || '%' LIMIT 40")
    suspend fun searchHomeTeams(q: String): List<TeamRow>

    @Query("SELECT DISTINCT awayTeam AS name, awayLogo AS logo, league AS league FROM matches WHERE awayTeam LIKE '%' || :q || '%' LIMIT 40")
    suspend fun searchAwayTeams(q: String): List<TeamRow>
}

@Dao
interface LeagueDao {
    @Query("SELECT * FROM leagues ORDER BY sortOrder")
    fun observeAll(): Flow<List<LeagueEntity>>

    @Upsert
    suspend fun upsertAll(items: List<LeagueEntity>)

    @Query("SELECT * FROM leagues WHERE name LIKE '%' || :q || '%' OR shortName LIKE '%' || :q || '%' OR country LIKE '%' || :q || '%' ORDER BY sortOrder LIMIT 30")
    suspend fun search(q: String): List<LeagueEntity>

    @Query("DELETE FROM leagues")
    suspend fun clear()
}

@Dao
abstract class StandingDao {
    @Query("SELECT * FROM standings WHERE league = :league ORDER BY groupName, position")
    abstract fun observe(league: String): Flow<List<StandingEntity>>

    @Query("DELETE FROM standings WHERE league = :league")
    abstract suspend fun deleteFor(league: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(items: List<StandingEntity>)

    @Query("DELETE FROM standings")
    abstract suspend fun clear()

    @Transaction
    open suspend fun replaceFor(league: String, items: List<StandingEntity>) {
        deleteFor(league)
        insertAll(items)
    }
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT COUNT(*) FROM favorites WHERE kind = :kind AND ref = :ref")
    suspend fun count(kind: String, ref: String): Int

    @Upsert
    suspend fun add(item: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE kind = :kind AND ref = :ref")
    suspend fun delete(kind: String, ref: String)
}

@Dao
interface ReminderDao {
    @Query("SELECT matchId FROM reminders")
    fun observeIds(): Flow<List<Long>>

    @Query("SELECT * FROM reminders")
    suspend fun all(): List<ReminderEntity>

    @Upsert
    suspend fun upsert(item: ReminderEntity)

    @Query("DELETE FROM reminders WHERE matchId = :matchId")
    suspend fun delete(matchId: Long)

    @Query("DELETE FROM reminders WHERE triggerAt < :before")
    suspend fun deleteBefore(before: Long)
}
