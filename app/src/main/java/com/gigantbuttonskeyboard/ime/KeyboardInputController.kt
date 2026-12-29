package com.gigantbuttonskeyboard.ime

import com.gigantbuttonskeyboard.compose.KeyboardContent
import com.gigantbuttonskeyboard.compose.KeyboardUiState

/**
 * Minimal abstraction over Android's InputConnection so key-handling logic
 * stays pure Kotlin and can be unit-tested on the JVM.
 */
interface InputConnectionAdapter {
    fun commitText(text: CharSequence)
    fun sendDeleteKey()
    fun deleteSurroundingTextInCodePoints(beforeLength: Int)
    fun getCursorCapsMode(): Int
}

/**
 * Handles key actions and produces the next [KeyboardUiState].
 */
class KeyboardInputController(
    private val input: InputConnectionAdapter
) {
    /**
     * Commits a printable character (including space and punctuation) and
     * synchronizes letter capitalization with Caps Lock and cursor caps mode.
     */
    fun handleCharacter(state: KeyboardUiState, primaryCode: Int): KeyboardUiState {
        if (primaryCode <= 0 || !Character.isValidCodePoint(primaryCode)) return state

        input.commitText(String(Character.toChars(primaryCode)))
        return syncLetterContent(state)
    }

    /**
     * Deletes one code unit via key event (supporting selections and editor quirks)
     * or multiple code points directly during fast backspace, then synchronizes
     * letter capitalization.
     */
    fun handleBackspace(state: KeyboardUiState, count: Int = 1): KeyboardUiState {
        if (count <= 0) return state

        if (count == 1) {
            input.sendDeleteKey()
        } else {
            input.deleteSurroundingTextInCodePoints(count)
        }
        return syncLetterContent(state)
    }

    private fun syncLetterContent(state: KeyboardUiState): KeyboardUiState {
        val nextContent = when (state.content) {
            KeyboardContent.LETTERS_LOWERCASE,
            KeyboardContent.LETTERS_UPPERCASE -> resolveLetterContent(state)
            else -> state.content
        }
        return state.copy(content = nextContent)
    }

    /**
     * Resolves whether the letter page should be uppercase or lowercase based
     * on Caps Lock and the target editor's cursor caps mode.
     */
    fun resolveLetterContent(
        state: KeyboardUiState,
        cursorCapsMode: Int = input.getCursorCapsMode()
    ): KeyboardContent {
        return if (state.isCapsLock || cursorCapsMode != 0) {
            KeyboardContent.LETTERS_UPPERCASE
        } else {
            KeyboardContent.LETTERS_LOWERCASE
        }
    }
}
