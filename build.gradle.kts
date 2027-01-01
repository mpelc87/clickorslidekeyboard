// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    id("org.sonarqube") version "7.6.0.18749"
}

sonar {
    properties {
        property("sonar.host.url", "https://sonarcloud.io")
        property("sonar.projectKey", System.getenv("SONAR_PROJECT_KEY") ?: "")
        property("sonar.organization", System.getenv("SONAR_ORGANIZATION") ?: "")
        property("sonar.androidLint.reportPaths", "app/build/reports/lint-results-debug.xml")
        property("sonar.junit.reportPaths", "app/build/test-results/testDebugUnitTest")
        // Exclude Android/Compose UI shells covered by instrumented or manual tests rather than JVM unit tests
        property(
            "sonar.coverage.exclusions",
            listOf(
                "**/KeyboardInputMethodService.kt",
                "**/ServiceInputConnectionAdapter.kt",
                "**/MultiKeyComponent.kt",
                "**/MultiKeyKeyboard.kt"
            ).joinToString(",")
        )
        // Only fail on issues introduced in New Code (configured in SonarCloud New Code Definition)
        property("sonar.qualitygate.wait", "true")
        // Exclude retired legacy files scheduled for removal in Milestone 8.2
        property(
            "sonar.exclusions",
            listOf(
                "**/SoftKeyboard.kt",
                "**/SoftOnKeyboardActionListener.kt",
                "**/SpecialKeysHandler.kt",
                "**/SoftKeyboardHelper.java",
                "**/SoftOnSharedPreferenceChangeListener.kt",
                "**/CandidateView.java",
                "**/LatinKeyboardView.java",
                "**/LatinKey.java",
                "**/QuickMenu.java",
                "**/LanguagesHelper.java",
                "**/keyboards/**",
                "**/suggestions/SuggestionsControler.kt",
                "**/suggestions/SuggestionsHelper.java",
                "**/emoji/**",
                "**/LicenceDialogWindow.java",
                "**/TutorialDialogWindow.java",
                "**/AddSuggestionDialogWindow.java",
                "**/RemoveSuggestionDialogWindow.java",
                "**/PreferenceDialogWindowActivity.java"
            ).joinToString(",")
        )
    }
}

project(":app") {
    sonar {
        properties {
            property(
                "sonar.coverage.jacoco.xmlReportPaths",
                "build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml"
            )
        }
    }
}
