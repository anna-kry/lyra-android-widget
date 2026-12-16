package com.anna.lyra.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.AppWidgetId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionSendBroadcast
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.anna.lyra.R
import com.anna.lyra.data.ActivityFilterPreferences
import com.anna.lyra.data.CurrentSuggestion
import com.anna.lyra.data.db.DatabaseProvider
import com.anna.lyra.data.db.toDomain
import com.anna.lyra.domain.ActivityAvailability
import com.anna.lyra.domain.ActivitySelector
import com.anna.lyra.model.RestActivity
import java.time.LocalDateTime
import kotlin.random.Random

private const val REFRESH_LABEL = "Обновить"
private const val BACKGROUND_ASSET_DIRECTORY = "bg"

/**
 * Добавляй PNG/JPG/WebP в app/src/main/assets/bg/ — список фоновых файлов читается автоматически.
 * Цвет текста указывается по имени файла; если записи нет, используется чёрный.
 */
private val TEXT_COLORS_BY_BACKGROUND =
  mapOf(
    "bg-1.png" to Color.White,
    "bg-2.png" to Color.Black,
    "bg-3.png" to Color.Black,
    "bg-4.png" to Color.Black,
  )

/** Цвет иконки кнопки для исходных фонов; для новых файлов используется контрастный цвет. */
private val BUTTON_ICON_COLORS_BY_BACKGROUND =
  mapOf(
    "bg-1.png" to Color(0xFF3D569C),
    "bg-2.png" to Color(0xFFBFE9B7),
    "bg-3.png" to Color(0xFFF6DEF8),
    "bg-4.png" to Color(0xFFCAF2FF),
  )

private data class CardStyle(
  val fileName: String,
  val textColor: Color,
  val buttonIconColor: Color,
) {
  val assetPath: String get() = "$BACKGROUND_ASSET_DIRECTORY/$fileName"
}

/** Все растровые фоны из assets/bg; новые файлы подхватываются автоматически. */
private fun cardStyles(context: Context): List<CardStyle> =
  context.assets
    .list(BACKGROUND_ASSET_DIRECTORY)
    .orEmpty()
    .filter { fileName ->
      fileName.substringAfterLast('.', "").lowercase() in setOf("png", "jpg", "jpeg", "webp")
    }
    .sorted()
    .map { fileName ->
      val textColor = TEXT_COLORS_BY_BACKGROUND[fileName] ?: Color.Black
      CardStyle(
        fileName = fileName,
        textColor = textColor,
        buttonIconColor =
          BUTTON_ICON_COLORS_BY_BACKGROUND[fileName]
            ?: if (textColor == Color.White) Color.Black else Color.White,
      )
    }

private val titleKey = stringPreferencesKey("activity_title")
private val descriptionKey = stringPreferencesKey("activity_description")
private val styleKey = intPreferencesKey("card_style")

/**
 * Домашний виджет Lyra: та же активность, что на главном экране приложения.
 *
 * Текущая подсказка хранится в базе — её виджет и приложение видят одинаковой.
 * Содержимое виджета берётся из состояния Glance: при смене активности или стиля
 * состояние обновляется, и виджет перерисовывается.
 */
class LyraWidget : GlanceAppWidget() {

  override val stateDefinition = PreferencesGlanceStateDefinition

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val styles = cardStyles(context)
    check(styles.isNotEmpty()) { "Add a background image to app/src/main/assets/bg/" }
    val database = DatabaseProvider.get(context)
    val activity =
      CurrentSuggestion.load(database.activityDao(), database.suggestionDao())
        ?: CurrentSuggestion.next(database.activityDao(), database.suggestionDao(), null)

    updateAppWidgetState(context, id) { prefs ->
      prefs[titleKey] = activity?.title.orEmpty()
      prefs[descriptionKey] = activity?.description.orEmpty()
      prefs[styleKey] = Random.nextInt(styles.size)
    }

    provideContent { LyraWidgetContent(activity) }
    // Сообщаем хосту, что содержимое изменилось.
    LyraWidget().updateAll(context)
  }
}

/** Receiver для добавления и обновления виджета на домашнем экране. */
class LyraWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = LyraWidget()
}

