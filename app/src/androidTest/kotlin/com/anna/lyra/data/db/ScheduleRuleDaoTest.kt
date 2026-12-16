package com.anna.lyra.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.anna.lyra.model.WeekDays
import java.time.DayOfWeek
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Тесты хранения правил расписания: [ScheduleRuleDao]. */
@RunWith(AndroidJUnit4::class)
class ScheduleRuleDaoTest {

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

  @Test
  fun insertAndRead_rule() = runBlocking {
    val tagId = tagDao.insert(TagEntity(name = "Дом")).toInt()

    val id = ruleDao.insert(rule(tagId))
    val saved = ruleDao.getById(id.toInt())

    assertNotNull(saved)
    assertEquals(tagId, saved?.tagId)
    assertEquals(setOf(DayOfWeek.MONDAY), saved?.days?.let { WeekDays.parse(it) })
    assertEquals(600, saved?.startMinute)
    assertEquals(660, saved?.endMinute)
  }

  @Test
  fun update_changesRule() = runBlocking {
    val tagId = tagDao.insert(TagEntity(name = "Дом")).toInt()
    val id = ruleDao.insert(rule(tagId)).toInt()

    val saved = ruleDao.getById(id)!!
    ruleDao.update(saved.copy(days = "TUE,THU", startMinute = 480, endMinute = 540))

    val updated = ruleDao.getById(id)!!
    assertEquals(setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY), WeekDays.parse(updated.days))
    assertEquals(480, updated.startMinute)
    assertEquals(540, updated.endMinute)
  }

  @Test
  fun delete_removesRuleOnly() = runBlocking {
    val tagId = tagDao.insert(TagEntity(name = "Дом")).toInt()
    val id = ruleDao.insert(rule(tagId)).toInt()

    ruleDao.deleteById(id)

    assertNull(ruleDao.getById(id))
    assertNotNull(tagDao.getById(tagId))
  }

  @Test
  fun severalRulesForOneTag_areStoredSeparately() = runBlocking {
    val tagId = tagDao.insert(TagEntity(name = "Дом")).toInt()

    ruleDao.insert(rule(tagId).copy(days = "MON", startMinute = 540, endMinute = 600))
    ruleDao.insert(rule(tagId).copy(days = "FRI", startMinute = 900, endMinute = 960))

    val rules = ruleDao.getByTagId(tagId)
    assertEquals(2, rules.size)
    assertEquals(listOf("MON", "FRI"), rules.map { it.days })
  }

  @Test
  fun deletingTag_deletesItsRules() = runBlocking {
    val tagId = tagDao.insert(TagEntity(name = "Дом")).toInt()
    ruleDao.insert(rule(tagId))

    tagDao.deleteById(tagId)

    assertTrue(ruleDao.getAll().isEmpty())
  }

  @Test
  fun deletingRule_keepsTagAndActivities() = runBlocking {
    val tagId = tagDao.insert(TagEntity(name = "Дом")).toInt()
    val id = ruleDao.insert(rule(tagId)).toInt()

    ruleDao.deleteById(id)

    assertNotNull(tagDao.getById(tagId))
    assertEquals(10, database.activityDao().getAll().size)
  }

  @Test
  fun deletingActivity_keepsRules() = runBlocking {
    val tagId = tagDao.insert(TagEntity(name = "Дом")).toInt()
    ruleDao.insert(rule(tagId))

    database.activityDao().deleteById(1)

    assertEquals(1, ruleDao.getAll().size)
  }

  @Test
  fun observeAllWithTag_returnsRulesWithTags() = runBlocking {
    val tagId = tagDao.insert(TagEntity(name = "Дом")).toInt()
    ruleDao.insert(rule(tagId))

    val observed = ruleDao.observeAllWithTag().first()

    assertEquals(1, observed.size)
    assertEquals("Дом", observed.first().tag.name)
  }

  private fun rule(tagId: Int) =
    ScheduleRuleEntity(
      tagId = tagId,
      days = "MON",
      startMinute = 600,
      endMinute = 660,
    )
}
