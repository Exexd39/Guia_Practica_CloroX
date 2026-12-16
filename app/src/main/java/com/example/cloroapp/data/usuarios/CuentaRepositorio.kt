package com.example.cloroapp.data.usuarios

import com.example.cloroapp.data.model.SesionActual
import com.example.cloroapp.data.model.Usuario
import com.example.cloroapp.data.network.ServidorConfig
import com.example.cloroapp.data.network.UsuarioDto
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// ---------- Lo que se manda a usuario-service ----------

// Quien se registra siempre queda como OPERARIO (lo decide el servidor)
data class RegistroRequest(
    val nombre: String,
    val correo: String,
    val clave: String,
    val pregunta: String,
    val respuesta: String
)

data class RecuperarRequest(
    val correo: String,
    val respuesta: String,
    val nuevaClave: String
)

// nuevaClave = null significa "no cambiar la contraseña"
data class PerfilRequest(
    val nombre: String,
    val correo: String,
    val claveActual: String,
    val nuevaClave: String?
)

data class PreguntaDto(val pregunta: String)

// ---------- Endpoints de la cuenta propia ----------

interface CuentaApi {
    @POST("usuarios/registro")
    suspend fun registrar(@Body datos: RegistroRequest): UsuarioDto

    @GET("usuarios/pregunta")
    suspend fun pregunta(@Query("correo") correo: String): PreguntaDto

    @POST("usuarios/recuperar")
    suspend fun recuperar(@Body datos: RecuperarRequest): Response<Unit>

    @PUT("usuarios/{id}/perfil")
    suspend fun actualizarPerfil(
        @Header("X-Usuario-Id") idSolicitante: String,
        @Path("id") id: String,
        @Body datos: PerfilRequest
    ): UsuarioDto
}

/**
 * Registro, recuperación de contraseña y modificación del perfil propio.
 * Habla con usuario-service (puerto 8081), igual que [UsuariosAdminRepositorio].
 */
object CuentaRepositorio {
    private val cliente = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(ServidorConfig.interceptor)
        .build()

    // En las pruebas se reemplaza por un mock
    internal var apiPrueba: CuentaApi? = null
    private val api: CuentaApi get() = apiPrueba ?: apiReal

    private val apiReal: CuentaApi by lazy {
        Retrofit.Builder()
            .baseUrl("http://127.0.0.1:8081/api/")
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CuentaApi::class.java)
    }

    suspend fun registrar(datos: RegistroRequest): Result<UsuarioDto> =
        llamar { api.registrar(datos) }

    suspend fun buscarPregunta(correo: String): Result<String> =
        llamar { api.pregunta(correo.trim()).pregunta }

    suspend fun recuperar(datos: RecuperarRequest): Result<Unit> =
        llamar {
            val respuesta = api.recuperar(datos)
            if (!respuesta.isSuccessful) throw HttpException(respuesta)
        }

    // Solo se puede modificar el perfil de quien inició sesión
    suspend fun actualizarPerfil(datos: PerfilRequest): Result<Usuario> {
        val actual = SesionActual.usuario
            ?: return Result.failure(Exception("No hay una sesión iniciada"))
        return llamar {
            val dto = api.actualizarPerfil(actual.id, actual.id, datos)
            // El rol y las granjas no cambian desde el perfil: se conservan los de la sesión
            val actualizado = actual.copy(nombre = dto.nombre, correo = dto.correo)
            SesionActual.usuario = actualizado
            actualizado
        }
    }

    // Igual que en UsuariosAdminRepositorio: el error se convierte en mensaje con mensajeUsuario()
    private suspend fun <T> llamar(bloque: suspend () -> T): Result<T> =
        try {
            Result.success(bloque())
        } catch (e: Exception) {
            Result.failure(Exception(e.mensajeUsuario()))
        }
}
