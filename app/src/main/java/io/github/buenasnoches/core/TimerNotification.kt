package io.github.buenasnoches.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.buenasnoches.R
import io.github.buenasnoches.data.TimerState
import io.github.buenasnoches.ui.MainActivity
import io.github.buenasnoches.ui.formatClock
import io.github.buenasnoches.ui.formatDuration

object TimerNotification {
    private const val CHANNEL = "timer"
    private const val ID = 1

    private fun ensureChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL, "Temporizador", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Cuenta atrás hasta que se apague la pantalla"
            setShowBadge(false)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun action(context: Context, request: Int, action: String) = PendingIntent.getBroadcast(
        context, 100 + request,
        Intent(context, ActionReceiver::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun show(context: Context, state: TimerState) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(context)

        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val b = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_moon)
            .setColor(0xFFF4B860.toInt())
            .setContentIntent(open)
            // Swiping the notification away cancels the timer.
            .setDeleteIntent(action(context, 0, ActionReceiver.ACTION_DISMISSED))
            .setOngoing(false)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        if (state.status == TimerState.Status.RUNNING) {
            b.setContentTitle("La pantalla se apagará a las ${formatClock(state.endAt)}")
                .setContentText("Desliza para cancelar")
                .setWhen(state.endAt)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .addAction(0, "Pausar", action(context, 1, ActionReceiver.ACTION_PAUSE))
                .addAction(0, "Detener", action(context, 2, ActionReceiver.ACTION_STOP))
        } else {
            b.setContentTitle("En pausa: quedan ${formatDuration(state.pausedRemaining)}")
                .setContentText("Desliza para cancelar")
                .setShowWhen(false)
                .addAction(0, "Seguir", action(context, 3, ActionReceiver.ACTION_RESUME))
                .addAction(0, "Detener", action(context, 2, ActionReceiver.ACTION_STOP))
        }
        NotificationManagerCompat.from(context).notify(ID, b.build())
    }

    fun cancel(context: Context) = NotificationManagerCompat.from(context).cancel(ID)
}
