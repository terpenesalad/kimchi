package app.kimchi.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import app.kimchi.MainActivity
import app.kimchi.R
import app.kimchi.data.Days
import app.kimchi.data.Moods
import app.kimchi.data.Store
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** A small home-screen summary of today: goals done and the latest check-in. */
class TodayWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        Store.init(context)
        ids.forEach { manager.updateAppWidget(it, render(context)) }
    }

    companion object {
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TodayWidget::class.java))
            if (ids.isEmpty()) return
            val views = render(context)
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        private fun render(context: Context): RemoteViews {
            val data = Store.data.value
            val today = LocalDate.now()
            val key = today.toString()
            val goals = Days.goalsFor(data, today)
            val done = data.done[key].orEmpty()
            val last = data.checkIns.filter { it.date == key }.maxByOrNull { it.time }

            val goalsText = when {
                Days.isRest(data, today) -> "Rest day"
                goals.isEmpty() -> "No goals today"
                else -> "${goals.count { it.id in done }} of ${goals.size} goals"
            }
            val moodText = if (last == null) "Not checked in yet" else "Feeling ${Moods.label(last.mood).lowercase()}"

            val open = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            return RemoteViews(context.packageName, R.layout.widget_today).apply {
                setTextViewText(R.id.widget_date, today.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault())))
                setTextViewText(R.id.widget_goals, goalsText)
                setTextViewText(R.id.widget_mood, moodText)
                setOnClickPendingIntent(R.id.widget_root, open)
            }
        }
    }
}
