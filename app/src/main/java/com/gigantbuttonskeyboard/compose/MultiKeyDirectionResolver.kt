package com.gigantbuttonskeyboard.compose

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
