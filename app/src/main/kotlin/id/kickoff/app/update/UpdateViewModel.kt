package id.kickoff.app.update

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class UpdateViewModel @Inject constructor(
    private val manager: UpdateManager,
) : ViewModel() {
    val state: StateFlow<UpdateState> = manager.state

    init {
        manager.check(manual = false)
    }

    fun install() = manager.startUpdate()
    fun dismiss() = manager.dismiss()
}
