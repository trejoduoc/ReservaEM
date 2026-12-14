package com.sebatrejo.resem.data.network

import com.sebatrejo.resem.BuildConfig
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ApiClientFactory {
    fun createOrNull(baseUrl: String = BuildConfig.RESERVAS_API_BASE_URL): Retrofit? {
        val normalizedUrl = baseUrl.trim()
        if (!normalizedUrl.endsWith('/')) return null
        val httpUrl = normalizedUrl.toHttpUrlOrNull() ?: return null
        return Retrofit.Builder()
            .baseUrl(httpUrl)
            .client(ApiHttpClient.client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}