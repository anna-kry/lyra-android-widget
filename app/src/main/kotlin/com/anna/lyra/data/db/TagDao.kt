package com.anna.lyra.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Доступ к тегам и связям тегов с активностями. */
@Dao
interface TagDao {

  @Query("SELECT * FROM tags ORDER BY name")
  fun observeAll(): Flow<List<TagEntity>>

  @Query("SELECT * FROM tags ORDER BY name")
  suspend fun getAll(): List<TagEntity>

  @Query("SELECT * FROM tags WHERE id = :id")
  suspend fun getById(id: Int): TagEntity?

  /** Возвращает id нового тега или -1, если тег с таким названием уже есть. */
  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insert(tag: TagEntity): Long

  @Update
  suspend fun update(tag: TagEntity)

  @Query("DELETE FROM tags WHERE id = :id")
  suspend fun deleteById(id: Int)

  /** Теги конкретной активности. */
  @Query(
    "SELECT tags.* FROM tags INNER JOIN activity_tags ON tags.id = activity_tags.tagId " +
      "WHERE activity_tags.activityId = :activityId ORDER BY tags.name"
  )
  suspend fun getTagsForActivity(activityId: Int): List<TagEntity>

  /** Идентификаторы тегов конкретной активности. */
  @Query("SELECT tagId FROM activity_tags WHERE activityId = :activityId")
  suspend fun getTagIdsForActivity(activityId: Int): List<Int>

  /** Назначить тег активности. Повторное назначение игнорируется. */
  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun addTagToActivity(crossRef: ActivityTagCrossRef)

  /** Снять тег с активности. */
  @Query("DELETE FROM activity_tags WHERE activityId = :activityId AND tagId = :tagId")
  suspend fun removeTagFromActivity(activityId: Int, tagId: Int)

  /** Снять с активности все теги. */
  @Query("DELETE FROM activity_tags WHERE activityId = :activityId")
  suspend fun clearActivityTags(activityId: Int)

  /** Активности с указанным тегом. */
  @Query(
    "SELECT activities.* FROM activities INNER JOIN activity_tags ON activities.id = activity_tags.activityId " +
      "WHERE activity_tags.tagId = :tagId ORDER BY activities.id"
  )
  suspend fun getActivitiesWithTag(tagId: Int): List<ActivityEntity>
}
