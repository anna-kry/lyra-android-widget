package com.anna.lyra.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.anna.lyra.model.ActivityCategory
import com.anna.lyra.model.ActivitySource
import com.anna.lyra.model.RestActivity

/**
 * Запись таблицы активностей.
 *
 * Структура подготовлена на расширение: теги можно будет добавить отдельной таблицей
 * `tags` и таблицей связей `activity_tags`, не меняя саму `activities`.
 * Для этого достаточно будет добавить новые Entity в [LyraDatabase] и запросы в [ActivityDao].
 */
@Entity(
  tableName = "activities",
  indices = [Index("category"), Index("source")],
)
data class ActivityEntity(
  @PrimaryKey val id: Int,
  val title: String,
  val description: String,
  val duration: Int,
  val category: ActivityCategory,
  val source: ActivitySource,
)

fun ActivityEntity.toDomain(): RestActivity =
  RestActivity(
    id = id,
    title = title,
    description = description,
    duration = duration,
    category = category,
    source = source,
  )

fun RestActivity.toEntity(): ActivityEntity =
  ActivityEntity(
    id = id,
    title = title,
    description = description,
    duration = duration,
    category = category,
    source = source,
  )
