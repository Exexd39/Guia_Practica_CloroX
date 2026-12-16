# CloroApp

App Android para consultar y registrar el nivel de **cloro libre** en el agua de granjas avícolas, conectada a **dos microservicios Spring Boot** con base de datos MySQL, más el clima actual desde una **API externa** (Open-Meteo).

Proyecto académico del caso **"Medición de cloro en línea"** (DSY1105 · Desarrollo de Aplicaciones Móviles, Duoc UC) · **Evaluación Final Transversal (EFT)**. Todos los datos son **ficticios**.

## Integrantes

| Integrante | Responsabilidades principales |
|---|---|
| **Exequiel Romero** | `medicion-service` (granjas, puntos, mediciones, alertas y acciones), migración del `Repositorio` y Retrofit de la app a los microservicios, modo sin conexión (Room), logo e ícono, y en la app: rol Administrador, pantallas de registro, recuperación de contraseña y Mi perfil |
| **Nicolás Morales** | `usuario-service` (login, CRUD de usuarios, rol Administrador, registro, recuperación con pregunta secreta y modificación del perfil), pantalla de administración de usuarios, API externa de clima, pruebas de ViewModels y del servicio |

**Trello:** https://trello.com/b/IfboOTyr/cloroapp

## Novedades de la Evaluación Final

Respecto a la Evaluación Parcial 4 se agregó:

| Qué | Dónde |
|---|---|
| **Cuarto rol: Administrador**, que gestiona las cuentas de usuario (Jefatura pasa a administrar los puntos de medición) | `usuario-service` (`Rol`, `exigirAdministrador`) y app (`Modelos.kt`, `Permisos.kt`, pestañas en `AppNavigation.kt`) |
| **Registro de usuarios** con pregunta secreta (la cuenta nueva queda como Operario) | `POST /api/usuarios/registro` · `RegistroScreen` + `RegistroViewModel` |
| **Recuperación de contraseña** en dos pasos (correo → pregunta secreta → contraseña nueva) | `GET /api/usuarios/pregunta`, `POST /api/usuarios/recuperar` · `RecuperarScreen` + `RecuperarViewModel` |
| **Mi perfil**: cambiar nombre, correo y contraseña pidiendo la contraseña actual | `PUT /api/usuarios/{id}/perfil` · `PerfilScreen` + `PerfilViewModel` |
| Validaciones de cuenta separadas de la vista, con ícono y mensaje por campo | `ValidacionCuenta.kt`, `CampoValidado` |
| Animaciones en las pantallas nuevas (`Crossfade` al terminar, `AnimatedVisibility` en el paso 2 y en el mensaje de éxito) | `RegistroScreen`, `RecuperarScreen`, `PerfilScreen` |
| Lectura segura del rol: si el servidor manda uno desconocido la app no se cae | `Dtos.kt` (`UsuarioDto.aModelo`) |
| Logo e ícono propios de CloroApp | `res/drawable/logo_cloroapp.xml`, `ic_launcher_*` |
| Nuevas pruebas unitarias (192 en total, 94 % de cobertura de la lógica) y APK firmado actualizado | `app/src/test/`, `apk/CloroApp-release.apk` |

## Funcionalidades

