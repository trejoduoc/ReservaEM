package com.sebatrejo.resem.data.reservations

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertEquals
import org.junit.Test

class ReservationsApiFactoryTest {
    @Test
    fun noCreaClienteCuandoNoHayUrlConfigurada() {
        assertNull(ReservationsApiFactory.createOrNull(""))
    }

    @Test
    fun rechazaUrlInvalida() {
        assertNull(ReservationsApiFactory.createOrNull("no-es-una-url/"))
    }

    @Test
    fun aceptaBaseUrlLocalValidaSinConectarseAlServidor() {
        assertNotNull(ReservationsApiFactory.createOrNull("http://10.0.2.2:8080/"))
    }

    @Test
    fun convierteLaAsignacionDeEncargadoDesdeElDtoDelServidor() {
        val recinto = RecintoApiDto(
            id = "cancha-1",
            nombre = "Cancha de prueba",
            encargadoId = "usuario-encargado"
        ).toRecinto()

        assertEquals("usuario-encargado", recinto.encargadoId)
    }
}