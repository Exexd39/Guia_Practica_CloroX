package com.example.cloroapp.data

import android.content.Context
import com.example.cloroapp.data.local.AppDatabase
import com.example.cloroapp.data.local.PendienteDao
import com.example.cloroapp.data.local.PuntoDao
import com.example.cloroapp.data.model.Alerta
import com.example.cloroapp.data.model.EstadoCloro
import com.example.cloroapp.data.model.Granja
import com.example.cloroapp.data.model.PendienteEntity
import com.example.cloroapp.data.model.PuntoEntity
import com.example.cloroapp.data.model.PuntoMedicion
import com.example.cloroapp.data.model.RegistroAccion
import com.example.cloroapp.data.model.SesionActual
import com.example.cloroapp.data.model.TipoDesviacion
import com.example.cloroapp.data.model.Usuario
import com.example.cloroapp.data.network.AccionRequest
import com.example.cloroapp.data.network.CierreRequest
import com.example.cloroapp.data.network.CloroApiService
import com.example.cloroapp.data.network.GranjaDto
import com.example.cloroapp.data.network.LoginRequest
import com.example.cloroapp.data.network.MedicionRequest
import com.example.cloroapp.data.network.PuntoDto
import com.example.cloroapp.data.network.RetrofitClient
import com.example.cloroapp.data.network.ServidorConfig
import com.example.cloroapp.data.network.aModelo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


data class EstadoRed (
    val cargando: Boolean = false,
    val error: String? = null,
    val ultimaActualizacion: String? = null
)
data class ResultadoEnvio(
    val estado: EstadoCloro?,
    val hayAlerta: Boolean,
    val pendiente: Boolean = false
)

/**
 * Toda la lógica de datos de la app: habla con medicion-service y usuario-service (Retrofit),
 * guarda una copia local (Room) y recuerda la sesión (Preferencias).
 *
 * Recibe sus dependencias por constructor para poder probarla con MockK:
 * - [crearApi]: la interfaz Retrofit (se crea recién cuando se usa).
 * - [reloj]: la hora actual (en las pruebas se fija para que el resultado sea predecible).
 * Los DAOs y las preferencias se entregan con [configurar], porque en la app real
 * dependen de un Context que recién existe al abrir la actividad.
 */
