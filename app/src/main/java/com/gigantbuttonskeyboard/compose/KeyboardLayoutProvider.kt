package com.gigantbuttonskeyboard.compose

import com.gigantbuttonskeyboard.R

object KeyboardLayoutProvider {

    private val emptyKey = KeyInfo(R.drawable.empty, 0)

    fun getLayout(
        content: KeyboardContent,
        directions: MultiKeyDirections = MultiKeyDirections.FIVE_WAY
    ): List<List<MultiKeyInfo>> {
        return when (content) {
            KeyboardContent.LETTERS_LOWERCASE,
            KeyboardContent.LETTERS_ACCENTS_LOWERCASE -> lowercaseLayout
            KeyboardContent.LETTERS_UPPERCASE,
            KeyboardContent.LETTERS_ACCENTS_UPPERCASE -> uppercaseLayout
            KeyboardContent.SYMBOLS,
            KeyboardContent.MORE_SYMBOLS -> symbolsLayout
        }
    }

    private val lowercaseLayout = listOf(
        // Row 1
        listOf(
            createMultiKey(
                center = KeyInfo(R.drawable.letter_w, 'w'.code),
                top = KeyInfo(R.drawable.letter_q, 'q'.code),
                left = KeyInfo(R.drawable.emoji_face_smile, -105),
                bottom = KeyInfo(R.drawable.letter_a, 'a'.code),
                right = KeyInfo(R.drawable.letter_e, 'e'.code)
            ),
            createMultiKey(
                center = KeyInfo(R.drawable.letter_y, 'y'.code),
                top = KeyInfo(R.drawable.letter_t, 't'.code),
                left = KeyInfo(R.drawable.letter_r, 'r'.code),
                bottom = KeyInfo(R.drawable.letter_f, 'f'.code),
                right = KeyInfo(R.drawable.letter_u, 'u'.code)
            ),
            createMultiKey(
                center = KeyInfo(R.drawable.letter_p, 'p'.code),
                top = KeyInfo(R.drawable.letter_p, 'p'.code), // Duplicate as per previous code if needed, or adjust
                left = KeyInfo(R.drawable.letter_i, 'i'.code),
                bottom = KeyInfo(R.drawable.letter_j, 'j'.code),
                right = KeyInfo(R.drawable.symbol_open_parenthesis, '('.code)
            )
        ),
        // Row 2
        listOf(
            createMultiKey(
                center = KeyInfo(R.drawable.letter_d, 'd'.code),
                top = KeyInfo(R.drawable.letter_s, 's'.code),
                left = KeyInfo(R.drawable.symbol_at, '@'.code),
                bottom = KeyInfo(R.drawable.letter_z, 'z'.code),
                right = KeyInfo(R.drawable.letter_x, 'x'.code)
            ),
            createMultiKey(
                center = KeyInfo(R.drawable.letter_h, 'h'.code),
                top = KeyInfo(R.drawable.letter_g, 'g'.code),
                left = KeyInfo(R.drawable.letter_c, 'c'.code),
                bottom = KeyInfo(R.drawable.letter_v, 'v'.code),
                right = KeyInfo(R.drawable.letter_b, 'b'.code)
            ),
            createMultiKey(
                center = KeyInfo(R.drawable.letter_l, 'l'.code),
                top = KeyInfo(R.drawable.letter_k, 'k'.code),
                left = KeyInfo(R.drawable.letter_n, 'n'.code),
                bottom = KeyInfo(R.drawable.letter_m, 'm'.code),
                right = KeyInfo(R.drawable.symbol_close_parenthesis, ')'.code)
            )
        ),
        // Row 3
        listOf(
            createMultiKey(
                center = KeyInfo(R.drawable.sym_keyboard_123, SpecialKeyCodes.SYMBOLS),
                top = KeyInfo(R.drawable.symbol_colon, ':'.code),
                left = KeyInfo(R.drawable.sym_keyboard_shift, SpecialKeyCodes.SHIFT),
                bottom = KeyInfo(R.drawable.sym_keyboard_settings, SpecialKeyCodes.SETTINGS),
                right = KeyInfo(R.drawable.symbol_question_mark, '?'.code)
            ),
            createMultiKey(
                center = KeyInfo(R.drawable.sym_keyboard_space, SpecialKeyCodes.SPACE),
                top = KeyInfo(R.drawable.symbol_minus, '-'.code),
                left = KeyInfo(R.drawable.symbol_dot, '.'.code),
                bottom = KeyInfo(R.drawable.accents, -101), // Accents code
                right = KeyInfo(R.drawable.symbol_comma, ','.code)
            ),
            createMultiKey(
                center = KeyInfo(R.drawable.sym_keyboard_delete3, SpecialKeyCodes.DELETE),
                top = KeyInfo(R.drawable.symbol_semicolon, ';'.code),
                left = KeyInfo(R.drawable.symbol_exclamation_mark, '!'.code),
                bottom = KeyInfo(R.drawable.sym_keyboard_change_layout, SpecialKeyCodes.CHANGE_LAYOUT),
                right = KeyInfo(R.drawable.sym_keyboard_enter, SpecialKeyCodes.ENTER)
            )
        )
    )

