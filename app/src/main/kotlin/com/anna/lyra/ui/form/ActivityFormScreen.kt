package com.anna.lyra.ui.form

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.anna.lyra.R
import com.anna.lyra.data.db.ActivityDao
import com.anna.lyra.data.db.ActivityEntity
import com.anna.lyra.data.db.ActivityTagCrossRef
import com.anna.lyra.data.db.DatabaseProvider
import com.anna.lyra.data.db.ScheduleRuleDao
import com.anna.lyra.data.db.TagDao
import com.anna.lyra.data.db.TagEntity
import com.anna.lyra.data.db.findTagByName
import com.anna.lyra.model.ActivityCategory
import com.anna.lyra.model.ActivitySource
import com.anna.lyra.ui.tags.TagNameDialog
import com.anna.lyra.ui.theme.LyraTheme
import kotlinx.coroutines.launch

/** Метки полей формы: нужны UI-тестам, на экран не влияют. */
const val TITLE_FIELD_TAG = "activity_title_field"
const val DESCRIPTION_FIELD_TAG = "activity_description_field"
const val DURATION_FIELD_TAG = "activity_duration_field"

/**
 * Форма активности: создание новой или редактирование существующей.
 *
 * @param activityId id редактируемой активности; null — создание новой
 * @param onFinished вызывается после сохранения, удаления или отмены
 */@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityFormScreen(
  activityId: Int?,
  onFinished: () -> Unit,
  modifier: Modifier = Modifier,
  dao: ActivityDao? = null,
  tagDao: TagDao? = null,
  ruleDao: ScheduleRuleDao? = null,
) {
  val context = LocalContext.current
  val defaultDao = remember(context) { DatabaseProvider.get(context).activityDao() }
  val activityDao = dao ?: defaultDao
  val defaultTagDao = remember(context) { DatabaseProvider.get(context).tagDao() }
  val activityTagDao = tagDao ?: defaultTagDao
  val defaultRuleDao = remember(context) { DatabaseProvider.get(context).scheduleRuleDao() }
  val activityRuleDao = ruleDao ?: defaultRuleDao
  val scope = rememberCoroutineScope()

  var title by rememberSaveable { mutableStateOf("") }
  var description by rememberSaveable { mutableStateOf("") }
  var duration by rememberSaveable { mutableStateOf("") }
  var category by rememberSaveable { mutableStateOf(ActivityCategory.REST) }
  var titleError by rememberSaveable { mutableStateOf<String?>(null) }
  var durationError by rememberSaveable { mutableStateOf<String?>(null) }
  var selectedTagIds by rememberSaveable { mutableStateOf<List<Int>>(emptyList()) }
  var existing by remember { mutableStateOf<ActivityEntity?>(null) }
  var showDeleteDialog by remember { mutableStateOf(false) }
  var showCreateTagDialog by remember { mutableStateOf(false) }
  var isSaving by remember { mutableStateOf(false) }

  val availableTags by activityTagDao.observeAll().collectAsState(initial = emptyList())
  // Теги, для которых в базе есть правила расписания: их отмечаем в списке.
  val rules by activityRuleDao.observeAll().collectAsState(initial = emptyList())
  val tagsWithRules = remember(rules) { rules.map { it.tagId }.toSet() }

  // Редактирование: подставляем текущие значения активности.
  LaunchedEffect(activityId) {
    if (activityId == null) return@LaunchedEffect
    val activity = activityDao.getById(activityId) ?: return@LaunchedEffect
    existing = activity
    title = activity.title
    description = activity.description
    duration = activity.duration.toString()
    category = activity.category
    selectedTagIds = activityTagDao.getTagIdsForActivity(activity.id)
  }

  // Системная кнопка «Назад» отменяет форму так же, как кнопка «Отмена».
  BackHandler(onBack = onFinished)

  // Сообщения об ошибках читаем в composable-контексте.
  val titleErrorText = stringResource(R.string.activity_form_title_error)
  val durationNumberErrorText = stringResource(R.string.activity_form_duration_error_number)
  val durationPositiveErrorText = stringResource(R.string.activity_form_duration_error_positive)
  val emptyTagError = stringResource(R.string.tags_error_empty)
  val existsTagError = stringResource(R.string.tags_error_exists)

  fun save() {
    val cleanTitle = title.trim()
    val durationMinutes = duration.trim().toIntOrNull()

    titleError = if (cleanTitle.isEmpty()) titleErrorText else null
    durationError = when {
      durationMinutes == null -> durationNumberErrorText
      durationMinutes <= 0 -> durationPositiveErrorText
      else -> null
    }
    if (titleError != null || durationError != null) return
    val minutes = durationMinutes ?: return

    scope.launch {
      isSaving = true
      val edited = existing
      val activityId: Int
      if (edited != null) {
        // Редактирование: id и source остаются прежними.
        activityDao.update(
          edited.copy(
            title = cleanTitle,
            description = description.trim(),
            duration = minutes,
            category = category,
          )
        )
        activityId = edited.id
      } else {
        // Создание: новая пользовательская активность со свободным id.
        activityId = (activityDao.maxId() ?: 0) + 1
        activityDao.insert(
          ActivityEntity(
            id = activityId,
            title = cleanTitle,
            description = description.trim(),
            duration = minutes,
            category = category,
            source = ActivitySource.USER,
          )
        )
      }
      // Теги: назначаем выбранные и снимаем те, что были сняты в форме.
      val assigned = activityTagDao.getTagIdsForActivity(activityId).toSet()
      val selected = selectedTagIds.toSet()
      (selected - assigned).forEach { tagId ->
        activityTagDao.addTagToActivity(ActivityTagCrossRef(activityId = activityId, tagId = tagId))
      }
      (assigned - selected).forEach { tagId ->
        activityTagDao.removeTagFromActivity(activityId = activityId, tagId = tagId)
      }
      isSaving = false
      onFinished()
    }
  }

  fun delete() {
    val activity = existing ?: return
    // Встроенные активности удалять нельзя.
    if (activity.source != ActivitySource.USER) return
    scope.launch {
      activityDao.deleteById(activity.id)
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
              if (existing == null) R.string.activity_form_title_create
              else R.string.activity_form_title_edit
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
      OutlinedTextField(
        value = title,
        onValueChange = { title = it; titleError = null },
        label = { Text(stringResource(R.string.activity_form_title_label)) },
        singleLine = true,
        isError = titleError != null,
        supportingText = titleError?.let { { Text(it) } },
        modifier = Modifier.fillMaxWidth().testTag(TITLE_FIELD_TAG),
      )

      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text(stringResource(R.string.activity_form_description_label)) },
        minLines = 3,
        modifier = Modifier.fillMaxWidth().testTag(DESCRIPTION_FIELD_TAG),
      )

      OutlinedTextField(
        value = duration,
        onValueChange = { duration = it; durationError = null },
        label = { Text(stringResource(R.string.activity_form_duration_label)) },
        singleLine = true,
        isError = durationError != null,
        supportingText = durationError?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth().testTag(DURATION_FIELD_TAG),
      )

      Text(
        text = stringResource(R.string.activity_form_category_label),
        style = MaterialTheme.typography.labelLarge,
      )
      CategoryPicker(category = category, onCategorySelected = { category = it })

      Text(
        text = stringResource(R.string.activity_form_tags_label),
        style = MaterialTheme.typography.labelLarge,
      )
      TagPicker(
        tags = availableTags,
        selectedIds = selectedTagIds,
        tagsWithRules = tagsWithRules,
        onToggle = { tagId ->
          selectedTagIds =
            if (selectedTagIds.contains(tagId)) {
              selectedTagIds - tagId
            } else {
              selectedTagIds + tagId
            }
        },
      )
      Text(
        text = stringResource(R.string.activity_form_tags_hint),
        style = MaterialTheme.typography.bodySmall,
      )
      TextButton(onClick = { showCreateTagDialog = true }) {
        Text(text = stringResource(R.string.activity_form_tags_create))
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        TextButton(onClick = onFinished) {
          Text(stringResource(R.string.activity_form_cancel))
        }
        TextButton(onClick = { save() }, enabled = !isSaving) {
          Text(stringResource(R.string.activity_form_save))
        }
      }

      if (existing?.source == ActivitySource.USER) {
        TextButton(onClick = { showDeleteDialog = true }) {
          Text(stringResource(R.string.activity_form_delete))
        }
      }
    }
  }

  if (showCreateTagDialog) {
    TagNameDialog(
      dialogTitle = stringResource(R.string.tags_create_dialog_title),
      initialName = "",
      confirmLabel = stringResource(R.string.tags_create_dialog_confirm),
      save = { rawName ->
        val name = rawName.trim()
        if (name.isEmpty()) {
          emptyTagError
        } else if (activityTagDao.findTagByName(name) != null) {
          existsTagError
        } else {
          val newTagId = activityTagDao.insert(TagEntity(name = name))
          if (newTagId > 0) selectedTagIds = selectedTagIds + newTagId.toInt()
          null
        }
      },
      onDismiss = { showCreateTagDialog = false },
    )
  }

  if (showDeleteDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = { Text(stringResource(R.string.activity_form_delete_dialog_title)) },
      text = {
        Text(
          stringResource(
            R.string.activity_form_delete_dialog_text,
            existing?.title.orEmpty(),
          )
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteDialog = false
            delete()
          }
        ) {
          Text(stringResource(R.string.activity_form_delete_confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDialog = false }) {
          Text(stringResource(R.string.activity_form_delete_dismiss))
        }
      },
    )
  }
}

