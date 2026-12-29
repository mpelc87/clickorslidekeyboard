package com.gigantbuttonskeyboard.ime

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

        override fun commitText(text: CharSequence) {
            committed.add(text.toString())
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
}
