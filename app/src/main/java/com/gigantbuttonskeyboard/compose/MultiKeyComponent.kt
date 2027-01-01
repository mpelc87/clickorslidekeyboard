package com.gigantbuttonskeyboard.compose

import android.content.res.Configuration
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import com.gigantbuttonskeyboard.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

internal const val DEFAULT_SWIPE_THRESHOLD_PX = 50f

/**
 * Resolves the target key code from a 3x3 [multiKeyInfo] grid given a pointer offset
 * ([dx], [dy]) relative to the initial touch-down position.
 */
internal fun resolveMultiKeyCode(
    multiKeyInfo: MultiKeyInfo,
    dx: Float,
    dy: Float,
    threshold: Float = DEFAULT_SWIPE_THRESHOLD_PX
): Int {
    val keys = multiKeyInfo.keys
    return when {
        abs(dx) < threshold && abs(dy) < threshold -> keys[1][1].keyCode
        abs(dx) > abs(dy) -> if (dx > 0) keys[1][2].keyCode else keys[1][0].keyCode
        else -> if (dy > 0) keys[2][1].keyCode else keys[0][1].keyCode
    }
}

@Composable
fun MultiKeyComponent(
    multiKeyInfo: MultiKeyInfo,
    onKeyClick: (Int) -> Unit,
    onKeyRepeat: (keyCode: Int, count: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val currentMultiKeyInfo by rememberUpdatedState(multiKeyInfo)
    val currentOnKeyClick by rememberUpdatedState(onKeyClick)
    val currentOnKeyRepeat by rememberUpdatedState(onKeyRepeat)

    // Key pointerInput on Unit so case/content changes triggered by key repeat
    // do not cancel the active hold gesture mid-press.
    Column(modifier = modifier
        .background(Color(0xFF222222))
        .pointerInput(Unit) {
            handleGestures(
                coroutineScope = coroutineScope,
                resolveKeyCode = { offset ->
                    resolveMultiKeyCode(currentMultiKeyInfo, offset.x, offset.y)
                },
                onKeyClick = { keyCode -> currentOnKeyClick(keyCode) },
                onKeyRepeat = { keyCode, count -> currentOnKeyRepeat(keyCode, count) }
            )
        }) {
        multiKeyInfo.keys.forEach { row ->
            Row(modifier = Modifier.weight(1f)) {
                row.forEach { key ->
                    CharacterComponent(key.drawableId, modifier = Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

private suspend fun PointerInputScope.handleGestures(
    coroutineScope: CoroutineScope,
    resolveKeyCode: (offset: Offset) -> Int,
    onKeyClick: (Int) -> Unit,
    onKeyRepeat: (keyCode: Int, count: Int) -> Unit
) {
    val touchSlop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown()
        var repeatingKeyCode: Int? = null
        var hasRepeatedForCurrentKey = false
        var repeatJob: Job? = null

        fun updateRepeatTarget(targetKeyCode: Int) {
            if (targetKeyCode == repeatingKeyCode) return
            repeatJob?.cancel()
            repeatJob = null
            repeatingKeyCode = null
            hasRepeatedForCurrentKey = false

            if (KeyRepeatConfig.isRepeatable(targetKeyCode)) {
                repeatingKeyCode = targetKeyCode
                repeatJob = coroutineScope.launch {
                    delay(KeyRepeatConfig.INITIAL_DELAY_MS)
                    var elapsedMs = 0L
                    while (isActive) {
                        hasRepeatedForCurrentKey = true
                        onKeyRepeat(targetKeyCode, KeyRepeatConfig.repeatCount(targetKeyCode, elapsedMs))
                        elapsedMs += KeyRepeatConfig.REPEAT_INTERVAL_MS
                        delay(KeyRepeatConfig.REPEAT_INTERVAL_MS)
                    }
                }
            }
        }

        updateRepeatTarget(resolveKeyCode(Offset.Zero))

        try {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || change.isConsumed) {
                    // Pointer disappeared or gesture was consumed/cancelled elsewhere.
                    break
                }
                val offset = change.position - down.position
                val targetKeyCode = resolveKeyCode(offset)
                if (!change.pressed) {
                    if ((!hasRepeatedForCurrentKey || targetKeyCode != repeatingKeyCode) && targetKeyCode != 0) {
                        onKeyClick(targetKeyCode)
                    }
                    break
                }
                updateRepeatTarget(targetKeyCode)
                if (offset.getDistance() > touchSlop) {
                    change.consume()
                }
            }
        } finally {
            repeatJob?.cancel()
        }
    }
}

@Preview(
    backgroundColor = 0x000000, showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO or Configuration.UI_MODE_TYPE_NORMAL
)
@Composable
fun MultiKeyComponentPreview() {
    MultiKeyComponent(
        MultiKeyInfo(
            listOf(
                listOf(KeyInfo(R.drawable.empty, 0), KeyInfo(R.drawable.letter_b, 'b'.code), KeyInfo(R.drawable.empty, 0)),
                listOf(KeyInfo(R.drawable.letter_a, 'a'.code), KeyInfo(R.drawable.letter_c, 'c'.code), KeyInfo(R.drawable.letter_e, 'e'.code)),
                listOf(KeyInfo(R.drawable.empty, 0), KeyInfo(R.drawable.letter_d, 'd'.code), KeyInfo(R.drawable.empty, 0))
            )
        ),
        onKeyClick = { keyCode ->
            Log.i("preview", "key clicked: $keyCode")
        },
        onKeyRepeat = { _, _ -> }
    )
}
