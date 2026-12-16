package com.anna.lyra.data

import android.content.Context

/** Небольшие настройки фильтра, общие для главного экрана и виджета. */
object ActivityFilterPreferences {
  private const val PREFERENCES_NAME = "lyra_activity_filter"
  private const val ONLY_SCHEDULED_KEY = "only_scheduled"

  fun isOnlyScheduled(context: Context): Boolean =
    context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
      .getBoolean(ONLY_SCHEDULED_KEY, false)

  fun setOnlyScheduled(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(ONLY_SCHEDULED_KEY, enabled)
      .apply()
  }
}
