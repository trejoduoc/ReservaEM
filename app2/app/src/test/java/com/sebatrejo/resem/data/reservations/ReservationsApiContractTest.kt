package com.sebatrejo.resem.data.reservations

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReservationsApiContractTest {
    @Test
    fun reservationDtoConvertsAllPublicFieldsForTheAdminList() {
        val item = ReservaApiDto(
            id = "reserva-1",
            usuarioId = "alumno-1",
            usuarioNombre = "Alumno",
            usuarioCorreo = "alumno@example.com",
            recintoId = "recinto-1",
            recintoNombre = "Cancha",
            fecha = "20/12/2026",
            hora = "08:00 - 09:00",
            estado = "APROBADA",
            timestamp = "2026-12-14T10:00:00Z"
        ).toItem()

        assertEquals("reserva-1", item.id)
        assertEquals("Cancha", item.recintoNombre)
        assertEquals("20/12/2026", item.fecha)
        assertEquals("08:00 - 09:00", item.hora)
        assertEquals("APROBADA", item.estado)
        assertEquals("Alumno", item.usuarioNombre)
        assertEquals("alumno@example.com", item.usuarioCorreo)
    }

    @Test
    fun apiExposesVenueAssignmentAvailabilityAndChatContracts() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("""[{"id":"1","nombre":"Cancha","descripcion":"Césped","estado":"DISPONIBLE","cuposTotales":8,"encargadoId":"manager-1"}]"""))
            server.enqueue(MockResponse().setBody("""[{"fecha":"20/12/2026","estado":"DISPONIBLE","capacidad":8,"cuposPorBloque":{"08:00 - 09:00":8}}]"""))
            server.enqueue(MockResponse().setBody("""{"id":"1","nombre":"Cancha","descripcion":"Césped","estado":"MANTENCION","cuposTotales":8,"encargadoId":"manager-1"}"""))
            server.enqueue(MockResponse().setBody("""[{"id":"manager-1","nombre":"Encargado","correo":"manager@example.com","rol":"ENCARGADO_RECINTO"}]"""))
            server.enqueue(MockResponse().setBody("""{"id":"1","nombre":"Cancha","descripcion":"Césped","estado":"DISPONIBLE","cuposTotales":8,"encargadoId":"manager-1"}"""))
            server.enqueue(MockResponse().setBody("""[{"id":"reserva-1","usuarioId":"alumno-1","usuarioNombre":"Alumno","recintoNombre":"Cancha","fecha":"20/12/2026","hora":"08:00 - 09:00","estado":"APROBADA","ultimoMensaje":"Hola","timestamp":"2026-12-14T10:00:00Z"}]"""))
            server.enqueue(MockResponse().setBody("""[{"id":"mensaje-1","senderId":"alumno-1","senderName":"Alumno","body":"Hola","timestamp":"2026-12-14T10:00:00Z"}]"""))
            server.enqueue(MockResponse().setResponseCode(201).setBody("""{"id":"mensaje-2","senderId":"admin-1","senderName":"Admin","body":"Respuesta","timestamp":"2026-12-14T10:01:00Z"}"""))
            server.start()
            val api = requireNotNull(ReservationsApiFactory.createOrNull(server.url("/").toString()))

            assertEquals("manager-1", api.recintos().single().encargadoId)
            assertEquals(8, api.disponibilidad("1", listOf("20/12/2026")).single().capacidad)
            assertEquals("MANTENCION", api.actualizarEstadoRecinto(
                "1",
                ActualizarEstadoRecintoApiRequest("MANTENCION")
            ).estado)
            assertEquals("ENCARGADO_RECINTO", api.encargados().single().rol)
            assertEquals("manager-1", api.asignarEncargado(
                "1",
                AsignarEncargadoApiRequest("manager-1")
            ).encargadoId)
            assertEquals("Hola", api.conversaciones().single().ultimoMensaje)
            assertEquals("Hola", api.mensajes("reserva-1").single().body)
            assertEquals("Respuesta", api.enviarMensaje("reserva-1", CrearMensajeApiRequest("Respuesta")).body)

            val requests = (1..8).map { server.takeRequest() }
            assertEquals(listOf("GET", "GET", "PUT", "GET", "PUT", "GET", "GET", "POST"), requests.map { it.method })
            assertTrue(requests[0].path.orEmpty().startsWith("/api/v1/recintos"))
            assertTrue(requests[1].path.orEmpty().contains("disponibilidad"))
            assertTrue(requests[7].path.orEmpty().contains("/mensajes"))
        }
    }

    @Test
    fun standaloneRequestDtosRetainTheSuppliedValues() {
        assertEquals("MANTENCION", ActualizarEstadoRecintoApiRequest("MANTENCION").estado)
        assertEquals("manager-1", AsignarEncargadoApiRequest("manager-1").usuarioId)
        assertEquals(8, DisponibilidadDiaApiDto(capacidad = 8).capacidad)
        assertEquals("manager@example.com", EncargadoApiDto(correo = "manager@example.com").correo)
        assertEquals("mensaje", MensajeApiDto(body = "mensaje").body)
        assertEquals("reserva-1", ConversacionApiDto(id = "reserva-1").id)
        assertEquals("respuesta", CrearMensajeApiRequest("respuesta").body)
    }
}