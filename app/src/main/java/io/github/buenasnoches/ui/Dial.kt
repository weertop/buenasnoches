package io.github.buenasnoches.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

const val DIAL_MAX = 180   // one full turn = 3 hours
const val DIAL_STEP = 5

/**
 * The bedtime dial. Drag the lamp-coloured knob around the ring to pick minutes.
 * While a timer runs, the arc shrinks back towards the top as time passes.
 */
@Composable
fun Dial(
    minutes: Float,
    interactive: Boolean,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(minutes)
    val emit by rememberUpdatedState(onChange)
    var dragging by remember { mutableStateOf(false) }
    val animated by animateFloatAsState(
        minutes,
        spring(stiffness = Spring.StiffnessMediumLow),
        label = "dial",
    )
    val shown = if (dragging) minutes else animated
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = Mist, fontSize = 15.sp, fontFamily = Atkinson)

    Box(
        modifier
            .aspectRatio(1f)
            .semantics {
                stateDescription = formatMinutes(minutes.roundToInt())
                progressBarRangeInfo = ProgressBarRangeInfo(minutes, 0f..DIAL_MAX.toFloat(), DIAL_MAX / DIAL_STEP)
                if (interactive) setProgress { v ->
                    emit(((v / DIAL_STEP).roundToInt() * DIAL_STEP).coerceIn(DIAL_STEP, DIAL_MAX)); true
                }
            }
            .pointerInput(interactive) {
                if (!interactive) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    dragging = true
                    fun update(p: Offset) {
                        val d = p - Offset(size.width / 2f, size.height / 2f)
                        var deg = Math.toDegrees(atan2(d.x.toDouble(), -d.y.toDouble()))
                        if (deg < 0) deg += 360.0
                        var m = ((deg / 360.0 * DIAL_MAX) / DIAL_STEP).roundToInt() * DIAL_STEP
                        val prev = current.roundToInt()
                        // Don't jump across the top: from 3 h to 5 min (or back) in one move.
                        if (prev > DIAL_MAX * 3 / 4 && m < DIAL_MAX / 4) m = DIAL_MAX
                        if (prev < DIAL_MAX / 4 && m > DIAL_MAX * 3 / 4) m = DIAL_STEP
                        if (m == 0 || m == DIAL_MAX) m = if (prev > DIAL_MAX / 2) DIAL_MAX else DIAL_STEP
                        m = m.coerceIn(DIAL_STEP, DIAL_MAX)
                        if (m != prev) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            emit(m)
                        }
                    }
                    update(down.position)
                    drag(down.id) { change ->
                        update(change.position)
                        change.consume()
                    }
                    dragging = false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.07f
            val knobR = stroke * 1.05f
            val radius = size.minDimension / 2f - knobR * 1.6f
            val c = center

            fun at(min: Float, r: Float): Offset {
                val a = Math.toRadians(min / DIAL_MAX * 360.0 - 90.0)
                return c + Offset((cos(a) * r).toFloat(), (sin(a) * r).toFloat())
            }

            drawCircle(Velvet2, radius, c, style = Stroke(stroke))

            // Quarter-hour dots inside the ring; hour labels just outside it.
            for (i in 0 until DIAL_MAX step 15) {
                val hour = i % 60 == 0
                drawCircle(
                    if (hour) Mist else Mist.copy(alpha = 0.35f),
                    if (hour) 3.dp.toPx() else 1.8.dp.toPx(),
                    at(i.toFloat(), radius - stroke * 1.3f),
                )
                if (hour && i > 0) {
                    val layout = measurer.measure("${i / 60} h", labelStyle)
                    val p = at(i.toFloat(), radius + stroke * 0.5f + knobR * 0.9f)
                    drawText(layout, topLeft = p - Offset(layout.size.width / 2f, layout.size.height / 2f))
                }
            }

            val sweep = shown / DIAL_MAX * 360f
            drawArc(
                Lamp, -90f, sweep, useCenter = false,
                topLeft = c - Offset(radius, radius), size = Size(radius * 2, radius * 2),
                style = Stroke(stroke, cap = StrokeCap.Round),
            )

            val knob = at(shown, radius)
            if (dragging) drawCircle(Lamp.copy(alpha = 0.25f), knobR * 1.6f, knob)
            drawCircle(Lamp, knobR, knob)
            drawCircle(Night.copy(alpha = 0.35f), knobR * 0.28f, knob)
        }
        content()
    }
}
