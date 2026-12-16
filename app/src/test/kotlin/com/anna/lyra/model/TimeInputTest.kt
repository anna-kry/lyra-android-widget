package com.anna.lyra.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Тесты маски ввода времени. */
class TimeInputTest {

  @Test
  fun format_insertsColon() {
    assertEquals("", TimeInput.format(""))
    assertEquals("9", TimeInput.format("9"))
    assertEquals("09", TimeInput.format("09"))
    assertEquals("09:3", TimeInput.format("093"))
    assertEquals("09:30", TimeInput.format("0930"))
  }

  @Test
  fun format_ignoresExtraCharacters() {
    assertEquals("09:30", TimeInput.format("09:30"))
    assertEquals("09:30", TimeInput.format("0930"))
  }

  @Test
  fun digitsOf_removesColon() {
    assertEquals("0930", TimeInput.digitsOf("09:30"))
    assertEquals("0930", TimeInput.digitsOf("0930"))
  }

  @Test
  fun isValid_rejectsMoreThan23Hours() {
    assertFalse(TimeInput.isValid("24"))
    assertFalse(TimeInput.isValid("25"))
    assertFalse(TimeInput.isValid("2400"))
    assertTrue(TimeInput.isValid("23"))
    assertTrue(TimeInput.isValid("2300"))
  }

  @Test
  fun isValid_rejectsInvalidMinutes() {
    assertFalse(TimeInput.isValid("0960"))
    assertFalse(TimeInput.isValid("096"))
    assertTrue(TimeInput.isValid("0959"))
    assertTrue(TimeInput.isValid("095"))
  }

  @Test
  fun isValid_rejectsMoreThanFourDigits() {
    assertFalse(TimeInput.isValid("09305"))
    assertTrue(TimeInput.isValid("0930"))
  }

  @Test
  fun parseDigits_requiresCompleteTime() {
    assertEquals(570, TimeInput.parseDigits("0930"))
    assertNull(TimeInput.parseDigits("093"))
    assertNull(TimeInput.parseDigits(""))
    assertNull(TimeInput.parseDigits("2500"))
  }

  @Test
  fun shiftDigits_addsAndRemovesTenMinutes() {
    assertEquals("0910", TimeInput.shiftDigits("0900", 10))
    assertEquals("0850", TimeInput.shiftDigits("0900", -10))
  }

  @Test
  fun shiftDigits_wrapsAroundDay() {
    assertEquals("0000", TimeInput.shiftDigits("2350", 10))
    assertEquals("2350", TimeInput.shiftDigits("0000", -10))
  }

  @Test
  fun shiftDigits_worksWithEmptyValue() {
    assertEquals("0010", TimeInput.shiftDigits("", 10))
    assertEquals("2350", TimeInput.shiftDigits("", -10))
  }

  @Test
  fun shiftDigits_keepsValidTime() {
    val shifted = TimeInput.shiftDigits("2359", 1)

    assertEquals("0000", shifted)
    assertTrue(TimeInput.isValid(shifted))
  }
}
