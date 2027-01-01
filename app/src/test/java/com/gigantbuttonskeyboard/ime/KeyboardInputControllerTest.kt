package com.gigantbuttonskeyboard.ime

import android.view.inputmethod.EditorInfo
import com.gigantbuttonskeyboard.compose.KeyRepeatConfig
import com.gigantbuttonskeyboard.compose.KeyboardContent
import com.gigantbuttonskeyboard.compose.KeyboardUiState
import com.gigantbuttonskeyboard.compose.SpecialKeyCodes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardInputControllerTest {

    private class FakeInputConnectionAdapter(
        private val capsMode: Int = 0
    ) : InputConnectionAdapter {
        val committed = mutableListOf<String>()
        var deleteKeyCount = 0
        val deletedCodePoints = mutableListOf<Int>()
        val editorActions = mutableListOf<Int>()
        var enterKeyCount = 0

        override fun commitText(text: CharSequence) {
            committed.add(text.toString())
        }

        override fun sendDeleteKey() {
            deleteKeyCount++
        }

        override fun deleteSurroundingTextInCodePoints(beforeLength: Int) {
            deletedCodePoints.add(beforeLength)
        }

        override fun performEditorAction(actionId: Int) {
            editorActions.add(actionId)
        }

        override fun sendEnterKey() {
            enterKeyCount++
        }

        override fun getCursorCapsMode(): Int = capsMode
    }

    @Test
    fun handleCharacter_commitsAsciiAndSpace() {
        val adapter = FakeInputConnectionAdapter()
        val controller = KeyboardInputController(adapter)
        val state = KeyboardUiState(content = KeyboardContent.LETTERS_LOWERCASE)

        controller.handleCharacter(state, 'a'.code)
        controller.handleCharacter(state, SpecialKeyCodes.SPACE)

        assertEquals(listOf("a", " "), adapter.committed)
    }

    @Test
    fun handleCharacter_commitsSupplementaryUnicodeCodePoint() {
        val adapter = FakeInputConnectionAdapter()
        val controller = KeyboardInputController(adapter)
        val state = KeyboardUiState(content = KeyboardContent.LETTERS_LOWERCASE)
        val smileCodePoint = 0x1F600

        controller.handleCharacter(state, smileCodePoint)

        assertEquals(listOf(String(Character.toChars(smileCodePoint))), adapter.committed)
    }

    @Test
    fun handleCharacter_ignoresNonPositiveAndInvalidCodePoints() {
        val adapter = FakeInputConnectionAdapter()
        val controller = KeyboardInputController(adapter)
        val state = KeyboardUiState(content = KeyboardContent.LETTERS_UPPERCASE)

        assertEquals(state, controller.handleCharacter(state, 0))
        assertEquals(state, controller.handleCharacter(state, SpecialKeyCodes.SHIFT))
        assertEquals(state, controller.handleCharacter(state, Character.MAX_CODE_POINT + 1))
        assertTrue(adapter.committed.isEmpty())
    }

    @Test
    fun handleCharacter_transitionsUppercaseToLowercaseWithoutCapsLock() {
        val adapter = FakeInputConnectionAdapter(capsMode = 0)
        val controller = KeyboardInputController(adapter)
        val state = KeyboardUiState(
            content = KeyboardContent.LETTERS_UPPERCASE,
            isCapsLock = false
        )

        val next = controller.handleCharacter(state, 'A'.code)

        assertEquals(KeyboardContent.LETTERS_LOWERCASE, next.content)
    }

    @Test
    fun handleCharacter_staysUppercaseWhenCapsLockEnabled() {
        val adapter = FakeInputConnectionAdapter(capsMode = 0)
        val controller = KeyboardInputController(adapter)
        val state = KeyboardUiState(
            content = KeyboardContent.LETTERS_UPPERCASE,
            isCapsLock = true
        )

        val next = controller.handleCharacter(state, 'A'.code)

        assertEquals(KeyboardContent.LETTERS_UPPERCASE, next.content)
    }

    @Test
    fun handleCharacter_switchesToUppercaseWhenCursorCapsModeNonZero() {
        val adapter = FakeInputConnectionAdapter(capsMode = 1)
        val controller = KeyboardInputController(adapter)
        val state = KeyboardUiState(
            content = KeyboardContent.LETTERS_LOWERCASE,
            isCapsLock = false
        )

        val next = controller.handleCharacter(state, SpecialKeyCodes.SPACE)

        assertEquals(KeyboardContent.LETTERS_UPPERCASE, next.content)
    }

    @Test
    fun handleCharacter_leavesSymbolsPagesUnchanged() {
        val adapter = FakeInputConnectionAdapter(capsMode = 1)
        val controller = KeyboardInputController(adapter)

        val symbolsState = KeyboardUiState(content = KeyboardContent.SYMBOLS)
        val moreSymbolsState = KeyboardUiState(content = KeyboardContent.MORE_SYMBOLS)

        assertEquals(
            KeyboardContent.SYMBOLS,
            controller.handleCharacter(symbolsState, '1'.code).content
        )
        assertEquals(
            KeyboardContent.MORE_SYMBOLS,
            controller.handleCharacter(moreSymbolsState, '%'.code).content
        )
    }

    @Test
    fun resolveLetterContent_respectsCapsLockAndCursorCapsMode() {
        val adapter = FakeInputConnectionAdapter(capsMode = 0)
        val controller = KeyboardInputController(adapter)

        assertEquals(
            KeyboardContent.LETTERS_LOWERCASE,
            controller.resolveLetterContent(KeyboardUiState(isCapsLock = false), cursorCapsMode = 0)
        )
        assertEquals(
            KeyboardContent.LETTERS_UPPERCASE,
            controller.resolveLetterContent(KeyboardUiState(isCapsLock = false), cursorCapsMode = 1)
        )
        assertEquals(
            KeyboardContent.LETTERS_UPPERCASE,
            controller.resolveLetterContent(KeyboardUiState(isCapsLock = true), cursorCapsMode = 0)
        )
    }

    @Test
    fun handleBackspace_sendsDeleteKeyForSingleDelete() {
        val adapter = FakeInputConnectionAdapter(capsMode = 0)
        val controller = KeyboardInputController(adapter)
        val state = KeyboardUiState(content = KeyboardContent.LETTERS_LOWERCASE)

        val next = controller.handleBackspace(state)

        assertEquals(1, adapter.deleteKeyCount)
        assertTrue(adapter.deletedCodePoints.isEmpty())
        assertEquals(KeyboardContent.LETTERS_LOWERCASE, next.content)
    }

    @Test
    fun handleBackspace_deletesMultipleCodePointsForFastBackspace() {
        val adapter = FakeInputConnectionAdapter(capsMode = 0)
        val controller = KeyboardInputController(adapter)
        val state = KeyboardUiState(content = KeyboardContent.LETTERS_LOWERCASE)

        controller.handleBackspace(state, count = 3)

        assertEquals(0, adapter.deleteKeyCount)
        assertEquals(listOf(3), adapter.deletedCodePoints)
    }

    @Test
    fun handleBackspace_ignoresNonPositiveCount() {
        val adapter = FakeInputConnectionAdapter()
        val controller = KeyboardInputController(adapter)
        val state = KeyboardUiState(content = KeyboardContent.LETTERS_LOWERCASE)

        assertEquals(state, controller.handleBackspace(state, count = 0))
        assertEquals(state, controller.handleBackspace(state, count = -2))
        assertEquals(0, adapter.deleteKeyCount)
        assertTrue(adapter.deletedCodePoints.isEmpty())
    }

    @Test
    fun handleBackspace_syncsLetterContentWithCursorCapsMode() {
        val adapter = FakeInputConnectionAdapter(capsMode = 1)
        val controller = KeyboardInputController(adapter)
        val state = KeyboardUiState(
            content = KeyboardContent.LETTERS_LOWERCASE,
            isCapsLock = false
        )

        val next = controller.handleBackspace(state)

        assertEquals(KeyboardContent.LETTERS_UPPERCASE, next.content)
    }

    @Test
    fun handleBackspace_leavesSymbolsPagesUnchanged() {
        val adapter = FakeInputConnectionAdapter(capsMode = 1)
        val controller = KeyboardInputController(adapter)

        val symbolsState = KeyboardUiState(content = KeyboardContent.SYMBOLS)

        assertEquals(
            KeyboardContent.SYMBOLS,
            controller.handleBackspace(symbolsState).content
        )
    }

    @Test
    fun keyRepeatConfig_identifiesRepeatableKeysAndDeleteAcceleration() {
        assertTrue(KeyRepeatConfig.isRepeatable(SpecialKeyCodes.DELETE))
        assertTrue(KeyRepeatConfig.isRepeatable(SpecialKeyCodes.SPACE))
        assertFalse(KeyRepeatConfig.isRepeatable('a'.code))

        assertEquals(1, KeyRepeatConfig.repeatCount(SpecialKeyCodes.DELETE, 0L))
        assertEquals(1, KeyRepeatConfig.repeatCount(SpecialKeyCodes.DELETE, 1_999L))
        assertEquals(2, KeyRepeatConfig.repeatCount(SpecialKeyCodes.DELETE, 2_000L))
        assertEquals(3, KeyRepeatConfig.repeatCount(SpecialKeyCodes.DELETE, 3_500L))

        assertEquals(1, KeyRepeatConfig.repeatCount(SpecialKeyCodes.SPACE, 0L))
        assertEquals(1, KeyRepeatConfig.repeatCount(SpecialKeyCodes.SPACE, 3_500L))
    }

    @Test
    fun handleEnter_performsActionOnSingleLineField() {
        val adapter = FakeInputConnectionAdapter()
        val controller = KeyboardInputController(adapter)
        val state = KeyboardUiState(content = KeyboardContent.LETTERS_LOWERCASE)

        controller.handleEnter(
            state = state,
            imeOptions = EditorInfo.IME_ACTION_SEARCH,
            inputType = EditorInfo.TYPE_CLASS_TEXT
        )

        assertEquals(listOf(EditorInfo.IME_ACTION_SEARCH), adapter.editorActions)
        assertEquals(0, adapter.enterKeyCount)
    }

    @Test
    fun handleEnter_sendsEnterKeyOnMultiLineField() {
        val adapter = FakeInputConnectionAdapter()
        val controller = KeyboardInputController(adapter)
        val state = KeyboardUiState(content = KeyboardContent.LETTERS_LOWERCASE)

        controller.handleEnter(
            state = state,
            imeOptions = EditorInfo.IME_ACTION_SEND,
            inputType = EditorInfo.TYPE_CLASS_TEXT or EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE
        )

        assertTrue(adapter.editorActions.isEmpty())
        assertEquals(1, adapter.enterKeyCount)
    }

    @Test
    fun handleEnter_sendsEnterKeyWhenNoEnterActionFlagSet() {
        val adapter = FakeInputConnectionAdapter()
        val controller = KeyboardInputController(adapter)
        val state = KeyboardUiState(content = KeyboardContent.LETTERS_LOWERCASE)

        controller.handleEnter(
            state = state,
            imeOptions = EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_ENTER_ACTION,
            inputType = EditorInfo.TYPE_CLASS_TEXT
        )

        assertTrue(adapter.editorActions.isEmpty())
        assertEquals(1, adapter.enterKeyCount)
    }

    @Test
    fun handleEnter_sendsEnterKeyWhenActionNoneOrUnspecified() {
        val adapter = FakeInputConnectionAdapter()
        val controller = KeyboardInputController(adapter)
        val state = KeyboardUiState(content = KeyboardContent.LETTERS_LOWERCASE)

        controller.handleEnter(state, EditorInfo.IME_ACTION_NONE, EditorInfo.TYPE_CLASS_TEXT)
        controller.handleEnter(state, EditorInfo.IME_ACTION_UNSPECIFIED, EditorInfo.TYPE_CLASS_TEXT)

        assertTrue(adapter.editorActions.isEmpty())
        assertEquals(2, adapter.enterKeyCount)
    }

    @Test
    fun handleEnter_syncsLetterContentWithCursorCapsMode() {
        val adapter = FakeInputConnectionAdapter(capsMode = 1)
        val controller = KeyboardInputController(adapter)
        val state = KeyboardUiState(
            content = KeyboardContent.LETTERS_LOWERCASE,
            isCapsLock = false
        )

        val next = controller.handleEnter(
            state = state,
            imeOptions = EditorInfo.IME_ACTION_UNSPECIFIED,
            inputType = EditorInfo.TYPE_CLASS_TEXT or EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE
        )

        assertEquals(KeyboardContent.LETTERS_UPPERCASE, next.content)
    }

    @Test
    fun handleShift_togglesLowercaseAndUppercaseOnSingleTap() {
        var now = 0L
        val controller = KeyboardInputController(FakeInputConnectionAdapter(), clockMs = { now })

        val upper = controller.handleShift(KeyboardUiState(content = KeyboardContent.LETTERS_LOWERCASE))
        assertEquals(KeyboardContent.LETTERS_UPPERCASE, upper.content)
        assertFalse(upper.isCapsLock)

        now = KeyboardInputController.SHIFT_DOUBLE_TAP_MS + 1L
        val lower = controller.handleShift(upper)
        assertEquals(KeyboardContent.LETTERS_LOWERCASE, lower.content)
        assertFalse(lower.isCapsLock)
    }

    @Test
    fun handleShift_enablesCapsLockOnDoubleTapWithinThreshold() {
        var now = 100L
        val controller = KeyboardInputController(FakeInputConnectionAdapter(), clockMs = { now })

        val afterFirst = controller.handleShift(KeyboardUiState(content = KeyboardContent.LETTERS_LOWERCASE))
        now += KeyboardInputController.SHIFT_DOUBLE_TAP_MS
        val afterSecond = controller.handleShift(afterFirst)

        assertEquals(KeyboardContent.LETTERS_UPPERCASE, afterSecond.content)
        assertTrue(afterSecond.isCapsLock)
    }

    @Test
    fun handleShift_disablesCapsLockAndResetsDoubleTapTimer() {
        var now = 0L
        val controller = KeyboardInputController(FakeInputConnectionAdapter(), clockMs = { now })

        val locked = controller.handleShift(
            controller.handleShift(KeyboardUiState(content = KeyboardContent.LETTERS_LOWERCASE))
        )
        assertTrue(locked.isCapsLock)

        now = 100L
        val unlocked = controller.handleShift(locked)
        assertEquals(KeyboardContent.LETTERS_LOWERCASE, unlocked.content)
        assertFalse(unlocked.isCapsLock)

        // Tap immediately after unlocking should toggle shift, not re-enable Caps Lock.
        now = 200L
        val singleShift = controller.handleShift(unlocked)
        assertEquals(KeyboardContent.LETTERS_UPPERCASE, singleShift.content)
        assertFalse(singleShift.isCapsLock)
    }

    @Test
    fun handleShift_typingBetweenTapsDoesNotEnableCapsLock() {
        var now = 0L
        val controller = KeyboardInputController(FakeInputConnectionAdapter(), clockMs = { now })

        val afterShift = controller.handleShift(KeyboardUiState(content = KeyboardContent.LETTERS_LOWERCASE))
        now = 200L
        val afterChar = controller.handleCharacter(afterShift, 'A'.code)
        now = 400L
        val afterSecondShift = controller.handleShift(afterChar)

        assertEquals(KeyboardContent.LETTERS_UPPERCASE, afterSecondShift.content)
        assertFalse(afterSecondShift.isCapsLock)
    }

    @Test
    fun handleShift_leavesSymbolsPagesUnchanged() {
        val controller = KeyboardInputController(FakeInputConnectionAdapter())
        val symbols = KeyboardUiState(content = KeyboardContent.SYMBOLS)

        assertEquals(symbols, controller.handleShift(symbols))
    }
}