    private val uppercaseLayout = lowercaseLayout.map { row ->
        row.map { multiKey ->
            MultiKeyInfo(multiKey.keys.map { keyRow ->
                keyRow.map { key ->
                    if (key.keyCode in 'a'.code..'z'.code) {
                        val upperChar = key.keyCode.toChar().uppercaseChar()
                        val upperDrawable = getUpperDrawable(key.keyCode)
                        KeyInfo(upperDrawable, upperChar.code)
                    } else {
                        key
                    }
                }
            })
        }
    }

    private val symbolsLayout = listOf(
        // Row 1
        listOf(
            createMultiKey(
                center = KeyInfo(R.drawable.number_2, '2'.code),
                top = KeyInfo(R.drawable.number_3, '3'.code),
                left = KeyInfo(R.drawable.number_1, '1'.code),
                bottom = KeyInfo(R.drawable.number_4, '4'.code),
                right = KeyInfo(R.drawable.number_5, '5'.code)
            ),
             createMultiKey(
                center = KeyInfo(R.drawable.number_7, '7'.code),
                top = KeyInfo(R.drawable.number_8, '8'.code),
                left = KeyInfo(R.drawable.number_6, '6'.code),
                bottom = KeyInfo(R.drawable.number_9, '9'.code),
                right = KeyInfo(R.drawable.number_0, '0'.code)
            ),
            createMultiKey(
                center = KeyInfo(R.drawable.symbol_plus, '+'.code),
                top = KeyInfo(R.drawable.symbol_percent, '%'.code),
                left = KeyInfo(R.drawable.symbol_equal, '='.code),
                bottom = KeyInfo(R.drawable.symbol_star, '*'.code),
                right = KeyInfo(R.drawable.symbol_minus, '-'.code)
            )
        ),
        // Row 2
        listOf(
             createMultiKey(
                center = KeyInfo(R.drawable.symbol_colon, ':'.code),
                top = KeyInfo(R.drawable.symbol_tilde, '~'.code),
                left = KeyInfo(R.drawable.symbol_hash, '#'.code),
                bottom = KeyInfo(R.drawable.symbol_comma, ','.code),
                right = KeyInfo(R.drawable.symbol_ampersand, '&'.code)
            ),
            createMultiKey(
                center = KeyInfo(R.drawable.symbol_dollar, '$'.code),
                top = KeyInfo(R.drawable.symbol_back_slash, '\\'.code),
                left = KeyInfo(R.drawable.symbol_quotation_mark, '"'.code),
                bottom = KeyInfo(R.drawable.symbol_pipe, '|'.code),
                right = KeyInfo(R.drawable.symbol_aphostrope, '\''.code)
            ),
            createMultiKey(
                center = KeyInfo(R.drawable.symbol_underscore, '_'.code),
                top = KeyInfo(R.drawable.symbol_slash, '/'.code),
                left = KeyInfo(R.drawable.symbol_open_parenthesis, '('.code),
                bottom = KeyInfo(R.drawable.symbol_dot, '.'.code),
                right = KeyInfo(R.drawable.symbol_close_parenthesis, ')'.code)
            )
        ),
        // Row 3
        listOf(
             createMultiKey(
                center = KeyInfo(R.drawable.sym_keyboard_123, -22), // back to letters code
                top = KeyInfo(R.drawable.symbol_open_bracket, '['.code),
                left = KeyInfo(R.drawable.sym_keyboard_shift, SpecialKeyCodes.SHIFT),
                bottom = KeyInfo(R.drawable.sym_keyboard_settings, SpecialKeyCodes.SETTINGS),
                right = KeyInfo(R.drawable.symbol_close_bracket, ']'.code)
            ),
             createMultiKey(
                center = KeyInfo(R.drawable.sym_keyboard_space, SpecialKeyCodes.SPACE),
                top = KeyInfo(R.drawable.symbol_caret, '^'.code),
                left = KeyInfo(R.drawable.symbol_less_then, '<'.code),
                bottom = emptyKey,
                right = KeyInfo(R.drawable.symbol_greater_then, '>'.code)
            ),
             createMultiKey(
                center = KeyInfo(R.drawable.sym_keyboard_delete3, SpecialKeyCodes.DELETE),
                top = KeyInfo(R.drawable.symbol_close_brace, '}'.code),
                left = KeyInfo(R.drawable.symbol_open_brace, '{'.code),
                bottom = KeyInfo(R.drawable.sym_keyboard_change_layout, SpecialKeyCodes.CHANGE_LAYOUT),
                right = KeyInfo(R.drawable.sym_keyboard_enter, SpecialKeyCodes.ENTER)
            )
        )
    )

