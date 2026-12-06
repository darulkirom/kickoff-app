package id.kickoff.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val idLocale: Locale = Locale.forLanguageTag("id-ID")

/** Batas awal (inklusif) dan akhir (eksklusif) satu hari kalender di zona tertentu. */
fun dayBounds(date: LocalDate, zone: ZoneId): Pair<Instant, Instant> =
    date.atStartOfDay(zone).toInstant() to date.plusDays(1).atStartOfDay(zone).toInstant()

fun formatTime(instant: Instant, zone: ZoneId, use24h: Boolean): String {
    val pattern = if (use24h) "HH:mm" else "h:mm a"
    return DateTimeFormatter.ofPattern(pattern, idLocale).withZone(zone).format(instant)
}

fun formatDayHeader(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", idLocale))

fun formatDayShort(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("EEE", idLocale))

fun formatDayNumber(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("d MMM", idLocale))

fun formatDateTime(instant: Instant, zone: ZoneId, use24h: Boolean): String {
    val pattern = if (use24h) "EEE, d MMM HH:mm" else "EEE, d MMM h:mm a"
    return DateTimeFormatter.ofPattern(pattern, idLocale).withZone(zone).format(instant)
}
