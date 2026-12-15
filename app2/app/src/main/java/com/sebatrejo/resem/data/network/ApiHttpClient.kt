package com.sebatrejo.resem.data.network

import android.util.Log
import com.sebatrejo.resem.BuildConfig
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object ApiHttpClient {
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request().newBuilder().apply {
                    SessionStore.accessToken?.takeIf { it.isNotBlank() }?.let { token ->
                        header("Authorization", "Bearer $token")
                    }
                }.build()
                val response = chain.proceed(request)
                val isAuthenticatedRequest = request.header("Authorization")?.startsWith("Bearer ") == true
                if (response.code == 401 && isAuthenticatedRequest) {
                    if (BuildConfig.DEBUG && request.url.encodedPath.startsWith("/api/v1/")) {
                        val endpoint = request.url.encodedPath
                            .takeIf { it == "/api/v1/auth/me" }
                            ?: "another authenticated endpoint"
                        Log.w("ReSemAuth", "HTTP 401 from $endpoint; expiring local session.")
                    }
                    SessionStore.expireSession()
                }
                response
            }
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    val publicClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}