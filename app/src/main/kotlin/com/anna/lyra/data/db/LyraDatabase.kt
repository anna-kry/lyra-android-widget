package com.anna.lyra.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * База данных Lyra.
 *
 * Версия схемы — 2. При изменении структуры нужно будет добавить миграцию
 * и обновить версию (экспортированная схема лежит в app/schemas).
 */
@Database(
  entities = [ActivityEntity::class, TagEntity::class, ActivityTagCrossRef::class],
  version = 2,
)
abstract class LyraDatabase : RoomDatabase() {

  abstract fun activityDao(): ActivityDao

  abstract fun tagDao(): TagDao

  companion object {
    const val NAME = "lyra.db"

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
