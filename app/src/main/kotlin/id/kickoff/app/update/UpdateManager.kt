package id.kickoff.app.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import id.kickoff.app.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val version: String, val notes: String, val url: String, val size: Long) : UpdateState
    data class NeedsPermission(val info: Available) : UpdateState
    data class Downloading(val version: String, val progress: Float) : UpdateState
    data class Installing(val version: String) : UpdateState
    data class Error(val message: String) : UpdateState
}

@Serializable
internal data class GhAsset(
    val name: String,
    @SerialName("browser_download_url") val url: String,
    val size: Long = 0,
)

@Serializable
internal data class GhRelease(
    @SerialName("tag_name") val tag: String,
    val body: String? = null,
    val draft: Boolean = false,
    val assets: List<GhAsset> = emptyList(),
)

/** Cek rilis terbaru di GitHub, unduh APK, lalu pasang lewat PackageInstaller. */
@Singleton
class UpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val client: OkHttpClient,
    private val json: Json,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs = context.getSharedPreferences("update", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()
    private var pending: UpdateState.Available? = null

    /** manual = dari tombol; otomatis dibatasi sekali tiap 6 jam dan diam saat gagal. */
    fun check(manual: Boolean) {
        val busy = _state.value
        if (busy is UpdateState.Checking || busy is UpdateState.Downloading || busy is UpdateState.Installing) return
        val now = System.currentTimeMillis()
        if (!manual && now - prefs.getLong(KEY_LAST, 0L) < SIX_HOURS) return
        scope.launch {
            _state.value = UpdateState.Checking
            try {
                val request = Request.Builder()
                    .url(RELEASES_URL)
                    .header("Accept", "application/vnd.github+json")
                    .build()
                val body = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) error("HTTP ${response.code}")
                    response.body?.string().orEmpty()
                }
                prefs.edit().putLong(KEY_LAST, now).apply()
                val releases = json.decodeFromString<List<GhRelease>>(body)
                val release = releases.firstOrNull { r -> !r.draft && r.assets.any { it.name.endsWith(".apk") } }
                val apk = release?.assets?.firstOrNull { it.name.endsWith(".apk") }
                if (release != null && apk != null && isNewer(release.tag.removePrefix("v"), BuildConfig.VERSION_NAME)) {
                    val info = UpdateState.Available(
                        version = release.tag.removePrefix("v"),
                        notes = release.body.orEmpty().trim(),
                        url = apk.url,
                        size = apk.size,
                    )
                    pending = info
                    _state.value = info
                } else {
                    _state.value = if (manual) UpdateState.UpToDate else UpdateState.Idle
                }
            } catch (e: Exception) {
                _state.value = if (manual) UpdateState.Error("Gagal mengecek pembaruan: ${e.message ?: "tidak ada koneksi"}") else UpdateState.Idle
            }
        }
    }

    fun startUpdate() {
        val info = pending ?: return
        if (!context.packageManager.canRequestPackageInstalls()) {
            _state.value = UpdateState.NeedsPermission(info)
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        }
        scope.launch {
            try {
                _state.value = UpdateState.Downloading(info.version, 0f)
                val file = download(info)
                _state.value = UpdateState.Installing(info.version)
                install(file)
            } catch (e: Exception) {
                _state.value = UpdateState.Error("Pembaruan gagal: ${e.message ?: "kesalahan tidak dikenal"}")
            }
        }
    }

    fun dismiss() {
        if (_state.value !is UpdateState.Checking &&
            _state.value !is UpdateState.Downloading &&
            _state.value !is UpdateState.Installing
        ) {
            pending = null
            _state.value = UpdateState.Idle
        }
    }

    fun onInstallFailed(message: String?) {
        _state.value = UpdateState.Error("Pemasangan gagal${message?.let { ": $it" } ?: ""}")
    }

    private fun download(info: UpdateState.Available): File {
        val dir = File(context.cacheDir, "update").apply { mkdirs() }
        val file = File(dir, "Kickoff-${info.version}.apk")
        val http = client.newBuilder()
            .callTimeout(0, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
        http.newCall(Request.Builder().url(info.url).build()).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            val body = response.body ?: error("respons kosong")
            val total = body.contentLength().takeIf { it > 0 } ?: info.size
            body.byteStream().use { input ->
                file.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    var done = 0L
                    var lastStep = -1
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        out.write(buffer, 0, read)
                        done += read
                        if (total > 0) {
                            val step = (done * 100 / total).toInt()
                            if (step != lastStep) {
                                lastStep = step
                                _state.value = UpdateState.Downloading(info.version, done.toFloat() / total)
                            }
                        }
                    }
                }
            }
        }
        return file
    }

    private fun install(file: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            file.inputStream().use { input ->
                session.openWrite("kickoff.apk", 0, file.length()).use { out ->
                    input.copyTo(out)
                    session.fsync(out)
                }
            }
            val intent = Intent(context, InstallResultReceiver::class.java).setPackage(context.packageName)
            val pi = PendingIntent.getBroadcast(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            session.commit(pi.intentSender)
        }
    }

    companion object {
        private const val RELEASES_URL = "https://api.github.com/repos/darulkirom/kickoff-app/releases?per_page=5"
        private const val KEY_LAST = "last_check"
        private const val SIX_HOURS = 6L * 60 * 60 * 1000

        internal fun isNewer(remote: String, local: String): Boolean {
            fun parts(v: String) = v.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
            val a = parts(remote)
            val b = parts(local)
            for (i in 0 until maxOf(a.size, b.size)) {
                val x = a.getOrElse(i) { 0 }
                val y = b.getOrElse(i) { 0 }
                if (x != y) return x > y
            }
            return false
        }
    }
}
