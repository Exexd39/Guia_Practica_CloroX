# Levanta todo lo necesario para la demo de CloroApp:
#   1. usuario-service (8081) y medicion-service (8082), cada uno en su ventana
#   2. el emulador (si no hay uno abierto)
#   3. el tunel adb reverse para que la app llegue a la PC por 127.0.0.1
#
# Uso:  .\iniciar-demo.ps1        (o doble clic en iniciar-demo.bat)
# Para apagar: Ctrl + C en la ventana de cada servicio y cerrar el emulador.

# "Continue": adb escribe avisos normales por stderr y no deben cortar el script
$ErrorActionPreference = "Continue"
$raiz = $PSScriptRoot

function Escribir-Paso($texto) { Write-Host "`n==> $texto" -ForegroundColor Cyan }
function Escribir-Ok($texto)   { Write-Host "    OK  $texto" -ForegroundColor Green }
function Escribir-Aviso($texto){ Write-Host "    !!  $texto" -ForegroundColor Yellow }

function Probar-Url($url) {
    try {
        Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 2 | Out-Null
        return $true
    } catch {
        # Si responde con un codigo de error igual esta vivo
        return ($null -ne $_.Exception.Response)
    }
}

function Puerto-Abierto($puerto) {
    $cliente = New-Object System.Net.Sockets.TcpClient
    try {
        $intento = $cliente.BeginConnect("127.0.0.1", $puerto, $null, $null)
        return ($intento.AsyncWaitHandle.WaitOne(1000) -and $cliente.Connected)
    } catch { return $false } finally { $cliente.Close() }
}

# ---------- 0. Herramientas del SDK de Android ----------
Escribir-Paso "Buscando el SDK de Android"
$sdk = @($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT, "$env:LOCALAPPDATA\Android\Sdk") |
    Where-Object { $_ -and (Test-Path "$_\platform-tools\adb.exe") } | Select-Object -First 1
if (-not $sdk) {
    Write-Host "No encontre adb.exe. Instala Android Studio o define ANDROID_HOME." -ForegroundColor Red
    exit 1
}
$adb = "$sdk\platform-tools\adb.exe"
$emulador = "$sdk\emulator\emulator.exe"
Escribir-Ok "SDK en $sdk"

# ---------- 1. MySQL ----------
Escribir-Paso "Revisando MySQL (puerto 3306)"
if (Puerto-Abierto 3306) { Escribir-Ok "MySQL responde" }
else { Escribir-Aviso "MySQL no responde en 3306: los servicios van a fallar. Inicia MySQL y vuelve a correr el script." }

# ---------- 2. Microservicios ----------
$servicios = @(
    @{ Nombre = "usuario-service";  Puerto = 8081; Url = "http://localhost:8081/api/usuarios/u1" },
    @{ Nombre = "medicion-service"; Puerto = 8082; Url = "http://localhost:8082/api/granjas" }
)
foreach ($s in $servicios) {
    Escribir-Paso "$($s.Nombre) (puerto $($s.Puerto))"
    if (Probar-Url $s.Url) {
        Escribir-Ok "ya estaba corriendo"
    } elseif (Puerto-Abierto $s.Puerto) {
        Escribir-Aviso "el puerto $($s.Puerto) esta ocupado por otro programa. Cierralo y vuelve a correr el script."
    } else {
        $carpeta = Join-Path $raiz $s.Nombre
        Start-Process powershell -WorkingDirectory $carpeta -ArgumentList @(
            "-NoExit", "-Command",
            "`$Host.UI.RawUI.WindowTitle = '$($s.Nombre) :$($s.Puerto)'; .\mvnw.cmd spring-boot:run"
        )
        Escribir-Ok "iniciando en una ventana nueva"
    }
}

# ---------- 3. Emulador ----------
Escribir-Paso "Emulador"
& $adb start-server 2>$null | Out-Null
$hayDispositivo = (& $adb devices) -match "\tdevice$"
if (-not $hayDispositivo) {
    $avd = & $emulador -list-avds 2>$null | Where-Object { $_ -and $_ -notmatch "^INFO" } | Select-Object -First 1
    if ($avd) {
        Start-Process $emulador -ArgumentList "-avd", $avd
        Escribir-Ok "abriendo el emulador '$avd'"
    } else {
        Write-Host "No hay emuladores creados. Crea uno en Android Studio (Device Manager) y vuelve a correr el script." -ForegroundColor Red
        exit 1
    }
} else {
    Escribir-Ok "ya hay un emulador o celular conectado"
}
Write-Host "    Esperando a que Android termine de arrancar..." -NoNewline
& $adb wait-for-device
for ($i = 0; $i -lt 120; $i++) {
    if ((& $adb shell getprop sys.boot_completed 2>$null) -match "1") { break }
    Start-Sleep -Seconds 2; Write-Host "." -NoNewline
}
Write-Host ""
Escribir-Ok "Android listo"

# ---------- 4. Esperar a los servicios ----------
Escribir-Paso "Esperando a que los servicios respondan"
foreach ($s in $servicios) {
    $listo = $false
    for ($i = 0; $i -lt 90; $i++) {
        if (Probar-Url $s.Url) { $listo = $true; break }
        Start-Sleep -Seconds 2
    }
    if ($listo) { Escribir-Ok "$($s.Nombre) responde" }
    else { Escribir-Aviso "$($s.Nombre) no responde. Revisa su ventana para ver el error." }
}

# ---------- 5. Tunel adb reverse ----------
Escribir-Paso "Tunel adb reverse"
function Crear-Tunel {
    & $adb reverse tcp:8081 tcp:8081 | Out-Null
    & $adb reverse tcp:8082 tcp:8082 | Out-Null
    $lista = (& $adb reverse --list) -join "`n"
    return ($lista -match "tcp:8081" -and $lista -match "tcp:8082")
}
if (-not (Crear-Tunel)) {
    # Suele pasar cuando Android Studio tiene su propio adb abierto
    Escribir-Aviso "el tunel fallo; reiniciando adb..."
    & $adb kill-server | Out-Null
    & $adb start-server 2>$null | Out-Null
    & $adb wait-for-device
}
if (Crear-Tunel) { Escribir-Ok "8081 y 8082 conectados al emulador" }
else { Escribir-Aviso "no se pudo crear el tunel. Cierra Android Studio y vuelve a correr el script." }

Write-Host "`nTodo listo. Abre CloroApp en el emulador y entra con supervisor@cloro.cl / 1234" -ForegroundColor Green

# Para un celular por Wi-Fi: en el login, "Servidor · cambiar" y escribir una de estas IP
$ips = Get-NetIPAddress -AddressFamily IPv4 -ErrorAction SilentlyContinue |
    Where-Object { $_.IPAddress -notlike "127.*" -and $_.IPAddress -notlike "169.254.*" -and $_.PrefixOrigin -ne "WellKnown" } |
    Select-Object -ExpandProperty IPAddress
if ($ips) {
    Write-Host "Celular por Wi-Fi: en el login toca 'Servidor · cambiar' y escribe la IP de esta PC:" -ForegroundColor Cyan
    $ips | ForEach-Object { Write-Host "    $_" -ForegroundColor Cyan }
}
Write-Host "Para apagar: Ctrl + C en la ventana de cada servicio y cierra el emulador.`n"
