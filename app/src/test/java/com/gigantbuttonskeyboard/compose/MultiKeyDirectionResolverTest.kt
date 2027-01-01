package com.gigantbuttonskeyboard.compose

import com.gigantbuttonskeyboard.R
import org.junit.Assert.assertEquals
import org.junit.Test

class MultiKeyDirectionResolverTest {

    private val emptyKey = KeyInfo(R.drawable.empty, 0)

    private val sampleKey = MultiKeyInfo(
        listOf(
            listOf(emptyKey, KeyInfo(R.drawable.letter_b, 'b'.code), emptyKey),
            listOf(
                KeyInfo(R.drawable.letter_a, 'a'.code),
                KeyInfo(R.drawable.letter_c, 'c'.code),
                KeyInfo(R.drawable.letter_e, 'e'.code)
            ),
            listOf(emptyKey, KeyInfo(R.drawable.letter_d, 'd'.code), emptyKey)
        )
    )

    @Test
    fun withinThreshold_returnsCenterKey() {
        assertEquals('c'.code, resolveMultiKeyCode(sampleKey, 0f, 0f, threshold = 50f))
        assertEquals('c'.code, resolveMultiKeyCode(sampleKey, 49f, -49f, threshold = 50f))
    }

    @Test
    fun cardinalDirections_returnExpectedKeys() {
        assertEquals('e'.code, resolveMultiKeyCode(sampleKey, 60f, 10f, threshold = 50f))
        assertEquals('a'.code, resolveMultiKeyCode(sampleKey, -60f, -10f, threshold = 50f))
        assertEquals('d'.code, resolveMultiKeyCode(sampleKey, 10f, 60f, threshold = 50f))
        assertEquals('b'.code, resolveMultiKeyCode(sampleKey, -10f, -60f, threshold = 50f))
    }

    @Test
    fun outOfBoundsOffsets_stillResolveByDirectionFromOrigin() {
        assertEquals('b'.code, resolveMultiKeyCode(sampleKey, 40f, -500f, threshold = 50f))
        assertEquals('e'.code, resolveMultiKeyCode(sampleKey, 400f, 120f, threshold = 50f))
        assertEquals('a'.code, resolveMultiKeyCode(sampleKey, -350f, -50f, threshold = 50f))
        assertEquals('d'.code, resolveMultiKeyCode(sampleKey, -20f, 600f, threshold = 50f))
    }
}
