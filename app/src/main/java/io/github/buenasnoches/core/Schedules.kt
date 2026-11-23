package io.github.buenasnoches.core

import android.content.Context
import io.github.buenasnoches.data.Schedule
import io.github.buenasnoches.data.Store
import java.time.ZonedDateTime

object Schedules {

    /** Next time [s] should fire after [now], or null if it has no days. */
    fun nextTrigger(s: Schedule, now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime? {
        if (s.days.isEmpty()) return null
        for (i in 0..7) {
            val day = now.toLocalDate().plusDays(i.toLong())
            if (day.dayOfWeek.value !in s.days) continue
            val t = day.atTime(s.hour, s.minute).atZone(now.zone)
            if (t.isAfter(now)) return t
        }
        return null
    }

    fun arm(context: Context, s: Schedule) {
        Alarms.cancelSchedule(context, s.id)
        if (!s.enabled) return
        nextTrigger(s)?.let { Alarms.setSchedule(context, s.id, it.toInstant().toEpochMilli()) }
    }

    fun armAll(context: Context) = Store(context).schedules.forEach { arm(context, it) }

    fun save(context: Context, s: Schedule) {
        val store = Store(context)
        val list = store.schedules.filterNot { it.id == s.id } + s
        store.schedules = list.sortedWith(compareBy({ it.hour }, { it.minute }, { it.id }))
        arm(context, s)
    }

    fun delete(context: Context, id: Int) {
        val store = Store(context)
        store.schedules = store.schedules.filterNot { it.id == id }
        Alarms.cancelSchedule(context, id)
    }

    fun newId(context: Context): Int = (Store(context).schedules.maxOfOrNull { it.id } ?: 0) + 1

    /** The soonest enabled schedule, for the "next shutdown" line. */
    fun next(schedules: List<Schedule>, now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime? =
        schedules.filter { it.enabled }.mapNotNull { nextTrigger(it, now) }.minOrNull()
}
