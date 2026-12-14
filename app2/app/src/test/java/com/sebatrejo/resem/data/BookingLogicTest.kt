package com.sebatrejo.resem.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

class BookingLogicTest {
    @Test
    fun chatIsAvailableForPendingOrApprovedReservationsMoreThanAWeekAhead() {
        val now = millis("02/12/2026 10:00")

        assertTrue(reservaPermiteChat("PENDIENTE", "15/12/2026", "09:00 - 10:00", now))
        assertTrue(reservaPermiteChat("APROBADA", "15/12/2026", "09:00 - 10:00", now))
        assertTrue(reservaPermiteChat("APROBADA", "12/12/2026", "09:00 - 10:00", now))
        assertTrue(reservaPermiteChat("PENDIENTE", "2026-12-15", "09:00 - 10:00", now))
    }

    @Test
    fun chatIsUnavailableForRejectedOrExpiredReservations() {
        val now = millis("05/12/2026 10:01")

        assertFalse(reservaPermiteChat("RECHAZADA", "05/12/2026", "09:00 - 10:00", now))
        assertFalse(reservaPermiteChat("APROBADA", "05/12/2026", "09:00 - 10:00", now))
        assertFalse(reservaPermiteChat("PENDIENTE", "fecha inválida", "09:00 - 10:00", now))
    }

    @Test
    fun reservationMessagesExpireOneWeekAfterTheBookedTime() {
        assertFalse(reservaTieneMensajesExpirados("05/12/2026", "09:00 - 10:00", millis("12/12/2026 09:59")))
        assertTrue(reservaTieneMensajesExpirados("05/12/2026", "09:00 - 10:00", millis("12/12/2026 10:00")))
    }
    @Test
    fun createsHalfHourBlocksIncludingTheRequestedTwelveThirtyWindow() {
        assertTrue("12:30 - 13:30" in BLOQUES_HORARIO)
        assertEquals(2, segmentosDeBloque("1", "25/11/2026", "12:30 - 13:30").size)
    }

    @Test
    fun overlappingReservationsConsumeOneCupoAndRejectedOnesDoNot() {
        val reservations = listOf(
            ReservaCupo("12:00 - 13:00", "APROBADA"),
            ReservaCupo("12:30 - 13:30", "RECHAZADA")
        )

        assertEquals(3, cuposDisponibles("12:30 - 13:30", 4, reservations))
    }

    @Test
    fun dayAvailabilityDistinguishesFreePartiallyBookedAndFullDays() {
        val date = "01/01/2099"
        val approvedReservation = ReservaCupo("08:00 - 09:00", "APROBADA")
        val fullDayReservations = BLOQUES_HORARIO.map { ReservaCupo(it, "APROBADA") }

        assertEquals(EstadoDisponibilidadDia.DISPONIBLE, calcularDisponibilidadDia(date, 1, emptyList(), ahoraMillis = 0L))
        assertEquals(EstadoDisponibilidadDia.PARCIAL, calcularDisponibilidadDia(date, 1, listOf(approvedReservation), ahoraMillis = 0L))
        assertEquals(EstadoDisponibilidadDia.COMPLETO, calcularDisponibilidadDia(date, 1, fullDayReservations, ahoraMillis = 0L))
    }

    @Test
    fun rejectedReservationsDoNotMarkDayAsPartiallyBooked() {
        val rejectedReservation = ReservaCupo("08:00 - 09:00", "RECHAZADA")

        assertEquals(
            EstadoDisponibilidadDia.DISPONIBLE,
            calcularDisponibilidadDia("01/01/2099", 1, listOf(rejectedReservation), ahoraMillis = 0L)
        )
    }

    @Test
    fun unavailableVenueAndDaysWithoutFutureHoursHaveDistinctStates() {
        assertEquals(
            EstadoDisponibilidadDia.CERRADO,
            calcularDisponibilidadDia("01/01/2099", 1, emptyList(), ESTADO_MANTENCION, ahoraMillis = 0L)
        )
        assertEquals(
            EstadoDisponibilidadDia.SIN_HORARIOS,
            calcularDisponibilidadDia("01/01/2099", 1, emptyList(), ahoraMillis = Long.MAX_VALUE)
        )
    }

