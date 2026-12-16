package com.anna.lyra.data.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.anna.lyra.model.RestActivity
import com.anna.lyra.model.Tag

/**
 * Тег активности.
 *
 * Название уникально: сравнение не учитывает регистр (колонка с COLLATE NOCASE),
 * пробелы по краям нормализуются перед сохранением.
 */
@Entity(
  tableName = "tags",
  indices = [Index(value = ["name"], unique = true)],
)
data class TagEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
)

/**
 * Связь активности и тега.
 *
 * У активности может быть несколько тегов, у тега — несколько активностей.
 * При удалении активности её связи удаляются автоматически (CASCADE),
 * при удалении тега удаляются только связи — сами активности остаются.
 */
@Entity(
  tableName = "activity_tags",
  primaryKeys = ["activityId", "tagId"],
  foreignKeys = [
    ForeignKey(
      entity = ActivityEntity::class,
      parentColumns = ["id"],
      childColumns = ["activityId"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = TagEntity::class,
      parentColumns = ["id"],
      childColumns = ["tagId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [Index("tagId")],
)
data class ActivityTagCrossRef(
  val activityId: Int,
  val tagId: Int,
)

fun TagEntity.toDomain(): Tag = Tag(id = id, name = name)

/** Активность вместе с назначенными тегами. */
data class ActivityWithTags(
  @Embedded val activity: ActivityEntity,
  @Relation(
    parentColumn = "id",
    entityColumn = "id",
    associateBy =
      Junction(
        value = ActivityTagCrossRef::class,
        parentColumn = "activityId",
        entityColumn = "tagId",
      ),
  )
  val tags: List<TagEntity>,
)

/** Преобразование активности с тегами в доменную модель. */
fun ActivityWithTags.toDomain(): RestActivity =
  activity.toDomain().copy(tags = tags.map { it.toDomain() })
