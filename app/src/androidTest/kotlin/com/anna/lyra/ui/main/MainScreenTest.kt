package com.anna.lyra.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.anna.lyra.R
import com.anna.lyra.data.ActivityCatalog
import com.anna.lyra.ui.theme.LyraTheme
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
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
  fun suggestion_isDisplayed() {
    assertTrue(displayedTitles().isNotEmpty())
  }

  @Test
  fun nextSuggestion_showsAnotherActivity() {
    val before = displayedTitles().single()

    composeTestRule
      .onNodeWithText(composeTestRule.activity.getString(R.string.main_screen_next_suggestion))
      .performClick()
    composeTestRule.waitForIdle()

    assertNotEquals(before, displayedTitles().single())
  }

  /** Названия активностей, которые сейчас видны на экране. */
  private fun displayedTitles(): List<String> =
    ActivityCatalog.activities
      .map { it.title }
      .filter { title ->
        composeTestRule.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
      }
}
