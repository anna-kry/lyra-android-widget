package com.anna.lyra.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.anna.lyra.data.db.LyraDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Тесты общей подсказки приложения и виджета. */
@RunWith(AndroidJUnit4::class)
class CurrentSuggestionTest {

  private lateinit var database: LyraDatabase

  @Before
  fun setUp() {
    database =
      Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        LyraDatabase::class.java,
      )
        .addCallback(LyraDatabase.seedCallback())
        .build()
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun load_returnsNullWithoutSuggestion() = runBlocking {
    assertNull(CurrentSuggestion.load(database.activityDao(), database.suggestionDao()))
  }

  @Test
  fun next_savesSuggestion() = runBlocking {
    val activity = CurrentSuggestion.next(database.activityDao(), database.suggestionDao(), null)

    assertEquals(activity?.id, CurrentSuggestion.load(database.activityDao(), database.suggestionDao())?.id)
  }

  @Test
  fun next_returnsDifferentActivity() = runBlocking {
    val first = CurrentSuggestion.next(database.activityDao(), database.suggestionDao(), null)!!
    val second = CurrentSuggestion.next(database.activityDao(), database.suggestionDao(), first)!!

    assertNotEquals(first.id, second.id)
    assertEquals(second.id, CurrentSuggestion.load(database.activityDao(), database.suggestionDao())?.id)
  }

  @Test
  fun suggestion_isSharedBetweenAppAndWidget() = runBlocking {
    val suggestionDao = database.suggestionDao()
    val activityDao = database.activityDao()

    // Виджет выбрал активность — приложение видит ту же.
    val fromWidget = CurrentSuggestion.next(activityDao, suggestionDao, null)!!
    assertEquals(fromWidget.id, CurrentSuggestion.load(activityDao, suggestionDao)?.id)
  }
}
