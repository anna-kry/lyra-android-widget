package com.anna.lyra.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * База данных Lyra.
 *
 * Версия схемы — 1. При изменении структуры нужно будет добавить миграцию
 * и обновить версию (экспортированная схема лежит в app/schemas).
 */
@Database(
  entities = [ActivityEntity::class],
  version = 1,
)
abstract class LyraDatabase : RoomDatabase() {

  abstract fun activityDao(): ActivityDao

  companion object {
    const val NAME = "lyra.db"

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
