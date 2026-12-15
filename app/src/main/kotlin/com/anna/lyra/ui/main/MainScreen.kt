package com.anna.lyra.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.anna.lyra.R
import com.anna.lyra.data.db.ActivityDao
import com.anna.lyra.data.db.DatabaseProvider
import com.anna.lyra.data.db.toDomain
import com.anna.lyra.domain.ActivitySelector
import com.anna.lyra.model.RestActivity
import com.anna.lyra.ui.theme.LyraTheme
import kotlinx.coroutines.flow.map

private const val NO_ACTIVITY_ID = -1

/** Метка заголовка активности: нужна UI-тестам, на экран не влияет. */
const val ACTIVITY_TITLE_TAG = "activity_title"

/**
 * Главный экран Lyra: одна предложенная активность и кнопки.
 *
 * Активности берутся из локальной базы Room и обновляются на экране сразу после
 * изменения данных. Состояние хранится в composable: для одного экрана это проще, чем ViewModel.
 *
 * @param onCreateActivity переход к форме создания активности
 * @param onEditActivity переход к форме редактирования активности по id
 * @param onOpenCatalog переход к каталогу активностей
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
  onCreateActivity: () -> Unit,
  onEditActivity: (Int) -> Unit,
  onOpenCatalog: () -> Unit,
  modifier: Modifier = Modifier,
  dao: ActivityDao? = null,
) {
  val context = LocalContext.current
  val defaultDao = remember(context) { DatabaseProvider.get(context).activityDao() }
  val activityDao = dao ?: defaultDao

  val activitiesFlow = remember(activityDao) {
    activityDao.observeAll().map { entities -> entities.map { it.toDomain() } }
  }
  val activities by activitiesFlow.collectAsState(initial = emptyList())
  var currentId by rememberSaveable { mutableStateOf(NO_ACTIVITY_ID) }

  // Если текущей активности больше нет (например, её удалили) — выбираем другую.
  LaunchedEffect(activities) {
    if (activities.none { it.id == currentId }) {
      currentId = ActivitySelector.pickNext(activities)?.id ?: NO_ACTIVITY_ID
    }
  }

  val current = activities.firstOrNull { it.id == currentId }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      CenterAlignedTopAppBar(
        title = { Text(stringResource(R.string.app_name)) },
        actions = {
          TextButton(onClick = onOpenCatalog) {
            Text(text = stringResource(R.string.main_screen_catalog))
          }
        },
      )
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier.padding(innerPadding).padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
      if (current != null) {
        Text(
          text = current.category.label,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
          text = current.title,
          style = MaterialTheme.typography.headlineMedium,
          modifier = Modifier.testTag(ACTIVITY_TITLE_TAG),
        )
        Spacer(Modifier.height(8.dp))
        Text(text = current.description, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(8.dp))
        Text(
          text = stringResource(R.string.main_screen_duration, current.duration),
          style = MaterialTheme.typography.labelMedium,
        )
        Spacer(Modifier.height(24.dp))
        TextButton(
          onClick = {
            currentId = ActivitySelector.pickNext(activities, current)?.id ?: NO_ACTIVITY_ID
          }
        ) {
          Text(text = stringResource(R.string.main_screen_next_suggestion))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TextButton(onClick = onCreateActivity) {
            Text(text = stringResource(R.string.main_screen_create_activity))
          }
          TextButton(onClick = { onEditActivity(current.id) }) {
            Text(text = stringResource(R.string.main_screen_edit_activity))
          }
        }
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun MainScreenPreview() {
  LyraTheme { MainScreen(onCreateActivity = {}, onEditActivity = {}, onOpenCatalog = {}) }
}
