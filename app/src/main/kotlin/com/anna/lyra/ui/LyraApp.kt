package com.anna.lyra.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.anna.lyra.ui.form.ActivityFormScreen
import com.anna.lyra.ui.main.MainScreen

/** Экраны приложения. */
enum class Screen {
  MAIN,
  CREATE,
  EDIT,
}

private const val NO_ACTIVITY_ID = -1

/**
 * Оболочка приложения: переключает между главным экраном и формой активности.
 *
 * Навигация минимальная — набор экранов и id редактируемой активности в состоянии Compose.
 */
@Composable
fun LyraApp() {
  var screen by rememberSaveable { mutableStateOf(Screen.MAIN) }
  var editingId by rememberSaveable { mutableStateOf(NO_ACTIVITY_ID) }

  when (screen) {
    Screen.MAIN -> MainScreen(
      onCreateActivity = { screen = Screen.CREATE },
      onEditActivity = { id ->
        editingId = id
        screen = Screen.EDIT
      },
    )

    Screen.CREATE -> ActivityFormScreen(
      activityId = null,
      onFinished = { screen = Screen.MAIN },
    )

    Screen.EDIT -> ActivityFormScreen(
      activityId = editingId,
      onFinished = { screen = Screen.MAIN },
    )
  }
}