/** Выбор одной категории активности. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryPicker(category: ActivityCategory, onCategorySelected: (ActivityCategory) -> Unit) {
  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    ActivityCategory.entries.forEach { option ->
      FilterChip(
        selected = option == category,
        onClick = { onCategorySelected(option) },
        label = { Text(option.label) },
      )
    }
  }
}

/** Выбор тегов активности: можно назначить несколько или снять уже выбранные. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagPicker(
  tags: List<TagEntity>,
  selectedIds: List<Int>,
  tagsWithRules: Set<Int>,
  onToggle: (Int) -> Unit,
) {
  if (tags.isEmpty()) {
    Text(
      text = stringResource(R.string.activity_form_tags_empty),
      style = MaterialTheme.typography.bodyMedium,
    )
    return
  }
  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    tags.forEach { tag ->
      val hasRules = tagsWithRules.contains(tag.id)
      FilterChip(
        selected = selectedIds.contains(tag.id),
        onClick = { onToggle(tag.id) },
        label = {
          Text(
            text =
              if (hasRules) {
                stringResource(R.string.activity_form_tags_tag_with_rule, tag.name)
              } else {
                tag.name
              }
          )
        },
        modifier =
          if (hasRules) {
            Modifier.semantics {
              contentDescription = "тег участвует в расписании"
            }
          } else {
            Modifier
          },
      )
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun ActivityFormPreview() {
  LyraTheme { ActivityFormScreen(activityId = null, onFinished = {}) }
}
