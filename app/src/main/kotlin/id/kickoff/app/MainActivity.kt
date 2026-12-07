package id.kickoff.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import id.kickoff.app.ui.KickoffRoot
import id.kickoff.app.ui.MainViewModel
import id.kickoff.app.ui.theme.KickoffTheme
import id.kickoff.app.ui.theme.resolveDark

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: MainViewModel = hiltViewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            val dark = resolveDark(settings.darkMode)
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                )
                // Bilah navigasi melayang di bawah: jangan beri scrim tiga-tombol otomatis.
                window.isNavigationBarContrastEnforced = false
                onDispose { }
            }
            KickoffTheme(settings) { KickoffRoot() }
        }
    }
}
