# Product Specification (`spec.md`)

## 1. Product Overview
**Click or Slide Keyboard (Gigant Buttons Keyboard)** is an Android software keyboard built around oversized multi-character keys. Instead of tapping tiny keys, users either **tap** a large button for its center character/action or **slide** in a direction from the button to pick one of the surrounding characters/actions.

---

## 2. Core Decisions & Product Scope

### 2.1 Multi-Keys Only
- The legacy **Regular** (small standard QWERTY buttons) layout is **retired and removed**.
- The keyboard exclusively uses **Multi-keys** (tap for center, slide for directional characters/actions).
- The legacy **"Change Layout" button** (which toggled between Regular and Multi-key layouts) is **removed**.

### 2.2 Multi-Key Interaction (5-Way & 9-Way)
- Each Multi-key supports one of two directional configurations:
  - **5-Way:** 1 center option (tap) + 4 cardinal swipe directions (Up, Down, Left, Right).
  - **9-Way:** 1 center option (tap) + 4 cardinal swipe directions + 4 diagonal swipe directions (Up-Left, Up-Right, Down-Left, Down-Right).
- **Decoupled Content and Directions:** The number of swipe directions (5-way vs 9-way) is independent of the character page being shown. In particular, users will be able to configure **Symbols** (as well as letters) to use 9-way Multi-keys.
- **Origin-Anchored Direction Tracking:** Once a Multi-key is pressed, the chosen character or action is determined solely by the pointer's current direction relative to the initial touch point — whether the finger stays inside the key, moves outside the key, or moves outside the keyboard area (e.g., upward into the host app view). If the user changes drag direction while outside the key, the new direction selects the corresponding character/action for the **originally touched key**. Releasing the finger commits the currently targeted slot.

### 2.3 Rollout Phasing
1. **Phase 1 (Current):** US English 5-way keyboard (Lowercase, Uppercase, Symbols, More Symbols).
2. **Phase 2 (Later):** 9-way gesture detection, Polish (`PL`) and German (`DE`) language layouts, and accented letter views (`LETTERS_ACCENTS_*`).

---

## 3. Functional Features

### 3.1 Keyboard Content Pages
The keyboard displays one of the following character/action pages at a time:
- **Letters Lowercase (`LETTERS_LOWERCASE`)**
- **Letters Uppercase (`LETTERS_UPPERCASE`)**
- **Letters Accents Lowercase (`LETTERS_ACCENTS_LOWERCASE`)** — *Phase 2 (e.g., Polish diacritics)*
- **Letters Accents Uppercase (`LETTERS_ACCENTS_UPPERCASE`)** — *Phase 2*
- **Symbols (`SYMBOLS`)** — numbers and common punctuation/operators
- **More Symbols (`MORE_SYMBOLS`)** — extended punctuation/symbols page

### 3.2 Typing & Special Keys
- **Character entry:** Tapping or sliding on a multi-key enters the selected letter, number, or symbol.
- **Tap & slide visual feedback:** Tapping a multi-key plays a press animation on the button, and sliding highlights the corresponding key edge with a color change to indicate the active direction.
- **Shift / Caps Lock:**
  - Single tap toggles shift for the next letter (or follows automatic cursor capitalization from the target text field).
  - Double-tap within 800 ms toggles **Caps Lock**.
- **Repeatable keys (Backspace, Space, etc.):**
  - Single tap (or short directional swipe) triggers the action once.
  - **Center or Directional hold:** Holding a repeatable key — whether it is in the **center** slot (long press) or in a **directional** slot (drag toward it and hold) — repeats the action (400 ms initial delay, 50 ms interval) until released. **Backspace** additionally accelerates after 2 seconds into **fast backspace** (deleting multiple characters per tick).
  - **Direction changes & out-of-bounds dragging:** Repeat continues as long as the active drag direction still points to that repeatable key — even if the finger moves outside the Multi-key or keyboard bounds. Dragging away to a different direction stops repeat immediately (and starts repeat if the new slot is also repeatable, or commits the new slot on release).
- **Enter:** Performs the editor action (Search, Send, Go, Next, Done) on single-line fields, or inserts a newline (`\n`) on multi-line fields.
- **Space & Word Separators:** Commits the currently composed word and inserts the separator.
- **Mode Switches:**
  - Switch between Letters and Symbols (`123` / `ABC`).
  - Switch to More Symbols.
  - Toggle Accents view (with an option in Polish to either stay on accents or auto-return after one character).
  - Switch to the Emoji picker and back.
- **Settings shortcut:** Opens the keyboard's `ImePreferences` screen directly from the keyboard.

### 3.3 Context-Aware Input Field Behavior
- Automatically starts on the **Symbols/Number** page for numeric, phone, and date/time fields.
- Automatically starts on the **Letters** page for text fields and synchronizes shift state with the cursor's capitalization mode.
- Disables word suggestions automatically for passwords, visible passwords, email addresses, and fields flagged with `NO_SUGGESTIONS` or `AUTO_COMPLETE`.

### 3.4 Word Suggestions & User Dictionary
- **Suggestion Bar:** Displayed directly above the keyboard keys (hidden when suggestions are disabled or when viewing Emojis).
- **Live Composing & Re-composing:**
  - Shows word completion suggestions as the user types (up to 50 characters composing length).
  - Moving the cursor back to the end of an existing word re-activates composing for that word (except in web edit text fields).
- **Selecting a Suggestion:** Tapping a suggestion commits the word followed by a space.
- **Adding Words:** When a typed word is not in the dictionary, the suggestion bar offers an *"Add new word"* action that opens a confirmation dialog and saves the word to the user dictionary.
- **Removing Words:** Long-pressing an existing suggestion opens a confirmation dialog to remove it from the dictionary.

### 3.5 Emoji Keyboard
- Dedicated Emoji view replacing the key grid when the Emoji key is triggered.
- Provides category tabs, a scrollable grid of emojis (sized to one-third of the display height), and a bottom action bar (`ABC` to return to letters, `Backspace`, `Enter`, `Settings`).

### 3.6 Customization & Preferences
- **Language selection:** Automatic (follows device language) or manual override (`EN`, `PL`, `DE`).
- **Multi-key layout variants:** Choice of button arrangements (e.g., QWERTY-like, 3x4, Old 3x4) and 5-way vs 9-way configurations.
- **Sizing & Sensitivity:** Configurable portrait/landscape keyboard height, bottom padding, slide sensitivity threshold, key popup preview, and suggestion bar height/font size.
- **Dictionary management:** Toggle suggestions on/off, minimum prefix length (depth), maximum candidates count, Polish accent matching, and dictionary reset options.
- **Licence & Terms:** Handled in the app's launcher/configuration (`ConfigurationActivity` / `About`) screen on first launch rather than inside the keyboard service itself (deferred outside the IME service migration).