- **Inicio de sesión** contra `usuario-service`, con cuatro perfiles (Operario, Supervisor, Jefatura y Administrador). Cada usuario ve solo sus granjas asignadas.
- **Registro de usuarios:** cualquiera puede crear su cuenta (queda como Operario) y elige una pregunta secreta.
- **Recuperación de contraseña** en dos pasos: se escribe el correo, se responde la pregunta secreta y se elige una contraseña nueva.
- **Mi perfil:** cada usuario cambia su nombre, correo y contraseña (pide la contraseña actual). El rol y las granjas solo los cambia el administrador.
- **Dashboard** de granjas con semáforo (normal / advertencia / crítico) y detalle de cada punto de medición.
- **Registro de mediciones** con validación. El servidor calcula el estado, la desviación y crea la alerta automáticamente si el valor sale de rango.
- **Alertas y acciones correctivas:** se registra una acción (con evidencia fotográfica opcional) y el supervisor cierra la alerta cuando se cumplen las reglas.
- **Historial** de 24 horas, 7 días y 30 días por punto.
- **Administración de usuarios** (solo Administrador): listar, crear, editar y eliminar, con validaciones.
- **Administración de puntos de medición** (solo Jefatura).
- **Clima actual** de cada granja (temperatura, humedad y viento) desde Open-Meteo. Si falla, la tarjeta lo indica sin afectar el resto de la app.
- **Modo sin conexión:** muestra los últimos datos guardados en Room y guarda las mediciones pendientes para enviarlas cuando vuelve la conexión.
- **Notificaciones locales** para alertas críticas de las granjas del usuario.

## Roles

| Rol | Qué puede hacer |
|---|---|
| **Operario** | Ve sus granjas, registra mediciones y acciones correctivas. |
| **Supervisor** | Además revisa alertas y **cierra alertas**. |
| **Jefatura** | Ve todas las granjas e históricos y **administra los puntos de medición**. No registra mediciones. |
| **Administrador** | **Administra usuarios** (crear, editar, eliminar y asignar rol y granjas). No registra mediciones. |

Además, **todos** los roles pueden registrarse, recuperar su contraseña y modificar su perfil.

## Arquitectura

```
App Android (Kotlin + Jetpack Compose)
  Pantallas ──► ViewModels (StateFlow) ──► Repositorio ──┬──► Retrofit ──► usuario-service  :8081 ──► MySQL cloro_usuario
                                                          ├──► Retrofit ──► medicion-service :8082 ──► MySQL cloro_medicion
                                                          ├──► Retrofit ──► Open-Meteo (API externa)
                                                          └──► Room (copia local + mediciones pendientes)

medicion-service ──(GET /api/usuarios/{id})──► usuario-service   (valida el rol de quien cierra alertas o administra puntos)
```

Convenciones de la API: rutas con prefijo `/api`, JSON en camelCase, enumeraciones en MAYÚSCULAS, fechas `yyyy-MM-dd HH:mm:ss` en hora de Chile, y errores siempre como `{"detail": "mensaje"}`.

## Tecnologías

- **Android:** Kotlin · Jetpack Compose (Material 3) · Navigation Compose · Retrofit + Gson · Room (KSP) · WorkManager · StateFlow · Min SDK 24.
- **Microservicios:** Java · Spring Boot 3.5 · Spring Data JPA · Bean Validation · MySQL.
- **Pruebas:** JUnit 4 + MockK + `kotlinx-coroutines-test` y cobertura con JaCoCo (app); JUnit + Spring Boot Test (usuario-service).

## Estructura del repositorio

```
.
├── app/                 # App Android
│   └── src/main/java/com/example/cloroapp/
│       ├── data/            # Repositorio, Retrofit (network), Room (local), modelos, usuarios y puntos
│       └── ui/              # screen (pantallas), viewmodel (estado y validaciones), components, navigation, theme
├── usuario-service/     # Microservicio de usuarios (puerto 8081)
├── medicion-service/    # Microservicio de mediciones (puerto 8082)
└── README.md
```

## Endpoints

