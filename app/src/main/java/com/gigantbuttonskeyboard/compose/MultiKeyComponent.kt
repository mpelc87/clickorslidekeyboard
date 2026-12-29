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

@Composable
fun MultiKeyComponent(
    multiKeyInfo: MultiKeyInfo,
    onKeyClick: (Int) -> Unit,
    onBackspace: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val threshold = 50f // Threshold for swipe in pixels. Adjust as needed.
    val coroutineScope = rememberCoroutineScope()
    val currentMultiKeyInfo by rememberUpdatedState(multiKeyInfo)
    val currentOnKeyClick by rememberUpdatedState(onKeyClick)
    val currentOnBackspace by rememberUpdatedState(onBackspace)

    val onUp: (Offset, Boolean) -> Unit = { offset, wasDrag ->
        val keys = currentMultiKeyInfo.keys
        val keyCode = when {
            !wasDrag || (abs(offset.x) < threshold && abs(offset.y) < threshold) -> keys[1][1].keyCode
            abs(offset.x) > abs(offset.y) -> if (offset.x > 0) keys[1][2].keyCode else keys[1][0].keyCode
            else -> if (offset.y > 0) keys[2][1].keyCode else keys[0][1].keyCode
        }
        if (keyCode != 0) {
            currentOnKeyClick(keyCode)
        }
    }

    // Key pointerInput on Unit so case/content changes triggered by backspace
    // repeat do not cancel the active hold gesture mid-press.
    Column(modifier = modifier
        .background(Color(0xFF222222))
        .pointerInput(Unit) {
            handleGestures(
                coroutineScope = coroutineScope,
                isBackspaceCenter = { currentMultiKeyInfo.keys[1][1].keyCode == SpecialKeyCodes.DELETE },
                onBackspaceRepeat = { count -> currentOnBackspace(count) },
                onUpCallback = onUp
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
    isBackspaceCenter: () -> Boolean,
    onBackspaceRepeat: (Int) -> Unit,
    onUpCallback: (offset: Offset, wasDrag: Boolean) -> Unit
) {
    val touchSlop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown()
        var wasDrag = false
        var hasRepeated = false
        var repeatJob: Job? = null

        if (isBackspaceCenter()) {
            repeatJob = coroutineScope.launch {
                delay(BackspaceRepeatConfig.INITIAL_DELAY_MS)
                var elapsedMs = 0L
                while (isActive) {
                    hasRepeated = true
                    onBackspaceRepeat(BackspaceRepeatConfig.deleteCount(elapsedMs))
                    elapsedMs += BackspaceRepeatConfig.REPEAT_INTERVAL_MS
                    delay(BackspaceRepeatConfig.REPEAT_INTERVAL_MS)
                }
            }
        }

        try {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || change.isConsumed) {
                    // Pointer disappeared or gesture was consumed/cancelled elsewhere.
                    break
                }
                val offset = change.position - down.position
                if (!change.pressed) {
                    if (!hasRepeated) {
                        onUpCallback(offset, wasDrag)
                    }
                    break
                }
                if (!wasDrag && offset.getDistance() > touchSlop) {
                    wasDrag = true
                    repeatJob?.cancel()
                    repeatJob = null
                }
                if (wasDrag) {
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
        onBackspace = {}
    )
}
