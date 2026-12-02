package com.sebatrejo.resem.data.reservations

import com.sebatrejo.resem.BuildConfig
import com.sebatrejo.resem.data.network.ApiHttpClient
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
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
    val usuarioId: String,
    val usuarioNombre: String,
    val usuarioCorreo: String,
    val recintoId: String,
    val recintoNombre: String,
    val fecha: String,
    val hora: String
)

data class ActualizarEstadoReservaApiRequest(val estado: String)

data class ApiHealthResponse(val status: String)

interface ReservationsApi {
    @GET("api/v1/health")
    suspend fun health(): ApiHealthResponse

    @GET("api/v1/reservas")
    suspend fun listar(@Query("usuarioId") usuarioId: String? = null): List<ReservaApiDto>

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
    fun createOrNull(baseUrl: String = BuildConfig.RESERVAS_API_BASE_URL): ReservationsApi? {
        val normalizedUrl = baseUrl.trim()
        if (!normalizedUrl.endsWith('/')) return null
        val httpUrl = normalizedUrl.toHttpUrlOrNull() ?: return null

        return Retrofit.Builder()
            .baseUrl(httpUrl)
            .client(ApiHttpClient.client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ReservationsApi::class.java)
    }
}

class ReservationsApiRepository(private val api: ReservationsApi) {
    suspend fun health(): Result<ApiHealthResponse> = safely { api.health() }

    suspend fun listar(usuarioId: String? = null): Result<List<ReservaApiDto>> =
        safely { api.listar(usuarioId) }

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