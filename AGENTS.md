# Agent notes

## Documentation maintenance (MANDATORY)

- **[`docs/spec.md`](file:///d:/android/clickorslidekeyboard/docs/spec.md)** holds the product & business specification of the keyboard.
- **[`docs/arch.md`](file:///d:/android/clickorslidekeyboard/docs/arch.md)** holds **only the current technical architecture** of the application (diagrams, decisions, domain model, component responsibilities, testing strategy, and CI pipeline) — no checklists, task status, or roadmap items.
- **[`docs/development_plan.md`](file:///d:/android/clickorslidekeyboard/docs/development_plan.md)** holds all development tracking, phases, milestones, checklists, and planned work.
- **Rule:** Whenever you make an implementation change or agree on a new product/technical decision with the user, you **must update the relevant doc(s) in the same step**: product changes in `docs/spec.md`, architecture changes in `docs/arch.md`, and task/milestone progress in `docs/development_plan.md`.

## Workflow

- Wait for user review and approval after each sub-step before moving on to the next one.
- **No silent bad practices:** Whenever a step (especially when porting legacy code) would introduce an anti-pattern, deprecated API, memory leak risk, or bad practice, **stop and inform the user first** and ask whether to proceed with it or use a cleaner alternative.
- **Clean code & modern APIs only (`minSdk = 29`):** Never wire `KeyboardInputMethodService` to deprecated Android APIs or poorly designed legacy classes (e.g. `AsyncTask`, `android.preference.PreferenceManager`, `SoftKeyboard` static singletons, `SuggestionsController` / `SuggestionsHelper`, `LanguagesHelper`). Rewrite functionality cleanly in Kotlin using modern APIs (Coroutines, Compose, Android API 29+).
- **No unnecessary / speculative variables (YAGNI & strict encapsulation):** Do not add fields, properties, or placeholder listeners before they are actually used, and always use the narrowest visibility modifier (`private` by default).
- **Clean architecture & no over-engineering:** Keep the architecture clean, simple, and proportional to the problem — avoid unnecessary abstractions, layers, or premature generalizations.
- **Prefer core library APIs:** Prefer calling standard/core library and platform APIs over writing custom code that duplicates them.
- **Post-change quick review:** After each change, run a quick review of the diff and fix any issues with severity **HIGH** and above before reporting back.
- **Post-change simplification pass:** Immediately after each code change, review the diff for opportunities to simplify code and replace custom helpers/logic with standard library, Compose, or Android platform APIs (removing dead code, redundant lambdas, unused parameters, and unnecessary dependencies), and apply those simplifications before reporting back.
- **Descriptive git commits:** When committing changes, always provide a clear, concise title and a meaningful description body summarizing what changed and why.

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
