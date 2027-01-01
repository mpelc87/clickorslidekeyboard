# Development Plan (`development_plan.md`)

This development plan translates the product requirements in [`spec.md`](file:///d:/android/clickorslidekeyboard/docs/spec.md) and the technical architecture in [`arch.md`](file:///d:/android/clickorslidekeyboard/docs/arch.md) into an actionable, phased roadmap.

---

## Guiding Engineering Principles

- **Target platform:** `minSdk = 29` (Android 10+). Use modern Kotlin, Jetpack Compose, and Coroutines only.
- **No legacy wiring:** Do not wire `KeyboardInputMethodService` to deprecated APIs or legacy classes (`SoftKeyboard` static singletons, `AsyncTask`-based `SuggestionsControler`/`SuggestionsHelper`, `LanguagesHelper`, `android.preference.PreferenceManager`, `CandidateView`, or XML `KeyboardView`).
- **Multi-keys only:** Legacy Regular layout and the `CHANGE_LAYOUT` key are retired and excluded.
- **Decoupled state:** Keep `KeyboardContent` (active page) independent of `MultiKeyDirections` (`FIVE_WAY` vs `NINE_WAY`).
- **Incremental workflow & testing:** Complete and review one sub-step at a time, write tests alongside each milestone, verify compilation and tests (`:app:compileDebugKotlin`, `:app:testDebugUnitTest`), and keep `docs/spec.md` and `docs/arch.md` updated alongside every change.
- **Testable design:** Keep keyboard logic (state transitions, gesture direction mapping, composing buffer, dictionary queries, editor-type classification) in pure Kotlin helpers/controllers decoupled from `InputMethodService` so it is fast and easy to cover with JVM unit tests.

---

## Completed Foundation (Done)

- [x] **0. Compose IME Foundation**
  - Implemented `LifecycleOwner`, `ViewModelStoreOwner`, and `SavedStateRegistryOwner` in `KeyboardInputMethodService` and attached them to the IME window decor view.
  - Instantiated `ComposeView(this)` using the service context.
  - Registered `.KeyboardInputMethodService` in `AndroidManifest.xml`.
  - Created hoisted `KeyboardUiState` with decoupled `KeyboardContent` and `MultiKeyDirections`.
  - Wired single `onKey(primaryCode: Int)` entry point to `MultikeyKeyboard`.
- [x] **1. Core Service Lifecycle**
  - `onCreate`: restored saved state and dispatched `ON_CREATE`.
  - `onCreateInputView`: reset `uiState` to `LETTERS_LOWERCASE` and `KEYBOARD` view type.
  - `onStartInputView`: dispatched `ON_RESUME`, reset `viewType` to `KEYBOARD`, and selected initial `KeyboardContent` from `editorInfo.inputType` (`SYMBOLS` for numeric/phone/datetime; `LETTERS_UPPERCASE`/`LETTERS_LOWERCASE` based on `isCapsLock` and cursor caps mode).
  - `onFinishInputView` / `onDestroy`: dispatched `ON_PAUSE` / `ON_DESTROY` and cleared `ViewModelStore`.

---

## Phase 1 — US English 5-Way Keyboard (End-to-End MVP)

Goal: Deliver a fully usable, modern Compose 5-way US English keyboard with core typing, symbols, word suggestions, emojis, and preferences.

### Milestone 1: Core Typing & Key Handling (`arch.md` §3–4)
Make the 5-way US keyboard fully functional for everyday typing.

- [x] **1.1 Character Entry & Auto-Capitalization Sync (`arch.md` §3.1, §4)**
  - Implement `handleCharacter(primaryCode)` in `KeyboardInputMethodService` via pure Kotlin `KeyboardInputController` / `InputConnectionAdapter` to commit characters via `currentInputConnection`.
  - Handle space and word separators cleanly (preparing hook points for composing text in Milestone 3).
  - After typing a letter, automatically transition from `LETTERS_UPPERCASE` back to `LETTERS_LOWERCASE` unless `isCapsLock` is active, and re-sync with `getCursorCapsMode` when appropriate.
- [x] **1.2 Backspace, Repeat & Fast Backspace (`arch.md` §3.2)**
  - Implement single-tap deletion via `InputConnection.sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)` and fast-backspace via `deleteSurroundingTextInCodePoints`.
  - Add Compose press-and-hold gesture support for Backspace: 400 ms initial delay, 50 ms repeat interval, accelerating after 2 seconds into fast backspace (deleting multiple code points per tick).
- [x] **1.3 Enter / Editor Action (`arch.md` §3.3)**
  - Inspect `currentInputEditorInfo` (`imeOptions` / `TYPE_TEXT_FLAG_MULTI_LINE` guarded by `TYPE_CLASS_TEXT`):
    - Multi-line or no-action fields: send `KeyEvent.KEYCODE_ENTER` via `sendDownUpKeyEvents`.
    - Single-line fields with an explicit action: perform the editor action (`Search`, `Send`, `Go`, `Next`, `Done`) via `InputConnection.performEditorAction(...)`.
- [x] **1.4 Shift & Caps Lock (`arch.md` §3.4, §4)**
  - Implement `handleShift()` with injectable monotonic clock and double-tap reset on typing/backspace/Enter:
    - Single tap toggles between `LETTERS_LOWERCASE` and `LETTERS_UPPERCASE` (and clears Caps Lock if active).
    - Double-tap within 800 ms enables **Caps Lock** (`isCapsLock = true`).
  - *(Follow-up: reflect Shift / Caps Lock visual state in the Shift key icon/styling.)*
- [x] **1.5 Mode & Action Keys (`arch.md` §3.5)**
  - `SYMBOLS` (`-2`): switch from `LETTERS_*` to `SYMBOLS` *(switching to `MORE_SYMBOLS` is covered in 2.1)*.
  - `MODE_CHANGE_TO_LETTERS` (`-22`): return to letters (respecting `isCapsLock` / cursor caps mode).
  - `CANCEL` (`-3`): hide/dismiss the keyboard (`requestHideSelf(0)`).
  - `SETTINGS` (`-103`): launch `ImePreferences` activity cleanly with `FLAG_ACTIVITY_NEW_TASK`.
  - Remove deprecated `SpecialKeyCodes.CHANGE_LAYOUT` (`-102`) from `KeyboardModels.kt` and `KeyboardLayoutProvider.kt`.
- [ ] **1.6 Tests & Verification**
  - [x] **JVM unit tests (`app/src/test`):** `KeyboardInputControllerTest` covers character entry, backspace/fast-backspace (`BackspaceRepeatConfig.deleteCount`), auto-capitalization sync, Enter action vs `KEYCODE_ENTER` resolution, and Shift/Caps-Lock state transitions (including 800 ms double-tap with injectable clock and timer reset on typing). *(Mode-switching `LETTERS` ↔ `SYMBOLS` ↔ `MORE_SYMBOLS` test deferred to 2.1 when `MORE_SYMBOLS` is added.)*
  - [x] **Compose UI tests (`app/src/androidTest`):** `MultiKeyComponentTest` covers single tap, Backspace press-and-hold repeat + release suppression, fast-backspace acceleration after 2 s, drag cancellation of repeat, and cancelled gestures. *(Compiled; run on device/emulator via `connectedDebugAndroidTest`.)*
  - [ ] **Manual IME check:** Plain text, multi-line, and numeric/phone fields on device/emulator.

### Milestone 2: Layouts & Multi-Key UX (`arch.md` §5 — Phase 1 Scope)
Complete all Phase 1 US English pages and tactile visual polish.

- [ ] **2.1 Complete `MORE_SYMBOLS` Page**
  - Define full `MORE_SYMBOLS` layout in `KeyboardLayoutProvider` for 5-way mode and wire navigation between `SYMBOLS` ↔ `MORE_SYMBOLS` ↔ `LETTERS_*`.
- [ ] **2.2 Layout Variants**
  - Support configurable multi-key arrangements in `KeyboardLayoutProvider` (e.g., QWERTY-like, 3×4, Old 3×4).
- [ ] **2.3 Sizing, Padding & Gesture Sensitivity**
  - Apply configurable portrait and landscape keyboard height and bottom padding.
  - Make the slide sensitivity threshold in `MultiKeyComponent` configurable.
  - [x] Align `MultiKeyComponent` gesture handling with origin-anchored multi-key behavior and generic repeatable keys (`spec.md` §2.2, §3.2):
    - Unified direction resolution via `resolveMultiKeyCode` for both release selection and active repeat tracking (fixing the `touchSlop` vs `threshold` mismatch).
    - Generic dynamic repeat via `KeyRepeatConfig` (`DELETE`, `SPACE`, and future repeatable keys) for both **center** and **non-center (directional)** slots while the current drag direction still points to that key (including when dragging outside the key/keyboard bounds), stopping/switching repeat immediately when dragged to a different direction/slot.
- [ ] **2.4 Key Popup Preview**
  - Implement an optional Compose popup/overlay showing the currently targeted character/action while tapping or sliding on a Multi-key.
- [ ] **2.5 Tap & Slide Visual Feedback**
  - Animate the tapped Multi-key button on press/release (e.g., press highlight/scale feedback).
  - Highlight the corresponding key edge with a color change while sliding in a direction so the active swipe target is clearly indicated.
- [ ] **2.6 Tests & Verification**
  - **JVM unit tests (`app/src/test`):** `MultiKeyDirectionResolverTest` covers 5-way drag-offset → direction mapping (threshold, cardinal boundaries, out-of-bounds origin-anchored offsets); `KeyboardInputControllerTest` covers `KeyRepeatConfig` repeatable keys and delete acceleration. Remaining: `KeyboardLayoutProvider` invariants (all Phase 1 pages/variants complete, valid key codes, no missing slots).
  - **Compose UI tests (`app/src/androidTest`):** `MultiKeyComponentTest` covers single tap, center Backspace repeat + wobble resilience + fast-delete acceleration, directional Backspace repeat out-of-bounds + stop/commit on direction change, directional `SPACE` repeat with constant count, and gesture cancellation. Remaining: key popup preview visibility and tap/slide visual feedback state.

### Milestone 3: Word Suggestions & User Dictionary (`arch.md` §7–8)
Rewrite the suggestion engine cleanly with Kotlin Coroutines and build a Compose suggestion strip.

- [ ] **3.1 Modern Dictionary & Suggestions Engine**
  - Design a clean Kotlin repository/engine using Coroutines (`Dispatchers.Default` / `Dispatchers.IO`) to load dictionaries, query prefix matches (respecting minimum prefix length / depth and max candidate count), and persist user-added/removed words (replacing legacy `AsyncTask` classes).
- [ ] **3.2 Editor-Type Suggestion Rules & Lifecycle Cleanup**
  - Automatically disable suggestions in `onStartInputView` for passwords, visible passwords, email addresses, and fields flagged with `TYPE_TEXT_FLAG_NO_SUGGESTIONS` or `TYPE_TEXT_FLAG_AUTO_COMPLETE`.
  - Clear composing buffer and suggestions on `onStartInputView`, `onFinishInput`, and `onFinishInputView`.
- [ ] **3.3 Live Composing Buffer & Cursor Re-Composing**
  - Track active composing word (up to 50 characters) via `InputConnection.setComposingText(...)` and commit on space/separator or suggestion selection.
  - Implement `onUpdateSelection` to detect cursor movement back to the end of an existing word and re-activate composing (excluding web edit text fields).
- [ ] **3.4 Compose `SuggestionStrip` UI**
  - Render a Compose suggestion bar directly above `MultikeyKeyboard` inside the same `ComposeView` (hidden when suggestions are disabled or when `viewType == EMOJI`).
  - Tap suggestion → commit word + trailing space.
  - When typed word is not in dictionary → show *"Add new word"* action opening a confirmation dialog to save to user dictionary.
  - Long-press an existing suggestion → open a confirmation dialog to remove it from the dictionary.
  - Support configurable suggestion bar height and font size.
- [ ] **3.5 Tests & Verification**
  - Add `kotlinx-coroutines-test` to `app/build.gradle.kts` (`testImplementation`).
  - **JVM unit tests (`app/src/test`):** Dictionary prefix lookup, min prefix length / max candidate limits, user word add/remove persistence, editor-type auto-disable rules (password, email, `NO_SUGGESTIONS`, `AUTO_COMPLETE`), composing buffer (50-char cap), and cursor re-composing logic (including web edit text exclusion).
  - **Compose UI tests (`app/src/androidTest`):** `SuggestionStrip` tap-to-commit, *"Add new word"* prompt & dialog, long-press remove dialog, and visibility toggling.
  - **Manual IME check:** Password, email, browser/WebView search, and messaging inputs.

### Milestone 4: Compose Emoji Keyboard (`arch.md` §9)
Replace the legacy Emoji view with an all-Compose picker.

- [ ] **4.1 `EmojiKeyboard` Composable**
  - Create `EmojiKeyboard` in `compose/` and switch to it via `uiState.viewType == KeyboardViewType.EMOJI` when `SpecialKeyCodes.EMOJI` (`-105`) is triggered.
  - Hide the suggestion bar while in Emoji view.
- [ ] **4.2 Category Tabs, Grid & Action Bar**
  - Implement emoji category tabs and a scrollable emoji grid sized to one-third of the display height.
  - Add bottom action bar with `ABC` (return to `KeyboardViewType.KEYBOARD`), `Backspace`, `Enter`, and `Settings`.
- [ ] **4.3 Tests & Verification**
  - **Compose UI tests (`app/src/androidTest`):** Switching to `EmojiKeyboard` via Emoji key, hiding `SuggestionStrip` in Emoji view, category tab switching, emoji insertion callback, and returning to letters via `ABC`.

### Milestone 5: Preferences Repository & Live Configuration (`arch.md` §10)
Connect user settings to the Compose IME without deprecated preference APIs.

- [ ] **5.1 Modern Preferences Layer**
  - Introduce a clean Kotlin `KeyboardPreferencesRepository` (using `androidx.preference` / DataStore or modern `SharedPreferences` wrapper, avoiding `android.preference.PreferenceManager`) exposing settings as `Flow` / state.
  - Migrate settings UI (`ImePreferences`) if needed so all preferences remain consistent.
- [ ] **5.2 Wire Preferences to `KeyboardInputMethodService`**
  - Observe preference changes in a lifecycle-aware coroutine scope (cancelled in `onDestroy`).
  - Connect: layout variant, portrait/landscape height, bottom padding, slide sensitivity, key popup toggle, suggestions on/off, suggestion bar height/font size, min prefix length, max candidates, and dictionary reset.
- [ ] **5.3 Tests & Verification**
  - **JVM unit tests (`app/src/test`):** Default preference values, preference update emission via `Flow`, and dictionary reset behavior.
  - **Manual IME check:** Changing settings in `ImePreferences` and verifying live updates in both portrait and landscape orientations.

---

## Phase 2 — 9-Way Gestures, Multi-Language & Accents

Goal: Expand beyond 5-way US English to full 9-way multi-keys and localized layouts (`PL`, `DE`).

### Milestone 6: 9-Way Multi-Key Support (`arch.md` §5 — Phase 2 Scope)
- [ ] **6.1 9-Way Gesture Detection**
  - Extend `MultiKeyComponent` `pointerInput` drag detector to resolve 8 directional sectors (4 cardinal + 4 diagonal) when `directions == MultiKeyDirections.NINE_WAY`.
- [ ] **6.2 9-Way Layouts (Letters & Symbols)**
  - Add `NINE_WAY` definitions to `KeyboardLayoutProvider` for Letters, `SYMBOLS`, and `MORE_SYMBOLS` (leveraging decoupled `KeyboardContent` and `MultiKeyDirections`).
  - Expose 5-way vs 9-way preference controls (including independent configuration for Symbols).
- [ ] **6.3 Tests & Verification**
  - **JVM unit tests (`app/src/test`):** 9-way angle/sector resolution (all 8 directions + center dead-zone + boundary angles) and `KeyboardLayoutProvider` invariants for `NINE_WAY` letters, `SYMBOLS`, and `MORE_SYMBOLS`.
  - **Compose UI tests (`app/src/androidTest`):** `MultiKeyComponent` diagonal drag gestures in `NINE_WAY` mode.

### Milestone 7: Language, Locale & Accents (`arch.md` §6)
- [ ] **7.1 Clean Language & Locale Management**
  - Implement a modern Kotlin language/locale manager supporting **Automatic** (device locale) and manual override (`EN`, `PL`, `DE`), replacing legacy `LanguagesHelper`.
  - Refresh active language on `onCreateInputView` and preference change.
- [ ] **7.2 Polish (`PL`) & German (`DE`) Layouts + Accents Pages**
  - Add `PL` and `DE` letter layouts and `LETTERS_ACCENTS_LOWERCASE` / `LETTERS_ACCENTS_UPPERCASE` pages in `KeyboardLayoutProvider`.
  - Wire `SpecialKeyCodes.ACCENTS` (`-101`) including the Polish preference to either stay on accents or auto-return to standard letters after one character.
- [ ] **7.3 Localized Dictionaries & Polish Accent Matching**
  - Load language-specific dictionaries (`EN`, `PL`, `DE`) in the Coroutines suggestion engine.
  - Support the Polish accent-matching option in suggestion lookup.
- [ ] **7.4 Tests & Verification**
  - **JVM unit tests (`app/src/test`):** Auto vs manual locale resolution (`EN`/`PL`/`DE`), `PL`/`DE` and `LETTERS_ACCENTS_*` layout invariants, Polish stay-on-accents vs auto-return state transitions, and Polish accent-matching dictionary queries.

---

## Phase 3 — Onboarding, Verification & Legacy Cleanup

Goal: Finalize app-level onboarding and remove all deprecated legacy code.

### Milestone 8: Onboarding & Legacy Removal (`arch.md` §11)
- [ ] **8.1 Licence & Terms Onboarding**
  - Ensure first-launch Licence & Terms acceptance is handled cleanly in `ConfigurationActivity` / `About` (outside the IME service).
- [ ] **8.2 Remove Retired Legacy Code**
  - Remove unused legacy Java/Kotlin classes and XML resources once all functionality is migrated and verified:
    - `SoftKeyboard.kt`, `SoftOnKeyboardActionListener.kt`, `SpecialKeysHandler.kt`, `SoftKeyboardHelper.java`, `SoftOnSharedPreferenceChangeListener.kt`
    - `CandidateView.java`, `LatinKeyboardView.java`, `LatinKey.java`, `QuickMenu.java`
    - `keyboards/` legacy XML keyboard wrappers and `regular_*` XML layouts
    - `suggestions/SuggestionsControler.kt`, `SuggestionsHelper.java`
    - `LanguagesHelper.java`, legacy `emoji/` views, and obsolete dialog windows (`LicenceDialogWindow`, etc.)
- [ ] **8.3 Final Regression & End-to-End Verification**
  - Run the full JVM unit test suite (`:app:testDebugUnitTest`) and Compose UI test suite (`:app:connectedDebugAndroidTest`).
  - Perform final manual IME regression pass across input types (plain text, multi-line, password, email, number, phone, web search) in portrait and landscape orientations.
