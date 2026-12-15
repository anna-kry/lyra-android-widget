package com.anna.lyra.ui.tags

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.anna.lyra.R
import kotlinx.coroutines.launch

/** Метки элементов диалога: нужны UI-тестам, на экран не влияют. */
const val TAG_NAME_FIELD_TAG = "tag_name_field"
const val TAG_CONFIRM_TAG = "tag_dialog_confirm"

/**
 * Диалог ввода названия тега: используется для создания и переименования.
 *
 * @param save сохраняет название и возвращает текст ошибки, либо null при успехе
 */
@Composable
fun TagNameDialog(
  dialogTitle: String,
  initialName: String,
  confirmLabel: String,
  save: suspend (String) -> String?,
  onDismiss: () -> Unit,
) {
  val scope = rememberCoroutineScope()
  var name by remember(initialName) { mutableStateOf(initialName) }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(dialogTitle) },
    text = {
      Column {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it; error = null },
          label = { Text(stringResource(R.string.tags_name_label)) },
          singleLine = true,
          isError = error != null,
          modifier = Modifier.testTag(TAG_NAME_FIELD_TAG),
        )
        if (error != null) {
          Text(text = error!!, color = MaterialTheme.colorScheme.error)
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          scope.launch {
            val message = save(name)
            if (message == null) onDismiss() else error = message
          }
        },
        modifier = Modifier.testTag(TAG_CONFIRM_TAG),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.tags_dialog_cancel)) }
    },
  )
}
