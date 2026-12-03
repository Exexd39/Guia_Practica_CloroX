package com.example.cloroapp.data.puntos

import com.example.cloroapp.data.model.SesionActual
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// Punto tal como lo devuelve medicion-service
data class PuntoDto(
    val id: String,
    val idGranja: String,
    val codigo: String,
    val nombre: String,
    val tipo: String,
    val ubicacion: String?
)

// Lo que enviamos al crear o editar un punto
data class PuntoRequest(
    val idGranja: String,
    val codigo: String,
    val nombre: String,
    val tipo: String,
    val ubicacion: String?
)

interface PuntosAdminApi {
    @GET("puntos")
    suspend fun listar(@Query("idGranja") idGranja: String): List<PuntoDto>

    @POST("puntos")
    suspend fun crear(
        @Header("X-Usuario-Id") idSolicitante: String,
        @Body datos: PuntoRequest
    ): PuntoDto

    @PUT("puntos/{id}")
    suspend fun actualizar(
        @Header("X-Usuario-Id") idSolicitante: String,
        @Path("id") id: String,
        @Body datos: PuntoRequest
    ): PuntoDto

    @DELETE("puntos/{id}")
    suspend fun eliminar(
        @Header("X-Usuario-Id") idSolicitante: String,
        @Path("id") id: String
    ): Response<Unit>
}

object PuntosAdminRepositorio {
    // medicion-service corre en la PC, puerto 8082 (llega por el tunel adb reverse)
    private val cliente = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        // En un celular por Wi-Fi cambia 127.0.0.1 por la IP de la PC
        .addInterceptor(com.example.cloroapp.data.network.ServidorConfig.interceptor)
        .build()
    // En las pruebas se reemplaza por un mock (ver apiPrueba)
    internal var apiPrueba: PuntosAdminApi? = null
    private val api: PuntosAdminApi get() = apiPrueba ?: apiReal

    private val apiReal: PuntosAdminApi by lazy {
        Retrofit.Builder()
            .baseUrl("http://127.0.0.1:8082/api/")
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PuntosAdminApi::class.java)
    }

    private fun solicitante(): String = SesionActual.usuario?.id.orEmpty()

    suspend fun listar(idGranja: String): Result<List<PuntoDto>> =
        llamar { api.listar(idGranja) }

    suspend fun crear(datos: PuntoRequest): Result<PuntoDto> =
        llamar { api.crear(solicitante(), datos) }

    suspend fun actualizar(id: String, datos: PuntoRequest): Result<PuntoDto> =
        llamar { api.actualizar(solicitante(), id, datos) }

    suspend fun eliminar(id: String): Result<Unit> =
        llamar {
            val respuesta = api.eliminar(solicitante(), id)
            if (!respuesta.isSuccessful) throw HttpException(respuesta)
        }

    private suspend fun <T> llamar(bloque: suspend () -> T): Result<T> =
        try {
            Result.success(bloque())
        } catch (e: Exception) {
            Result.failure(e)
        }
}
