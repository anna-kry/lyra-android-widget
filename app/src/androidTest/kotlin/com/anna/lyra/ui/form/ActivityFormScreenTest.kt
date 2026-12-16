package com.anna.lyra.ui.form

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.anna.lyra.data.db.ActivityDao
import com.anna.lyra.data.db.ActivityEntity
import com.anna.lyra.data.db.ActivityTagCrossRef
import com.anna.lyra.data.db.LyraDatabase
import com.anna.lyra.data.db.TagDao
import com.anna.lyra.data.db.TagEntity
import com.anna.lyra.model.ActivityCategory
import com.anna.lyra.model.ActivitySource
import com.anna.lyra.ui.tags.TAG_CONFIRM_TAG
import com.anna.lyra.ui.tags.TAG_NAME_FIELD_TAG
import com.anna.lyra.ui.theme.LyraTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** UI tests for [com.anna.lyra.ui.form.ActivityFormScreen]. */
class ActivityFormScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private lateinit var database: LyraDatabase
  private lateinit var dao: ActivityDao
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
    dao = database.activityDao()
    tagDao = database.tagDao()
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun create_savesUserActivity() {
    showForm(activityId = null)

    composeTestRule.onNodeWithTag(TITLE_FIELD_TAG).performTextReplacement("Моя активность")
    composeTestRule.onNodeWithTag(DESCRIPTION_FIELD_TAG).performTextReplacement("Короткое описание")
    composeTestRule.onNodeWithTag(DURATION_FIELD_TAG).performTextReplacement("5")
    composeTestRule.onNodeWithText("Сохранить").performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runBlocking { dao.getById(11) } != null
    }

    val saved = runBlocking { dao.getById(11) }
    assertEquals("Моя активность", saved?.title)
    assertEquals("Короткое описание", saved?.description)
    assertEquals(5, saved?.duration)
    assertEquals(ActivitySource.USER, saved?.source)
  }

  @Test
  fun create_withEmptyTitle_showsError() {
    val countBefore = runBlocking { dao.getAll().size }
    showForm(activityId = null)

    composeTestRule.onNodeWithTag(DURATION_FIELD_TAG).performTextReplacement("5")
    composeTestRule.onNodeWithText("Сохранить").performClick()

    composeTestRule.onNodeWithText("Введите название активности").assertIsDisplayed()
    assertEquals(countBefore, runBlocking { dao.getAll().size })
  }

  @Test
  fun create_withZeroDuration_showsError() {
    val countBefore = runBlocking { dao.getAll().size }
    showForm(activityId = null)

    composeTestRule.onNodeWithTag(TITLE_FIELD_TAG).performTextReplacement("Активность")
    composeTestRule.onNodeWithTag(DURATION_FIELD_TAG).performTextReplacement("0")
    composeTestRule.onNodeWithText("Сохранить").performClick()

    composeTestRule.onNodeWithText("Продолжительность должна быть больше нуля").assertIsDisplayed()
    assertEquals(countBefore, runBlocking { dao.getAll().size })
  }

  @Test
  fun create_withNotNumericDuration_showsError() {
    val countBefore = runBlocking { dao.getAll().size }
    showForm(activityId = null)

    composeTestRule.onNodeWithTag(TITLE_FIELD_TAG).performTextReplacement("Активность")
    composeTestRule.onNodeWithTag(DURATION_FIELD_TAG).performTextReplacement("abc")
    composeTestRule.onNodeWithText("Сохранить").performClick()

    composeTestRule.onNodeWithText("Введите целое число минут").assertIsDisplayed()
    assertEquals(countBefore, runBlocking { dao.getAll().size })
  }

  @Test
  fun edit_userActivity_updatesSameRecord() {
    val activity = insertUserActivity()
    showForm(activityId = activity.id)

    composeTestRule.onNodeWithText(activity.title).assertIsDisplayed()
    composeTestRule.onNodeWithTag(TITLE_FIELD_TAG).performTextReplacement("Изменённая активность")
    composeTestRule.onNodeWithText("Сохранить").performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runBlocking { dao.getById(activity.id)?.title } == "Изменённая активность"
    }

    val saved = runBlocking { dao.getById(activity.id) }
    assertEquals("Изменённая активность", saved?.title)
    assertEquals(ActivitySource.USER, saved?.source)
    assertEquals(11, runBlocking { dao.getAll().size })
  }

  @Test
  fun edit_builtInActivity_updatesSameRecord() {
    val builtIn = runBlocking { dao.getById(1) }!!
    showForm(activityId = builtIn.id)

    composeTestRule.onNodeWithText(builtIn.title).assertIsDisplayed()
    composeTestRule.onNodeWithTag(TITLE_FIELD_TAG).performTextReplacement("Размять плечи (иначе)")
    composeTestRule.onNodeWithText("Сохранить").performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runBlocking { dao.getById(1)?.title } == "Размять плечи (иначе)"
    }

    val saved = runBlocking { dao.getById(1) }
    assertEquals("Размять плечи (иначе)", saved?.title)
    assertEquals(ActivitySource.BUILT_IN, saved?.source)
  }

  @Test
  fun delete_userActivity_removesRecord() {
    val activity = insertUserActivity()
    showForm(activityId = activity.id)

    composeTestRule.onNodeWithText("Удалить активность").performClick()
    composeTestRule.onNodeWithText("Удалить активность?").assertIsDisplayed()
    composeTestRule.onNodeWithText("Удалить").performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) { runBlocking { dao.getById(activity.id) } == null }

    assertEquals(null, runBlocking { dao.getById(activity.id) })
    assertEquals(10, runBlocking { dao.getAll().size })
  }

  @Test
  fun delete_builtInActivity_isNotAvailable() {
    showForm(activityId = 1)

    assertTrue(
      composeTestRule.onAllNodesWithText("Удалить активность").fetchSemanticsNodes().isEmpty()
    )
  }

  @Test
  fun cancel_doesNotSaveActivity() {
    val countBefore = runBlocking { dao.getAll().size }
    var finished = false
    showForm(activityId = null) { finished = true }

    composeTestRule.onNodeWithTag(TITLE_FIELD_TAG).performTextReplacement("Не сохранять")
    composeTestRule.onNodeWithTag(DURATION_FIELD_TAG).performTextReplacement("5")
    composeTestRule.onNodeWithText("Отмена").performClick()

    assertTrue(finished)
    assertEquals(countBefore, runBlocking { dao.getAll().size })
  }

  @Test
  fun cancelEdit_doesNotChangeActivity() {
    val activity = insertUserActivity()
    var finished = false
    showForm(activityId = activity.id) { finished = true }

    composeTestRule.onNodeWithTag(TITLE_FIELD_TAG).performTextReplacement("Не сохранять правку")
    composeTestRule.onNodeWithText("Отмена").performClick()

    assertTrue(finished)
    assertEquals(activity.title, runBlocking { dao.getById(activity.id) }?.title)
  }

  private fun showForm(activityId: Int?, onFinished: () -> Unit = {}) {
    composeTestRule.setContent {
      LyraTheme {
        ActivityFormScreen(activityId = activityId, onFinished = onFinished, dao = dao, tagDao = tagDao)
      }
    }
  }

  private fun insertUserActivity(): ActivityEntity {
    val activity =
      ActivityEntity(
        id = 11,
        title = "Моя активность",
        description = "Описание",
        duration = 3,
        category = ActivityCategory.REST,
        source = ActivitySource.USER,
      )
    runBlocking { dao.insert(activity) }
    return activity
  }

  @Test
  fun tags_areSelectedAndSaved() {
    val home = runBlocking { tagDao.insert(TagEntity(name = "Дома")) }.toInt()
    val body = runBlocking { tagDao.insert(TagEntity(name = "Тело")) }.toInt()
    showForm(activityId = null)

    composeTestRule.onNodeWithTag(TITLE_FIELD_TAG).performTextReplacement("С активностью")
    composeTestRule.onNodeWithTag(DURATION_FIELD_TAG).performTextReplacement("5")
    composeTestRule.onNodeWithText("Дома", substring = true).performClick()
    composeTestRule.onNodeWithText("Тело", substring = true).performClick()
    composeTestRule.onNodeWithText("Сохранить").performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runBlocking { tagDao.getTagIdsForActivity(11) }.size == 2
    }

    assertEquals(listOf(home, body).sorted(), runBlocking { tagDao.getTagIdsForActivity(11) }.sorted())
  }

  @Test
  fun tags_arePreselectedWhenEditing() {
    val tagId = runBlocking { tagDao.insert(TagEntity(name = "Дома")) }.toInt()
    runBlocking { tagDao.addTagToActivity(ActivityTagCrossRef(activityId = 1, tagId = tagId)) }
    showForm(activityId = 1)

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Дома", substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    // Тег виден в форме и уже выбран: снимаем его и сохраняем.
    composeTestRule.onNodeWithText("Дома", substring = true).performClick()
    composeTestRule.onNodeWithText("Сохранить").performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runBlocking { tagDao.getTagIdsForActivity(1) }.isEmpty()
    }

    assertTrue(runBlocking { tagDao.getTagIdsForActivity(1) }.isEmpty())
  }

  @Test
  fun cancel_doesNotSaveTagChanges() {
    val tagId = runBlocking { tagDao.insert(TagEntity(name = "Дома")) }.toInt()
    runBlocking { tagDao.addTagToActivity(ActivityTagCrossRef(activityId = 1, tagId = tagId)) }
    showForm(activityId = 1)

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Дома", substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    composeTestRule.onNodeWithText("Дома", substring = true).performClick()
    composeTestRule.onNodeWithText("Отмена").performClick()

    assertEquals(listOf(tagId), runBlocking { tagDao.getTagIdsForActivity(1) })
  }

  @Test
  fun tag_canBeCreatedFromForm() {
    showForm(activityId = null)

    composeTestRule.onNodeWithTag(TITLE_FIELD_TAG).performTextReplacement("С новым тегом")
    composeTestRule.onNodeWithTag(DURATION_FIELD_TAG).performTextReplacement("5")
    composeTestRule.onNodeWithText("Создать тег").performClick()
    composeTestRule.onNodeWithTag(TAG_NAME_FIELD_TAG)
      .performTextReplacement("Новый тег")
    composeTestRule.onNodeWithTag(TAG_CONFIRM_TAG).performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runBlocking { tagDao.getAll().count { it.name == "Новый тег" } == 1 }
    }

    composeTestRule.onNodeWithText("Сохранить").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runBlocking { tagDao.getTagIdsForActivity(11) }.size == 1
    }

    assertEquals("Новый тег", runBlocking { tagDao.getAll().first { it.name == "Новый тег" } }.name)
    assertEquals(1, runBlocking { tagDao.getTagIdsForActivity(11) }.size)
  }
}