### usuario-service (puerto 8081)

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/usuarios/login` | Inicio de sesión (`{"correo","clave"}`) → `200` usuario · `401` |
| POST | `/api/usuarios/registro` | Registro (`{"nombre","correo","clave","pregunta","respuesta"}`) → `201` (queda como Operario) · `409` correo repetido |
| GET | `/api/usuarios/pregunta?correo=` | Pregunta secreta de una cuenta → `200` · `404` |
| POST | `/api/usuarios/recuperar` | Cambia la clave con la respuesta secreta (`{"correo","respuesta","nuevaClave"}`) → `204` · `401` |
| PUT | `/api/usuarios/{id}/perfil` | Modifica el perfil propio (`{"nombre","correo","claveActual","nuevaClave"}`, header `X-Usuario-Id`) → `200` · `401` · `403` |
| GET | `/api/usuarios/{id}` | Obtiene un usuario → `200` · `404` |
| GET | `/api/usuarios` | Lista usuarios (header `X-Usuario-Id` de Administrador) |
| POST | `/api/usuarios` | Crea usuario → `201` · `409` correo repetido · `403` |
| PUT | `/api/usuarios/{id}` | Edita usuario (la clave es opcional) |
| DELETE | `/api/usuarios/{id}` | Elimina usuario → `204` |

### medicion-service (puerto 8082)

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/granjas` | Lista de granjas |
| GET | `/api/granjas/resumen` | Granjas con sus puntos y última medición |
| GET | `/api/puntos?idGranja=` | Puntos de medición |
| GET | `/api/puntos/{id}` | Detalle de un punto |
| POST / PUT / DELETE | `/api/puntos[/{id}]` | Administración de puntos (header `X-Usuario-Id` de Jefatura) |
| GET | `/api/puntos/{id}/mediciones?periodo=24h\|7d\|30d` | Historial de un punto |
| POST | `/api/mediciones` | Registra una medición (calcula estado y alerta) |
| GET | `/api/alertas?estado=&idGranja=&idPunto=` | Alertas, filtrables |
| GET | `/api/alertas/{id}` | Detalle de una alerta |
| POST | `/api/alertas/{id}/cerrar` | Cierra una alerta (solo Supervisor) |
| GET | `/api/acciones?idPunto=&idAlerta=` | Acciones correctivas |
| POST | `/api/acciones` | Registra una acción correctiva |

Códigos de error: `401` credenciales incorrectas, `403` sin permiso, `404` no existe, `409` conflicto con el estado actual, `422` datos inválidos.

### API externa: Open-Meteo

| Método | URL | Descripción |
|---|---|---|
| GET | `https://api.open-meteo.com/v1/forecast?latitude=&longitude=&current=temperature_2m,relative_humidity_2m,wind_speed_10m` | Clima actual en las coordenadas de cada granja. Gratuita y sin clave. |

## Reglas de negocio

**Rangos de cloro libre (ppm = mg/L)**, configurables en `medicion-service/src/main/resources/application.properties`:

| Estado | Condición |
|---|---|
| Normal | 3 a 5 |
| Advertencia | 2 a menos de 3, o más de 5 hasta 6 |
| Crítico | menos de 2, o más de 6 |

**Las mediciones no se editan ni se borran**: las correcciones se registran como mediciones nuevas.

**Cierre de alertas.** Una alerta se cierra solo si:
1. quien la cierra es **Supervisor** (si no, `403`),
2. está abierta,
3. existe al menos una **acción correctiva**, y
4. hay una **medición posterior dentro del rango normal** en ese punto.

Si falta algo, el servidor responde `409` con el motivo y la app lo muestra.

## Cómo ejecutarlo

### Requisitos

- Java 17 o superior y MySQL 8 corriendo en `localhost:3306`.
- Android Studio con un emulador (API 24 o superior).

### 1. Base de datos (solo la primera vez)

En MySQL, como administrador:

```sql
CREATE DATABASE cloro_usuario;
CREATE DATABASE cloro_medicion;
CREATE USER 'nico'@'localhost' IDENTIFIED BY 'nico123';
CREATE USER 'omega'@'localhost' IDENTIFIED BY 'omega123';
GRANT ALL PRIVILEGES ON cloro_usuario.* TO 'nico'@'localhost';
GRANT ALL PRIVILEGES ON cloro_medicion.* TO 'omega'@'localhost';
```

Las tablas y los datos de ejemplo se crean solos al iniciar cada servicio.

### Opción rápida: un solo comando

Con MySQL corriendo, desde la raíz del repositorio:

