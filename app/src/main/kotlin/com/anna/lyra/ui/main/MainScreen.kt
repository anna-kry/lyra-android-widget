package com.anna.lyra.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.anna.lyra.R
import com.anna.lyra.data.ActivityFilterPreferences
import com.anna.lyra.data.CurrentSuggestion
import com.anna.lyra.data.db.ActivityDao
import com.anna.lyra.data.db.DatabaseProvider
import com.anna.lyra.data.db.ScheduleRuleDao
import com.anna.lyra.data.db.SuggestionDao
import com.anna.lyra.data.db.toDomain
import com.anna.lyra.domain.ActivityAvailability
import com.anna.lyra.domain.ActivitySelector
import com.anna.lyra.ui.rememberCurrentTime
import com.anna.lyra.ui.theme.LyraTheme
import com.anna.lyra.widget.syncWidgetState
import kotlinx.coroutines.launch

private const val NO_ACTIVITY_ID = -1

/** Метка заголовка активности: нужна UI-тестам, на экран не влияет. */
const val ACTIVITY_TITLE_TAG = "activity_title"

/** Метка переключателя «Только по расписанию»: нужна UI-тестам, на экран не влияет. */
const val ONLY_SCHEDULED_TAG = "only_scheduled"

/**
 * Главный экран Lyra: одна предложенная активность и кнопки.
 *
 * Активности берутся из локальной базы Room и обновляются на экране сразу после
 * изменения данных. Состояние хранится в composable: для одного экрана это проще, чем ViewModel.
 *
 * Переключатель «Только по расписанию» ограничивает рекомендации активностями,
 * для которых сейчас действует правило расписания.
 *
 * @param onCreateActivity переход к форме создания активности
 * @param onEditActivity переход к форме редактирования активности по id
 * @param onOpenCatalog переход к каталогу активностей
 * @param onOpenSchedule переход к правилам расписания
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
  onCreateActivity: () -> Unit,
  onEditActivity: (Int) -> Unit,
  onOpenCatalog: () -> Unit,
  onOpenSchedule: () -> Unit,
  modifier: Modifier = Modifier,
  dao: ActivityDao? = null,
  ruleDao: ScheduleRuleDao? = null,
  suggestionDao: SuggestionDao? = null,
) {
  val context = LocalContext.current
  val defaultDao = remember(context) { DatabaseProvider.get(context).activityDao() }
  val defaultRuleDao = remember(context) { DatabaseProvider.get(context).scheduleRuleDao() }
  val defaultSuggestionDao = remember(context) { DatabaseProvider.get(context).suggestionDao() }
  val activityDao = dao ?: defaultDao
  val scheduleRuleDao = ruleDao ?: defaultRuleDao
  val sharedDao = suggestionDao ?: defaultSuggestionDao
  val scope = rememberCoroutineScope()

  val activitiesWithTags by activityDao.observeAllWithTags().collectAsState(initial = emptyList())
  val rules by scheduleRuleDao.observeAll().collectAsState(initial = emptyList())
  val sharedActivityId by sharedDao.observeCurrentActivityId().collectAsState(initial = null)
  val now by rememberCurrentTime()

  var onlyScheduled by rememberSaveable {
    mutableStateOf(ActivityFilterPreferences.isOnlyScheduled(context))
  }

  // Синхронизируем также восстановленное rememberSaveable состояние после запуска экрана.
  LaunchedEffect(onlyScheduled) {
    ActivityFilterPreferences.setOnlyScheduled(context, onlyScheduled)
  }

  // Доступные активности: все или только те, для которых сейчас действует расписание.
  val activities =
    remember(activitiesWithTags, rules, now, onlyScheduled) {
      ActivityAvailability.availableActivities(
        activities = activitiesWithTags.map { it.toDomain() },
        rules = rules.map { it.toDomain() },
        dateTime = now,
        onlyScheduled = onlyScheduled,
      )
    }

  var currentId by rememberSaveable { mutableStateOf(NO_ACTIVITY_ID) }

  // Подсказка общая с виджетом: если она изменилась в виджете, подхватываем её здесь.
  LaunchedEffect(activities, sharedActivityId) {
    val sharedId = sharedActivityId?.takeIf { id -> activities.any { it.id == id } }
    val current = activities.firstOrNull { it.id == currentId }
    when {
      sharedId != null && sharedId != currentId -> currentId = sharedId
      current == null -> {
        val next = ActivitySelector.pickNext(activities, current)
        if (next != null) CurrentSuggestion.save(sharedDao, next)
        currentId = next?.id ?: NO_ACTIVITY_ID
        syncWidgetState(context, next)
      }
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
          TextButton(onClick = onOpenSchedule) {
            Text(text = stringResource(R.string.main_screen_schedule))
          }
        },
      )
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier.padding(innerPadding).padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
          checked = onlyScheduled,
          onCheckedChange = {
            ActivityFilterPreferences.setOnlyScheduled(context, it)
            onlyScheduled = it
          },
          modifier = Modifier.testTag(ONLY_SCHEDULED_TAG),
        )
        Text(text = stringResource(R.string.main_screen_only_scheduled))
      }
      Spacer(Modifier.height(8.dp))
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
            scope.launch {
              val current = activities.firstOrNull { it.id == currentId }
              val next = ActivitySelector.pickNext(activities, current)
              if (next != null) CurrentSuggestion.save(sharedDao, next)
              currentId = next?.id ?: NO_ACTIVITY_ID
              syncWidgetState(context, next)
            }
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
      } else {
        Text(
          text = stringResource(R.string.main_screen_no_available_activities),
          style = MaterialTheme.typography.bodyLarge,
        )
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun MainScreenPreview() {
  LyraTheme {
    MainScreen(
      onCreateActivity = {},
      onEditActivity = {},
      onOpenCatalog = {},
      onOpenSchedule = {},
    )
  }
}
