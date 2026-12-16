package com.anna.lyra.domain

import com.anna.lyra.model.ScheduleRule
import java.time.DayOfWeek
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Тесты проверки правил расписания. Время передаётся явно, реальные часы не используются. */
class ScheduleEvaluatorTest {

  private fun rule(
    days: Set<DayOfWeek>,
    startMinute: Int = 10 * 60,
    endMinute: Int = 11 * 60,
    id: Int = 1,
    tagId: Int = 1,
  ) = ScheduleRule(
    id = id,
    tagId = tagId,
    days = days,
    startMinute = startMinute,
    endMinute = endMinute,
  )

  private fun moment(
    day: DayOfWeek,
    hour: Int,
    minute: Int,
  ): LocalDateTime = LocalDateTime.of(2026, 12, 14, hour, minute).let {
    // 2026-12-14 — понедельник; сдвигаем на нужный день недели.
    val shift = (day.value - 1).toLong()
    it.plusDays(shift)
  }

  @Test
  fun rule_isActiveOnChosenDayInsideInterval() {
    val rule = rule(setOf(DayOfWeek.MONDAY))

    assertTrue(ScheduleEvaluator.isActive(rule, moment(DayOfWeek.MONDAY, 10, 30)))
  }

  @Test
  fun rule_isNotActiveOnUnchosenDay() {
    val rule = rule(setOf(DayOfWeek.MONDAY))

    assertFalse(ScheduleEvaluator.isActive(rule, moment(DayOfWeek.TUESDAY, 10, 30)))
  }

  @Test
  fun rule_isNotActiveBeforeStart() {
    val rule = rule(setOf(DayOfWeek.MONDAY))

    assertFalse(ScheduleEvaluator.isActive(rule, moment(DayOfWeek.MONDAY, 9, 59)))
  }

  @Test
  fun rule_isActiveExactlyAtStart() {
    val rule = rule(setOf(DayOfWeek.MONDAY))

    assertTrue(ScheduleEvaluator.isActive(rule, moment(DayOfWeek.MONDAY, 10, 0)))
  }

  @Test
  fun rule_isNotActiveExactlyAtEnd() {
    val rule = rule(setOf(DayOfWeek.MONDAY))

    assertFalse(ScheduleEvaluator.isActive(rule, moment(DayOfWeek.MONDAY, 11, 0)))
  }

  @Test
  fun rule_isActiveOneMinuteBeforeEnd() {
    val rule = rule(setOf(DayOfWeek.MONDAY))

    assertTrue(ScheduleEvaluator.isActive(rule, moment(DayOfWeek.MONDAY, 10, 59)))
  }

  @Test
  fun rule_isActiveOnEveryChosenDay() {
    val rule = rule(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY))

    assertTrue(ScheduleEvaluator.isActive(rule, moment(DayOfWeek.MONDAY, 10, 0)))
    assertTrue(ScheduleEvaluator.isActive(rule, moment(DayOfWeek.WEDNESDAY, 10, 0)))
    assertTrue(ScheduleEvaluator.isActive(rule, moment(DayOfWeek.FRIDAY, 10, 0)))
    assertFalse(ScheduleEvaluator.isActive(rule, moment(DayOfWeek.TUESDAY, 10, 0)))
  }

  @Test
  fun severalRulesForOneTag_areEvaluatedIndependently() {
    val rules =
      listOf(
        rule(setOf(DayOfWeek.MONDAY), startMinute = 9 * 60, endMinute = 10 * 60, id = 1),
        rule(setOf(DayOfWeek.MONDAY), startMinute = 15 * 60, endMinute = 16 * 60, id = 2),
      )

    assertTrue(ScheduleEvaluator.isActive(rules[0], moment(DayOfWeek.MONDAY, 9, 30)))
    assertFalse(ScheduleEvaluator.isActive(rules[0], moment(DayOfWeek.MONDAY, 15, 30)))
    assertTrue(ScheduleEvaluator.isActive(rules[1], moment(DayOfWeek.MONDAY, 15, 30)))
    assertFalse(ScheduleEvaluator.isActive(rules[1], moment(DayOfWeek.MONDAY, 12, 0)))
  }

  @Test
  fun activeRules_returnsOnlyRulesActingNow() {
    val rules =
      listOf(
        rule(setOf(DayOfWeek.MONDAY), startMinute = 9 * 60, endMinute = 10 * 60, id = 1),
        rule(setOf(DayOfWeek.MONDAY), startMinute = 15 * 60, endMinute = 16 * 60, id = 2),
        rule(setOf(DayOfWeek.TUESDAY), startMinute = 9 * 60, endMinute = 10 * 60, id = 3),
      )

    val active = ScheduleEvaluator.activeRules(rules, moment(DayOfWeek.MONDAY, 9, 30))

    assertEquals(listOf(1), active.map { it.id })
  }
}
