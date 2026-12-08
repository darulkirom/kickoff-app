package id.kickoff.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.kickoff.app.data.prefs.AppSettings
import id.kickoff.app.data.prefs.SettingsRepository
import id.kickoff.app.data.repo.KickoffRepository
import id.kickoff.app.domain.League
import id.kickoff.app.update.UpdateManager
import id.kickoff.app.update.UpdateState
import id.kickoff.app.work.SyncScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val repo: KickoffRepository,
    private val syncScheduler: SyncScheduler,
    private val updater: UpdateManager,
) : ViewModel() {

    val settings: StateFlow<AppSettings> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val leagues: StateFlow<Map<String, League>> = repo.observeLeagues()
        .map { list -> list.associateBy { it.code } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val updateState: StateFlow<UpdateState> = updater.state

    init {
        viewModelScope.launch { repo.refreshLeagues() }
        viewModelScope.launch { repo.pruneOld() }
        viewModelScope.launch {
            settingsRepo.settings.map { it.refreshMinutes }.distinctUntilChanged().collect { syncScheduler.schedule(it) }
        }
        updater.check(manual = false)
    }

    fun checkUpdate() = updater.check(manual = true)
    fun startUpdate() = updater.startUpdate()
    fun dismissUpdate() = updater.dismiss()
}
