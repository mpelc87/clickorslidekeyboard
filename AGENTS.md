# Agent notes

## Documentation maintenance (MANDATORY)

- **[`docs/spec.md`](file:///d:/android/clickorslidekeyboard/docs/spec.md)** holds the product & business specification of the keyboard.
- **[`docs/arch.md`](file:///d:/android/clickorslidekeyboard/docs/arch.md)** holds the technical architecture, domain model, decisions, and implementation status.
- **Rule:** Whenever you make an implementation change or agree on a new product/technical decision with the user, you **must update `docs/spec.md` and/or `docs/arch.md` in the same step** so both documents stay accurate and up to date at all times.

## Workflow

- Wait for user review and approval after each sub-step before moving on to the next one.
- **No silent bad practices:** Whenever a step (especially when porting legacy code) would introduce an anti-pattern, deprecated API, memory leak risk, or bad practice, **stop and inform the user first** and ask whether to proceed with it or use a cleaner alternative.
- **Clean code & modern APIs only (`minSdk = 29`):** Never wire `KeyboardInputMethodService` to deprecated Android APIs or poorly designed legacy classes (e.g. `AsyncTask`, `android.preference.PreferenceManager`, `SoftKeyboard` static singletons, `SuggestionsController` / `SuggestionsHelper`, `LanguagesHelper`). Rewrite functionality cleanly in Kotlin using modern APIs (Coroutines, Compose, Android API 29+).
- **No unnecessary / speculative variables (YAGNI & strict encapsulation):** Do not add fields, properties, or placeholder listeners before they are actually used, and always use the narrowest visibility modifier (`private` by default).

## Building from the command line

- Android Studio's bundled JBR is Java 25, and Gradle 8.9 cannot run on it.
- Use the JDK 21 that Android Studio uses for Gradle:
  `C:\Users\mpelc\.gradle\jdks\azul_systems__inc_-21-amd64-windows.2`
- PowerShell example:

  ```powershell
  $env:JAVA_HOME = "C:\Users\mpelc\.gradle\jdks\azul_systems__inc_-21-amd64-windows.2"
  .\gradlew.bat :app:compileDebugKotlin --offline -q
  ```

- Gradle needs a localhost socket for its daemon, so it does not work inside the agent sandbox. Run it with the sandbox bypassed.
