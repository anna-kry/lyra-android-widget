package com.anna.lyra.ui.catalog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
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
import com.anna.lyra.model.ActivityCategory
import com.anna.lyra.model.RestActivity
import com.anna.lyra.ui.theme.LyraTheme

/** Метки элементов каталога: нужны UI-тестам, на экран не влияют. */
const val CATALOG_ITEM_TAG = "catalog_item"
const val CATALOG_CATEGORY_TAG = "catalog_category"
const val CATALOG_TAGS_TAG = "catalog_tags"

/**
 * Каталог всех активностей: данные берутся из Room и обновляются автоматически.
 *
 * @param onCreateActivity переход к форме создания активности
 * @param onEditActivity переход к форме редактирования активности по id
 * @param onOpenTags переход к управлению тегами
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
  onCreateActivity: () -> Unit,
  onEditActivity: (Int) -> Unit,
  onOpenTags: () -> Unit,
  modifier: Modifier = Modifier,
  dao: ActivityDao? = null,
) {
  val context = LocalContext.current
  val defaultDao = remember(context) { DatabaseProvider.get(context).activityDao() }
  val activityDao = dao ?: defaultDao

  val activities by activityDao.observeAllWithTags().collectAsState(initial = emptyList())

  // Категории в порядке enum, пустые не показываем.
  val grouped = remember(activities) {
    ActivityCategory.entries.mapNotNull { category ->
      val items = activities.filter { it.activity.category == category }
      if (items.isEmpty()) null else category to items
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      CenterAlignedTopAppBar(
        title = { Text(stringResource(R.string.catalog_title)) },
        actions = {
          TextButton(onClick = onOpenTags) {
            Text(text = stringResource(R.string.catalog_tags_button))
          }
        },
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.padding(innerPadding).fillMaxSize(),
      contentPadding = PaddingValues(bottom = 24.dp),
    ) {
      grouped.forEach { (category, items) ->
        item(key = "category_${category.name}") {
          Text(
            text = category.label,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 24.dp, vertical = 12.dp)
              .testTag(CATALOG_CATEGORY_TAG),
          )
        }
        items(items, key = { it.activity.id }) { item ->
          val activity = item.toDomain()
          CatalogItem(
            activity = activity,
            tags = activity.tags.map { it.name },
            onClick = { onEditActivity(activity.id) },
          )
        }
      }
      item(key = "create_activity") {
        TextButton(
          onClick = onCreateActivity,
          modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
          Text(text = stringResource(R.string.main_screen_create_activity))
        }
      }
    }
  }
}

/** Строка каталога: название, продолжительность и назначенные теги. */
@Composable
private fun CatalogItem(activity: RestActivity, tags: List<String>, onClick: () -> Unit) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag(CATALOG_ITEM_TAG)
      .padding(horizontal = 24.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(text = activity.title, style = MaterialTheme.typography.bodyLarge)
      if (tags.isNotEmpty()) {
        Text(
          text = tags.joinToString(", "),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.testTag(CATALOG_TAGS_TAG),
        )
      }
    }
    Text(
      text = stringResource(R.string.main_screen_duration, activity.duration),
      style = MaterialTheme.typography.labelMedium,
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun CatalogScreenPreview() {
  LyraTheme { CatalogScreen(onCreateActivity = {}, onEditActivity = {}, onOpenTags = {}) }
}
