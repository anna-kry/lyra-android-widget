package com.anna.lyra.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.anna.lyra.data.db.ActivityDao
import com.anna.lyra.data.db.TagDao
import com.anna.lyra.ui.catalog.CatalogScreen
import com.anna.lyra.ui.form.ActivityFormScreen
import com.anna.lyra.ui.main.MainScreen
import com.anna.lyra.ui.tags.TagsScreen

/** Экраны приложения. */
sealed interface Destination {
  /** Главный экран с предложением активности. */
  data object Main : Destination

  /** Каталог всех активностей. */
  data object Catalog : Destination

  /** Форма создания активности. */
  data object CreateActivity : Destination

  /** Форма редактирования активности. */
  data class EditActivity(val activityId: Int) : Destination

  /** Управление тегами. */
  data object Tags : Destination
}

/** Сохраняет стек экранов в rememberSaveable. */
private val DestinationStackSaver =
  mapSaver<MutableState<List<Destination>>>(
    save = { state -> mapOf("stack" to state.value.joinToString("|") { encode(it) }) },
    restore = { map ->
      val restored =
        (map["stack"] as? String)?.split("|")?.map { decode(it) } ?: listOf(Destination.Main)
      mutableStateOf(restored)
    },
  )

private fun encode(destination: Destination): String =
  when (destination) {
    Destination.Main -> "main"
    Destination.Catalog -> "catalog"
    Destination.CreateActivity -> "create"
    Destination.Tags -> "tags"
    is Destination.EditActivity -> "edit:${destination.activityId}"
  }

private fun decode(value: String): Destination =
  when {
    value == "catalog" -> Destination.Catalog
    value == "create" -> Destination.CreateActivity
    value == "tags" -> Destination.Tags
    value.startsWith("edit:") -> Destination.EditActivity(value.removePrefix("edit:").toInt())
    else -> Destination.Main
  }

/**
 * Оболочка приложения: переключает между главным экраном, каталогом и формой активности.
 *
 * Навигация минимальная — стек экранов в состоянии Compose. Кнопка «Назад» возвращает
 * на предыдущий экран, а форма после сохранения, отмены или удаления закрывается назад.
 */
@Composable
fun LyraApp(dao: ActivityDao? = null, tagDao: TagDao? = null) {
  var backStack by rememberSaveable(saver = DestinationStackSaver) {
    mutableStateOf<List<Destination>>(listOf(Destination.Main))
  }

  fun push(destination: Destination) {
    backStack = backStack + destination
  }

  fun pop() {
    if (backStack.size > 1) backStack = backStack.dropLast(1)
  }

  // На корневом экране кнопка «Назад» закрывает приложение (обычное поведение Android).
  BackHandler(enabled = backStack.size > 1) { pop() }

  when (val current = backStack.last()) {
    Destination.Main -> MainScreen(
      onCreateActivity = { push(Destination.CreateActivity) },
      onEditActivity = { push(Destination.EditActivity(it)) },
      onOpenCatalog = { push(Destination.Catalog) },
      dao = dao,
    )

    Destination.Catalog -> CatalogScreen(
      onCreateActivity = { push(Destination.CreateActivity) },
      onEditActivity = { push(Destination.EditActivity(it)) },
      onOpenTags = { push(Destination.Tags) },
      dao = dao,
    )

    Destination.Tags -> TagsScreen(dao = tagDao)

    Destination.CreateActivity -> ActivityFormScreen(
      activityId = null,
      onFinished = { pop() },
      dao = dao,
      tagDao = tagDao,
    )

    is Destination.EditActivity -> ActivityFormScreen(
      activityId = current.activityId,
      onFinished = { pop() },
      dao = dao,
      tagDao = tagDao,
    )
  }
}
