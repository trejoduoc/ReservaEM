package com.sebatrejo.resem.data.reservations

import com.sebatrejo.resem.data.Recinto
import com.sebatrejo.resem.data.network.ApiClientFactory
import retrofit2.HttpException
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.IOException

data class ReservaApiDto(
    val id: String = "",
    val usuarioId: String = "",
    val usuarioNombre: String = "",
    val usuarioCorreo: String = "",
    val recintoId: String = "",
    val recintoNombre: String = "",
    val fecha: String = "",
    val hora: String = "",
    val estado: String = "PENDIENTE",
    val timestamp: String? = null
)

data class CrearReservaApiRequest(
    val recintoId: String,
    val fecha: String,
    val hora: String
)

data class ActualizarEstadoReservaApiRequest(val estado: String)

data class ActualizarEstadoRecintoApiRequest(val estado: String)

data class AsignarEncargadoApiRequest(val usuarioId: String)

data class EncargadoApiDto(
    val id: String = "",
    val nombre: String = "",
    val correo: String = "",
    val rol: String = "ENCARGADO_RECINTO"
)

data class DisponibilidadDiaApiDto(
    val fecha: String = "",
    val estado: String = "SIN_HORARIOS",
    val capacidad: Int = 0,
    val cuposPorBloque: Map<String, Int> = emptyMap()
)

data class RecintoApiDto(
    val id: String = "",
    val nombre: String = "",
    val descripcion: String = "",
    val estado: String = "NO_DISPONIBLE",
    val cuposTotales: Int = 0,
    val encargadoId: String? = null
) {
    fun toRecinto() = Recinto(id, nombre, descripcion, estado, cuposTotales, encargadoId)
}

data class MensajeApiDto(
    val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val body: String = "",
    val timestamp: String? = null
)

data class ConversacionApiDto(
    val id: String = "",
    val usuarioId: String = "",
    val usuarioNombre: String = "",
    val recintoNombre: String = "",
    val fecha: String = "",
    val hora: String = "",
    val estado: String = "",
    val ultimoMensaje: String = "",
    val timestamp: String? = null
)

data class CrearMensajeApiRequest(val body: String)

data class ApiHealthResponse(val status: String)

interface ReservationsApi {
    @GET("api/v1/health")
    suspend fun health(): ApiHealthResponse

    @GET("api/v1/reservas")
    suspend fun listar(): List<ReservaApiDto>

    @GET("api/v1/recintos")
    suspend fun recintos(): List<RecintoApiDto>

    @GET("api/v1/recintos/{id}/disponibilidad")
    suspend fun disponibilidad(
        @Path("id") id: String,
        @Query("fecha") fechas: List<String>
    ): List<DisponibilidadDiaApiDto>

    @PUT("api/v1/recintos/{id}/estado")
    suspend fun actualizarEstadoRecinto(
        @Path("id") id: String,
        @Body request: ActualizarEstadoRecintoApiRequest
    ): RecintoApiDto

    @GET("api/v1/recintos/encargados")
    suspend fun encargados(): List<EncargadoApiDto>

    @PUT("api/v1/recintos/{id}/encargado")
    suspend fun asignarEncargado(
        @Path("id") id: String,
        @Body request: AsignarEncargadoApiRequest
    ): RecintoApiDto

    @GET("api/v1/mensajes/conversaciones")
    suspend fun conversaciones(): List<ConversacionApiDto>

    @GET("api/v1/reservas/{id}/mensajes")
    suspend fun mensajes(@Path("id") reservaId: String): List<MensajeApiDto>

    @POST("api/v1/reservas/{id}/mensajes")
    suspend fun enviarMensaje(@Path("id") reservaId: String, @Body request: CrearMensajeApiRequest): MensajeApiDto

    @GET("api/v1/reservas/{id}")
    suspend fun obtener(@Path("id") id: String): ReservaApiDto

    @POST("api/v1/reservas")
    suspend fun crear(@Body request: CrearReservaApiRequest): ReservaApiDto

    @PUT("api/v1/reservas/{id}/estado")
    suspend fun actualizarEstado(
        @Path("id") id: String,
        @Body request: ActualizarEstadoReservaApiRequest
    ): ReservaApiDto

    @DELETE("api/v1/reservas/{id}")
    suspend fun eliminar(@Path("id") id: String)
}

object ReservationsApiFactory {
    fun createOrNull(baseUrl: String? = null): ReservationsApi? {
        val client = if (baseUrl == null) ApiClientFactory.createOrNull() else ApiClientFactory.createOrNull(baseUrl)
        return client?.create(ReservationsApi::class.java)
    }
}

class ReservationsApiRepository(private val api: ReservationsApi) {
    suspend fun health(): Result<ApiHealthResponse> = safely { api.health() }

    suspend fun listar(): Result<List<ReservaApiDto>> = safely { api.listar() }

    suspend fun obtener(id: String): Result<ReservaApiDto> = safely { api.obtener(id) }

    suspend fun crear(request: CrearReservaApiRequest): Result<ReservaApiDto> =
        safely { api.crear(request) }

    suspend fun actualizarEstado(
        id: String,
        request: ActualizarEstadoReservaApiRequest
    ): Result<ReservaApiDto> = safely { api.actualizarEstado(id, request) }

    suspend fun eliminar(id: String): Result<Unit> = safely { api.eliminar(id) }

    private suspend fun <T> safely(request: suspend () -> T): Result<T> = try {
        Result.success(request())
    } catch (error: IOException) {
        Result.failure(error)
    } catch (error: HttpException) {
        Result.failure(error)
    }
}

fun ReservaApiDto.toItem() = com.sebatrejo.resem.data.ReservaItem(
    id = id,
    recintoNombre = recintoNombre,
    fecha = fecha,
    hora = hora,
    estado = estado,
    usuarioNombre = usuarioNombre,
    usuarioCorreo = usuarioCorreo
)