    @Test
    fun chatbotSuggestsTheFirstOpenWindowNearNoon() {
        val court = Recinto("1", "Cancha de Fútbol 1", "Césped", cuposTotales = 4)
        val answer = responderConsultaReservas("busca un horario cerca de las 12", listOf(court), emptyMap())

        assertTrue(answer.contains("12:30 - 13:30"))
        assertTrue(answer.contains("4 cupos"))
    }

    @Test
    fun unavailableCourtsAreNotSuggestedByChatbot() {
        val court = Recinto("2", "Cancha de Fútbol 2", "Césped", ESTADO_MANTENCION, 12)
        val answer = responderConsultaReservas("horario cerca de las 12", listOf(court), emptyMap())

        assertTrue(answer.contains("No veo ventanas disponibles"))
    }

    @Test
    fun chatbotListsBookableHoursWhenAskedForSchedules() {
        val court = Recinto("1", "Cancha de Fútbol 1", "Césped", cuposTotales = 4)
        val answer = responderConsultaReservas("dame los horarios para agendar", listOf(court), emptyMap())

        assertTrue(answer.contains("Estos bloques tienen cupos"))
        assertTrue(answer.contains("Cancha de Fútbol 1"))
    }

    @Test
    fun chatbotAnswersSupportedAvailabilityQuestion() {
        val court = Recinto("1", "Cancha de Fútbol 1", "Césped", cuposTotales = 4)
        val answer = responderConsultaReservas("¿Qué canchas están disponibles?", listOf(court), emptyMap())

        assertTrue(answer.contains("Canchas con cupos disponibles"))
        assertTrue(answer.contains("Cancha de Fútbol 1"))
    }

    @Test
    fun chatbotUsesServerAvailabilityAndShowsRemainingCupos() {
        val court = Recinto("1", "Cancha de Fútbol 1", "Césped", cuposTotales = 12)
        val availability = mapOf("1" to mapOf("12:30 - 13:30" to 3))
        val answer = responderConsultaDisponibilidad(
            "busca un horario cerca de las 12",
            listOf(court),
            availability,
            fechaConsulta = "01/01/2099",
            ahoraMillis = 0L
        )

        assertTrue(answer.contains("12:30 - 13:30"))
        assertTrue(answer.contains("3 cupos"))
    }

    @Test
    fun chatbotDoesNotSuggestSlotsWithNoServerAvailability() {
        val court = Recinto("1", "Cancha de Fútbol 1", "Césped", cuposTotales = 12)
        val answer = responderConsultaDisponibilidad(
            "horarios para reservar",
            listOf(court),
            mapOf("1" to mapOf("12:30 - 13:30" to 0)),
            fechaConsulta = "01/01/2099",
            ahoraMillis = 0L
        )

        assertTrue(answer.contains("No encontré bloques con cupos"))
    }

    @Test
    fun chatbotDeclinesQuestionsOutsideItsScopeAndSuggestsSupportedTopics() {
        val court = Recinto("1", "Cancha de Fútbol 1", "Césped", cuposTotales = 4)
        val answer = responderConsultaReservas("dónde queda Melipilla", listOf(court), emptyMap())

        assertTrue(answer.contains("No entendí"))
        assertTrue(answer.contains("preguntas frecuentes"))
        assertFalse(answer.contains("Canchas con cupos disponibles"))
    }

    @Test
    fun doesNotSuggestPastTimesForTheSelectedDay() {
        val afterNoon = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.NOVEMBER, 25, 14, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertFalse(bloqueEsFuturo("25/11/2026", "12:30 - 13:30", afterNoon))
        assertTrue(bloqueEsFuturo("01/01/2099", "12:30 - 13:30", 0L))
    }

    private fun millis(value: String): Long =
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ROOT).parse(value)!!.time
}