```powershell
.\iniciar-demo.ps1
```

(o doble clic en `iniciar-demo.bat`). El script levanta los dos microservicios en ventanas separadas, abre el emulador si no hay uno, espera a que todo responda y crea el túnel `adb reverse`. Después basta con instalar o abrir la app. Para apagar: `Ctrl + C` en la ventana de cada servicio.

Los pasos 2 y 3 explican lo mismo a mano.

### 2. Microservicios (cada uno en su propia terminal)

```powershell
cd usuario-service
.\mvnw.cmd spring-boot:run
```

```powershell
cd medicion-service
.\mvnw.cmd spring-boot:run
```

### 3. App en el emulador

La app se conecta a `127.0.0.1` y llega a la PC mediante un túnel de `adb`. Con el emulador encendido:

```powershell
adb reverse tcp:8081 tcp:8081
adb reverse tcp:8082 tcp:8082
.\gradlew.bat :app:installDebug
```

> El túnel `adb reverse` se pierde cada vez que se reinicia el emulador: hay que volver a ejecutarlo.

### 4. App en un celular (APK firmado)

1. Instalar `apk/CloroApp-release.apk` en el celular. Play Protect avisa que la app no viene de Play Store: tocar *Más detalles → Instalar de todas formas*.
2. Conectar el celular **a la misma red Wi-Fi que la PC** donde corren los microservicios.
3. En la PC, permitir los puertos 8081 y 8082 en el firewall de Windows (una sola vez, en PowerShell **como administrador**):
   ```powershell
   New-NetFirewallRule -DisplayName "CloroApp microservicios" -Direction Inbound -Protocol TCP -LocalPort 8081,8082 -Action Allow -Profile Private,Domain
   ```
4. Ver la IP de la PC: `iniciar-demo.ps1` la muestra al final (o `ipconfig`, línea *Dirección IPv4*).
5. En la app, en el login: **Servidor · cambiar** → escribir la IP de la PC → **Guardar**, y entrar.

La dirección queda guardada en el celular. Para volver al emulador: **Servidor · cambiar → Usar emulador (127.0.0.1)**.

Así funciona: Retrofit sigue armando las URLs con `127.0.0.1`, y un interceptor de OkHttp (`data/network/ServidorConfig.kt`) cambia esa dirección por la configurada antes de enviar cada petición. La API del clima no se toca.

## Usuarios de prueba

| Correo | Clave | Rol | Granjas |
|---|---|---|---|
| `operario@cloro.cl` | `1234` | Operario | Norte |
| `supervisor@cloro.cl` | `1234` | Supervisor | Norte, Sur |
| `jefatura@cloro.cl` | `1234` | Jefatura | Norte, Sur, Melipilla |
| `admin@cloro.cl` | `1234` | Administrador | Norte, Sur, Melipilla |

Respuesta secreta de los usuarios de prueba (para probar "¿Olvidaste tu contraseña?"): `firulais`.

## Datos de ejemplo

Al iniciar con la base vacía, `medicion-service` crea 3 granjas (Norte, Sur y Melipilla) con 4 puntos cada una, 30 días de historial (una medición cada 6 horas) y una medición actual por punto, que deja **5 alertas abiertas** (p3, p4, p8, p9 y p12).

Para volver al estado inicial: `TRUNCATE acciones, alertas, mediciones;` en `cloro_medicion` y reiniciar el servicio.

## Pruebas unitarias

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

**Qué se prueba** (en `app/src/test/`):

