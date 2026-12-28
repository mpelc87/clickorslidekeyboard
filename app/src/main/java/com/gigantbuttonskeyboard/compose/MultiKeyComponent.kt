package com.gigantbuttonskeyboard.compose

import android.content.res.Configuration
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitDragOrCancellation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import com.gigantbuttonskeyboard.R

@Composable
fun MultiKeyComponent(
    multiKeyInfo: MultiKeyInfo,
    onKeyClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val threshold = 50f // Threshold for swipe in pixels. Adjust as needed.

    val onMove: (Float, Float) -> Unit = { _, _ -> }
    val onUp: (Float, Float, Boolean) -> Unit = { offsetX, offsetY, wasDrag ->
        val keyCode = if (!wasDrag || (kotlin.math.abs(offsetX) < threshold && kotlin.math.abs(offsetY) < threshold)) {
            multiKeyInfo.keys[1][1].keyCode // Center
        } else {
            if (kotlin.math.abs(offsetX) > kotlin.math.abs(offsetY)) {
                if (offsetX > 0) multiKeyInfo.keys[1][2].keyCode // Right
                else multiKeyInfo.keys[1][0].keyCode // Left
            } else {
                if (offsetY > 0) multiKeyInfo.keys[2][1].keyCode // Bottom
                else multiKeyInfo.keys[0][1].keyCode // Top
            }
        }
        if (keyCode != 0) {
            onKeyClick(keyCode)
        }
    }

    Column(modifier = modifier
        .background(Color(0xFF222222))
        .pointerInput(multiKeyInfo) { handleGestures(onMove, onUp) }) {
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
    onMoveCallback: (offsetX: Float, offsetY: Float) -> Unit,
    onUpCallback: (offsetX: Float, offsetY: Float, wasDrag: Boolean) -> Unit
) {
    awaitEachGesture {
        var startingX: Float
        var startingY: Float
        var wasDrag = false

        val down = awaitFirstDown().also {
            startingX = it.position.x
            startingY = it.position.y
        }
        var change = awaitTouchSlopOrCancellation(down.id) { change, _ ->
            change.consume()
        }
        while (change != null && change.pressed) {
            change = awaitDragOrCancellation(change.id)?.also {
                change = it
                it.consume()
                if (it.pressed) {
                    wasDrag = true
                    onMoveCallback(it.position.x - startingX, it.position.y - startingY)
                }
            }
        }
        val x = change?.position?.x ?: startingX
        val y = change?.position?.y ?: startingY
        onUpCallback(x - startingX, y - startingY, wasDrag)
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
        }
    )
}
