package com.anna.lyra.data.db

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.anna.lyra.model.ActivitySource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
        .addMigrations(
          LyraDatabase.MIGRATION_1_2,
          LyraDatabase.MIGRATION_2_3,
          LyraDatabase.MIGRATION_3_4,
          LyraDatabase.MIGRATION_4_5,
        )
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
        .addMigrations(
          LyraDatabase.MIGRATION_1_2,
          LyraDatabase.MIGRATION_2_3,
          LyraDatabase.MIGRATION_3_4,
          LyraDatabase.MIGRATION_4_5,
        )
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
        .addMigrations(
          LyraDatabase.MIGRATION_1_2,
          LyraDatabase.MIGRATION_2_3,
          LyraDatabase.MIGRATION_3_4,
          LyraDatabase.MIGRATION_4_5,
        )
        .build()

    try {
      val ids = runBlocking { database.activityDao().getAll() }.map { it.id }

      assertEquals(listOf(1, 11), ids)
    } finally {
      database.close()
    }
  }

  @Test
  fun migration_2_to_3_keepsActivitiesAndTags() {
    createVersion2Database()

    val database =
      Room.databaseBuilder(context, LyraDatabase::class.java, databaseName)
        .addMigrations(
          LyraDatabase.MIGRATION_1_2,
          LyraDatabase.MIGRATION_2_3,
          LyraDatabase.MIGRATION_3_4,
          LyraDatabase.MIGRATION_4_5,
        )
        .build()

    try {
      val activities = runBlocking { database.activityDao().getAll() }
      val tags = runBlocking { database.tagDao().getAll() }

      assertEquals(2, activities.size)
      assertEquals("Моя активность", activities.first { it.id == 11 }.title)
      assertEquals(ActivitySource.USER, activities.first { it.id == 11 }.source)
      assertTrue(tags.any { it.name == "Дом" })
      assertTrue(runBlocking { database.scheduleRuleDao().getAll() }.isEmpty())
    } finally {
      database.close()
    }
  }

  @Test
  fun migration_2_to_3_keepsTagAssignments() {
    createVersion2Database()

    val database =
      Room.databaseBuilder(context, LyraDatabase::class.java, databaseName)
        .addMigrations(
          LyraDatabase.MIGRATION_1_2,
          LyraDatabase.MIGRATION_2_3,
          LyraDatabase.MIGRATION_3_4,
          LyraDatabase.MIGRATION_4_5,
        )
        .build()

    try {
      val tagsWithActivity = runBlocking { database.activityDao().observeAllWithTags().first() }

      assertEquals(2, tagsWithActivity.size)
      assertTrue(tagsWithActivity.first { it.activity.id == 11 }.tags.any { it.name == "Дом" })
    } finally {
      database.close()
    }
  }

  @Test
  fun migration_2_to_3_allowsCreatingRules() {
    createVersion2Database()

    val database =
      Room.databaseBuilder(context, LyraDatabase::class.java, databaseName)
        .addMigrations(
          LyraDatabase.MIGRATION_1_2,
          LyraDatabase.MIGRATION_2_3,
          LyraDatabase.MIGRATION_3_4,
          LyraDatabase.MIGRATION_4_5,
        )
        .build()

    try {
      val tagId = runBlocking { database.tagDao().getAll().first { it.name == "Дом" } }.id
      val ruleId =
        runBlocking {
          database.scheduleRuleDao().insert(
            ScheduleRuleEntity(
              tagId = tagId,
              days = "MON,TUE",
              startMinute = 600,
              endMinute = 660,
            )
          )
        }

      assertTrue(ruleId > 0)
      assertEquals(1, runBlocking { database.scheduleRuleDao().getAll() }.size)
    } finally {
      database.close()
    }
  }

  @Test
  fun migration_3_to_4_removesLegacyServiceTag() {
    createVersion3Database()

    val database =
      Room.databaseBuilder(context, LyraDatabase::class.java, databaseName)
        .addMigrations(
          LyraDatabase.MIGRATION_1_2,
          LyraDatabase.MIGRATION_2_3,
          LyraDatabase.MIGRATION_3_4,
          LyraDatabase.MIGRATION_4_5,
        )
        .build()

    try {
      val tags = runBlocking { database.tagDao().getAll() }

      // Прежний служебный тег удалён, обычные теги, активности и правила остались.
      assertTrue(tags.none { it.name == "По расписанию" })
      assertTrue(tags.any { it.name == "Дом" })
      assertEquals(2, runBlocking { database.activityDao().getAll() }.size)
      assertEquals(1, runBlocking { database.scheduleRuleDao().getAll() }.size)

      // Связь удалённого тега с активностью исчезла.
      val withTags = runBlocking { database.activityDao().observeAllWithTags().first() }
      assertTrue(withTags.first { it.activity.id == 11 }.tags.none { it.name == "По расписанию" })
      assertTrue(withTags.first { it.activity.id == 11 }.tags.any { it.name == "Дом" })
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

  /** Создаёт базу данных ровно в том виде, в котором она была до версии 3. */
  private fun createVersion2Database() {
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
      db.execSQL(
        "CREATE TABLE IF NOT EXISTS `tags` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
          "`name` TEXT NOT NULL COLLATE NOCASE)"
      )
      db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tags_name` ON `tags` (`name`)")
      db.execSQL(
        "CREATE TABLE IF NOT EXISTS `activity_tags` (`activityId` INTEGER NOT NULL, " +
          "`tagId` INTEGER NOT NULL, PRIMARY KEY(`activityId`, `tagId`), " +
          "FOREIGN KEY(`activityId`) REFERENCES `activities`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
          "FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_activity_tags_tagId` ON `activity_tags` (`tagId`)")
      db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
      db.execSQL(
        "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '6a6a3711662d45ce12701d1e7c01e226')"
      )
      db.execSQL(
        "INSERT INTO activities (id, title, description, duration, category, source) " +
          "VALUES (1, 'Размять плечи', 'Поднимите плечи', 1, 'MOVEMENT', 'BUILT_IN')"
      )
      db.execSQL(
        "INSERT INTO activities (id, title, description, duration, category, source) " +
          "VALUES (11, 'Моя активность', 'Описание', 7, 'REST', 'USER')"
      )
      db.execSQL("INSERT INTO tags (name) VALUES ('Дом')")
      db.execSQL("INSERT INTO tags (name) VALUES ('По расписанию')")
      db.execSQL("INSERT INTO activity_tags (activityId, tagId) VALUES (11, 1)")
      db.execSQL("INSERT INTO activity_tags (activityId, tagId) VALUES (11, 2)")
      db.version = 2
    } finally {
      db.close()
    }
  }

  @Test
  fun migration_4_to_5_addsSuggestionTable() {
    createVersion4Database()

    val database =
      Room.databaseBuilder(context, LyraDatabase::class.java, databaseName)
        .addMigrations(
          LyraDatabase.MIGRATION_1_2,
          LyraDatabase.MIGRATION_2_3,
          LyraDatabase.MIGRATION_3_4,
          LyraDatabase.MIGRATION_4_5,
        )
        .build()

    try {
      // Данные и теги на месте, новая таблица подсказки пуста и работает.
      assertEquals(2, runBlocking { database.activityDao().getAll() }.size)
      assertTrue(runBlocking { database.tagDao().getAll() }.any { it.name == "Дом" })
      assertNull(runBlocking { database.suggestionDao().get() })

      runBlocking {
        database.suggestionDao().set(
          com.anna.lyra.data.db.CurrentSuggestionEntity(activityId = 11)
        )
      }
      assertEquals(11, runBlocking { database.suggestionDao().get() }?.activityId)
    } finally {
      database.close()
    }
  }

  /** Создаёт базу данных ровно в том виде, в котором она была до версии 5. */
  private fun createVersion4Database() {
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
      db.execSQL(
        "CREATE TABLE IF NOT EXISTS `tags` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
          "`name` TEXT NOT NULL COLLATE NOCASE)"
      )
      db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tags_name` ON `tags` (`name`)")
      db.execSQL(
        "CREATE TABLE IF NOT EXISTS `activity_tags` (`activityId` INTEGER NOT NULL, " +
          "`tagId` INTEGER NOT NULL, PRIMARY KEY(`activityId`, `tagId`), " +
          "FOREIGN KEY(`activityId`) REFERENCES `activities`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
          "FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_activity_tags_tagId` ON `activity_tags` (`tagId`)")
      db.execSQL(
        "CREATE TABLE IF NOT EXISTS `schedule_rules` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
          "`tagId` INTEGER NOT NULL, `days` TEXT NOT NULL, `startMinute` INTEGER NOT NULL, " +
          "`endMinute` INTEGER NOT NULL, " +
          "FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
      )
      db.execSQL(
        "CREATE INDEX IF NOT EXISTS `index_schedule_rules_tagId` ON `schedule_rules` (`tagId`)"
      )
      db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
      db.execSQL(
        "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '479e9d7a6fc3dd09fe3f9e7771c17371')"
      )
      db.execSQL(
        "INSERT INTO activities (id, title, description, duration, category, source) " +
          "VALUES (1, 'Размять плечи', 'Поднимите плечи', 1, 'MOVEMENT', 'BUILT_IN')"
      )
      db.execSQL(
        "INSERT INTO activities (id, title, description, duration, category, source) " +
          "VALUES (11, 'Моя активность', 'Описание', 7, 'REST', 'USER')"
      )
      db.execSQL("INSERT INTO tags (name) VALUES ('Дом')")
      db.execSQL("INSERT INTO activity_tags (activityId, tagId) VALUES (11, 1)")
      db.version = 4
    } finally {
      db.close()
    }
  }

  /** Создаёт базу данных ровно в том виде, в котором она была до версии 4. */
  private fun createVersion3Database() {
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
      db.execSQL(
        "CREATE TABLE IF NOT EXISTS `tags` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
          "`name` TEXT NOT NULL COLLATE NOCASE)"
      )
      db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tags_name` ON `tags` (`name`)")
      db.execSQL(
        "CREATE TABLE IF NOT EXISTS `activity_tags` (`activityId` INTEGER NOT NULL, " +
          "`tagId` INTEGER NOT NULL, PRIMARY KEY(`activityId`, `tagId`), " +
          "FOREIGN KEY(`activityId`) REFERENCES `activities`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
          "FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_activity_tags_tagId` ON `activity_tags` (`tagId`)")
      db.execSQL(
        "CREATE TABLE IF NOT EXISTS `schedule_rules` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
          "`tagId` INTEGER NOT NULL, `days` TEXT NOT NULL, `startMinute` INTEGER NOT NULL, " +
          "`endMinute` INTEGER NOT NULL, " +
          "FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
      )
      db.execSQL(
        "CREATE INDEX IF NOT EXISTS `index_schedule_rules_tagId` ON `schedule_rules` (`tagId`)"
      )
      db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
      db.execSQL(
        "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '479e9d7a6fc3dd09fe3f9e7771c17371')"
      )
      db.execSQL(
        "INSERT INTO activities (id, title, description, duration, category, source) " +
          "VALUES (1, 'Размять плечи', 'Поднимите плечи', 1, 'MOVEMENT', 'BUILT_IN')"
      )
      db.execSQL(
        "INSERT INTO activities (id, title, description, duration, category, source) " +
          "VALUES (11, 'Моя активность', 'Описание', 7, 'REST', 'USER')"
      )
      db.execSQL("INSERT INTO tags (name) VALUES ('Дом')")
      db.execSQL("INSERT INTO activity_tags (activityId, tagId) VALUES (11, 1)")
      db.execSQL("INSERT INTO tags (name) VALUES ('По расписанию')")
      db.execSQL("INSERT INTO activity_tags (activityId, tagId) VALUES (11, 2)")
      db.execSQL(
        "INSERT INTO schedule_rules (tagId, days, startMinute, endMinute) VALUES (1, 'MON', 540, 660)"
      )
      db.version = 3
    } finally {
      db.close()
    }
  }
}
