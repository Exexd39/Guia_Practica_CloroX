package com.example.cloroapp.data.network

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory


object RetrofitClient {
    // Los microservicios corren en la PC: el emulador los ve en 10.0.2.2
    const val BASE_URL_MEDICION = "http://127.0.0.1:8082/api/"
    const val BASE_URL_USUARIO = "http://127.0.0.1:8081/api/"

    // Cliente HTTP (ya no hay que esperar a que Render despierte)
    val cliente = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        // Cambia 127.0.0.1 por la IP de la PC cuando se usa un celular por Wi-Fi
        .addInterceptor(ServidorConfig.interceptor)
        .build()

    // medicion-service: granjas, puntos, mediciones, alertas y acciones
    val apiService: CloroApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_MEDICION)
            .client(cliente)
            // Convierte el JSON de la API a objetos Kotlin
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CloroApiService::class.java)
    }
}