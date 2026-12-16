package com.anna.lyra.data

import com.anna.lyra.data.db.ActivityDao
import com.anna.lyra.data.db.CurrentSuggestionEntity
import com.anna.lyra.data.db.SuggestionDao
import com.anna.lyra.data.db.toDomain
import com.anna.lyra.domain.ActivitySelector
import com.anna.lyra.model.RestActivity

/**
 * Текущая подсказка, общая для приложения и виджета.
 *
 * Выбор активности один и тот же для обоих: используется [ActivitySelector],
 * поэтому виджет и главный экран показывают одну и ту же активность.
 */
object CurrentSuggestion {

  /** Сохранённая активность или null, если подсказка ещё не выбрана. */
  suspend fun load(activityDao: ActivityDao, suggestionDao: SuggestionDao): RestActivity? {
    val activityId = suggestionDao.get()?.activityId ?: return null
    return activityDao.getById(activityId)?.toDomain()
  }

  /** Сохраняет активность как текущую подсказку. */
  suspend fun save(suggestionDao: SuggestionDao, activity: RestActivity) {
    suggestionDao.set(CurrentSuggestionEntity(activityId = activity.id))
  }

  /**
   * Выбирает другую активность (не [previous]) и сохраняет её как текущую подсказку.
   */
  suspend fun next(
    activityDao: ActivityDao,
    suggestionDao: SuggestionDao,
    previous: RestActivity?,
  ): RestActivity? {
    val activities = activityDao.getAll().map { it.toDomain() }
    val next = ActivitySelector.pickNext(activities, previous) ?: return null
    save(suggestionDao, next)
    return next
  }
}
