package com.gigantbuttonskeyboard.compose

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.gigantbuttonskeyboard.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MultiKeyComponentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val emptyKey = KeyInfo(R.drawable.empty, 0)

    private val backspaceCenterKeyInfo = MultiKeyInfo(
        listOf(
            listOf(emptyKey, KeyInfo(R.drawable.symbol_semicolon, ';'.code), emptyKey),
            listOf(
                KeyInfo(R.drawable.symbol_exclamation_mark, '!'.code),
                KeyInfo(R.drawable.sym_keyboard_delete3, SpecialKeyCodes.DELETE),
                KeyInfo(R.drawable.sym_keyboard_enter, SpecialKeyCodes.ENTER)
            ),
            listOf(emptyKey, emptyKey, emptyKey)
        )
    )

    private val directionalBackspaceKeyInfo = MultiKeyInfo(
        listOf(
            listOf(emptyKey, KeyInfo(R.drawable.letter_b, 'b'.code), emptyKey),
            listOf(
                KeyInfo(R.drawable.sym_keyboard_delete3, SpecialKeyCodes.DELETE),
                KeyInfo(R.drawable.letter_c, 'c'.code),
                KeyInfo(R.drawable.letter_e, 'e'.code)
            ),
            listOf(emptyKey, KeyInfo(R.drawable.sym_keyboard_space, SpecialKeyCodes.SPACE), emptyKey)
        )
    )

    @Test
    fun singleTap_firesCenterKeyWithoutRepeat() {
        val clicks = mutableListOf<Int>()
        val repeats = mutableListOf<Pair<Int, Int>>()

        composeTestRule.setContent {
            MultiKeyComponent(
                multiKeyInfo = backspaceCenterKeyInfo,
                onKeyClick = { clicks.add(it) },
                onKeyRepeat = { keyCode, count -> repeats.add(keyCode to count) },
                modifier = Modifier.size(200.dp).testTag("key")
            )
        }

        composeTestRule.onNodeWithTag("key").performTouchInput {
            down(center)
            up()
        }

        assertEquals(listOf(SpecialKeyCodes.DELETE), clicks)
        assertTrue(repeats.isEmpty())
    }

    @Test
    fun holdCenterBackspace_repeatsAndSuppressesOnReleaseClick() {
        val clicks = mutableListOf<Int>()
        val repeats = mutableListOf<Pair<Int, Int>>()

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            MultiKeyComponent(
                multiKeyInfo = backspaceCenterKeyInfo,
                onKeyClick = { clicks.add(it) },
                onKeyRepeat = { keyCode, count -> repeats.add(keyCode to count) },
                modifier = Modifier.size(200.dp).testTag("key")
            )
        }

        composeTestRule.onNodeWithTag("key").performTouchInput {
            down(center)
            // Small wobble within swipe threshold should not cancel repeat.
            moveTo(center + Offset(x = 20f, y = 0f))
        }
        composeTestRule.mainClock.advanceTimeBy(KeyRepeatConfig.INITIAL_DELAY_MS + 120L)
        composeTestRule.onNodeWithTag("key").performTouchInput {
            up()
        }
        composeTestRule.mainClock.advanceTimeBy(200L)

        assertTrue("Expected repeat ticks while holding backspace", repeats.isNotEmpty())
        assertTrue("Expected all repeat ticks to be DELETE", repeats.all { it.first == SpecialKeyCodes.DELETE })
        assertTrue("Expected no extra click on release after repeat", clicks.isEmpty())
        val countAfterRelease = repeats.size
        composeTestRule.mainClock.advanceTimeBy(200L)
        assertEquals("Expected repeat to stop after release", countAfterRelease, repeats.size)
    }

    @Test
    fun holdCenterBackspace_acceleratesDeleteCountAfterThreshold() {
        val repeats = mutableListOf<Pair<Int, Int>>()

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            MultiKeyComponent(
                multiKeyInfo = backspaceCenterKeyInfo,
                onKeyClick = {},
                onKeyRepeat = { keyCode, count -> repeats.add(keyCode to count) },
                modifier = Modifier.size(200.dp).testTag("key")
            )
        }

        composeTestRule.onNodeWithTag("key").performTouchInput {
            down(center)
        }
        composeTestRule.mainClock.advanceTimeBy(
            KeyRepeatConfig.INITIAL_DELAY_MS + KeyRepeatConfig.FAST_DELETE_THRESHOLD_MS + 200L
        )
        composeTestRule.onNodeWithTag("key").performTouchInput {
            up()
        }

        assertEquals("Expected initial ticks to delete 1 code point", 1, repeats.first().second)
        assertTrue(
            "Expected fast-backspace ticks after 2s to delete multiple code points",
            repeats.last().second >= 2
        )
    }

    @Test
    fun dragRight_firesDirectionalKeyAndCancelsBackspaceRepeat() {
        val clicks = mutableListOf<Int>()
        val repeats = mutableListOf<Pair<Int, Int>>()

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            MultiKeyComponent(
                multiKeyInfo = backspaceCenterKeyInfo,
                onKeyClick = { clicks.add(it) },
                onKeyRepeat = { keyCode, count -> repeats.add(keyCode to count) },
                modifier = Modifier.size(200.dp).testTag("key")
            )
        }

        composeTestRule.onNodeWithTag("key").performTouchInput {
            down(center)
            moveTo(center + Offset(x = 120f, y = 0f))
        }
        composeTestRule.mainClock.advanceTimeBy(KeyRepeatConfig.INITIAL_DELAY_MS + 200L)
        composeTestRule.onNodeWithTag("key").performTouchInput {
            up()
        }

        assertEquals(listOf(SpecialKeyCodes.ENTER), clicks)
        assertTrue("Expected backspace repeat to stay cancelled while dragging", repeats.isEmpty())
    }

    @Test
    fun dragToDirectionalBackspaceAndOutOfBounds_repeatsThenStopsWhenChangingDirection() {
        val clicks = mutableListOf<Int>()
        val repeats = mutableListOf<Pair<Int, Int>>()

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            MultiKeyComponent(
                multiKeyInfo = directionalBackspaceKeyInfo,
                onKeyClick = { clicks.add(it) },
                onKeyRepeat = { keyCode, count -> repeats.add(keyCode to count) },
                modifier = Modifier.size(200.dp).testTag("key")
            )
        }

        composeTestRule.onNodeWithTag("key").performTouchInput {
            down(center)
            // Drag left outside the 200dp key bounds while still pointing to DELETE.
            moveTo(center + Offset(x = -400f, y = 0f))
        }
        composeTestRule.mainClock.advanceTimeBy(KeyRepeatConfig.INITIAL_DELAY_MS + 120L)

        assertTrue("Expected directional DELETE repeat to run while out of bounds", repeats.isNotEmpty())
        assertTrue(repeats.all { it.first == SpecialKeyCodes.DELETE })
        val countBeforeSwitch = repeats.size

        // Change direction while still outside the key to point upward ('b').
        composeTestRule.onNodeWithTag("key").performTouchInput {
            moveTo(center + Offset(x = 0f, y = -400f))
        }
        composeTestRule.mainClock.advanceTimeBy(300L)
        assertEquals("Expected repeat to stop when dragged to letter", countBeforeSwitch, repeats.size)

        composeTestRule.onNodeWithTag("key").performTouchInput {
            up()
        }
        assertEquals(listOf('b'.code), clicks)
    }

    @Test
    fun dragToDirectionalSpace_repeatsWithConstantCountOfOne() {
        val clicks = mutableListOf<Int>()
        val repeats = mutableListOf<Pair<Int, Int>>()

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            MultiKeyComponent(
                multiKeyInfo = directionalBackspaceKeyInfo,
                onKeyClick = { clicks.add(it) },
                onKeyRepeat = { keyCode, count -> repeats.add(keyCode to count) },
                modifier = Modifier.size(200.dp).testTag("key")
            )
        }

        composeTestRule.onNodeWithTag("key").performTouchInput {
            down(center)
            moveTo(center + Offset(x = 0f, y = 120f))
        }
        composeTestRule.mainClock.advanceTimeBy(
            KeyRepeatConfig.INITIAL_DELAY_MS + KeyRepeatConfig.FAST_DELETE_THRESHOLD_MS + 200L
        )
        composeTestRule.onNodeWithTag("key").performTouchInput {
            up()
        }

        assertTrue("Expected SPACE repeat ticks while holding direction", repeats.isNotEmpty())
        assertTrue(repeats.all { it == (SpecialKeyCodes.SPACE to 1) })
        assertTrue("Expected no extra click on release after repeat", clicks.isEmpty())
    }

    @Test
    fun cancelGesture_doesNotFireKeyClick() {
        val clicks = mutableListOf<Int>()
        val repeats = mutableListOf<Pair<Int, Int>>()

        composeTestRule.setContent {
            MultiKeyComponent(
                multiKeyInfo = backspaceCenterKeyInfo,
                onKeyClick = { clicks.add(it) },
                onKeyRepeat = { keyCode, count -> repeats.add(keyCode to count) },
                modifier = Modifier.size(200.dp).testTag("key")
            )
        }

        composeTestRule.onNodeWithTag("key").performTouchInput {
            down(center)
            cancel()
        }

        assertTrue("Expected cancelled gesture not to fire click", clicks.isEmpty())
        assertTrue(repeats.isEmpty())
    }
}
