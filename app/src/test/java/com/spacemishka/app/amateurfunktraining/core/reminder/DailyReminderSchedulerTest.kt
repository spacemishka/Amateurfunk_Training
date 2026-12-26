package com.spacemishka.app.amateurfunktraining.core.reminder

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime

/**
 * Prueft die Berechnung des Startzeitpunkts der taeglichen Lern-Erinnerung (19:00 Uhr).
 */
class DailyReminderSchedulerTest {

    @Test
    fun `vor der Erinnerungszeit Start noch heute`() {
        val now = LocalDateTime.of(2026, 3, 10, 18, 0, 0)
        val delay = DailyReminderScheduler.delayUntilNextReminder(now)
        assertEquals(Duration.ofHours(1).toMillis(), delay)
    }

    @Test
    fun `nach der Erinnerungszeit Start erst morgen`() {
        val now = LocalDateTime.of(2026, 3, 10, 20, 30, 0)
        val delay = DailyReminderScheduler.delayUntilNextReminder(now)
        assertEquals(Duration.ofHours(22).plusMinutes(30).toMillis(), delay)
    }

    @Test
    fun `genau zur Erinnerungszeit Start erst morgen`() {
        val now = LocalDateTime.of(2026, 3, 10, 19, 0, 0)
        val delay = DailyReminderScheduler.delayUntilNextReminder(now)
        assertEquals(Duration.ofHours(24).toMillis(), delay)
    }

    @Test
    fun `Sekunden und Millisekunden werden abgeschnitten`() {
        val now = LocalDateTime.of(2026, 3, 10, 18, 59, 59, 500_000_000)
        val delay = DailyReminderScheduler.delayUntilNextReminder(now)
        assertEquals(Duration.ofMillis(500).toMillis(), delay)
    }
}
