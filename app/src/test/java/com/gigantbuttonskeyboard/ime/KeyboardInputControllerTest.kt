package com.gigantbuttonskeyboard.ime

import com.gigantbuttonskeyboard.compose.BackspaceRepeatConfig
import com.gigantbuttonskeyboard.compose.KeyboardContent
import com.gigantbuttonskeyboard.compose.KeyboardUiState
import com.gigantbuttonskeyboard.compose.SpecialKeyCodes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardInputControllerTest {

    private class FakeInputConnectionAdapter(
        private val capsMode: Int = 0
    ) : InputConnectionAdapter {
        val committed = mutableListOf<String>()
        var deleteKeyCount = 0
        val deletedCodePoints = mutableListOf<Int>()

        override fun commitText(text: CharSequence) {
            committed.add(text.toString())
        }

        override fun sendDeleteKey() {
            deleteKeyCount++
        }

        override fun deleteSurroundingTextInCodePoints(beforeLength: Int) {
            deletedCodePoints.add(beforeLength)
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
    fun backspaceDeleteCount_acceleratesAfterThreshold() {
        assertEquals(1, BackspaceRepeatConfig.deleteCount(0L))
        assertEquals(1, BackspaceRepeatConfig.deleteCount(1_999L))
        assertEquals(2, BackspaceRepeatConfig.deleteCount(2_000L))
        assertEquals(3, BackspaceRepeatConfig.deleteCount(3_500L))
    }
}
