package id.kickoff.app.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.kickoff.app.BuildConfig

private fun sizeLabel(bytes: Long): String =
    if (bytes <= 0) "" else " (${"%.1f".format(bytes / 1_048_576.0)} MB)"

/** Kartu di atas Pengaturan: versi terpasang, cek manual, dan tombol pasang. */
@Composable
fun UpdateCard(
    state: UpdateState,
    onCheck: () -> Unit,
    onUpdate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = colors.primaryContainer) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Kickoff v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onPrimaryContainer,
            )
            val message = when (state) {
                UpdateState.Idle -> "Cek apakah ada versi baru."
                UpdateState.Checking -> "Mengecek pembaruan..."
                UpdateState.UpToDate -> "Sudah versi terbaru."
                is UpdateState.Available -> "Versi ${state.version} tersedia${sizeLabel(state.size)}."
                is UpdateState.NeedsPermission -> "Izinkan Kickoff memasang aplikasi, lalu tekan Perbarui lagi."
                is UpdateState.Downloading -> "Mengunduh v${state.version}... ${(state.progress * 100).toInt()}%"
                is UpdateState.Installing -> "Memasang v${state.version}..."
                is UpdateState.Error -> state.message
            }
            Text(message, style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer)
            if (state is UpdateState.Downloading) {
                LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (state) {
                    is UpdateState.Available, is UpdateState.NeedsPermission -> Button(onClick = onUpdate) { Text("Perbarui") }
                    is UpdateState.Checking, is UpdateState.Downloading, is UpdateState.Installing -> Unit
                    else -> OutlinedButton(onClick = onCheck) { Text("Cek pembaruan") }
                }
            }
        }
    }
}

/** Dialog otomatis saat versi baru ditemukan di awal aplikasi. */
@Composable
fun UpdateDialog(state: UpdateState, onUpdate: () -> Unit, onDismiss: () -> Unit) {
    val info = when (state) {
        is UpdateState.Available -> state
        is UpdateState.NeedsPermission -> state.info
        else -> null
    } ?: return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pembaruan tersedia: v${info.version}") },
        text = {
            Text(
                (info.notes.ifBlank { "Versi baru Kickoff siap dipasang." }).take(400) + sizeLabel(info.size),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = { Button(onClick = onUpdate) { Text("Perbarui") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Nanti") } },
    )
}
