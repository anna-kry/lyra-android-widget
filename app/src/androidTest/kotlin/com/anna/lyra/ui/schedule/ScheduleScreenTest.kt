package com.anna.lyra.ui.schedule

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.anna.lyra.data.db.LyraDatabase
import com.anna.lyra.data.db.ScheduleRuleDao
import com.anna.lyra.data.db.ScheduleRuleEntity
import com.anna.lyra.data.db.TagDao
import com.anna.lyra.data.db.TagEntity
import com.anna.lyra.ui.theme.LyraTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** UI tests for [com.anna.lyra.ui.schedule.ScheduleScreen]. */
class ScheduleScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private lateinit var database: LyraDatabase
  private lateinit var ruleDao: ScheduleRuleDao
  private lateinit var tagDao: TagDao

  @Before
  fun setUp() {
    database =
      Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        LyraDatabase::class.java,
      )
        .addCallback(LyraDatabase.seedCallback())
        .build()
    ruleDao = database.scheduleRuleDao()
    tagDao = database.tagDao()

  }

  @After
  fun tearDown() {
    database.close()
  }

  /** Показывает экран расписания. */
  private fun showScreen(onEditRule: (Int) -> Unit = {}) {
    composeTestRule.setContent {
      LyraTheme { ScheduleScreen(onCreateRule = {}, onEditRule = onEditRule, ruleDao = ruleDao) }
    }
  }

  @Test
  fun emptyState_isShownWithoutRules() {
    showScreen()
    composeTestRule.onNodeWithText("Правил пока нет. Добавьте первое — так активности с тегом «По расписанию» станут появляться в нужное время.").assertExists()
  }

  @Test
  fun rules_areGroupedByTagAndShowDaysAndInterval() {
    showScreen()
    val homeTagId = runBlocking { tagDao.insert(TagEntity(name = "Дом")) }.toInt()
    val workTagId = runBlocking { tagDao.insert(TagEntity(name = "Работа")) }.toInt()
    runBlocking {
      ruleDao.insert(
        ScheduleRuleEntity(
          tagId = homeTagId,
          days = "MON,WED",
          startMinute = 9 * 60,
          endMinute = 10 * 60 + 30,
        )
      )
      ruleDao.insert(
        ScheduleRuleEntity(
          tagId = workTagId,
          days = "FRI",
          startMinute = 18 * 60,
          endMinute = 19 * 60,
        )
      )
    }

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag(SCHEDULE_RULE_TAG).fetchSemanticsNodes().size == 2
    }

    composeTestRule.onNodeWithText("Дом").assertExists()
    composeTestRule.onNodeWithText("Работа").assertExists()
    composeTestRule.onNodeWithText("Пн, Ср", substring = true).assertExists()
    composeTestRule.onNodeWithText("09:00 – 10:30", substring = true).assertExists()
    composeTestRule.onNodeWithText("18:00 – 19:00", substring = true).assertExists()
  }

  @Test
  fun clickingRule_opensEditor() {
    var editedRuleId: Int? = null
    showScreen { editedRuleId = it }
    val homeTagId = runBlocking { tagDao.insert(TagEntity(name = "Дом")) }.toInt()
    val ruleId =
      runBlocking {
        ruleDao.insert(
          ScheduleRuleEntity(
            tagId = homeTagId,
            days = "MON",
            startMinute = 540,
            endMinute = 600,
          )
        )
      }.toInt()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag(SCHEDULE_RULE_TAG).fetchSemanticsNodes().isNotEmpty()
    }

    composeTestRule.onNodeWithText("09:00 – 10:00", substring = true).performClick()

    assertEquals(ruleId, editedRuleId)
  }

  @Test
  fun addButton_isPresent() {
    showScreen()
    composeTestRule.onNodeWithText("+").assertExists()
  }
}
