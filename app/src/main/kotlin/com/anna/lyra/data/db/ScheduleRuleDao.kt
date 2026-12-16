package com.anna.lyra.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Доступ к правилам расписания. */
@Dao
interface ScheduleRuleDao {

  /** Все правила вместе с тегами, с наблюдением за изменениями. */
  @Transaction
  @Query("SELECT * FROM schedule_rules ORDER BY tagId, startMinute, id")
  fun observeAllWithTag(): Flow<List<ScheduleRuleWithTag>>

  @Query("SELECT * FROM schedule_rules ORDER BY tagId, startMinute, id")
  suspend fun getAll(): List<ScheduleRuleEntity>

  /** Все правила с наблюдением за изменениями. */
  @Query("SELECT * FROM schedule_rules ORDER BY tagId, startMinute, id")
  fun observeAll(): Flow<List<ScheduleRuleEntity>>

  @Query("SELECT * FROM schedule_rules WHERE id = :id")
  suspend fun getById(id: Int): ScheduleRuleEntity?

  @Query("SELECT * FROM schedule_rules WHERE tagId = :tagId ORDER BY startMinute, id")
  suspend fun getByTagId(tagId: Int): List<ScheduleRuleEntity>

  @Insert
  suspend fun insert(rule: ScheduleRuleEntity): Long

  @Update
  suspend fun update(rule: ScheduleRuleEntity)

  @Delete
  suspend fun delete(rule: ScheduleRuleEntity)

  @Query("DELETE FROM schedule_rules WHERE id = :id")
  suspend fun deleteById(id: Int)
}
