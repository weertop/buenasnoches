package io.github.buenasnoches.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.buenasnoches.data.Store

class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_PAUSE -> TimerController.pause(context)
            ACTION_RESUME -> TimerController.resume(context)
            ACTION_STOP, ACTION_DISMISSED -> TimerController.stop(context)
            ACTION_TIMER_DONE -> {
                TimerController.stop(context)
                SleepAction.runAsync(this, context)
            }
            ACTION_SCHEDULE_DUE -> {
                val id = intent.getIntExtra(EXTRA_SCHEDULE_ID, -1)
                // Arm the next occurrence first.
                Store(context).schedules.firstOrNull { it.id == id }?.let { Schedules.arm(context, it) }
                SleepAction.runAsync(this, context)
            }
        }
    }

    companion object {
        const val ACTION_PAUSE = "io.github.buenasnoches.PAUSE"
        const val ACTION_RESUME = "io.github.buenasnoches.RESUME"
        const val ACTION_STOP = "io.github.buenasnoches.STOP"
        const val ACTION_DISMISSED = "io.github.buenasnoches.DISMISSED"
        const val ACTION_TIMER_DONE = "io.github.buenasnoches.TIMER_DONE"
        const val ACTION_SCHEDULE_DUE = "io.github.buenasnoches.SCHEDULE_DUE"
        const val EXTRA_SCHEDULE_ID = "schedule_id"
    }
}

/** Alarms are lost on reboot and need re-arming after a clock change. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        TimerController.restore(context)
        Schedules.armAll(context)
    }
}
