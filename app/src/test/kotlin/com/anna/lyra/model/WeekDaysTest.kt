package com.anna.lyra.model

import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Тесты хранения дней недели и времени в правилах. */
class WeekDaysTest {

  @Test
  fun days_areFormattedInWeekOrder() {
    val days = setOf(DayOfWeek.FRIDAY, DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)

    assertEquals("MON,WED,FRI", WeekDays.format(days))
  }

  @Test
  fun days_areParsedFromStoredFormat() {
    assertEquals(
      setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
      WeekDays.parse("MON,WED,FRI"),
    )
  }

  @Test
  fun unknownDayCodes_areIgnored() {
    assertEquals(setOf(DayOfWeek.MONDAY), WeekDays.parse("MON,XXX"))
  }

  @Test
  fun time_isFormattedWithLeadingZeros() {
    assertEquals("09:05", WeekDays.formatTime(9 * 60 + 5))
    assertEquals("23:59", WeekDays.formatTime(23 * 60 + 59))
  }

  @Test
  fun time_isParsedFromText() {
    assertEquals(9 * 60 + 5, WeekDays.parseTime("09:05"))
    assertEquals(10 * 60, WeekDays.parseTime("10:00"))
  }

  @Test
  fun invalidTime_isRejected() {
    assertNull(WeekDays.parseTime(""))
    assertNull(WeekDays.parseTime("25:00"))
    assertNull(WeekDays.parseTime("10:70"))
    assertNull(WeekDays.parseTime("abc"))
    assertNull(WeekDays.parseTime("10"))
  }
}
