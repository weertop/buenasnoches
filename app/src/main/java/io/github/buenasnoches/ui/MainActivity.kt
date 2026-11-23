package io.github.buenasnoches.ui

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.buenasnoches.core.Alarms
import io.github.buenasnoches.core.LockService
import io.github.buenasnoches.core.Schedules
import io.github.buenasnoches.core.TimerController
import io.github.buenasnoches.data.Schedule
import io.github.buenasnoches.data.Store
import io.github.buenasnoches.data.TimerState.Status
import kotlinx.coroutines.delay
import java.time.ZonedDateTime
import kotlin.math.ceil

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent { AppTheme { App() } }
    }
}

/** Reads a value from the store and keeps it fresh when receivers change it. */
@Composable
fun <T> rememberStore(read: (Store) -> T): State<T> {
    val context = LocalContext.current
    val store = remember { Store(context) }
    val state = remember { mutableStateOf(read(store)) }
    DisposableEffect(store) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> state.value = read(store) }
        store.prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { store.prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

/** Runs [block] every time the screen comes back (e.g. after returning from Settings). */
@Composable
fun OnResume(block: () -> Unit) {
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) block() }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
}

@Composable
fun App() {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Night)
            .safeDrawingPadding()
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
            val wide = maxWidth >= 720.dp
            Column(Modifier.fillMaxSize()) {
                Header(tab, wide) { tab = it }
                Spacer(Modifier.height(20.dp))
                when (tab) {
                    0 -> TimerScreen(wide)
                    else -> SchedulesScreen()
                }
            }
        }
    }
}

@Composable
private fun Header(tab: Int, wide: Boolean, onTab: (Int) -> Unit) {
    val title = @Composable {
        Text("Buenas noches", style = MaterialTheme.typography.headlineMedium, color = Moon)
    }
    val tabs = @Composable { Tabs(tab, onTab) }
    if (wide) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            title()
            Spacer(Modifier.weight(1f))
            tabs()
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { title(); tabs() }
    }
}

@Composable
private fun Tabs(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .background(Velvet, CircleShape)
            .padding(4.dp)
    ) {
        listOf("Temporizador", "Horarios").forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier
                    .background(if (on) Lamp else Velvet, CircleShape)
                    .selectable(on, role = Role.Tab) { onSelect(i) }
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                    color = if (on) Night else Mist,
                )
            }
        }
    }
}

