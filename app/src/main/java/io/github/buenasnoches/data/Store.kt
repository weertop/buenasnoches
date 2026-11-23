package io.github.buenasnoches.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class TimerState(
    val status: Status = Status.IDLE,
    /** When RUNNING: wall-clock time the timer ends. */
    val endAt: Long = 0L,
    /** When PAUSED: what was left. */
    val pausedRemaining: Long = 0L,
    val total: Long = 0L,
) {
    enum class Status { IDLE, RUNNING, PAUSED }

    fun remaining(now: Long = System.currentTimeMillis()): Long = when (status) {
        Status.RUNNING -> (endAt - now).coerceAtLeast(0L)
        Status.PAUSED -> pausedRemaining
        Status.IDLE -> 0L
    }
}

/** A weekly bedtime: on [days] (1 = Monday … 7 = Sunday) at [hour]:[minute]. */
data class Schedule(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val days: Set<Int>,
    val enabled: Boolean = true,
)

class Store(context: Context) {
    val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    var timer: TimerState
        get() = TimerState(
            status = runCatching { TimerState.Status.valueOf(prefs.getString("t_status", null)!!) }
                .getOrDefault(TimerState.Status.IDLE),
            endAt = prefs.getLong("t_end", 0L),
            pausedRemaining = prefs.getLong("t_left", 0L),
            total = prefs.getLong("t_total", 0L),
        )
        set(v) {
            prefs.edit()
                .putString("t_status", v.status.name)
                .putLong("t_end", v.endAt)
                .putLong("t_left", v.pausedRemaining)
                .putLong("t_total", v.total)
                .apply()
        }

    var dialMinutes: Int
        get() = prefs.getInt("dial", 30)
        set(v) = prefs.edit().putInt("dial", v).apply()

    /** Times the user saved on top of the built-in ones, in minutes. */
    var savedMinutes: List<Int>
        get() = prefs.getString("saved", "")!!.split(',').mapNotNull { it.toIntOrNull() }
        set(v) = prefs.edit().putString("saved", v.distinct().sorted().joinToString(",")).apply()

    var schedules: List<Schedule>
        get() {
            val arr = runCatching { JSONArray(prefs.getString("schedules", "[]")) }.getOrNull()
                ?: return emptyList()
            return (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val d = o.getJSONArray("days")
                Schedule(
                    id = o.getInt("id"),
                    hour = o.getInt("h"),
                    minute = o.getInt("m"),
                    days = (0 until d.length()).map { d.getInt(it) }.toSet(),
                    enabled = o.optBoolean("on", true),
                )
            }
        }
        set(list) {
            val arr = JSONArray()
            list.forEach { s ->
                arr.put(JSONObject().apply {
                    put("id", s.id); put("h", s.hour); put("m", s.minute)
                    put("days", JSONArray(s.days.sorted())); put("on", s.enabled)
                })
            }
            prefs.edit().putString("schedules", arr.toString()).apply()
        }

    companion object {
        const val NAME = "buenasnoches"
        val BUILT_IN_MINUTES = listOf(10, 20, 30, 60, 90, 120)
    }
}
