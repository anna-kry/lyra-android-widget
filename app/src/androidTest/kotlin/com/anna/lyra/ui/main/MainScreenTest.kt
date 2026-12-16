package com.anna.lyra.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.anna.lyra.data.db.ActivityDao
import com.anna.lyra.data.db.ActivityEntity
import com.anna.lyra.data.db.ActivityTagCrossRef
import com.anna.lyra.data.db.LyraDatabase
import com.anna.lyra.data.db.ScheduleRuleDao
import com.anna.lyra.data.db.ScheduleRuleEntity
import com.anna.lyra.data.db.SuggestionDao
import com.anna.lyra.data.db.TagDao
import com.anna.lyra.data.db.TagEntity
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

    composeTestRule.setContent {
      LyraTheme {
        MainScreen(
          onCreateActivity = {},
          onEditActivity = {},
          onOpenCatalog = {},
          onOpenSchedule = {},
          dao = dao,
          ruleDao = ruleDao,
          suggestionDao = suggestionDao,
        )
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

  @Test
  fun scheduleMode_showsOnlyActivitiesWithActiveRule() {
    val activityId = insertActivityWithTag("Дом")
    insertRule(tagId = runBlocking { tagDao.getAll().first { it.name == "Дом" } }.id, allDay = true)

    composeTestRule.onNodeWithTag(ONLY_SCHEDULED_TAG).performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) { currentTitle() == "Активность по расписанию" }

    assertEquals("Активность по расписанию", currentTitle())
    assertTrue(activityId > 0)
  }

  @Test
  fun scheduleMode_withoutActiveRule_showsEmptyState() {
    val activityId = insertActivityWithTag("Дом")
    insertRule(tagId = runBlocking { tagDao.getAll().first { it.name == "Дом" } }.id, allDay = false)

    composeTestRule.onNodeWithTag(ONLY_SCHEDULED_TAG).performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule
        .onAllNodesWithText("Сейчас нет подходящих активностей")
        .fetchSemanticsNodes()
        .isNotEmpty()
    }

    assertTrue(currentTitle().isEmpty())
    assertTrue(activityId > 0)
  }

  @Test
  fun scheduleMode_off_showsAllActivities() {
    val activityId = insertActivityWithTag("Дом")

    // Без действующих правил в режиме «только по расписанию» показывать нечего.
    composeTestRule.onNodeWithTag(ONLY_SCHEDULED_TAG).performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule
        .onAllNodesWithText("Сейчас нет подходящих активностей")
        .fetchSemanticsNodes()
        .isNotEmpty()
    }

    // Выключаем режим — снова доступны все активности.
    composeTestRule.onNodeWithTag(ONLY_SCHEDULED_TAG).performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) { currentTitle().isNotEmpty() }

    assertTrue(activityId > 0)
    assertTrue(currentTitle().isNotEmpty())
  }

  /** Активность с одним указанным тегом. */
  private fun insertActivityWithTag(tagName: String): Int {
    val tagId =
      runBlocking {
        tagDao.getAll().firstOrNull { it.name == tagName }?.id
          ?: tagDao.insert(TagEntity(name = tagName)).toInt()
      }
    runBlocking {
      dao.insert(
        ActivityEntity(
          id = 100,
          title = "Активность по расписанию",
          description = "Описание",
          duration = 5,
          category = ActivityCategory.REST,
          source = ActivitySource.USER,
        )
      )
      tagDao.addTagToActivity(ActivityTagCrossRef(activityId = 100, tagId = tagId))
    }
    return 100
  }

  /** Правило для тега: на весь день или на время, которое сейчас не действует. */
  private fun insertRule(tagId: Int, allDay: Boolean) {
    runBlocking {
      ruleDao.insert(
        ScheduleRuleEntity(
          tagId = tagId,
          days = "MON,TUE,WED,THU,FRI,SAT,SUN",
          startMinute = if (allDay) 0 else 5 * 60,
          endMinute = if (allDay) 23 * 60 + 59 else 6 * 60,
        )
      )
    }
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
