package com.anna.lyra.ui.tags

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.anna.lyra.data.db.LyraDatabase
import com.anna.lyra.data.db.TagDao
import com.anna.lyra.data.db.TagEntity
import com.anna.lyra.ui.theme.LyraTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** UI tests for [com.anna.lyra.ui.tags.TagsScreen]. */
class TagsScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private lateinit var database: LyraDatabase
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
    tagDao = database.tagDao()

    composeTestRule.setContent { LyraTheme { TagsScreen(dao = tagDao) } }
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun createTag_savesTag() {
    composeTestRule.onNodeWithText("Создать тег").performClick()
    composeTestRule.onNodeWithTag(TAG_NAME_FIELD_TAG).performTextReplacement("Дома")
    composeTestRule.onNodeWithTag(TAG_CONFIRM_TAG).performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runBlocking { tagDao.getAll().count { it.name == "Дома" } == 1 }
    }

    assertEquals("Дома", runBlocking { tagDao.getAll().first { it.name == "Дома" } }.name)
    composeTestRule.onNodeWithText("Дома").assertExists()
  }

  @Test
  fun createTag_trimsSpaces() {
    composeTestRule.onNodeWithText("Создать тег").performClick()
    composeTestRule.onNodeWithTag(TAG_NAME_FIELD_TAG).performTextReplacement("  Дома  ")
    composeTestRule.onNodeWithTag(TAG_CONFIRM_TAG).performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runBlocking { tagDao.getAll().count { it.name == "Дома" } == 1 }
    }

    assertEquals("Дома", runBlocking { tagDao.getAll().first { it.name == "Дома" } }.name)
  }

  @Test
  fun createTag_withSameNameShowsError() {
    runBlocking { tagDao.insert(TagEntity(name = "Дома")) }
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag(TAG_ITEM_TAG).fetchSemanticsNodes().isNotEmpty()
    }

    composeTestRule.onNodeWithText("Создать тег").performClick()
    composeTestRule.onNodeWithTag(TAG_NAME_FIELD_TAG).performTextReplacement("дома")
    composeTestRule.onNodeWithTag(TAG_CONFIRM_TAG).performClick()

    composeTestRule.onNodeWithText("Такой тег уже есть").assertExists()
    assertEquals(1, runBlocking { tagDao.getAll().count { it.name.equals("дома", ignoreCase = true) } })
  }

  @Test
  fun renameTag_changesName() {
    val id = runBlocking { tagDao.insert(TagEntity(name = "Дома")) }.toInt()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag(TAG_ITEM_TAG).fetchSemanticsNodes().isNotEmpty()
    }

    composeTestRule.onAllNodesWithText("Переименовать")[0].performClick()
    composeTestRule.onNodeWithTag(TAG_NAME_FIELD_TAG).performTextReplacement("Работа")
    composeTestRule.onNodeWithTag(TAG_CONFIRM_TAG).performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runBlocking { tagDao.getById(id)?.name } == "Работа"
    }

    assertEquals("Работа", runBlocking { tagDao.getById(id) }?.name)
  }

  @Test
  fun deleteTag_removesTagAfterConfirmation() {
    val id = runBlocking { tagDao.insert(TagEntity(name = "Дома")) }.toInt()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag(TAG_ITEM_TAG).fetchSemanticsNodes().isNotEmpty()
    }

    composeTestRule.onAllNodesWithText("Удалить")[0].performClick()
    composeTestRule.onNodeWithText("Удалить тег?").assertExists()
    composeTestRule.onNodeWithTag(TAG_CONFIRM_TAG).performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) { runBlocking { tagDao.getById(id) } == null }

    assertTrue(runBlocking { tagDao.getAll().none { it.name == "Дома" } })
  }
}
