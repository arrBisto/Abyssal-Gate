package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w840dp-h390dp-land")
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `splash to hub to combat canvas and radial hud renders cleanly`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("splash_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("splash_enter_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("enter_gate_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("combat_canvas").assertIsDisplayed()
    composeTestRule.onNodeWithTag("auto_basic_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("skill_btn_basic").assertIsDisplayed()
    composeTestRule.onNodeWithTag("skill_btn_skill_1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("skill_btn_skill_4").assertIsDisplayed()
    composeTestRule.onNodeWithTag("skill_btn_ult").assertIsDisplayed()
    composeTestRule.onNodeWithTag("combat_settings_button").assertIsDisplayed()
  }

  @Test
  fun `shop screen renders anime succubus hostess and relocated sinner meter`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("splash_enter_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("door_shop").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("robyn_speech_text").assertIsDisplayed()
    composeTestRule.onNodeWithTag("sinner_tracker_bar").assertIsDisplayed()
  }
}
