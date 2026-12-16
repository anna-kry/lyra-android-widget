package com.anna.lyra.ui.schedule

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.anna.lyra.R
import com.anna.lyra.data.db.ActivityDao
import com.anna.lyra.data.db.DatabaseProvider
import com.anna.lyra.data.db.ScheduleRuleDao
import com.anna.lyra.data.db.ScheduleRuleEntity
import com.anna.lyra.data.db.TagDao
import com.anna.lyra.data.db.toDomain
import com.anna.lyra.model.RestActivity
import com.anna.lyra.model.TimeInput
import com.anna.lyra.model.WeekDays
import com.anna.lyra.ui.theme.LyraTheme
import java.time.DayOfWeek
import kotlinx.coroutines.launch

/** Метки полей времени: нужны UI-тестам, на экран не влияют. */
const val TIME_FIELD_TAG = "schedule_time_field"
const val TIME_MINUS_TAG = "schedule_time_minus"
const val TIME_PLUS_TAG = "schedule_time_plus"

/**
 * Форма правила расписания: создание нового или редактирование существующего.
 *
 * @param ruleId id редактируемого правила; null — создание нового
 * @param onFinished вызывается после сохранения, удаления или отмены
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleRuleFormScreen(
  ruleId: Int?,
  onFinished: () -> Unit,
  modifier: Modifier = Modifier,
  ruleDao: ScheduleRuleDao? = null,
  tagDao: TagDao? = null,
  activityDao: ActivityDao? = null,
) {
  val context = LocalContext.current
  val defaultRuleDao = remember(context) { DatabaseProvider.get(context).scheduleRuleDao() }
  val defaultTagDao = remember(context) { DatabaseProvider.get(context).tagDao() }
  val defaultActivityDao = remember(context) { DatabaseProvider.get(context).activityDao() }
  val dao = ruleDao ?: defaultRuleDao
  val tagsDao = tagDao ?: defaultTagDao
  val activitiesDao = activityDao ?: defaultActivityDao
  val scope = rememberCoroutineScope()

  var tagId by rememberSaveable { mutableStateOf<Int?>(null) }
  var days by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
  var startDigits by rememberSaveable { mutableStateOf("") }
  var endDigits by rememberSaveable { mutableStateOf("") }
  var tagError by rememberSaveable { mutableStateOf<String?>(null) }
  var daysError by rememberSaveable { mutableStateOf<String?>(null) }
  var timeError by rememberSaveable { mutableStateOf<String?>(null) }
  var existing by remember { mutableStateOf<ScheduleRuleEntity?>(null) }
  var showDeleteDialog by remember { mutableStateOf(false) }

  val allTags by tagsDao.observeAll().collectAsState(initial = emptyList())
  val selectableTags = allTags
  val activitiesWithTags by activitiesDao.observeAllWithTags().collectAsState(initial = emptyList())

  // Редактирование: подставляем текущие значения правила.
  LaunchedEffect(ruleId) {
    if (ruleId == null) return@LaunchedEffect
    val rule = dao.getById(ruleId) ?: return@LaunchedEffect
    existing = rule
    tagId = rule.tagId
    days = WeekDays.parse(rule.days).map { it.name }.toList()
    startDigits = TimeInput.digitsOf(WeekDays.formatTime(rule.startMinute))
    endDigits = TimeInput.digitsOf(WeekDays.formatTime(rule.endMinute))
  }

  BackHandler(onBack = onFinished)

  // Сообщения об ошибках читаем в composable-контексте.
  val tagErrorText = stringResource(R.string.schedule_rule_error_tag)
  val daysErrorText = stringResource(R.string.schedule_rule_error_days)
  val timeFormatErrorText = stringResource(R.string.schedule_rule_error_time_format)
  val timeOrderErrorText = stringResource(R.string.schedule_rule_error_time_order)

  fun save() {
    val selectedTagId = tagId
    val selectedDays = days.mapNotNull { DayOfWeek.valueOf(it) }.toSet()
    val start = TimeInput.parseDigits(startDigits)
    val end = TimeInput.parseDigits(endDigits)

    tagError = if (selectedTagId == null) tagErrorText else null
    daysError = if (selectedDays.isEmpty()) daysErrorText else null
    timeError =
      when {
        start == null || end == null -> timeFormatErrorText
        end <= start -> timeOrderErrorText
        else -> null
      }
    if (tagError != null || daysError != null || timeError != null) return
    if (selectedTagId == null || start == null || end == null) return

    scope.launch {
      val rule =
        ScheduleRuleEntity(
          id = existing?.id ?: 0,
          tagId = selectedTagId,
          days = WeekDays.format(selectedDays),
          startMinute = start,
          endMinute = end,
        )
      if (existing != null) dao.update(rule) else dao.insert(rule)
      onFinished()
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      CenterAlignedTopAppBar(
        title = {
          Text(
            stringResource(
              if (existing == null) R.string.schedule_rule_title_create
              else R.string.schedule_rule_title_edit
            )
          )
        }
      )
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .padding(innerPadding)
        .padding(horizontal = 24.dp, vertical = 16.dp)
        .fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.schedule_rule_tag_label),
        style = MaterialTheme.typography.labelLarge,
      )
      if (selectableTags.isEmpty()) {
        Text(
          text = stringResource(R.string.schedule_rule_no_tags),
          style = MaterialTheme.typography.bodyMedium,
        )
      } else {
        TagChips(
          tags = selectableTags,
          selectedTagId = tagId,
          onSelect = { tagId = it; tagError = null },
        )
        Text(
          text = stringResource(R.string.schedule_rule_tag_hint),
          style = MaterialTheme.typography.bodySmall,
        )
        AffectedActivities(
          activities = activitiesWithTags.map { it.toDomain() },
          tagId = tagId,
        )
      }
      if (tagError != null) {
        Text(text = tagError!!, color = MaterialTheme.colorScheme.error)
      }

      Text(
        text = stringResource(R.string.schedule_rule_days_label),
        style = MaterialTheme.typography.labelLarge,
      )
      DayChips(
        selectedDays = days.mapNotNull { DayOfWeek.valueOf(it) }.toSet(),
        onToggle = { day ->
          days =
            if (days.contains(day.name)) {
              days - day.name
            } else {
              days + day.name
            }
          daysError = null
        },
      )
      if (daysError != null) {
        Text(text = daysError!!, color = MaterialTheme.colorScheme.error)
      }

      TimeInput(
        digits = startDigits,
        onDigitsChange = { startDigits = it; timeError = null },
        label = stringResource(R.string.schedule_rule_start_label),
        isError = timeError != null,
      )
      TimeInput(
        digits = endDigits,
        onDigitsChange = { endDigits = it; timeError = null },
        label = stringResource(R.string.schedule_rule_end_label),
        isError = timeError != null,
      )
      if (timeError != null) {
        Text(text = timeError!!, color = MaterialTheme.colorScheme.error)
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        TextButton(onClick = onFinished) {
          Text(stringResource(R.string.schedule_rule_cancel))
        }
        TextButton(onClick = { save() }) {
          Text(stringResource(R.string.schedule_rule_save))
        }
      }

      if (existing != null) {
        TextButton(onClick = { showDeleteDialog = true }) {
          Text(stringResource(R.string.schedule_rule_delete))
        }
      }
    }
  }

  if (showDeleteDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = { Text(stringResource(R.string.schedule_rule_delete_dialog_title)) },
      text = { Text(stringResource(R.string.schedule_rule_delete_dialog_text)) },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteDialog = false
            val rule = existing
            scope.launch {
              if (rule != null) dao.deleteById(rule.id)
              onFinished()
            }
          }
        ) {
          Text(stringResource(R.string.schedule_rule_delete_confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDialog = false }) {
          Text(stringResource(R.string.schedule_rule_cancel))
        }
      },
    )
  }
}

/**
 * Поле ввода времени.
 *
 * Пользователь вводит только цифры — двоеточие подставляется само, некорректное
 * значение (например, 25 часов) не принимается. Стрелки рядом меняют время на 10 минут.
 */
