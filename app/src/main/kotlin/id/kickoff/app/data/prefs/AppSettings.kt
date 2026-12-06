package id.kickoff.app.data.prefs

import java.time.ZoneId

enum class ThemeStyle(val label: String) {
    DYNAMIC("Material You"),
    NEON("Dark stadium neon"),
    RETRO("Scoreboard retro"),
}

enum class DarkMode(val label: String) {
    SYSTEM("Ikut sistem"),
    LIGHT("Terang"),
    DARK("Gelap"),
}

enum class ZoneChoice(val label: String, val zoneId: String?) {
    DEVICE("Ikut perangkat", null),
    WIB("WIB (Jakarta)", "Asia/Jakarta"),
    WITA("WITA (Makassar)", "Asia/Makassar"),
    WIT("WIT (Jayapura)", "Asia/Jayapura");

    fun toZoneId(): ZoneId = zoneId?.let { ZoneId.of(it) } ?: ZoneId.systemDefault()
}

data class AppSettings(
    val themeStyle: ThemeStyle = ThemeStyle.DYNAMIC,
    val darkMode: DarkMode = DarkMode.SYSTEM,
    val zone: ZoneChoice = ZoneChoice.DEVICE,
    val use24h: Boolean = true,
    val hiddenLeagues: Set<String> = emptySet(),
    val refreshMinutes: Int = 30,
    val reminderLeadMinutes: Int = 30,
)

val RefreshOptions = listOf(15, 30, 60, 180)
val ReminderLeadOptions = listOf(10, 15, 30, 60)
