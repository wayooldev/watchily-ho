package com.watchily.android

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Instrumentation smoke: MainActivity starts without crashing. */
@RunWith(AndroidJUnit4::class)
class WelcomeScreenSmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunchesWithoutCrash() {
        composeRule.waitForIdle()
        // Branded welcome or Clerk OAuth chrome — either proves the activity mounted.
        try {
            composeRule.onNodeWithText("Bingely", substring = true).assertExists()
        } catch (_: AssertionError) {
            composeRule.onNodeWithText("Google", substring = true, ignoreCase = true).assertExists()
        }
    }
}
