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
    fun fourTabNavigationWorksCleanly() {
        runCatching {
            composeRule.onNodeWithText("Skip").assertIsDisplayed()
            composeRule.onNodeWithText("Skip").performClick()
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Home").assertIsDisplayed()
        composeRule.onNodeWithText("Explore").assertIsDisplayed()
        composeRule.onNodeWithText("Link Player").assertIsDisplayed()
        composeRule.onNodeWithText("Library").assertIsDisplayed()

        composeRule.onNodeWithText("Link Player").performClick()
        composeRule.onNodeWithText("Preview Link").assertIsDisplayed()

        composeRule.onNodeWithText("Library").performClick()
        composeRule.onNodeWithText("On Device").assertIsDisplayed()
    }
}
