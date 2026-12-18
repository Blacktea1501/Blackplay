package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Hold a grid item and drag across the others: [onItemHeld] is called with the key of the item under the finger
 * when the hold starts and for every item the finger then passes over. Near the top or bottom edge the grid scrolls.
 * A tap or an ordinary scroll is left alone; once the hold has started, the gesture is consumed so the
 * cards and the grid do not react to it as well.
 *
 * It looks at touches before the cards do, so it does not need the cards to have a long click of their own.
 */
@Composable
fun Modifier.dragSelect(state: LazyGridState, enabled: Boolean, onItemHeld: (key: Any) -> Unit): Modifier {
    if (!enabled) return this
    val haptics = LocalHapticFeedback.current
    val viewConfiguration = LocalViewConfiguration.current
    val currentOnItemHeld by rememberUpdatedState(onItemHeld)
    return pointerInput(state) {
        fun itemAt(position: Offset): Any? = state.layoutInfo.visibleItemsInfo.firstOrNull {
            position.x >= it.offset.x && position.x < it.offset.x + it.size.width &&
                position.y >= it.offset.y && position.y < it.offset.y + it.size.height
        }?.key

        val edge = EDGE_SCROLL_ZONE.toPx()
        var dragAt by mutableStateOf<Offset?>(null)
        coroutineScope {
            // While a finger is down after a hold, the grid keeps scrolling at an edge even when the finger rests there.
            launch {
                snapshotFlow { dragAt != null }.collectLatest { dragging ->
                    while (dragging) {
                        withFrameNanos { }
                        val at = dragAt ?: break
                        val step = when {
                            at.y < edge -> -(edge - at.y) / edge
                            at.y > size.height - edge -> (at.y - (size.height - edge)) / edge
                            else -> 0f
                        } * MAX_SCROLL_STEP
                        if (step != 0f) {
                            state.scrollBy(step)
                            itemAt(at)?.let(currentOnItemHeld)
                        }
                    }
                }
            }
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                // Not a hold when the finger lifts or moves too far before the time is up, or a second finger comes.
                val cancelled = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (event.changes.size > 1 || change == null || change.changedToUp() ||
                            (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                        ) return@withTimeoutOrNull true
                    }
                    @Suppress("UNREACHABLE_CODE")
                    false
                }
                if (cancelled != null) return@awaitEachGesture
                val first = itemAt(down.position) ?: return@awaitEachGesture
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                currentOnItemHeld(first)
                dragAt = down.position
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        event.changes.forEach { it.consume() }
                        if (change.changedToUp()) break
                        dragAt = change.position
                        itemAt(change.position)?.let(currentOnItemHeld)
                    }
                } finally {
                    dragAt = null
                }
            }
        }
    }
}

private val EDGE_SCROLL_ZONE = 72.dp
private const val MAX_SCROLL_STEP = 28f
