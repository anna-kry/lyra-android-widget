package com.anna.lyra.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import java.time.LocalDateTime
import kotlinx.coroutines.delay

/**
 * Текущее время с обновлением, пока экран открыт.
 *
 * Время обновляется:
 * - раз в минуту (по наступлению следующей минуты);
 * - при возвращении приложения на передний план.
 *
 * Механизм работает только пока composable находится в composition: отдельный сервис
 * или планировщик задач не нужен.
 */
@Composable
fun rememberCurrentTime(): State<LocalDateTime> {
  val context = LocalContext.current
  val now = remember { mutableStateOf(LocalDateTime.now()) }

  LaunchedEffect(Unit) {
    while (true) {
      val untilNextMinute = 60_000L - (System.currentTimeMillis() % 60_000L)
      delay(untilNextMinute)
      now.value = LocalDateTime.now()
    }
  }

  val lifecycleOwner = context as? LifecycleOwner
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) now.value = LocalDateTime.now()
    }
    lifecycleOwner?.lifecycle?.addObserver(observer)
    onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
  }

  return now
}
