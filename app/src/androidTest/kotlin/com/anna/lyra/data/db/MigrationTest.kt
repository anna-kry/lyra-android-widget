package com.anna.lyra.data.db

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.anna.lyra.model.ActivitySource
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Проверка миграции базы с версии 1 на версию 2.
 *
 * База версии 1 создаётся вручную по схеме из app/schemas (1.json): с таблицей activities,
 * её индексами и таблицей room_master_table. Так проверяется именно обновление
 * существующей базы, а не создание новой.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

  private val databaseName = "lyra-migration-test.db"
  private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

  @Before
  fun setUp() {
    context.deleteDatabase(databaseName)
  }

  @After
  fun tearDown() {
    context.deleteDatabase(databaseName)
  }

  @Test
  fun migration_1_to_2_keepsExistingActivities() {
    createVersion1Database()

    val database =
      Room.databaseBuilder(context, LyraDatabase::class.java, databaseName)
        .addMigrations(LyraDatabase.MIGRATION_1_2)
        .build()

    try {
      val activities = runBlocking { database.activityDao().getAll() }

      assertEquals(2, activities.size)
      assertEquals("Размять плечи", activities.first { it.id == 1 }.title)
      assertEquals("Моя активность", activities.first { it.id == 11 }.title)
      assertEquals(ActivitySource.USER, activities.first { it.id == 11 }.source)
    } finally {
      database.close()
    }
  }

  @Test
  fun migration_1_to_2_createsTagTables() {
    createVersion1Database()

    val database =
      Room.databaseBuilder(context, LyraDatabase::class.java, databaseName)
        .addMigrations(LyraDatabase.MIGRATION_1_2)
        .build()

    try {
      val tagDao = database.tagDao()
      val tagId = runBlocking { tagDao.insert(TagEntity(name = "Дома")) }

      assertTrue(tagId > 0)
      runBlocking {
        tagDao.addTagToActivity(ActivityTagCrossRef(activityId = 1, tagId = tagId.toInt()))
      }
      assertEquals(listOf("Размять плечи"), runBlocking { tagDao.getActivitiesWithTag(tagId.toInt()) }.map { it.title })
    } finally {
      database.close()
    }
  }

  @Test
  fun migration_1_to_2_doesNotReseedBuiltInActivities() {
    createVersion1Database()

    val database =
      Room.databaseBuilder(context, LyraDatabase::class.java, databaseName)
        .addMigrations(LyraDatabase.MIGRATION_1_2)
        .build()

    try {
      val ids = runBlocking { database.activityDao().getAll() }.map { it.id }

      assertEquals(listOf(1, 11), ids)
    } finally {
      database.close()
    }
  }

  /** Создаёт базу данных ровно в том виде, в котором она была до версии 2. */
  private fun createVersion1Database() {
    val file = context.getDatabasePath(databaseName)
    file.parentFile?.mkdirs()
    val db = SQLiteDatabase.openOrCreateDatabase(file, null)
    try {
      db.execSQL(
        "CREATE TABLE IF NOT EXISTS `activities` (`id` INTEGER NOT NULL, `title` TEXT NOT NULL, " +
          "`description` TEXT NOT NULL, `duration` INTEGER NOT NULL, `category` TEXT NOT NULL, " +
          "`source` TEXT NOT NULL, PRIMARY KEY(`id`))"
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_activities_category` ON `activities` (`category`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_activities_source` ON `activities` (`source`)")
      db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
      db.execSQL(
        "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'ac6f80d22ddb3799719b78ff2108ba21')"
      )
      db.execSQL(
        "INSERT INTO activities (id, title, description, duration, category, source) " +
          "VALUES (1, 'Размять плечи', 'Поднимите плечи', 1, 'MOVEMENT', 'BUILT_IN')"
      )
      db.execSQL(
        "INSERT INTO activities (id, title, description, duration, category, source) " +
          "VALUES (11, 'Моя активность', 'Описание', 7, 'REST', 'USER')"
      )
      db.version = 1
    } finally {
      db.close()
    }
  }
}
