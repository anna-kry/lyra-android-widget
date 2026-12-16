package com.anna.lyra.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.anna.lyra.data.db.ActivityDao
import com.anna.lyra.data.db.ActivityEntity
import com.anna.lyra.data.db.LyraDatabase
import com.anna.lyra.data.db.ScheduleRuleDao
import com.anna.lyra.data.db.SuggestionDao
import com.anna.lyra.data.db.TagDao
import com.anna.lyra.model.ActivityCategory
import com.anna.lyra.model.ActivitySource
import com.anna.lyra.ui.form.DURATION_FIELD_TAG
import com.anna.lyra.ui.form.TITLE_FIELD_TAG
import com.anna.lyra.ui.theme.LyraTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Тесты переходов между экранами приложения. */
class LyraAppNavigationTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private lateinit var database: LyraDatabase
  private lateinit var dao: ActivityDao
  private lateinit var tagDao: TagDao
  private lateinit var ruleDao: ScheduleRuleDao
  private lateinit var suggestionDao: SuggestionDao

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
    tagDao = database.tagDao()
    ruleDao = database.scheduleRuleDao()
    suggestionDao = database.suggestionDao()

    composeTestRule.setContent { LyraTheme { LyraApp(dao = dao, tagDao = tagDao, ruleDao = ruleDao, suggestionDao = suggestionDao) } }
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun mainScreen_opensSchedule() {
    composeTestRule.onNodeWithText("Расписание").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Расписание").assertExists()
  }

  @Test
  fun systemBack_fromSchedule_returnsToMainScreen() {
    composeTestRule.onNodeWithText("Расписание").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.activity.onBackPressedDispatcher.onBackPressed()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Предложить другую").assertExists()
  }

  @Test
  fun mainScreen_opensCatalog() {
    composeTestRule.onNodeWithText("Каталог").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Каталог активностей").assertExists()
  }

  @Test
  fun catalogItem_opensForm_andCancelReturnsToCatalog() {
    openCatalog()
    composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasText("Размять плечи"))
    composeTestRule.onNodeWithText("Размять плечи").performClick()
    composeTestRule.waitForIdle()

    // Открылась форма редактирования.
    composeTestRule.onNodeWithText("Сохранить").assertExists()

    composeTestRule.onNodeWithText("Отмена").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Каталог активностей").assertExists()
  }

  @Test
  fun systemBack_fromForm_returnsToCatalog() {
    openCatalog()
    composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasText("Размять плечи"))
    composeTestRule.onNodeWithText("Размять плечи").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.activity.onBackPressedDispatcher.onBackPressed()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Каталог активностей").assertExists()
  }

  @Test
  fun systemBack_fromCatalog_returnsToMainScreen() {
    openCatalog()

    composeTestRule.activity.onBackPressedDispatcher.onBackPressed()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Предложить другую").assertExists()
  }

  @Test
  fun createFromCatalog_returnsToCatalogAndShowsNewActivity() {
    openCatalog()

    composeTestRule.onNodeWithText("Создать активность").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag(TITLE_FIELD_TAG).performTextReplacement("Новая активность")
    composeTestRule.onNodeWithTag(DURATION_FIELD_TAG).performTextReplacement("4")
    composeTestRule.onNodeWithText("Сохранить").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule
        .onAllNodesWithText("Каталог активностей")
        .fetchSemanticsNodes()
        .isNotEmpty()
    }

    // Вернулись в каталог, новая активность сразу в нём видна.
    composeTestRule.onNodeWithText("Каталог активностей").assertExists()
    composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasText("Новая активность"))
    composeTestRule.onNodeWithText("Новая активность").assertExists()

    val saved = runBlocking { dao.getAll().first { it.title == "Новая активность" } }
    assertEquals(ActivitySource.USER, saved.source)
  }

  @Test
  fun deleteFromCatalog_removesActivity() {
    val activity =
      ActivityEntity(
        id = 100,
        title = "Моя активность",
        description = "Описание",
        duration = 3,
        category = ActivityCategory.REST,
        source = ActivitySource.USER,
      )
    runBlocking { dao.insert(activity) }

    openCatalog()
    composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasText("Моя активность"))
    composeTestRule.onNodeWithText("Моя активность").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Удалить активность").performClick()
    composeTestRule.onNodeWithText("Удалить активность?").assertExists()
    composeTestRule.onNodeWithText("Удалить").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runBlocking { dao.getById(activity.id) } == null
    }

    // Вернулись в каталог, активности там уже нет.
    composeTestRule.onNodeWithText("Каталог активностей").assertExists()
    assertTrue(
      composeTestRule
        .onAllNodesWithText("Моя активность")
        .fetchSemanticsNodes()
        .isEmpty()
    )
  }

  private fun openCatalog() {
    composeTestRule.onNodeWithText("Каталог").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Каталог активностей").assertExists()
  }
}
