package com.anna.lyra.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.anna.lyra.model.ActivityCategory
import com.anna.lyra.model.ActivitySource
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

/** Тесты работы с тегами: [TagDao], связи и каскадные удаления. */
@RunWith(AndroidJUnit4::class)
class TagDaoTest {

  private lateinit var database: LyraDatabase
  private lateinit var tagDao: TagDao
  private lateinit var activityDao: ActivityDao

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
    activityDao = database.activityDao()
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun insert_createsTag() = runBlocking {
    val id = tagDao.insert(TagEntity(name = "Дома"))

    assertTrue(id > 0)
    assertEquals("Дома", tagDao.getById(id.toInt())?.name)
    assertEquals(1, tagDao.getAll().count { it.name == "Дома" })
  }

  @Test
  fun insert_ignoresExactDuplicate() = runBlocking {
    tagDao.insert(TagEntity(name = "Дома"))

    val duplicate = tagDao.insert(TagEntity(name = "Дома"))

    assertEquals(-1L, duplicate)
    assertEquals(1, tagDao.getAll().count { it.name == "Дома" })
  }

  @Test
  fun findTagByName_ignoresCaseAndSpaces() = runBlocking {
    tagDao.insert(TagEntity(name = "Дома"))

    assertNotNull(tagDao.findTagByName("дома"))
    assertNotNull(tagDao.findTagByName("ДОМА"))
    assertNotNull(tagDao.findTagByName("  Дома  "))
    assertNull(tagDao.findTagByName("Работа"))
  }

  @Test
  fun update_changesTagName() = runBlocking {
    val id = tagDao.insert(TagEntity(name = "Дома")).toInt()
    val tag = tagDao.getById(id)!!

    tagDao.update(tag.copy(name = "Дома и работа"))

    assertEquals("Дома и работа", tagDao.getById(id)?.name)
  }

  @Test
  fun delete_removesTagButKeepsActivities() = runBlocking {
    val tagId = tagDao.insert(TagEntity(name = "Дома")).toInt()
    tagDao.addTagToActivity(ActivityTagCrossRef(activityId = 1, tagId = tagId))
    val activitiesBefore = activityDao.getAll().size

    tagDao.deleteById(tagId)

    assertNull(tagDao.getById(tagId))
    assertTrue(tagDao.getTagsForActivity(1).isEmpty())
    assertEquals(activitiesBefore, activityDao.getAll().size)
  }

  @Test
  fun activityCanHaveSeveralTags() = runBlocking {
    val home = tagDao.insert(TagEntity(name = "Дома")).toInt()
    val body = tagDao.insert(TagEntity(name = "Тело")).toInt()

    tagDao.addTagToActivity(ActivityTagCrossRef(activityId = 1, tagId = home))
    tagDao.addTagToActivity(ActivityTagCrossRef(activityId = 1, tagId = body))

    assertEquals(2, tagDao.getTagsForActivity(1).size)
    assertEquals(listOf(home, body).sorted(), tagDao.getTagIdsForActivity(1).sorted())
  }

  @Test
  fun tagCanBelongToSeveralActivities() = runBlocking {
    val tagId = tagDao.insert(TagEntity(name = "Дома")).toInt()

    tagDao.addTagToActivity(ActivityTagCrossRef(activityId = 1, tagId = tagId))
    tagDao.addTagToActivity(ActivityTagCrossRef(activityId = 2, tagId = tagId))

    assertEquals(2, tagDao.getActivitiesWithTag(tagId).size)
    assertEquals(listOf(1, 2), tagDao.getActivitiesWithTag(tagId).map { it.id })
  }

  @Test
  fun removeTagFromActivity_clearsOnlyThatTag() = runBlocking {
    val home = tagDao.insert(TagEntity(name = "Дома")).toInt()
    val body = tagDao.insert(TagEntity(name = "Тело")).toInt()
    tagDao.addTagToActivity(ActivityTagCrossRef(activityId = 1, tagId = home))
    tagDao.addTagToActivity(ActivityTagCrossRef(activityId = 1, tagId = body))

    tagDao.removeTagFromActivity(activityId = 1, tagId = home)

    assertEquals(listOf(body), tagDao.getTagIdsForActivity(1))
  }

  @Test
  fun deletingActivity_removesItsTagLinks() = runBlocking {
    val tagId = tagDao.insert(TagEntity(name = "Дома")).toInt()
    tagDao.addTagToActivity(ActivityTagCrossRef(activityId = 1, tagId = tagId))
    tagDao.addTagToActivity(ActivityTagCrossRef(activityId = 2, tagId = tagId))

    activityDao.deleteById(1)

    // Связь удалённой активности исчезла, у второй активности тег остался.
    assertEquals(listOf(tagId), tagDao.getTagIdsForActivity(2))
    assertEquals(listOf(2), tagDao.getActivitiesWithTag(tagId).map { it.id })
  }

  @Test
  fun addingSameTagTwiceKeepsOneLink() = runBlocking {
    val tagId = tagDao.insert(TagEntity(name = "Дома")).toInt()

    tagDao.addTagToActivity(ActivityTagCrossRef(activityId = 1, tagId = tagId))
    tagDao.addTagToActivity(ActivityTagCrossRef(activityId = 1, tagId = tagId))

    assertEquals(1, tagDao.getTagIdsForActivity(1).size)
  }

  @Test
  fun clearActivityTags_removesAllLinks() = runBlocking {
    val home = tagDao.insert(TagEntity(name = "Дома")).toInt()
    val body = tagDao.insert(TagEntity(name = "Тело")).toInt()
    tagDao.addTagToActivity(ActivityTagCrossRef(activityId = 1, tagId = home))
    tagDao.addTagToActivity(ActivityTagCrossRef(activityId = 1, tagId = body))

    tagDao.clearActivityTags(1)

    assertTrue(tagDao.getTagIdsForActivity(1).isEmpty())
  }

  @Test
  fun userActivity_canBeTagged() = runBlocking {
    val userActivity =
      ActivityEntity(
        id = 100,
        title = "Моя активность",
        description = "Описание",
        duration = 3,
        category = ActivityCategory.REST,
        source = ActivitySource.USER,
      )
    activityDao.insert(userActivity)
    val tagId = tagDao.insert(TagEntity(name = "Дома")).toInt()

    tagDao.addTagToActivity(ActivityTagCrossRef(activityId = 100, tagId = tagId))

    assertEquals(listOf("Моя активность"), tagDao.getActivitiesWithTag(tagId).map { it.title })
  }
}
