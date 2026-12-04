package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Masala Store", appName)
  }

  @Test
  fun `masala store homepage loads automatically with sections and bottom nav`() {
    composeTestRule.onAllNodesWithText("MASALA STORE").onFirst().assertIsDisplayed()
    composeTestRule.onNodeWithTag("search_bar_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("shop_now_button").assertIsDisplayed()
    composeTestRule.onNodeWithText("Spice Categories").assertIsDisplayed()

    composeTestRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasText("Hot Deals"))
    composeTestRule.onNodeWithText("Hot Deals").assertIsDisplayed()

    composeTestRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasText("Best Selling Products"))
    composeTestRule.onNodeWithText("Best Selling Products").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_home").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_categories").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_wishlist").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_cart").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_profile").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_categories").performClick()
    composeTestRule.onNodeWithText("Browse All 12 Spice Categories").assertIsDisplayed()
  }
}
