package com.anna.lyra.domain

import com.anna.lyra.model.RestActivity
import com.anna.lyra.model.ScheduleRule
import java.time.LocalDateTime

/**
 * Доступность активностей с учётом расписания.
 *
 * Расписание не меняет сами активности: оно определяет, какие из них показывать
 * в режиме «Только по расписанию». Активность попадает в этот режим, если у неё есть
 * тег, для которого сейчас действует правило. Активности без тегов в этом режиме
 * не показываются.
 */
object ActivityAvailability {

  /** Действует ли сейчас расписание хотя бы для одного из тегов активности. */
  fun isScheduledNow(
    activity: RestActivity,
    rules: List<ScheduleRule>,
    dateTime: LocalDateTime,
  ): Boolean {
    val tagIds = activity.tags.map { it.id }.toSet()
    return rules.any { rule ->
      rule.tagId in tagIds && ScheduleEvaluator.isActive(rule, dateTime)
    }
  }

  /**
   * Активности, доступные для рекомендации.
   *
   * @param onlyScheduled если true — только активности, для которых сейчас действует
   *   расписание; иначе — все активности
   */
  fun availableActivities(
    activities: List<RestActivity>,
    rules: List<ScheduleRule>,
    dateTime: LocalDateTime,
    onlyScheduled: Boolean,
  ): List<RestActivity> =
    if (!onlyScheduled) {
      activities
    } else {
      activities.filter { isScheduledNow(it, rules, dateTime) }
    }
}