/** Кнопка «Обновить»: выбирает другую активность и новый стиль карточки. */
class RefreshWidgetAction : ActionCallback {
  override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
    val styles = cardStyles(context)
    check(styles.isNotEmpty()) { "Add a background image to app/src/main/assets/bg/" }
    val database = DatabaseProvider.get(context)
    val current = CurrentSuggestion.load(database.activityDao(), database.suggestionDao())
    val next =
      if (ActivityFilterPreferences.isOnlyScheduled(context)) {
        val activities = database.activityDao().getAllWithTags().map { it.toDomain() }
        val rules = database.scheduleRuleDao().getAll().map { it.toDomain() }
        val available =
          ActivityAvailability.availableActivities(
            activities = activities,
            rules = rules,
            dateTime = LocalDateTime.now(),
            onlyScheduled = true,
          )
        ActivitySelector.pickNext(available, current)?.also {
          CurrentSuggestion.save(database.suggestionDao(), it)
        }
      } else {
        CurrentSuggestion.next(database.activityDao(), database.suggestionDao(), current)
      }

    updateAppWidgetState(context, glanceId) { prefs ->
      prefs[titleKey] = next?.title.orEmpty()
      prefs[descriptionKey] = next?.description.orEmpty()
      prefs[styleKey] = Random.nextInt(styles.size)
    }
    LyraWidget().updateAll(context)
  }
}

/** Синхронизация состояния всех экземпляров виджета с текущей подсказкой. */
suspend fun syncWidgetState(context: Context, activity: RestActivity?) {
  val manager = AppWidgetManager.getInstance(context)
  val widgetIds = manager.getAppWidgetIds(ComponentName(context, LyraWidgetReceiver::class.java))
  widgetIds.forEach { widgetId ->
    updateAppWidgetState(context, AppWidgetId(widgetId)) { prefs ->
      prefs[titleKey] = activity?.title.orEmpty()
      prefs[descriptionKey] = activity?.description.orEmpty()
    }
  }
  LyraWidget().updateAll(context)
}

@Composable
private fun LyraWidgetContent(activity: RestActivity?) {
  val context = LocalContext.current
  // Состояние обновляется асинхронно, поэтому на первом кадре берём активность из базы.
  val title = currentState(titleKey)?.takeIf { it.isNotEmpty() } ?: activity?.title.orEmpty()
  val description =
    currentState(descriptionKey)?.takeIf { it.isNotEmpty() } ?: activity?.description.orEmpty()
  val styles = remember { cardStyles(context) }
  check(styles.isNotEmpty()) { "Add a background image to app/src/main/assets/bg/" }
  val style = styles[(currentState(styleKey) ?: 0).coerceIn(0, styles.lastIndex)]
  val cardBitmap =
    remember(style.assetPath) {
      val options = BitmapFactory.Options().apply { inSampleSize = 2 }
      context.assets.open(style.assetPath).use { input ->
        checkNotNull(BitmapFactory.decodeStream(input, null, options))
      }
    }

  Box(
    modifier =
      GlanceModifier.fillMaxSize().clickable(
        actionSendBroadcast(Intent(context, OpenAppReceiver::class.java))
      ),
  ) {
    // У лаунчеров слот может быть прямоугольным: карточка заполняет ширину с малым отступом.
    Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Box(modifier = GlanceModifier.size(220.dp)) {
        Image(
          provider = ImageProvider(cardBitmap),
          contentDescription = null,
          modifier = GlanceModifier.fillMaxSize(),
        )
        Column(
          modifier = GlanceModifier
            .fillMaxSize()
            .padding(
              start = 14.dp,
              top = 14.dp,
              end = 36.dp,
              bottom = 24.dp,
            ),
          horizontalAlignment = Alignment.Start,
        ) {
          Text(
            text = title,
            maxLines = 3,
            style =
              TextStyle(
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = ColorProvider(style.textColor),
                textAlign = TextAlign.Start,
              ),
          )
          Text(
            text = description,
            maxLines = 4,
            style =
              TextStyle(
                fontSize = 10.sp,
                color = ColorProvider(style.textColor),
                textAlign = TextAlign.Start,
              ),
          )
          Spacer(modifier = GlanceModifier.defaultWeight())
          Box(modifier = GlanceModifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Box(
              modifier = GlanceModifier.size(44.dp).clickable(actionRunCallback<RefreshWidgetAction>()),
              contentAlignment = Alignment.Center,
            ) {
              Image(
                provider = ImageProvider(resId = R.drawable.bg_widget_button),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxSize(),
                colorFilter = ColorFilter.tint(ColorProvider(style.textColor)),
              )
              Image(
                provider = ImageProvider(resId = R.drawable.ic_loop),
                contentDescription = REFRESH_LABEL,
                modifier = GlanceModifier.size(30.dp, 35.dp),
                colorFilter = ColorFilter.tint(ColorProvider(style.buttonIconColor)),
              )
            }
          }
        }
      }
    }
  }
}
