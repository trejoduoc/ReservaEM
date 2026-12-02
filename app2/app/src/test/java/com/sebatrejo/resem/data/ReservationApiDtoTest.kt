package com.sebatrejo.resem.data

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Test

class ReservationApiDtoTest {

    @Test
    fun parsesBackendReservationAndMapsFieldsForTheScreen() {
        val reservation = Gson().fromJson(
            """{"id":"res-1","usuarioId":"user-1","usuarioNombre":"Ana","usuarioCorreo":"ana@example.com","recintoId":"court-1","recintoNombre":"Cancha Norte","fecha":"08/12/2026","hora":"8:00 - 9:00","estado":"PENDIENTE","timestamp":"2026-12-01T10:00:00Z","cupos":1,"slotKeys":["court-1_08-12-2026_0480"]}""",
            ReservaApiDto::class.java
        )

        assertEquals("res-1", reservation.toItem().id)
        assertEquals("Cancha Norte", reservation.toItem().recintoNombre)
        assertEquals("Ana", reservation.toItem().usuarioNombre)
        assertEquals("ana@example.com", reservation.toItem().usuarioCorreo)
        assertEquals("PENDIENTE", reservation.toItem().estado)
    }

    @Test
    fun parsesAnonymousOccupanciesWithoutReservationOwnerData() {
        val availability = Gson().fromJson(
            """{"recintoId":"court-1","estado":"DISPONIBLE","cuposTotales":4,"ocupaciones":[{"fecha":"08/12/2026","hora":"8:00 - 9:00"}]}""",
            RecintoDisponibilidadApiDto::class.java
        )

        assertEquals(4, availability.cuposTotales)
        assertEquals("08/12/2026", availability.ocupaciones.single().fecha)
        assertEquals("8:00 - 9:00", availability.ocupaciones.single().hora)
    }
}