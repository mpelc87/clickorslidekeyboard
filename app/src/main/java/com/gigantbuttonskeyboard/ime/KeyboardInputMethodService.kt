package com.gigantbuttonskeyboard.ime

import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.gigantbuttonskeyboard.compose.KeyboardContent
import com.gigantbuttonskeyboard.compose.KeyboardUiState
import com.gigantbuttonskeyboard.compose.KeyboardViewType
import com.gigantbuttonskeyboard.compose.MultikeyKeyboard
import com.gigantbuttonskeyboard.compose.SpecialKeyCodes
import com.gigantbuttonskeyboard.preferences.ImePreferences

/**
 * Compose based keyboard service.
 *
 * InputMethodService is not a ComponentActivity, so it does not provide the
 * Lifecycle / ViewModelStore / SavedStateRegistry owners that ComposeView
 * requires. We implement them here and attach them to the IME window decor view.
 */
class KeyboardInputMethodService : InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    private val inputController = KeyboardInputController(
        object : InputConnectionAdapter {
            override fun commitText(text: CharSequence) {
                currentInputConnection?.commitText(text, 1)
            }

            override fun sendDeleteKey() {
                sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            }

            override fun deleteSurroundingTextInCodePoints(beforeLength: Int) {
                currentInputConnection?.deleteSurroundingTextInCodePoints(beforeLength, 0)
            }

            override fun performEditorAction(actionId: Int) {
                currentInputConnection?.performEditorAction(actionId)
            }

            override fun sendEnterKey() {
                sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
            }

            override fun getCursorCapsMode(): Int {
                val inputType = currentInputEditorInfo?.inputType ?: return 0
                return currentInputConnection?.getCursorCapsMode(inputType) ?: 0
            }
        }
    )

    private var uiState by mutableStateOf(KeyboardUiState())

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override fun onCreateInputView(): View {
        attachOwnersToWindow()
        uiState = uiState.copy(
            content = KeyboardContent.LETTERS_LOWERCASE,
            viewType = KeyboardViewType.KEYBOARD
        )
        // Use the service itself as context (not baseContext) so that the IME theme,
        // configuration and resources (incl. locale overrides) resolve correctly.
        return ComposeView(this).apply {
            setContent {
                MultikeyKeyboard(
                    content = uiState.content,
                    directions = uiState.directions,
                    onKeyClick = ::onKey,
                    onKeyRepeat = ::onKeyRepeat
                )
            }
        }
    }

    override fun onStartInputView(editorInfo: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(editorInfo, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        val initialContent = when (editorInfo?.inputType?.and(EditorInfo.TYPE_MASK_CLASS)) {
            EditorInfo.TYPE_CLASS_NUMBER,
            EditorInfo.TYPE_CLASS_DATETIME,
            EditorInfo.TYPE_CLASS_PHONE -> KeyboardContent.SYMBOLS
            else -> resolveLetterContent(editorInfo)
        }
        uiState = uiState.copy(
            content = initialContent,
            viewType = KeyboardViewType.KEYBOARD
        )
    }

    private fun resolveLetterContent(editorInfo: EditorInfo?): KeyboardContent {
        val cursorCaps = editorInfo?.let {
            currentInputConnection?.getCursorCapsMode(it.inputType) ?: 0
        } ?: 0
        return inputController.resolveLetterContent(uiState, cursorCaps)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
    }

    override fun onDestroy() {
        super.onDestroy()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
    }

    /**
     * Single entry point for all key presses coming from Compose keyboard views,
     * replacing SoftOnKeyboardActionListener.onKey.
     */
    private fun onKey(primaryCode: Int) {
        when (primaryCode) {
            SpecialKeyCodes.ENTER -> {
                val editorInfo = currentInputEditorInfo
                uiState = inputController.handleEnter(
                    state = uiState,
                    imeOptions = editorInfo?.imeOptions ?: EditorInfo.IME_ACTION_UNSPECIFIED,
                    inputType = editorInfo?.inputType ?: 0
                )
            }
            SpecialKeyCodes.DELETE -> uiState = inputController.handleBackspace(uiState, 1)
            SpecialKeyCodes.SHIFT -> {
                uiState = inputController.handleShift(uiState)
            }
            SpecialKeyCodes.CANCEL -> requestHideSelf(0)
            SpecialKeyCodes.SETTINGS -> openSettings()
            SpecialKeyCodes.SYMBOLS -> uiState = uiState.copy(content = KeyboardContent.SYMBOLS)
            SpecialKeyCodes.MODE_CHANGE_TO_LETTERS -> {
                uiState = uiState.copy(content = resolveLetterContent(currentInputEditorInfo))
            }
            SpecialKeyCodes.ACCENTS -> {}
            SpecialKeyCodes.EMOJI -> {}
            else -> {
                if (primaryCode > 0) {
                    uiState = inputController.handleCharacter(uiState, primaryCode)
                }
            }
        }
    }

    private fun onKeyRepeat(primaryCode: Int, count: Int) {
        when (primaryCode) {
            SpecialKeyCodes.DELETE -> uiState = inputController.handleBackspace(uiState, count)
            else -> repeat(count) { onKey(primaryCode) }
        }
    }

    private fun openSettings() {
        val intent = Intent(this, ImePreferences::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    /**
     * ComposeView looks up owners in the view tree starting from its root,
     * which for an IME is the decor view of the soft input window.
     */
    private fun attachOwnersToWindow() {
        window?.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(this)
            decorView.setViewTreeViewModelStoreOwner(this)
            decorView.setViewTreeSavedStateRegistryOwner(this)
        }
    }
}
