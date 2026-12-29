# Technical Architecture (`arch.md`)

## 1. Architecture Overview
The keyboard is an Android `InputMethodService` transitioning from a legacy Android `KeyboardView` / XML implementation (`SoftKeyboard.kt`) to a **Jetpack Compose** implementation rooted in [`KeyboardInputMethodService.kt`](file:///d:/android/clickorslidekeyboard/app/src/main/java/com/gigantbuttonskeyboard/ime/KeyboardInputMethodService.kt). New IME service and logic classes live in `com.gigantbuttonskeyboard.ime`, and Compose UI components live in `com.gigantbuttonskeyboard.compose`, keeping new code separated from the retired legacy classes in the root package.

```mermaid
flowchart TD
    IMS["KeyboardInputMethodService\n(InputMethodService + Lifecycle/SavedState/ViewModel owners)"]
    STATE["uiState: KeyboardUiState\n(Compose mutableStateOf)"]
    CV["ComposeView(this)"]
    SUG["SuggestionStrip (Compose)\n[planned]"]
    MKK["MultikeyKeyboard (Compose)"]
    EMO["EmojiKeyboard (Compose)\n[planned]"]
    LP["KeyboardLayoutProvider"]
    MKC["MultiKeyComponent\n(pointerInput gesture detector)"]

    IMS -->|owns & mutates| STATE
    IMS -->|onCreateInputView| CV
    CV -->|reads| STATE
    CV --> SUG
    CV -->|viewType == KEYBOARD| MKK
    CV -->|viewType == EMOJI| EMO
    MKK --> LP
    MKK --> MKC
    MKC -->|onKeyClick = ::onKey| IMS
```

---

## 2. Key Architectural Decisions

1. **Single IME Service in Manifest:**
   - [`AndroidManifest.xml`](file:///d:/android/clickorslidekeyboard/app/src/main/AndroidManifest.xml) registers `.ime.KeyboardInputMethodService` in place of the legacy `SoftKeyboard`.
2. **Compose in `InputMethodService`:**
   - `InputMethodService` does not inherit from `ComponentActivity`, so `KeyboardInputMethodService` directly implements `LifecycleOwner`, `ViewModelStoreOwner`, and `SavedStateRegistryOwner` and attaches them to `window.window.decorView` via `setViewTree*Owner` before creating the `ComposeView`.
   - `ComposeView` is instantiated with the service context (`ComposeView(this)`), **not** `baseContext`, so IME theme, resources, and runtime locale changes resolve properly.
   - Lifecycle mapping:
     - `onCreate` → `performRestore(null)` + `ON_CREATE`
     - `onStartInputView` → `ON_RESUME`
     - `onFinishInputView` → `ON_PAUSE`
     - `onDestroy` → `ON_DESTROY` + `viewModelStore.clear()`
3. **All-Compose UI (No Legacy `CandidateView` or `Emoji` View):**
   - **Suggestions bar:** Rendered as a Compose strip directly above the keys inside the same `ComposeView` (do not override `onCreateCandidatesView`).
   - **Emoji picker:** Rewritten in Compose (`EmojiKeyboard`) and switched via `uiState.viewType` (`KEYBOARD` vs `EMOJI`) rather than calling `setInputView()`.
4. **Decoupled Content vs. Swipe Directions:**
   - **What is displayed** (`KeyboardContent`) is separated from **how many directions each button detects** (`MultiKeyDirections`).
   - Neither is inferred from the other so that any content page (including `SYMBOLS` and `MORE_SYMBOLS`) can be configured as either `FIVE_WAY` or `NINE_WAY`.
5. **Legacy Regular Mode & Change-Layout Key Removed:**
   - `KeyboardModes.REGULAR`, `CHANGE_KEYBOARDS_LAYOUT` (`-102` / `-104`), and all `regular_*` XML keyboard definitions are deprecated and omitted from the new service.
6. **Phased Implementation:**
   - **Phase 1:** 5-way US keyboard (`FIVE_WAY`) end-to-end.
   - **Phase 2:** 9-way diagonal gesture resolution (`NINE_WAY`), Polish/German layouts, and `LETTERS_ACCENTS_*`.
7. **No Static Service Singleton:**
   - Unlike legacy `SoftKeyboard.softKeyboard`, `KeyboardInputMethodService` does not expose a static service instance in a companion object (avoiding memory leaks and global coupling).
8. **`minSdk = 29` & Clean Rewrite Over Legacy Wiring:**
   - The app targets `minSdk = 29` (Android 10+).
   - `KeyboardInputMethodService` is not wired to deprecated APIs or poorly designed legacy classes (`AsyncTask`-based `SuggestionsController`/`SuggestionsHelper`, `LanguagesHelper`, `android.preference.PreferenceManager`, etc.). All subsystems (suggestions, language/locale, preferences) are rewritten cleanly in Kotlin with modern APIs and coroutines.
9. **Explicitly Disable Cleartext Traffic:**
   - [`AndroidManifest.xml`](file:///d:/android/clickorslidekeyboard/app/src/main/AndroidManifest.xml) sets `android:usesCleartextTraffic="false"` on `<application>` to satisfy static security analysis (SonarCloud) explicitly, matching the Android 9+ runtime default.

---

## 3. Domain & State Model ([`KeyboardModels.kt`](file:///d:/android/clickorslidekeyboard/app/src/main/java/com/gigantbuttonskeyboard/compose/KeyboardModels.kt))

| Type | Purpose | Values / Fields |
|---|---|---|
| `KeyboardContent` | Active character/symbol page | `LETTERS_LOWERCASE`, `LETTERS_UPPERCASE`, `LETTERS_ACCENTS_LOWERCASE`, `LETTERS_ACCENTS_UPPERCASE`, `SYMBOLS`, `MORE_SYMBOLS` |
| `MultiKeyDirections` | Number of tap/swipe slots per Multi-key | `FIVE_WAY` (center + 4 cardinal), `NINE_WAY` (center + 4 cardinal + 4 diagonal) |
| `KeyboardViewType` | Top-level screen inside the IME window | `KEYBOARD`, `EMOJI` |
| `KeyboardUiState` | Single hoisted UI state observed by Compose | `content`, `directions`, `isCapsLock`, `viewType`, `suggestionsOn`, `suggestions` |
| `KeyInfo` | Single character/action slot inside a Multi-key | `drawableId: Int`, `keyCode: Int`, `contentDescription: String?` |
| `MultiKeyInfo` | 3×3 grid of `KeyInfo` representing one Multi-key | `keys: List<List<KeyInfo>>` |
| `SpecialKeyCodes` | Negative/control key codes dispatched through `onKey` | `SHIFT (-1)`, `SYMBOLS (-2)`, `CANCEL (-3)`, `DELETE (-5)`, `ENTER (10)`, `SPACE (32)`, `MODE_CHANGE_TO_LETTERS (-22)`, `ACCENTS (-101)`, `SETTINGS (-103)`, `EMOJI (-105)` *(note: `CHANGE_LAYOUT (-102)` is scheduled for removal)* |
| `BackspaceRepeatConfig` | Repeat timing constants & acceleration curve for Backspace hold | `INITIAL_DELAY_MS (400)`, `REPEAT_INTERVAL_MS (50)`, `FAST_THRESHOLD_MS (2000)`, `deleteCount(repeatElapsedMs)` |

---

## 4. Component Responsibilities

- **[`KeyboardInputMethodService.kt`](file:///d:/android/clickorslidekeyboard/app/src/main/java/com/gigantbuttonskeyboard/ime/KeyboardInputMethodService.kt):**
  - Owns `uiState` (`mutableStateOf(KeyboardUiState())`).
  - Handles IME lifecycle callbacks (`onCreate`, `onCreateInputView`, `onStartInputView`, `onUpdateSelection`, `onFinishInputView`, `onFinishInput`, `onDestroy`).
  - Exposes `onKey(primaryCode: Int)` as the single dispatcher for all key actions, replacing `SoftOnKeyboardActionListener`.
  - Interacts with Android's `InputConnection` (composing text, committing text, key events, cursor caps mode, extracted text).
  - Coordinates suggestions engine, preferences repository, and language/locale setup (to be added in Sections 6, 7, and 10).
- **[`KeyboardInputController.kt`](file:///d:/android/clickorslidekeyboard/app/src/main/java/com/gigantbuttonskeyboard/ime/KeyboardInputController.kt):**
  - Pure Kotlin key-handling controller decoupled from `InputMethodService` via `InputConnectionAdapter` for fast JVM unit testing.
  - Currently handles character entry (`handleCharacter`), backspace/fast-backspace (`handleBackspace`), and post-key capitalization synchronization.
- **[`MultikeyKeyboard.kt`](file:///d:/android/clickorslidekeyboard/app/src/main/java/com/gigantbuttonskeyboard/compose/MultiKeyKeyboard.kt):**
  - Stateless composable rendering the rows and columns of `MultiKeyInfo` for a given `(content, directions)` pair and forwarding `onKeyClick` to the service.
  - Defaults to full width and one-third of the screen height (`LocalConfiguration.current.screenHeightDp / 3f`) so it sizes properly inside `InputMethodService`'s `WRAP_CONTENT` input frame.
- **[`MultiKeyComponent.kt`](file:///d:/android/clickorslidekeyboard/app/src/main/java/com/gigantbuttonskeyboard/compose/MultiKeyComponent.kt):**
  - Renders the 3×3 sub-grid of icons for one Multi-key and runs the `pointerInput` tap/drag gesture detector.
- **[`KeyboardLayoutProvider.kt`](file:///d:/android/clickorslidekeyboard/app/src/main/java/com/gigantbuttonskeyboard/compose/KeyboardLayoutProvider.kt):**
  - Maps `(content: KeyboardContent, directions: MultiKeyDirections)` (and later language/layout variant) to the 2D list of `MultiKeyInfo`.

---

## 5. Implementation Status

- [x] **0.1** Compose `LifecycleOwner`, `ViewModelStoreOwner`, and `SavedStateRegistryOwner` in `KeyboardInputMethodService`.
- [x] **0.2** Instantiate `ComposeView(this)` with the service context.
- [x] **0.3** Register `.KeyboardInputMethodService` in `AndroidManifest.xml`.
- [x] **0.4** Hoisted `KeyboardUiState` with decoupled `KeyboardContent` and `MultiKeyDirections`.
- [x] **0.5** Single `onKey(primaryCode: Int)` dispatcher wired to `MultikeyKeyboard`.
- [x] **1** Service lifecycle
  - [x] **1.1** `onCreate`: lifecycle & saved-state initialization only *(suggestions init moved to Section 7; preferences listener moved to Section 10)*.
  - [x] ~~**1.2** App version check and dictionary clean-up~~ *(dropped — obsolete legacy migration)*
  - [x] ~~**1.3** Licence acceptance check~~ *(moved to Section 11: `ConfigurationActivity` / `About` onboarding)*
  - [x] **1.4** `onCreateInputView`: reset `uiState` to `LETTERS_LOWERCASE` and `KEYBOARD` view type *(language refresh moved to Section 6)*.
  - [x] **1.5** `onStartInputView`: reset `viewType` to `KEYBOARD` and choose initial `KeyboardContent` from `editorInfo.inputType` (`SYMBOLS` for number/phone/datetime, `LETTERS_UPPERCASE` / `LETTERS_LOWERCASE` based on `isCapsLock` and cursor caps mode) *(composing/suggestions reset moved to Section 7)*.
  - [x] ~~**1.6** `onFinishInput` / `onFinishInputView` suggestion cleanup~~ *(moved to Section 7)*
  - [x] ~~**1.7** `onDestroy` unregister preference listener~~ *(moved to Section 10)*
  - [x] ~~**1.8** `onComputeInsets`~~ *(dropped — unnecessary without separate `CandidateView`; `super.onComputeInsets` already aligns content & visible insets for our single `ComposeView`)*
- [x] ~~**2** Editor-type configuration (`configureForText`)~~ *(reorganized: Enter single-line/multi-line check moved to Section 3.3; password/email/no-suggestions rules moved to Section 7)*
- [ ] **3** Key handling
  - [x] **3.1** Character entry & shift sync (`handleCharacter` via `KeyboardInputController` / `InputConnectionAdapter`)
  - [x] **3.2** Backspace + Compose long-press repeat & fast-backspace (`handleBackspace` via `KeyboardInputController`, `400 ms` initial delay, `50 ms` repeat interval, multi-code-point acceleration after `2 s`)
  - [ ] **3.3** Enter (`handleEnter` — action vs `\n` from `currentInputEditorInfo`)
  - [ ] **3.4** Shift & Caps Lock (`handleShift` + 800 ms double-tap)
  - [ ] **3.5** Mode & action keys (`SYMBOLS`, `MODE_CHANGE_TO_LETTERS`, `CANCEL`, `SETTINGS`) + remove `CHANGE_LAYOUT`
- [ ] **4** Shift / Caps Lock & auto-capitalization *(integrated with 1.5, 3.1, 3.4)*
- [ ] **5** Layouts & Multi-key UI (`MORE_SYMBOLS`, layout variants, sizing/sensitivity/popup, tap animation & slide edge-highlight feedback; Phase 2: `NINE_WAY` & `PL`/`DE` accents)
- [ ] **6** Language & locale management *(Phase 2)*
- [ ] **7–8** Compose Suggestion strip, Coroutines dictionary engine, editor suggestion rules, composing buffer, cursor tracking & re-composing
- [ ] **9** Compose Emoji keyboard
- [ ] **10** Preferences repository & change handling
- [ ] **11** App onboarding (licence/terms in `ConfigurationActivity` / `About`) & legacy cleanup

---

## 6. Testing Strategy

Tests are written incrementally alongside each milestone rather than deferred to the end:

1. **JVM Unit Tests (`app/src/test`) — Primary Safety Net:**
   - Keep business logic (shift/caps-lock state machine with injectable clock, editor-type & suggestion-eligibility rules, 5-way/9-way gesture direction mapping, layout invariants, composing buffer & re-composing, Coroutines dictionary engine, locale/preference logic) in pure Kotlin helpers/controllers decoupled from `InputMethodService`.
   - Run fast locally with `.\gradlew.bat :app:testDebugUnitTest` (using `junit` and `kotlinx-coroutines-test` once coroutines-based components are added).
2. **Compose UI Tests (`app/src/androidTest`):**
   - Use `androidx.compose.ui:ui-test-junit4` to verify `MultiKeyComponent` tap/drag gestures, key popup preview, Backspace hold-to-repeat / fast-backspace, `SuggestionStrip` interactions, and `EmojiKeyboard` navigation.
3. **Manual IME Verification:**
   - Validate real `InputConnection` edge cases on a device/emulator across host apps (plain text, multi-line, password, email, numeric/phone, browser/WebView search) in portrait and landscape orientations.

---

## 7. CI Pipeline (GitHub Actions + SonarCloud)

- Workflow: [`.github/workflows/ci.yml`](file:///d:/android/clickorslidekeyboard/.github/workflows/ci.yml)
- Triggers on `push` to `main`/`master` and on `pull_request`.
- Runs: `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug`, and `sonar` (SonarCloud analysis via `org.sonarqube` Gradle plugin).
- **New Code only:** Uses `fetch-depth: 0` for accurate Git blame and relies on SonarCloud's **New Code Definition** (e.g., *Previous version* or *Reference branch*) with the default *Sonar way* Quality Gate so existing legacy code does not fail CI — only newly added or modified code is gated.
- **Legacy exclusions:** `sonar.exclusions` in [`build.gradle.kts`](file:///d:/android/clickorslidekeyboard/build.gradle.kts) excludes retired legacy files scheduled for removal in Milestone 8.2 so they do not clutter SonarCloud's *Overall Code* issues.
