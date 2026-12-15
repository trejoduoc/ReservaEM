package com.sebatrejo.resem.data.auth

import android.content.SharedPreferences
import com.sebatrejo.resem.data.network.ApiHttpClient
import com.sebatrejo.resem.data.network.SessionStore
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.lang.reflect.Proxy

class AuthRepositoryTest {
    @Test
    fun profileRequestUsesSavedBearerToken() = runBlocking {
        val preferencesField = Class.forName("com.sebatrejo.resem.data.network.SessionStore")
            .getDeclaredField("preferences")
            .apply { isAccessible = true }
        val previousPreferences = preferencesField.get(SessionStore)
        val preferences = Proxy.newProxyInstance(
            SharedPreferences::class.java.classLoader,
            arrayOf(SharedPreferences::class.java)
        ) { _, method, arguments ->
            if (method.name == "getString" && arguments?.get(0) == "access_token") "test-profile-token" else null
        } as SharedPreferences
        preferencesField.set(SessionStore, preferences)

        try {
            MockWebServer().use { server ->
                server.start()
                server.enqueue(MockResponse().setBody(userResponse("Perfil", "ALUMNO")))
                val api = Retrofit.Builder()
                    .baseUrl(server.url("/"))
                    .client(ApiHttpClient.client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(AuthApi::class.java)

                assertEquals("Perfil", RemoteAuthRepository { api }.profile().nombre)

                val request = server.takeRequest()
                assertEquals("GET", request.method)
                assertEquals("Bearer test-profile-token", request.getHeader("Authorization"))
            }
        } finally {
            preferencesField.set(SessionStore, previousPreferences)
        }
    }

    @Test
    fun delegatesAuthenticationProfileAndPasswordRecoveryCalls() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody(authResponse("alumno")))
            server.enqueue(MockResponse().setResponseCode(201).setBody(authResponse("nuevo")))
            server.enqueue(MockResponse().setBody(userResponse("Perfil", "ALUMNO")))
            server.enqueue(MockResponse().setBody(userResponse("Perfil editado", "ALUMNO")))
            server.enqueue(MockResponse().setBody("""{"message":"Solicitud recibida"}"""))
            server.enqueue(MockResponse().setResponseCode(204))
            server.start()
            val repository = repository(server)

            assertEquals("alumno", repository.login(LoginApiRequest("alumno", "secret")).usuario.nombre)
            assertEquals("nuevo", repository.register(RegistroApiRequest("Nuevo", "nuevo@example.com", "secret123")).usuario.nombre)
            assertEquals("Perfil", repository.profile().nombre)
            assertEquals("Perfil editado", repository.updateProfile(ActualizarPerfilApiRequest("Perfil editado")).nombre)
            assertEquals("Solicitud recibida", repository.requestPasswordReset(
                SolicitarRestablecimientoApiRequest("alumno@example.com")
            ).message)
            repository.resetPassword(RestablecerPasswordApiRequest("one-time-token", "NewPassword123!"))

            assertEquals("POST", server.takeRequest().method)
            assertEquals("POST", server.takeRequest().method)
            assertEquals("GET", server.takeRequest().method)
            assertEquals("PUT", server.takeRequest().method)
            assertEquals("POST", server.takeRequest().method)
            assertEquals("POST", server.takeRequest().method)
        }
    }

    @Test
    fun missingApiConfigurationFailsClearly() = runBlocking {
        val repository = RemoteAuthRepository { null }

        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking { repository.login(LoginApiRequest("alumno", "secret")) }
        }

        assertEquals("No se pudo configurar la conexión con el servidor.", error.message)
    }

    private fun repository(server: MockWebServer): RemoteAuthRepository {
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AuthApi::class.java)
        return RemoteAuthRepository { api }
    }

    private fun authResponse(nombre: String) =
        """{"token":"test-token","usuario":{"id":"user-1","nombre":"$nombre","correo":"user@example.com","rol":"ALUMNO"}}"""

    private fun userResponse(nombre: String, rol: String) =
        """{"id":"user-1","nombre":"$nombre","correo":"user@example.com","rol":"$rol"}"""
}