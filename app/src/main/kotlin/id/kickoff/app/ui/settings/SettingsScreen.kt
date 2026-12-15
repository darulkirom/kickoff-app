package id.kickoff.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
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
import id.kickoff.app.ui.components.TeamLogo
import id.kickoff.app.ui.theme.resolveDark
import id.kickoff.app.ui.theme.schemeFor
import id.kickoff.app.update.UpdateCard
import id.kickoff.app.update.UpdateManager
import id.kickoff.app.update.UpdateState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val repo: KickoffRepository,
    private val updateManager: UpdateManager,
) : ViewModel() {

    val settings: StateFlow<AppSettings> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val leagues: StateFlow<List<League>> =
        repo.observeLeagues().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val updateState: StateFlow<UpdateState> = updateManager.state

    fun checkForUpdates(manual: Boolean = true) = updateManager.check(manual)
    fun installUpdate() = updateManager.startUpdate()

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
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
        )
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun <T> ChoiceRow(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option)) },
                shape = CircleShape,
            )
        }
    }
}

@Composable
private fun ThemeOption(style: ThemeStyle, scheme: ColorScheme, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = scheme.surface,
        border = BorderStroke(if (selected) 3.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant),
    ) {
        Column(
            Modifier.padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(scheme.primary, scheme.secondary, scheme.tertiary).forEach {
                    Box(Modifier.size(18.dp).clip(CircleShape).background(it))
                }
            }
            Text(
                style.label,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}

@Composable
fun SettingsScreen(padding: PaddingValues, vm: SettingsViewModel = hiltViewModel()) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val leagues by vm.leagues.collectAsStateWithLifecycle()
    val updateState by vm.updateState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.checkForUpdates(manual = false) }
    var cleared by remember { mutableStateOf(false) }
    val dark = resolveDark(s.darkMode)
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.padding(padding).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Group("Tampilan") {
                Label("Gaya tema")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeStyle.entries.forEach { style ->
                        ThemeOption(
                            style = style,
                            scheme = schemeFor(style, dark, context),
                            selected = style == s.themeStyle,
                            onClick = { vm.setTheme(style) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Label("Mode")
                ChoiceRow(DarkMode.entries, s.darkMode, { it.label }, vm::setDark)
            }
        }
        item {
            Group("Waktu") {
                Label("Zona waktu")
                ChoiceRow(ZoneChoice.entries, s.zone, { it.label }, vm::setZone)
                Label("Format jam")
                ChoiceRow(listOf(true, false), s.use24h, { if (it) "24 jam" else "12 jam" }, vm::setUse24h)
            }
        }
        item {
            Group("Pembaruan aplikasi") {
                UpdateCard(
                    state = updateState,
                    onCheck = { vm.checkForUpdates(manual = true) },
                    onUpdate = vm::installUpdate,
                )
            }
        }
        item {
            Group("Pengingat pertandingan") {
                Label("Perbarui jadwal otomatis tiap")
                ChoiceRow(RefreshOptions, s.refreshMinutes, { if (it >= 60) "${it / 60} jam" else "$it menit" }, vm::setRefresh)
                Label("Ingatkan sebelum kickoff")
                ChoiceRow(ReminderLeadOptions, s.reminderLeadMinutes, { "$it menit" }, vm::setLead)
            }
        }
        item {
            Group("Data") {
                OutlinedButton(onClick = { cleared = false; vm.clearCache { cleared = true } }) { Text("Hapus cache") }
                if (cleared) {
                    Text("Cache dihapus.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Group("Liga ditampilkan") {
                TextButton(onClick = vm::showAll) { Text("Tampilkan semua liga") }
                leagues.forEach { league ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TeamLogo(league.logo, league.name, 28.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(league.name, style = MaterialTheme.typography.bodyMedium)
                            league.country?.let {
                                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = league.code !in s.hiddenLeagues,
                            onCheckedChange = { vm.setLeagueHidden(league.code, !it) },
                        )
                    }
                }
            }
        }
        item {
            Text(
                "Kickoff v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
}
