package com.gigantbuttonskeyboard.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun MultikeyKeyboard(
    content: KeyboardContent,
    directions: MultiKeyDirections = MultiKeyDirections.FIVE_WAY,
    onKeyClick: (Int) -> Unit
) {
    val layout = KeyboardLayoutProvider.getLayout(content, directions)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        layout.forEach { row ->
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                row.forEach { multiKeyInfo ->
                    MultiKeyComponent(
                        multiKeyInfo = multiKeyInfo,
                        onKeyClick = { keyCode ->
                            onKeyClick(keyCode)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 400, widthDp = 500)
@Composable
fun MultikeyKeyboardLowerCasePreview() {
    MultikeyKeyboard(content = KeyboardContent.LETTERS_LOWERCASE, onKeyClick = {})
}

@Preview(showBackground = true, heightDp = 400, widthDp = 500)
@Composable
fun MultikeyKeyboardUpperCasePreview() {
    MultikeyKeyboard(content = KeyboardContent.LETTERS_UPPERCASE, onKeyClick = {})
}

@Preview(showBackground = true, heightDp = 400, widthDp = 500)
@Composable
fun MultikeyKeyboardSymbolsPreview() {
    MultikeyKeyboard(content = KeyboardContent.SYMBOLS, onKeyClick = {})
}
