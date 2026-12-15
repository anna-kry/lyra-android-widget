package com.anna.lyra.ui.tags

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.anna.lyra.R
import com.anna.lyra.data.db.DatabaseProvider
import com.anna.lyra.data.db.TagDao
import com.anna.lyra.data.db.TagEntity
import com.anna.lyra.data.db.findTagByName
import com.anna.lyra.ui.theme.LyraTheme
import kotlinx.coroutines.launch

/** Метка элемента списка тегов: нужна UI-тестам, на экран не влияет. */
const val TAG_ITEM_TAG = "tag_item"

/**
 * Управление тегами: список, создание, переименование и удаление.
 *
 * При удалении тега его связи с активностями удаляются автоматически (CASCADE),
 * сами активности остаются в базе.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagsScreen(
  modifier: Modifier = Modifier,
  dao: TagDao? = null,
) {
  val context = LocalContext.current
  val defaultDao = remember(context) { DatabaseProvider.get(context).tagDao() }
  val tagDao = dao ?: defaultDao

  val tags by tagDao.observeAll().collectAsState(initial = emptyList())

  val scope = rememberCoroutineScope()
  var creating by remember { mutableStateOf(false) }
  var renaming by remember { mutableStateOf<TagEntity?>(null) }
  var deleting by remember { mutableStateOf<TagEntity?>(null) }

  // Тексты ошибок читаем в composable-контексте.
  val emptyError = stringResource(R.string.tags_error_empty)
  val existsError = stringResource(R.string.tags_error_exists)

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      CenterAlignedTopAppBar(title = { Text(stringResource(R.string.tags_title)) })
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.padding(innerPadding).fillMaxSize(),
    ) {
      items(tags, key = { it.id }) { tag ->
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
          Text(
            text = tag.name,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(top = 12.dp).testTag(TAG_ITEM_TAG),
          )
          TextButton(onClick = { renaming = tag }) {
            Text(stringResource(R.string.tags_rename))
          }
          TextButton(onClick = { deleting = tag }) {
            Text(stringResource(R.string.tags_delete))
          }
        }
      }
      item(key = "create_tag") {
        TextButton(
          onClick = { creating = true },
          modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
          Text(stringResource(R.string.tags_create))
        }
      }
    }
  }

  if (creating) {
    TagNameDialog(
      dialogTitle = stringResource(R.string.tags_create_dialog_title),
      initialName = "",
      confirmLabel = stringResource(R.string.tags_create_dialog_confirm),
      save = { rawName ->
        val name = rawName.trim()
        if (name.isEmpty()) {
          emptyError
        } else if (tagDao.findTagByName(name) != null) {
          existsError
        } else {
          tagDao.insert(TagEntity(name = name))
          null
        }
      },
      onDismiss = { creating = false },
    )
  }

  renaming?.let { tag ->
    TagNameDialog(
      dialogTitle = stringResource(R.string.tags_rename_dialog_title),
      initialName = tag.name,
      confirmLabel = stringResource(R.string.tags_rename_dialog_confirm),
      save = { rawName ->
        val name = rawName.trim()
        val sameName = tagDao.findTagByName(name)
        when {
          name.isEmpty() -> emptyError
          sameName != null && sameName.id != tag.id -> existsError
          else -> {
            tagDao.update(tag.copy(name = name))
            null
          }
        }
      },
      onDismiss = { renaming = null },
    )
  }

  deleting?.let { tag ->
    AlertDialog(
      onDismissRequest = { deleting = null },
      title = { Text(stringResource(R.string.tags_delete_dialog_title)) },
      text = { Text(stringResource(R.string.tags_delete_dialog_text, tag.name)) },
      confirmButton = {
        TextButton(
          onClick = {
            deleting = null
            scope.launch { tagDao.deleteById(tag.id) }
          },
          modifier = Modifier.testTag(TAG_CONFIRM_TAG),
        ) {
          Text(stringResource(R.string.tags_delete_dialog_confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = { deleting = null }) {
          Text(stringResource(R.string.tags_dialog_cancel))
        }
      },
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun TagsScreenPreview() {
  LyraTheme { TagsScreen() }
}
