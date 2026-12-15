package com.anna.lyra.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.anna.lyra.ui.theme.LyraTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** UI tests for [com.anna.lyra.ui.main.MainScreen]. */
class MainScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Before
  fun setup() {
    composeTestRule.setContent { LyraTheme { MainScreen() } }
  }

  @Test
  fun appName_isDisplayed() {
    composeTestRule.onNodeWithText("Lyra").assertIsDisplayed()
  }
}
