package com.sebatrejo.resem.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalendarEventTest {
    @Test
    fun parsesOneHourReservationBlock() {
        val times = parseCalendarEventTimes("25/11/2026", "08:00 - 09:00")

        requireNotNull(times)
        assertEquals(60 * 60 * 1000L, times.endsAt - times.startsAt)
    }

    @Test
    fun rejectsInvalidDatesAndMalformedBlocks() {
        assertNull(parseCalendarEventTimes("31/02/2026", "08:00 - 09:00"))
        assertNull(parseCalendarEventTimes("25/11/2026", "horario inválido"))
    }
}