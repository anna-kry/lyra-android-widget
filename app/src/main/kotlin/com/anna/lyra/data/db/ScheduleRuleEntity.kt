package com.anna.lyra.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.anna.lyra.model.ScheduleRule
import com.anna.lyra.model.WeekDays

/**
 * Правило доступности активности по расписанию.
 *
 * Дни недели хранятся списком кодов «MON,TUE», время — минутами от полуночи:
 * так его удобно сравнивать и редактировать.
 * При удалении тега его правила удаляются автоматически (CASCADE).
 */
@Entity(
  tableName = "schedule_rules",
  foreignKeys = [
    ForeignKey(
      entity = TagEntity::class,
      parentColumns = ["id"],
      childColumns = ["tagId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [Index("tagId")],
)
data class ScheduleRuleEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val tagId: Int,
  val days: String,
  val startMinute: Int,
  val endMinute: Int,
)

/** Правило вместе с тегом, к которому оно привязано. */
data class ScheduleRuleWithTag(
  @Embedded val rule: ScheduleRuleEntity,
  @Relation(parentColumn = "tagId", entityColumn = "id")
  val tag: TagEntity,
)

fun ScheduleRuleEntity.toDomain(): ScheduleRule =
  ScheduleRule(
    id = id,
    tagId = tagId,
    days = WeekDays.parse(days),
    startMinute = startMinute,
    endMinute = endMinute,
  )

fun ScheduleRule.toEntity(): ScheduleRuleEntity =
  ScheduleRuleEntity(
    id = id,
    tagId = tagId,
    days = WeekDays.format(days),
    startMinute = startMinute,
    endMinute = endMinute,
  )