// ───────────────────────── Timer ─────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimerScreen(wide: Boolean) {
    val context = LocalContext.current
    val store = remember { Store(context) }
    val timer by rememberStore { it.timer }
    val saved by rememberStore { it.savedMinutes }
    var dial by remember { mutableIntStateOf(store.dialMinutes) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(timer.status, timer.endAt) {
        now = System.currentTimeMillis()
        while (timer.status == Status.RUNNING) {
            delay(1000 - now % 1000)
            now = System.currentTimeMillis()
        }
    }
    // While idle, keep "it will turn off at …" correct as the clock moves.
    LaunchedEffect(timer.status) {
        while (timer.status == Status.IDLE) {
            delay(15_000)
            now = System.currentTimeMillis()
        }
    }

    val idle = timer.status == Status.IDLE
    val remaining = timer.remaining(now)
    val setDial = { m: Int -> dial = m; store.dialMinutes = m }

    val dialBlock = @Composable { mod: Modifier ->
        Column(mod, horizontalAlignment = Alignment.CenterHorizontally) {
            Dial(
                minutes = if (idle) dial.toFloat() else remaining / 60_000f,
                interactive = idle,
                onChange = setDial,
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            ) { DialCenter(timer.status, dial, remaining, now, timer.endAt) }
            Spacer(Modifier.height(24.dp))
            Controls(
                status = timer.status,
                onStart = { TimerController.start(context, dial * 60_000L) },
                onPause = { TimerController.pause(context) },
                onResume = { TimerController.resume(context) },
                onStop = { TimerController.stop(context) },
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            )
        }
    }
    val sideBlock = @Composable { mod: Modifier ->
        Column(mod, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            SetupCard()
            Presets(
                saved = saved,
                selected = dial,
                enabled = idle,
                onPick = setDial,
                onSave = { store.savedMinutes = saved + dial },
                onDelete = { m -> store.savedMinutes = saved - m },
            )
            TextButton(onClick = { TimerController.start(context, 10_000L) }, enabled = idle) {
                Text("Probar ahora: apagar en 10 segundos", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }

    if (wide) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
            dialBlock(Modifier.weight(1f).verticalScroll(rememberScrollState()))
            sideBlock(Modifier.weight(1f).verticalScroll(rememberScrollState()))
        }
    } else {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            dialBlock(Modifier.fillMaxWidth())
            Spacer(Modifier.height(32.dp))
            sideBlock(Modifier.fillMaxWidth())
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DialCenter(status: Status, dial: Int, remaining: Long, now: Long, endAt: Long) {
    val (big, unit) = when {
        status == Status.IDLE -> splitMinutes(dial)
        remaining < 60_000 -> ceil(remaining / 1000.0).toInt().toString() to "segundos"
        else -> splitMinutes(ceil(remaining / 60_000.0).toInt())
    }
    val caption = when (status) {
        Status.IDLE -> "Se apagará ${atClock(now + dial * 60_000L)}"
        Status.RUNNING -> "Se apagará ${atClock(endAt)}"
        Status.PAUSED -> "En pausa"
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(big, fontFamily = Atkinson, fontWeight = FontWeight.Bold, fontSize = 76.sp, lineHeight = 80.sp, color = Moon)
        Text(unit, style = MaterialTheme.typography.titleLarge, color = Mist)
        Spacer(Modifier.height(10.dp))
        Text(
            caption,
            style = MaterialTheme.typography.titleMedium,
            color = if (status == Status.PAUSED) Rose else Lamp,
            textAlign = TextAlign.Center,
        )
    }
}

/** 45 → ("45", "minutos"); 90 → ("1:30", "horas"); 60 → ("1", "hora"). */
private fun splitMinutes(min: Int): Pair<String, String> {
    val h = min / 60
    val m = min % 60
    return when {
        h == 0 -> "$m" to if (m == 1) "minuto" else "minutos"
        m == 0 -> "$h" to if (h == 1) "hora" else "horas"
        else -> "%d:%02d".format(h, m) to "horas"
    }
}

private val BigButtonHeight = 68.dp

@Composable
private fun Controls(
    status: Status,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier,
) {
    val label = MaterialTheme.typography.titleLarge
    if (status == Status.IDLE) {
        Button(onClick = onStart, modifier = modifier.height(BigButtonHeight)) {
            Text("Empezar", style = label, fontWeight = FontWeight.Bold)
        }
        return
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        FilledTonalButton(
            onClick = if (status == Status.RUNNING) onPause else onResume,
            modifier = Modifier.weight(1f).height(BigButtonHeight),
        ) { Text(if (status == Status.RUNNING) "Pausar" else "Seguir", style = label) }
        OutlinedButton(
            onClick = onStop,
            modifier = Modifier.weight(1f).height(BigButtonHeight),
            border = BorderStroke(2.dp, Rose),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose),
        ) { Text("Detener", style = label) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Presets(
    saved: List<Int>,
    selected: Int,
    enabled: Boolean,
    onPick: (Int) -> Unit,
    onSave: () -> Unit,
    onDelete: (Int) -> Unit,
) {
    val all = (Store.BUILT_IN_MINUTES + saved).distinct().sorted()
    Column(Modifier.alpha(if (enabled) 1f else 0.45f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Tiempos rápidos", style = MaterialTheme.typography.titleMedium, color = Mist)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            all.forEach { m ->
                PresetChip(
                    minutes = m,
                    selected = m == selected,
                    enabled = enabled,
                    onClick = { onPick(m) },
                    onDelete = if (m in saved && m !in Store.BUILT_IN_MINUTES) ({ onDelete(m) }) else null,
                )
            }
        }
        if (enabled && selected !in all) {
            TextButton(onClick = onSave) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text("Guardar ${formatMinutes(selected)}", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun PresetChip(minutes: Int, selected: Boolean, enabled: Boolean, onClick: () -> Unit, onDelete: (() -> Unit)?) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) Lamp.copy(alpha = 0.14f) else Velvet,
        border = if (selected) BorderStroke(2.dp, Lamp) else null,
        modifier = Modifier
            .heightIn(min = 64.dp)
            .selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
    ) {
        Row(
            Modifier.padding(start = 22.dp, end = if (onDelete != null) 4.dp else 22.dp).heightIn(min = 64.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                formatMinutes(minutes),
                style = MaterialTheme.typography.titleLarge,
                color = if (selected) Lamp else Moon,
            )
            if (onDelete != null) {
                IconButton(onClick = onDelete, enabled = enabled) {
                    Icon(Icons.Default.Close, contentDescription = "Borrar ${formatMinutes(minutes)}", tint = Mist)
                }
            }
        }
    }
}

// ───────────────────────── Setup ─────────────────────────

@Composable
private fun SetupCard() {
    val context = LocalContext.current
    fun notifOk() = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    var lockOk by remember { mutableStateOf(LockService.isEnabled(context)) }
    var notificationsOk by remember { mutableStateOf(notifOk()) }
    var exactOk by remember { mutableStateOf(Alarms.canScheduleExact(context)) }
    OnResume {
        lockOk = LockService.isEnabled(context)
        notificationsOk = notifOk()
        exactOk = Alarms.canScheduleExact(context)
    }
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsOk = it
    }
    if (lockOk && notificationsOk && exactOk) return

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Lamp.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, Lamp.copy(alpha = 0.5f)),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Falta un paso para que funcione", style = MaterialTheme.typography.titleLarge, color = Moon)
            if (!lockOk) SetupRow(
                "Permitir apagar la pantalla",
                "En Accesibilidad, entra en «Buenas noches» (a veces dentro de «Aplicaciones instaladas») y actívalo. Solo se usa para apagar la pantalla como el botón de encendido.",
                "Abrir Accesibilidad",
            ) { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            if (!notificationsOk) SetupRow(
                "Ver la cuenta atrás en las notificaciones",
                "Así puedes pausarla o detenerla sin abrir la app.",
                "Permitir",
            ) { if (Build.VERSION.SDK_INT >= 33) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS) }
            if (!exactOk) SetupRow(
                "Apagar a la hora exacta",
                "Sin este permiso Android puede retrasar el apagado unos minutos.",
                "Abrir ajustes",
            ) {
                if (Build.VERSION.SDK_INT >= 31) context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                )
            }
        }
    }
}

