package com.anna.lyra.model

import java.time.DayOfWeek

/**
 * Правило доступности активности по расписанию.
 *
 * Правило привязано к тегу и действует в заданные дни недели в интервале
 * [startMinute, endMinute) — минуты от полуночи. Интервал относится к одним
 * календарным суткам, переход через полночь не поддерживается.
 *
 * @param id идентификатор правила
 * @param tagId тег, с которым связано правило
 * @param days дни недели, в которые правило действует
 * @param startMinute начало интервала в минутах от полуночи
 * @param endMinute конец интервала в минутах от полуночи
 */
data class ScheduleRule(
  val id: Int,
  val tagId: Int,
  val days: Set<DayOfWeek>,
  val startMinute: Int,
  val endMinute: Int,
)

/** Короткие коды дней недели для хранения в базе: MON, TUE, … */
object WeekDays {
  private val codes =
    mapOf(
      DayOfWeek.MONDAY to "MON",
      DayOfWeek.TUESDAY to "TUE",
      DayOfWeek.WEDNESDAY to "WED",
      DayOfWeek.THURSDAY to "THU",
      DayOfWeek.FRIDAY to "FRI",
      DayOfWeek.SATURDAY to "SAT",
      DayOfWeek.SUNDAY to "SUN",
    )

  private val byCode = codes.entries.associate { (day, code) -> code to day }

  /** Все дни недели в порядке недели. */
  val ordered: List<DayOfWeek> = DayOfWeek.entries.toList()

  fun code(day: DayOfWeek): String = codes.getValue(day)

  fun dayByCode(code: String): DayOfWeek? = byCode[code.trim().uppercase()]

  /** Разбор сохранённого списка дней: «MON,TUE». */
  fun parse(value: String): Set<DayOfWeek> =
    value.split(',').mapNotNull { dayByCode(it) }.toSet()

  /** Сохранение списка дней: «MON,TUE». */
  fun format(days: Set<DayOfWeek>): String =
    days.sortedBy { it.value }.joinToString(",") { code(it) }

  /** Минуты от полуночи в формат «ЧЧ:ММ». */
  fun formatTime(minuteOfDay: Int): String =
    "%02d:%02d".format(minuteOfDay / 60, minuteOfDay % 60)

  /** Разбор времени «ЧЧ:ММ» в минуты от полуночи. */
  fun parseTime(value: String): Int? {
    val parts = value.trim().split(":")
    if (parts.size != 2) return null
    val hours = parts[0].trim().toIntOrNull() ?: return null
    val minutes = parts[1].trim().toIntOrNull() ?: return null
    if (hours !in 0..23 || minutes !in 0..59) return null
    return hours * 60 + minutes
  }
}
