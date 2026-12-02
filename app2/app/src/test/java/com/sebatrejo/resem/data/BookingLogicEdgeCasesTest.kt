package com.sebatrejo.resem.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookingLogicEdgeCasesTest {
    @Test
    fun splitsValidBlocksIntoHalfHourIntervals() {
        assertEquals(
            listOf(750 to 780, 780 to 810),
            intervalosDeBloque("12:30 - 13:30")
        )
    }

    @Test
    fun rejectsMalformedOutOfRangeAndReversedBlocks() {
        assertTrue(intervalosDeBloque("12:30").isEmpty())
        assertTrue(intervalosDeBloque("25:00 - 26:00").isEmpty())
        assertTrue(intervalosDeBloque("13:00 - 12:00").isEmpty())
        assertTrue(intervalosDeBloque("12:00 - 12:00").isEmpty())
    }

    @Test
    fun normalizesDateInSlotKeysAndCreatesOneKeyPerSegment() {
        assertEquals("cancha_25-11-2026_0750", claveSegmentoCupo("cancha", "25/11/2026", 750))
        assertEquals(
            listOf("cancha_25-11-2026_0750", "cancha_25-11-2026_0780"),
            segmentosDeBloque("cancha", "25/11/2026", "12:30 - 13:30").map { it.clave }
        )
    }

    @Test
    fun onlyPendingAndApprovedReservationsAreActive() {
        assertTrue(esReservaActiva("PENDIENTE"))
        assertTrue(esReservaActiva("APROBADA"))
        assertFalse(esReservaActiva("RECHAZADA"))
        assertFalse(esReservaActiva("CANCELADA"))
    }

    @Test
    fun adjacentReservationsDoNotConsumeAnotherBlocksCapacity() {
        val reservations = listOf(ReservaCupo("11:30 - 12:30", "APROBADA"))

        assertEquals(2, cuposDisponibles("12:30 - 13:30", 2, reservations))
    }

    @Test
    fun exhaustedCapacityNeverProducesNegativeAvailability() {
        val reservations = listOf(ReservaCupo("12:00 - 13:00", "PENDIENTE"))

        assertEquals(0, cuposDisponibles("12:30 - 13:30", 1, reservations))
        assertEquals(0, cuposDisponibles("12:30 - 13:30", 0, emptyList()))
        assertEquals(0, cuposDisponibles("horario inválido", 4, emptyList()))
    }

    @Test
    fun countsOnlyActiveReservationsOverlappingTheRequestedSegment() {
        val reservations = listOf(
            ReservaCupo("11:30 - 12:30", "PENDIENTE"),
            ReservaCupo("12:00 - 13:00", "RECHAZADA"),
            ReservaCupo("12:30 - 13:30", "APROBADA")
        )

        assertEquals(1, conteoInicialSegmento(12 * 60, reservations))
        assertEquals(1, conteoInicialSegmento(12 * 60 + 30, reservations))
    }

    @Test
    fun assistantPromptsForAQuestionWhenInputIsBlank() {
        assertTrue(responderConsultaReservas("  ", emptyList(), emptyMap()).contains("Pregúntame"))
    }

    @Test
    fun assistantRecognizesHelpQuestionsWithoutAccents() {
        val response = responderConsultaReservas("¿Cómo puedo reservar?", emptyList(), emptyMap())

        assertTrue(response.contains("Para agendar"))
    }

    @Test
    fun scheduleSuggestionsRespectTheMentionedCourt() {
        val selected = Recinto("1", "Cancha de Fútbol 1", "Césped")
        val other = Recinto("2", "Gimnasio Principal", "Multiuso")
        val response = responderConsultaReservas(
            "horarios para Cancha de Fútbol 1",
            listOf(selected, other),
            emptyMap(),
            ahoraMillis = 0L
        )

        assertTrue(response.contains("Cancha de Fútbol 1"))
        assertFalse(response.contains("Gimnasio Principal"))
    }

    @Test
    fun middayAssistantSkipsWindowsOccupiedByActiveReservations() {
        val court = Recinto("1", "Cancha de Fútbol 1", "Césped", cuposTotales = 1)
        val response = responderConsultaReservas(
            "horario cerca de las 12",
            listOf(court),
            mapOf("1" to listOf(ReservaCupo("12:00 - 13:00", "PENDIENTE")))
        )

        assertTrue(response.contains("13:00 - 14:00"))
    }

    @Test
    fun futureTimeCheckRejectsPastAndInvalidDates() {
        assertFalse(bloqueEsFuturo("25/11/2026", "12:30 - 13:30", 1_795_642_800_000L))
        assertFalse(bloqueEsFuturo("31/02/2026", "12:30 - 13:30", 0L))
        assertTrue(bloqueEsFuturo(null, "12:30 - 13:30", 0L))
    }
}