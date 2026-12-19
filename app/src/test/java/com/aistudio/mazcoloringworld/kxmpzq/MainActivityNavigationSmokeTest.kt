package com.aistudio.mazcoloringworld.kxmpzq

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h600dp-land")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityNavigationSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `navigating from MainActivity to Gallery and ColoringScreen works without owner crash`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_gallery_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Gallery uses rememberLauncherForActivityResult via LocalActivityResultRegistryOwner
        composeRule.onNodeWithTag("gallery_empty_cta").assertIsDisplayed()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        // Navigate Home -> Categories -> CategoryPages -> ColoringScreen
        composeRule.onNodeWithTag("home_start_coloring_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("category_card_animals").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("page_card_butterfly").performClick()
        composeRule.waitForIdle()

        // ColoringScreen uses rememberLauncherForActivityResult via LocalActivityResultRegistryOwner
        composeRule.onNodeWithTag("tool_fill").assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("coloring_canvas"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("coloring_canvas").assertIsDisplayed()
    }
}
