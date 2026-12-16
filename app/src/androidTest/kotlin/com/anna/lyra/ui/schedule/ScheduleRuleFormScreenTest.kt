package com.anna.lyra.ui.schedule

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.anna.lyra.data.db.ActivityDao
import com.anna.lyra.data.db.ActivityEntity
import com.anna.lyra.data.db.ActivityTagCrossRef
import com.anna.lyra.data.db.LyraDatabase
import com.anna.lyra.data.db.ScheduleRuleDao
import com.anna.lyra.data.db.TagDao
import com.anna.lyra.data.db.TagEntity
import com.anna.lyra.model.ActivityCategory
import com.anna.lyra.model.ActivitySource
import com.anna.lyra.ui.theme.LyraTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** UI tests for [com.anna.lyra.ui.schedule.ScheduleRuleFormScreen]. */
class ScheduleRuleFormScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private lateinit var database: LyraDatabase
  private lateinit var ruleDao: ScheduleRuleDao
  private lateinit var tagDao: TagDao
  private lateinit var dao: ActivityDao
  private var homeTagId = 0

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
    dao = database.activityDao()
    homeTagId = runBlocking { tagDao.insert(TagEntity(name = "Дом")) }.toInt()
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun allTags_areSelectable() {
    showForm()

    composeTestRule.onNodeWithText("Дом").assertExists()
  }

  @Test
  fun affectedActivities_areShownForSelectedTag() {
    val activityId = 11
    runBlocking {
      dao.insert(
        ActivityEntity(
          id = activityId,
          title = "Активность с тегом",
          description = "Описание",
          duration = 5,
          category = ActivityCategory.REST,
          source = ActivitySource.USER,
        )
      )
      tagDao.addTagToActivity(ActivityTagCrossRef(activityId = activityId, tagId = homeTagId))
    }
    showForm()

    composeTestRule.onNodeWithText("Дом").performClick()

    composeTestRule.onNodeWithText("Активности с этим тегом").assertExists()
    composeTestRule.onNodeWithText("Активность с тегом").assertExists()
  }

  @Test
  fun affectedActivities_emptyMessageShownWithoutActivities() {
    showForm()

    composeTestRule.onNodeWithText("Дом").performClick()

    composeTestRule.onNodeWithText("Пока нет активностей с этим тегом.").assertExists()
  }

  @Test
  fun save_withoutTag_showsError() {
    showForm()

    composeTestRule.onNodeWithText("Пн").performClick()
    composeTestRule.onNodeWithText("Сохранить").performClick()

    composeTestRule.onNodeWithText("Выберите тег").assertExists()
    assertTrue(runBlocking { ruleDao.getAll() }.isEmpty())
  }

  @Test
  fun save_withoutDays_showsError() {
    showForm()

    composeTestRule.onNodeWithText("Дом").performClick()
    composeTestRule.onNodeWithText("Сохранить").performClick()

    composeTestRule.onNodeWithText("Выберите хотя бы один день недели").assertExists()
    assertTrue(runBlocking { ruleDao.getAll() }.isEmpty())
  }

  @Test
  fun save_withInvalidTime_showsError() {
    showForm()

    composeTestRule.onNodeWithText("Дом").performClick()
    composeTestRule.onNodeWithText("Пн").performClick()
    composeTestRule.onNodeWithText("Сохранить").performClick()

    composeTestRule.onNodeWithText("Введите время в формате ЧЧ:ММ").assertExists()
    assertTrue(runBlocking { ruleDao.getAll() }.isEmpty())
  }

  @Test
  fun save_withEndBeforeStart_showsError() {
    showForm()

    composeTestRule.onNodeWithText("Дом").performClick()
    composeTestRule.onNodeWithText("Пн").performClick()
    setTime("10:00", "09:00")
    composeTestRule.onNodeWithText("Сохранить").performClick()

    composeTestRule.onNodeWithText("Время окончания должно быть позже начала").assertExists()
    assertTrue(runBlocking { ruleDao.getAll() }.isEmpty())
  }

  @Test
  fun save_withValidData_createsRule() {
    var finished = false
    showForm(onFinished = { finished = true })

    composeTestRule.onNodeWithText("Дом").performClick()
    composeTestRule.onNodeWithText("Пн").performClick()
    composeTestRule.onNodeWithText("Вт").performClick()
    setTime("09:00", "18:30")
    composeTestRule.onNodeWithText("Сохранить").performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) { runBlocking { ruleDao.getAll() }.size == 1 }

    val rule = runBlocking { ruleDao.getAll() }.single()
    assertEquals(homeTagId, rule.tagId)
    assertEquals("MON,TUE", rule.days)
    assertEquals(540, rule.startMinute)
    assertEquals(1110, rule.endMinute)
    assertTrue(finished)
  }

  @Test
  fun edit_fillsFieldsWithCurrentValues() {
    val ruleId =
      runBlocking {
        ruleDao.insert(
          com.anna.lyra.data.db.ScheduleRuleEntity(
            tagId = homeTagId,
            days = "FRI",
            startMinute = 600,
            endMinute = 660,
          )
        )
      }.toInt()
    showForm(ruleId = ruleId)

    composeTestRule.onNodeWithText("Дом").assertExists()
    composeTestRule.onNodeWithText("10:00").assertExists()
    composeTestRule.onNodeWithText("11:00").assertExists()
  }

  @Test
  fun cancel_doesNotSaveRule() {
    showForm()

    composeTestRule.onNodeWithText("Дом").performClick()
    composeTestRule.onNodeWithText("Пн").performClick()
    setTime("09:00", "10:00")
    composeTestRule.onNodeWithText("Отмена").performClick()

    assertTrue(runBlocking { ruleDao.getAll() }.isEmpty())
  }

  private fun showForm(ruleId: Int? = null, onFinished: () -> Unit = {}) {
    composeTestRule.setContent {
      LyraTheme {
        ScheduleRuleFormScreen(
          ruleId = ruleId,
          onFinished = onFinished,
          ruleDao = ruleDao,
          tagDao = tagDao,
          activityDao = dao,
        )
      }
    }
  }

  @Test
  fun typingDigits_insertsColon() {
    showForm()

    composeTestRule.onAllNodesWithTag(TIME_FIELD_TAG)[0].performTextReplacement("0930")

    composeTestRule.onNodeWithText("09:30").assertExists()
  }

  @Test
  fun typingMoreThan23Hours_isRejected() {
    showForm()

    composeTestRule.onAllNodesWithTag(TIME_FIELD_TAG)[0].performTextReplacement("0930")
    composeTestRule.onAllNodesWithTag(TIME_FIELD_TAG)[0].performTextReplacement("25")

    // Значение осталось прежним: 25 часов ввести нельзя.
    composeTestRule.onNodeWithText("09:30").assertExists()
  }

  @Test
  fun arrowButtons_changeTimeByTenMinutes() {
    showForm()

    composeTestRule.onAllNodesWithTag(TIME_FIELD_TAG)[0].performTextReplacement("0930")

    composeTestRule.onAllNodesWithTag(TIME_PLUS_TAG)[0].performClick()
    composeTestRule.onNodeWithText("09:40").assertExists()

    composeTestRule.onAllNodesWithTag(TIME_MINUS_TAG)[0].performClick()
    composeTestRule.onNodeWithText("09:30").assertExists()
  }

  @Test
  fun arrowButtons_workOnEmptyField() {
    showForm()

    composeTestRule.onAllNodesWithTag(TIME_PLUS_TAG)[0].performClick()

    composeTestRule.onNodeWithText("00:10").assertExists()
  }

  /** Заполняет поля времени: их два, в порядке «начало» и «конец». */
  private fun setTime(start: String, end: String) {
    composeTestRule.onAllNodesWithTag(TIME_FIELD_TAG)[0].performTextReplacement(start)
    composeTestRule.onAllNodesWithTag(TIME_FIELD_TAG)[1].performTextReplacement(end)
  }
}
