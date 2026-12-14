package com.sebatrejo.resem.data.reservations

import com.sebatrejo.resem.data.ReservationRepository
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import java.io.IOException

class ReservationsApiRepositoryTest {
    @Test
    fun repositoryDelegatesHealthCrudAndReservationConversion() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("""{"status":"UP"}"""))
            server.enqueue(MockResponse().setBody("[]"))
            server.enqueue(MockResponse().setBody(reservaJson()))
            server.enqueue(MockResponse().setResponseCode(201).setBody(reservaJson()))
            server.enqueue(MockResponse().setBody(reservaJson().replace("PENDIENTE", "APROBADA")))
            server.enqueue(MockResponse().setResponseCode(204))
            server.enqueue(MockResponse().setResponseCode(409).setBody("conflict"))
            server.start()
            val api = requireNotNull(ReservationsApiFactory.createOrNull(server.url("/").toString()))
            val repository = ReservationsApiRepository(api)

            assertEquals("UP", repository.health().getOrThrow().status)
            assertTrue(repository.listar().getOrThrow().isEmpty())
            assertEquals("reserva-1", repository.obtener("reserva-1").getOrThrow().id)
            assertEquals("Cancha", repository.crear(CrearReservaApiRequest("1", "20/12/2026", "08:00 - 09:00")).getOrThrow().recintoNombre)
            assertEquals("APROBADA", repository.actualizarEstado(
                "reserva-1",
                ActualizarEstadoReservaApiRequest("APROBADA")
            ).getOrThrow().estado)
            assertTrue(repository.eliminar("reserva-1").isSuccess)

            val conflict = repository.obtener("reserva-1").exceptionOrNull()
            assertTrue(conflict is HttpException)
            assertEquals(409, (conflict as HttpException).code())
            assertEquals("GET", server.takeRequest().method)
            assertEquals("GET", server.takeRequest().method)
            assertEquals("GET", server.takeRequest().method)
            assertEquals("POST", server.takeRequest().method)
            assertEquals("PUT", server.takeRequest().method)
            assertEquals("DELETE", server.takeRequest().method)
        }
    }

    @Test
    fun repositoryReturnsNetworkFailureAsResult() = runBlocking {
        val server = MockWebServer()
        val baseUrl = server.url("/").toString()
        server.shutdown()
        val api = requireNotNull(ReservationsApiFactory.createOrNull(baseUrl))

        val result = ReservationsApiRepository(api).health()

        assertTrue(result.exceptionOrNull() is IOException)
    }

    @Test
    fun legacyRepositoryWrapperDelegatesCreateListAndDeleteToRestApi() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(201).setBody(reservaJson()))
            server.enqueue(MockResponse().setBody("[]"))
            server.enqueue(MockResponse().setResponseCode(204))
            server.start()
            val api = requireNotNull(ReservationsApiFactory.createOrNull(server.url("/").toString()))
            val repository = ReservationRepository(api)

            assertEquals("reserva-1", repository.crear(CrearReservaApiRequest("1", "20/12/2026", "08:00 - 09:00")).id)
            assertTrue(repository.listar().isEmpty())
            repository.eliminar("reserva-1")
            assertEquals("POST", server.takeRequest().method)
            assertEquals("GET", server.takeRequest().method)
            assertEquals("DELETE", server.takeRequest().method)
        }
    }

    private fun reservaJson() =
        """{"id":"reserva-1","usuarioId":"alumno-1","usuarioNombre":"Alumno","usuarioCorreo":"alumno@example.com","recintoId":"1","recintoNombre":"Cancha","fecha":"20/12/2026","hora":"08:00 - 09:00","estado":"PENDIENTE"}"""
}