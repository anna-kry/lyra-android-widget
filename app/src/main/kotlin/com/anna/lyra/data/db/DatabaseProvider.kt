package com.anna.lyra.data.db

import android.content.Context
import androidx.room.Room

/**
 * Простой доступ к базе данных приложения.
 *
 * Экземпляр базы один на приложение, поэтому здесь достаточно обычного синглтона
 * без внедрения зависимостей.
 */
object DatabaseProvider {

  @Volatile private var instance: LyraDatabase? = null

  fun get(context: Context): LyraDatabase =
    instance ?: synchronized(this) {
      instance ?: build(context).also { instance = it }
    }

  private fun build(context: Context): LyraDatabase =
    Room.databaseBuilder(context.applicationContext, LyraDatabase::class.java, LyraDatabase.NAME)
      .addMigrations(
        LyraDatabase.MIGRATION_1_2,
        LyraDatabase.MIGRATION_2_3,
        LyraDatabase.MIGRATION_3_4,
        LyraDatabase.MIGRATION_4_5,
      )
      .addCallback(LyraDatabase.seedCallback())
      .build()
}
