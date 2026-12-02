package com.sebatrejo.resem.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RecintoFirestoreMappingTest {
    @Test
    fun mapsFirestoreMaintenanceAndUnavailableStates() {
        assertEquals(
            ESTADO_MANTENCION,
            mapearRecintoFirestore("1", mapOf("estado" to "MANTENCION")).estado
        )
        assertEquals(
            ESTADO_NO_DISPONIBLE,
            mapearRecintoFirestore("2", mapOf("estado" to "NO_DISPONIBLE")).estado
        )
    }

    @Test
    fun normalizesHumanReadableFirestoreStates() {
        assertEquals(
            ESTADO_MANTENCION,
            mapearRecintoFirestore("1", mapOf("estado" to "Mantención")).estado
        )
        assertEquals(
            ESTADO_NO_DISPONIBLE,
            mapearRecintoFirestore("2", mapOf("estado" to "No disponible")).estado
        )
    }

    @Test
    fun missingOrUnknownStateIsNotMarkedAvailable() {
        assertEquals(ESTADO_NO_DISPONIBLE, mapearRecintoFirestore("1", emptyMap()).estado)
        assertEquals(
            ESTADO_NO_DISPONIBLE,
            mapearRecintoFirestore("2", mapOf("estado" to "estado-invalido")).estado
        )
    }
}