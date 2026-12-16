package com.anna.lyra.ui.catalog

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** UI tests for [com.anna.lyra.ui.catalog.CatalogScreen]. */
class CatalogScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private lateinit var database: LyraDatabase
  private lateinit var dao: ActivityDao
  private var editedActivityId: Int? = null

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
    editedActivityId = null

    composeTestRule.setContent {
      LyraTheme {
        CatalogScreen(
          onCreateActivity = {},
          onEditActivity = { editedActivityId = it },
          onOpenTags = {},
          dao = dao,
        )
      }
    }
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun catalog_showsActivitiesFromDatabase() {
    waitForItems()

    // Встроенные активности из всех категорий.
    listOf("Размять плечи", "Посмотреть в окно", "Приготовить чай").forEach { title ->
      scrollTo(title)
      composeTestRule.onNodeWithText(title).assertExists()
    }
  }

  @Test
  fun catalog_showsUserActivity() {
    runBlocking {
      dao.insert(
        ActivityEntity(
          id = 100,
          title = "Моя активность",
          description = "Описание",
          duration = 3,
          category = ActivityCategory.REST,
          source = ActivitySource.USER,
        )
      )
    }
    waitForItems()

    scrollTo("Моя активность")
    composeTestRule.onNodeWithText("Моя активность").assertExists()
  }

  @Test
  fun catalog_groupsActivitiesByCategoryInEnumOrder() {
    waitForItems()

    val expected = listOf("Движение", "Отдых", "Сенсорное", "Забота о себе", "Переключение")

    // Прокручиваем список и собираем заголовки в порядке появления:
    // на экране помещается не вся категория сразу.
    val seen = mutableListOf<String>()
    for (index in 0 until 16) {
      composeTestRule.onNode(hasScrollAction()).performScrollToIndex(index)
      composeTestRule.waitForIdle()
      categoryHeaders().forEach { header -> if (header !in seen) seen += header }
    }

    assertEquals(expected, seen)
  }

  @Test
  fun catalog_hidesEmptyCategories() {
    // Убираем все активности, кроме одной.
    runBlocking {
      dao.getAll().filter { it.id != 1 }.forEach { dao.deleteById(it.id) }
    }
    waitForItems()

    assertEquals(listOf("Движение"), categoryHeaders())
  }

  @Test
  fun catalog_showsActivityDuration() {
    waitForItems()
    scrollTo("Размять плечи")

    val item =
      composeTestRule
        .onAllNodesWithTag(CATALOG_ITEM_TAG)
        .fetchSemanticsNodes()
        .first { node -> node.config[SemanticsProperties.Text].any { it.text == "Размять плечи" } }

    assertTrue(item.config[SemanticsProperties.Text].any { it.text == "1 мин" })
  }

  @Test
  fun catalog_itemOpensEdit() {
    waitForItems()
    scrollTo("Размять плечи")

    composeTestRule.onNodeWithText("Размять плечи").performClick()

    assertEquals(1, editedActivityId)
  }

  @Test
  fun catalog_updatesWhenActivityDeleted() {
    waitForItems()
    scrollTo("Немного полежать")
    composeTestRule.onNodeWithText("Немного полежать").assertExists()

    runBlocking { dao.deleteById(10) }
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Немного полежать").fetchSemanticsNodes().isEmpty()
    }

    assertTrue(composeTestRule.onAllNodesWithText("Немного полежать").fetchSemanticsNodes().isEmpty())
  }

  /** Ждём, пока каталог покажет данные из базы. */
  private fun waitForItems() {
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag(CATALOG_ITEM_TAG).fetchSemanticsNodes().isNotEmpty()
    }
  }

  private fun scrollTo(title: String) {
    composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasText(title))
  }

  /** Заголовки категорий в порядке их появления на экране. */
  private fun categoryHeaders(): List<String> =
    composeTestRule
      .onAllNodesWithTag(CATALOG_CATEGORY_TAG)
      .fetchSemanticsNodes()
      .map { node -> node.config[SemanticsProperties.Text].joinToString("") { it.text } }
}
