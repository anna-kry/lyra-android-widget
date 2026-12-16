package com.anna.lyra.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.anna.lyra.MainActivity

/**
 * Открывает приложение по нажатию на виджет.
 *
 * Некоторые лаунчеры не передают виджету действие «запустить Activity», поэтому
 * нажатие обрабатывается через broadcast и открывает приложение отсюда.
 */
class OpenAppReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    context.startActivity(
      Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
  }
}
