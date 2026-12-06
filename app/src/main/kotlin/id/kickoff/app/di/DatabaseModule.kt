package id.kickoff.app.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import id.kickoff.app.data.local.FavoriteDao
import id.kickoff.app.data.local.KickoffDatabase
import id.kickoff.app.data.local.LeagueDao
import id.kickoff.app.data.local.MatchDao
import id.kickoff.app.data.local.ReminderDao
import id.kickoff.app.data.local.StandingDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): KickoffDatabase =
        Room.databaseBuilder(context, KickoffDatabase::class.java, "kickoff.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideMatchDao(db: KickoffDatabase): MatchDao = db.matchDao()
    @Provides fun provideLeagueDao(db: KickoffDatabase): LeagueDao = db.leagueDao()
    @Provides fun provideStandingDao(db: KickoffDatabase): StandingDao = db.standingDao()
    @Provides fun provideFavoriteDao(db: KickoffDatabase): FavoriteDao = db.favoriteDao()
    @Provides fun provideReminderDao(db: KickoffDatabase): ReminderDao = db.reminderDao()
}
