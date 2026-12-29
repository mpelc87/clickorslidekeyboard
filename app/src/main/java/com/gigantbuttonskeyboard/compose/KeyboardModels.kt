package com.gigantbuttonskeyboard.compose

import androidx.annotation.DrawableRes

data class KeyInfo(
    @DrawableRes val drawableId: Int,
    val keyCode: Int,
    val contentDescription: String? = null
)

data class MultiKeyInfo(
    val keys: List<List<KeyInfo>> // 3x3 grid
)

enum class KeyboardContent {
    LETTERS_LOWERCASE,
    LETTERS_UPPERCASE,
    LETTERS_ACCENTS_LOWERCASE,
    LETTERS_ACCENTS_UPPERCASE,
    SYMBOLS,
    MORE_SYMBOLS
}

enum class MultiKeyDirections {
    FIVE_WAY, // 5 options: center + up, down, left, right
    NINE_WAY  // 9 options: center + 4 cardinal + 4 diagonals
}

enum class KeyboardViewType {
    KEYBOARD,
    EMOJI
}

data class KeyboardUiState(
    val content: KeyboardContent = KeyboardContent.LETTERS_LOWERCASE,
    val directions: MultiKeyDirections = MultiKeyDirections.FIVE_WAY,
    val isCapsLock: Boolean = false,
    val viewType: KeyboardViewType = KeyboardViewType.KEYBOARD,
    val suggestionsOn: Boolean = false,
    val suggestions: List<String> = emptyList()
)

object SpecialKeyCodes {
    const val SHIFT = -1
    const val SYMBOLS = -2
    const val CANCEL = -3
    const val DELETE = -5
    const val ENTER = 10
    const val SPACE = 32
    const val MODE_CHANGE_TO_LETTERS = -22
    const val ACCENTS = -101
    const val CHANGE_LAYOUT = -102
    const val SETTINGS = -103
    const val EMOJI = -105
}

object BackspaceRepeatConfig {
    const val INITIAL_DELAY_MS = 400L
    const val REPEAT_INTERVAL_MS = 50L
    const val FAST_THRESHOLD_MS = 2_000L

    /**
     * Calculates how many code points to delete for a backspace repeat tick
     * given the elapsed time since repeat began.
     */
    fun deleteCount(repeatElapsedMs: Long): Int =
        if (repeatElapsedMs < FAST_THRESHOLD_MS) 1
        else (repeatElapsedMs / 1_000L).toInt()
}
