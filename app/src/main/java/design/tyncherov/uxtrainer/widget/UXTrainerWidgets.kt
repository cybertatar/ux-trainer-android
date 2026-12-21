package design.tyncherov.uxtrainer.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import design.tyncherov.uxtrainer.MainActivity
import design.tyncherov.uxtrainer.R
import design.tyncherov.uxtrainer.core.data.ProgressStore
import design.tyncherov.uxtrainer.core.engine.DateKey
import design.tyncherov.uxtrainer.core.engine.StreakEngine
import kotlinx.coroutines.runBlocking
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

object WidgetUpdater {
    const val EXTRA_OPEN_CALENDAR = "open_calendar"

    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val streakIds = manager.getAppWidgetIds(ComponentName(context, StreakWidgetProvider::class.java))
        if (streakIds.isNotEmpty()) {
            StreakWidgetProvider.updateWidgets(context, manager, streakIds)
        }
        val calIds = manager.getAppWidgetIds(ComponentName(context, CalendarWidgetProvider::class.java))
        if (calIds.isNotEmpty()) {
            CalendarWidgetProvider.updateWidgets(context, manager, calIds)
        }
    }

    internal fun launchPendingIntent(context: Context, openCalendar: Boolean): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_CALENDAR, openCalendar)
        }
        val reqCode = if (openCalendar) 202 else 201
        return PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    internal fun circularKeglBitmap(context: Context, presetId: String, sizePx: Int = 144): Bitmap {
        val resId = when (presetId) {
            "kegl-sky", "kegl-blue" -> R.drawable.kegl_blue
            "kegl-lemon", "kegl-yellow", "kegl-peach" -> R.drawable.kegl_yellow
            "kegl-night", "kegl-lavender", "kegl-rose" -> R.drawable.kegl_night
            else -> R.drawable.kegl_mint
        }
        val src = BitmapFactory.decodeResource(context.resources, resId)
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val clip = Path().apply { addCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f, Path.Direction.CW) }
        canvas.clipPath(clip)
        if (src != null) {
            val paint = Paint().apply {
                isFilterBitmap = false
                isAntiAlias = false
            }
            canvas.drawBitmap(src, null, Rect(0, 0, sizePx, sizePx), paint)
        }
        return out
    }

    internal fun ruDaysWord(n: Int): String {
        val mod100 = n % 100
        val mod10 = n % 10
        return when {
            mod100 in 11..14 -> "дней"
            mod10 == 1 -> "день"
            mod10 in 2..4 -> "дня"
            else -> "дней"
        }
    }
}

class StreakWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val saved = runBlocking { ProgressStore(context).load() }
            val today = DateKey.today()
            val streak = StreakEngine.normalized(saved.streak, today)
            val isEn = saved.language.resolvedCode() == "en"

            val answeredToday = saved.dailyHistory[today]?.answers ?: streak.dailyAnsweredCount
            val goal = streak.dailyGoal.coerceAtLeast(1)
            val pct = ((answeredToday.toFloat() / goal) * 100f).toInt().coerceIn(0, 100)
            val goalDone = answeredToday >= goal

            val unit = if (isEn) (if (streak.current == 1) "day" else "days") else WidgetUpdater.ruDaysWord(streak.current)
            val caption = if (isEn) "Practice streak" else "Серия практики"
            val subLabel = if (goalDone) {
                if (isEn) "Daily goal done" else "Цель на сегодня закрыта"
            } else {
                if (isEn) "Today: $answeredToday of $goal" else "Сегодня: $answeredToday из $goal"
            }

            val keglBmp = WidgetUpdater.circularKeglBitmap(context, saved.avatarPreset)
            val subColor = ContextCompat.getColor(context, if (goalDone) R.color.widget_success else R.color.widget_ink)

            val views = RemoteViews(context.packageName, R.layout.widget_streak_small).apply {
                setImageViewBitmap(R.id.widget_kegl_icon, keglBmp)
                setTextViewText(R.id.widget_streak_number, streak.current.toString())
                setTextViewText(R.id.widget_streak_unit, unit)
                setTextViewText(R.id.widget_streak_caption, caption)
                setTextViewText(R.id.widget_streak_subtitle, subLabel)
                setTextColor(R.id.widget_streak_subtitle, subColor)
                setTextViewText(R.id.widget_freeze_badge, "❄ ${streak.freezesAvailable}")
                setProgressBar(R.id.widget_goal_progress, 100, pct, false)
                setOnClickPendingIntent(R.id.widget_streak_root, WidgetUpdater.launchPendingIntent(context, openCalendar = false))
            }

            ids.forEach { manager.updateAppWidget(it, views) }
        }
    }
}

class CalendarWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        private val WD_IDS = intArrayOf(
            R.id.wd_0, R.id.wd_1, R.id.wd_2, R.id.wd_3, R.id.wd_4, R.id.wd_5, R.id.wd_6,
        )
        private val DAY_IDS = intArrayOf(
            R.id.day_0, R.id.day_1, R.id.day_2, R.id.day_3, R.id.day_4, R.id.day_5, R.id.day_6,
            R.id.day_7, R.id.day_8, R.id.day_9, R.id.day_10, R.id.day_11, R.id.day_12, R.id.day_13,
        )

        fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val saved = runBlocking { ProgressStore(context).load() }
            val todayDate = LocalDate.now()
            val todayKey = todayDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val streak = StreakEngine.normalized(saved.streak, todayKey)
            val isEn = saved.language.resolvedCode() == "en"

            val title = if (isEn) "${streak.current} day streak"
            else "${streak.current} ${WidgetUpdater.ruDaysWord(streak.current)} подряд"
            val sub = if (isEn) "Best: ${streak.best} d" else "Рекорд: ${streak.best} дн."
            val weekdays = if (isEn) listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
            else listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

            val thisMonday = todayDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val startMonday = thisMonday.minusWeeks(1)

            val whiteColor = android.graphics.Color.WHITE
            val primaryColor = ContextCompat.getColor(context, R.color.widget_primary)
            val inkColor = ContextCompat.getColor(context, R.color.widget_ink)
            val mutedColor = ContextCompat.getColor(context, R.color.widget_muted)
            val keglBmp = WidgetUpdater.circularKeglBitmap(context, saved.avatarPreset)

            val views = RemoteViews(context.packageName, R.layout.widget_calendar_large).apply {
                setImageViewBitmap(R.id.cal_widget_kegl, keglBmp)
                setTextViewText(R.id.cal_widget_title, title)
                setTextViewText(R.id.cal_widget_sub, sub)
                setTextViewText(R.id.cal_widget_freeze, "❄ ${streak.freezesAvailable}")

                for (i in 0 until 7) {
                    setTextViewText(WD_IDS[i], weekdays[i])
                }

                for (i in 0 until 14) {
                    val date = startMonday.plusDays(i.toLong())
                    val key = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
                    val act = saved.dailyHistory[key]
                    val isToday = date == todayDate
                    val isFuture = date.isAfter(todayDate)

                    val bgRes = when {
                        act?.active == true -> R.drawable.widget_dot_active
                        act?.frozen == true -> R.drawable.widget_dot_frozen
                        isToday -> R.drawable.widget_dot_today
                        else -> R.drawable.widget_dot_empty
                    }
                    val txtColor = when {
                        act?.active == true -> whiteColor
                        act?.frozen == true -> primaryColor
                        isFuture -> mutedColor
                        else -> inkColor
                    }

                    setTextViewText(DAY_IDS[i], date.dayOfMonth.toString())
                    setInt(DAY_IDS[i], "setBackgroundResource", bgRes)
                    setTextColor(DAY_IDS[i], txtColor)
                }

                setOnClickPendingIntent(R.id.widget_calendar_root, WidgetUpdater.launchPendingIntent(context, openCalendar = true))
            }

            ids.forEach { manager.updateAppWidget(it, views) }
        }
    }
}
