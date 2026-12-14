package com.sebatrejo.resem.data.network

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
                if (response.code == 401 && request.header("Authorization")?.startsWith("Bearer ") == true) {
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