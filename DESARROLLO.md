# Desarrollo local

Cómo poner en marcha **Buenas noches** en un ordenador con Windows para seguir
trabajando en ella.

## 1. Requisitos

- **Android Studio** (trae el JDK en `C:\Program Files\Android\Android Studio\jbr`).
- **Android SDK 34** (*SDK Manager → Android 14.0 / API 34*) y build-tools 34 o 35.
- **Git.**
- Opcional: un emulador (*Device Manager*) o una tablet con *Depuración USB*.

No hace falta instalar Gradle: el proyecto trae `gradlew.bat`, que descarga la
versión correcta (8.7) la primera vez.

## 2. Descargar el código

```powershell
git clone https://github.com/weertop/buenasnoches.git
```
```powershell
cd buenasnoches
```

Crea `local.properties` en la raíz con la ruta del SDK (Android Studio lo crea
solo al abrir el proyecto):

```properties
sdk.dir=C\:\\Users\\<usuario>\\AppData\\Local\\Android\\Sdk
```

## 3. Ejecutar

### Con Android Studio (lo más fácil)

1. *File → Open* y elige la carpeta `buenasnoches`.
2. Espera a que termine el *Gradle sync*.
3. Elige el emulador o la tablet arriba y pulsa ▶ (*Run 'app'*).

### Desde la terminal

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
```
```powershell
.\gradlew.bat installDebug
```

Instala la versión de depuración en el dispositivo conectado (`adb devices`
debe mostrarlo). El APK queda en `app\build\outputs\apk\debug\app-debug.apk`.

Para abrir un emulador sin Android Studio:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -list-avds
```
```powershell
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd <nombre>
```

## 4. Probar que funciona

1. Abre la app y activa el permiso de **Accesibilidad** desde el aviso.
   En el emulador se puede hacer por comando:
   ```powershell
   adb shell settings put secure enabled_accessibility_services io.github.weertop.buenasnoches/io.github.buenasnoches.core.LockService
   ```
2. Pulsa **Probar ahora: apagar en 10 segundos**. La pantalla debe apagarse.
3. Para simular la Tab S6 en el emulador:
   ```powershell
   adb shell wm size 2560x1600
   ```
   ```powershell
   adb shell wm density 320
   ```
   Para volver: `adb shell wm size reset` y `adb shell wm density reset`.

Al desinstalar la app, Android desactiva su permiso de accesibilidad; hay que
volver a activarlo.

## 5. Problema conocido: antivirus que intercepta HTTPS (Avast)

Si Gradle falla con `PKIX path building failed` o *could not resolve plugin
com.android.application*, el antivirus está interceptando HTTPS y el Java de
Android Studio no confía en su certificado. Opciones:

- Desactivar en Avast *Protección web → Analizar HTTPS* mientras compilas, o
- Crear un almacén de certificados solo para Gradle (sin tocar el sistema):

```powershell
$jbr = "C:\Program Files\Android\Android Studio\jbr"
$cert = Get-ChildItem Cert:\LocalMachine\Root, Cert:\CurrentUser\Root | Where-Object Subject -like "*Avast*" | Select-Object -First 1
[IO.File]::WriteAllBytes("$env:TEMP\avast.cer", $cert.Export("Cert"))
Copy-Item "$jbr\lib\security\cacerts" "$env:TEMP\truststore.jks" -Force
& "$jbr\bin\keytool.exe" -importcert -noprompt -alias avastroot -file "$env:TEMP\avast.cer" -keystore "$env:TEMP\truststore.jks" -storepass changeit
$env:JAVA_TOOL_OPTIONS = "-Djavax.net.ssl.trustStore=$env:TEMP\truststore.jks -Djavax.net.ssl.trustStorePassword=changeit"
```

Después, en la misma terminal, `.\gradlew.bat ...` funciona. Para `git push`,
este repositorio ya usa los certificados de Windows (`git config http.sslBackend schannel`);
en un clon nuevo hay que volver a ejecutar ese comando.

## 6. Dónde está cada cosa

| Archivo | Qué hace |
|---|---|
| `ui/MainActivity.kt` | Pantallas: temporizador, tiempos rápidos, horarios, aviso de permisos. |
| `ui/Dial.kt` | La rueda (dibujo y gesto de arrastre). |
| `ui/Theme.kt` | Colores y tipografía. |
| `ui/Format.kt` | Textos de horas y duraciones («a la 1:30», «1 h 30 min»). |
| `core/TimerController.kt` | Empezar, pausar, seguir y detener el temporizador. |
| `core/Schedules.kt` | Horarios semanales y cálculo del próximo apagado. |
| `core/Alarms.kt` | Alarmas exactas de Android. |
| `core/SleepAction.kt` | Lo que pasa al acabar: volumen, pausa, apagar pantalla. |
| `core/LockService.kt` | Servicio de accesibilidad que apaga la pantalla. |
| `core/TimerNotification.kt` | Notificación con la cuenta atrás. |
| `core/Receivers.kt` | Botones de la notificación, alarmas y reinicio del dispositivo. |
| `data/Store.kt` | Datos guardados (SharedPreferences). |
| `fastlane/metadata/` | Textos de la ficha para F-Droid / IzzyOnDroid. |

Todo el código está en `app/src/main/java/io/github/buenasnoches/`.

## 7. Publicar una versión nueva

1. En `app/build.gradle.kts`, sube `versionCode` (2, 3, …) y `versionName`.
2. Añade `fastlane/metadata/android/es-ES/changelogs/<versionCode>.txt` (y en-US).
3. Copia `release.jks` y `keystore.properties` a la raíz del proyecto
   (no están en GitHub; ver abajo).
4. Compila el APK firmado:
   ```powershell
   .\gradlew.bat assembleRelease
   ```
   Queda en `app\build\outputs\apk\release\app-release.apk`.
5. Sube los cambios:
   ```powershell
   git push
   ```
6. En GitHub: *Releases → Draft a new release*, etiqueta `vX.Y.Z`, adjunta el
   APK y publica. Obtainium avisará en las tablets.

### La clave de firma

`release.jks` y `keystore.properties` **no están en GitHub** a propósito: con
ellos cualquiera podría publicar una actualización falsa. Guárdalos en un
gestor de contraseñas o en un USB. Si se pierden, las tablets tendrán que
desinstalar la app e instalar la nueva desde cero.

Huella SHA-256 del certificado actual:
`9ba956ac624bb37bd06c021b084f926d2aafb507101ff4a2e2ccd3bc38f78604`.
