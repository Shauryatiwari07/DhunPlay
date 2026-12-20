package com.dhunplay.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DhunPlayNavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun onboardingOrHomeLaunchesCleanly() {
        // Either Onboarding ("Skip") or Home ("DhunPlay") should be displayed on cold launch.
        val hasOnboarding = runCatching {
            composeRule.onNodeWithText("Skip").assertIsDisplayed()
            composeRule.onNodeWithText("Skip").performClick()
        }.isSuccess

        composeRule.waitForIdle()
        composeRule.onNodeWithText("DhunPlay").assertIsDisplayed()

        if (hasOnboarding) {
            composeRule.onNodeWithText("Universal").performClick()
            composeRule.onNodeWithText("Universal Link Player").assertIsDisplayed()
        }
    }
}
