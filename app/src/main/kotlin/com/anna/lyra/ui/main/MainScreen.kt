package com.anna.lyra.ui.main

import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.anna.lyra.R
import com.anna.lyra.data.ActivityCatalog
import com.anna.lyra.domain.ActivitySelector
import com.anna.lyra.ui.theme.LyraTheme

/**
 * Главный экран Lyra: одна предложенная активность и кнопка «Предложить другую».
 *
 * Состояние хранится в composable: для одного экрана это проще, чем ViewModel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(modifier: Modifier = Modifier) {
  val catalog = ActivityCatalog.activities

  var currentId by rememberSaveable {
    mutableStateOf(ActivitySelector.pickNext(catalog)?.id)
  }
  val current = catalog.firstOrNull { it.id == currentId }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      CenterAlignedTopAppBar(title = { Text(stringResource(R.string.app_name)) })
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
        Text(text = current.title, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(text = current.description, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(8.dp))
        Text(
          text = stringResource(R.string.main_screen_duration, current.duration),
          style = MaterialTheme.typography.labelMedium,
        )
        Spacer(Modifier.height(24.dp))
        TextButton(
          onClick = { currentId = ActivitySelector.pickNext(catalog, current)?.id }
        ) {
          Text(text = stringResource(R.string.main_screen_next_suggestion))
        }
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun MainScreenPreview() {
  LyraTheme { MainScreen() }
}