| Prueba | Qué cubre |
|---|---|
| `RepositorioCloroTest` | Login (correcto, 401, error del servidor, sin conexión con y sin usuario local), mediciones con y sin conexión (quedan pendientes con la hora real), sincronización de pendientes, historial con caché, carga de granjas desde el servidor o desde Room, alertas, acciones, cierre de alertas y notificaciones de alertas críticas. Usa **MockK** para simular la API y los DAOs. |
| `RangoCloroTest` | Bordes de la clasificación (2.0, 2.99, 3.0, 5.0, 5.01, 6.0, 6.01), desviación y estado de la granja |
| `ValidacionesTest` | Correo, clave, valor de cloro (0 a 20, con coma) y observaciones |
| `DtosTest` | Lectura del JSON camelCase de los microservicios y conversión a modelos (incluye valores desconocidos) |
| `UsuariosYPermisosTest` | Usuarios locales, granjas visibles por usuario y permisos de los 4 roles |
| `CuentaRepositorioTest` | Registro, pregunta secreta, recuperación y perfil contra la API simulada (incluye errores 401/409 y sin conexión) |
| `ValidacionCuentaTest` | Nombre, contraseña nueva (mínimo 4), confirmación, pregunta y respuesta |
| `*ViewModelTest` | Estados de los ViewModels antes y después de cada acción (incluye `RegistroViewModelTest`, `RecuperarViewModelTest` y `PerfilViewModelTest`) |

Para que `Repositorio` se pudiera probar, su lógica está en la clase `RepositorioCloro`, que **recibe sus dependencias** (API, DAOs, preferencias y reloj). El objeto `Repositorio` que usa la app es solo la instancia real, conectada a Retrofit, Room y SharedPreferences.

**Cobertura (JaCoCo):**

```powershell
.\gradlew.bat :app:jacocoTestReport
```

Resultado actual: **192 pruebas, 0 fallos y 94 % de cobertura** de instrucciones (ViewModels 99 %).

El reporte queda en `app/build/reports/jacoco/jacocoTestReport/html/index.html`. Mide la **lógica** de la app (ViewModels, Repositorio, modelos, validaciones y DTO) y deja afuera lo que depende del framework y no corre en una prueba JVM: pantallas Compose, Room, notificaciones, cámara y la configuración de Retrofit.

```powershell
cd usuario-service
.\mvnw.cmd test
```

`usuario-service` tiene 24 pruebas (servicio y controlador), que incluyen el administrador, el registro, la recuperación y el perfil.

## APK firmado

El APK de release se firma con una llave **creada solo para este trabajo** (claves de práctica). Por exigencia de la rúbrica, el `.jks` y `keystore.properties` se incluyen en el repositorio, lo que no se haría en un proyecto real.

| Archivo | Para qué sirve |
|---|---|
| `app/cloroapp-release.jks` | La llave (keystore) con la que se firma el APK |
| `keystore.properties` | Ruta, alias y contraseñas de la llave; `app/build.gradle` los lee en `signingConfigs.release` |

**Generar el APK firmado:**

```powershell
.\gradlew.bat :app:assembleRelease
```

El APK queda en `app/build/outputs/apk/release/app-release.apk`. **Una copia lista para instalar está en [`apk/CloroApp-release.apk`](apk/CloroApp-release.apk)**:

```powershell
adb install apk\CloroApp-release.apk
```

Para comprobar la firma:

```powershell
apksigner verify --verbose --print-certs app\build\outputs\apk\release\app-release.apk
```

**Llave y firma verificada** (el certificado lleva los nombres de los integrantes):

![Archivo .jks y verificación de la firma del APK](capturas/firma-verificada.png)

**APK firmado instalado y funcionando** con los microservicios:

<img src="capturas/app-release-funcionando.png" alt="CloroApp release funcionando" width="300">

## Limitaciones conocidas

- Sin tokens: los permisos de administración se validan con el header `X-Usuario-Id`, y las claves se guardan en texto plano. La mejora natural sería JWT y BCrypt.
- Sin conexión, el inicio de sesión usa los usuarios de prueba guardados en la app.
- El historial sin conexión solo está disponible para los períodos ya consultados en la sesión.
- La revisión automática de alertas críticas se ejecuta cada 15 minutos como mínimo, según lo permite Android.
- Las fotos de evidencia se guardan solo en el celular; no se envían al servidor.
