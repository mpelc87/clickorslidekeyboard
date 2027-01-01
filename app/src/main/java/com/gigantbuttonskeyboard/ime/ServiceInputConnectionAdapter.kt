package com.gigantbuttonskeyboard.ime

import android.inputmethodservice.InputMethodService
import android.view.KeyEvent

/**
 * Bridges [KeyboardInputController] to the live [InputMethodService] input connection.
 */
internal class ServiceInputConnectionAdapter(
    private val service: InputMethodService
) : InputConnectionAdapter {
    override fun commitText(text: CharSequence) {
        service.currentInputConnection?.commitText(text, 1)
    }

    override fun sendDeleteKey() {
        service.sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
    }

    override fun deleteSurroundingTextInCodePoints(beforeLength: Int) {
        service.currentInputConnection?.deleteSurroundingTextInCodePoints(beforeLength, 0)
    }

    override fun performEditorAction(actionId: Int) {
        service.currentInputConnection?.performEditorAction(actionId)
    }

    override fun sendEnterKey() {
        service.sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
    }

    override fun getCursorCapsMode(): Int {
        val inputType = service.currentInputEditorInfo?.inputType ?: return 0
        return service.currentInputConnection?.getCursorCapsMode(inputType) ?: 0
    }
}
