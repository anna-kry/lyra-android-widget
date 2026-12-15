package com.anna.lyra.data.db

/**
 * Поиск тега по названию без учёта регистра и пробелов по краям.
 *
 * Сравнение выполняется в Kotlin, а не в SQL: collate NOCASE в SQLite умеет
 * приводить к одному регистру только ASCII-символы, поэтому «Дома» и «дома»
 * для базы различаются.
 */
suspend fun TagDao.findTagByName(name: String): TagEntity? {
  val cleanName = name.trim()
  return getAll().firstOrNull { it.name.trim().equals(cleanName, ignoreCase = true) }
}
