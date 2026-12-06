package id.kickoff.app

import id.kickoff.app.data.parseInstantMillis
import id.kickoff.app.data.parseStatus
import id.kickoff.app.domain.MatchStatus
import id.kickoff.app.util.dayBounds
import id.kickoff.app.util.formatTime
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class TimeAndMapperTest {

    private val jakarta = ZoneId.of("Asia/Jakarta")

    @Test
    fun dayBoundsFollowsChosenZone() {
        val (from, to) = dayBounds(LocalDate.of(2026, 12, 6), jakarta)
        assertEquals(Instant.parse("2026-12-05T17:00:00Z"), from)
        assertEquals(Instant.parse("2026-12-06T17:00:00Z"), to)
    }

    @Test
    fun formatTime24hUsesZone() {
        val kickoff = Instant.parse("2026-12-06T08:30:00Z")
        assertEquals("15:30", formatTime(kickoff, jakarta, true))
        assertEquals("17:30", formatTime(kickoff, ZoneId.of("Asia/Jayapura"), true))
    }

    @Test
    fun parseInstantMillisHandlesUtcAndInvalid() {
        assertEquals(Instant.parse("2026-12-06T08:30:00Z").toEpochMilli(), parseInstantMillis("2026-12-06T08:30:00Z"))
        assertEquals(0L, parseInstantMillis("bukan tanggal"))
    }

    @Test
    fun parseStatusMapsKnownValues() {
        assertEquals(MatchStatus.SCHEDULED, parseStatus("scheduled"))
        assertEquals(MatchStatus.LIVE, parseStatus("LIVE"))
        assertEquals(MatchStatus.FINISHED, parseStatus("finished"))
        assertEquals(MatchStatus.OTHER, parseStatus("postponed"))
    }
}
