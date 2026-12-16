package com.anna.lyra.model

/**
 * Одна активность из каталога Lyra.
 *
 * @param id уникальный идентификатор активности
 * @param title название активности
 * @param description короткая инструкция, что сделать
 * @param duration примерная продолжительность в минутах
 * @param category категория активности
 * @param source откуда взялась активность: встроенная или пользовательская
 * @param tags назначенные теги
 */
data class RestActivity(
  val id: Int,
  val title: String,
  val description: String,
  val duration: Int,
  val category: ActivityCategory,
  val source: ActivitySource = ActivitySource.BUILT_IN,
  val tags: List<Tag> = emptyList(),
)

/**
 * Категория активности. Пригодится позже, когда появятся настройки и фильтрация каталога.
 */
enum class ActivityCategory(val label: String) {
  MOVEMENT("Движение"),
  REST("Отдых"),
  SENSORY("Сенсорное"),
  SELF_CARE("Забота о себе"),
  SWITCHING("Переключение"),
}
