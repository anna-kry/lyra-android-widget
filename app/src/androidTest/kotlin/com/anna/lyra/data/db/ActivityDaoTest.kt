package com.anna.lyra.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.anna.lyra.model.ActivityCategory
import com.anna.lyra.model.ActivitySource
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Тесты доступа к данным: [ActivityDao] и заполнение базы встроенными активностями. */
@RunWith(AndroidJUnit4::class)
class ActivityDaoTest {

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
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun builtInActivities_areSeeded() = runBlocking {
    val activities = dao.getAll()

    assertEquals(10, activities.size)
    assertEquals(10, activities.count { it.source == ActivitySource.BUILT_IN })
    assertEquals("Размять плечи", activities.first { it.id == 1 }.title)
  }

  @Test
  fun getById_returnsActivity() = runBlocking {
    val activity = dao.getById(2)

    assertEquals("Посмотреть в окно", activity?.title)
    assertNull(dao.getById(999))
  }

  @Test
  fun insert_addsUserActivity() = runBlocking {
    val userActivity =
      ActivityEntity(
        id = 100,
        title = "Моя активность",
        description = "Описание",
        duration = 3,
        category = ActivityCategory.REST,
        source = ActivitySource.USER,
      )

    dao.insert(userActivity)

    assertEquals("Моя активность", dao.getById(100)?.title)
    assertEquals(11, dao.getAll().size)
  }

  @Test
  fun insert_ignoresExistingId() = runBlocking {
    val duplicate = dao.getById(1)!!.copy(title = "Дубликат")

    dao.insert(duplicate)

    assertEquals("Размять плечи", dao.getById(1)?.title)
  }

  @Test
  fun update_changesActivity() = runBlocking {
    val activity = dao.getById(3)!!.copy(title = "Выпить воды (изменено)")

    dao.update(activity)

    assertEquals("Выпить воды (изменено)", dao.getById(3)?.title)
  }

  @Test
  fun delete_removesActivity() = runBlocking {
    dao.deleteById(4)

    assertNull(dao.getById(4))
    assertEquals(9, dao.getAll().size)
  }
}
