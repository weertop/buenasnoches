package io.github.buenasnoches.core

import android.content.Context
import io.github.buenasnoches.data.Store
import io.github.buenasnoches.data.TimerState
import io.github.buenasnoches.data.TimerState.Status

object TimerController {

    fun start(context: Context, durationMs: Long) {
        val end = System.currentTimeMillis() + durationMs
        val state = TimerState(Status.RUNNING, endAt = end, total = durationMs)
        Store(context).timer = state
        Alarms.setTimer(context, end)
        TimerNotification.show(context, state)
    }

    fun pause(context: Context) {
        val store = Store(context)
        val s = store.timer
        if (s.status != Status.RUNNING) return
        val state = s.copy(status = Status.PAUSED, pausedRemaining = s.remaining())
        store.timer = state
        Alarms.cancelTimer(context)
        TimerNotification.show(context, state)
    }

    fun resume(context: Context) {
        val store = Store(context)
        val s = store.timer
        if (s.status != Status.PAUSED) return
        val end = System.currentTimeMillis() + s.pausedRemaining
        val state = s.copy(status = Status.RUNNING, endAt = end)
        store.timer = state
        Alarms.setTimer(context, end)
        TimerNotification.show(context, state)
    }

    /** Stop and forget the timer (button, swipe on the notification, or it finished). */
    fun stop(context: Context) {
        Store(context).timer = TimerState()
        Alarms.cancelTimer(context)
        TimerNotification.cancel(context)
    }

    /** After a reboot alarms are gone: put the timer back, or drop it if it already ran out. */
    fun restore(context: Context) {
        val s = Store(context).timer
        when (s.status) {
            Status.RUNNING ->
                if (s.endAt > System.currentTimeMillis()) {
                    Alarms.setTimer(context, s.endAt)
                    TimerNotification.show(context, s)
                } else stop(context)
            Status.PAUSED -> TimerNotification.show(context, s)
            Status.IDLE -> Unit
        }
    }
}
