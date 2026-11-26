# Buenas noches

Temporizador para dormirse viendo series en la tablet. Cuando se acaba el tiempo:
baja el volumen poco a poco, pausa el vídeo y apaga la pantalla como el botón de
encendido (sin forzar el PIN).

- Rueda para elegir de 5 min a 3 h, tiempos rápidos y tiempos guardados.
- Cuenta atrás en la notificación con **Pausar** y **Detener**; deslizarla la cancela.
- Horarios semanales (p. ej. L–V a la 1:30, S–D a las 4:00). Gana el primero que
  llegue; si la pantalla ya está apagada, no se enciende.
- Android 9 o superior (Galaxy Tab S6 incluida). Sin internet, sin anuncios.

## Cómo funciona por dentro

| Qué | Cómo |
|---|---|
| Apagar pantalla | `AccessibilityService.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)`: igual que el botón de encendido. *No* se usa `DevicePolicyManager.lockNow()`, que obliga a poner el PIN. |
| Pausar vídeo | Tecla multimedia `MEDIA_PAUSE` + tomar el foco de audio. |
| Volumen | `AudioManager.setStreamVolume`, bajando hasta el 20 %. |
| Tiempo | `AlarmManager.setExactAndAllowWhileIdle`: no hay servicio en segundo plano gastando batería. |

## Primera configuración en la tablet

1. Abre la app y pulsa **Abrir Accesibilidad** → *Buenas noches* → activar.
   En Samsung está en *Ajustes → Accesibilidad → Aplicaciones instaladas*.
2. Acepta las notificaciones.
3. Pulsa **Probar ahora** para comprobar que la pantalla se apaga.

> Android 13+: si el interruptor de accesibilidad aparece gris («ajuste
> restringido»), ve a *Ajustes → Aplicaciones → Buenas noches → ⋮ → Permitir
> ajustes restringidos*. No pasa si se instala desde F-Droid.

> Samsung: si el temporizador no salta con la tablet en reposo, en
> *Ajustes → Batería → Límites de uso en segundo plano*, quita la app de
> «aplicaciones en suspensión».

## Compilar

Guía completa para trabajar en local: [DESARROLLO.md](DESARROLLO.md).

```powershell
.\gradlew.bat assembleDebug     # app\build\outputs\apk\debug\app-debug.apk
.\gradlew.bat assembleRelease   # necesita firma, ver abajo
```

Requiere el JDK de Android Studio (`JAVA_HOME = C:\Program Files\Android\Android Studio\jbr`).

### Firma

`assembleRelease` firma con la clave de `keystore.properties` + `release.jks`
si existen (ninguno de los dos se sube a git). Sin ellos, el APK sale sin firmar,
que es lo que espera F-Droid.

**Guarda una copia de `release.jks` y `keystore.properties` fuera de este
ordenador** (gestor de contraseñas, USB…). Si se pierden, no podrás publicar
actualizaciones: las tablets tendrían que desinstalar la app y reinstalarla.

## Distribuir

Opciones, de más fácil a más trabajosa:

1. **Obtainium** (recomendado para uso familiar): sube el código a GitHub,
   publica el APK firmado en *Releases* y en cada tablet añade la URL del
   repositorio en Obtainium. Se actualiza solo.
2. **IzzyOnDroid**: repositorio compatible con el cliente F-Droid que coge el
   APK de tus *Releases* de GitHub. Se pide abriendo una *issue* en su GitLab.
3. **F-Droid oficial**: compilan ellos desde el código. Hay que abrir una
   *merge request* en `fdroiddata` con un fichero de metadatos. Tarda semanas.

El proyecto ya está preparado para F-Droid: licencia MIT, sin dependencias
propietarias, sin el bloque de metadatos de dependencias de Google, y textos de
la ficha en `fastlane/metadata/android/`.

Identificador de la app: `io.github.weertop.buenasnoches` (no cambiarlo: las
tablets lo tratarían como otra app distinta).
