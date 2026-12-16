package com.anna.lyra.model

/**
 * Ввод времени в форме правила.
 *
 * Пользователь вводит только цифры, двоеточие подставляется само, а некорректное
 * значение (например, 25 часов) не принимается.
 */
object TimeInput {

  private const val MINUTES_IN_DAY = 24 * 60

  /** Подставляет двоеточие в набранные цифры: «0930» → «09:30». */
  fun format(digits: String): String {
    val clean = digits.filter { it.isDigit() }.take(4)
    return when (clean.length) {
      0, 1, 2 -> clean
      3 -> "${clean.substring(0, 2)}:${clean[2]}"
      else -> "${clean.substring(0, 2)}:${clean.substring(2, 4)}"
    }
  }

  /** Цифры из готового времени «ЧЧ:ММ». */
  fun digitsOf(time: String): String = time.filter { it.isDigit() }.take(4)

  /**
   * Проверяет, что из набранных цифр получается корректное время.
   *
   * Час не может быть больше 23, а минуты — больше 59.
   */
  fun isValid(digits: String): Boolean {
    val clean = digits.filter { it.isDigit() }
    if (clean.length > 4) return false
    if (clean.length >= 2 && clean.substring(0, 2).toInt() > 23) return false
    if (clean.length >= 3 && (clean[2] - '0') > 5) return false
    if (clean.length == 4 && clean.substring(2, 4).toInt() > 59) return false
    return true
  }

  /** Минуты от полуночи из четырёх цифр; null, если время не дописано или некорректно. */
  fun parseDigits(digits: String): Int? {
    val clean = digits.filter { it.isDigit() }
    if (clean.length != 4 || !isValid(clean)) return null
    return clean.substring(0, 2).toInt() * 60 + clean.substring(2, 4).toInt()
  }

  /** Сдвигает время на указанное число минут в пределах суток: «23:50» + 10 → «00:00». */
  fun shiftDigits(digits: String, deltaMinutes: Int): String {
    val clean = digits.filter { it.isDigit() }.take(4)
    val base =
      when (clean.length) {
        0 -> 0
        1 -> (clean[0] - '0') * 60
        2 -> clean.toInt() * 60
        3 -> clean.substring(0, 2).toInt() * 60 + (clean[2] - '0') * 10
        else -> clean.substring(0, 2).toInt() * 60 + clean.substring(2, 4).toInt()
      }
    val shifted = ((base + deltaMinutes) % MINUTES_IN_DAY + MINUTES_IN_DAY) % MINUTES_IN_DAY
    return "%02d%02d".format(shifted / 60, shifted % 60)
  }
}
