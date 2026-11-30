package com.esa.moneytracker.notifications

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

class DailyReminderTest {
    private val jakarta = ZoneId.of("Asia/Jakarta")

    @Test
    fun `reminder uses the local time on the same day when still upcoming`() {
        assertEquals(
            Instant.parse("2026-11-30T13:30:00Z"),
            nextReminderAt(Instant.parse("2026-11-30T12:00:00Z"), jakarta, LocalTime.of(20, 30)),
        )
    }

    @Test
    fun `an elapsed time schedules the next day`() {
        assertEquals(
            Instant.parse("2026-12-01T13:30:00Z"),
            nextReminderAt(Instant.parse("2026-11-30T13:30:00Z"), jakarta, LocalTime.of(20, 30)),
        )
    }
}
