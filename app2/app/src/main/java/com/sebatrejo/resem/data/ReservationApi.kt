package com.sebatrejo.resem.data

import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.gson.JsonParser
import com.sebatrejo.resem.BuildConfig
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.IOException
import java.util.concurrent.ExecutionException

interface ReservationApi {
    @GET("api/recintos")
    suspend fun getRecintos(): List<RecintoApiDto>

    @GET("api/recintos/{id}")
    suspend fun getRecinto(@Path("id") id: String): RecintoApiDto

    @GET("api/recintos/{id}/disponibilidad")
    suspend fun getDisponibilidad(
        @Path("id") id: String,
        @Query("desde") desde: String,
        @Query("hasta") hasta: String
    ): RecintoDisponibilidadApiDto

    @GET("api/reservas")
    suspend fun getReservas(): List<ReservaApiDto>

    @POST("api/reservas")
    suspend fun crearReserva(@Body request: ReservaRequestApiDto): ReservaApiDto

    @PATCH("api/reservas/{id}/estado")
    suspend fun cambiarEstado(
        @Path("id") id: String,
        @Body request: ReservaEstadoApiDto
    ): ReservaApiDto

    @DELETE("api/reservas/{id}")
    suspend fun eliminarReserva(@Path("id") id: String)
}

data class RecintoApiDto(
    val id: String = "",
    val nombre: String = "",
    val descripcion: String = "",
    val estado: String = ESTADO_DISPONIBLE,
    val cuposTotales: Int = 8
) {
    fun toModel() = Recinto(id, nombre, descripcion, estado, cuposTotales)
}

data class RecintoDisponibilidadApiDto(
    val recintoId: String = "",
    val estado: String = ESTADO_DISPONIBLE,
    val cuposTotales: Int = 8,
    val ocupaciones: List<OcupacionApiDto> = emptyList()
)

data class OcupacionApiDto(
    val fecha: String = "",
    val hora: String = ""
)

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
    val timestamp: String? = null,
    val cupos: Int = 1,
    val slotKeys: List<String> = emptyList()
) {
    fun toItem() = ReservaItem(
        id = id,
        recintoNombre = recintoNombre,
        fecha = fecha,
        hora = hora,
        estado = estado,
        usuarioNombre = usuarioNombre,
        usuarioCorreo = usuarioCorreo
    )
}

data class ReservaRequestApiDto(
    val recintoId: String,
    val fecha: String,
    val hora: String
)

data class ReservaEstadoApiDto(val estado: String)

class FirebaseBearerInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val firebaseUser = FirebaseAuth.getInstance().currentUser
            ?: throw IOException("Inicia sesión para consultar las reservas.")
        val token = try {
            Tasks.await(firebaseUser.getIdToken(false)).token
        } catch (exception: InterruptedException) {
            Thread.currentThread().interrupt()
            throw IOException("No se pudo obtener el token de Firebase.", exception)
        } catch (exception: ExecutionException) {
            throw IOException("No se pudo obtener el token de Firebase.", exception.cause ?: exception)
        }
        if (token.isNullOrBlank()) {
            throw IOException("Firebase no entregó un token de acceso válido.")
        }

        val authenticatedRequest = chain.request().newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
        return chain.proceed(authenticatedRequest)
    }
}

object ReservationApiFactory {
    fun create(): ReservationApi = Retrofit.Builder()
        .baseUrl(BuildConfig.RESERVAS_API_BASE_URL)
        .client(OkHttpClient.Builder().addInterceptor(FirebaseBearerInterceptor()).build())
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ReservationApi::class.java)
}

fun Throwable.toApiMessage(): String {
    if (this is HttpException) {
        val body = response()?.errorBody()?.string()
        if (!body.isNullOrBlank()) {
            try {
                val json = JsonParser.parseString(body).asJsonObject
                val message = json.get("message")?.asString
                if (!message.isNullOrBlank()) return message
            } catch (_: Exception) {
                // Use the HTTP status when the server does not return the standard API error shape.
            }
        }
        return "Error del servidor (${code()})."
    }
    return message ?: "No fue posible comunicarse con el servidor."
}