@Composable
private fun SetupRow(title: String, body: String, action: String, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Moon)
        Text(body, style = MaterialTheme.typography.bodyLarge, color = Mist)
        Button(onClick = onClick, modifier = Modifier.heightIn(min = 52.dp)) {
            Text(action, style = MaterialTheme.typography.titleMedium)
        }
    }
}

// ───────────────────────── Schedules ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SchedulesScreen() {
    val context = LocalContext.current
    val schedules by rememberStore { it.schedules }
    var editing by remember { mutableStateOf<Schedule?>(null) }
    var creating by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); now = ZonedDateTime.now() } }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val next = Schedules.next(schedules, now)
        Text(
            if (next != null) "Próximo apagado: ${describeWhen(next, now)}"
            else if (schedules.isEmpty()) "Programa a qué hora se apaga la tablet cada noche, aunque no pongas el temporizador. Por ejemplo, de lunes a viernes a la 1:30 y el fin de semana a las 4:00."
            else "Ningún horario activo.",
            style = MaterialTheme.typography.titleLarge,
            color = if (next != null) Lamp else Mist,
            modifier = Modifier.widthIn(max = 640.dp),
        )
        schedules.forEach { s ->
            ScheduleCard(
                s,
                onChange = { Schedules.save(context, it) },
                onEditTime = { editing = s },
                onDelete = { Schedules.delete(context, s.id) },
            )
        }
        Button(
            onClick = { creating = true },
            modifier = Modifier.heightIn(min = 60.dp),
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text("Nuevo horario", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            "Si el temporizador y un horario coinciden, apaga el primero que llegue. Si la pantalla ya está apagada, no se vuelve a encender.",
            style = MaterialTheme.typography.bodyLarge,
            color = Mist,
            modifier = Modifier.widthIn(max = 640.dp),
        )
        Spacer(Modifier.height(24.dp))
    }

    if (creating || editing != null) {
        val start = editing
        TimeDialog(
            hour = start?.hour ?: 1,
            minute = start?.minute ?: 30,
            onDismiss = { creating = false; editing = null },
            onConfirm = { h, m ->
                val s = start?.copy(hour = h, minute = m)
                    ?: Schedule(Schedules.newId(context), h, m, days = (1..7).toSet())
                Schedules.save(context, s)
                creating = false; editing = null
            },
        )
    }
}

