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

    private val backspaceKeyInfo = MultiKeyInfo(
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

    @Test
    fun singleTap_firesCenterKeyWithoutRepeat() {
        val clicks = mutableListOf<Int>()
        val repeats = mutableListOf<Int>()

        composeTestRule.setContent {
            MultiKeyComponent(
                multiKeyInfo = backspaceKeyInfo,
                onKeyClick = { clicks.add(it) },
                onBackspace = { repeats.add(it) },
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
    fun holdBackspace_repeatsAndSuppressesOnReleaseClick() {
        val clicks = mutableListOf<Int>()
        val repeats = mutableListOf<Int>()

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            MultiKeyComponent(
                multiKeyInfo = backspaceKeyInfo,
                onKeyClick = { clicks.add(it) },
                onBackspace = { repeats.add(it) },
                modifier = Modifier.size(200.dp).testTag("key")
            )
        }

        composeTestRule.onNodeWithTag("key").performTouchInput {
            down(center)
        }
        composeTestRule.mainClock.advanceTimeBy(BackspaceRepeatConfig.INITIAL_DELAY_MS + 120L)
        composeTestRule.onNodeWithTag("key").performTouchInput {
            up()
        }
        composeTestRule.mainClock.advanceTimeBy(200L)

        assertTrue("Expected repeat ticks while holding backspace", repeats.isNotEmpty())
        assertTrue("Expected no extra click on release after repeat", clicks.isEmpty())
        val countAfterRelease = repeats.size
        composeTestRule.mainClock.advanceTimeBy(200L)
        assertEquals("Expected repeat to stop after release", countAfterRelease, repeats.size)
    }

    @Test
    fun holdBackspace_acceleratesDeleteCountAfterThreshold() {
        val repeats = mutableListOf<Int>()

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            MultiKeyComponent(
                multiKeyInfo = backspaceKeyInfo,
                onKeyClick = {},
                onBackspace = { repeats.add(it) },
                modifier = Modifier.size(200.dp).testTag("key")
            )
        }

        composeTestRule.onNodeWithTag("key").performTouchInput {
            down(center)
        }
        composeTestRule.mainClock.advanceTimeBy(
            BackspaceRepeatConfig.INITIAL_DELAY_MS + BackspaceRepeatConfig.FAST_THRESHOLD_MS + 200L
        )
        composeTestRule.onNodeWithTag("key").performTouchInput {
            up()
        }

        assertEquals("Expected initial ticks to delete 1 code point", 1, repeats.first())
        assertTrue(
            "Expected fast-backspace ticks after 2s to delete multiple code points",
            repeats.last() >= 2
        )
    }

    @Test
    fun dragRight_firesDirectionalKeyAndCancelsBackspaceRepeat() {
        val clicks = mutableListOf<Int>()
        val repeats = mutableListOf<Int>()

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            MultiKeyComponent(
                multiKeyInfo = backspaceKeyInfo,
                onKeyClick = { clicks.add(it) },
                onBackspace = { repeats.add(it) },
                modifier = Modifier.size(200.dp).testTag("key")
            )
        }

        composeTestRule.onNodeWithTag("key").performTouchInput {
            down(center)
            moveTo(center + Offset(x = 120f, y = 0f))
        }
        composeTestRule.mainClock.advanceTimeBy(BackspaceRepeatConfig.INITIAL_DELAY_MS + 200L)
        composeTestRule.onNodeWithTag("key").performTouchInput {
            up()
        }

        assertEquals(listOf(SpecialKeyCodes.ENTER), clicks)
        assertTrue("Expected backspace repeat to stay cancelled while dragging", repeats.isEmpty())
    }

    @Test
    fun cancelGesture_doesNotFireKeyClick() {
        val clicks = mutableListOf<Int>()
        val repeats = mutableListOf<Int>()

        composeTestRule.setContent {
            MultiKeyComponent(
                multiKeyInfo = backspaceKeyInfo,
                onKeyClick = { clicks.add(it) },
                onBackspace = { repeats.add(it) },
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
