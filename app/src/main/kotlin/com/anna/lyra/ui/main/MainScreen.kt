package com.anna.lyra.ui.main

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.anna.lyra.R
import com.anna.lyra.ui.theme.LyraTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(modifier: Modifier = Modifier) {
  Scaffold(
    modifier = modifier,
    topBar = {
      CenterAlignedTopAppBar(title = { Text(stringResource(R.string.app_name)) })
    }
  ) { innerPadding ->
    Text(
      text = stringResource(R.string.main_screen_placeholder),
      modifier = Modifier.padding(innerPadding)
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun MainScreenPreview() {
  LyraTheme { MainScreen() }
}