open class RepositorioCloro(
    crearApi: () -> CloroApiService,
    private val reloj: () -> Date = { Date() }
) {
    private val api: CloroApiService by lazy(crearApi)

    private var puntoDao: PuntoDao? = null
    private var pendienteDao: PendienteDao? = null
    private var prefs: Preferencias? = null

    private val _granjas = MutableStateFlow<List<Granja>>(emptyList())
    val granjas: StateFlow<List<Granja>> = _granjas

    private val _estado = MutableStateFlow(EstadoRed())
    val estado: StateFlow<EstadoRed> = _estado

    private val _alertas = MutableStateFlow<List<Alerta>>(emptyList())
    val alertas: StateFlow<List<Alerta>> = _alertas

    private val _pendientes = MutableStateFlow(0)
    val pendientes: StateFlow<Int> = _pendientes

    private val cacheHistorial = mutableMapOf<String, List<Double>>()

    val estaConfigurado: Boolean get() = prefs != null

    fun configurar(puntoDao: PuntoDao?, pendienteDao: PendienteDao?, prefs: Preferencias) {
        this.puntoDao = puntoDao
        this.pendienteDao = pendienteDao
        this.prefs = prefs
        _estado.value = EstadoRed(ultimaActualizacion = prefs.leer("ultima_sync"))
    }

    // ---------- Sesión ----------

    suspend fun login(correo: String, clave: String): Result<Usuario> {
        return try {
            val dto = api.login(LoginRequest(correo.trim(), clave))
            val usuario = dto.aModelo()
            guardarSesion(usuario)
            Result.success(usuario)
        } catch (e: HttpException) {
            // 401 = credenciales malas; cualquier otro código es un problema del servidor
            if (e.code() == 401) Result.failure(Exception("Correo o contraseña incorrectos"))
            else Result.failure(Exception("usuario-service respondió ${e.code()}: ${mensajeDe(e)}"))
        } catch (e: IOException) {
            val local = Usuarios.autenticar(correo, clave)
            if (local != null) {
                guardarSesion(local)
                Result.success(local)
            } else {
                Result.failure(Exception("Sin conexión con el servidor"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Respuesta inesperada del login: ${e.message}"))
        }
    }

    // Recordar quién inició sesión, para que el Worker sepa a quién avisar
    private fun guardarSesion(u: Usuario) {
        prefs?.guardar("rol", u.rol.name)
        prefs?.guardarConjunto("granjas", u.granjasAsignadas.toSet())
    }

    fun cerrarSesion() {
        prefs?.borrar("rol", "granjas")
    }

    // ---------- Mediciones ----------

    suspend fun registrarMedicion(idPunto: String, nivel: Double): Result<ResultadoEnvio> {
        return try {
            val resp = api.registrarMedicion(MedicionRequest(idPunto, nivel, null))
            cargarGranjas()
            val estado = EstadoCloro.entries
                .firstOrNull { it.name.equals(resp.datos.estado, ignoreCase = true) }
            Result.success(ResultadoEnvio(estado, resp.alerta != null))
        } catch (e: HttpException) {
            Result.failure(Exception(mensajeDe(e)))
        } catch (e: IOException) {
            // Sin conexión: se guarda en el celular con la hora real en que se midió
            val dao = pendienteDao
                ?: return Result.failure(Exception("No se pudo guardar la medición en el celular"))
            val ahora = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(reloj())
            dao.guardar(PendienteEntity(idPunto = idPunto, nivelCloro = nivel, fechaHora = ahora))
            actualizarContador()
            Result.success(ResultadoEnvio(null, false, pendiente = true))
        }
    }

    private suspend fun actualizarContador() {
        _pendientes.value = pendienteDao?.obtenerTodas()?.size ?: 0
    }

    suspend fun sincronizarPendientes() {
        val dao = pendienteDao ?: return
        for (p in dao.obtenerTodas()) {
            try {
                api.registrarMedicion(MedicionRequest(p.idPunto, p.nivelCloro, p.fechaHora))
                dao.borrar(p.id)
            } catch (e: HttpException) {
                dao.borrar(p.id)   // el servidor la rechazó: reintentar no sirve
            } catch (e: IOException) {
                break              // sigue sin conexión: se intenta otro día
            }
        }
        actualizarContador()
    }

    suspend fun cargarHistorial(idPunto: String, periodo: String): Result<List<Double>> {
        val clave = "$idPunto|$periodo"
        return try {
            val valores = api.obtenerMediciones(idPunto, periodo).map { it.nivelCloro }
            cacheHistorial[clave] = valores
            Result.success(valores)
        } catch (e: HttpException) {
            Result.failure(Exception("El servidor respondió con error (${e.code()})"))
        } catch (e: IOException) {
            val guardado = cacheHistorial[clave]
            if (guardado != null) Result.success(guardado)
            else Result.failure(Exception("Sin conexión: este historial aún no se ha descargado"))
        }
    }

    // ---------- Granjas ----------

    private fun registrarError(mensaje: String) {
        _estado.value = _estado.value.copy(cargando = false, error = mensaje)
    }

    private suspend fun leerLocal(): List<Granja> {
        val filas = puntoDao?.obtenerTodos() ?: return emptyList()
        return filas.groupBy { it.idGranja }.map { (id, puntos) ->
            Granja(
                id = id,
                nombre = puntos.first().nombreGranja,
                puntos = puntos.map {
                    PuntoDto(
                        it.id, it.codigo, it.nombre, it.tipo, it.ubicacion,
                        it.cloroLibre, it.fecha, it.hora
                    ).aModelo()
                }
            )
        }
    }

    private suspend fun guardarLocal(remotas: List<GranjaDto>) {
        val filas = remotas.flatMap { g ->
            g.puntos.map { p ->
                PuntoEntity(
                    p.id, g.id, g.nombre, p.codigo, p.nombre, p.tipo,
                    p.ubicacion, p.cloroLibre, p.fecha, p.hora
                )
            }
        }
        puntoDao?.guardar(filas)
    }

    suspend fun cargarGranjas(): Result<Unit> {
        _estado.value = _estado.value.copy(cargando = true, error = null)
        sincronizarPendientes()

        // Primero se muestra lo guardado; después se reemplaza con lo del servidor
        if (_granjas.value.isEmpty()) {
            _granjas.value = leerLocal()
        }
        return try {
            val remotas = api.obtenerResumenGranjas()
            _granjas.value = remotas.map { it.aModelo() }
            guardarLocal(remotas)

            val ahora = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault()).format(reloj())
            prefs?.guardar("ultima_sync", ahora)
            _estado.value = EstadoRed(ultimaActualizacion = ahora)
            Result.success(Unit)
        } catch (e: HttpException) {
            val msg = "El servidor respondió con error (${e.code()})"
            registrarError(msg)
            Result.failure(Exception(msg))
        } catch (e: IOException) {
            // El detalle técnico va al Logcat; al usuario le mostramos algo simple
            android.util.Log.w("Repositorio", "Sin conexión con ${RetrofitClient.BASE_URL_MEDICION}", e)
            val msg = "No pudimos conectar con el servidor"
            registrarError(msg)
            Result.failure(Exception(msg))
        } catch (e: Exception) {
            // Por ejemplo JSON con otra forma: mejor mostrarlo que cerrar la app
            val msg = "No se pudieron leer las granjas: ${e.message}"
            registrarError(msg)
            Result.failure(Exception(msg))
        }
    }

    fun buscarPunto(id: String, todas: List<Granja>): Pair<Granja, PuntoMedicion>? {
        for (granja in todas) {
            val punto = granja.puntos.find { it.id == id }
            if (punto != null)
                return granja to punto
        }
        return null
    }

    // ---------- Alertas y acciones ----------

    // Los errores del servidor vienen como {"detail": "mensaje"}
    private fun mensajeDe(e: HttpException): String {
        return try {
            val cuerpo = e.response()?.errorBody()?.string() ?: ""
            JSONObject(cuerpo).getString("detail")
        } catch (ex: Exception) {
            "El servidor respondió con error (${e.code()})"
        }
    }

    suspend fun cargarAlertas(): Result<Unit> {
        return try {
            val conAccion = api.obtenerAcciones(null)
                .mapNotNull { it.idAlerta }
                .toSet()
            _alertas.value = api.obtenerAlertas("ABIERTA")
                .map { it.aModelo(it.id in conAccion) }
            Result.success(Unit)
        } catch (e: HttpException) {
            Result.failure(Exception(mensajeDe(e)))
        } catch (e: IOException) {
            Result.failure(Exception("Sin conexión con el servidor"))
        }
    }

    suspend fun cargarAcciones(idPunto: String): Result<List<RegistroAccion>> {
        return try {
            val lista = api.obtenerAcciones(idPunto)
                .map {
                    RegistroAccion(
                        it.idPunto,
                        it.tipo,
                        it.observaciones,
                        "${it.fecha} ${it.hora}",
                        it.rol
                    )
                }
                .reversed()
            Result.success(lista)
        } catch (e: HttpException) {
            Result.failure(Exception(mensajeDe(e)))
        } catch (e: IOException) {
            Result.failure(Exception("Sin conexión con el servidor"))
        }
    }

    suspend fun registrarAccion(
        idPunto: String,
        tipo: String,
        observaciones: String
    ): Result<Unit> {
        val usuario = SesionActual.usuario
            ?: return Result.failure(Exception("No hay sesión iniciada"))
        return try {
            api.registrarAccion(AccionRequest(idPunto, usuario.id, tipo, observaciones))
            cargarAlertas()
            Result.success(Unit)
        } catch (e: HttpException) {
            Result.failure(Exception(mensajeDe(e)))
        } catch (e: IOException) {
            Result.failure(Exception("Sin conexión: la acción no se guardó"))
        }
    }

    suspend fun cerrarAlerta(idAlerta: String): Result<Unit> {
        val usuario = SesionActual.usuario
            ?: return Result.failure(Exception("No hay sesión iniciada"))
        return try {
            api.cerrarAlerta(idAlerta, CierreRequest(usuario.id))
            cargarAlertas()
            Result.success(Unit)
        } catch (e: HttpException) {
            Result.failure(Exception(mensajeDe(e)))
        } catch (e: IOException) {
            Result.failure(Exception("Sin conexión: no se pudo cerrar la alerta"))
        }
    }

    /**
     * Avisa de las alertas CRÍTICAS nuevas de las granjas del usuario en sesión.
     * [notificar] recibe (id, título, texto); en la app real muestra una notificación.
     */
    suspend fun revisarAlertasCriticas(notificar: (Int, String, String) -> Unit) {
        val prefs = prefs ?: return
        val rol = prefs.leer("rol") ?: return
        // Jefatura y administrador solo consultan: no reciben avisos de terreno
        if (rol == "JEFATURA" || rol == "ADMINISTRADOR") return
        val misGranjas = prefs.leerConjunto("granjas")
        if (cargarAlertas().isFailure) return

        val conocidas = _granjas.value.ifEmpty { leerLocal() }
        val yaAvisadas = prefs.leerConjunto("notificadas").toMutableSet()

        val nuevas = _alertas.value.filter {
            it.gravedad == EstadoCloro.CRITICO && it.idGranja in misGranjas && it.id !in yaAvisadas
        }

        for (a in nuevas) {
            val granja = conocidas.find { it.id == a.idGranja }
            val punto = granja?.puntos?.find { it.id == a.idPunto }
            val lugar = if (granja != null && punto != null) "${granja.nombre} · ${punto.nombre}" else a.idPunto
            val tipo = if (a.desviacion == TipoDesviacion.INSUFICIENTE) "cloro insuficiente" else "cloro excesivo"

            notificar(
                a.id.hashCode(),
                "Alerta crítica de cloro",
                "$lugar: ${"%.2f".format(a.nivelCloro)} mg/L ($tipo)"
            )
            yaAvisadas.add(a.id)
        }
        prefs.guardarConjunto("notificadas", yaAvisadas)
    }
}

/**
 * La instancia que usa la app. Las pantallas y ViewModels siguen llamando a
 * `Repositorio.login(...)`, `Repositorio.granjas`, etc. como antes.
 * Aquí queda solo lo que depende de Android (Context, Room y notificaciones).
 */
object Repositorio : RepositorioCloro(crearApi = { RetrofitClient.apiService }) {

    fun iniciar(context: Context) {
        if (estaConfigurado) return
        val db = AppDatabase.getDatabase(context)
        val prefs = PreferenciasAndroid(context.getSharedPreferences("cloro_prefs", Context.MODE_PRIVATE))
        configurar(db.puntoDao(), db.pendienteDao(), prefs)
        ServidorConfig.configurar(prefs)   // recuerda la IP del servidor elegida en el login
    }

    suspend fun revisarAlertasCriticas(context: Context) =
        revisarAlertasCriticas { id, titulo, texto ->
            Notificador.mostrar(context, id, titulo, texto)
        }
}
