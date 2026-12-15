package com.anna.lyra.domain

import com.anna.lyra.model.RestActivity
import kotlin.random.Random

/**
 * Выбор следующей активности из каталога.
 *
 * Правило простое: предыдущая активность исключается из выбора, если в каталоге есть
 * что-то ещё. Логика вынесена отдельно от экрана, чтобы её можно было расширять
 * (например, учитывать время суток или недавно показанные активности).
 */
object ActivitySelector {

  /**
   * Возвращает случайную активность, отличную от [previous].
   * Если в каталоге только одна активность, вернётся она же.
   */
  fun pickNext(
    catalog: List<RestActivity>,
    previous: RestActivity? = null,
    random: Random = Random.Default,
  ): RestActivity? {
    if (catalog.isEmpty()) return null

    val alternatives = catalog.filter { it.id != previous?.id }
    val pool = if (alternatives.isEmpty()) catalog else alternatives
    return pool[random.nextInt(pool.size)]
  }
}
