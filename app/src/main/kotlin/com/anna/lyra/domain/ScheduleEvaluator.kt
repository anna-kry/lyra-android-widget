package com.anna.lyra.domain

import com.anna.lyra.model.ScheduleRule
import java.time.LocalDateTime

/**
 * Проверка правил расписания.
 *
 * Правило действует, если текущий день входит в список дней и время попадает
 * в интервал [startMinute, endMinute): начало включительно, конец — нет.
 * То есть правило 10:00–11:00 уже не действует в 11:00.
 */
object ScheduleEvaluator {

  fun isActive(rule: ScheduleRule, dateTime: LocalDateTime): Boolean {
    if (dateTime.dayOfWeek !in rule.days) return false
    val minuteOfDay = dateTime.hour * 60 + dateTime.minute
    return minuteOfDay >= rule.startMinute && minuteOfDay < rule.endMinute
  }

  /** Правила, действующие в указанный момент. */
  fun activeRules(rules: List<ScheduleRule>, dateTime: LocalDateTime): List<ScheduleRule> =
    rules.filter { isActive(it, dateTime) }
}
