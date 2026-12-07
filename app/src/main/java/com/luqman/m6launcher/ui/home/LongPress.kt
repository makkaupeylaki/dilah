package com.luqman.m6launcher.ui.home

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Calls [onLongPress] when a finger is held still anywhere inside this area,
 * even on top of a widget with its own buttons. It only watches touches (doesn't steal taps),
 * but once a long-press fires it swallows the rest of that touch so nothing gets "clicked" by accident.
 */
fun Modifier.longPressAnywhere(enabled: Boolean, onLongPress: () -> Unit): Modifier =
    if (!enabled) this else this.pointerInput(onLongPress) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val endedEarly = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                    if (change.isConsumed) break
                }
                true
            }
            if (endedEarly == null) {
                onLongPress()
                // Swallow the rest of this touch.
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                    if (event.changes.none { it.pressed }) break
                }
            }
        }
    }