private val DayLetters = listOf("L", "M", "X", "J", "V", "S", "D")

@Composable
private fun ScheduleCard(s: Schedule, onChange: (Schedule) -> Unit, onEditTime: () -> Unit, onDelete: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Velvet,
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier
                        .weight(1f)
                        .clickable(onClickLabel = "Cambiar la hora", onClick = onEditTime)
                        .alpha(if (s.enabled) 1f else 0.5f)
                ) {
                    Text(formatClock(s.hour, s.minute), style = MaterialTheme.typography.displayMedium, color = Moon)
                    Text("Toca para cambiar la hora", style = MaterialTheme.typography.bodyMedium, color = Mist)
                }
                Switch(
                    checked = s.enabled,
                    onCheckedChange = { onChange(s.copy(enabled = it)) },
                    colors = SwitchDefaults.colors(checkedTrackColor = Lamp, checkedThumbColor = Night),
                )
                IconButton(onClick = onDelete, modifier = Modifier.padding(start = 8.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Borrar horario", tint = Rose)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..7).forEach { d ->
                    DayToggle(DayLetters[d - 1], dayName(d), d in s.days) { on ->
                        onChange(s.copy(days = if (on) s.days + d else s.days - d))
                    }
                }
            }
            val hint = when {
                s.days.isEmpty() -> "Elige al menos un día."
                s.hour < 6 -> "De madrugada: el lunes ${atClock(s.hour, s.minute)} es la noche del domingo al lunes."
                else -> null
            }
            hint?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = Mist) }
        }
    }
}

@Composable
private fun DayToggle(letter: String, name: String, on: Boolean, size: Dp = 48.dp, onToggle: (Boolean) -> Unit) {
    Box(
        Modifier
            .size(size)
            .background(if (on) Lamp else Night, CircleShape)
            .toggleable(on, role = Role.Checkbox, onValueChange = onToggle)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            letter,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (on) Night else Mist,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(hour: Int, minute: Int, onDismiss: () -> Unit, onConfirm: (Int, Int) -> Unit) {
    val state = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Velvet,
        title = { Text("¿A qué hora se apaga?", color = Moon) },
        text = {
            TimePicker(
                state = state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = Night,
                    selectorColor = Lamp,
                    timeSelectorSelectedContainerColor = Lamp,
                    timeSelectorSelectedContentColor = Night,
                    timeSelectorUnselectedContainerColor = Night,
                    timeSelectorUnselectedContentColor = Moon,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                Text("Guardar", style = MaterialTheme.typography.titleMedium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", style = MaterialTheme.typography.titleMedium) }
        },
    )
}
