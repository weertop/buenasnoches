package io.github.buenasnoches.core

import android.content.BroadcastReceiver
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.PowerManager
import android.os.SystemClock
import android.view.KeyEvent
import kotlin.math.roundToInt

/**
 * What happens when time is up: fade the volume down, pause whatever is playing,
 * then lock the screen like the power button. If the screen is already off
 * (another timer got there first, or it was turned off by hand) it stays off.
 */
object SleepAction {
    /** Volume left after the fade, as a fraction of the maximum. */
    private const val TARGET_VOLUME = 0.2f
    private const val FADE_STEP_MS = 300L

    fun runAsync(receiver: BroadcastReceiver, context: Context) {
        val pending = receiver.goAsync()
        val app = context.applicationContext
        Thread {
            try { run(app) } finally { pending.finish() }
        }.start()
    }

    fun run(context: Context) {
        val power = context.getSystemService(PowerManager::class.java)
        val audio = context.getSystemService(AudioManager::class.java)
        val screenOn = power.isInteractive

        if (screenOn) fadeVolume(audio)
        pauseMedia(audio)
        if (screenOn) {
            SystemClock.sleep(500)
            LockService.lock()
        }
    }

    private fun fadeVolume(audio: AudioManager) {
        val stream = AudioManager.STREAM_MUSIC
        val target = (audio.getStreamMaxVolume(stream) * TARGET_VOLUME).roundToInt().coerceAtLeast(1)
        var v = audio.getStreamVolume(stream)
        while (v > target) {
            v--
            try {
                audio.setStreamVolume(stream, v, 0)
            } catch (_: SecurityException) {
                return // Do Not Disturb can block volume changes.
            }
            SystemClock.sleep(FADE_STEP_MS)
        }
    }

    private fun pauseMedia(audio: AudioManager) {
        // 1. The "pause" media key goes to whichever app is playing; video apps listen to it.
        val t = SystemClock.uptimeMillis()
        audio.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE, 0))
        audio.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE, 0))

        // 2. Backup: taking audio focus makes well-behaved players pause and stay paused.
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build()
            )
            .setOnAudioFocusChangeListener { }
            .build()
        audio.requestAudioFocus(request)
        SystemClock.sleep(800)
        audio.abandonAudioFocusRequest(request)
    }
}
