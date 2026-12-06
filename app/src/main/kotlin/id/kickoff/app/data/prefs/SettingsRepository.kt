package id.kickoff.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "kickoff_settings")

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val theme = stringPreferencesKey("theme_style")
        val dark = stringPreferencesKey("dark_mode")
        val zone = stringPreferencesKey("zone")
        val use24h = booleanPreferencesKey("use_24h")
        val hidden = stringSetPreferencesKey("hidden_leagues")
        val refresh = intPreferencesKey("refresh_minutes")
        val lead = intPreferencesKey("reminder_lead")
    }

    val settings: Flow<AppSettings> = context.settingsStore.data.map { p ->
        AppSettings(
            themeStyle = p[Keys.theme].toEnum(ThemeStyle.DYNAMIC),
            darkMode = p[Keys.dark].toEnum(DarkMode.SYSTEM),
            zone = p[Keys.zone].toEnum(ZoneChoice.DEVICE),
            use24h = p[Keys.use24h] ?: true,
            hiddenLeagues = p[Keys.hidden] ?: emptySet(),
            refreshMinutes = p[Keys.refresh] ?: 30,
            reminderLeadMinutes = p[Keys.lead] ?: 30,
        )
    }

    suspend fun setThemeStyle(value: ThemeStyle) = edit { it[Keys.theme] = value.name }
    suspend fun setDarkMode(value: DarkMode) = edit { it[Keys.dark] = value.name }
    suspend fun setZone(value: ZoneChoice) = edit { it[Keys.zone] = value.name }
    suspend fun setUse24h(value: Boolean) = edit { it[Keys.use24h] = value }
    suspend fun setRefreshMinutes(value: Int) = edit { it[Keys.refresh] = value }
    suspend fun setReminderLead(value: Int) = edit { it[Keys.lead] = value }

    suspend fun setLeagueHidden(code: String, hidden: Boolean) = edit { p ->
        val current = p[Keys.hidden] ?: emptySet()
        p[Keys.hidden] = if (hidden) current + code else current - code
    }

    suspend fun setHiddenLeagues(codes: Set<String>) = edit { it[Keys.hidden] = codes }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.settingsStore.edit { block(it) }
    }
}

private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T =
    this?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: default
