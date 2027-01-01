# Technical Architecture (`arch.md`)

## 1. Architecture Overview
The keyboard is an Android `InputMethodService` transitioning from a legacy Android `KeyboardView` / XML implementation (`SoftKeyboard.kt`) to a **Jetpack Compose** implementation rooted in [`KeyboardInputMethodService.kt`](file:///d:/android/clickorslidekeyboard/app/src/main/java/com/gigantbuttonskeyboard/ime/KeyboardInputMethodService.kt). New IME service and logic classes live in `com.gigantbuttonskeyboard.ime`, and Compose UI components live in `com.gigantbuttonskeyboard.compose`, keeping new code separated from the retired legacy classes in the root package.

```mermaid
flowchart TD
    IMS["KeyboardInputMethodService\n(InputMethodService + Lifecycle/SavedState/ViewModel owners)"]
    STATE["uiState: KeyboardUiState\n(Compose mutableStateOf)"]
    CV["ComposeView(this)"]
    MKK["MultikeyKeyboard (Compose)"]
    LP["KeyboardLayoutProvider"]
    MKC["MultiKeyComponent\n(pointerInput gesture detector)"]

    IMS -->|owns & mutates| STATE
    IMS -->|onCreateInputView| CV
    CV -->|reads| STATE
    CV --> MKK
    MKK --> LP
    MKK --> MKC
    MKC -->|onKeyClick / onKeyRepeat| IMS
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
| `SpecialKeyCodes` | Negative/control key codes dispatched through `onKey` | `SHIFT (-1)`, `SYMBOLS (-2)`, `CANCEL (-3)`, `DELETE (-5)`, `ENTER (10)`, `SPACE (32)`, `MODE_CHANGE_TO_LETTERS (-22)`, `ACCENTS (-101)`, `SETTINGS (-103)`, `EMOJI (-105)` |
| `KeyRepeatConfig` | Generic repeat timing constants, repeatable key set (`DELETE`, `SPACE`), and acceleration curve | `INITIAL_DELAY_MS (400)`, `REPEAT_INTERVAL_MS (50)`, `FAST_DELETE_THRESHOLD_MS (2000)`, `isRepeatable(keyCode)`, `repeatCount(keyCode, repeatElapsedMs)` |

---

## 4. Component Responsibilities

- **[`KeyboardInputMethodService.kt`](file:///d:/android/clickorslidekeyboard/app/src/main/java/com/gigantbuttonskeyboard/ime/KeyboardInputMethodService.kt):**
  - Owns `uiState` (`mutableStateOf(KeyboardUiState())`).
  - Handles IME lifecycle callbacks (`onCreate`, `onCreateInputView`, `onStartInputView`, `onUpdateSelection`, `onFinishInputView`, `onFinishInput`, `onDestroy`).
  - Exposes `onKey(primaryCode: Int)` as the single dispatcher for all key actions, replacing `SoftOnKeyboardActionListener`.
  - Interacts with Android's `InputConnection` (committing text, key events, `deleteSurroundingTextInCodePoints`, `performEditorAction`, cursor caps mode).
- **[`KeyboardInputController.kt`](file:///d:/android/clickorslidekeyboard/app/src/main/java/com/gigantbuttonskeyboard/ime/KeyboardInputController.kt):**
  - Pure Kotlin key-handling controller decoupled from `InputMethodService` via `InputConnectionAdapter` (implemented by [`ServiceInputConnectionAdapter.kt`](file:///d:/android/clickorslidekeyboard/app/src/main/java/com/gigantbuttonskeyboard/ime/ServiceInputConnectionAdapter.kt)) for fast JVM unit testing.
  - Handles character entry (`handleCharacter`), backspace/fast-backspace (`handleBackspace`), enter (`handleEnter`), shift/caps-lock (`handleShift` with injectable monotonic clock and `800 ms` double-tap), and post-key capitalization synchronization.
- **[`MultikeyKeyboard.kt`](file:///d:/android/clickorslidekeyboard/app/src/main/java/com/gigantbuttonskeyboard/compose/MultiKeyKeyboard.kt):**
  - Stateless composable rendering the rows and columns of `MultiKeyInfo` for a given `(content, directions)` pair and forwarding `onKeyClick` to the service.
  - Defaults to full width and one-third of the screen height (`LocalConfiguration.current.screenHeightDp / 3f`) so it sizes properly inside `InputMethodService`'s `WRAP_CONTENT` input frame.
- **[`MultiKeyComponent.kt`](file:///d:/android/clickorslidekeyboard/app/src/main/java/com/gigantbuttonskeyboard/compose/MultiKeyComponent.kt):**
  - Renders the 3×3 sub-grid of icons for one Multi-key and runs the `pointerInput` tap/drag gesture detector.
  - Tracks pointer offset relative to the initial `down` position so direction resolution remains anchored to the originally touched key even if the finger moves outside the key or keyboard bounds.
  - Evaluates the active target slot dynamically via `resolveMultiKeyCode` (in [`MultiKeyDirectionResolver.kt`](file:///d:/android/clickorslidekeyboard/app/src/main/java/com/gigantbuttonskeyboard/compose/MultiKeyDirectionResolver.kt)) during press/drag so generic key repeat (`KeyRepeatConfig`, e.g., `DELETE` with fast-delete acceleration and `SPACE`) works for both center and non-center slots, continues while out of bounds if the direction still points to that key, and stops/switches when dragged to a different slot.
- **[`KeyboardLayoutProvider.kt`](file:///d:/android/clickorslidekeyboard/app/src/main/java/com/gigantbuttonskeyboard/compose/KeyboardLayoutProvider.kt):**
  - Maps `(content: KeyboardContent, directions: MultiKeyDirections)` (and later language/layout variant) to the 2D list of `MultiKeyInfo`.

---

## 5. Testing Strategy

Tests are written incrementally alongside each milestone rather than deferred to the end:

1. **JVM Unit Tests (`app/src/test`) — Primary Safety Net:**
   - Keep business logic (shift/caps-lock state machine with injectable clock, editor-type & suggestion-eligibility rules, 5-way/9-way gesture direction mapping, layout invariants, composing buffer & re-composing, Coroutines dictionary engine, locale/preference logic) in pure Kotlin helpers/controllers decoupled from `InputMethodService`.
   - Run fast locally with `.\gradlew.bat :app:testDebugUnitTest` (using `junit` and `kotlinx-coroutines-test` once coroutines-based components are added).
2. **Compose UI Tests (`app/src/androidTest`):**
   - Use `androidx.compose.ui:ui-test-junit4` to verify `MultiKeyComponent` tap/drag gestures, key popup preview, Backspace hold-to-repeat / fast-backspace, `SuggestionStrip` interactions, and `EmojiKeyboard` navigation.
3. **Manual IME Verification:**
   - Validate real `InputConnection` edge cases on a device/emulator across host apps (plain text, multi-line, password, email, numeric/phone, browser/WebView search) in portrait and landscape orientations.

---

## 6. CI Pipeline (GitHub Actions + SonarCloud)

- Workflow: [`.github/workflows/ci.yml`](file:///d:/android/clickorslidekeyboard/.github/workflows/ci.yml)
- Triggers on `push` to `main`/`master` and on `pull_request`.
- Runs: `:app:assembleDebug`, `:app:jacocoTestReport` (which runs `:app:testDebugUnitTest` and generates JaCoCo XML coverage at `app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml`), `:app:lintDebug`, and `sonar` (SonarCloud analysis via `org.sonarqube` Gradle plugin).
- **Coverage reporting:** `build.gradle.kts` scopes `sonar.coverage.jacoco.xmlReportPaths` to `project(":app")` so SonarCloud maps coverage accurately against `:app` sources. `sonar.coverage.exclusions` excludes thin Android/Compose UI shells (`KeyboardInputMethodService.kt`, `ServiceInputConnectionAdapter.kt`, `MultiKeyComponent.kt`, `MultiKeyKeyboard.kt`) that are verified via `androidTest` or manual device testing rather than JVM unit tests, keeping coverage enforcement focused on pure Kotlin logic and state models.
- **New Code only:** Uses `fetch-depth: 0` for accurate Git blame and relies on SonarCloud's **New Code Definition** (e.g., *Previous version* or *Reference branch*) with the default *Sonar way* Quality Gate so existing legacy code does not fail CI — only newly added or modified code is gated.
- **Legacy exclusions:** `sonar.exclusions` in [`build.gradle.kts`](file:///d:/android/clickorslidekeyboard/build.gradle.kts) excludes retired legacy files scheduled for removal in Milestone 8.2 so they do not clutter SonarCloud's *Overall Code* issues.