@Composable
private fun TimeInput(
  digits: String,
  onDigitsChange: (String) -> Unit,
  label: String,
  isError: Boolean,
  modifier: Modifier = Modifier,
) {
  val text = TimeInput.format(digits)
  // Курсор всегда в конце: текст переформатируется при вводе.
  val fieldValue = TextFieldValue(text = text, selection = TextRange(text.length))

  Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
    OutlinedTextField(
      value = fieldValue,
      onValueChange = { newValue ->
        val newDigits = newValue.text.filter { it.isDigit() }
        if (TimeInput.isValid(newDigits)) onDigitsChange(newDigits)
      },
      label = { Text(label) },
      singleLine = true,
      isError = isError,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      modifier = Modifier.weight(1f).testTag(TIME_FIELD_TAG),
    )
    TimeStepButton(
      glyph = "▼",
      description = stringResource(R.string.schedule_rule_time_minus),
      onClick = { onDigitsChange(TimeInput.shiftDigits(digits, -10)) },
      tag = TIME_MINUS_TAG,
    )
    TimeStepButton(
      glyph = "▲",
      description = stringResource(R.string.schedule_rule_time_plus),
      onClick = { onDigitsChange(TimeInput.shiftDigits(digits, 10)) },
      tag = TIME_PLUS_TAG,
    )
  }
}

/** Стрелка, изменяющая время на 10 минут. */
@Composable
private fun TimeStepButton(glyph: String, description: String, onClick: () -> Unit, tag: String) {
  TextButton(
    onClick = onClick,
    modifier = Modifier.testTag(tag).semantics { contentDescription = description },
  ) {
    Text(text = glyph)
  }
}

/** Активности с выбранным тегом: их показ зависит от этого правила. */
@Composable
private fun AffectedActivities(activities: List<RestActivity>, tagId: Int?) {
  val affected = remember(activities, tagId) {
    if (tagId == null) emptyList() else activities.filter { activity -> activity.tags.any { it.id == tagId } }
  }

  Text(
    text = stringResource(R.string.schedule_rule_affected_title),
    style = MaterialTheme.typography.labelLarge,
  )
  if (affected.isEmpty()) {
    Text(
      text = stringResource(R.string.schedule_rule_affected_empty),
      style = MaterialTheme.typography.bodyMedium,
    )
  } else {
    affected.forEach { activity ->
      Text(text = activity.title, style = MaterialTheme.typography.bodyMedium)
    }
  }
}

/** Выбор тега, к которому привязывается правило. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagChips(
  tags: List<com.anna.lyra.data.db.TagEntity>,
  selectedTagId: Int?,
  onSelect: (Int) -> Unit,
) {
  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    tags.forEach { tag ->
      FilterChip(
        selected = tag.id == selectedTagId,
        onClick = { onSelect(tag.id) },
        label = { Text(tag.name) },
      )
    }
  }
}

/** Выбор дней недели: можно выбрать несколько. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayChips(selectedDays: Set<DayOfWeek>, onToggle: (DayOfWeek) -> Unit) {
  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    WeekDays.ordered.forEach { day ->
      FilterChip(
        selected = day in selectedDays,
        onClick = { onToggle(day) },
        label = { Text(dayLabels[day].orEmpty()) },
      )
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun ScheduleRuleFormPreview() {
  LyraTheme { ScheduleRuleFormScreen(ruleId = null, onFinished = {}) }
}
