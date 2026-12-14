package com.sebatrejo.resem.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RecintoStateNormalizationTest {
    @Test
    fun keepsMaintenanceAndUnavailableStates() {
        assertEquals(
            ESTADO_MANTENCION,
            normalizarEstadoRecinto("MANTENCION")
        )
        assertEquals(
            ESTADO_NO_DISPONIBLE,
            normalizarEstadoRecinto("NO_DISPONIBLE")
        )
    }

    @Test
    fun normalizesHumanReadableVenueStates() {
        assertEquals(
            ESTADO_MANTENCION,
            normalizarEstadoRecinto("Mantención")
        )
        assertEquals(
            ESTADO_NO_DISPONIBLE,
            normalizarEstadoRecinto("No disponible")
        )
    }

    @Test
    fun missingOrUnknownStateIsNotMarkedAvailable() {
        assertEquals(ESTADO_NO_DISPONIBLE, normalizarEstadoRecinto(null))
        assertEquals(
            ESTADO_NO_DISPONIBLE,
            normalizarEstadoRecinto("estado-invalido")
        )
    }
}