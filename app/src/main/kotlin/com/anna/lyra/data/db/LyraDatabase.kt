package com.anna.lyra.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * База данных Lyra.
 *
 * Версия схемы — 4. При изменении структуры нужно будет добавить миграцию
 * и обновить версию (экспортированная схема лежит в app/schemas).
 */
@Database(
  entities = [
    ActivityEntity::class,
    TagEntity::class,
    ActivityTagCrossRef::class,
    ScheduleRuleEntity::class,
    CurrentSuggestionEntity::class,
  ],
  version = 5,
)
abstract class LyraDatabase : RoomDatabase() {

  abstract fun activityDao(): ActivityDao

  abstract fun tagDao(): TagDao

  abstract fun scheduleRuleDao(): ScheduleRuleDao

  abstract fun suggestionDao(): SuggestionDao

  companion object {
    const val NAME = "lyra.db"

    /** Прежний служебный тег: заменён переключателем «Только по расписанию». */
    private const val LEGACY_SERVICE_TAG = "По расписанию"

    /**
     * Миграция 1 → 2: добавляет таблицы тегов и связей с активностями.
     *
     * Данные в таблице activities не затрагиваются — все активности и их
     * пользовательские правки сохраняются.
     */
    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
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
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_activity_tags_tagId` ON `activity_tags` (`tagId`)"
        )
      }
    }

    /**
     * Миграция 2 → 3: добавляет таблицу правил расписания.
     *
     * Активности, теги и связи между ними сохраняются без изменений.
     */
    val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "CREATE TABLE IF NOT EXISTS `schedule_rules` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "`tagId` INTEGER NOT NULL, `days` TEXT NOT NULL, `startMinute` INTEGER NOT NULL, " +
            "`endMinute` INTEGER NOT NULL, " +
            "FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_schedule_rules_tagId` ON `schedule_rules` (`tagId`)"
        )
      }
    }

    /**
     * Миграция 3 → 4: убирает прежний служебный тег «По расписанию».
     *
     * Теперь режим «Только по расписанию» включается переключателем на главном экране,
     * поэтому тег больше не нужен. Связи с активностями удаляются каскадом.
     * Активности, теги и правила расписания сохраняются.
     */
    val MIGRATION_3_4 = object : Migration(3, 4) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "DELETE FROM `tags` WHERE `name` = ?",
          arrayOf<Any?>(LEGACY_SERVICE_TAG),
        )
      }
    }

    /**
     * Миграция 4 → 5: добавляет хранение текущей подсказки.
     *
     * Одной строкой в базе приложение и виджет синхронизируются: показывают одну
     * и ту же активность. Существующие данные не затрагиваются.
     */
    val MIGRATION_4_5 = object : Migration(4, 5) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "CREATE TABLE IF NOT EXISTS `current_suggestion` (`id` INTEGER NOT NULL, " +
            "`activityId` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
      }
    }

    /**
     * Заполняет базу встроенными активностями ровно один раз — в момент создания файла базы.
     *
     * Так встроенные записи не добавляются повторно при каждом запуске, пользовательские
     * записи не затрагиваются, а правки встроенных активностей не перезаписываются.
     */
    fun seedCallback(): Callback = object : Callback() {
      override fun onCreate(db: SupportSQLiteDatabase) {
        ActivitySeed.builtIn.forEach { activity ->
          val args: Array<Any?> = arrayOf(
            activity.id,
            activity.title,
            activity.description,
            activity.duration,
            activity.category.name,
            activity.source.name,
          )
          db.execSQL(
            "INSERT OR IGNORE INTO activities (id, title, description, duration, category, source) " +
              "VALUES (?, ?, ?, ?, ?, ?)",
            args,
          )
        }
      }
    }
  }
}
