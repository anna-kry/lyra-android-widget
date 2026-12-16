package com.anna.lyra.domain

import com.anna.lyra.model.ActivityCategory
import com.anna.lyra.model.ActivitySource
import com.anna.lyra.model.RestActivity
import com.anna.lyra.model.ScheduleRule
import com.anna.lyra.model.Tag
import java.time.DayOfWeek
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Тесты доступности активностей в режиме «Только по расписанию». */
class ActivityAvailabilityTest {

  private val now = LocalDateTime.of(2026, 12, 14, 10, 30) // понедельник

  private val homeTag = Tag(id = 1, name = "Дом")
  private val workTag = Tag(id = 2, name = "Работа")

  private fun activity(id: Int, vararg tags: Tag) =
    RestActivity(
      id = id,
      title = "Активность $id",
      description = "Описание",
      duration = 5,
      category = ActivityCategory.REST,
      source = ActivitySource.USER,
      tags = tags.toList(),
    )

  private fun rule(tagId: Int, id: Int = 1) =
    ScheduleRule(
      id = id,
      tagId = tagId,
      days = setOf(DayOfWeek.MONDAY),
      startMinute = 10 * 60,
      endMinute = 11 * 60,
    )

  @Test
  fun withoutScheduleMode_allActivitiesAreAvailable() {
    val activities = listOf(activity(1, homeTag), activity(2), activity(3, workTag))

    val available =
      ActivityAvailability.availableActivities(
        activities = activities,
        rules = listOf(rule(homeTag.id)),
        dateTime = now,
        onlyScheduled = false,
      )

    assertEquals(listOf(1, 2, 3), available.map { it.id })
  }

  @Test
  fun scheduleMode_showsOnlyActivitiesWithActiveRule() {
    val activities = listOf(activity(1, homeTag), activity(2), activity(3, workTag))

    val available =
      ActivityAvailability.availableActivities(
        activities = activities,
        rules = listOf(rule(homeTag.id)),
        dateTime = now,
        onlyScheduled = true,
      )

    assertEquals(listOf(1), available.map { it.id })
  }

  @Test
  fun scheduleMode_activityWithoutTagsIsNotShown() {
    val available =
      ActivityAvailability.availableActivities(
        activities = listOf(activity(1)),
        rules = listOf(rule(homeTag.id)),
        dateTime = now,
        onlyScheduled = true,
      )

    assertTrue(available.isEmpty())
  }

  @Test
  fun scheduleMode_activityIsShownWhenAnyOfItsRulesActs() {
    val activities = listOf(activity(1, homeTag, workTag))

    val withHome = ActivityAvailability.availableActivities(activities, listOf(rule(homeTag.id)), now, onlyScheduled = true)
    val withWork = ActivityAvailability.availableActivities(activities, listOf(rule(workTag.id)), now, true)

    assertEquals(listOf(1), withHome.map { it.id })
    assertEquals(listOf(1), withWork.map { it.id })
  }

  @Test
  fun scheduleMode_activityIsHiddenWhenNoRuleActs() {
    val activities = listOf(activity(1, homeTag))
    val laterRule = rule(homeTag.id).copy(startMinute = 15 * 60, endMinute = 16 * 60)

    val available = ActivityAvailability.availableActivities(activities, listOf(laterRule), now, onlyScheduled = true)

    assertTrue(available.isEmpty())
  }

  @Test
  fun scheduleMode_ruleOutsideIntervalDoesNotShowActivity() {
    val activity = activity(1, homeTag)
    val laterRule = rule(homeTag.id).copy(startMinute = 15 * 60, endMinute = 16 * 60)

    assertFalse(ActivityAvailability.isScheduledNow(activity, listOf(laterRule), now))
  }

  @Test
  fun severalActiveRules_doNotDuplicateActivities() {
    val activities = listOf(activity(1, homeTag), activity(2, workTag))
    val rules = listOf(rule(homeTag.id, id = 1), rule(homeTag.id, id = 2), rule(workTag.id, id = 3))

    val available = ActivityAvailability.availableActivities(activities, rules, now, onlyScheduled = true)

    assertEquals(listOf(1, 2), available.map { it.id })
    assertEquals(available.size, available.map { it.id }.toSet().size)
  }

  @Test
  fun scheduleMode_withoutAnyRule_showsNothing() {
    val activities = listOf(activity(1, homeTag), activity(2))

    val available = ActivityAvailability.availableActivities(activities, emptyList(), now, onlyScheduled = true)

    assertTrue(available.isEmpty())
  }
}
