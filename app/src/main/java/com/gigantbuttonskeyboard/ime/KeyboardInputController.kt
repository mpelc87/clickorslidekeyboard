package com.gigantbuttonskeyboard.ime

import android.view.inputmethod.EditorInfo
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
    fun performEditorAction(actionId: Int)
    fun sendEnterKey()
    fun getCursorCapsMode(): Int
}

/**
 * Handles key actions and produces the next [KeyboardUiState].
 */
class KeyboardInputController(
    private val input: InputConnectionAdapter,
    private val clockMs: () -> Long = { System.nanoTime() / 1_000_000L }
) {
    private var lastShiftTapMs: Long? = null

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

    /**
     * Performs the editor action on single-line fields or sends an Enter key event
     * on multi-line / no-action fields, then synchronizes letter capitalization.
     */
    fun handleEnter(
        state: KeyboardUiState,
        imeOptions: Int,
        inputType: Int
    ): KeyboardUiState {
        val action = imeOptions and EditorInfo.IME_MASK_ACTION
        val isMultiLine = (inputType and EditorInfo.TYPE_MASK_CLASS) == EditorInfo.TYPE_CLASS_TEXT &&
            (inputType and EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        val noEnterAction = (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0

        if (!isMultiLine && !noEnterAction &&
            action != EditorInfo.IME_ACTION_NONE &&
            action != EditorInfo.IME_ACTION_UNSPECIFIED
        ) {
            input.performEditorAction(action)
        } else {
            input.sendEnterKey()
        }
        return syncLetterContent(state)
    }

    /**
     * Toggles single-shot shift on tap, enables Caps Lock on double-tap within
     * 800 ms, and disables Caps Lock on the next tap.
     */
    fun handleShift(state: KeyboardUiState): KeyboardUiState {
        if (state.content != KeyboardContent.LETTERS_LOWERCASE &&
            state.content != KeyboardContent.LETTERS_UPPERCASE
        ) {
            return state
        }

        if (state.isCapsLock) {
            lastShiftTapMs = null
            return state.copy(
                content = KeyboardContent.LETTERS_LOWERCASE,
                isCapsLock = false
            )
        }

        val now = clockMs()
        val lastTap = lastShiftTapMs
        return if (lastTap != null && now - lastTap <= SHIFT_DOUBLE_TAP_MS) {
            lastShiftTapMs = null
            state.copy(
                content = KeyboardContent.LETTERS_UPPERCASE,
                isCapsLock = true
            )
        } else {
            lastShiftTapMs = now
            val nextContent = if (state.content == KeyboardContent.LETTERS_LOWERCASE) {
                KeyboardContent.LETTERS_UPPERCASE
            } else {
                KeyboardContent.LETTERS_LOWERCASE
            }
            state.copy(content = nextContent)
        }
    }

    private fun syncLetterContent(state: KeyboardUiState): KeyboardUiState {
        lastShiftTapMs = null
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

    companion object {
        const val SHIFT_DOUBLE_TAP_MS = 800L
    }
}
