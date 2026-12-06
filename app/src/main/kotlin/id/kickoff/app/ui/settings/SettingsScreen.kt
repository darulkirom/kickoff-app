package id.kickoff.app.ui.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.kickoff.app.BuildConfig
import id.kickoff.app.data.prefs.AppSettings
import id.kickoff.app.data.prefs.DarkMode
import id.kickoff.app.data.prefs.RefreshOptions
import id.kickoff.app.data.prefs.ReminderLeadOptions
import id.kickoff.app.data.prefs.SettingsRepository
import id.kickoff.app.data.prefs.ThemeStyle
import id.kickoff.app.data.prefs.ZoneChoice
import id.kickoff.app.data.repo.KickoffRepository
import id.kickoff.app.domain.League
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val repo: KickoffRepository,
) : ViewModel() {

    val settings: StateFlow<AppSettings> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val leagues: StateFlow<List<League>> =
        repo.observeLeagues().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setTheme(v: ThemeStyle) = viewModelScope.launch { settingsRepo.setThemeStyle(v) }
    fun setDark(v: DarkMode) = viewModelScope.launch { settingsRepo.setDarkMode(v) }
    fun setZone(v: ZoneChoice) = viewModelScope.launch { settingsRepo.setZone(v) }
    fun setUse24h(v: Boolean) = viewModelScope.launch { settingsRepo.setUse24h(v) }
    fun setRefresh(v: Int) = viewModelScope.launch { settingsRepo.setRefreshMinutes(v) }
    fun setLead(v: Int) = viewModelScope.launch { settingsRepo.setReminderLead(v) }
    fun setLeagueHidden(code: String, hidden: Boolean) = viewModelScope.launch { settingsRepo.setLeagueHidden(code, hidden) }
    fun showAll() = viewModelScope.launch { settingsRepo.setHiddenLeagues(emptySet()) }

    fun clearCache(onDone: () -> Unit) {
        viewModelScope.launch {
            repo.clearCache()
            repo.refreshLeagues()
            onDone()
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun <T> ChoiceRow(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option)) },
            )
        }
    }
}

@Composable
fun SettingsScreen(padding: PaddingValues, vm: SettingsViewModel = hiltViewModel()) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val leagues by vm.leagues.collectAsStateWithLifecycle()
    var cleared by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.padding(padding).fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item { SectionTitle("Gaya tema") }
        item { ChoiceRow(ThemeStyle.entries, s.themeStyle, { it.label }, vm::setTheme) }
        item { SectionTitle("Mode tampilan") }
        item { ChoiceRow(DarkMode.entries, s.darkMode, { it.label }, vm::setDark) }
        item { SectionTitle("Zona waktu") }
        item { ChoiceRow(ZoneChoice.entries, s.zone, { it.label }, vm::setZone) }
        item { SectionTitle("Format jam") }
        item { ChoiceRow(listOf(true, false), s.use24h, { if (it) "24 jam" else "12 jam" }, vm::setUse24h) }
        item { SectionTitle("Interval perbarui otomatis") }
        item { ChoiceRow(RefreshOptions, s.refreshMinutes, { if (it >= 60) "${it / 60} jam" else "$it menit" }, vm::setRefresh) }
        item { SectionTitle("Pengingat sebelum kickoff") }
        item { ChoiceRow(ReminderLeadOptions, s.reminderLeadMinutes, { "$it menit" }, vm::setLead) }
        item { HorizontalDivider(Modifier.padding(vertical = 12.dp)) }
        item { SectionTitle("Data") }
        item {
            OutlinedButton(
                onClick = { cleared = false; vm.clearCache { cleared = true } },
                modifier = Modifier.padding(horizontal = 16.dp),
            ) { Text("Hapus cache") }
            if (cleared) {
                Text(
                    "Cache dihapus.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }
        item { HorizontalDivider(Modifier.padding(vertical = 12.dp)) }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Liga ditampilkan", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = vm::showAll) { Text("Tampilkan semua") }
            }
        }
        items(leagues, key = { it.code }) { league ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    league.name + (league.country?.let { " · $it" } ?: ""),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Switch(
                    checked = league.code !in s.hiddenLeagues,
                    onCheckedChange = { vm.setLeagueHidden(league.code, !it) },
                )
            }
        }
        item { HorizontalDivider(Modifier.padding(vertical = 12.dp)) }
        item {
            Text(
                "Kickoff v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}
