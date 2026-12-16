package com.anna.lyra.ui.schedule

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.anna.lyra.R
import com.anna.lyra.data.db.DatabaseProvider
import com.anna.lyra.data.db.ScheduleRuleDao
import com.anna.lyra.model.WeekDays
import com.anna.lyra.ui.theme.LyraTheme
import java.time.DayOfWeek

/** Короткие названия дней недели для интерфейса. */
internal val dayLabels =
  mapOf(
    DayOfWeek.MONDAY to "Пн",
    DayOfWeek.TUESDAY to "Вт",
    DayOfWeek.WEDNESDAY to "Ср",
    DayOfWeek.THURSDAY to "Чт",
    DayOfWeek.FRIDAY to "Пт",
    DayOfWeek.SATURDAY to "Сб",
    DayOfWeek.SUNDAY to "Вс",
  )

/** Метка строки правила: нужна UI-тестам, на экран не влияет. */
const val SCHEDULE_RULE_TAG = "schedule_rule"

/**
 * Страница расписания: правила, сгруппированные по тегам.
 *
 * @param onCreateRule переход к форме создания правила
 * @param onEditRule переход к форме редактирования правила по id
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
  onCreateRule: () -> Unit,
  onEditRule: (Int) -> Unit,
  modifier: Modifier = Modifier,
  ruleDao: ScheduleRuleDao? = null,
) {
  val context = LocalContext.current
  val defaultDao = remember(context) { DatabaseProvider.get(context).scheduleRuleDao() }
  val dao = ruleDao ?: defaultDao

  val rules by dao.observeAllWithTag().collectAsState(initial = emptyList())

  // Группируем правила по тегам, группы — по названию тега.
  val grouped = remember(rules) {
    rules.groupBy { it.tag.id }
      .toList()
      .sortedBy { it.second.first().tag.name }
      .map { (tagId, tagRules) -> tagRules.first().tag to tagRules.sortedBy { it.rule.startMinute } }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      CenterAlignedTopAppBar(
        title = { Text(stringResource(R.string.schedule_title)) },
        actions = {
          TextButton(onClick = onCreateRule) {
            Text(text = stringResource(R.string.schedule_add_rule))
          }
        },
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.padding(innerPadding).fillMaxSize(),
    ) {
      if (grouped.isEmpty()) {
        item(key = "empty") {
          Text(
            text = stringResource(R.string.schedule_empty),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
          )
        }
      }
      grouped.forEach { (tag, tagRules) ->
        item(key = "tag_${tag.id}") {
          Text(
            text = tag.name,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
          )
        }
        items(tagRules, key = { it.rule.id }) { item ->
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onEditRule(item.rule.id) }
              .testTag(SCHEDULE_RULE_TAG)
              .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = item.rule.days.split(',').joinToString(", ") { code ->
                WeekDays.dayByCode(code)?.let { dayLabels[it] }.orEmpty()
              },
              style = MaterialTheme.typography.bodyLarge,
            )
            Text(
              text = stringResource(
                R.string.schedule_rule_interval,
                WeekDays.formatTime(item.rule.startMinute),
                WeekDays.formatTime(item.rule.endMinute),
              ),
              style = MaterialTheme.typography.labelMedium,
            )
          }
        }
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun ScheduleScreenPreview() {
  LyraTheme { ScheduleScreen(onCreateRule = {}, onEditRule = {}) }
}
