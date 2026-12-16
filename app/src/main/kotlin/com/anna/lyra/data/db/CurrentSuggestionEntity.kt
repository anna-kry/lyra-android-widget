package com.anna.lyra.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Текущая подсказка — одна на всё приложение.
 *
 * Хранится в базе, чтобы приложение и виджет показывали одну и ту же активность:
 * приложение пишет сюда выбранную активность, виджет читает её.
 */
@Entity(tableName = "current_suggestion")
data class CurrentSuggestionEntity(
  @PrimaryKey val id: Int = SINGLETON_ID,
  val activityId: Int,
) {
  companion object {
    const val SINGLETON_ID = 1
  }
}

@Dao
interface SuggestionDao {

  /** id текущей активности; null, если подсказка ещё не выбрана. */
  @Query("SELECT activityId FROM current_suggestion WHERE id = ${CurrentSuggestionEntity.SINGLETON_ID}")
  fun observeCurrentActivityId(): Flow<Int?>

  @Query("SELECT * FROM current_suggestion WHERE id = ${CurrentSuggestionEntity.SINGLETON_ID}")
  suspend fun get(): CurrentSuggestionEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun set(suggestion: CurrentSuggestionEntity)
}
