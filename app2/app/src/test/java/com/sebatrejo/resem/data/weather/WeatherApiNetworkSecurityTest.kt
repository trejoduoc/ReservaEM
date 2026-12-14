package com.sebatrejo.resem.data.weather

import android.content.SharedPreferences
import com.sebatrejo.resem.data.network.ApiHttpClient
import com.sebatrejo.resem.data.network.SessionStore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.first
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.lang.reflect.Proxy
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class WeatherApiNetworkSecurityTest {
    @Test
    fun weatherRequestDoesNotForwardSavedSessionToken() = runBlocking {
        val preferencesField = preferencesField()
        val previousPreferences = preferencesField.get(SessionStore)
        val preferences = Proxy.newProxyInstance(
            SharedPreferences::class.java.classLoader,
            arrayOf(SharedPreferences::class.java)
        ) { _, method, arguments ->
            if (method.name == "getString" && arguments?.get(0) == "access_token") "test-session-token" else null
        } as SharedPreferences

        preferencesField.set(SessionStore, preferences)
        try {
            MockWebServer().use { server ->
                server.enqueue(MockResponse().setResponseCode(200).setBody("""{"current":{"temperature_2m":12.3}}"""))
                WeatherApiFactory.create(server.url("/").toString()).getCurrentWeather(
                    latitude = -33.45,
                    longitude = -70.66,
                    current = "temperature_2m",
                    timezone = "auto",
                    windSpeedUnit = "kmh",
                    precipitationUnit = "mm"
                )

                assertNull(requireNotNull(server.takeRequest(5, TimeUnit.SECONDS)).getHeader("Authorization"))
            }
        } finally {
            preferencesField.set(SessionStore, previousPreferences)
        }
    }

    @Test
    fun unauthorizedApiResponseClearsSavedSessionTokenAndEmitsExpirationEvent() = runBlocking {
        val preferencesField = preferencesField()
        val previousPreferences = preferencesField.get(SessionStore)
        val token = AtomicReference<String?>("test-session-token")
        lateinit var editor: SharedPreferences.Editor
        editor = Proxy.newProxyInstance(
            SharedPreferences.Editor::class.java.classLoader,
            arrayOf(SharedPreferences.Editor::class.java)
        ) { _, method, _ ->
            when (method.name) {
                "clear" -> {
                    token.set(null)
                    editor
                }
                "commit" -> true
                else -> null
            }
        } as SharedPreferences.Editor
        val preferences = Proxy.newProxyInstance(
            SharedPreferences::class.java.classLoader,
            arrayOf(SharedPreferences::class.java)
        ) { _, method, _ ->
            when (method.name) {
                "getString" -> token.get()
                "edit" -> editor
                else -> null
            }
        } as SharedPreferences

        preferencesField.set(SessionStore, preferences)
        try {
            MockWebServer().use { server ->
                server.enqueue(MockResponse().setResponseCode(401))
                ApiHttpClient.client.newCall(Request.Builder().url(server.url("/")).build()).execute().use {
                    assertEquals(401, it.code)
                }

                assertNull(token.get())
                withTimeout(1_000) { SessionStore.sessionExpired.first() }
            }
        } finally {
            preferencesField.set(SessionStore, previousPreferences)
        }
    }

    private fun preferencesField() = Class.forName("com.sebatrejo.resem.data.network.SessionStore")
        .getDeclaredField("preferences")
        .apply { isAccessible = true }
}