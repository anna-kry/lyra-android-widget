package com.anna.lyra.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Доступ к таблице активностей. */
@Dao
interface ActivityDao {

  /** Все активности с наблюдением за изменениями: подходит для экранов. */
  @Query("SELECT * FROM activities ORDER BY id")
  fun observeAll(): Flow<List<ActivityEntity>>

  /** Все активности вместе с назначенными тегами. */
  @Transaction
  @Query("SELECT * FROM activities ORDER BY id")
  fun observeAllWithTags(): Flow<List<ActivityWithTags>>

  /** Все активности вместе с тегами для разовых операций, например обновления виджета. */
  @Transaction
  @Query("SELECT * FROM activities ORDER BY id")
  suspend fun getAllWithTags(): List<ActivityWithTags>

  @Query("SELECT * FROM activities ORDER BY id")
  suspend fun getAll(): List<ActivityEntity>

  @Query("SELECT * FROM activities WHERE id = :id")
  suspend fun getById(id: Int): ActivityEntity?

  /** Максимальный идентификатор в таблице: используется для генерации id новой активности. */
  @Query("SELECT MAX(id) FROM activities")
  suspend fun maxId(): Int?

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insert(activity: ActivityEntity): Long

  @Update
  suspend fun update(activity: ActivityEntity)

  @Delete
  suspend fun delete(activity: ActivityEntity)

  @Query("DELETE FROM activities WHERE id = :id")
  suspend fun deleteById(id: Int)
}
