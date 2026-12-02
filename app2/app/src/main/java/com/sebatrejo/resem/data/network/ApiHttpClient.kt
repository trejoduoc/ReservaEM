package com.sebatrejo.resem.data.network

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object ApiHttpClient {
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}