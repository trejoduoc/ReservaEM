package com.sebatrejo.resem.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookingScheduleTest {

    @Test
    void createsMatchingHalfHourSlotKeysForAndroidSchedule() {
        var slots = BookingSchedule.segments("3", "08/12/2026", "8:00 - 9:00");

        assertEquals(2, slots.size());
        assertEquals("3_08-12-2026_0480", slots.get(0).key());
        assertEquals("3_08-12-2026_0510", slots.get(1).key());
    }

    @Test
    void rejectsInvalidDatesAndBlocks() {
        assertThrows(IllegalArgumentException.class,
                () -> BookingSchedule.segments("1", "31/02/2026", "8:00 - 9:00"));
        assertThrows(IllegalArgumentException.class,
                () -> BookingSchedule.segments("1", "08/12/2026", "8:00 - 9:30"));
        assertThrows(IllegalArgumentException.class,
                () -> BookingSchedule.segments("1", "08/12/2026", "7:30 - 8:30"));
    }

    @Test
    void onlyAcceptsFutureReservations() {
        String tomorrow = LocalDate.now(ZoneId.of("America/Santiago"))
                .plusDays(1)
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String yesterday = LocalDate.now(ZoneId.of("America/Santiago"))
                .minusDays(1)
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        BookingSchedule.validateFuture(tomorrow, "8:00 - 9:00");
        assertThrows(IllegalArgumentException.class,
                () -> BookingSchedule.validateFuture(yesterday, "8:00 - 9:00"));
    }

    @Test
    void detectsOverlappingBookingsAndActiveStatuses() {
        assertTrue(BookingSchedule.occupiesSegment("8:00 - 9:00", 510));
        assertFalse(BookingSchedule.occupiesSegment("8:00 - 9:00", 540));
        assertTrue(BookingSchedule.isActive("PENDIENTE"));
        assertTrue(BookingSchedule.isActive("APROBADA"));
        assertFalse(BookingSchedule.isActive("RECHAZADA"));
    }
}