    private fun createMultiKey(
        center: KeyInfo,
        top: KeyInfo = emptyKey,
        left: KeyInfo = emptyKey,
        bottom: KeyInfo = emptyKey,
        right: KeyInfo = emptyKey
    ): MultiKeyInfo {
        return MultiKeyInfo(
            listOf(
                listOf(emptyKey, top, emptyKey),
                listOf(left, center, right),
                listOf(emptyKey, bottom, emptyKey)
            )
        )
    }

    private fun getUpperDrawable(keyCode: Int): Int {
        return when (keyCode.toChar()) {
            'a' -> R.drawable.letter_cap_a
            'b' -> R.drawable.letter_cap_b
            'c' -> R.drawable.letter_cap_c
            'd' -> R.drawable.letter_cap_d
            'e' -> R.drawable.letter_cap_e
            'f' -> R.drawable.letter_cap_f
            'g' -> R.drawable.letter_cap_g
            'h' -> R.drawable.letter_cap_h
            'i' -> R.drawable.letter_cap_i
            'j' -> R.drawable.letter_cap_j
            'k' -> R.drawable.letter_cap_k
            'l' -> R.drawable.letter_cap_l
            'm' -> R.drawable.letter_cap_m
            'n' -> R.drawable.letter_cap_n
            'o' -> R.drawable.letter_cap_o
            'p' -> R.drawable.letter_cap_p
            'q' -> R.drawable.letter_cap_q
            'r' -> R.drawable.letter_cap_r
            's' -> R.drawable.letter_cap_s
            't' -> R.drawable.letter_cap_t
            'u' -> R.drawable.letter_cap_u
            'v' -> R.drawable.letter_cap_v
            'w' -> R.drawable.letter_cap_w
            'x' -> R.drawable.letter_cap_x
            'y' -> R.drawable.letter_cap_y
            'z' -> R.drawable.letter_cap_z
            else -> R.drawable.empty
        }
    }
}
