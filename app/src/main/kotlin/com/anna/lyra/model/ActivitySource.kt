package com.anna.lyra.model

/**
 * Источник активности.
 *
 * BUILT_IN — встроена в приложение и заполняется в базу при первом запуске.
 * USER — добавлена пользователем.
 */
enum class ActivitySource {
  BUILT_IN,
  USER,
}
