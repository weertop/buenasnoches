package io.github.buenasnoches.ui

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.ceil

private val clock = DateTimeFormatter.ofPattern("H:mm")
private val dayNames = listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo")

/** "45 min", "1 h", "1 h 30 min". */
fun formatMinutes(min: Int): String {
    val h = min / 60
    val m = min % 60
    return when {
        h == 0 -> "$m min"
        m == 0 -> "$h h"
        else -> "$h h $m min"
    }
}

fun formatDuration(ms: Long): String = formatMinutes(ceil(ms / 60_000.0).toInt().coerceAtLeast(1))

fun formatClock(epochMs: Long): String =
    clock.format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()))

fun formatClock(hour: Int, minute: Int): String = "%d:%02d".format(hour, minute)

/** "a la 1:30" / "a las 23:45". */
fun atClock(hour: Int, minute: Int): String =
    (if (hour == 1) "a la " else "a las ") + formatClock(hour, minute)

fun atClock(epochMs: Long): String {
    val t = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    return atClock(t.hour, t.minute)
}

/** "hoy a las 23:00", "mañana a la 1:30", "el sábado a las 4:00". */
fun describeWhen(t: ZonedDateTime, now: ZonedDateTime = ZonedDateTime.now()): String {
    val days = java.time.temporal.ChronoUnit.DAYS.between(now.toLocalDate(), t.toLocalDate())
    val day = when (days) {
        0L -> "hoy"
        1L -> "mañana"
        else -> "el " + dayNames[t.dayOfWeek.value - 1]
    }
    return "$day ${atClock(t.hour, t.minute)}"
}

fun dayName(day: Int) = dayNames[day - 1]
