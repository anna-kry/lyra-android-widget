package com.anna.lyra.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.anna.lyra.data.db.ActivityDao
import com.anna.lyra.data.db.ActivityEntity
import com.anna.lyra.data.db.LyraDatabase
import com.anna.lyra.model.ActivityCategory
import com.anna.lyra.model.ActivitySource
import com.anna.lyra.ui.theme.LyraTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** UI tests for [com.anna.lyra.ui.main.MainScreen]. */
class MainScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private lateinit var database: LyraDatabase
  private lateinit var dao: ActivityDao

  @Before
  fun setUp() {
    database =
      Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        LyraDatabase::class.java,
      )
        .addCallback(LyraDatabase.seedCallback())
        .build()
    dao = database.activityDao()

    composeTestRule.setContent {
      LyraTheme {
        MainScreen(onCreateActivity = {}, onEditActivity = {}, onOpenCatalog = {}, dao = dao)
      }
    }
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun suggestion_isDisplayed() {
    waitForSuggestion()
    assertTrue(currentTitle().isNotEmpty())
  }

  @Test
  fun nextSuggestion_showsAnotherActivity() {
    waitForSuggestion()
    val before = currentTitle()

    composeTestRule
      .onNodeWithText(composeTestRule.activity.getString(com.anna.lyra.R.string.main_screen_next_suggestion))
      .performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) { currentTitle() != before }

    assertNotEquals(before, currentTitle())
  }

  @Test
  fun screen_updatesAfterDataChange() {
    waitForSuggestion()

    // Убираем все активности — экран должен остаться пустым.
    runBlocking { dao.getAll().forEach { dao.deleteById(it.id) } }
    composeTestRule.waitUntil(timeoutMillis = 10_000) { currentTitle().isEmpty() }
    assertTrue(currentTitle().isEmpty())

    // Добавляем активность — экран должен показать её без перезапуска.
    runBlocking {
      dao.insert(
        ActivityEntity(
          id = 50,
          title = "Тестовая активность",
          description = "Описание",
          duration = 4,
          category = ActivityCategory.REST,
          source = ActivitySource.USER,
        )
      )
    }
    composeTestRule.waitUntil(timeoutMillis = 10_000) { currentTitle() == "Тестовая активность" }

    assertEquals("Тестовая активность", currentTitle())
  }

  /** Активности читаются из базы асинхронно, поэтому ждём их появления на экране. */
  private fun waitForSuggestion() {
    composeTestRule.waitUntil(timeoutMillis = 10_000) { currentTitle().isNotEmpty() }
  }

  /** Заголовок активности, который сейчас показан на экране. */
  private fun currentTitle(): String =
    composeTestRule
      .onAllNodesWithTag(ACTIVITY_TITLE_TAG)
      .fetchSemanticsNodes()
      .firstOrNull()
      ?.config
      ?.get(SemanticsProperties.Text)
      ?.joinToString("") { it.text }
      .orEmpty()
}
