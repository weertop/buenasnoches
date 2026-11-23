package io.github.buenasnoches.core

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object Alarms {
    private const val TIMER_REQUEST = 1
    private const val SCHEDULE_REQUEST_BASE = 10_000

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    }

    private fun broadcast(context: Context, request: Int, action: String, scheduleId: Int? = null) =
        PendingIntent.getBroadcast(
            context, request,
            Intent(context, ActionReceiver::class.java).setAction(action).apply {
                scheduleId?.let { putExtra(ActionReceiver.EXTRA_SCHEDULE_ID, it) }
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun setExact(context: Context, at: Long, pi: PendingIntent) {
        val am = context.getSystemService(AlarmManager::class.java)
        // Fires even when the tablet is idle (Doze), with no alarm icon in the status bar.
        if (canScheduleExact(context)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun setTimer(context: Context, at: Long) =
        setExact(context, at, broadcast(context, TIMER_REQUEST, ActionReceiver.ACTION_TIMER_DONE))

    fun cancelTimer(context: Context) = context.getSystemService(AlarmManager::class.java)
        .cancel(broadcast(context, TIMER_REQUEST, ActionReceiver.ACTION_TIMER_DONE))

    fun setSchedule(context: Context, id: Int, at: Long) = setExact(
        context, at,
        broadcast(context, SCHEDULE_REQUEST_BASE + id, ActionReceiver.ACTION_SCHEDULE_DUE, id),
    )

    fun cancelSchedule(context: Context, id: Int) = context.getSystemService(AlarmManager::class.java)
        .cancel(broadcast(context, SCHEDULE_REQUEST_BASE + id, ActionReceiver.ACTION_SCHEDULE_DUE, id))
}
