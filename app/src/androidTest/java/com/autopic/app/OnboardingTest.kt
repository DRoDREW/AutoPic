package com.autopic.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.activity.ComponentActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OnboardingTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun continuingFromOnboardingPersistsAndOpensLibrary() {
        val repository = FakeAppPreferencesRepository()

        composeRule.setContent {
            AutoPicRoot(preferencesRepository = repository)
        }

        composeRule.onNodeWithTag("onboarding_screen").assertExists()
        composeRule.onNodeWithTag("onboarding_continue").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            repository.preferences.value.onboardingComplete
        }
        composeRule.onNodeWithTag("onboarding_screen").assertDoesNotExist()
        composeRule.onNodeWithTag("library_screen").assertExists()
    }

    private class FakeAppPreferencesRepository : AppPreferencesRepository {
        private val mutablePreferences = MutableStateFlow(AppPreferences())

        override val preferences: StateFlow<AppPreferences> = mutablePreferences.asStateFlow()

        override suspend fun completeOnboarding() {
            mutablePreferences.value = mutablePreferences.value.copy(onboardingComplete = true)
        }

        override suspend fun setDarkThemeEnabled(enabled: Boolean) {
            mutablePreferences.value = mutablePreferences.value.copy(darkThemeEnabled = enabled)
        }
    }
}
