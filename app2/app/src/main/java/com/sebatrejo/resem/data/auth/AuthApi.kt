package com.sebatrejo.resem.data.auth

import com.sebatrejo.resem.data.User
import com.sebatrejo.resem.data.network.ApiClientFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT

data class LoginApiRequest(val correo: String, val password: String)

data class RegistroApiRequest(val nombre: String, val correo: String, val password: String)

data class ActualizarPerfilApiRequest(val nombre: String)

data class SolicitarRestablecimientoApiRequest(val correo: String)

data class RestablecerPasswordApiRequest(val token: String, val password: String)

data class MensajeApiResponse(val message: String)

data class UsuarioApiDto(val id: String, val nombre: String, val correo: String, val rol: String) {
    fun toUser() = User(uid = id, nombre = nombre, correo = correo, rol = rol)
}

data class AuthApiResponse(val token: String, val usuario: UsuarioApiDto) {
    fun toUser() = usuario.toUser()
}

interface AuthApi {
    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginApiRequest): AuthApiResponse

    @POST("api/v1/auth/register")
    suspend fun register(@Body request: RegistroApiRequest): AuthApiResponse

    @GET("api/v1/auth/me")
    suspend fun profile(): UsuarioApiDto

    @PUT("api/v1/auth/me")
    suspend fun updateProfile(@Body request: ActualizarPerfilApiRequest): UsuarioApiDto

    @POST("api/v1/auth/forgot-password")
    suspend fun requestPasswordReset(@Body request: SolicitarRestablecimientoApiRequest): MensajeApiResponse

    @POST("api/v1/auth/reset-password")
    suspend fun resetPassword(@Body request: RestablecerPasswordApiRequest)
}

object AuthApiFactory {
    fun createOrNull(): AuthApi? = ApiClientFactory.createOrNull()?.create(AuthApi::class.java)
}