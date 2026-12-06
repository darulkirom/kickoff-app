package id.kickoff.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        MatchEntity::class,
        LeagueEntity::class,
        StandingEntity::class,
        FavoriteEntity::class,
        ReminderEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class KickoffDatabase : RoomDatabase() {
    abstract fun matchDao(): MatchDao
    abstract fun leagueDao(): LeagueDao
    abstract fun standingDao(): StandingDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun reminderDao(): ReminderDao
}
